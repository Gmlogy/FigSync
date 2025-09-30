package com.zegoggles.smssync.api

// --- ADD THESE IMPORTS ---
import android.provider.Telephony
import com.zegoggles.smssync.data.Sms
import com.zegoggles.smssync.data.Contact
import com.zegoggles.smssync.data.ContactsRequest
import com.zegoggles.smssync.data.PhotoMetadata
import com.zegoggles.smssync.data.UploadUrlRequest
import com.zegoggles.smssync.data.UploadUrlResponse
// import com.zegoggles.smssync.data.Sms
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * Defines all the API endpoints for our backend.
 * Retrofit will generate the implementation of this interface.
 */
interface ApiService {

    /**
     * Sends a batch of SMS messages to the backend for synchronization.
     *
     * @param idToken The user's Cognito JWT token for authentication.
     * @param smsList The list of SMS message objects to sync.
     * @return A Retrofit Response. We don't expect a body on success (201 Created).
     */
    @POST("sms-batch") // This path must match the one in your API Gateway
    suspend fun syncSmsBatch(
        @Header("Authorization") idToken: String,
        @Body smsList: List<Sms>
    ): Response<Unit>

    // TODO: Add more endpoints here as you build them
    // @POST("contacts-batch")
    @POST("contacts")
    suspend fun syncContactsBatch(
        @Header("Authorization") idToken: String,
        @Body request: ContactsRequest
    ): Response<Unit>
    // suspend fun syncContactsBatch(...)

    // @POST("photos/upload-url")
    @POST("photos/upload-url")
    suspend fun getUploadUrl(
        @Header("Authorization") idToken: String,
        @Body request: UploadUrlRequest
    ): Response<UploadUrlResponse>

    @POST("photos")
    suspend fun savePhotoMetadata(
        @Header("Authorization") idToken: String,
        @Body metadata: PhotoMetadata
    ): Response<Unit>
    // suspend fun getPhotoUploadUrl(...)
}