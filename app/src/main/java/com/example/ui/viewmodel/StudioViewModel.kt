package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiEditResult
import com.example.ai.PhotoEditAiService
import com.example.data.AppDatabase
import com.example.data.AspectRatioOption
import com.example.data.CreationEntity
import com.example.data.CreationRepository
import com.example.data.EditPreset
import com.example.data.EditPresets
import com.example.data.EditTool
import com.example.data.ImageUtils
import com.example.data.SamplePhoto
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface EditGenerationState {
    data object Idle : EditGenerationState
    data object Processing : EditGenerationState
    data object Done : EditGenerationState
    data class Error(val message: String) : EditGenerationState
}

data class HistoryStep(
    val bitmap: Bitmap,
    val label: String,
    val tool: EditTool,
)

data class EditorUiState(
    val baseBitmap: Bitmap? = null,
    val currentEditedBitmap: Bitmap? = null,
    val history: List<HistoryStep> = emptyList(),
    val selectedTool: EditTool = EditTool.BACKGROUND,
    val selectedPreset: EditPreset? = EditPresets.forTool(EditTool.BACKGROUND).firstOrNull(),
    val customPrompt: String = "",
    val selectedRatio: AspectRatioOption = AspectRatioOption.ORIGINAL,
    val generationState: EditGenerationState = EditGenerationState.Idle,
    val isDecodingPhoto: Boolean = false,
    val lastAppliedTitle: String = "",
    val compareSliderFraction: Float = 0.5f,
    val selectedCreationForView: CreationEntity? = null,
    val creationsFilter: EditTool? = null,
) {
    val canGenerate: Boolean
        get() = baseBitmap != null &&
            generationState !is EditGenerationState.Processing &&
            (selectedPreset != null || customPrompt.isNotBlank())

    val displayBefore: Bitmap?
        get() = baseBitmap

    val displayAfter: Bitmap?
        get() = currentEditedBitmap
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService by lazy { PhotoEditAiService() }
    private val repository by lazy {
        val db = AppDatabase.getInstance(getApplication())
        CreationRepository(getApplication(), db.creationDao())
    }

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    val creations: StateFlow<List<CreationEntity>> by lazy {
        repository.allCreations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )
    }

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun selectTool(tool: EditTool) {
        val firstPreset = EditPresets.forTool(tool).firstOrNull()
        _uiState.update {
            it.copy(
                selectedTool = tool,
                selectedPreset = firstPreset,
                customPrompt = "",
                generationState = if (it.generationState is EditGenerationState.Error) {
                    EditGenerationState.Idle
                } else {
                    it.generationState
                },
            )
        }
    }

    fun selectPreset(preset: EditPreset) {
        _uiState.update {
            val togglingOff = it.selectedPreset?.id == preset.id
            it.copy(
                selectedPreset = if (togglingOff) null else preset,
                generationState = if (it.generationState is EditGenerationState.Error) {
                    EditGenerationState.Idle
                } else {
                    it.generationState
                },
            )
        }
    }

    fun updateCustomPrompt(value: String) {
        _uiState.update { it.copy(customPrompt = value) }
    }

    fun selectAspectRatio(ratio: AspectRatioOption) {
        _uiState.update { it.copy(selectedRatio = ratio) }
    }

    fun updateCompareSlider(fraction: Float) {
        _uiState.update { it.copy(compareSliderFraction = fraction.coerceIn(0.05f, 0.95f)) }
    }

    fun dismissError() {
        _uiState.update { it.copy(generationState = EditGenerationState.Idle) }
    }

    fun loadPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDecodingPhoto = true, generationState = EditGenerationState.Idle) }
            val bitmap = ImageUtils.decodeUriToBitmap(getApplication(), uri)
            if (bitmap != null) {
                _uiState.update {
                    it.copy(
                        baseBitmap = bitmap,
                        currentEditedBitmap = null,
                        history = emptyList(),
                        isDecodingPhoto = false,
                        compareSliderFraction = 0.5f,
                        lastAppliedTitle = "",
                    )
                }
            } else {
                _uiState.update { it.copy(isDecodingPhoto = false) }
                _events.emit("Could not open that photo. Please try another image.")
            }
        }
    }

    fun loadSamplePhoto(sample: SamplePhoto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDecodingPhoto = true, generationState = EditGenerationState.Idle) }
            val bitmap = ImageUtils.decodeResourceToBitmap(getApplication(), sample.drawableRes)
            if (bitmap != null) {
                _uiState.update {
                    it.copy(
                        baseBitmap = bitmap,
                        currentEditedBitmap = null,
                        history = emptyList(),
                        isDecodingPhoto = false,
                        compareSliderFraction = 0.5f,
                        lastAppliedTitle = "",
                    )
                }
            } else {
                _uiState.update { it.copy(isDecodingPhoto = false) }
                _events.emit("Could not load sample portrait.")
            }
        }
    }

    fun openCreationInEditor(creation: CreationEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDecodingPhoto = true, selectedCreationForView = null) }
            val edited = ImageUtils.decodeFileToBitmap(creation.editedPath)
            val original = ImageUtils.decodeFileToBitmap(creation.originalPath)
            if (edited != null) {
                _uiState.update {
                    it.copy(
                        baseBitmap = original ?: edited,
                        currentEditedBitmap = if (original != null) edited else null,
                        selectedTool = EditTool.fromId(creation.toolId),
                        selectedPreset = EditPresets.forTool(EditTool.fromId(creation.toolId)).firstOrNull(),
                        isDecodingPhoto = false,
                        generationState = EditGenerationState.Idle,
                        lastAppliedTitle = creation.title,
                        compareSliderFraction = 0.5f,
                    )
                }
            } else {
                _uiState.update { it.copy(isDecodingPhoto = false) }
                _events.emit("Saved photo file could not be loaded.")
            }
        }
    }

    fun generateEdit() {
        val state = _uiState.value
        val source = state.baseBitmap ?: return
        if (!state.canGenerate) return

        val preset = state.selectedPreset
        val custom = state.customPrompt.trim()
        val tool = state.selectedTool
        val title = when {
            preset != null && custom.isNotEmpty() -> "${preset.title} +"
            preset != null -> preset.title
            else -> "Custom ${tool.name.lowercase().replaceFirstChar { it.uppercase() }}"
        }
        val summary = when {
            preset != null && custom.isNotEmpty() -> "${preset.title} · $custom"
            preset != null -> preset.title
            else -> custom
        }

        viewModelScope.launch {
            _uiState.update { it.copy(generationState = EditGenerationState.Processing) }
            when (
                val result = aiService.editPhoto(
                    sourceBitmap = source,
                    tool = tool,
                    presetPrompt = preset?.prompt,
                    customInstruction = custom,
                    aspectRatioOption = state.selectedRatio,
                )
            ) {
                is AiEditResult.Success -> {
                    val newStep = HistoryStep(
                        bitmap = result.bitmap,
                        label = title,
                        tool = tool,
                    )
                    _uiState.update {
                        it.copy(
                            currentEditedBitmap = result.bitmap,
                            history = it.history + newStep,
                            generationState = EditGenerationState.Done,
                            lastAppliedTitle = title,
                            compareSliderFraction = 0.5f,
                        )
                    }
                    // Auto-save to local Creations history in background
                    runCatching {
                        repository.saveCreation(
                            tool = tool,
                            title = title,
                            promptSummary = summary,
                            originalBitmap = source,
                            editedBitmap = result.bitmap,
                        )
                    }
                }

                is AiEditResult.Error -> {
                    _uiState.update {
                        it.copy(generationState = EditGenerationState.Error(result.message))
                    }
                }
            }
        }
    }

    /** Promotes the current edited image to become the new base image so edits can be stacked. */
    fun commitEditAsNewBase() {
        val edited = _uiState.value.currentEditedBitmap ?: return
        _uiState.update {
            it.copy(
                baseBitmap = edited,
                currentEditedBitmap = null,
                generationState = EditGenerationState.Idle,
                customPrompt = "",
            )
        }
        viewModelScope.launch {
            _events.emit("Applied! Ready for your next edit")
        }
    }

    fun undoLastEdit() {
        _uiState.update { state ->
            if (state.history.size <= 1) {
                state.copy(
                    currentEditedBitmap = null,
                    history = emptyList(),
                    generationState = EditGenerationState.Idle,
                    lastAppliedTitle = "",
                )
            } else {
                val updatedHistory = state.history.dropLast(1)
                val previous = updatedHistory.last()
                state.copy(
                    currentEditedBitmap = previous.bitmap,
                    history = updatedHistory,
                    lastAppliedTitle = previous.label,
                    generationState = EditGenerationState.Done,
                )
            }
        }
    }

    fun resetToOriginal() {
        _uiState.update {
            it.copy(
                currentEditedBitmap = null,
                history = emptyList(),
                generationState = EditGenerationState.Idle,
                customPrompt = "",
                lastAppliedTitle = "",
            )
        }
    }

    fun saveCurrentToGallery() {
        val bitmap = _uiState.value.currentEditedBitmap ?: _uiState.value.baseBitmap ?: return
        viewModelScope.launch {
            val ok = ImageUtils.saveBitmapToGallery(getApplication(), bitmap)
            _events.emit(
                if (ok) "Saved to Gallery (Pictures/ChitraStudio)"
                else "Could not save photo to Gallery",
            )
        }
    }

    fun shareCurrentPhoto() {
        val state = _uiState.value
        val bitmap = state.currentEditedBitmap ?: state.baseBitmap ?: return
        viewModelScope.launch {
            ImageUtils.shareBitmap(
                context = getApplication(),
                bitmap = bitmap,
                title = state.lastAppliedTitle.ifBlank { "AI Edit" },
            )
        }
    }

    fun setCreationsFilter(tool: EditTool?) {
        _uiState.update { it.copy(creationsFilter = tool) }
    }

    fun viewCreation(creation: CreationEntity?) {
        _uiState.update { it.copy(selectedCreationForView = creation) }
    }

    fun deleteCreation(creation: CreationEntity) {
        viewModelScope.launch {
            repository.deleteCreation(creation)
            _uiState.update {
                if (it.selectedCreationForView?.id == creation.id) {
                    it.copy(selectedCreationForView = null)
                } else {
                    it
                }
            }
            _events.emit("Creation removed")
        }
    }

    fun saveCreationToGallery(creation: CreationEntity) {
        viewModelScope.launch {
            val bmp = ImageUtils.decodeFileToBitmap(creation.editedPath)
            val ok = bmp != null && ImageUtils.saveBitmapToGallery(getApplication(), bmp)
            _events.emit(
                if (ok) "Saved to Gallery (Pictures/ChitraStudio)"
                else "Could not save photo to Gallery",
            )
        }
    }

    fun shareCreation(creation: CreationEntity) {
        viewModelScope.launch {
            val bmp = ImageUtils.decodeFileToBitmap(creation.editedPath) ?: return@launch
            ImageUtils.shareBitmap(getApplication(), bmp, creation.title)
        }
    }
}
