package h.Hchat.ui.miuix

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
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
import java.util.concurrent.atomic.AtomicBoolean
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** 消息详情/编辑弹窗的 Miuix 实现，替换原先的原生 AlertDialog。 */
object MessageDetailsMiuixDialog {
    fun show(
        context: Context,
        title: String,
        initialText: String,
        rawText: String,
        mentionTargets: List<String>,
        onCopy: (String) -> Unit,
        onSend: (String) -> Boolean,
        unformat: (String) -> String
    ) {
        val activity = findActivity(context) ?: return
        show(activity) { close ->
            WindowDialog(
                show = true,
                title = title.ifBlank { "消息详情" },
                onDismissRequest = close,
                content = {
                    MessageDetailsContent(
                        initialText = initialText,
                        rawText = rawText,
                        mentionTargets = mentionTargets,
                        onCopy = onCopy,
                        onSend = onSend,
                        unformat = unformat,
                        onClose = close
                    )
                }
            )
        }
    }

    @Composable
    private fun MessageDetailsContent(
        initialText: String,
        rawText: String,
        mentionTargets: List<String>,
        onCopy: (String) -> Unit,
        onSend: (String) -> Boolean,
        unformat: (String) -> String,
        onClose: () -> Unit
    ) {
        var field by remember { mutableStateOf(TextFieldValue(initialText)) }
        var editMode by remember { mutableStateOf(false) }
        var searchVisible by remember { mutableStateOf(false) }
        var searchQuery by remember { mutableStateOf("") }
        var replaceQuery by remember { mutableStateOf("") }
        var currentMatch by remember { mutableStateOf(-1) }
        var status by remember { mutableStateOf("搜索") }

        fun editedPayload(): String =
            if (field.text == initialText) rawText else unformat(field.text)

        fun matchPositions(): List<Int> {
            if (searchQuery.isEmpty()) return emptyList()
            val result = ArrayList<Int>()
            var from = 0
            while (from <= field.text.length) {
                val index = field.text.indexOf(searchQuery, from)
                if (index < 0) break
                result += index
                from = index + searchQuery.length
            }
            return result
        }

        fun selectMatch(next: Boolean) {
            if (searchQuery.isEmpty()) {
                status = "请输入搜索内容"
                return
            }
            val matches = matchPositions()
            if (matches.isEmpty()) {
                currentMatch = -1
                status = "未找到: $searchQuery"
                return
            }
            currentMatch = when {
                currentMatch < 0 -> if (next) 0 else matches.lastIndex
                next -> (currentMatch + 1) % matches.size
                else -> (currentMatch - 1 + matches.size) % matches.size
            }
            val start = matches[currentMatch]
            field = field.copy(selection = TextRange(start, start + searchQuery.length))
            status = "${currentMatch + 1}/${matches.size}"
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (mentionTargets.isNotEmpty()) {
                Text(
                    text = "艾特对象：" + mentionTargets.joinToString("、"),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (editMode) {
                BasicTextField(
                    value = field,
                    onValueChange = { field = it; currentMatch = -1 },
                    textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 15.sp),
                    cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 360.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SelectionContainer {
                        Text(
                            text = field.text.ifBlank { "（无内容）" },
                            color = MiuixTheme.colorScheme.onSurface,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            if (searchVisible) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DialogInput(
                            value = searchQuery,
                            placeholder = "搜索",
                            onValueChange = {
                                searchQuery = it
                                currentMatch = -1
                                status = "搜索结果: " + matchPositions().size
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DialogInput(
                            value = replaceQuery,
                            placeholder = "替换为",
                            onValueChange = { replaceQuery = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(text = "上一个", onClick = { selectMatch(false) }, modifier = Modifier.weight(1f))
                        TextButton(text = "下一个", onClick = { selectMatch(true) }, modifier = Modifier.weight(1f))
                        TextButton(
                            text = "替换",
                            onClick = {
                                val start = field.selection.min
                                val end = field.selection.max
                                val selected = field.text.substring(
                                    start.coerceIn(0, field.text.length),
                                    end.coerceIn(0, field.text.length)
                                )
                                if (selected != searchQuery || searchQuery.isEmpty()) {
                                    selectMatch(true)
                                } else {
                                    field = field.copy(text = field.text.replaceRange(start, end, replaceQuery))
                                    status = "已替换 1 处"
                                    selectMatch(true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            text = "全部替换",
                            onClick = {
                                val count = matchPositions().size
                                if (searchQuery.isEmpty()) {
                                    status = "请输入搜索内容"
                                } else if (count == 0) {
                                    status = "未找到: $searchQuery"
                                } else {
                                    field = field.copy(text = field.text.replace(searchQuery, replaceQuery), selection = TextRange(0))
                                    currentMatch = -1
                                    status = "已替换 $count 处"
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Text(
                text = status,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    text = if (editMode) "搜索" else "编辑",
                    onClick = {
                        if (!editMode) {
                            editMode = true
                            status = "编辑"
                        } else {
                            searchVisible = !searchVisible
                            status = if (searchVisible) "搜索结果: " + matchPositions().size else "编辑"
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    text = "复制",
                    onClick = {
                        val start = field.selection.min
                        val end = field.selection.max
                        if (end > start) {
                            onCopy(field.text.substring(start, end))
                            status = "已复制选中内容"
                        } else {
                            onCopy(editedPayload())
                            onClose()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    text = if (editMode) "发送" else "关闭",
                    onClick = {
                        if (!editMode) {
                            onClose()
                        } else if (onSend(editedPayload())) {
                            onClose()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    @Composable
    private fun DialogInput(
        value: String,
        placeholder: String,
        onValueChange: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = MiuixTheme.colorScheme.onSurface, fontSize = 14.sp),
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 14.sp
                    )
                }
                inner()
            }
        )
    }

    @Composable
    private fun DialogTheme(context: Context, content: @Composable () -> Unit) {
        val colors = if ((context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)
            == Configuration.UI_MODE_NIGHT_YES
        ) {
            darkColorScheme()
        } else {
            lightColorScheme()
        }
        MiuixTheme(colors = colors, content = content)
    }

    private fun show(activity: Activity, content: @Composable (close: () -> Unit) -> Unit) {
        val decor = activity.window?.decorView as? ViewGroup ?: return
        val owner = DialogComposeOwner()
        val closed = AtomicBoolean(false)
        val root = FrameLayout(activity).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            isClickable = true
            isFocusable = true
            isFocusableInTouchMode = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        owner.install(decor)
        owner.install(root)
        owner.attach()
        lateinit var compose: ComposeView
        val closeDialog = {
            if (!closed.getAndSet(true)) {
                runCatching { compose.disposeComposition() }
                if (root.parent === decor) {
                    decor.removeView(root)
                }
                owner.clear(root)
                owner.clear(decor)
                owner.destroy()
            }
        }
        compose = ComposeView(activity).apply {
            owner.install(this)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner) {
                    DialogTheme(activity) {
                        content(closeDialog)
                    }
                }
            }
        }
        root.addView(
            compose,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        decor.addView(root)
        root.requestFocus()
    }

    private class DialogComposeOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner,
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

    private fun findActivity(context: Context?): Activity? {
        var current = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }
}
