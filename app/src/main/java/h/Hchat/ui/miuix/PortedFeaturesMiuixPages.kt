package h.Hchat.ui.miuix

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import h.Hchat.hooks.api.core.WeChatApis
import h.Hchat.hooks.items.chatmenulayout.ChatMenuLayoutSettings
import h.Hchat.hooks.items.conversationgroup.ConversationGroupHomeProjection
import h.Hchat.hooks.items.conversationgroup.ConversationGroupRuntime
import h.Hchat.hooks.items.conversationpriority.ConversationPriorityStore
import h.Hchat.hooks.items.stepmodify.StepModifySettings
import h.Hchat.hooks.items.videotovoice.VideoToVoiceSettings
import h.Hchat.hooks.items.voicecountdown.VoiceCountdownRuntime
import h.Hchat.hooks.items.voicecountdown.VoiceCountdownSettings
import h.Hchat.hooks.items.windowsonline.HideWindowsOnlineSettings
import h.Hchat.hooks.items.addemoji.AddEmojiFeature
import h.Hchat.hooks.items.addemoji.AddEmojiSettings
import h.Hchat.preferences.HchatStorage
import h.Hchat.ui.FeatureSettingsProvider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle

@Composable
internal fun VideoToVoiceMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val sp: SharedPreferences = remember(context) { VideoToVoiceSettings.preferences(context) }
    val scrollBehavior = MiuixScrollBehavior()
    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        onBack = onBack
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            )
        ) {
            item { SmallTitle(text = "开关") }
            item {
                SettingsCard {
                    SwitchRow(
                        sp = sp,
                        key = VideoToVoiceSettings.KEY_ENABLE,
                        title = "启用视频转语音",
                        summary = "关闭后长按视频消息不再显示「转语音发送」",
                        defaultValue = VideoToVoiceSettings.DEFAULT_ENABLE
                    )
                }
            }
            item { SmallTitle(text = "使用方法") }
            item {
                SettingsCard {
                    InfoRow(label = "1. 长按视频消息", value = "选择「转语音发送」")
                    InfoRow(label = "2. 选择发送对象", value = "支持搜索好友/群聊")
                    InfoRow(label = "3. 自动转换", value = "提取声音并发送语音")
                }
            }
            item { SmallTitle(text = "限制") }
            item {
                SettingsCard {
                    InfoRow(label = "语音时长", value = "最长 60 秒")
                    InfoRow(label = "视频文件", value = "需已保存在本机")
                }
            }
            item { SmallTitle(text = "说明") }
            item {
                SettingsCard {
                    InfoRow(label = "超过 60 秒", value = "会提示无法转换")
                    InfoRow(label = "未下载视频", value = "先播放一次再试")
                }
            }
        }
    }
}

@Composable
internal fun VoiceCountdownMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    var enabled by remember { mutableStateOf(VoiceCountdownSettings.enabled(context)) }

    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        onBack = onBack,
        bottomBar = { BottomActionBar("返回", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 84.dp
            )
        ) {
            item { SmallTitle(text = "语音播放") }
            item {
                SettingsCard {
                    SwitchRow(
                        checked = enabled,
                        title = "显示播放倒计时",
                        summary = "播放语音消息时，在会话标题（昵称）后面追加剩余秒数；暂停、停止或播放结束自动恢复",
                        onCheckedChange = {
                            enabled = it
                            VoiceCountdownSettings.setEnabled(context, it)
                            VoiceCountdownRuntime.notifySettingsChanged()
                        }
                    )
                }
            }
            item { SmallTitle(text = "说明") }
            item {
                SettingsCard {
                    InfoRow(
                        label = "生效范围",
                        value = "只对短语音（≤60 秒且来源为语音文件）生效，不影响音乐和视频播放"
                    )
                    InfoRow(
                        label = "显示位置",
                        value = "聊天页标题栏，昵称后面（不改语音气泡，也不弹浮窗）"
                    )
                }
            }
        }
    }
}

