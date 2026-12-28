package vn.com.misa.watermark.ui

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import android.util.Size as PixelBox
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.com.misa.watermark.AppViewModel
import vn.com.misa.watermark.R
import vn.com.misa.watermark.ShareReceiver
import vn.com.misa.watermark.core.ExportOptions
import vn.com.misa.watermark.core.Preview
import vn.com.misa.watermark.data.ExportOutput
import vn.com.misa.watermark.data.ExportPhase
import vn.com.misa.watermark.data.ExportState
import vn.com.misa.watermark.data.PhotoPreview
import vn.com.misa.watermark.data.userMessage

/** Xem lớn đúng như khi xuất (cùng hàm ghép watermark). Vuốt ngang sang ảnh khác, chụm hoặc chạm đúp để phóng. */
@Composable
fun PreviewScreen(vm: AppViewModel, index: Int, onBack: () -> Unit) {
    val photos by vm.photos.items.collectAsStateWithLifecycle()
    LaunchedEffect(photos.isEmpty()) { if (photos.isEmpty()) onBack() }
    if (photos.isEmpty()) return
    val pager = rememberPagerState(index.coerceIn(photos.indices)) { photos.size }
    var zoomed by remember { mutableStateOf(false) }
    val current = pager.currentPage.coerceIn(photos.indices)

    // Nền đen: chữ trên thanh trạng thái phải sáng dù máy đang ở chế độ sáng.
    val window = LocalActivity.current?.window
    val view = LocalView.current
    DisposableEffect(window) {
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.isAppearanceLightStatusBars ?: false
        bars?.isAppearanceLightStatusBars = false
        onDispose { bars?.isAppearanceLightStatusBars = before }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos[it].uri }, userScrollEnabled = !zoomed) { page ->
            PreviewPage(vm, photos[page].uri, page + 1, onZoom = { if (page == pager.currentPage) zoomed = it })
        }
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            RoundButton(R.drawable.ic_arrow_left, stringResource(R.string.back), onBack)
            Text(
                "${current + 1}/${photos.size}",
                Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
                Color.White, style = MaterialTheme.typography.labelLarge,
            )
            RoundButton(R.drawable.ic_trash, stringResource(R.string.preview_remove)) { vm.photos.remove(photos[current].uri) }
        }
    }
}

@Composable
private fun RoundButton(icon: Int, description: String, onClick: () -> Unit) =
    IconButton(onClick, Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape)) {
        AppIcon(icon, description = description, tint = Color.White)
    }

@Composable
private fun PreviewPage(vm: AppViewModel, uri: Uri, number: Int, onZoom: (Boolean) -> Unit) {
    val result by produceState<Result<Preview>?>(null, uri) { value = vm.preview(uri) }
    val settings by vm.settings.state.collectAsStateWithLifecycle()
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    fun zoomTo(newScale: Float, newOffset: Offset) {
        scale = newScale.coerceIn(1f, 6f)
        val limit = Offset(box.width * (scale - 1) / 2, box.height * (scale - 1) / 2)
        offset = Offset(newOffset.x.coerceIn(-limit.x, limit.x), newOffset.y.coerceIn(-limit.y, limit.y))
        onZoom(scale > 1f)
    }
    val transform = rememberTransformableState { zoom, pan, _ -> zoomTo(scale * zoom, offset + pan) }
    val preview = result?.getOrNull()

    Box(Modifier.fillMaxSize().onSizeChanged { box = it }, Alignment.Center) {
        when {
            preview != null -> Image(
                preview.image.asImageBitmap(), stringResource(R.string.preview_description, number),
                Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { tap ->
                            val target = if (scale > 1f) 1f else 3f
                            zoomTo(target, (Offset(size.width / 2f, size.height / 2f) - tap) * (target - 1))
                        })
                    }
                    .transformable(transform, canPan = { scale > 1f })
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
            )
            result != null -> Text(result?.exceptionOrNull()?.userMessage(LocalContext.current).orEmpty(), Modifier.padding(32.dp), Color.White, textAlign = TextAlign.Center)
            else -> CircularProgressIndicator(color = Color.White)
        }
        if (preview != null) Column(
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 10.dp),
            Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.preview_size, preview.exportSize.width, preview.exportSize.height, settings.options.dpi),
                color = Color.White, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            )
            if (preview.watermarkScale > 1.5) Text(
                stringResource(R.string.preview_enlarged, preview.watermarkScale),
                color = Color(0xFFFFD28A), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            )
        }
    }
}

