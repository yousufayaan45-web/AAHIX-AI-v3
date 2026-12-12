package com.mohammedyousuf.aahix.tools

import android.Manifest
import android.app.ActivityManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import com.mohammedyousuf.aahix.model.ConfirmationActionType
import com.mohammedyousuf.aahix.model.PendingToolConfirmation
import com.mohammedyousuf.aahix.model.ToolCallRequest
import com.mohammedyousuf.aahix.model.ToolExecutionOutcome
import com.mohammedyousuf.aahix.permissions.PermissionManager
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DeviceToolExecutor(
    private val context: Context,
    private val permissionManager: PermissionManager
) {
    private var flashlightActive = false

    fun executeTool(request: ToolCallRequest): ToolExecutionOutcome {
        return when (request.name) {
            "openApp" -> openApp(request.args["appName"].orEmpty())
            "searchContact" -> searchContact(request.args["contactName"].orEmpty())
            "callContact" -> prepareCallContact(request.callId, request.args["contactName"].orEmpty())
            "sendWhatsAppMessage" -> prepareWhatsAppMessage(
                request.callId,
                request.args["contactName"].orEmpty(),
                request.args["message"].orEmpty()
            )
            "sendEmail" -> sendEmail(
                request.args["recipient"].orEmpty(),
                request.args["subject"].orEmpty(),
                request.args["body"].orEmpty()
            )
            "searchInternet" -> searchInternet(request.args["query"].orEmpty())
            "setAlarm" -> setAlarm(request.args["time"].orEmpty())
            "getBatteryStatus" -> getBatteryStatus()
            "getCurrentTime" -> getCurrentTime()
            "controlFlashlight" -> controlFlashlight(request.args["action"].orEmpty())
            "getDeviceInformation" -> getDeviceInformation()
            "openWebsite" -> openWebsite(request.args["url"].orEmpty())
            "openCamera" -> openCamera(request.args["mode"].orEmpty())
            else -> ToolExecutionOutcome.Failed("Unknown tool: ${request.name}")
        }
    }

    fun executeConfirmedAction(confirmation: PendingToolConfirmation): Map<String, Any?> {
        return when (confirmation.actionType) {
            ConfirmationActionType.PHONE_CALL -> {
                val uri = Uri.parse("tel:${confirmation.targetValue}")
                val action = if (permissionManager.hasCallPhonePermission()) {
                    Intent.ACTION_CALL
                } else {
                    Intent.ACTION_DIAL
                }
                val intent = Intent(action, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                mapOf(
                    "status" to "initiated",
                    "mode" to if (action == Intent.ACTION_CALL) "direct_call" else "dialer_opened",
                    "number" to confirmation.targetValue
                )
            }
            ConfirmationActionType.WHATSAPP_MESSAGE -> {
                val cleanDigits = confirmation.targetValue.replace(Regex("[^0-9+]"), "")
                val encodedMessage = URLEncoder.encode(confirmation.messageBody.orEmpty(), "UTF-8")
                val waUrl = "https://wa.me/${cleanDigits.removePrefix("+")}?text=$encodedMessage"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                mapOf(
                    "status" to "opened_whatsapp",
                    "recipient" to confirmation.targetValue,
                    "message" to confirmation.messageBody
                )
            }
        }
    }

    private fun openApp(appName: String): ToolExecutionOutcome {
        if (appName.isBlank()) return ToolExecutionOutcome.Failed("Application name is required.")
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(mainIntent, 0)
        val normalizedTarget = appName.trim().lowercase(Locale.ROOT)

        val match = apps.firstOrNull { info ->
            info.loadLabel(pm).toString().lowercase(Locale.ROOT) == normalizedTarget
        } ?: apps.firstOrNull { info ->
            info.loadLabel(pm).toString().lowercase(Locale.ROOT).contains(normalizedTarget)
        } ?: apps.firstOrNull { info ->
            info.activityInfo.packageName.lowercase(Locale.ROOT).contains(normalizedTarget)
        }

        if (match == null) {
            return ToolExecutionOutcome.Failed("Could not find an installed app matching '$appName'.")
        }

        val launchIntent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return ToolExecutionOutcome.Failed("Cannot launch '${match.loadLabel(pm)}'.")
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        return ToolExecutionOutcome.Completed(
            mapOf("opened" to match.loadLabel(pm).toString(), "packageName" to match.activityInfo.packageName)
        )
    }

    private fun queryContactsByName(nameQuery: String): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%${nameQuery.trim()}%")

        context.contentResolver.query(
            uri,
            projection,
            selection,
            selectionArgs,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && results.size < 8) {
                val displayName = cursor.getString(nameIdx).orEmpty()
                val phone = cursor.getString(numIdx).orEmpty()
                if (displayName.isNotBlank() && phone.isNotBlank()) {
                    results.add(displayName to phone)
                }
            }
        }
        return results
    }

    private fun searchContact(contactName: String): ToolExecutionOutcome {
        if (!permissionManager.hasContactsPermission()) {
            return ToolExecutionOutcome.PermissionMissing(
                Manifest.permission.READ_CONTACTS,
                "Contacts permission is required to search your contacts."
            )
        }
        val matches = queryContactsByName(contactName)
        return ToolExecutionOutcome.Completed(
            mapOf(
                "query" to contactName,
                "count" to matches.size,
                "contacts" to matches.map { mapOf("name" to it.first, "phone" to it.second) }
            )
        )
    }

    private fun prepareCallContact(callId: String, contactName: String): ToolExecutionOutcome {
        if (!permissionManager.hasContactsPermission()) {
            return ToolExecutionOutcome.PermissionMissing(
                Manifest.permission.READ_CONTACTS,
                "Contacts permission is needed to look up $contactName before calling."
            )
        }
        val matches = queryContactsByName(contactName)
        val firstMatch = matches.firstOrNull()
            ?: return ToolExecutionOutcome.Failed("No contact found matching '$contactName'.")

        return ToolExecutionOutcome.RequiresConfirmation(
            PendingToolConfirmation(
                callId = callId,
                toolName = "callContact",
                title = "Confirm Phone Call",
                summary = "Call ${firstMatch.first} (${firstMatch.second})?",
                actionType = ConfirmationActionType.PHONE_CALL,
                targetValue = firstMatch.second
            )
        )
    }

    private fun prepareWhatsAppMessage(
        callId: String,
        contactName: String,
        message: String
    ): ToolExecutionOutcome {
        if (!permissionManager.hasContactsPermission()) {
            return ToolExecutionOutcome.PermissionMissing(
                Manifest.permission.READ_CONTACTS,
                "Contacts permission is needed to find $contactName on WhatsApp."
            )
        }
        val matches = queryContactsByName(contactName)
        val firstMatch = matches.firstOrNull()
            ?: return ToolExecutionOutcome.Failed("No contact found matching '$contactName'.")

        return ToolExecutionOutcome.RequiresConfirmation(
            PendingToolConfirmation(
                callId = callId,
                toolName = "sendWhatsAppMessage",
                title = "Confirm WhatsApp Message",
                summary = "Open WhatsApp for ${firstMatch.first} (${firstMatch.second}) with message: \"$message\"",
                actionType = ConfirmationActionType.WHATSAPP_MESSAGE,
                targetValue = firstMatch.second,
                messageBody = message
            )
        )
    }

    private fun sendEmail(recipient: String, subject: String, body: String): ToolExecutionOutcome {
        val mailUri = Uri.parse(
            "mailto:${Uri.encode(recipient)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
        val intent = Intent(Intent.ACTION_SENDTO, mailUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ToolExecutionOutcome.Completed(
                mapOf("status" to "email_composer_opened", "recipient" to recipient, "subject" to subject)
            )
        }.getOrElse {
            ToolExecutionOutcome.Failed("No email application is configured on this device.")
        }
    }

    private fun searchInternet(query: String): ToolExecutionOutcome {
        if (query.isBlank()) return ToolExecutionOutcome.Failed("Search query cannot be empty.")
        val webIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackUrl = "https://www.google.com/search?q=${URLEncoder.encode(query, "UTF-8")}"
        val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            if (webIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(webIntent)
            } else {
                context.startActivity(fallbackIntent)
            }
            ToolExecutionOutcome.Completed(mapOf("status" to "search_opened", "query" to query))
        }.getOrElse { e ->
            ToolExecutionOutcome.Failed("Unable to open web search: ${e.message}")
        }
    }

    private fun setAlarm(timeInput: String): ToolExecutionOutcome {
        val parsed = parseAlarmHourMinute(timeInput)
            ?: return ToolExecutionOutcome.Failed("Could not parse alarm time '$timeInput'. Use format like 07:30 or 6:45 PM.")

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, parsed.first)
            putExtra(AlarmClock.EXTRA_MINUTES, parsed.second)
            putExtra(AlarmClock.EXTRA_MESSAGE, "AAHIX AI Alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ToolExecutionOutcome.Completed(
                mapOf("status" to "alarm_ui_opened", "hour" to parsed.first, "minute" to parsed.second)
            )
        }.getOrElse {
            ToolExecutionOutcome.Failed("No compatible Clock app found to set alarm.")
        }
    }

    private fun parseAlarmHourMinute(raw: String): Pair<Int, Int>? {
        val normalized = raw.trim().uppercase(Locale.ROOT)
        val regex = Regex("""^(\d{1,2})(?::(\d{2}))?\s*(AM|PM)?$""")
        val match = regex.matchEntire(normalized) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val meridiem = match.groupValues[3]
        if (minute !in 0..59) return null
        if (meridiem == "PM" && hour in 1..11) hour += 12
        if (meridiem == "AM" && hour == 12) hour = 0
        if (hour !in 0..23) return null
        return hour to minute
    }

    private fun getBatteryStatus(): ToolExecutionOutcome {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return ToolExecutionOutcome.Failed("Battery service unavailable.")
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val isCharging = bm.isCharging
        return ToolExecutionOutcome.Completed(
            mapOf("batteryPercent" to level, "isCharging" to isCharging)
        )
    }

    private fun getCurrentTime(): ToolExecutionOutcome {
        val now = Date()
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
        val tz = TimeZone.getDefault().id
        return ToolExecutionOutcome.Completed(
            mapOf(
                "time" to timeFmt.format(now),
                "date" to dateFmt.format(now),
                "timezone" to tz,
                "hour24" to Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            )
        )
    }

    private fun controlFlashlight(action: String): ToolExecutionOutcome {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return ToolExecutionOutcome.Failed("This device does not have a camera flashlight.")
        }
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ToolExecutionOutcome.Failed("Camera manager unavailable.")
        val targetOn = when (action.trim().lowercase(Locale.ROOT)) {
            "on", "enable", "true" -> true
            "off", "disable", "false" -> false
            else -> !flashlightActive
        }
        return runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return ToolExecutionOutcome.Failed("No flash-capable camera found.")

            cameraManager.setTorchMode(cameraId, targetOn)
            flashlightActive = targetOn
            ToolExecutionOutcome.Completed(mapOf("flashlightOn" to flashlightActive))
        }.getOrElse { e ->
            ToolExecutionOutcome.Failed("Could not control flashlight: ${e.message}")
        }
    }

    private fun getDeviceInformation(): ToolExecutionOutcome {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = String.format(Locale.US, "%.1f GB", memInfo.totalMem / (1024.0 * 1024.0 * 1024.0))
        val availRamGb = String.format(Locale.US, "%.1f GB", memInfo.availMem / (1024.0 * 1024.0 * 1024.0))
        return ToolExecutionOutcome.Completed(
            mapOf(
                "manufacturer" to Build.MANUFACTURER,
                "model" to Build.MODEL,
                "androidVersion" to Build.VERSION.RELEASE,
                "sdkInt" to Build.VERSION.SDK_INT,
                "totalRam" to totalRamGb,
                "availableRam" to availRamGb
            )
        )
    }

    private fun openWebsite(rawUrl: String): ToolExecutionOutcome {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ToolExecutionOutcome.Failed("URL cannot be empty.")
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = Uri.parse(normalized)
        if (uri.scheme != "http" && uri.scheme != "https") {
            return ToolExecutionOutcome.Failed("Only http and https URLs are allowed.")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ToolExecutionOutcome.Completed(mapOf("status" to "opened_browser", "url" to normalized))
        }.getOrElse { e ->
            ToolExecutionOutcome.Failed("Failed to open browser: ${e.message}")
        }
    }

    private fun openCamera(mode: String): ToolExecutionOutcome {
        val action = if (mode.lowercase(Locale.ROOT) == "video") {
            MediaStore.INTENT_ACTION_VIDEO_CAMERA
        } else {
            MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        }
        val intent = Intent(action).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ToolExecutionOutcome.Completed(mapOf("status" to "camera_opened", "mode" to mode.ifBlank { "photo" }))
        }.getOrElse { e ->
            ToolExecutionOutcome.Failed("Could not open camera: ${e.message}")
        }
    }
}
