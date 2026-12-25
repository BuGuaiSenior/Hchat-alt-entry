package h.Hchat.ui.miuix

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import h.Hchat.hooks.items.floatingshortcut.FloatingShortcutItem
import h.Hchat.hooks.items.floatingshortcut.FloatingShortcutSettings
import h.Hchat.preferences.HchatStorage
import java.io.File
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * 悬浮快捷菜单的 Miuix 渲染层。
 *
 * 悬浮球的拖动、贴边与菜单挂载仍由 FloatingShortcutRuntime 的 View 逻辑负责，
 * 这里只把菜单内容从 LinearLayout/TextView 换成 Miuix 卡片与列表项，
 * 并沿用“按钮外观”里配置的尺寸、颜色与深浅色图标。
 */
object FloatingShortcutMiuixMenu {
    private const val CONTAINER_TAG = "hchat:floating-menu-compose"

    /** 一次性读取“按钮外观”配置，避免在 Compose 组合里重复读 SharedPreferences。 */
    private class Appearance(
        val dark: Boolean,
        val actionSizeDp: Int,
        val labelTextSizeSp: Int,
        val actionColor: Int?,
        val labelColor: Int?
    )

    /**
     * 创建一个承载菜单内容的 Compose 容器。返回的 View 可直接交给 Runtime 挂到 decor 上，
     * 其自身尺寸随内容自适应，外部定位逻辑仍然有效。
     */
    fun create(
        activity: Activity,
        items: List<FloatingShortcutItem>,
        displayMode: String,
        expandUp: Boolean,
        expandLeft: Boolean,
        onSelect: (FloatingShortcutItem) -> Unit
    ): View {
        val appearance = loadAppearance(activity)
        val container = FrameLayout(activity).apply {
            tag = CONTAINER_TAG
            setBackgroundColor(AndroidColor.TRANSPARENT)
        }
        val owner = MenuComposeOwner()
        owner.install(container)
        owner.attach()
        val compose = ComposeView(activity).apply {
            owner.install(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                    MenuTheme(appearance.dark) {
                        MiuixShortcutMenu(
                            items = items,
                            displayMode = displayMode,
                            expandUp = expandUp,
                            expandLeft = expandLeft,
                            appearance = appearance,
                            onSelect = onSelect
                        )
                    }
                }
            }
        }
        container.addView(
            compose,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        container.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                runCatching { compose.disposeComposition() }
                owner.clear(container)
                owner.clear(compose)
                owner.destroy()
            }
        })
        return container
    }

    private fun loadAppearance(context: Context): Appearance {
        val prefs = HchatStorage.preferences(context, FloatingShortcutSettings.PREFS_NAME)
        val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val actionSize = prefs.getInt(
            FloatingShortcutSettings.KEY_ACTION_SIZE,
            FloatingShortcutSettings.DEFAULT_ACTION_SIZE
        ).coerceIn(FloatingShortcutSettings.MIN_BUTTON_SIZE, FloatingShortcutSettings.MAX_BUTTON_SIZE)
        val labelSize = prefs.getInt(
            FloatingShortcutSettings.KEY_LABEL_TEXT_SIZE,
            FloatingShortcutSettings.DEFAULT_LABEL_TEXT_SIZE
        ).coerceIn(
            FloatingShortcutSettings.MIN_LABEL_TEXT_SIZE,
            FloatingShortcutSettings.MAX_LABEL_TEXT_SIZE
        )
        return Appearance(
            dark = dark,
            actionSizeDp = actionSize,
            labelTextSizeSp = labelSize,
            actionColor = parseFirstColor(
                prefs.getString(
                    FloatingShortcutSettings.KEY_ACTION_COLOR,
                    FloatingShortcutSettings.DEFAULT_ACTION_COLOR
                )
            ),
            labelColor = parseFirstColor(
                prefs.getString(
                    FloatingShortcutSettings.KEY_LABEL_COLOR,
                    FloatingShortcutSettings.DEFAULT_LABEL_COLOR
                )
            )
        )
    }

    /** 兼容 `#RRGGBB` 和 `#RRGGBB,#RRGGBB` 两种写法，只取起始色，留空表示跟随 Miuix 配色。 */
    private fun parseFirstColor(value: String?): Int? {
        val raw = value.orEmpty().split(',').firstOrNull()?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return runCatching { AndroidColor.parseColor(raw) }.getOrNull()
    }

    @Composable
    private fun MiuixShortcutMenu(
        items: List<FloatingShortcutItem>,
        displayMode: String,
        expandUp: Boolean,
        expandLeft: Boolean,
        appearance: Appearance,
        onSelect: (FloatingShortcutItem) -> Unit
    ) {
        val showIcon = displayMode != FloatingShortcutSettings.DISPLAY_TEXT
        val showText = displayMode != FloatingShortcutSettings.DISPLAY_ICON
        val scroll = rememberScrollState()
        val menuShape = RoundedCornerShape(18.dp)
        // 菜单从悬浮球一侧展开，把第一项放在靠球的一侧更符合直觉。
        val ordered = remember(items, expandUp, expandLeft) {
            if (expandUp || expandLeft) items.reversed() else items
        }
        Box(
            modifier = Modifier
                .padding(4.dp)
                .clip(menuShape)
                .background(MiuixTheme.colorScheme.surface)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            if (expandLeft) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .horizontalScroll(scroll),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ordered.forEach { item ->
                        ShortcutAction(
                            item = item,
                            showIcon = showIcon,
                            showText = showText,
                            stacked = true,
                            appearance = appearance,
                            onClick = { onSelect(item) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ordered.forEach { item ->
                        ShortcutAction(
                            item = item,
                            showIcon = showIcon,
                            showText = showText,
                            stacked = false,
                            appearance = appearance,
                            onClick = { onSelect(item) }
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun ShortcutAction(
        item: FloatingShortcutItem,
        showIcon: Boolean,
        showText: Boolean,
        stacked: Boolean,
        appearance: Appearance,
        onClick: () -> Unit
    ) {
        val iconPath = if (appearance.dark && item.darkIconPath.isNotBlank()) {
            item.darkIconPath
        } else {
            item.iconPath
        }
        val icon = remember(iconPath) { decodeIcon(iconPath) }
        val circleSize = appearance.actionSizeDp.dp
        val iconSize = (appearance.actionSizeDp * 0.57f).dp
        val circleColor = appearance.actionColor
            ?.let { androidx.compose.ui.graphics.Color(it) }
            ?: MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
        val labelColor = appearance.labelColor
            ?.let { androidx.compose.ui.graphics.Color(it) }
            ?: MiuixTheme.colorScheme.onSurface
        val content: @Composable () -> Unit = {
            if (showIcon) {
                Box(
                    modifier = Modifier
                        .size(circleSize)
                        .clip(CircleShape)
                        .background(circleColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (icon != null) {
                        androidx.compose.foundation.Image(
                            bitmap = icon,
                            contentDescription = item.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(iconSize)
                        )
                    } else {
                        Text(
                            text = item.title.take(1).ifBlank { "·" },
                            color = MiuixTheme.colorScheme.primary,
                            fontSize = appearance.labelTextSizeSp.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            if (showText) {
                Text(
                    text = item.title,
                    color = labelColor,
                    fontSize = appearance.labelTextSizeSp.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        val modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
        if (stacked) {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) { content() }
        } else {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) { content() }
        }
    }

    private fun decodeIcon(path: String): androidx.compose.ui.graphics.ImageBitmap? {
        if (path.isBlank()) return null
        return runCatching {
            if (!File(path).exists()) return null
            BitmapFactory.decodeFile(path)?.asImageBitmap()
        }.getOrNull()
    }

    @Composable
    private fun MenuTheme(dark: Boolean, content: @Composable () -> Unit) {
        MiuixTheme(
            colors = if (dark) darkColorScheme() else lightColorScheme(),
            content = content
        )
    }

    private class MenuComposeOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner,
        NavigationEventDispatcherOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)
        private val store = ViewModelStore()
        private val navigationDispatcher = NavigationEventDispatcher()
        private var restored = false

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        override val viewModelStore: ViewModelStore
            get() = store

        override val navigationEventDispatcher: NavigationEventDispatcher
            get() = navigationDispatcher

        fun install(view: View) {
            EmbeddedComposeOwnerInstaller.install(view, this, this, this, this)
        }

        fun clear(view: View) {
            EmbeddedComposeOwnerInstaller.clear(view)
        }

        fun attach() {
            if (!restored) {
                savedStateRegistryController.performRestore(Bundle.EMPTY)
                restored = true
            }
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
                lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
            }
            navigationDispatcher.dispose()
            store.clear()
        }
    }
}
