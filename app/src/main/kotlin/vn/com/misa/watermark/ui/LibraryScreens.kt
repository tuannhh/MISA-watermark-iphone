package vn.com.misa.watermark.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.com.misa.watermark.AppViewModel
import vn.com.misa.watermark.PickedWatermark
import vn.com.misa.watermark.R
import vn.com.misa.watermark.core.PixelSize
import vn.com.misa.watermark.core.WatermarkLayout
import vn.com.misa.watermark.core.WatermarkPosition
import vn.com.misa.watermark.core.WatermarkRenderer
import vn.com.misa.watermark.core.WatermarkSpec
import vn.com.misa.watermark.data.WatermarkTemplate

@Composable
fun LibraryTab(vm: AppViewModel, nav: NavHostController) {
    val library by vm.library.state.collectAsStateWithLifecycle()
    ScrollBody(Modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.library_title))
        for (template in library.templates) {
            TemplateCard(vm, template, template.id == library.selected?.id) { nav.navigate("edit/${template.id}") }
        }
        TextAction(stringResource(R.string.add_template), R.drawable.ic_plus, { nav.navigate("add") })
        Hint(stringResource(R.string.library_hint))
    }
}

@Composable
private fun TemplateCard(vm: AppViewModel, template: WatermarkTemplate, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    val image by rememberThumbnail(vm, template.landscapeFile)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(palette.card).border(1.dp, palette.hairline, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        WatermarkThumbnail(image, Modifier.fillMaxWidth().aspectRatio(5f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(template.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Hint(listOfNotNull(stringResource(R.string.built_in).takeIf { template.isBuiltIn }, template.summary(LocalResources.current)).joinToString(" · "))
            }
            if (selected) Text(
                stringResource(R.string.in_use), Modifier.background(Brand.Accent.copy(alpha = 0.14f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                palette.accentText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1,
            )
            AppIcon(R.drawable.ic_chevron_right, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AddWatermarkScreen(vm: AppViewModel, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var landscape by remember { mutableStateOf<PickedWatermark?>(null) }
    var portrait by remember { mutableStateOf<PickedWatermark?>(null) }
    var layout by remember { mutableStateOf(WatermarkLayout()) }
    var saving by remember { mutableStateOf(false) }
    val images by produceState<Pair<Bitmap, Bitmap?>?>(null, landscape, portrait) {
        value = landscape?.let { l ->
            withContext(Dispatchers.IO) { WatermarkRenderer.decodeThumbnail(l.data, 1600) to portrait?.let { WatermarkRenderer.decodeThumbnail(it.data, 1600) } }
        }
    }
    fun pick(uri: Uri, apply: (PickedWatermark) -> Unit) { scope.launch { vm.readWatermark(uri)?.let(apply) } }

    SubScreen(stringResource(R.string.new_template), onBack, bottom = {
        BrandButton(if (saving) stringResource(R.string.saving) else stringResource(R.string.save_template), R.drawable.ic_check, enabled = name.isNotBlank() && landscape != null && !saving, onClick = {
            val image = landscape
            if (image != null) {
                saving = true
                vm.edit(onDone = onBack) { try { add(name, image.data, portrait?.data, layout) } catch (e: Exception) { saving = false; throw e } }
            }
        })
    }) {
        GlassCard {
            SectionTitle(stringResource(R.string.template_name))
            OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text(stringResource(R.string.template_name_example)) })
        }
        GlassCard {
            SectionTitle(stringResource(R.string.image_required))
            images?.first?.let { WatermarkThumbnail(it, Modifier.fillMaxWidth().height(64.dp)) }
            PickWatermarkButton(if (landscape == null) stringResource(R.string.image_pick) else stringResource(R.string.image_pick_other), R.drawable.ic_photo_plus) { pick(it) { file -> landscape = file } }
            Hint(stringResource(R.string.image_hint, SHARP_WIDTH))
            LowResolutionNote(landscape?.width)
        }
        GlassCard {
            SectionTitle(stringResource(R.string.portrait_title))
            images?.second?.let { WatermarkThumbnail(it, Modifier.fillMaxWidth().height(64.dp)) }
            PickWatermarkButton(if (portrait == null) stringResource(R.string.portrait_add) else stringResource(R.string.image_pick_other), R.drawable.ic_plus) { pick(it) { file -> portrait = file } }
            if (portrait != null) TextAction(stringResource(R.string.portrait_remove), R.drawable.ic_trash, { portrait = null }, danger = true)
        }
        images?.let { (l, p) -> GlassCard { SectionTitle(stringResource(R.string.preview)); LayoutPreview(WatermarkSpec(l, p, layout)) } }
        GlassCard { LayoutControls(layout) { layout = it } }
    }
}

/** Sửa 1 mẫu: tên, ảnh, bản cho ảnh dọc, vị trí, độ đậm, lề. Có xem trước trực tiếp, tự lưu. */
@Composable
fun EditWatermarkScreen(vm: AppViewModel, id: String, onBack: () -> Unit) {
    val library by vm.library.state.collectAsStateWithLifecycle()
    val template = library.templates.firstOrNull { it.id == id }
    if (template == null) {
        SubScreen(stringResource(R.string.library_title), onBack) { Hint(stringResource(R.string.template_missing)) }
        return
    }
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf(template.name) }
    var layout by remember { mutableStateOf(template.layout) }
    var confirmDelete by remember { mutableStateOf(false) }
    val images by produceState<WatermarkSpec?>(null, template.landscapeFile, template.portraitFile) {
        value = try { vm.library.spec(template) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
    }
    // Tự lưu tên + bố cục. Tên rỗng thì giữ tên cũ.
    val save by rememberUpdatedState {
        val stored = vm.library.state.value.templates.firstOrNull { it.id == id }
        val newName = name.trim().ifEmpty { stored?.name.orEmpty() }
        if (stored != null && (newName != stored.name || layout != stored.layout)) vm.edit { update(id, newName, layout) }
    }
    DisposableEffect(Unit) { onDispose { save() } }
    fun pick(uri: Uri, apply: suspend vn.com.misa.watermark.data.WatermarkLibrary.(ByteArray) -> Unit) {
        scope.launch { vm.readWatermark(uri)?.let { file -> vm.edit { apply(file.data) } } }
    }

    SubScreen(template.name, onBack, bottom = {
        val selected = library.selected?.id == id
        BrandButton(if (selected) stringResource(R.string.using_template) else stringResource(R.string.use_template), R.drawable.ic_circle_check, { vm.library.select(id) }, enabled = !selected)
    }) {
        GlassCard {
            SectionTitle(stringResource(R.string.preview))
            LayoutPreview(images?.let { WatermarkSpec(it.landscape, it.portrait, layout) })
        }
        GlassCard { LayoutControls(layout, onFinished = { save() }) { layout = it } }
        GlassCard {
            SectionTitle(stringResource(R.string.template_name))
            OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true)
        }
        GlassCard {
            SectionTitle(stringResource(R.string.image_main))
            WatermarkThumbnail(rememberThumbnail(vm, template.landscapeFile).value, Modifier.fillMaxWidth().height(64.dp))
            LowResolutionNote(images?.landscape?.width)
            if (template.isBuiltIn) Hint(stringResource(R.string.built_in_hint))
            else PickWatermarkButton(stringResource(R.string.image_replace), R.drawable.ic_refresh) { uri -> pick(uri) { replaceLandscape(id, it) } }
        }
        GlassCard {
            SectionTitle(stringResource(R.string.portrait_title))
            template.portraitFile?.let { WatermarkThumbnail(rememberThumbnail(vm, it).value, Modifier.fillMaxWidth().height(64.dp)) }
            PickWatermarkButton(
                if (template.portraitFile == null) stringResource(R.string.portrait_add) else stringResource(R.string.portrait_replace),
                if (template.portraitFile == null) R.drawable.ic_plus else R.drawable.ic_refresh,
            ) { uri -> pick(uri) { setPortrait(id, it) } }
            if (template.portraitFile != null) TextAction(stringResource(R.string.portrait_remove), R.drawable.ic_trash, { vm.edit { setPortrait(id, null) } }, danger = true)
            Hint(stringResource(R.string.portrait_hint))
        }
        if (!template.isBuiltIn) TextAction(stringResource(R.string.delete_template), R.drawable.ic_trash, { confirmDelete = true }, danger = true)
    }
    if (confirmDelete) AlertDialog(
        { confirmDelete = false },
        { TextButton({ confirmDelete = false; vm.edit { delete(id) }; onBack() }) { Text(stringResource(R.string.delete_confirm), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.delete_title, template.name)) },
        text = { Text(stringResource(R.string.delete_message)) },
    )
}

/** Từ cỡ này trở lên, watermark vẫn nét trên ảnh 12 MP của điện thoại (rộng khoảng 4000 px). */
private const val SHARP_WIDTH = 4000

@Composable
private fun LowResolutionNote(width: Int?) {
    if (width != null && width < SHARP_WIDTH) {
        Hint(stringResource(R.string.low_resolution, width))
    }
}

@Composable
private fun LayoutControls(layout: WatermarkLayout, onFinished: () -> Unit = {}, onChange: (WatermarkLayout) -> Unit) {
    SectionTitle(stringResource(R.string.position))
    Chips(WatermarkPosition.entries, layout.position, { stringResource(if (it == WatermarkPosition.BOTTOM) R.string.position_bottom else R.string.position_top) }) { onChange(layout.copy(position = it)) }
    Column {
        Text(stringResource(R.string.opacity, (layout.clampedOpacity * 100).roundToInt()), style = MaterialTheme.typography.bodyLarge)
        Slider(layout.opacity.toFloat(), { onChange(layout.copy(opacity = (it * 20).roundToInt() / 20.0)) }, valueRange = 0.1f..1f, steps = 17, onValueChangeFinished = onFinished)
    }
    Column {
        Text(stringResource(R.string.margin, layout.clampedMarginPercent.roundToInt()), style = MaterialTheme.typography.bodyLarge)
        Slider(layout.marginPercent.toFloat(), { onChange(layout.copy(marginPercent = it.roundToInt().toDouble())) }, valueRange = 0f..10f, steps = 9, onValueChangeFinished = onFinished)
        Hint(stringResource(R.string.margin_hint))
    }
}

/** Ghép watermark lên hai ảnh mẫu (ngang + dọc) bằng đúng hàm vẽ khi xuất. */
@Composable
private fun LayoutPreview(spec: WatermarkSpec?) {
    val images by produceState<List<Bitmap>>(emptyList(), spec?.landscape, spec?.portrait, spec?.layout) {
        value = withContext(Dispatchers.Default) {
            listOf(SampleImages.landscape, SampleImages.portrait).map { WatermarkRenderer.compose(it, PixelSize(it.width, it.height), spec) }
        }
    }
    // Tỉ lệ 1,5 và 0,667 chia theo trọng số để hai ảnh cao bằng nhau.
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((i, weight) in listOf(1.5f, 2f / 3).withIndex()) {
            Box(Modifier.weight(weight).aspectRatio(weight).clip(RoundedCornerShape(10.dp)).background(LocalPalette.current.hairline)) {
                images.getOrNull(i)?.let { Image(it.asImageBitmap(), if (i == 0) stringResource(R.string.preview_landscape) else stringResource(R.string.preview_portrait), Modifier.fillMaxSize()) }
            }
        }
    }
}

/** Ảnh mẫu vẽ bằng code để xem trước bố cục watermark. */
private object SampleImages {
    val landscape by lazy { make(1200, 800) }
    val portrait by lazy { make(800, 1200) }

    private fun make(width: Int, height: Int): Bitmap {
        val w = width.toFloat()
        val h = height.toFloat()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 0f, h, AndroidColor.rgb(140, 191, 242), AndroidColor.rgb(237, 242, 247), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
        paint.color = AndroidColor.rgb(255, 217, 102)
        val sun = minOf(w, h) * 0.08f
        canvas.drawCircle(w * 0.7f + sun, h * 0.28f - sun, sun, paint)
        paint.color = AndroidColor.rgb(107, 168, 115)
        canvas.drawOval(-w * 0.3f, h * 0.6f, w * 0.8f, h * 1.35f, paint)
        paint.color = AndroidColor.rgb(84, 143, 102)
        canvas.drawOval(w * 0.35f, h * 0.7f, w * 1.35f, h * 1.4f, paint)
        return bitmap
    }
}
