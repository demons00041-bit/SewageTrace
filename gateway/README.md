# Cloud Recognition Reverse-Proxy Gateway

Keeps the DeepSeek key on the server so that the APK **contains no third-party keys at all**.

```
Mobile app ──X-ST-Token: st:xxxx──▶ This gateway ──Authorization: Bearer <real key>──▶ api.deepseek.com
                                        │
                                        └─ Model whitelist / rate limiting / daily quota / token revocation
```

## Why do it this way

With a direct connection, once `sk-...` is inside the APK or on a user's phone, it has effectively been given away:

| Leak channel | Direct connection | Through the gateway |
|---|---|---|
| Decompiling the APK | If hard-coded → **key exposed directly** | Only the gateway URL |
| Exporting SharedPreferences via root / backup | Plaintext key obtainable | Only the device token obtainable |
| User shares a screenshot/log | May reveal the key | Can only reveal the `st:` token |
| Token abuse | Cannot be limited | Quota + rate limit + one-step revocation |
| Changing the key | Requires an app release | Edit `.env` and restart |

Key point: **a token is not a key**. An attacker who obtains `st:xxxx` can only use up that token's quota (50 calls/day and 6 calls/minute by default);
they cannot obtain the DeepSeek key or switch to another model.

## Deployment

```bash
cd gateway
cp .env.example .env
# Fill in DEEPSEEK_API_KEY and ISSUE_SECRET
node server.js
```

It relies only on built-in modules of Node 18+, so **no npm install is needed** (fewer packages mean less supply-chain risk).

### Issue a token

```bash
curl -X POST http://localhost:8787/v1/admin/issue \
  -H "X-Issue-Secret: <your ISSUE_SECRET>"
# {"token":"st:9f2a...e1"}
```

The token is shown only once. The store keeps `sha256(token)`, so the plaintext never appears on disk.
Enter `st:9f2a...e1` together with the gateway address on the app's "Cloud AI credential" page.

### Revoke / replace a token

```bash
curl -X POST "http://localhost:8787/v1/admin/revoke?id=<token id>" \
  -H "X-Issue-Secret: <your ISSUE_SECRET>"
```

Tapping "Generate a new device token" in the app creates a new `st:` token locally; the old token must be revoked on the gateway
(local generation exists so the app can run with zero configuration; a production setup should instead "request a token from the gateway first, then store it locally").

### View usage

```bash
curl -H "X-Issue-Secret: <your ISSUE_SECRET>" http://localhost:8787/v1/admin/stats
# {"tokens":3,"active":2,"todayCalls":17}
```

## Endpoints

| Method | Path | Authentication | Description |
|---|---|---|---|
| `POST` | `/v1/ai/analyze` | `X-ST-Token` | Recognition; request body is the same as DeepSeek `/chat/completions` |
| `GET` | `/v1/ai/health` | `X-ST-Token` | Health check + remaining quota; consumes no tokens |
| `POST` | `/v1/admin/issue` | `X-Issue-Secret` | Issue a token |
| `POST` | `/v1/admin/revoke?id=` | `X-Issue-Secret` | Revoke a token |
| `GET` | `/v1/admin/stats` | `X-Issue-Secret` | Usage statistics |

## Self-test

```bash
node test/forward.test.js
```

No real API key is needed: the script starts a fake upstream (`test/fake-upstream.js`),
points the gateway's `UPSTREAM_OVERRIDE` at it, and then asserts 12 behaviours.
When everything passes, the last output line is `ALL PASS` and the exit code is 0.

Actual output (local machine, Node v24.20.0):

```
PASS  issue returns 201
PASS  token has st: prefix
PASS  analyze returns 200
PASS  response body passed through
PASS  upstream received exactly one call
PASS  model forced to whitelist  got deepseek-flash
PASS  client Authorization dropped  got Bearer sk-REAL-SECRET-IN-GATEWAY
PASS  extra field dropped
PASS  stream forced false
PASS  response_format pinned
PASS  quota decremented after success  left=49/50
PASS  stats counts the token
ALL PASS
```

The two most important checks: `model: "deepseek-v4-pro"` sent by the client is rewritten to `deepseek-flash`;
and the `Authorization` header inserted by the client is dropped, so the upstream sees only the gateway's own key.


## Protections provided by the gateway

1. **Model whitelist**: If the `model` sent by the client is not in `ALLOWED_MODELS`, it is forced to the first entry,
   which prevents anyone from using your key to run expensive models.
2. **Field whitelist**: Only `model / messages / temperature / max_tokens / response_format` are forwarded;
   `stream` is forced to `false`, and any extra field from the client is dropped.
3. **Client Authorization dropped**: The gateway rebuilds the upstream request headers itself so it cannot be used as a relay.
4. **Rate limiting**: Two limits, per minute and per day; exceeding either returns `429` with the specific reason.
5. **Request body limit**: 8 MB by default; anything larger gets `413` immediately, which prevents the gateway from being used to transfer large files.
6. **CORS rejects browsers**: Only `Origin: null` is allowed, so normal browser pages cannot call it directly.
7. **Only token hashes are stored**: Even if `data/tokens.json` leaks, it cannot be used directly to forge requests.

## What you still need to add (production)

- **HTTPS**: This gateway is plain HTTP. Nginx / Caddy / a cloud load balancer must be placed in front for TLS.
  Android 9+ blocks cleartext HTTP by default; relax this only for debugging.
- **Reverse-proxy rate limiting**: Add another per-IP limit at the nginx layer to block scanning.
- **IP whitelist / outbound access from mainland China**: DeepSeek needs stable outbound access; deploying in Hong Kong or on a mainland China cloud is recommended.
- **Log redaction**: This gateway logs only status codes and error messages, never the request body (which contains the photo in base64).
- **Separate tokens from administration**: In production, bind `/v1/admin/*` to the internal network or move it to a separate operations port.

## Matching settings in the app

| App setting | Value |
|---|---|
| Device token | A string starting with `st:` |
| Gateway address | `https://your-domain` (a sub-path is allowed; trailing slashes are removed automatically) |
| Model | `deepseek-flash` (must be in the server-side whitelist) |

The app's logic is simple: if the token starts with `st:`, it goes through the gateway; otherwise it is treated as a direct vendor key (with a red warning in the UI).
