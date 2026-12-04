package com.aibot.serabutin.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.aibot.serabutin.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Upload foto ke Cloudinary memakai upload preset unsigned (API secret tidak ada di aplikasi).
 * Mengembalikan secure_url untuk disimpan ke Firestore.
 */
class CloudinaryUploader(private val context: Context) {
    private val client = OkHttpClient()

    /** folder contoh: "serabutin/proofs/$taskId" atau "serabutin/avatars" */
    suspend fun upload(uri: Uri, folder: String): String = withContext(Dispatchers.IO) {
        check(BuildConfig.CLOUDINARY_CLOUD_NAME.isNotBlank()) {
            "CLOUDINARY_CLOUD_NAME belum diisi di local.properties"
        }
        val bytes = compress(uri, maxSide = 1600, quality = 80)
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "photo.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("upload_preset", BuildConfig.CLOUDINARY_UPLOAD_PRESET)
            .addFormDataPart("asset_folder", folder)
            .build()
        val url = "https://api.cloudinary.com/v1_1/${BuildConfig.CLOUDINARY_CLOUD_NAME}/image/upload"
        client.newCall(Request.Builder().url(url).post(body).build()).execute().use { res ->
            val text = res.body?.string().orEmpty()
            if (!res.isSuccessful) error("Upload gagal ${res.code}: $text")
            JSONObject(text).getString("secure_url")
        }
    }

    /** Kecilkan foto: sisi panjang maks. maxSide px, JPEG dengan kualitas tertentu. */
    fun compress(uri: Uri, maxSide: Int, quality: Int): ByteArray {
        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val w = info.size.width
            val h = info.size.height
            val scale = minOf(1f, maxSide.toFloat() / maxOf(w, h))
            decoder.setTargetSize((w * scale).toInt(), (h * scale).toInt())
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
    }
}
