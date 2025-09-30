package com.zegoggles.smssync.utils

import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Telephony
import android.util.Log
import com.zegoggles.smssync.App.TAG
import com.zegoggles.smssync.data.Contact
import com.zegoggles.smssync.data.PhotoMetadata
import com.zegoggles.smssync.data.Sms

@SuppressLint("Range") // Suppress lint warnings for getColumnIndexOrThrow
object ContentReader {

    fun readSms(context: Context, lastSyncDate: Long, maxToRead: Int): List<Sms> {
        Log.d(TAG, "Reading SMS messages newer than: $lastSyncDate, max items: $maxToRead")

        val smsList = mutableListOf<Sms>()
        val contentResolver = context.contentResolver
        val queryUri = Uri.parse("content://sms")

        val selection: String? = if (lastSyncDate > 0) "${Telephony.Sms.DATE} > ?" else null
        val selectionArgs: Array<String>? = if (lastSyncDate > 0) arrayOf(lastSyncDate.toString()) else null
        val sortOrder = "${Telephony.Sms.DATE} ASC" // Oldest first

        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(
                queryUri,
                arrayOf(
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE,
                    Telephony.Sms.TYPE
                ),
                selection,
                selectionArgs,
                sortOrder
            )

            if (cursor == null) {
                Log.e(TAG, "Cursor was null when querying SMS.")
                return emptyList()
            }

            Log.d(TAG, "Cursor query returned ${cursor.count} potential messages.")

            val shouldLimit = maxToRead > 0
            while (cursor.moveToNext()) {
                if (shouldLimit && smsList.size >= maxToRead) {
                    Log.d(TAG, "Reached max items per sync limit of $maxToRead.")
                    break
                }

                val address = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS))
                val body = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY))
                val date = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE))
                val type = cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE))

                if (address != null) {
                    smsList.add(Sms(address, body, date, type))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading SMS from content provider", e)
        } finally {
            cursor?.close()
        }

        Log.d(TAG, "Found ${smsList.size} SMS messages to sync.")
        return smsList
    }


    fun readContacts(context: Context, lastSyncDate: Long): List<Contact> {
        Log.d(TAG, "Reading contacts updated since: $lastSyncDate")
        val contactsMap = mutableMapOf<String, Contact>()
        val contentResolver = context.contentResolver

        val cursor = contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(
                ContactsContract.Data.CONTACT_ID,
                ContactsContract.Data.DISPLAY_NAME,
                ContactsContract.Data.MIMETYPE,
                ContactsContract.Data.DATA1
            ),
            "${ContactsContract.Data.CONTACT_LAST_UPDATED_TIMESTAMP} > ?", // selection
            arrayOf(lastSyncDate.toString()), // selectionArgs
            ContactsContract.Data.CONTACT_ID // sortOrder
        )

        cursor?.use {
            while (it.moveToNext()) {
                val contactId = it.getString(it.getColumnIndex(ContactsContract.Data.CONTACT_ID))
                val name = it.getString(it.getColumnIndex(ContactsContract.Data.DISPLAY_NAME))
                val mimeType = it.getString(it.getColumnIndex(ContactsContract.Data.MIMETYPE))
                val data = it.getString(it.getColumnIndex(ContactsContract.Data.DATA1))

                val contact = contactsMap[contactId] ?: Contact(contactId, name, null, null)

                when (mimeType) {
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                        if (contact.phoneNumber == null) {
                            contactsMap[contactId] = contact.copy(phoneNumber = data)
                        }
                    }
                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                        if (contact.email == null) {
                            contactsMap[contactId] = contact.copy(email = data)
                        }
                    }
                }
            }
        }

        val contactsList = contactsMap.values.toList()
        Log.d(TAG, "Found ${contactsList.size} updated contacts to sync.")
        return contactsList
    }

    fun readPhotos(context: Context, lastSyncDate: Long): List<Pair<Uri, PhotoMetadata>> {
        Log.d(TAG, "Reading photos newer than: $lastSyncDate")
        val mediaList = mutableListOf<Pair<Uri, PhotoMetadata>>()
        val contentResolver = context.contentResolver
        val queryUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE
        )

        // Date in MediaStore is in milliseconds, so our timestamp is already correct
        val selection = "${MediaStore.Images.Media.DATE_TAKEN} > ?"
        val selectionArgs = arrayOf(lastSyncDate.toString())
        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} ASC"

        val cursor = contentResolver.query(queryUri, projection, selection, selectionArgs, sortOrder)

        cursor?.use {
            while (it.moveToNext()) {
                val id = it.getLong(it.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                val name = it.getString(it.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME))
                val dateTaken = it.getLong(it.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN))
                val size = it.getLong(it.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE))
                val width = it.getInt(it.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH))
                val height = it.getInt(it.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT))
                val mimeType = it.getString(it.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE))

                val contentUri = ContentUris.withAppendedId(queryUri, id)

                // We create the metadata here but don't have the photoId or s3Key yet.
                // These will be filled in by the SyncWorker after getting the upload URL.
                val metadata = PhotoMetadata("", "", name, dateTaken, size, width, height, mimeType)
                mediaList.add(Pair(contentUri, metadata))
            }
        }
        Log.d(TAG, "Found ${mediaList.size} new photos to sync.")
        return mediaList
    }
}