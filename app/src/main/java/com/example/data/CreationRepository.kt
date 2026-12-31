package com.example.data

import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class CreationRepository(
    private val context: Context,
    private val dao: CreationDao,
) {
    val allCreations: Flow<List<CreationEntity>> = dao.getAllCreations()

    suspend fun saveCreation(
        tool: EditTool,
        title: String,
        promptSummary: String,
        originalBitmap: Bitmap,
        editedBitmap: Bitmap,
    ): CreationEntity {
        val originalPath = ImageUtils.saveBitmapToInternalFile(context, originalBitmap, "orig")
        val editedPath = ImageUtils.saveBitmapToInternalFile(context, editedBitmap, "edit")
        val entity = CreationEntity(
            toolId = tool.id,
            title = title,
            promptSummary = promptSummary,
            originalPath = originalPath,
            editedPath = editedPath,
        )
        val newId = dao.insertCreation(entity)
        return entity.copy(id = newId)
    }

    suspend fun deleteCreation(creation: CreationEntity) {
        dao.deleteCreationById(creation.id)
        withContext(Dispatchers.IO) {
            runCatching { File(creation.originalPath).delete() }
            runCatching { File(creation.editedPath).delete() }
        }
    }
}
