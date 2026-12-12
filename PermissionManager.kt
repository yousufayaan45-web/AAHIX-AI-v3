package com.mohammedyousuf.aahix.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PermissionSnapshot(
    val recordAudioGranted: Boolean,
    val readContactsGranted: Boolean,
    val callPhoneGranted: Boolean,
    val notificationsGranted: Boolean
)

class PermissionManager(private val context: Context) {

    fun isGranted(permission: String): Boolean {
        if (permission == Manifest.permission.POST_NOTIFICATIONS && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun hasMicrophonePermission(): Boolean = isGranted(Manifest.permission.RECORD_AUDIO)

    fun hasContactsPermission(): Boolean = isGranted(Manifest.permission.READ_CONTACTS)

    fun hasCallPhonePermission(): Boolean = isGranted(Manifest.permission.CALL_PHONE)

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

    fun snapshot(): PermissionSnapshot = PermissionSnapshot(
        recordAudioGranted = hasMicrophonePermission(),
        readContactsGranted = hasContactsPermission(),
        callPhoneGranted = hasCallPhonePermission(),
        notificationsGranted = hasNotificationPermission()
    )

    companion object {
        val NOTIFICATION_PERMISSION: String?
            get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.POST_NOTIFICATIONS
            } else {
                null
            }
    }
}
