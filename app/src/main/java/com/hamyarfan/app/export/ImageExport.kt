package com.hamyarfan.app.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ImageExport {

    /** ذخیره JPG در گالری (پوشه Pictures/HamyarFan). */
    fun saveToGallery(context: Context, bitmap: Bitmap, name: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$name.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/HamyarFan")
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                )
                if (uri == null) {
                    false
                } else {
                    context.contentResolver.openOutputStream(uri)?.use {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
                    }
                    true
                }
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "HamyarFan")
                dir.mkdirs()
                FileOutputStream(File(dir, "$name.jpg")).use {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
                }
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    /** ارسال تصویر فاکتور به واتساپ، تلگرام، ایتا و ... */
    fun share(context: Context, bitmap: Bitmap, name: String) {
        val dir = File(context.cacheDir, "images")
        dir.mkdirs()
        val file = File(dir, "$name.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "ارسال فاکتور"))
    }
}
