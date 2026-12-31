package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AspectRatioOption
import com.example.data.EditPreset
import com.example.data.EditPresets
import com.example.data.EditTool
import com.example.data.SamplePhoto
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GradientActionButton
import com.example.ui.components.PresetSwatchCard
import com.example.ui.components.ProcessingOverlay
import com.example.ui.components.SamplePortraitTile
import com.example.ui.components.icon
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.viewmodel.EditGenerationState
import com.example.ui.viewmodel.EditorUiState

@Composable
fun EditorScreen(
    uiState: EditorUiState,
    onBack: () -> Unit,
    onPickPhoto: () -> Unit,
    onSampleSelected: (SamplePhoto) -> Unit,
    onSelectTool: (EditTool) -> Unit,
    onSelectPreset: (EditPreset) -> Unit,
    onCustomPromptChange: (String) -> Unit,
    onSelectRatio: (AspectRatioOption) -> Unit,
    onGenerateEdit: () -> Unit,
    onSliderChange: (Float) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onLayerEdit: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeTool = uiState.selectedTool
    val presetsForTool = remember(activeTool) { EditPresets.forTool(activeTool) }
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Studio Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(activeTool.titleRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        if (uiState.lastAppliedTitle.isNotBlank()) {
                            Text(
                                text = uiState.lastAppliedTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = activeTool.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = uiState.history.isNotEmpty() && uiState.generationState !is EditGenerationState.Processing,
                        modifier = Modifier.testTag("editor_undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.cd_undo),
                            tint = if (uiState.history.isNotEmpty()) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        enabled = uiState.currentEditedBitmap != null && uiState.generationState !is EditGenerationState.Processing,
                        modifier = Modifier.testTag("editor_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.cd_reset),
                            tint = if (uiState.currentEditedBitmap != null) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            },
                        )
                    }
                    IconButton(
                        onClick = onPickPhoto,
                        modifier = Modifier.testTag("editor_pick_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.cd_pick_photo),
                            tint = activeTool.accent,
                        )
                    }
                }
            }

            // Photo Canvas Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 4.4f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(StudioSurface)
                    .border(
                        width = 1.dp,
                        color = if (uiState.currentEditedBitmap != null) {
                            activeTool.accent.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = RoundedCornerShape(24.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    uiState.isDecodingPhoto -> {
                        CircularProgressIndicator(color = activeTool.accent)
                    }

                    uiState.baseBitmap == null -> {
                        EmptyCanvasStage(
                            accent = activeTool.accent,
                            onPickPhoto = onPickPhoto,
                            onSampleSelected = onSampleSelected,
                        )
                    }

                    uiState.currentEditedBitmap != null -> {
                        BeforeAfterSlider(
                            beforeBitmap = uiState.baseBitmap,
                            afterBitmap = uiState.currentEditedBitmap,
                            sliderFraction = uiState.compareSliderFraction,
                            onSliderChange = onSliderChange,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        val previewImage = remember(uiState.baseBitmap) {
                            uiState.baseBitmap.asImageBitmap()
                        }
                        Image(
                            bitmap = previewImage,
                            contentDescription = stringResource(R.string.cd_photo_canvas),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // Live AI synthesis overlay
                if (uiState.generationState is EditGenerationState.Processing) {
                    ProcessingOverlay(accent = activeTool.accent)
                }
            }

            // Post-edit quick actions (Layer Edit / Save / Share)
            AnimatedVisibility(visible = uiState.currentEditedBitmap != null && uiState.generationState !is EditGenerationState.Processing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorActionChip(
                        label = stringResource(R.string.editor_continue),
                        icon = Icons.Rounded.Layers,
                        accent = activeTool.accent,
                        onClick = onLayerEdit,
                        testTag = "editor_layer_button",
                        modifier = Modifier.weight(1.1f),
                    )
                    EditorActionChip(
                        label = stringResource(R.string.editor_save),
                        icon = Icons.Rounded.Download,
                        accent = MaterialTheme.colorScheme.onBackground,
                        onClick = onSave,
                        testTag = "editor_save_button",
                        modifier = Modifier.weight(0.9f),
                    )
                    EditorActionChip(
                        label = stringResource(R.string.editor_share),
                        icon = Icons.Rounded.Share,
                        accent = MaterialTheme.colorScheme.onBackground,
                        onClick = onShare,
                        testTag = "editor_share_button",
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }

            // Transparent real error banner
            if (uiState.generationState is EditGenerationState.Error) {
                ErrorBanner(
                    message = uiState.generationState.message,
                    onRetry = onGenerateEdit,
                    onDismiss = onDismissError,
                )
            }

            // Editing Deck Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 4 Tool Selector Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EditTool.entries.forEach { tool ->
                            val selected = tool == activeTool
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) tool.container else StudioSurfaceHigh,
                                animationSpec = tween(180),
                                label = "tool_pill_bg",
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) tool.accent else Color.Transparent,
                                animationSpec = tween(180),
                                label = "tool_pill_border",
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(pillBg)
                                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                                    .clickable { onSelectTool(tool) }
                                    .testTag("editor_tab_${tool.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = tool.icon(),
                                    contentDescription = null,
                                    tint = if (selected) tool.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = stringResource(tool.titleRes),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) tool.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Preset Strip
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.editor_presets_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        LazyRow(
                            contentPadding = PaddingValues(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(presetsForTool, key = { it.id }) { preset ->
                                PresetSwatchCard(
                                    preset = preset,
                                    selected = uiState.selectedPreset?.id == preset.id,
                                    onClick = { onSelectPreset(preset) },
                                )
                            }
                        }
                    }

                    // Custom Prompt Field (Supports English + Hinglish)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.editor_custom_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        OutlinedTextField(
                            value = uiState.customPrompt,
                            onValueChange = onCustomPromptChange,
                            placeholder = {
                                Text(
                                    text = stringResource(activeTool.customHintRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingIcon = {
                                if (uiState.customPrompt.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onCustomPromptChange("") },
                                        modifier = Modifier.testTag("editor_clear_prompt_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = stringResource(R.string.cd_clear_prompt),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = StudioSurfaceHigh,
                                unfocusedContainerColor = StudioSurfaceHigh,
                                focusedBorderColor = activeTool.accent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_custom_prompt_input"),
                        )
                    }

                    // Aspect Ratio Pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.editor_ratio_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AspectRatioOption.entries.forEach { option ->
                                val selected = option == uiState.selectedRatio
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) activeTool.accent.copy(alpha = 0.22f)
                                            else StudioSurfaceHigh,
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) activeTool.accent
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable { onSelectRatio(option) }
                                        .testTag("ratio_pill_${option.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) activeTool.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Primary Generate CTA
                    GradientActionButton(
                        text = stringResource(R.string.editor_generate),
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onGenerateEdit,
                        enabled = uiState.canGenerate,
                        accentStart = activeTool.accent,
                        accentEnd = Color(0xFF8B5CF6),
                        testTag = "editor_generate_button",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCanvasStage(
    accent: Color,
    onPickPhoto: () -> Unit,
    onSampleSelected: (SamplePhoto) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.editor_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.editor_empty_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        GradientActionButton(
            text = stringResource(R.string.cta_open_photo),
            icon = Icons.Rounded.AddPhotoAlternate,
            onClick = onPickPhoto,
            accentStart = accent,
            accentEnd = Color(0xFF8B5CF6),
            height = 48.dp,
            testTag = "editor_empty_pick_photo",
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EditPresets.samples.forEach { sample ->
                SamplePortraitTile(
                    drawableRes = sample.drawableRes,
                    label = sample.label,
                    subtitle = sample.subtitle,
                    onClick = { onSampleSelected(sample) },
                    testTag = "editor_sample_${sample.id}",
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurfaceHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
