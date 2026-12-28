package vn.com.misa.watermark.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.com.misa.watermark.R

/** Kích thước đi kèm chữ thì to theo cỡ chữ của máy, chặn trên để không vỡ bố cục. */
@Composable
fun Dp.scaledWithFont(max: Float = 1.5f): Dp = this * LocalDensity.current.fontScale.coerceIn(1f, max)

/** Màn hình thấp (điện thoại xoay ngang). */
@Composable
fun isShortWindow() = LocalConfiguration.current.screenHeightDp < 480

@Composable
fun AppIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, description: String? = null, tint: Color = LocalContentColor.current) =
    Icon(painterResource(id), description, modifier, tint)

/** Nền màu loang nhẹ (xanh dương, xanh ngọc, tím nhạt) đặt sau mọi màn. */
@Composable
fun AmbientBackground(content: @Composable BoxScope.() -> Unit) {
    val palette = LocalPalette.current
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(palette.background))
            val base = maxOf(size.width, size.height)
            fun blob(color: Color, diameter: Float, x: Float, y: Float) {
                val center = Offset(size.width * x, size.height * y)
                val radius = base * diameter * 0.72f
                drawCircle(
                    Brush.radialGradient(0f to color, 0.35f to color.copy(alpha = color.alpha * 0.8f), 1f to color.copy(alpha = 0f), center = center, radius = radius),
                    radius, center,
                )
            }
            blob(palette.blobs[0], 0.62f, 0.05f, 0.06f)
            blob(palette.blobs[1], 0.55f, 0.98f, 0.30f)
            blob(palette.blobs[2], 0.66f, 0.20f, 0.82f)
            blob(palette.blobs[3], 0.45f, 0.92f, 0.95f)
        },
        content = content,
    )
}

/** Thẻ kính bo góc: nền trong mờ, viền sáng ở góc trên trái. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, spacing: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(palette.card)
            .border(BorderStroke(1.dp, Brush.linearGradient(palette.cardBorder)), shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing), content = content,
    )
}

fun Modifier.dashedBorder(color: Color, radius: Dp) = drawBehind {
    val width = 1.5.dp.toPx()
    drawRoundRect(
        color, Offset(width / 2, width / 2), Size(size.width - width, size.height - width), CornerRadius(radius.toPx()),
        Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
    )
}

/** Nút chính hình viên thuốc, nền dải màu băng watermark MISA. */
@Composable
fun BrandButton(text: String, @DrawableRes icon: Int, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val content = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val fill = if (enabled) Brand.gradient else Brush.linearGradient(List(2) { MaterialTheme.colorScheme.surfaceContainerHighest })
    Row(
        modifier.widthIn(max = Layout.actionWidth).fillMaxWidth()
            .shadow(if (enabled) 8.dp else 0.dp, CircleShape, ambientColor = Brand.Accent, spotColor = Brand.Accent)
            .clip(CircleShape).background(fill)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 54.dp).padding(horizontal = 20.dp, vertical = 12.dp),
        Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        AppIcon(icon, tint = content)
        Text(text, color = content, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

/** Thanh trên: logo MISA đủ khẩu hiệu ở hai tab chính, hoặc nút quay lại + tiêu đề ở màn con. */
@Composable
fun TopBar(title: String? = null, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Box(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .heightIn(min = 56.dp),
    ) {
        if (onBack != null) {
            IconButton(onBack, Modifier.align(Alignment.CenterStart).padding(start = 4.dp).size(48.dp)) {
                AppIcon(R.drawable.ic_arrow_left, description = stringResource(R.string.back))
            }
        }
        if (title == null) {
            Image(
                painterResource(R.drawable.misa_logo_full), stringResource(R.string.logo_description),
                Modifier.align(Alignment.Center).height(38.dp),
            )
        } else {
            Text(
                title, Modifier.align(Alignment.Center).padding(horizontal = 60.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp), content = actions)
    }
}

/** Khung màn con: thanh trên, nội dung cuộn căn giữa trên máy tính bảng, thanh nút ghim đáy (nếu có). */
@Composable
fun SubScreen(
    title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}, bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AmbientBackground {
        Column(modifier.fillMaxSize().imePadding()) {
            TopBar(title, onBack, actions)
            ScrollBody(Modifier.weight(1f), maxWidth = 640.dp, bottomInset = bottom == null, content = content)
            if (bottom != null) Box(
                Modifier.fillMaxWidth().background(LocalPalette.current.bar)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                Alignment.Center,
            ) { bottom() }
        }
    }
}

@Composable
fun ScrollBody(modifier: Modifier, maxWidth: Dp = Layout.readableWidth, bottomInset: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val sides = if (bottomInset) WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom else WindowInsetsSides.Horizontal
    Box(modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = maxWidth).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(sides))
                .padding(start = Layout.screenPadding, end = Layout.screenPadding, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp), content = content,
        )
    }
}

@Composable
fun SectionTitle(text: String) = Text(
    text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
)

@Composable
fun Hint(text: String, modifier: Modifier = Modifier, align: TextAlign? = null) = Text(
    text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align,
)

@Composable
fun TextAction(text: String, @DrawableRes icon: Int, onClick: () -> Unit, danger: Boolean = false) {
    val color = if (danger) MaterialTheme.colorScheme.error else LocalPalette.current.accentText
    TextButton(onClick, Modifier.heightIn(min = 48.dp)) {
        AppIcon(icon, Modifier.size(20.dp), tint = color)
        Text(text, Modifier.padding(start = 8.dp), color = color)
    }
}

/** Ảnh watermark nằm trên nền caro để nhìn rõ phần trong suốt. */
@Composable
fun WatermarkThumbnail(image: Bitmap?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.clip(shape).background(Color.White).drawBehind {
            val square = 6.dp.toPx()
            for (row in 0..(size.height / square).toInt()) for (column in 0..(size.width / square).toInt()) {
                if ((row + column) % 2 == 0) drawRect(Color.Gray.copy(alpha = 0.18f), Offset(column * square, row * square), Size(square, square))
            }
        }.border(1.dp, LocalPalette.current.hairline, shape),
        Alignment.Center,
    ) {
        if (image != null) Image(image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else AppIcon(R.drawable.ic_photo, tint = Color.Gray)
    }
}

/** Nút chọn ảnh watermark từ thư viện ảnh hoặc từ Tệp. */
@Composable
fun PickWatermarkButton(text: String, @DrawableRes icon: Int, onPicked: (Uri) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(onPicked) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(onPicked) }
    Box {
        TextAction(text, icon, { open = true })
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text(stringResource(R.string.pick_from_gallery)) }, {
                open = false
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, leadingIcon = { AppIcon(R.drawable.ic_photo) })
            DropdownMenuItem({ Text(stringResource(R.string.pick_from_files)) }, {
                open = false
                files.launch(arrayOf("image/*"))
            }, leadingIcon = { AppIcon(R.drawable.ic_folder) })
        }
    }
}