private val WIDTH_PRESETS = listOf(1080, 1600, 2048, 3000, 4000)
private val DPI_PRESETS = listOf(72, 96, 150, 300)

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val settings by vm.settings.state.collectAsStateWithLifecycle()
    val options = settings.options
    fun change(new: ExportOptions) = vm.settings.set(settings.copy(options = new))

    SubScreen(stringResource(R.string.settings_title), onBack) {
        GlassCard {
            SectionTitle(stringResource(R.string.width))
            NumberChoice(
                options.targetWidth, WIDTH_PRESETS, ExportOptions.WIDTH_RANGE, "px", 2048, noneLabel = stringResource(R.string.width_original),
            ) { change(options.copy(targetWidth = it)) }
            if (options.targetWidth != null) SwitchRow(stringResource(R.string.upscale), options.allowUpscale) { change(options.copy(allowUpscale = it)) }
            Hint(
                stringResource(R.string.width_hint),
            )
        }
        GlassCard {
            SectionTitle(stringResource(R.string.dpi))
            NumberChoice(options.dpi, DPI_PRESETS, ExportOptions.DPI_RANGE, "DPI", 300) { change(options.copy(dpi = it ?: 72)) }
            Hint(
                stringResource(R.string.dpi_hint),
            )
        }
        GlassCard {
            SectionTitle(stringResource(R.string.quality))
            Text("JPEG ${options.qualityPercent}%", style = MaterialTheme.typography.bodyLarge)
            Slider(options.quality.toFloat(), { change(options.copy(quality = (it * 20).roundToInt() / 20.0)) }, valueRange = 0.6f..1f, steps = 7)
            Hint(stringResource(R.string.quality_hint))
        }
        GlassCard {
            SwitchRow(stringResource(R.string.auto_save), settings.saveToGallery) { vm.settings.set(settings.copy(saveToGallery = it)) }
            Hint(stringResource(R.string.auto_save_hint))
        }
        LanguageCard()
    }
}

/** Mở cài đặt ngôn ngữ của hệ thống. Từ Android 13 chọn được ngôn ngữ riêng cho từng app. */
@Composable
private fun LanguageCard() {
    val context = LocalContext.current
    val perApp = Build.VERSION.SDK_INT >= 33
    GlassCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                val intent = if (perApp) Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
                else Intent(Settings.ACTION_LOCALE_SETTINGS)
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.language), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Hint(stringResource(R.string.language_name))
            AppIcon(R.drawable.ic_chevron_right, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Hint(stringResource(if (perApp) R.string.language_hint else R.string.language_hint_device))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Chips(values: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (value in values) FilterChip(value == selected, { onSelect(value) }, { Text(label(value)) })
    }
}

/** Các mức có sẵn + "Tuỳ chỉnh" kèm ô nhập. Chỉ ghi nhận số nằm trong [range]. */
@Composable
private fun NumberChoice(value: Int?, presets: List<Int>, range: IntRange, unit: String, customDefault: Int, noneLabel: String? = null, onChange: (Int?) -> Unit) {
    val none = 0
    val customKey = -1
    var custom by rememberSaveable { mutableStateOf(value != null && value !in presets) }
    var text by rememberSaveable { mutableStateOf((value ?: customDefault).toString()) }
    // Chỉ ghi khi gõ xong: xoá "2048" còn "204" rồi thoát không được thành 204 px giữa chừng.
    var editing by rememberSaveable { mutableStateOf(false) }
    val latest by rememberUpdatedState(value to onChange)
    fun commit() {
        if (!editing) return
        editing = false
        val (current, change) = latest
        val number = text.toIntOrNull()?.takeIf { it in range }
        if (number != null) change(number) else text = (current ?: customDefault).toString()
    }
    DisposableEffect(Unit) { onDispose { commit() } }
    Chips(
        (if (noneLabel != null) listOf(none) else emptyList()) + presets + customKey,
        if (custom) customKey else value ?: none,
        { when (it) { none -> noneLabel.orEmpty(); customKey -> stringResource(R.string.custom); else -> if (unit == "px") "$it px" else "$it" } },
    ) {
        custom = it == customKey
        editing = false
        when (it) {
            none -> onChange(null)
            customKey -> { text = (value ?: customDefault).toString(); onChange(value ?: customDefault) }
            else -> onChange(it)
        }
    }
    if (custom) {
        val valid = text.toIntOrNull()?.takeIf { it in range } != null
        val focus = LocalFocusManager.current
        OutlinedTextField(
            text,
            { input ->
                text = input.filter(Char::isDigit).take(5)
                editing = true
            },
            Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) commit() }, singleLine = true, isError = !valid, suffix = { Text(unit) },
            supportingText = { Text(if (valid) stringResource(R.string.number_allowed, range.first, range.last) else stringResource(R.string.number_invalid, range.first, range.last, value ?: customDefault)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        )
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, null)
    }
}

