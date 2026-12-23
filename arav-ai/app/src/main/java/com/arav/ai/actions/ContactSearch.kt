package com.arav.ai.actions

import android.content.Context
import android.provider.ContactsContract

/**
 * Looks up a phone number by contact display name using the device's
 * Contacts provider. Requires READ_CONTACTS at runtime.
 */
class ContactSearch(private val context: Context) {

    fun findPhoneNumberByName(name: String): String? {
        val resolver = context.contentResolver
        val cursor = resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            null
        )

        cursor.use { c ->
            if (c != null && c.moveToFirst()) {
                val numberIndex = c.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )
                return c.getString(numberIndex)
            }
        }
        return null
    }
}
