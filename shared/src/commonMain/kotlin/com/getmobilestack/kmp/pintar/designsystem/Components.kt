package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star

/* ---------------- Modifiers ---------------- */

/** Blue-tinted soft shadow of design B cards (`0 14px 34px -18px`). */
fun Modifier.ppShadow(shape: Shape, colors: PpColors, elevation: Dp = 14.dp): Modifier =
    if (colors.isDark) this else shadow(elevation, shape, clip = false, ambientColor = colors.shadow, spotColor = colors.shadow)

/** Press feedback: scales to 0.97 with a spring, like the prototype's `.tap:active`. */
@Composable
fun Modifier.pressable(
    onClick: (() -> Unit)?,
    // Nullable like `clickable`'s: with a plain Role, Kotlin/Native 2.0.21 generates invalid code and iOS does not link.
    role: Role? = Role.Button,
    label: String? = null,
    enabled: Boolean = true,
): Modifier {
    if (onClick == null) return this
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = role, onClickLabel = label, onClick = onClick)
}

/* ---------------- Text helpers ---------------- */

@Composable
fun PpText(
    text: String,
    style: TextStyle = Pp.type.body,
    color: Color = Pp.colors.text,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    heading: Boolean = false,
) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = if (heading) modifier.semantics { heading() } else modifier,
    )
}

/* ---------------- Buttons ---------------- */

enum class PpButtonVariant { Primary, Secondary, Soft, Ghost, Danger, OnHero }

@Composable
fun PpButton(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PpButtonVariant = PpButtonVariant.Primary,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    small: Boolean = false,
    contentDescription: String? = null,
    iconTint: Color? = null,
) {
    val c = Pp.colors
    val shape = PpShapes.button
    val (bg, fg, border) = when (variant) {
        PpButtonVariant.Primary -> Triple<Brush?, Color, Color?>(c.primaryGradient, Color.White, null)
        PpButtonVariant.Secondary -> Triple(Brush.linearGradient(listOf(c.surface, c.surface)), c.text, c.border)
        PpButtonVariant.Soft -> Triple(Brush.linearGradient(listOf(c.primarySoft, c.primarySoft)), c.primary, null)
        PpButtonVariant.Ghost -> Triple(null, c.primary, null)
        PpButtonVariant.Danger -> Triple(Brush.linearGradient(listOf(c.dangerSoft, c.dangerSoft)), c.danger, null)
        PpButtonVariant.OnHero -> Triple(Brush.linearGradient(listOf(Color.White, Color.White)), Color(0xFF1D4ED8), null)
    }
    val alpha = if (enabled) 1f else 0.5f
    Row(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .then(if (variant == PpButtonVariant.Primary && enabled) Modifier.ppShadow(shape, c, 10.dp) else Modifier)
            .clip(shape)
            .then(if (bg != null) Modifier.background(bg) else Modifier)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .pressable(if (enabled && !loading) onClick else null, label = text ?: contentDescription)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            .heightIn(min = if (small) 40.dp else 50.dp)
            .padding(horizontal = if (text == null) 12.dp else if (small) 14.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
        } else {
            icon?.let { Icon(it, null, tint = iconTint ?: fg, modifier = Modifier.size(if (small) 16.dp else 18.dp)) }
            text?.let { Text(it, style = if (small) Pp.type.smStrong else Pp.type.button, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            trailingIcon?.let { Icon(it, null, tint = fg, modifier = Modifier.size(18.dp)) }
        }
    }
}

/** Round icon button; `glass` is the translucent variant used over images and the hero gradient. */
@Composable
fun PpIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    tint: Color? = null,
    badge: Int? = null,
    size: Dp = 42.dp,
) {
    val c = Pp.colors
    Box(modifier.size(size)) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .then(if (glass) Modifier.background(Color.White.copy(alpha = 0.18f)).border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape) else Modifier)
                .pressable(onClick, label = contentDescription)
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = tint ?: if (glass) Color.White else c.text, modifier = Modifier.size(22.dp))
        }
        if (badge != null && badge > 0) {
            // Round for one digit, a pill for "12" or "99+", like the web's counters.
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = 4.dp).defaultMinSize(minWidth = 18.dp).height(18.dp)
                    .clip(CircleShape).background(c.danger).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) { Text(formatBadgeCount(badge), style = Pp.type.xsStrong, color = Color.White, maxLines = 1) }
        }
    }
}

