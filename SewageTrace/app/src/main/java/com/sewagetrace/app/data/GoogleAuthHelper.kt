package com.sewagetrace.app.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.StringRes
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.sewagetrace.app.R

/**
 * 真实 Google 登录封装（Android Credential Manager + Google ID）。
 *
 * 使用方式：
 *  1. 在 Google Cloud Console 配置 Android Client ID（包名 com.sewagetrace.app + SHA-1）
 *     与 Web application Client ID；
 *  2. 将 Web Client ID 写入 `SewageTrace/local.properties`：
 *     `GOOGLE_WEB_CLIENT_ID=xxxx.apps.googleusercontent.com`
 *  3. 未配置时 [isConfigured] 返回 false，登录页平滑降级到演示 Google 账号选择框。
 */
sealed interface GoogleSignInResult {
    data class Success(val email: String, val displayName: String, val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class RejectedDomain(val email: String) : GoogleSignInResult
    data class Failed(@StringRes val messageRes: Int, val detail: String? = null) : GoogleSignInResult
}

object GoogleAuthHelper {

    fun isConfigured(webClientId: String?): Boolean {
        val id = webClientId?.trim().orEmpty()
        return id.isNotEmpty() && id.endsWith(".apps.googleusercontent.com")
    }

    /** 纯函数域校验，便于 JVM 单元测试 */
    fun validateGoogleAccount(email: String, displayName: String?, idToken: String): GoogleSignInResult {
        val cleanEmail = email.trim()
        if (!UmAuth.isAllowedUmDomain(cleanEmail)) {
            return GoogleSignInResult.RejectedDomain(cleanEmail)
        }
        val cleanName = displayName?.trim().orEmpty().ifBlank { cleanEmail.substringBefore('@') }
        return GoogleSignInResult.Success(cleanEmail, cleanName, idToken)
    }

    suspend fun signIn(context: Context, webClientId: String): GoogleSignInResult {
        val activity = context.findActivity()
            ?: return GoogleSignInResult.Failed(R.string.err_google_failed, "No activity context")
        val option = GetSignInWithGoogleOption.Builder(webClientId.trim()).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        return try {
            val response = CredentialManager.create(activity).getCredential(
                context = activity,
                request = request
            )
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                validateGoogleAccount(googleCred.id, googleCred.displayName, googleCred.idToken)
            } else {
                GoogleSignInResult.Failed(R.string.err_google_failed, "Unexpected credential type: ${cred.type}")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Failed(R.string.err_google_no_credential)
        } catch (e: GoogleIdTokenParsingException) {
            GoogleSignInResult.Failed(R.string.err_google_failed, e.message)
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failed(
                R.string.err_google_failed,
                e.errorMessage?.toString()?.ifBlank { e.message } ?: e.message
            )
        } catch (e: Exception) {
            GoogleSignInResult.Failed(R.string.err_google_failed, e.message)
        }
    }

    suspend fun clearSession(ctx: Context) {
        runCatching {
            CredentialManager.create(ctx).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