@Composable
internal fun StepModifyMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val sp = remember(context) { StepModifySettings.preferences(context) }
    var stepsText by remember { mutableStateOf(StepModifySettings.steps(context).toString()) }
    var rangeEnabled by remember { mutableStateOf(StepModifySettings.randomRange(context)) }
    var minText by remember { mutableStateOf(StepModifySettings.minSteps(context).toString()) }
    var maxText by remember { mutableStateOf(StepModifySettings.maxSteps(context).toString()) }
    val scrollBehavior = MiuixScrollBehavior()
    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        onBack = onBack,
        bottomBar = { BottomActionBar("返回", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 84.dp
            )
        ) {
            item { SmallTitle(text = "目标步数") }
            item {
                SettingsCard {
                    SwitchRow(
                        checked = rangeEnabled,
                        title = "区间随机",
                        summary = "每次上报在最小值和最大值之间随机取步数",
                    ) { checked ->
                        rangeEnabled = checked
                        sp.edit().putBoolean(StepModifySettings.KEY_RANDOM_RANGE, checked).apply()
                    }
                    if (rangeEnabled) {
                        NumberInputRow(
                            title = "最小步数",
                            summary = "范围 " + StepModifySettings.MIN_STEPS + " - " + StepModifySettings.MAX_STEPS,
                            value = minText
                        ) { raw ->
                            val text = raw.filter { it.isDigit() }.take(5)
                            minText = text
                            val value = (text.toIntOrNull() ?: StepModifySettings.DEFAULT_MIN_STEPS)
                                .coerceIn(StepModifySettings.MIN_STEPS, StepModifySettings.MAX_STEPS)
                            sp.edit().putInt(StepModifySettings.KEY_MIN_STEPS, value).apply()
                        }
                        NumberInputRow(
                            title = "最大步数",
                            summary = "需大于最小步数",
                            value = maxText
                        ) { raw ->
                            val text = raw.filter { it.isDigit() }.take(5)
                            maxText = text
                            val value = (text.toIntOrNull() ?: StepModifySettings.DEFAULT_MAX_STEPS)
                                .coerceIn(StepModifySettings.MIN_STEPS, StepModifySettings.MAX_STEPS)
                            sp.edit().putInt(StepModifySettings.KEY_MAX_STEPS, value).apply()
                        }
                    } else {
                        NumberInputRow(
                            title = "固定步数",
                            summary = "范围 " + StepModifySettings.MIN_STEPS + " - " + StepModifySettings.MAX_STEPS,
                            value = stepsText
                        ) { raw ->
                            val text = raw.filter { it.isDigit() }.take(5)
                            stepsText = text
                            val value = (text.toIntOrNull() ?: StepModifySettings.DEFAULT_STEPS)
                                .coerceIn(StepModifySettings.MIN_STEPS, StepModifySettings.MAX_STEPS)
                            sp.edit().putInt(StepModifySettings.KEY_STEPS, value).apply()
                        }
                    }
                }
            }
            item { SmallTitle(text = "上传") }
            item {
                SettingsCard {
                    SwitchRow(
                        sp = sp,
                        key = StepModifySettings.KEY_AUTO_DAILY,
                        title = "每天自动上传",
                        summary = "微信启动后约 4 秒自动上报一次步数",
                        defaultValue = StepModifySettings.DEFAULT_AUTO_DAILY
                    )
                    ActionRow(
                        title = "立即上传",
                        summary = "按当前设置立即上报微信运动（区间模式会随机取值）"
                    ) { uploadSteps(context) }
                }
            }
            item { SmallTitle(text = "说明") }
            item {
                SettingsCard {
                    ActionRow(
                        title = "覆盖范围",
                        summary = "仅修改本机上报给微信运动的步数，不会修改好友看到的其他数据"
                    ) {}
                }
            }
        }
    }
}

