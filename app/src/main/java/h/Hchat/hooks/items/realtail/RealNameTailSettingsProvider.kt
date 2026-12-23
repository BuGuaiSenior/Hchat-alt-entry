package h.Hchat.hooks.items.realtail

import h.Hchat.ui.FeatureSettingsProvider
import h.Hchat.ui.SimpleFeatureSettingsProvider

class RealNameTailSettingsProvider : SimpleFeatureSettingsProvider(
    RealNameTailFeature.ID,
    "实名尾字",
    "显示群成员实名尾字和资料装饰",
    FeatureSettingsProvider.CATEGORY_ENTERTAINMENT
)
