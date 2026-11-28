package com.getmobilestack.kmp.pintar.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import kotlin.random.Random

/** What a product card shows; built from catalog, home, promo or store data. */
data class ProductCardData(
    val id: String,
    val type: String,
    val title: String,
    val merchantName: String,
    val price: Double,
    val originalPrice: Double? = null,
    val rating: Double = 0.0,
    val imageUrl: String? = null,
) {
    val isBootcamp get() = type == "bootcamp"
    val isDigital get() = type == "digital" || type == "digital_product" || type == "produk_digital"
    val typeLabel get() = when {
        isBootcamp -> "Live"
        isDigital -> "Digital"
        else -> "Video"
    }
}

/** Design B image card: 4:5 cover, dark gradient, text on the image, type and discount badges, glass heart. */
@Composable
fun PpProductCard(
    item: ProductCardData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    compact: Boolean = false,
    onWishlist: (() -> Unit)? = null,
    wishlisted: Boolean = false,
) {
    val c = Pp.colors
    val discount = discountPercent(item.price, item.originalPrice)
    val description = buildString {
        append(item.title); append(", "); append(item.typeLabel); append(", oleh "); append(item.merchantName)
        append(", "); append(formatPrice(item.price))
        if (discount != null) append(", diskon $discount persen")
    }
    Box(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .aspectRatio(0.8f)
            .ppShadow(PpShapes.card, c)
            .clip(PpShapes.card)
            .sharedCover(item.id)
            .pressable(onClick, label = "Buka ${item.title}")
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        PpRemoteImage(item.imageUrl, null, Modifier.fillMaxSize(), whole = true)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color(0xE0050B1A))))
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PpBadge(item.typeLabel, if (item.isBootcamp) BadgeTone.Live else BadgeTone.OnImage)
            discount?.let { PpBadge("-$it%", BadgeTone.Solid) }
        }
        if (onWishlist != null) {
            PpIconButton(
                Lucide.Heart, if (wishlisted) "Hapus dari wishlist" else "Tambah ke wishlist", onWishlist,
                Modifier.align(Alignment.TopEnd).padding(8.dp), glass = true, size = 36.dp,
                tint = if (wishlisted) Color(0xFFFF4D6D) else Color.White,
            )
        }
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val meta = if (item.rating > 0) "${item.merchantName} · ★ ${formatDecimal(item.rating)}" else item.merchantName
            Text(meta, style = Pp.type.xs, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.title, style = Pp.type.title.copy(fontSize = if (compact) 14.5.sp else 16.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            PpPrice(item.price, item.originalPrice, style = Pp.type.price.copy(fontSize = if (compact) 15.sp else 17.sp), color = Color.White, strikeColor = Color.White.copy(alpha = 0.6f))
        }
    }
}

/** Compact horizontal row for search results and lists. */
@Composable
fun PpProductRow(item: ProductCardData, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Pp.colors
    Row(
        modifier.fillMaxWidth().pressable(onClick, label = "Buka ${item.title}").padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PpRemoteImage(item.imageUrl, null, Modifier.size(84.dp, 72.dp).clip(PpShapes.thumb).sharedCover(item.id))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                (if (item.isBootcamp) "● LIVE" else if (item.isDigital) "Produk Digital" else "Kelas Video") + " · " + item.merchantName,
                style = Pp.type.xs, color = if (item.isBootcamp) c.danger else c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(item.title, style = Pp.type.bodyStrong, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PpPrice(item.price, item.originalPrice, style = Pp.type.bodyStrong)
                if (item.rating > 0) PpRating(item.rating)
            }
        }
    }
}

/** Confetti burst for payment or enrolment success (design B). Plays once. */
@Composable
fun PpConfetti(modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    val pieces = remember {
        val colors = listOf(Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF8B5CF6), Color(0xFF06B6D4))
        List(70) { i -> Triple(Random.nextFloat(), Random.nextFloat() * 0.35f, colors[i % colors.size]) to (Random.nextFloat() * 540f) }
    }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2200, easing = LinearEasing)) }
    if (progress.value >= 1f) return
    Canvas(modifier.fillMaxSize().graphicsLayer { alpha = 1f - progress.value * 0.6f }) {
        pieces.forEach { (spec, spin) ->
            val (x, delay, color) = spec
            val t = ((progress.value - delay) / (1f - delay)).coerceIn(0f, 1f)
            if (t <= 0f) return@forEach
            val y = -20f + t * (size.height + 40f)
            drawContext.transform.rotate(spin * t, Offset(x * size.width, y))
            drawRect(color, Offset(x * size.width, y), Size(9.dp.toPx(), 14.dp.toPx()))
            drawContext.transform.rotate(-spin * t, Offset(x * size.width, y))
        }
    }
}