private fun uploadSteps(context: Context) {
    val steps = StepModifySettings.resolveSteps(context)
    Thread {
        val ok = runCatching {
            WeChatApis.messages()?.uploadDeviceStep(steps.toLong()) == true
        }.getOrDefault(false)
        if (ok) {
            val sp = StepModifySettings.preferences(context)
            sp.edit().putString(StepModifySettings.KEY_LAST_UPLOAD_DATE, StepModifySettings.todayKey()).apply()
        }
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(
                context,
                if (ok) "步数已上传：" + steps else "步数上传失败，请确认微信版本与 API 可用",
                Toast.LENGTH_SHORT
            ).show()
        }
    }.start()
}

@Composable
internal fun ChatMenuLayoutMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val sp: SharedPreferences = remember(context) { ChatMenuLayoutSettings.preferences(context) }
    var rowsText by remember { mutableStateOf(ChatMenuLayoutSettings.rows(sp).toString()) }
    var columnsText by remember { mutableStateOf(ChatMenuLayoutSettings.columns(sp).toString()) }
    var scaleText by remember { mutableStateOf(ChatMenuLayoutSettings.scale(sp).toString()) }
    val scrollBehavior = MiuixScrollBehavior()
    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        onBack = onBack
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 24.dp
            )
        ) {
            item { SmallTitle(text = "开关") }
            item {
                SettingsCard {
                    SwitchRow(
                        sp = sp,
                        key = ChatMenuLayoutSettings.KEY_ENABLE,
                        title = "自定义菜单布局",
                        summary = "关闭后恢复微信默认长按菜单布局",
                        defaultValue = ChatMenuLayoutSettings.DEFAULT_ENABLE
                    )
                }
            }
            item { SmallTitle(text = "布局") }
            item {
                SettingsCard {
                    NumberInputRow(
                        title = "菜单显示行数",
                        summary = "可见行数 " + ChatMenuLayoutSettings.MIN_ROWS + "-" + ChatMenuLayoutSettings.MAX_ROWS + "，超出后可滚动",
                        value = rowsText
                    ) { raw ->
                        val text = raw.filter { it.isDigit() }.take(1)
                        rowsText = text
                        sp.edit().putInt(
                            ChatMenuLayoutSettings.KEY_ROWS,
                            (text.toIntOrNull() ?: ChatMenuLayoutSettings.DEFAULT_ROWS)
                                .coerceIn(ChatMenuLayoutSettings.MIN_ROWS, ChatMenuLayoutSettings.MAX_ROWS)
                        ).apply()
                    }
                    NumberInputRow(
                        title = "每行功能数",
                        summary = "每行 " + ChatMenuLayoutSettings.MIN_COLUMNS + "-" + ChatMenuLayoutSettings.MAX_COLUMNS + " 个，超出可滚动",
                        value = columnsText
                    ) { raw ->
                        val text = raw.filter { it.isDigit() }.take(1)
                        columnsText = text
                        sp.edit().putInt(
                            ChatMenuLayoutSettings.KEY_COLUMNS,
                            (text.toIntOrNull() ?: ChatMenuLayoutSettings.DEFAULT_COLUMNS)
                                .coerceIn(ChatMenuLayoutSettings.MIN_COLUMNS, ChatMenuLayoutSettings.MAX_COLUMNS)
                        ).apply()
                    }
                    NumberInputRow(
                        title = "菜单整体缩放",
                        summary = "放大或缩小图标、文字和间距（百分比）",
                        value = scaleText
                    ) { raw ->
                        val text = raw.filter { it.isDigit() }.take(3)
                        scaleText = text
                        sp.edit().putInt(
                            ChatMenuLayoutSettings.KEY_SCALE,
                            (text.toIntOrNull() ?: ChatMenuLayoutSettings.DEFAULT_SCALE)
                                .coerceIn(ChatMenuLayoutSettings.MIN_SCALE, ChatMenuLayoutSettings.MAX_SCALE)
                        ).apply()
                    }
                }
            }
            item { SmallTitle(text = "恢复") }
            item {
                SettingsCard {
                    ActionRow(
                        title = "恢复微信默认",
                        summary = "恢复 3 行、每行 7 个、100% 缩放"
                    ) {
                        ChatMenuLayoutSettings.reset(sp)
                        rowsText = ChatMenuLayoutSettings.DEFAULT_ROWS.toString()
                        columnsText = ChatMenuLayoutSettings.DEFAULT_COLUMNS.toString()
                        scaleText = ChatMenuLayoutSettings.DEFAULT_SCALE.toString()
                    }
                }
            }
        }
    }
}

