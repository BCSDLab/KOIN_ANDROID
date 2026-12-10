package `in`.koreatech.koin.ui.timetablev2

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import java.io.Closeable

/** Receipts for individual downloads in the isolated test app. Never delete by selection. */
internal class OwnedTimetableDownloads : Closeable {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val resolver = context.contentResolver
    private val table = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    private val receipts = mutableListOf<Uri>()

    fun decodeAfter(download: () -> Unit): Bitmap {
        val before = imageIds()
        download()
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (true) {
            val newIds = imageIds() - before
            if (newIds.isNotEmpty()) {
                val uri = ContentUris.withAppendedId(table, newIds.single())
                receipts.add(uri)
                return requireNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }) { "Unreadable downloaded timetable" }
            }
            check(SystemClock.uptimeMillis() < deadline) { "No newly published timetable image owned by the app" }
            SystemClock.sleep(25)
        }
    }

    private fun imageIds(): Set<Long> {
        val selection = "${MediaStore.MediaColumns.OWNER_PACKAGE_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.IS_PENDING} = 0"
        return requireNotNull(resolver.query(table, arrayOf(MediaStore.Images.Media._ID), selection, arrayOf(context.packageName, "Pictures/koin/"), null)).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }
    }

    override fun close() {
        for (uri in receipts) resolver.delete(uri, null, null)
    }
}
