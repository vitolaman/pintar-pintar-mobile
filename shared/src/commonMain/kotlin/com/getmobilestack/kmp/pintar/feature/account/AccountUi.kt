package com.getmobilestack.kmp.pintar.feature.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.X
import com.getmobilestack.kmp.pintar.account.AccountApiException
import com.getmobilestack.kmp.pintar.app.AppScope
import com.getmobilestack.kmp.pintar.app.LocalApp
import com.getmobilestack.kmp.pintar.app.userMessage
import com.getmobilestack.kmp.pintar.designsystem.BadgeTone
import com.getmobilestack.kmp.pintar.designsystem.Pp
import com.getmobilestack.kmp.pintar.designsystem.PpButton
import com.getmobilestack.kmp.pintar.designsystem.PpCard
import com.getmobilestack.kmp.pintar.designsystem.PpIconButton
import com.getmobilestack.kmp.pintar.designsystem.PpScreen
import com.getmobilestack.kmp.pintar.designsystem.PpStickyBar
import com.getmobilestack.kmp.pintar.designsystem.PpText
import com.getmobilestack.kmp.pintar.designsystem.PpTopBar
import com.getmobilestack.kmp.pintar.designsystem.pressable
import com.getmobilestack.kmp.pintar.designsystem.toneColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Busy and error state of a form submission; a 401 signs out like screen loads do. */
@Stable
class SubmitState internal constructor(private val scope: CoroutineScope, private val app: AppScope) {
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    fun launch(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                block()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (failure: Throwable) {
                if (failure is AccountApiException && failure.statusCode == 401) app.session.onUnauthorized()
                error = userMessage(failure)
            } finally {
                busy = false
            }
        }
    }
}

@Composable
fun rememberSubmit(): SubmitState {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    return remember { SubmitState(scope, app) }
}

/** Inline message card announced to screen readers; red for errors, green for confirmations. */
@Composable
fun StatusBanner(message: String?, modifier: Modifier = Modifier, success: Boolean = false) {
    AnimatedVisibility(message != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val (bg, fg) = toneColors(if (success) BadgeTone.Green else BadgeTone.Red)
        Row(
            modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(if (success) Lucide.CircleCheck else Lucide.CircleAlert, null, tint = fg, modifier = Modifier.size(20.dp))
            Text(message.orEmpty(), style = Pp.type.sm, color = fg)
        }
    }
}

/** Form page: top bar, scrolling fields and a sticky primary action that stays above the keyboard. */
@Composable
fun FormScreen(
    title: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    busy: Boolean,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    onBack: (() -> Unit)? = LocalApp.current.nav::back,
    content: @Composable ColumnScope.() -> Unit,
) {
    PpScreen(modifier) {
        Box(Modifier.fillMaxSize().imePadding()) {
            Column(Modifier.fillMaxSize()) {
                PpTopBar(title, onBack = onBack)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = content,
                )
            }
            PpStickyBar { PpButton(primaryLabel, onPrimary, Modifier.weight(1f), enabled = primaryEnabled, loading = busy) }
        }
    }
}

/** Small uppercase label above a group, as in the prototype's `.L-sec`. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    PpText(text.uppercase(), Pp.type.xsStrong, Pp.colors.text2, modifier.padding(start = 4.dp, top = 8.dp), heading = true)
}

/** Checkbox row with a large touch target. */
@Composable
fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = Pp.colors
    Row(
        modifier
            .fillMaxWidth()
            .pressable(if (enabled) ({ onCheckedChange(!checked) }) else null, role = Role.Checkbox, label = label)
            .semantics { stateDescription = if (checked) "Dicentang" else "Tidak dicentang" }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(8.dp))
                .background(if (checked) c.primary else Color.Transparent)
                .border(1.5.dp, if (checked) c.primary else c.border, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
        Text(label, style = Pp.type.sm, color = c.text, modifier = Modifier.weight(1f))
    }
}

/** Document picker row: tinted upload tile, chosen file name, clear button. */
@Composable
fun FilePickRow(
    title: String,
    hint: String,
    fileName: String?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector = Lucide.Upload,
) {
    val c = Pp.colors
    val chosen = fileName != null
    PpCard(modifier.fillMaxWidth(), onClick = if (enabled) onPick else null, onClickLabel = if (chosen) "Ganti $title" else "Pilih $title", padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val (bg, fg) = toneColors(if (chosen) BadgeTone.Green else BadgeTone.Blue)
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
                Icon(if (chosen) Lucide.CircleCheck else icon, null, tint = fg, modifier = Modifier.size(21.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Pp.type.bodyStrong, color = c.text)
                Text(fileName ?: hint, style = Pp.type.sm, color = if (chosen) c.success else c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (chosen && enabled) PpIconButton(Lucide.X, "Hapus $title", onClear, size = 36.dp, tint = c.text3)
        }
    }
}