@Composable
internal fun ConversationPriorityMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val sp = remember {
        HchatStorage.preferences(context, ConversationPriorityStore.PREFS_NAME)
    }
    var enabled by remember {
        mutableStateOf(sp.getBoolean(
            ConversationPriorityStore.KEY_ENABLE,
            ConversationPriorityStore.DEFAULT_ENABLE
        ))
    }
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()

    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        bottomBar = { BottomActionBar("返回", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 84.dp
            )
        ) {
            item { SmallTitle(text = "功能开关") }
            item {
                SettingsCard {
                    SwitchRow(
                        checked = enabled,
                        title = "长按会话设置优先级",
                        summary = "开启后长按首页聊天会出现“设置优先级”；关闭后不显示该菜单，也不应用优先级排序",
                        onCheckedChange = { checked ->
                            enabled = checked
                            sp.edit().putBoolean(ConversationPriorityStore.KEY_ENABLE, checked).apply()
                            val reloaded = runCatching {
                                ConversationGroupRuntime.reloadConversationList()
                            }.getOrDefault(false)
                            if (!reloaded) ConversationGroupHomeProjection.refresh()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun HideWindowsOnlineMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val sp = remember { HchatStorage.preferences(context, HideWindowsOnlineSettings.PREFS_NAME) }
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        bottomBar = { BottomActionBar("返回", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 84.dp
            )
        ) {
            item { SmallTitle(text = "微信首页") }
            item {
                SettingsCard {
                    SwitchRow(
                        sp,
                        HideWindowsOnlineSettings.KEY_ENABLE,
                        "隐藏“已登录 Windows 电脑”",
                        "隐藏微信首页顶部的 Windows 在线提示条",
                        HideWindowsOnlineSettings.DEFAULT_ENABLE
                    )
                }
            }
        }
    }
}

@Composable
internal fun AddEmojiMiuixPage(
    context: Context,
    provider: FeatureSettingsProvider,
    onBack: () -> Unit
) {
    val sp = remember {
        HchatStorage.preferences(context, "Hchat_feature_${AddEmojiFeature.ID}")
    }
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    PageScaffold(
        title = provider.title(),
        largeTitle = provider.title(),
        scrollBehavior = scrollBehavior,
        onBack = onBack,
        bottomBar = { BottomActionBar("返回", onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            state = listState,
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 8.dp,
                bottom = padding.calculateBottomPadding() + 84.dp
            )
        ) {
            item { SmallTitle(text = "图片保存为表情") }
            item {
                SettingsCard {
                    SwitchRow(
                        sp,
                        AddEmojiSettings.KEY_ENABLED,
                        "图片保存为表情",
                        "长按聊天图片，菜单显示「保存为表情[H]」，点击后保存为微信自定义表情",
                        AddEmojiSettings.DEFAULT_ENABLED
                    )
                }
            }
            item { SmallTitle(text = "说明") }
            item {
                SettingsCard {
                    InfoRow(
                        label = "生效图片",
                        value = "聊天中的普通图片；表情消息仍由「保存表情」处理"
                    )
                    InfoRow(
                        label = "图片前提",
                        value = "图片需已下载；未下载时请先查看图片或等待下载完成。超过 512 像素或 900 KB 的静态图会自动压缩"
                    )
                    InfoRow(
                        label = "默认状态",
                        value = "默认关闭；同一张图片不会重复保存"
                    )
                }
            }
        }
    }
}
