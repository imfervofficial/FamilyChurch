package com.familychurch.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

class CloudinaryManager {
    
    companion object {
        // Allowed image MIME types
        private val ALLOWED_IMAGE_TYPES = setOf(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp"
        )
        
        // Allowed file extensions
        private val ALLOWED_EXTENSIONS = setOf(
            "jpg", "jpeg", "png", "webp"
        )
        
        private const val MAX_FILE_SIZE = 10 * 1024 * 1024 // 10MB
    }
    
    /**
     * Validates if the file is a safe image type
     * CWE-434: Unrestricted Upload of File with Dangerous Type
     */
    private fun validateImageFile(context: Context, uri: Uri): Result<Unit> {
        return try {
            // Check MIME type (primary validation)
            val mimeType = context.contentResolver.getType(uri)
            if (mimeType == null || !ALLOWED_IMAGE_TYPES.contains(mimeType.lowercase())) {
                return Result.failure(Exception("Invalid file type. Only JPEG, PNG, and WebP images are allowed."))
            }
            
            // Check file size
            val inputStream = context.contentResolver.openInputStream(uri)
            val fileSize = inputStream?.available() ?: 0
            inputStream?.close()
            
            if (fileSize > MAX_FILE_SIZE) {
                return Result.failure(Exception("File too large. Maximum size is 10MB."))
            }
            
            if (fileSize == 0) {
                return Result.failure(Exception("File is empty or cannot be read."))
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("File validation failed: ${e.message}"))
        }
    }
    
    fun initialize(context: Context) {
        val config = hashMapOf(
            "cloud_name" to context.getString(R.string.cloudinary_cloud_name),
            "api_key" to context.getString(R.string.cloudinary_api_key),
            "api_secret" to context.getString(R.string.cloudinary_api_secret)
        )
        MediaManager.init(context, config)
    }
    
