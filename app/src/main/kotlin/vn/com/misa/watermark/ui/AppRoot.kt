package vn.com.misa.watermark.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import vn.com.misa.watermark.AppViewModel
import vn.com.misa.watermark.R
import vn.com.misa.watermark.data.ExportPhase

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val nav = rememberNavController()
    val message by vm.message.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        NavHost(nav, "main", Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            composable("main") { MainScreen(vm, nav) }
            composable("preview/{index}") { PreviewScreen(vm, it.arguments?.getString("index")?.toIntOrNull() ?: 0, back(nav)) }
            composable("settings") { SettingsScreen(vm, back(nav)) }
            composable("export") { ExportScreen(vm, back(nav)) }
            composable("add") { AddWatermarkScreen(vm, back(nav)) }
            composable("edit/{id}") { EditWatermarkScreen(vm, it.arguments?.getString("id").orEmpty(), back(nav)) }
        }
    }
    // App bị vuốt khỏi Đa nhiệm giữa lúc xuất rồi mở lại: đưa về đúng loạt đang chạy hoặc vừa xong.
    LaunchedEffect(Unit) {
        val state = vm.exporter.state.value
        if (state.phase != ExportPhase.IDLE && !state.closed) nav.navigate("export") { launchSingleTop = true }
    }
    message?.let {
        AlertDialog(
            vm::dismissMessage, { TextButton(vm::dismissMessage) { Text(stringResource(R.string.close)) } },
            title = { Text(stringResource(R.string.notice)) }, text = { Text(it) },
        )
    }
}

/** Bấm quay lại hai lần liên tiếp không được thoát quá một màn. */
@Composable
private fun back(nav: NavHostController): () -> Unit = dropUnlessResumed { nav.popBackStack() }

@Composable
private fun MainScreen(vm: AppViewModel, nav: NavHostController) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(R.drawable.ic_stack_2 to stringResource(R.string.compose_title), R.drawable.ic_layout_bottombar to stringResource(R.string.library_title))
    val short = isShortWindow()
    // Trước Android 12, bấm Quay lại ở màn chính sẽ huỷ màn hình và mất danh sách ảnh đang chọn.
    val activity = LocalActivity.current
    BackHandler(Build.VERSION.SDK_INT < 31) { activity?.moveTaskToBack(true) }
    val addButton = @Composable {
        IconButton({ nav.navigate("add") }) { AppIcon(R.drawable.ic_plus, description = stringResource(R.string.add_template)) }
    }
    val body: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            if (short) Spacer(Modifier.windowInsetsTopHeight(WindowInsets.safeDrawing)) else TopBar(actions = { if (tab == 1) addButton() })
            Box(Modifier.weight(1f)) {
                if (tab == 0) ComposeTab(vm, nav) else LibraryTab(vm, nav)
            }
        }
    }
    AmbientBackground {
        // Điện thoại xoay ngang: thanh tab và logo nằm bên trái để không ăn hết chiều cao.
        if (short) Row(Modifier.fillMaxSize()) {
            NavigationRail(containerColor = LocalPalette.current.bar) {
                Image(painterResource(R.drawable.misa_logo_full), stringResource(R.string.logo_description), Modifier.padding(top = 12.dp).width(76.dp))
                Spacer(Modifier.weight(1f))
                tabs.forEachIndexed { i, (icon, label) ->
                    NavigationRailItem(tab == i, { tab = i }, { AppIcon(icon) }, Modifier.padding(horizontal = 8.dp), label = { Text(label, textAlign = TextAlign.Center) })
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(48.dp)) { if (tab == 1) addButton() } // Giữ chỗ để hai tab không nhảy vị trí.
            }
            body(Modifier.weight(1f).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)).navigationBarsPadding())
        } else Column(Modifier.fillMaxSize()) {
            body(Modifier.weight(1f))
            NavigationBar(containerColor = LocalPalette.current.bar, tonalElevation = 0.dp) {
                tabs.forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(tab == i, { tab = i }, { AppIcon(icon) }, label = { Text(label, maxLines = 1) })
                }
            }
        }
    }
}
