package com.getmobilestack.kmp.pintar.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.WifiOff
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.designsystem.PpEmptyState
import kotlinx.coroutines.CancellationException

/** State of a screen's remote data. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
    data class Failed(val message: String, val unauthorized: Boolean = false) : Load<Nothing>
}

class Loaded<T>(val state: Load<T>, val retry: () -> Unit, val update: ((T) -> T) -> Unit)

/**
 * Loads [block] when [keys] change and exposes retry and local update. A 401 signs the user out through
 * [LocalApp]'s session, so screens never keep showing data for an expired token.
 */
@Composable
fun <T> rememberLoad(vararg keys: Any?, block: suspend () -> T): Loaded<T> {
    val app = LocalApp.current
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember(*keys) { mutableStateOf<Load<T>>(Load.Loading) }
    LaunchedEffect(*keys, attempt) {
        if (attempt > 0 || state !is Load.Ready) state = Load.Loading
        state = try {
            Load.Ready(block())
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Throwable) {
            val unauthorized = error is AccountApiException && error.statusCode == 401
            if (unauthorized) app.session.onUnauthorized()
            Load.Failed(userMessage(error), unauthorized)
        }
    }
    return Loaded(state, retry = { attempt++ }, update = { transform -> (state as? Load.Ready<T>)?.let { state = Load.Ready(transform(it.value)) } })
}

/** Turns an exception into short Indonesian copy for the user. */
fun userMessage(error: Throwable): String = when {
    error is AccountApiException && error.statusCode == 401 -> "Sesi kamu berakhir. Silakan masuk lagi."
    error is AccountApiException && error.statusCode == 403 -> "Kamu tidak punya akses ke halaman ini."
    error is AccountApiException && error.statusCode == 404 -> "Data tidak ditemukan."
    error is AccountApiException && error.statusCode in 400..499 -> error.message ?: "Permintaan belum dapat diproses."
    error is AccountApiException -> "Server sedang bermasalah. Coba lagi sebentar lagi."
    error is IllegalArgumentException -> error.message ?: "Data belum lengkap."
    else -> "Tidak dapat terhubung. Periksa koneksi internet kamu."
}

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
            PpEmptyState(Lucide.WifiOff, "Gagal memuat", subtitle = s.message, actionLabel = "Coba Lagi", onAction = loaded.retry)
        }
        is Load.Ready -> content(s.value)
    }
}