/* ---------------- Chips and badges ---------------- */

@Composable
fun PpChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = Pp.colors
    val bg by animateColorAsState(if (selected) c.primary else c.surface, label = "chip")
    val fg by animateColorAsState(if (selected) Color.White else c.text, label = "chipText")
    Row(
        modifier
            .then(if (selected) Modifier.ppShadow(PpShapes.chip, c, 8.dp) else Modifier)
            .clip(PpShapes.chip)
            .background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, c.border, PpShapes.chip))
            .pressable(onClick, role = Role.Tab, label = label)
            .semantics { this.contentDescription = label + if (selected) ", dipilih" else "" }
            .height(38.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon?.let { Icon(it, null, tint = fg, modifier = Modifier.size(16.dp)) }
        Text(label, style = Pp.type.smStrong, color = fg, maxLines = 1)
    }
}

enum class BadgeTone { Neutral, Blue, Green, Red, Amber, Purple, Solid, Live, OnImage }

@Composable
fun PpBadge(text: String, tone: BadgeTone = BadgeTone.Neutral, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    val c = Pp.colors
    val (bg, fg) = when (tone) {
        BadgeTone.Neutral -> c.surface2 to c.text2
        BadgeTone.Blue -> c.primarySoft to c.primary
        BadgeTone.Green -> c.successSoft to c.success
        BadgeTone.Red -> c.dangerSoft to c.danger
        BadgeTone.Amber -> c.warningSoft to c.warning
        BadgeTone.Purple -> c.purpleSoft to c.purple
        BadgeTone.Solid -> c.primary to Color.White
        BadgeTone.Live -> Color(0xFFDC2626) to Color.White
        BadgeTone.OnImage -> Color.White.copy(alpha = 0.92f) to Color(0xFF0F172A)
    }
    Row(
        modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon?.let { Icon(it, null, tint = fg, modifier = Modifier.size(12.dp)) }
        Text(text, style = Pp.type.xsStrong, color = fg, maxLines = 1)
    }
}

/* ---------------- Surfaces ---------------- */

@Composable
fun PpCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    shape: Shape = PpShapes.card,
    padding: PaddingValues = PaddingValues(16.dp),
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val c = Pp.colors
    Box(
        modifier
            .ppShadow(shape, c)
            .clip(shape)
            .background(color ?: c.surface)
            .then(if (c.isDark) Modifier.border(1.dp, c.border, shape) else Modifier)
            .pressable(onClick, label = onClickLabel)
            .padding(padding),
    ) { content() }
}

/** Two-line list row with an optional tinted icon tile, as in the prototype's `.row`. */
@Composable
fun PpListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: BadgeTone = BadgeTone.Blue,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = Pp.colors
    Row(
        modifier.fillMaxWidth().pressable(onClick, label = title).padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            leading != null -> leading()
            icon != null -> {
                val (bg, fg) = toneColors(tone)
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = fg, modifier = Modifier.size(19.dp))
                }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Pp.type.bodyStrong, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = Pp.type.sm, color = c.text2, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
        trailing?.invoke(this)
        if (trailing == null && onClick != null && showChevron) {
            Icon(Lucide.ChevronRight, null, tint = c.text3, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun toneColors(tone: BadgeTone): Pair<Color, Color> {
    val c = Pp.colors
    return when (tone) {
        BadgeTone.Green -> c.successSoft to c.success
        BadgeTone.Red, BadgeTone.Live -> c.dangerSoft to c.danger
        BadgeTone.Amber -> c.warningSoft to c.warning
        BadgeTone.Purple -> c.purpleSoft to c.purple
        BadgeTone.Neutral -> c.surface2 to c.text2
        else -> c.primarySoft to c.primary
    }
}

/** Groups rows in one rounded card with hairline dividers. */
@Composable
fun PpGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    PpCard(modifier.fillMaxWidth(), padding = PaddingValues(vertical = 4.dp)) { Column { content() } }
}

@Composable
fun PpDivider(modifier: Modifier = Modifier, inset: Dp = 66.dp) {
    Box(modifier.fillMaxWidth().padding(start = inset).height(1.dp).background(Pp.colors.border))
}

@Composable
fun PpSectionHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 24.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            PpText(title, Pp.type.h2.copy(fontSize = Pp.type.h3.fontSize.times(1.1f)), heading = true)
            subtitle?.let { PpText(it, Pp.type.sm, Pp.colors.text2) }
        }
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = Pp.type.smStrong,
                color = Pp.colors.primary,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onAction).padding(8.dp),
            )
        }
    }
}

