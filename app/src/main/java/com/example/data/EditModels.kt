package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.VioletContainer

enum class EditTool(
    val id: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val shortTitleRes: Int,
    @param:StringRes val descRes: Int,
    @param:StringRes val customHintRes: Int,
    val accent: Color,
    val container: Color,
) {
    BACKGROUND(
        id = "background",
        titleRes = R.string.tool_background,
        shortTitleRes = R.string.tool_background_short,
        descRes = R.string.tool_background_desc,
        customHintRes = R.string.editor_custom_hint_bg,
        accent = CoralAccent,
        container = CoralContainer,
    ),
    CLEAN(
        id = "clean",
        titleRes = R.string.tool_clean,
        shortTitleRes = R.string.tool_clean_short,
        descRes = R.string.tool_clean_desc,
        customHintRes = R.string.editor_custom_hint_clean,
        accent = CyanAccent,
        container = CyanContainer,
    ),
    OUTFIT(
        id = "outfit",
        titleRes = R.string.tool_outfit,
        shortTitleRes = R.string.tool_outfit_short,
        descRes = R.string.tool_outfit_desc,
        customHintRes = R.string.editor_custom_hint_outfit,
        accent = AmberAccent,
        container = AmberContainer,
    ),
    STYLE(
        id = "style",
        titleRes = R.string.tool_style,
        shortTitleRes = R.string.tool_style_short,
        descRes = R.string.tool_style_desc,
        customHintRes = R.string.editor_custom_hint_style,
        accent = VioletAccent,
        container = VioletContainer,
    );

    companion object {
        fun fromId(id: String): EditTool = entries.firstOrNull { it.id == id } ?: BACKGROUND
    }
}

enum class AspectRatioOption(val label: String) {
    ORIGINAL("Auto"),
    PORTRAIT("3:4"),
    SQUARE("1:1"),
    STORY("9:16"),
    LANDSCAPE("16:9"),
}

data class EditPreset(
    val id: String,
    val tool: EditTool,
    val title: String,
    val badge: String,
    val prompt: String,
    val swatchStart: Color,
    val swatchEnd: Color,
)

data class SamplePhoto(
    val id: String,
    val label: String,
    val subtitle: String,
    @param:DrawableRes val drawableRes: Int,
)
