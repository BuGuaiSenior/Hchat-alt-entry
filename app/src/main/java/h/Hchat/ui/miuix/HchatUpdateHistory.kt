package h.Hchat.ui.miuix

internal data class HchatUpdateHistoryEntry(
    val versionName: String,
    val items: List<String>
)

/**
 * Hchat 模块本地更新日志。只记录用户可见的新增功能和修复，不包含下载地址或包体信息。
 */
internal val HCHAT_UPDATE_HISTORY: List<HchatUpdateHistoryEntry> = listOf(
    HchatUpdateHistoryEntry(
        "6.94",
        listOf(
            "高级置顶支持公众号、文件传输助手、服务号等全部会话类型",
            "修复会话优先级排序在部分设备不生效、重启后失效或收到新消息后不保持的问题",
            "优化图片保存为表情清晰度：优先选用高清原图，按原生 512 像素、900KB 上限高质量压缩",
            "适配微信 8.0.81 公共 API，修复复读视频、XML 消息发送异常及部分发送相关兼容问题",
            "优化 Protobuf 抓包和自定义发包兼容性，按需挂载网络 Hook"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.93",
        listOf(
            "侧滑栏新增自选股票卡片和实时基金卡片，支持代码或名称搜索、热门标的与实时行情",
            "新增视频转语音、语音播放倒计时、修改步数、长按菜单布局、会话优先级排序和隐藏 Windows 在线六项功能",
            "新增图片保存为表情：长按聊天普通图片可保存为微信自定义表情，支持自动压缩与面板刷新",
            "修复液态玻璃顶栏、底栏及对话框的闪屏和语音消息时长缺失问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.92",
        listOf(
            "隐藏头像新增私聊、群聊生效范围开关，可仅私聊隐藏头像",
            "修复从首页进入聊天页时悬浮聊天顶栏「状态栏透明」不生效的问题",
            "修复语音和视频通话记录在「消息显示在头像上方」布局下不显示时间的问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.91",
        listOf(
            "适配新版 libxposed API 102，优化主进程内存占用并修复多处泄漏",
            "新增群成员邀请人显示，在资料页底部显示邀请人并可点击打开其资料页",
            "悬浮聊天顶栏新增会话头像，头像与原生标题整体居中",
            "新增登录版本兼容功能，适配旧版微信登录检查"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.90",
        listOf(
            "修复自动归拢企业微信群聊时部分企业群无法识别的问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.89",
        listOf(
            "新增 LSPosed 静态作用域支持，模块作用域仅显示并作用于微信",
            "优化液态玻璃美化：统一圆角白边与柔和阴影，新增加号面板液态玻璃及图标圆角效果",
            "同步首页列表栏液态玻璃优化，修复切页、滚动及进出聊天后效果丢失或资料卡跳动",
            "修复半屏聊天时美化视图卸载可能导致的闪退问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.88",
        listOf(
            "修复复读带引用消息时丢失引用内容的问题",
            "修复僵尸粉检测一直显示“检测接口定位中”的问题",
            "优化微信 8.0.81 引用消息及 XML 消息发送兼容性"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.87",
        listOf(
            "新增高级置顶功能",
            "消息气泡液态玻璃支持红包、转账及语音转文字",
            "修复自动回复、好友请求自动通过可能收不到新消息的问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.86",
        listOf(
            "新增液态玻璃美化界面功能",
            "新增修改聊天消息时间功能",
            "修复链接解析功能失效问题",
            "修复修改消息后消息消失问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.84",
        listOf(
            "修复聊天视频转发给好友、分组提示“部分失败”问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.82",
        listOf(
            "修复聊天视频无法转发到朋友圈问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.81",
        listOf(
            "修复聊天视频未下载时无法转发到朋友圈问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.80",
        listOf(
            "修复聊天视频文件路径解析失败问题"
        )
    ),
    HchatUpdateHistoryEntry(
        "6.79",
        listOf(
            "新增密友功能",
            "新增快捷工具栏功能",
            "新增屏蔽截图悬浮菜单功能",
            "修复朋友圈手动转发功能",
            "修复半屏相册原图自动勾选问题",
            "修复密友功能查询异常问题"
        )
    )
)
