package com.aura.ai.device.phone

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class CallContactCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_COMMAND_RECEIVED")
        
        if (request.name != "ANDROID_CALL_CONTACT") {
            return ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Call Capability")
        }

        val contactName = request.arguments["contactName"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Contact name is required")

        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_CONTACT_NAME=$contactName")
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_CAPABILITY_CREATED")

        
        // 1. Verify permissions
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_PERMISSION_CHECK")
        val missingPermissions = mutableListOf<String>()
        val hasContacts = ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val hasCall = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        
        if (!hasContacts) missingPermissions.add(android.Manifest.permission.READ_CONTACTS)
        if (!hasCall) missingPermissions.add(android.Manifest.permission.CALL_PHONE)

        if (missingPermissions.isNotEmpty()) {
            android.util.Log.w("AURA_VOICE_PIPELINE", "PERMISSIONS_MISSING: $missingPermissions")
            val intent = Intent(context, Class.forName("com.aura.ai.MainActivity")).apply {
                action = "com.aura.ai.ACTION_REQUEST_PERMISSIONS"
                putExtra("permissions", missingPermissions.toTypedArray())
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                android.util.Log.e("AURA_VOICE_PIPELINE", "Failed to launch MainActivity for permissions", e)
            }
            
            if (!hasContacts) {
                return ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.PERMISSION_DENIED,
                    message = "I need permission to access your contacts."
                )
            }
        }

        // 2. Query Contacts Provider
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_CONTACT_QUERY_STARTED")
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        
        // Exact match attempt first (case-insensitive in SQLite usually, but let's just do a LIKE)
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$contactName%")

        var matchedNumber: String? = null
        var matchCount = 0

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex)
                val number = cursor.getString(numberIndex)
                
                if (normalize(name) == normalize(contactName)) {
                    matchCount++
                    matchedNumber = number
                }
            }
            
            // If exact matching yields 0, try partial matching
            if (matchCount == 0) {
                cursor.moveToPosition(-1)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIndex)
                    val number = cursor.getString(numberIndex)
                    if (normalize(name).contains(normalize(contactName))) {
                        matchCount++
                        matchedNumber = number
                    }
                }
            }
        }

        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_CONTACT_MATCH_COUNT=$matchCount")

        // 3. Handle Contact Results
        if (matchCount == 0) {
            android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_CONTACT_NOT_FOUND")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I couldn't find a contact named $contactName."
            )
        } else if (matchCount > 1) {
            android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_MULTIPLE_CONTACTS")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I found multiple contacts named $contactName. Please tell me which one."
            )
        }

        if (matchedNumber.isNullOrBlank()) {
            android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_NO_PHONE_NUMBER")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "That contact doesn't have a phone number."
            )
        }
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_NUMBER_RESOLVED")

        
        // 4. Verify CALL_PHONE permission
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            android.util.Log.w("AURA_VOICE_PIPELINE", "CALL_PERMISSION_MISSING")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "I need permission to make phone calls."
            )
        }

        // 5. Build Intent and Verify
        val cleanNumber = matchedNumber!!.replace(Regex("[^0-9+*#]"), "")
        val intent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:$cleanNumber")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_INTENT_CREATED")

        val isResolvable = intent.resolveActivity(context.packageManager) != null
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_INTENT_RESOLVABLE=$isResolvable")
        
        if (!isResolvable) {
            return ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "Sorry, I couldn't start the call. No calling app is available.")
        }

        // 6. Make the actual call
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_INTENT_LAUNCH_STARTED")
        return try {
            context.startActivity(intent)
            android.util.Log.i("AURA_VOICE_PIPELINE", "CALL_INTENT_LAUNCH_SUCCESS")
            ClientActionResult("success", message = "Calling $contactName.")
        } catch (e: Exception) {
            android.util.Log.e("AURA_VOICE_PIPELINE", "CALL_INTENT_LAUNCH_FAILED", e)
            ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "Sorry, I couldn't start the call.")
        }
    }

    private fun normalize(str: String?): String {
        if (str == null) return ""
        return str.trim().lowercase().replace(Regex("\\s+"), " ")
    }
}
