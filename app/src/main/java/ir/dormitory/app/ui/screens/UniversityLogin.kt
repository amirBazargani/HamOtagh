package ir.dormitory.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as tr
import ir.dormitory.app.BuildConfig
import ir.dormitory.app.R
import ir.dormitory.app.data.remote.RemoteAccounts
import ir.dormitory.app.ui.*
import ir.dormitory.app.ui.viewmodel.*
import kotlinx.coroutines.suspendCancellableCoroutine
import net.openid.appauth.*
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Composable
fun UniversityLogin(state: LoginState, model: AccountModel) {
    val context = LocalContext.current.applicationContext
    val service = remember(context) { AuthorizationService(context) }
    DisposableEffect(service) { onDispose { service.dispose() } }
    var failed by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val response = result.data?.let { AuthorizationResponse.fromIntent(it) }
        if (response == null) {
            failed = true
        } else {
            model.authenticate {
                val exchange = AuthorizationService(context)
                try {
                    val token = exchange.exchange(response)
                    RemoteAccounts(BuildConfig.DORM_API).connect(token)
                } finally {
                    exchange.dispose()
                }
            }
        }
    }

    ScrollPage {
        Campus()
        Text(tr(R.string.login_title), style = MaterialTheme.typography.headlineMedium)
        Hint(tr(R.string.online_hint))
        Action(R.string.university, !state.busy) {
            failed = false
            try {
                val config = AuthorizationServiceConfiguration(
                    Uri.parse(BuildConfig.DORM_AUTH_URL), Uri.parse(BuildConfig.DORM_TOKEN_URL)
                )
                // AppAuth creates the state and a fresh PKCE verifier per request.
                val request = AuthorizationRequest.Builder(
                    config, BuildConfig.DORM_CLIENT, ResponseTypeValues.CODE,
                    Uri.parse("ir.dormitory.app:/oauth2redirect"),
                ).setScope("dorm").build()
                launcher.launch(service.getAuthorizationRequestIntent(request))
            } catch (_: Exception) {
                failed = true
            }
        }
        if (state.busy) LinearProgressIndicator()
        if (state.error != null || failed) Problem(R.string.auth_failed)
    }
}

private suspend fun AuthorizationService.exchange(response: AuthorizationResponse): String =
    suspendCancellableCoroutine { continuation ->
        performTokenRequest(response.createTokenExchangeRequest()) { result, error ->
            val token = result?.accessToken
            if (token.isNullOrBlank()) continuation.resumeWithException(error ?: IllegalStateException())
            else continuation.resume(token)
        }
    }