@Composable
fun PpEmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = Pp.colors
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(c.primarySoft), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(4.dp))
        PpText(title, Pp.type.h3, heading = true)
        subtitle?.let { Text(it, style = Pp.type.sm, color = c.text2, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            PpButton(actionLabel, onAction, small = true)
        }
    }
}

/* ---------------- Data display ---------------- */

@Composable
fun PpProgress(value: Float, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val c = Pp.colors
    val animated by animateFloatAsState(value.coerceIn(0f, 1f), androidx.compose.animation.core.tween(800), label = "progress")
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(c.surface2)) {
        Box(Modifier.fillMaxWidth(animated).height(height).clip(RoundedCornerShape(50)).background(c.primaryGradient))
    }
}

@Composable
fun PpPrice(price: Double, original: Double? = null, modifier: Modifier = Modifier, style: TextStyle = Pp.type.price, color: Color = Pp.colors.primary, strikeColor: Color = Pp.colors.text3) {
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(formatPrice(price), style = style, color = color, maxLines = 1)
        if (original != null && original > price) {
            Text(formatRupiah(original), style = Pp.type.xs.copy(textDecoration = TextDecoration.LineThrough), color = strikeColor, maxLines = 1, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
fun PpRating(value: Double, count: Int? = null, modifier: Modifier = Modifier, color: Color = Pp.colors.text) {
    Row(modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(Lucide.Star, null, tint = Pp.colors.star, modifier = Modifier.size(14.dp))
        Text(formatDecimal(value), style = Pp.type.smStrong, color = color)
        count?.let { Text("($it)", style = Pp.type.xs, color = Pp.colors.text2) }
    }
}

@Composable
fun PpAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 40.dp, imageUrl: String? = null) {
    val initials = name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A)))),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUrl != null) {
            PpRemoteImage(imageUrl, null, Modifier.size(size))
        } else {
            Text(initials.ifEmpty { "?" }, style = Pp.type.smStrong.copy(fontSize = Pp.type.sm.fontSize * (size.value / 40f)), color = Color.White)
        }
    }
}

/** A stat tile: big number, label, optional tinted icon. */
@Composable
fun PpStat(value: String, label: String, modifier: Modifier = Modifier, icon: ImageVector? = null, tone: BadgeTone = BadgeTone.Blue, note: String? = null, noteTone: BadgeTone = BadgeTone.Green) {
    PpCard(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            icon?.let { Icon(it, null, tint = toneColors(tone).second, modifier = Modifier.size(22.dp)) }
            Text(value, style = Pp.type.h2, color = Pp.colors.text, maxLines = 1)
            Text(label, style = Pp.type.sm, color = Pp.colors.text2, maxLines = 2)
            note?.let { Text(it, style = Pp.type.xs, color = toneColors(noteTone).second) }
        }
    }
}

@Composable
fun PpSurfaceBorder(): BorderStroke = BorderStroke(1.dp, Pp.colors.border)

@Composable
fun HSpace(width: Dp) = Spacer(Modifier.width(width))

@Composable
fun VSpace(height: Dp) = Spacer(Modifier.height(height))
