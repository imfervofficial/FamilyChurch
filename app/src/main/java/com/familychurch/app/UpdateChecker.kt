package com.familychurch.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class AppVersion(
    val versionCode: Int = 0,
    val versionName: String = "",
    val downloadUrl: String = "",
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false,
    val minSupportedVersion: Int = 0
)

class UpdateChecker(private val activity: Activity) {
    private val db = FirebaseFirestore.getInstance()
    
    companion object {
        private const val TAG = "UpdateChecker"
        private const val COLLECTION_NAME = "app_config"
        private const val DOCUMENT_ID = "version"
    }
    
    suspend fun checkForUpdate(): Boolean {
        try {
            val currentVersionCode = getCurrentVersionCode()
            val latestVersion = getLatestVersion()
            
            if (latestVersion != null && latestVersion.versionCode > currentVersionCode) {
                showUpdateDialog(latestVersion, currentVersionCode)
                return true
            } else {
                showNoUpdateDialog()
                return false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking for updates: ${e.message}", e)
            showErrorDialog()
            return false
        }
    }
    
    private fun getCurrentVersionCode(): Int {
        return try {
            val packageInfo = activity.packageManager.getPackageInfo(activity.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting version code: ${e.message}", e)
            1
        }
    }
    
    private suspend fun getLatestVersion(): AppVersion? {
        return try {
            val doc = db.collection(COLLECTION_NAME)
                .document(DOCUMENT_ID)
                .get()
                .await()
            
            doc.toObject(AppVersion::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching latest version: ${e.message}", e)
            null
        }
    }
    
    private fun showUpdateDialog(latestVersion: AppVersion, currentVersionCode: Int) {
        activity.runOnUiThread {
            val isForceUpdate = latestVersion.forceUpdate || 
                               currentVersionCode < latestVersion.minSupportedVersion
            
            AlertDialog.Builder(activity)
                .setTitle("Update Available")
                .setMessage(buildUpdateMessage(latestVersion, isForceUpdate))
                .setPositiveButton("Update Now") { _, _ ->
                    openDownloadUrl(latestVersion.downloadUrl)
                }
                .apply {
                    if (!isForceUpdate) {
                        setNegativeButton("Later", null)
                    } else {
                        setCancelable(false)
                    }
                }
                .show()
        }
    }
    
    private fun buildUpdateMessage(version: AppVersion, isForceUpdate: Boolean): String {
        return buildString {
            append("Version ${version.versionName} is now available!\n\n")
            if (version.releaseNotes.isNotEmpty()) {
                append("What's New:\n${version.releaseNotes}\n\n")
            }
            if (isForceUpdate) {
                append("⚠️ This update is required to continue using the app.")
            }
        }
    }
    
    private fun showNoUpdateDialog() {
        activity.runOnUiThread {
            AlertDialog.Builder(activity)
                .setTitle("You're Up to Date")
                .setMessage("You have the latest version of Family Church app.")
                .setPositiveButton("OK", null)
                .show()
        }
    }
    
    private fun showErrorDialog() {
        activity.runOnUiThread {
            AlertDialog.Builder(activity)
                .setTitle("Update Check Failed")
                .setMessage("Unable to check for updates. Please try again later.")
                .setPositiveButton("OK", null)
                .show()
        }
    }
    
    private fun openDownloadUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            activity.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening download URL: ${e.message}", e)
        }
    }
}
