package `in`.koreatech.koin.feature.timetable

import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import `in`.koreatech.koin.feature.timetable.utils.BitmapUtils
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class BitmapUtilsTest {
    @Test
    fun `저장된_이미지를_열면_원래_그림의_왼쪽과_오른쪽_색상이_유지된다`() {
        val pixels = IntArray(64 * 32) { if (it % 64 < 32) Color.RED else Color.BLUE }
        val original = Bitmap.createBitmap(pixels, 64, 32, Bitmap.Config.ARGB_8888)
        try {
            withStoredTimetableImage(original) { decoded ->
                val left = decoded.getPixel(decoded.width / 4, decoded.height / 2)
                val right = decoded.getPixel(3 * decoded.width / 4, decoded.height / 2)
                assertTrue("왼쪽은 빨강이어야 한다", Color.red(left) > Color.blue(left) && Color.red(left) > Color.green(left))
                assertTrue("오른쪽은 파랑이어야 한다", Color.blue(right) > Color.red(right) && Color.blue(right) > Color.green(right))
            }
        } finally {
            original.recycle()
        }
    }
}

internal fun withStoredTimetableImage(original: Bitmap, inspect: (Bitmap) -> Unit) {
    val base = InstrumentationRegistry.getInstrumentation().targetContext
    val output = File.createTempFile("grid-export", null, base.cacheDir)
    try {
        val provider = ImageOutput(output)
        provider.attachInfo(base, ProviderInfo().apply { authority = MediaStore.AUTHORITY })
        val isolated = ContentResolver.wrap(provider)
        val context = object : ContextWrapper(base) {
            override fun getContentResolver(): ContentResolver = isolated
            override fun getApplicationContext(): Context = this
        }
        assertTrue(BitmapUtils(context).saveBitmapImage(original))
        val decoded = requireNotNull(BitmapFactory.decodeFile(output.path)) { "결과를 이미지로 열 수 없다" }
        try {
            inspect(decoded)
        } finally {
            decoded.recycle()
        }
    } finally {
        output.delete()
    }
}

private class ImageOutput(private val file: File) : ContentProvider() {
    override fun onCreate() = true
    override fun insert(uri: Uri, values: ContentValues?): Uri = ContentUris.withAppendedId(uri, 1)
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
    override fun getType(uri: Uri): String = "image/*"
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 1
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = if (file.delete()) 1 else 0
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
}
