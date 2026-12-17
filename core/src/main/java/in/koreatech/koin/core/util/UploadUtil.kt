package `in`.koreatech.koin.core.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun handleSelectedImage(
    uri: Uri?,
    context: Context,
    uploadImage: (fileSize: Long, fileType: String, fileName: String, uri: Uri) -> Unit
) = withContext(Dispatchers.IO) {
    if (uri == null) return@withContext

    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (!cursor.moveToFirst()) return@use

        val fileNameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val fileSizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)

        val fileName = if (fileNameIndex != -1 && !cursor.isNull(fileNameIndex)) {
            cursor.getString(fileNameIndex)
        } else {
            uri.lastPathSegment
        } ?: return@use

        if (fileSizeIndex == -1 || cursor.isNull(fileSizeIndex)) return@use
        val fileSize = cursor.getLong(fileSizeIndex)
        val fileType = context.contentResolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileName.substringAfterLast(".").lowercase())
            ?: "image/*"

        if (!fileType.startsWith("image/")) return@use // handleSelectedImage is only for image type. So block if not image type
        uploadImage(fileSize, fileType, fileName, uri)
    }
}

suspend fun handleSelectedImages(
    uris: List<Uri>,
    context: Context,
    uploadImage: (fileSize: Long, fileType: String, fileName: String, uri: Uri) -> Unit
) = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext

    uris.forEach { uri ->
        handleSelectedImage(uri, context, uploadImage)
    }
}
