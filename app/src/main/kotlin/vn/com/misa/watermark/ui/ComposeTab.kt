package vn.com.misa.watermark.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import vn.com.misa.watermark.AppViewModel
import vn.com.misa.watermark.ExportService
import vn.com.misa.watermark.R
import vn.com.misa.watermark.data.LibraryState
import vn.com.misa.watermark.data.PhotoItem
import vn.com.misa.watermark.data.PhotoPreview
import vn.com.misa.watermark.data.PhotoSession
import vn.com.misa.watermark.data.WatermarkTemplate

/** Màn chính: chọn mẫu → chọn ảnh → thiết lập → xuất. */
@Composable
fun ComposeTab(vm: AppViewModel, nav: NavHostController) {
    val library by vm.library.state.collectAsStateWithLifecycle()
    val photos by vm.photos.items.collectAsStateWithLifecycle()
    val settings by vm.settings.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(PhotoSession.MAX_PHOTOS), vm::addPhotos,
    )
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    var confirmDuplicate by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val marked by vm.alreadyMarked.collectAsStateWithLifecycle()
    fun export() {
        if (!vm.startExport()) return
        nav.navigate("export") { launchSingleTop = true }
        // Hỏi song song, không chặn việc xuất. Bị từ chối 2 lần thì Android tự không hỏi nữa.
        if (ExportService.needsNotificationPermission(context)) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    if (marked.isNotEmpty()) AlertDialog(
        { vm.resolveMarked(add = false) },
        { TextButton({ vm.resolveMarked(add = false) }) { Text(stringResource(R.string.marked_skip)) } },
        dismissButton = { TextButton({ vm.resolveMarked(add = true) }) { Text(stringResource(R.string.marked_add)) } },
        title = { Text(pluralStringResource(R.plurals.marked_title, marked.size, marked.size)) },
        text = { Text(stringResource(R.string.marked_message)) },
    )

    if (confirmDuplicate) AlertDialog(
        { confirmDuplicate = false },
        { TextButton({ confirmDuplicate = false; export() }) { Text(stringResource(R.string.duplicate_export)) } },
        dismissButton = { TextButton({ confirmDuplicate = false }) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.duplicate_title)) },
        text = { Text(pluralStringResource(R.plurals.duplicate_message, vm.lastSavedCount, vm.lastSavedCount)) },
    )
    val exportButton = @Composable {
        BrandButton(
            if (photos.isEmpty()) stringResource(R.string.export) else pluralStringResource(R.plurals.export_count, photos.size, photos.size), R.drawable.ic_photo_down,
            onClick = { if (vm.wouldDuplicate()) confirmDuplicate = true else export() },
            enabled = photos.isNotEmpty() && library.selected != null,
        )
    }
    // Màn thấp mà chữ to: nút ghim đáy sẽ che gần hết nội dung, nên cho cuộn cùng.
    val pinned = !isShortWindow() || LocalDensity.current.fontScale < 1.3f
    Column(Modifier.fillMaxSize()) {
        ScrollBody(Modifier.weight(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ScreenTitle(stringResource(R.string.compose_title))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(R.drawable.ic_shield_lock, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Hint(stringResource(R.string.offline_note))
                }
            }
            GlassCard {
                StepHeader(1, stringResource(R.string.step_watermark), library.selected?.name)
                TemplateRow(vm, library, onAdd = { nav.navigate("add") })
            }
            GlassCard {
                StepHeader(2, stringResource(R.string.step_photos), if (photos.isEmpty()) stringResource(R.string.photos_limit, PhotoSession.MAX_PHOTOS) else pluralStringResource(R.plurals.photos_selected, photos.size, photos.size)) {
                    if (photos.isNotEmpty()) {
                        TextButton(vm.photos::clear) { Text(stringResource(R.string.photos_clear), color = MaterialTheme.colorScheme.error) }
                    }
                }
                if (photos.isEmpty()) EmptyPhotos(pick) else {
                    PhotoGrid(photos, onOpen = { nav.navigate("preview/$it") }, onRemove = { vm.photos.remove(it.uri) }, onAdd = pick)
                    Hint(stringResource(R.string.photos_hint))
                }
            }
            GlassCard {
                StepHeader(3, stringResource(R.string.settings_title))
                SettingsRow(settings.summary(LocalResources.current)) { nav.navigate("settings") }
            }
            if (!pinned) exportButton()
        }
        if (pinned) Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), Alignment.Center) { exportButton() }
    }
}

@Composable
fun ScreenTitle(text: String) = Text(
    text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
)

@Composable
private fun StepHeader(number: Int, title: String, subtitle: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(30.dp.scaledWithFont()).background(Brand.diagonal, CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape).clearAndSetSemantics {},
            Alignment.Center,
        ) { Text("$number", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Hint(subtitle)
        }
        trailing()
    }
}

@Composable
fun rememberThumbnail(vm: AppViewModel, file: String) =
    produceState<android.graphics.Bitmap?>(null, file) { value = vm.library.thumbnail(file) }

