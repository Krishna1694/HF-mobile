package com.zion.mobile.core

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager

class PermissionManager(
    private val activity: Activity
) {

    companion object {
        const val REQUEST_CODE = 1001

        private val REQUIRED_PERMISSIONS = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE
        )
    }

    fun hasAllPermissions(): Boolean {
        return REQUIRED_PERMISSIONS.all {
            activity.checkSelfPermission(it) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun requestMissingPermissions() {
        val missing = REQUIRED_PERMISSIONS.filter {
            activity.checkSelfPermission(it) !=
                PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            activity.requestPermissions(
                missing.toTypedArray(),
                REQUEST_CODE
            )
        }
    }
    
}