@Composable
fun ExportScreen(vm: AppViewModel, onBack: () -> Unit) {
    val state by vm.exporter.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    var confirmStop by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf<(() -> Unit)?>(null) }

    // Hệ thống đóng app rồi khôi phục đúng màn này: không còn kết quả để hiện.
    LaunchedEffect(state.phase) { if (state.phase == ExportPhase.IDLE) onBack() }

    // Giữ màn hình sáng khi đang xuất để máy không tự khoá giữa chừng.
    DisposableEffect(state.isRunning) {
        view.keepScreenOn = state.isRunning
        onDispose { view.keepScreenOn = false }
    }
    val atRisk = state.unsavedCount > 0 && !state.shared
    fun leave(action: () -> Unit) {
        val close = { action(); vm.exporter.close(); onBack() }
        if (atRisk) confirmLeave = close else close()
    }
    BackHandler { if (state.isRunning) confirmStop = true else leave {} }

    SubScreen(
        if (state.isRunning) stringResource(R.string.exporting) else stringResource(R.string.result),
        onBack = if (state.isRunning) null else ({ leave {} }),
        actions = {
            if (state.isRunning) TextButton(vm.exporter::cancel, enabled = state.phase == ExportPhase.RUNNING) {
                Text(if (state.phase == ExportPhase.RUNNING) stringResource(R.string.stop) else stringResource(R.string.stopping))
            }
        },
        bottom = if (state.isRunning) null else {
            {
                val shareButton: @Composable (Modifier) -> Unit = {
                    if (state.outputs.isNotEmpty()) BrandButton(pluralStringResource(R.plurals.share_count, state.outputs.size, state.outputs.size), R.drawable.ic_share_3, { share(context, state, vm) }, it)
                }
                val nextButton: @Composable () -> Unit = {
                    TextAction(stringResource(R.string.done_new_batch), R.drawable.ic_photo_plus, { leave { vm.photos.clear() } })
                }
                if (isShortWindow()) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    nextButton()
                    shareButton(Modifier.weight(1f, fill = false))
                } else Column(Modifier.widthIn(max = Layout.actionWidth), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    shareButton(Modifier)
                    nextButton()
                }
            }
        },
    ) {
        if (state.isRunning) Running(state) else Finished(vm, state, onKeep = { uris -> leave { vm.photos.keepOnly(uris) } })
    }
    if (confirmStop && state.isRunning) AlertDialog(
        { confirmStop = false },
        { TextButton({ confirmStop = false; vm.exporter.cancel() }) { Text(stringResource(R.string.stop_confirm), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmStop = false }) { Text(stringResource(R.string.stop_continue)) } },
        title = { Text(stringResource(R.string.stop_title)) }, text = { Text(stringResource(R.string.stop_message)) },
    )
    confirmLeave?.let { action ->
        AlertDialog(
            { confirmLeave = null },
            { TextButton({ confirmLeave = null; action() }) { Text(stringResource(R.string.leave_close), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ confirmLeave = null }) { Text(stringResource(R.string.leave_stay)) } },
            title = { Text(pluralStringResource(R.plurals.leave_title, state.unsavedCount, state.unsavedCount)) },
            text = { Text(stringResource(R.string.leave_message)) },
        )
    }
}

@Composable
private fun Running(state: ExportState) {
    val progress by animateFloatAsState(state.completed.toFloat() / maxOf(1, state.total), label = "progress")
    val track = LocalPalette.current.hairline
    val res = LocalResources.current
    GlassCard {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp).size(150.dp.scaledWithFont()), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = Stroke(12.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val box = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), box, style = stroke)
                if (progress > 0) drawArc(Brush.sweepGradient(listOf(Brand.Green, Brand.Teal, Brand.Accent, Brand.Green)), -90f, 360 * progress, false, Offset(inset, inset), box, style = stroke)
            }
            Column(
                Modifier.clearAndSetSemantics { contentDescription = res.getString(R.string.progress_description, state.completed, state.total) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("${state.completed}/${state.total}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Hint(stringResource(R.string.progress_unit))
            }
        }
        Hint(if (state.phase == ExportPhase.STOPPING) stringResource(R.string.stopping_hint) else stringResource(R.string.background_hint), Modifier.fillMaxWidth().padding(vertical = 12.dp), TextAlign.Center)
    }
}