@Composable
private fun TemplateRow(vm: AppViewModel, library: LibraryState, onAdd: () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (template in library.templates) {
            TemplateChip(vm, template, template.id == library.selected?.id) { vm.library.select(template.id) }
        }
        Column(
            Modifier.fillMaxHeight().widthIn(min = 104.dp).clip(RoundedCornerShape(18.dp))
                .dashedBorder(Brand.Accent.copy(alpha = 0.45f), 18.dp).clickable(role = Role.Button, onClick = onAdd).padding(12.dp),
            Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
        ) {
            AppIcon(R.drawable.ic_plus, tint = LocalPalette.current.accentText)
            Text(stringResource(R.string.add_template), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TemplateChip(vm: AppViewModel, template: WatermarkTemplate, selected: Boolean, onSelect: () -> Unit) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val image by rememberThumbnail(vm, template.landscapeFile)
    Column(
        Modifier.width(196.dp.scaledWithFont()).clip(shape)
            .background(if (selected) Brand.Accent.copy(alpha = 0.12f) else palette.tile)
            .border(if (selected) 2.dp else 1.dp, if (selected) Brand.gradient else SolidColor(palette.hairline), shape)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect).padding(10.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        WatermarkThumbnail(image, Modifier.fillMaxWidth().aspectRatio(4f))
        Row(Modifier.heightIn(min = 22.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Text(
                template.name, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (selected) AppIcon(R.drawable.ic_circle_check, Modifier.size(20.dp), tint = palette.accentText)
        }
    }
}

@Composable
private fun EmptyPhotos(onPick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(LocalPalette.current.tile).dashedBorder(Brand.Accent.copy(alpha = 0.45f), 20.dp)
            .clickable(role = Role.Button, onClick = onPick).padding(horizontal = 12.dp, vertical = 28.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).background(Brand.diagonal, CircleShape).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape), Alignment.Center) {
            AppIcon(R.drawable.ic_photo_plus, Modifier.size(28.dp), tint = Color.White)
        }
        Text(stringResource(R.string.photos_empty_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Hint(stringResource(R.string.photos_empty_hint), align = TextAlign.Center)
    }
}

@Composable
private fun PhotoGrid(photos: List<PhotoItem>, onOpen: (Int) -> Unit, onRemove: (PhotoItem) -> Unit, onAdd: () -> Unit) {
    BoxWithConstraints {
        val gap = 10.dp
        val minCell = if (maxWidth > 560.dp) 160.dp else 96.dp
        val columns = ((maxWidth + gap) / (minCell + gap)).toInt().coerceAtLeast(2)
        val showAdd = photos.size < PhotoSession.MAX_PHOTOS
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in (0 until photos.size + if (showAdd) 1 else 0).chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (i in row) {
                        val cell = Modifier.weight(1f).aspectRatio(1f)
                        if (i < photos.size) PhotoCell(photos[i], i, cell, { onOpen(i) }, { onRemove(photos[i]) }) else AddCell(cell, onAdd)
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun AddCell(modifier: Modifier, onAdd: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).dashedBorder(Brand.Accent.copy(alpha = 0.45f), 16.dp).clickable(role = Role.Button, onClick = onAdd),
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        AppIcon(R.drawable.ic_plus, tint = LocalPalette.current.accentText)
        Hint(stringResource(R.string.photos_add), align = TextAlign.Center)
    }
}

@Composable
private fun PhotoCell(item: PhotoItem, index: Int, modifier: Modifier, onOpen: () -> Unit, onRemove: () -> Unit) {
    val res = LocalResources.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.clip(shape).background(LocalPalette.current.tile).border(1.dp, LocalPalette.current.hairline, shape)
            .clickable(role = Role.Button, onClick = onOpen).semantics { contentDescription = res.getString(R.string.photo_open_description, index + 1) },
        Alignment.Center,
    ) {
        when (val preview = item.preview) {
            is PhotoPreview.Ready -> Image(preview.image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            PhotoPreview.Loading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            PhotoPreview.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AppIcon(R.drawable.ic_alert_triangle, tint = Brand.Warning)
                Hint(stringResource(R.string.photo_unreadable), align = TextAlign.Center)
            }
        }
        // Vùng chạm 48 dp, hình tròn nhìn thấy chỉ 26 dp.
        Box(
            Modifier.align(Alignment.TopEnd).size(48.dp).clickable(onClickLabel = stringResource(R.string.photo_remove), role = Role.Button, onClick = onRemove)
                .semantics { contentDescription = res.getString(R.string.photo_remove_description, index + 1) }.padding(6.dp),
            Alignment.TopEnd,
        ) {
            Box(Modifier.size(26.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape), Alignment.Center) {
                AppIcon(R.drawable.ic_x, Modifier.size(16.dp), tint = Color.White)
            }
        }
    }
}

@Composable
private fun SettingsRow(summary: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(LocalPalette.current.tile).border(1.dp, LocalPalette.current.hairline, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(Brand.Accent.copy(alpha = 0.14f), RoundedCornerShape(12.dp)), Alignment.Center) {
            AppIcon(R.drawable.ic_adjustments_horizontal, tint = LocalPalette.current.accentText)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_row), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Hint(summary)
        }
        AppIcon(R.drawable.ic_chevron_right, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
