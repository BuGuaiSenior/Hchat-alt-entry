package h.Hchat.hooks.items.addemoji

import h.Hchat.ui.FeatureSettingsProvider
import h.Hchat.ui.SimpleFeatureSettingsProvider

class AddEmojiSettingsProvider : SimpleFeatureSettingsProvider(
    AddEmojiFeature.ID,
    "图片保存为表情",
    "长按聊天图片，保存为微信自定义表情",
    FeatureSettingsProvider.CATEGORY_PRACTICAL
)
