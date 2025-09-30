package com.zegoggles.smssync.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.zegoggles.smssync.App.TAG
import com.zegoggles.smssync.api.RetrofitClient
import com.zegoggles.smssync.auth.CognitoAuth
import com.zegoggles.smssync.data.ContactsRequest
import com.zegoggles.smssync.data.PhotoMetadata
import com.zegoggles.smssync.data.Sms
import com.zegoggles.smssync.data.UploadUrlRequest
import com.zegoggles.smssync.mail.DataType
import com.zegoggles.smssync.preferences.Preferences
import com.zegoggles.smssync.utils.ContentReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class SyncWorker(private val appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    private val preferences = Preferences(appContext)
    private val okHttpClient = OkHttpClient()

    companion object {
        const val PROGRESS = "progress"
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "SyncWorker started! Modern background sync initiated.")
        setProgress(workDataOf(PROGRESS to 0))

        try {
            val freshToken = getFreshToken()
            val enabledTypes = preferences.dataTypePreferences.enabled()
            if (enabledTypes.isEmpty()) {
                setProgress(workDataOf(PROGRESS to 100))
                return Result.success()
            }

            if (!hasPermissionsFor(enabledTypes)) {
                return Result.failure()
            }

            val smsToSync = if (enabledTypes.contains(DataType.SMS)) ContentReader.readSms(appContext, preferences.dataTypePreferences.getMaxSyncedDate(DataType.SMS), preferences.maxItemsPerSync) else emptyList()
            val contactsToSync = if (enabledTypes.contains(DataType.CONTACTS)) ContentReader.readContacts(appContext, preferences.dataTypePreferences.getMaxSyncedDate(DataType.CONTACTS)) else emptyList()
            val photosToSync = if (enabledTypes.contains(DataType.PHOTOS)) ContentReader.readPhotos(appContext, preferences.dataTypePreferences.getMaxSyncedDate(DataType.PHOTOS)) else emptyList()

            val totalItems = smsToSync.size + contactsToSync.size + photosToSync.size
            var syncedItems = 0

            if (totalItems == 0) {
                Log.i(TAG, "No new items to sync.")
                setProgress(workDataOf(PROGRESS to 100))
                return Result.success()
            }

            if (smsToSync.isNotEmpty()) {
                syncSms(freshToken, smsToSync)
                syncedItems += smsToSync.size
                setProgress(workDataOf(PROGRESS to (syncedItems * 100 / totalItems)))
            }
            if (isStopped) return Result.failure()

            if (contactsToSync.isNotEmpty()) {
                syncContacts(freshToken, contactsToSync) { count ->
                    syncedItems += count
                    setProgress(workDataOf(PROGRESS to (syncedItems * 100 / totalItems)))
                }
            }
            if (isStopped) return Result.failure()

            if (photosToSync.isNotEmpty()) {
                syncPhotos(freshToken, photosToSync) {
                    syncedItems += 1
                    setProgress(workDataOf(PROGRESS to (syncedItems * 100 / totalItems)))
                }
            }
            if (isStopped) return Result.failure()

            Log.i(TAG, "SyncWorker finished all tasks successfully.")
            setProgress(workDataOf(PROGRESS to 100))
            return Result.success()

        } catch (e: Exception) {
            Log.e(TAG, "SyncWorker failed with an exception.", e)
            return Result.retry()
        }
    }

    private suspend fun getFreshToken(): String = suspendCancellableCoroutine { continuation ->
        val cognitoAuth = CognitoAuth.getInstance(appContext)
        cognitoAuth.getValidToken(object : CognitoAuth.TokenListener {
            override fun onSuccess(idToken: String) {
                if (continuation.isActive) continuation.resume(idToken)
            }
            override fun onFailure(exception: Exception) {
                if (continuation.isActive) continuation.resumeWithException(exception)
            }
        })
    }

    private suspend fun syncSms(token: String, smsList: List<Sms>) {
        Log.d(TAG, "Syncing ${smsList.size} SMS messages.")
        val response = RetrofitClient.instance.syncSmsBatch("Bearer $token", smsList)
        if (response.isSuccessful) {
            val newMaxDate = smsList.maxOf { it.date }
            preferences.dataTypePreferences.setMaxSyncedDate(DataType.SMS, newMaxDate)
            Log.i(TAG, "Successfully synced ${smsList.size} SMS. New max date is: $newMaxDate")
        } else {
            throw Exception("API Error syncing SMS: ${response.code()} - ${response.message()}")
        }
    }

    // --- THIS IS THE FIX (Part 1) ---
    private suspend fun syncContacts(token: String, contactsList: List<com.zegoggles.smssync.data.Contact>, onBatchSynced: suspend (Int) -> Unit) {
        contactsList.chunked(25).forEach { batch ->
            if (isStopped) return
            Log.d(TAG, "Syncing a batch of ${batch.size} contacts.")
            val request = ContactsRequest(contacts = batch)
            val response = RetrofitClient.instance.syncContactsBatch("Bearer $token", request)
            if (!response.isSuccessful) {
                throw Exception("API Error syncing contacts: ${response.code()} - ${response.message()}")
            }
            onBatchSynced(batch.size)
        }
        val newMaxDate = System.currentTimeMillis()
        preferences.dataTypePreferences.setMaxSyncedDate(DataType.CONTACTS, newMaxDate)
        Log.i(TAG, "Successfully synced ${contactsList.size} contacts. New max date is: $newMaxDate")
    }

    // --- THIS IS THE FIX (Part 2) ---
    private suspend fun syncPhotos(token: String, mediaToUpload: List<Pair<Uri, PhotoMetadata>>, onPhotoSynced: suspend () -> Unit) {
        var latestDateSynced = preferences.dataTypePreferences.getMaxSyncedDate(DataType.PHOTOS)
        for ((uri, metadata) in mediaToUpload) {
            if (isStopped) return

            Log.d(TAG, "Starting upload process for ${metadata.fileName}")

            val urlRequest = UploadUrlRequest(metadata.fileName, metadata.mimeType)
            val urlResponse = RetrofitClient.instance.getUploadUrl("Bearer $token", urlRequest)
            if (!urlResponse.isSuccessful || urlResponse.body() == null) {
                throw Exception("Failed to get upload URL: ${urlResponse.code()}")
            }
            val uploadDetails = urlResponse.body()!!

            val uploadSuccess = uploadFileToS3(uploadDetails.uploadUrl, uri, metadata.mimeType)
            if (!uploadSuccess) {
                Log.e(TAG, "Failed to upload ${metadata.fileName} to S3.")
                continue
            }
            Log.d(TAG, "Successfully uploaded ${metadata.fileName} to S3.")

            val finalMetadata = metadata.copy(
                photoId = uploadDetails.photoId,
                s3Key = uploadDetails.s3Key
            )
            val metadataResponse = RetrofitClient.instance.savePhotoMetadata("Bearer $token", finalMetadata)
            if (!metadataResponse.isSuccessful) {
                throw Exception("Failed to save photo metadata: ${metadataResponse.code()}")
            }
            Log.i(TAG, "Successfully saved metadata for ${metadata.fileName}")

            if (metadata.takenDate > latestDateSynced) {
                latestDateSynced = metadata.takenDate
            }
            onPhotoSynced()
        }
        preferences.dataTypePreferences.setMaxSyncedDate(DataType.PHOTOS, latestDateSynced)
    }

    private fun uploadFileToS3(uploadUrl: String, fileUri: Uri, contentType: String): Boolean {
        return try {
            appContext.contentResolver.openInputStream(fileUri)?.use { inputStream ->
                val requestBody = inputStream.readBytes().toRequestBody(contentType.toMediaTypeOrNull())
                val request = Request.Builder()
                    .url(uploadUrl)
                    .put(requestBody)
                    .build()
                val response = okHttpClient.newCall(request).execute()
                response.isSuccessful
            } ?: false
        } catch (e: Exception) {
            Log.e(TAG, "S3 upload failed", e)
            false
        }
    }

    private fun hasPermissionsFor(enabledTypes: Set<DataType>): Boolean {
        val neededPermissions = mutableSetOf<String>()
        if (enabledTypes.contains(DataType.SMS)) neededPermissions.add(Manifest.permission.READ_SMS)
        if (enabledTypes.contains(DataType.CONTACTS)) neededPermissions.add(Manifest.permission.READ_CONTACTS)
        if (enabledTypes.contains(DataType.CALLLOG)) neededPermissions.add(Manifest.permission.READ_CALL_LOG)

        val photoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (enabledTypes.contains(DataType.PHOTOS)) neededPermissions.add(photoPermission)

        return neededPermissions.all {
            ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED
        }
    }
}