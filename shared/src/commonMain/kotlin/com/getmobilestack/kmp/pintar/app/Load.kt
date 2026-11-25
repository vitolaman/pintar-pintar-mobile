package com.getmobilestack.kmp.pintar.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.WifiOff
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import kotlinx.coroutines.CancellationException

/** State of a screen's remote data. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
    /** [missingRole]: the backend says the account has no merchant or mentor record for the open workspace. */
    data class Failed(val message: String, val unauthorized: Boolean = false, val missingRole: Workspace? = null) : Load<Nothing>
}

class Loaded<T>(val state: Load<T>, val retry: () -> Unit, val update: ((T) -> T) -> Unit)

/**
 * Loads [block] when [keys] or the signed-in account change, and exposes retry and local update. Reloading on a
 * new token refreshes a screen the user returns to after signing in. An expired session is handled by the HTTP
 * client ([reportRejectedTokens]); here a 401 only marks the failure so the screen can offer sign-in.
 */
@Composable
fun <T> rememberLoad(vararg keys: Any?, block: suspend () -> T): Loaded<T> {
    val app = LocalApp.current
    val session by app.session.session.collectAsState()
    val token = session?.token
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember(*keys) { mutableStateOf<Load<T>>(Load.Loading) }
    var loadedFor by remember(*keys) { mutableStateOf(token) }
    LaunchedEffect(*keys, attempt, token) {
        if (attempt > 0 || state !is Load.Ready || loadedFor != token) state = Load.Loading
        loadedFor = token
        state = try {
            Load.Ready(block())
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            val unauthorized = error is AccountApiException && error.statusCode == 401
            // A guest never had a session, so "session ended" would be wrong for them.
            val message = if (unauthorized && token == null) "Masuk dulu untuk membuka halaman ini." else userMessage(error)
            Load.Failed(message, unauthorized, missingRole(error, app.session.workspace.value))
        }
    }
    return Loaded(state, retry = { attempt++ }, update = { transform -> (state as? Load.Ready<T>)?.let { state = Load.Ready(transform(it.value)) } })
}

private val roleNotFound = mapOf(
    Workspace.Merchant to setOf("Merchant not found"),
    Workspace.Mentor to setOf("Mentor not found", "Mentor profile not found"),
)

/** The open workspace whose role record the backend could not find (404), as the web's role guard. */
internal fun missingRole(error: Throwable, workspace: Workspace): Workspace? =
    workspace.takeIf { error is AccountApiException && error.statusCode == 404 && error.message in roleNotFound[workspace].orEmpty() }

/** Renders loading, error (with retry) or content for a [Loaded] value. */
@Composable
fun <T> LoadContent(
    loaded: Loaded<T>,
    loading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    when (val s = loaded.state) {
        Load.Loading -> loading()
        is Load.Failed -> Column(modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.Center) {
            if (s.missingRole != null) {
                RoleMissing(s.missingRole)
            } else if (s.unauthorized) {
                val app = LocalApp.current
                PpEmptyState(Lucide.LogIn, "Masuk dulu", subtitle = s.message, actionLabel = "Masuk", onAction = { app.nav.open(LoginRoute) })
            } else {
                PpEmptyState(Lucide.WifiOff, "Gagal memuat", subtitle = s.message, actionLabel = "Coba Lagi", onAction = loaded.retry)
            }
        }
        is Load.Ready -> content(s.value)
    }
}
