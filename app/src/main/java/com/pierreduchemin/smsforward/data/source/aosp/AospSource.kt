package com.pierreduchemin.smsforward.data.source.aosp

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import com.pierreduchemin.smsforward.data.ContactModel

object AospSource {

    fun getContact(context: Context, contactUri: Uri): ContactModel? {
        val resolver = context.contentResolver
        val contactProjection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
        )
        val contact = resolver.query(
            contactUri,
            contactProjection,
            null,
            null,
            null,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return null
            }
            Triple(
                cursor.getLong(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)),
                cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
                ),
                cursor.getString(
                    cursor.getColumnIndexOrThrow(
                        ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
                    )
                ),
            )
        } ?: return null

        val phoneProjection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
        val phoneSelection = "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"
        val phoneSelectionArgs = arrayOf(contact.first.toString())
        val phoneSortOrder =
            "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                    "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC"
        return resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            phoneProjection,
            phoneSelection,
            phoneSelectionArgs,
            phoneSortOrder,
        )?.use { cursor ->
            if (!cursor.moveToFirst()) {
                return null
            }
            ContactModel(
                contact.second,
                contact.third,
                cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                ),
            )
        }
    }
}