/** Dải ảnh vừa xuất; chạm để mở bằng app xem ảnh của máy và kiểm tra trước khi gửi. */
@Composable
private fun OutputStrip(outputs: List<ExportOutput>, vm: AppViewModel) {
    val res = LocalResources.current
    val context = LocalContext.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        itemsIndexed(outputs, key = { _, it -> it.name }) { i, output ->
            val image by produceState<Bitmap?>(null, output.uri) {
                value = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.loadThumbnail(output.uri, PixelBox(240, 240), null)
                    } catch (_: Exception) {
                        null
                    }
                }
            }
            Box(
                Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(LocalPalette.current.hairline)
                    .clickable(role = Role.Button) {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW).setDataAndType(output.uri, "image/jpeg").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                            )
                        } catch (_: ActivityNotFoundException) {
                            vm.show(res.getString(R.string.no_viewer))
                        }
                    }
                    .semantics { contentDescription = res.getString(R.string.output_open_description, i + 1) },
            ) { image?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
        }
    }
}

@Composable
private fun Finished(vm: AppViewModel, state: ExportState, onKeep: (Set<Uri>) -> Unit) {
    val wantsGallery = vm.settings.state.collectAsStateWithLifecycle().value.saveToGallery
    val ok = state.failures.isEmpty() && state.phase == ExportPhase.FINISHED && !(wantsGallery && state.unsavedCount > 0)
    val context = LocalContext.current
    GlassCard {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Box(
                Modifier.size(88.dp).background(if (ok) Brush.linearGradient(listOf(Brand.Green, Brand.Teal)) else SolidColor(Brand.Warning), CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                Alignment.Center,
            ) { AppIcon(if (ok) R.drawable.ic_check else R.drawable.ic_exclamation_mark, Modifier.size(44.dp), tint = Color.White) }
            Text(stringResource(R.string.exported_count, state.outputs.size, state.total), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (state.outputs.isNotEmpty()) Hint(stringResource(R.string.total_size, Formatter.formatShortFileSize(context, state.totalBytes)))
            if (state.phase == ExportPhase.CANCELLED) Hint(stringResource(R.string.cancelled_hint), align = TextAlign.Center)
            if (state.savedCount > 0) Hint(pluralStringResource(R.plurals.saved_count, state.savedCount, state.savedCount), align = TextAlign.Center)
            if (state.outputs.isNotEmpty()) OutputStrip(state.outputs, vm)
            if (state.unsavedCount > 0) {
                Hint(pluralStringResource(R.plurals.unsaved_count, state.unsavedCount, state.unsavedCount), align = TextAlign.Center)
                if (state.isSaving) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                else TextAction(stringResource(R.string.save_remaining), R.drawable.ic_download, vm.exporter::saveRemaining)
            }
        }
    }
    // Mở lại app sau khi bị vuốt đi thì danh sách ảnh đã trống, không còn gì để giữ.
    val listed = vm.photos.items.collectAsStateWithLifecycle().value.map { it.uri }
    val unfinished = state.unfinished.filter { it in listed }.toSet()
    if (unfinished.isNotEmpty()) TextAction(pluralStringResource(R.plurals.keep_unfinished, unfinished.size, unfinished.size), R.drawable.ic_refresh, { onKeep(unfinished) })
    if (state.failures.isNotEmpty()) GlassCard(spacing = 8.dp) {
        val previews = remember { vm.photos.items.value.associate { it.uri to (it.preview as? PhotoPreview.Ready)?.image } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_alert_triangle, tint = Brand.Warning)
            SectionTitle(pluralStringResource(R.plurals.failure_count, state.failures.size, state.failures.size))
        }
        for (failure in state.failures) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            previews[failure.photo]?.let {
                Image(it.asImageBitmap(), null, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            }
            Hint(if (failure.index > 0) stringResource(R.string.failure_line, failure.index, failure.message) else failure.message)
        }
    }
}

private fun share(context: Context, state: ExportState, vm: AppViewModel) {
    try {
        val uris = ArrayList(state.outputs.map { it.uri })
        val intent = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/jpeg"
            if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0]) else putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            clipData = ClipData.newUri(context.contentResolver, context.getString(R.string.share_clip_label), uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // Chỉ tính là đã chia sẻ khi người dùng thật sự chọn một app, không phải khi mở bảng rồi huỷ.
        val chosen = PendingIntent.getBroadcast(
            context, 0, Intent(context, ShareReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        context.startActivity(Intent.createChooser(intent, null, chosen.intentSender))
    } catch (_: Exception) {
        vm.show(context.getString(R.string.share_failed))
    }
}
