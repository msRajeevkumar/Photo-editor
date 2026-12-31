package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AspectRatioOption
import com.example.data.EditTool
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "PhotoEditAiService"
private const val IMAGE_EDIT_MODEL = "gemini-nano-banana-2.1"
private const val EDIT_TIMEOUT_MS = 65_000L

sealed interface AiEditResult {
    data class Success(val bitmap: Bitmap, val appliedPrompt: String) : AiEditResult
    data class Error(val message: String) : AiEditResult
}

/**
 * Performs real AI image editing via Firebase AI Logic (gemini-nano-banana-2.1).
 * Never substitutes mock drawings or fallback assets when inference fails.
 */
class PhotoEditAiService {

    private fun buildModel(aspectRatioOption: AspectRatioOption): GenerativeModel {
        val mappedRatio = when (aspectRatioOption) {
            AspectRatioOption.ORIGINAL -> null
            AspectRatioOption.SQUARE -> AspectRatio.SQUARE_1x1
            AspectRatioOption.PORTRAIT -> AspectRatio.PORTRAIT_3x4
            AspectRatioOption.STORY -> AspectRatio.PORTRAIT_9x16
            AspectRatioOption.LANDSCAPE -> AspectRatio.LANDSCAPE_16x9
        }

        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            if (mappedRatio != null) {
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(mappedRatio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        }

        return Firebase.ai.generativeModel(
            modelName = IMAGE_EDIT_MODEL,
            generationConfig = config,
        )
    }

    private fun composeInstruction(
        tool: EditTool,
        presetPrompt: String?,
        customInstruction: String,
    ): String {
        val userPart = customInstruction.trim()
        val combinedRequest = when {
            presetPrompt != null && userPart.isNotEmpty() -> "$presetPrompt. Additional details: $userPart"
            userPart.isNotEmpty() -> userPart
            presetPrompt != null -> presetPrompt
            else -> ""
        }

        return when (tool) {
            EditTool.BACKGROUND ->
                "Edit this photo by changing ONLY the background to: $combinedRequest. " +
                    "Keep the main person/subject, face, expression, hair, pose, and clothing completely unchanged and natural. " +
                    "Match lighting, shadows, depth of field, and color grading seamlessly so the subject blends photorealistically into the new background."

            EditTool.CLEAN ->
                "Restore, clean, and enhance this photo: $combinedRequest. " +
                    "Keep the exact person's identity, facial features, expression, pose, and clothing faithful to the original. " +
                    "Deliver crisp DSLR-quality clarity, balanced natural lighting, clean skin texture (not overly plastic), and zero artifacts or watermarks."

            EditTool.OUTFIT ->
                "Edit this photo by changing the subject's clothing/outfit to: $combinedRequest. " +
                    "Keep the person's face, hair, expression, skin tone, body pose, hands, and background completely unchanged. " +
                    "Ensure natural fabric folds, realistic shadows, accurate collar/neck fit, and seamless lighting matching the original photo."

            EditTool.STYLE ->
                "Transform this entire photo into this visual style: $combinedRequest. " +
                    "Preserve the recognizable likeness, composition, pose, and key subject details while re-rendering lighting, textures, colors, and atmosphere faithfully in the requested style. No text or watermarks."
        }
    }

    suspend fun editPhoto(
        sourceBitmap: Bitmap,
        tool: EditTool,
        presetPrompt: String?,
        customInstruction: String,
        aspectRatioOption: AspectRatioOption,
    ): AiEditResult {
        val instruction = composeInstruction(tool, presetPrompt, customInstruction)
        return try {
            val model = buildModel(aspectRatioOption)
            val response = withTimeout(EDIT_TIMEOUT_MS) {
                model.generateContent(
                    content {
                        image(sourceBitmap)
                        text(instruction)
                    },
                )
            }

            val outputBitmap = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image

            if (outputBitmap != null) {
                AiEditResult.Success(bitmap = outputBitmap, appliedPrompt = instruction)
            } else {
                val blockReason = response.promptFeedback?.blockReason?.name
                val finishReason = response.candidates.firstOrNull()?.finishReason?.name
                Log.e(TAG, "No ImagePart returned. blockReason=$blockReason finishReason=$finishReason")
                val detail = when {
                    blockReason != null -> "Request was blocked ($blockReason). Try a different prompt."
                    finishReason != null && finishReason != "STOP" -> "Editing stopped ($finishReason). Try adjusting your prompt."
                    else -> "AI did not return an edited image. Please try again with a clearer prompt."
                }
                AiEditResult.Error(detail)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image editing timed out after ${EDIT_TIMEOUT_MS}ms", e)
            AiEditResult.Error("Editing timed out after 65 seconds. Please check your connection and try again.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Quota exceeded during image editing", e)
            AiEditResult.Error("AI quota reached. Please verify your Firebase Blaze plan or try again shortly.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image editing failed", e)
            val raw = e.localizedMessage ?: "AI image editing failed."
            AiEditResult.Error(raw)
        }
    }
}