    private fun compressImage(context: Context, imageUri: Uri): Uri? {
        return try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            
            if (originalBitmap == null) return null
            
            // Calculate new dimensions (max 1024x1024)
            val maxSize = 1024
            // CWE-190: Prevent integer overflow in ratio calculation
            val widthRatio = if (originalBitmap.width > 0) {
                maxSize.toFloat() / originalBitmap.width
            } else 1f
            val heightRatio = if (originalBitmap.height > 0) {
                maxSize.toFloat() / originalBitmap.height
            } else 1f
            val ratio = minOf(widthRatio, heightRatio, 1f) // Never scale up
            
            // Ensure dimensions are positive and within bounds
            val newWidth = (originalBitmap.width * ratio).toInt().coerceIn(1, maxSize)
            val newHeight = (originalBitmap.height * ratio).toInt().coerceIn(1, maxSize)
            
            // Resize bitmap
            val resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
            
            // Compress to JPEG with quality adjustment
            val outputStream = ByteArrayOutputStream()
            var quality = 85
            
            do {
                outputStream.reset()
                resizedBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
                quality -= 10
            } while (outputStream.size() > 2 * 1024 * 1024 && quality > 10) // Keep under 2MB
            
            // Save compressed image to temp file
            val tempFile = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
            val fileOutputStream = FileOutputStream(tempFile)
            fileOutputStream.write(outputStream.toByteArray())
            fileOutputStream.close()
            
            originalBitmap.recycle()
            resizedBitmap.recycle()
            
            android.util.Log.d("CloudinaryManager", "Image compressed: ${outputStream.size() / 1024}KB")
            Uri.fromFile(tempFile)
            
        } catch (e: Exception) {
            android.util.Log.e("CloudinaryManager", "Compression failed: ${e.message}")
            null
        }
    }
    suspend fun uploadProfileImage(imageUri: Uri, userId: String, context: Context): Result<String> {
        // CWE-434: Validate file type before upload
        val validationResult = validateImageFile(context, imageUri)
        if (validationResult.isFailure) {
            return Result.failure(validationResult.exceptionOrNull()!!)
        }
        
        // Sanitize userId to prevent path traversal (CWE-22)
        val sanitizedUserId = userId.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        
        return suspendCancellableCoroutine { continuation ->
            try {
                // Check original file size
                val inputStream = context.contentResolver.openInputStream(imageUri)
                val originalSize = inputStream?.available() ?: 0
                inputStream?.close()
                
                val maxSizeBytes = 2 * 1024 * 1024 // 2MB
                var finalUri = imageUri
                
                // If image is larger than 2MB, compress it
                if (originalSize > maxSizeBytes) {
                    android.util.Log.d("CloudinaryManager", "Image too large (${String.format("%.1f", originalSize / (1024.0 * 1024.0))}MB), compressing...")
                    val compressedUri = compressImage(context, imageUri)
                    if (compressedUri != null) {
                        finalUri = compressedUri
                        val compressedStream = context.contentResolver.openInputStream(compressedUri)
                        val compressedSize = compressedStream?.available() ?: 0
                        compressedStream?.close()
                        android.util.Log.d("CloudinaryManager", "Image compressed from ${String.format("%.1f", originalSize / (1024.0 * 1024.0))}MB to ${String.format("%.1f", compressedSize / 1024.0)}KB")
                    } else {
                        continuation.resume(Result.failure(Exception("Failed to compress image. Please try a different image.")))
                        return@suspendCancellableCoroutine
                    }
                }
                
                android.util.Log.d("CloudinaryManager", "Starting upload for URI: $finalUri")
                
                MediaManager.get().upload(finalUri)
                    .option("public_id", "profile_images/$sanitizedUserId")
                    .option("folder", "family_church")
                    .option("resource_type", "image")
                    .callback(object : UploadCallback {
                        override fun onStart(requestId: String) {
                            android.util.Log.d("CloudinaryManager", "Upload started: $requestId")
                        }
                        
                        override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                            // CWE-190: Safe integer arithmetic with overflow protection
                            val progress = if (totalBytes > 0) {
                                ((bytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                            } else 0
                            android.util.Log.d("CloudinaryManager", "Upload progress: $progress%")
                        }
                        
                        override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                            val imageUrl = resultData["secure_url"] as? String
                            android.util.Log.d("CloudinaryManager", "Upload success: $imageUrl")
                            
                            // Clean up temp file if it was compressed
                            if (finalUri != imageUri) {
                                try {
                                    val tempFile = File(finalUri.path!!)
                                    if (tempFile.exists()) tempFile.delete()
                                } catch (e: Exception) {
                                    android.util.Log.w("CloudinaryManager", "Failed to delete temp file: ${e.message}")
                                }
                            }
                            
                            if (imageUrl != null) {
                                continuation.resume(Result.success(imageUrl))
                            } else {
                                continuation.resume(Result.failure(Exception("No URL returned")))
                            }
                        }
                        
                        override fun onError(requestId: String, error: ErrorInfo) {
                            android.util.Log.e("CloudinaryManager", "Upload error: ${error.description}")
                            
                            // Clean up temp file if it was compressed
                            if (finalUri != imageUri) {
                                try {
                                    val tempFile = File(finalUri.path!!)
                                    if (tempFile.exists()) tempFile.delete()
                                } catch (e: Exception) {
                                    android.util.Log.w("CloudinaryManager", "Failed to delete temp file: ${e.message}")
                                }
                            }
                            
                            continuation.resume(Result.failure(Exception(error.description)))
                        }
                        
                        override fun onReschedule(requestId: String, error: ErrorInfo) {
                            android.util.Log.w("CloudinaryManager", "Upload rescheduled: ${error.description}")
                        }
                    })
                    .dispatch()
                    
            } catch (e: Exception) {
                android.util.Log.e("CloudinaryManager", "Upload failed: ${e.message}", e)
                continuation.resume(Result.failure(e))
            }
        }
    }
    
    suspend fun uploadPostImage(imageUri: Uri, context: Context): Result<String> {
        // CWE-434: Validate file type before upload
        val validationResult = validateImageFile(context, imageUri)
        if (validationResult.isFailure) {
            return Result.failure(validationResult.exceptionOrNull()!!)
        }
        
        return suspendCancellableCoroutine { continuation ->
            try {
                val inputStream = context.contentResolver.openInputStream(imageUri)
                val originalSize = inputStream?.available() ?: 0
                inputStream?.close()
                
                val maxSizeBytes = 2 * 1024 * 1024 // 2MB
                var finalUri = imageUri
                
                if (originalSize > maxSizeBytes) {
                    val compressedUri = compressImage(context, imageUri)
                    if (compressedUri != null) {
                        finalUri = compressedUri
                    } else {
                        continuation.resume(Result.failure(Exception("Failed to compress image")))
                        return@suspendCancellableCoroutine
                    }
                }
                
                val postId = "post_${System.currentTimeMillis()}"
                
                MediaManager.get().upload(finalUri)
                    .option("public_id", "post_images/$postId")
                    .option("folder", "family_church")
                    .option("resource_type", "image")
                    .callback(object : UploadCallback {
                        override fun onStart(requestId: String) {}
                        override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}
                        
                        override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                            val imageUrl = resultData["secure_url"] as? String
                            if (finalUri != imageUri) {
                                try {
                                    File(finalUri.path!!).delete()
                                } catch (e: Exception) {}
                            }
                            if (imageUrl != null) {
                                continuation.resume(Result.success(imageUrl))
                            } else {
                                continuation.resume(Result.failure(Exception("No URL returned")))
                            }
                        }
                        
                        override fun onError(requestId: String, error: ErrorInfo) {
                            if (finalUri != imageUri) {
                                try {
                                    File(finalUri.path!!).delete()
                                } catch (e: Exception) {}
                            }
                            continuation.resume(Result.failure(Exception(error.description)))
                        }
                        
                        override fun onReschedule(requestId: String, error: ErrorInfo) {}
                    })
                    .dispatch()
                    
            } catch (e: Exception) {
                continuation.resume(Result.failure(e))
            }
        }
    }
    
    suspend fun uploadCoverImage(imageUri: Uri, userId: String, context: Context): Result<String> {
        // CWE-434: Validate file type before upload
        val validationResult = validateImageFile(context, imageUri)
        if (validationResult.isFailure) {
            return Result.failure(validationResult.exceptionOrNull()!!)
        }
        
        // Sanitize userId to prevent path traversal (CWE-22)
        val sanitizedUserId = userId.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        
        return suspendCancellableCoroutine { continuation ->
            try {
                // Check original file size
                val inputStream = context.contentResolver.openInputStream(imageUri)
                val originalSize = inputStream?.available() ?: 0
                inputStream?.close()
                
                val maxSizeBytes = 3 * 1024 * 1024 // 3MB for cover images (larger than profile)
                var finalUri = imageUri
                
                // If image is larger than 3MB, compress it
                if (originalSize > maxSizeBytes) {
                    android.util.Log.d("CloudinaryManager", "Cover image too large (${String.format("%.1f", originalSize / (1024.0 * 1024.0))}MB), compressing...")
                    val compressedUri = compressImage(context, imageUri)
                    if (compressedUri != null) {
                        finalUri = compressedUri
                        val compressedStream = context.contentResolver.openInputStream(compressedUri)
                        val compressedSize = compressedStream?.available() ?: 0
                        compressedStream?.close()
                        android.util.Log.d("CloudinaryManager", "Cover image compressed from ${String.format("%.1f", originalSize / (1024.0 * 1024.0))}MB to ${String.format("%.1f", compressedSize / 1024.0)}KB")
                    } else {
                        continuation.resume(Result.failure(Exception("Failed to compress cover image. Please try a different image.")))
                        return@suspendCancellableCoroutine
                    }
                }
                
                android.util.Log.d("CloudinaryManager", "Starting cover image upload for URI: $finalUri")
                
                MediaManager.get().upload(finalUri)
                    .option("public_id", "cover_images/$sanitizedUserId")
                    .option("folder", "family_church")
                    .option("resource_type", "image")
                    .callback(object : UploadCallback {
                        override fun onStart(requestId: String) {
                            android.util.Log.d("CloudinaryManager", "Cover upload started: $requestId")
                        }
                        
                        override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                            // CWE-190: Safe integer arithmetic with overflow protection
                            val progress = if (totalBytes > 0) {
                                ((bytes * 100) / totalBytes).toInt().coerceIn(0, 100)
                            } else 0
                            android.util.Log.d("CloudinaryManager", "Cover upload progress: $progress%")
                        }
                        
                        override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                            val imageUrl = resultData["secure_url"] as? String
                            android.util.Log.d("CloudinaryManager", "Cover upload success: $imageUrl")
                            
                            // Clean up temp file if it was compressed
                            if (finalUri != imageUri) {
                                try {
                                    val tempFile = File(finalUri.path!!)
                                    if (tempFile.exists()) tempFile.delete()
                                } catch (e: Exception) {
                                    android.util.Log.w("CloudinaryManager", "Failed to delete temp file: ${e.message}")
                                }
                            }
                            
                            if (imageUrl != null) {
                                continuation.resume(Result.success(imageUrl))
                            } else {
                                continuation.resume(Result.failure(Exception("No URL returned")))
                            }
                        }
                        
                        override fun onError(requestId: String, error: ErrorInfo) {
                            android.util.Log.e("CloudinaryManager", "Cover upload error: ${error.description}")
                            
                            // Clean up temp file if it was compressed
                            if (finalUri != imageUri) {
                                try {
                                    val tempFile = File(finalUri.path!!)
                                    if (tempFile.exists()) tempFile.delete()
                                } catch (e: Exception) {
                                    android.util.Log.w("CloudinaryManager", "Failed to delete temp file: ${e.message}")
                                }
                            }
                            
                            continuation.resume(Result.failure(Exception(error.description)))
                        }
                        
                        override fun onReschedule(requestId: String, error: ErrorInfo) {
                            android.util.Log.w("CloudinaryManager", "Cover upload rescheduled: ${error.description}")
                        }
                    })
                    .dispatch()
                    
            } catch (e: Exception) {
                android.util.Log.e("CloudinaryManager", "Cover upload failed: ${e.message}", e)
                continuation.resume(Result.failure(e))
            }
        }
    }
    
    /**
     * Gets profile image URL with sanitized userId
     * CWE-22: Path Traversal Prevention
     */
    fun getProfileImageUrl(userId: String): String {
        val sanitizedUserId = userId.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val timestamp = System.currentTimeMillis()
        return "https://res.cloudinary.com/dwqaau0sd/image/upload/v$timestamp/family_church/profile_images/$sanitizedUserId.jpg"
    }
    
    /**
     * Gets cover image URL with sanitized userId
     * CWE-22: Path Traversal Prevention
     */
    fun getCoverImageUrl(userId: String): String {
        val sanitizedUserId = userId.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val timestamp = System.currentTimeMillis()
        return "https://res.cloudinary.com/dwqaau0sd/image/upload/v$timestamp/family_church/cover_images/$sanitizedUserId.jpg"
    }
}