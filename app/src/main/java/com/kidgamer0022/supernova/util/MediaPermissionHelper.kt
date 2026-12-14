package com.kidgamer0022.supernova.util

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

enum class MediaRecordingFeature(
    val permissions: List<String>,
    val title: String,
    val rationale: String
) {
    MICROPHONE_ONLY(
        permissions = listOf(Manifest.permission.RECORD_AUDIO),
        title = "Microphone Access Required",
        rationale = "Allow microphone access to record voice-overs and live audio tracks synchronized with your timeline."
    ),
    CAMERA_ONLY(
        permissions = listOf(Manifest.permission.CAMERA),
        title = "Camera Access Required",
        rationale = "Allow camera access to capture video clips or photos directly into your project."
    ),
    CAMERA_AND_MICROPHONE(
        permissions = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
        title = "Camera & Microphone Access Required",
        rationale = "Allow camera and microphone access to record video and audio clips directly into Supernova."
    )
}

@Stable
data class MediaPermissionSnapshot(
    val hasCameraPermission: Boolean,
    val hasMicrophonePermission: Boolean,
    val grantedPermissions: Set<String>,
    val missingPermissions: List<String>,
    val isFullyGranted: Boolean
)

@Stable
data class MediaLibraryPermissionSnapshot(
    val hasFullVisualMediaAccess: Boolean,
    val hasPartialVisualMediaAccess: Boolean,
    val hasAnyVisualMediaAccess: Boolean,
    val hasAudioLibraryAccess: Boolean,
    val missingVisualPermissions: List<String>,
    val missingAudioPermissions: List<String>
) {
    val hasAllMediaAccess: Boolean
        get() = hasFullVisualMediaAccess && hasAudioLibraryAccess
}

@Stable
data class MediaLibraryPermissionControllerState(
    val snapshot: MediaLibraryPermissionSnapshot,
    val shouldShowVisualRationale: Boolean,
    val shouldShowAudioRationale: Boolean,
    val requestVisualPermissions: () -> Unit,
    val requestAudioPermissions: () -> Unit,
    val requestAllMediaPermissions: () -> Unit,
    val openAppSettings: () -> Unit,
    val refresh: () -> Unit
) {
    val hasAnyVisualAccess: Boolean get() = snapshot.hasAnyVisualMediaAccess
    val hasFullVisualAccess: Boolean get() = snapshot.hasFullVisualMediaAccess
    val hasPartialVisualAccess: Boolean get() = snapshot.hasPartialVisualMediaAccess
    val hasAudioAccess: Boolean get() = snapshot.hasAudioLibraryAccess
}

@Stable
data class MediaPermissionControllerState(
    val feature: MediaRecordingFeature,
    val snapshot: MediaPermissionSnapshot,
    val shouldShowRationale: Boolean,
    val isPermanentlyDenied: Boolean,
    val launchRequest: (MediaRecordingFeature) -> Unit,
    val openAppSettings: () -> Unit,
    val refresh: () -> Unit
) {
    val hasCameraPermission: Boolean get() = snapshot.hasCameraPermission
    val hasMicrophonePermission: Boolean get() = snapshot.hasMicrophonePermission
    val isFullyGranted: Boolean get() = snapshot.isFullyGranted
}

/**
 * Utility and Jetpack Compose runtime helper for checking, requesting, and
 * recovering denied CAMERA, RECORD_AUDIO, and device media library permissions.
 */
class MediaPermissionHelper(context: Context) {

    private val appContext: Context = context.applicationContext ?: context

    fun isPermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCameraPermission(): Boolean = isPermissionGranted(CAMERA_PERMISSION)

    fun hasMicrophonePermission(): Boolean = isPermissionGranted(MICROPHONE_PERMISSION)

    fun hasFullVisualMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isPermissionGranted(Manifest.permission.READ_MEDIA_IMAGES) &&
                isPermissionGranted(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            isPermissionGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun hasPartialVisualMediaPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        return !hasFullVisualMediaPermission() &&
            isPermissionGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    }

    fun hasVisualMediaAccess(): Boolean {
        return hasFullVisualMediaPermission() || hasPartialVisualMediaPermission()
    }

    fun hasAudioLibraryPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isPermissionGranted(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            isPermissionGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun evaluateMediaLibrary(): MediaLibraryPermissionSnapshot {
        val fullVisual = hasFullVisualMediaPermission()
        val partialVisual = hasPartialVisualMediaPermission()
        val audioGranted = hasAudioLibraryPermission()
        val missingVisual = if (fullVisual) emptyList() else getVisualMediaPermissionsForSdk(Build.VERSION.SDK_INT)
            .filter { !isPermissionGranted(it) }
        val missingAudio = if (audioGranted) emptyList() else getAudioLibraryPermissionsForSdk(Build.VERSION.SDK_INT)
            .filter { !isPermissionGranted(it) }
        return MediaLibraryPermissionSnapshot(
            hasFullVisualMediaAccess = fullVisual,
            hasPartialVisualMediaAccess = partialVisual,
            hasAnyVisualMediaAccess = fullVisual || partialVisual,
            hasAudioLibraryAccess = audioGranted,
            missingVisualPermissions = missingVisual,
            missingAudioPermissions = missingAudio
        )
    }

    fun evaluateFeature(
        feature: MediaRecordingFeature = MediaRecordingFeature.CAMERA_AND_MICROPHONE
    ): MediaPermissionSnapshot {
        val grantedSet = feature.permissions.filter { isPermissionGranted(it) }.toSet()
        val missing = feature.permissions.filter { it !in grantedSet }
        return MediaPermissionSnapshot(
            hasCameraPermission = hasCameraPermission(),
            hasMicrophonePermission = hasMicrophonePermission(),
            grantedPermissions = grantedSet,
            missingPermissions = missing,
            isFullyGranted = missing.isEmpty()
        )
    }

    fun hasRequiredPermissions(
        feature: MediaRecordingFeature = MediaRecordingFeature.CAMERA_AND_MICROPHONE
    ): Boolean = evaluateFeature(feature).isFullyGranted

    fun getMissingPermissions(
        feature: MediaRecordingFeature = MediaRecordingFeature.CAMERA_AND_MICROPHONE
    ): Array<String> = evaluateFeature(feature).missingPermissions.toTypedArray()

    fun shouldShowRationale(
        activity: Activity?,
        feature: MediaRecordingFeature = MediaRecordingFeature.CAMERA_AND_MICROPHONE
    ): Boolean {
        if (activity == null) return false
        return getMissingPermissions(feature).any { permission ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }

    fun shouldShowRationaleForPermissions(activity: Activity?, permissions: List<String>): Boolean {
        if (activity == null) return false
        return permissions.any { permission ->
            !isPermissionGranted(permission) &&
                ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }

    fun isPermanentlyDenied(
        activity: Activity?,
        feature: MediaRecordingFeature,
        hasRequestedBefore: Boolean
    ): Boolean {
        if (!hasRequestedBefore) return false
        val missing = getMissingPermissions(feature)
        if (missing.isEmpty()) return false
        return !shouldShowRationale(activity, feature)
    }

    fun createAppSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", appContext.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openAppSettings(launchContext: Context = appContext): Boolean {
        return try {
            val intent = createAppSettingsIntent().apply {
                if (launchContext is Activity) {
                    flags = flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()
                }
            }
            launchContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val CAMERA_PERMISSION = Manifest.permission.CAMERA
        const val MICROPHONE_PERMISSION = Manifest.permission.RECORD_AUDIO

        val ALL_MEDIA_RECORDING_PERMISSIONS = arrayOf(
            CAMERA_PERMISSION,
            MICROPHONE_PERMISSION
        )

        fun getVisualMediaPermissionsForSdk(sdkInt: Int = Build.VERSION.SDK_INT): List<String> {
            return when {
                sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> listOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                )
                sdkInt >= Build.VERSION_CODES.TIRAMISU -> listOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO
                )
                else -> listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        fun getAudioLibraryPermissionsForSdk(sdkInt: Int = Build.VERSION.SDK_INT): List<String> {
            return if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
                listOf(Manifest.permission.READ_MEDIA_AUDIO)
            } else {
                listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        fun getAllMediaLibraryPermissionsForSdk(sdkInt: Int = Build.VERSION.SDK_INT): List<String> {
            return (getVisualMediaPermissionsForSdk(sdkInt) + getAudioLibraryPermissionsForSdk(sdkInt)).distinct()
        }

        tailrec fun findActivity(context: Context): Activity? = when (context) {
            is Activity -> context
            is ContextWrapper -> findActivity(context.baseContext)
            else -> null
        }
    }
}

@Composable
fun rememberMediaPermissionState(
    feature: MediaRecordingFeature = MediaRecordingFeature.CAMERA_AND_MICROPHONE,
    onResult: (allGranted: Boolean, results: Map<String, Boolean>) -> Unit = { _, _ -> }
): MediaPermissionControllerState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val helper = remember(context) { MediaPermissionHelper(context) }
    val activity = remember(context) { MediaPermissionHelper.findActivity(context) }

    var activeFeature by remember(feature) { mutableStateOf(feature) }
    var hasRequestedBefore by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grantResults ->
        hasRequestedBefore = true
        refreshTick++
        val allGranted = helper.hasRequiredPermissions(activeFeature)
        onResult(allGranted, grantResults)
    }

    val snapshot = remember(refreshTick, activeFeature, helper) {
        helper.evaluateFeature(activeFeature)
    }
    val showRationale = remember(refreshTick, activeFeature, activity, snapshot) {
        helper.shouldShowRationale(activity, activeFeature)
    }
    val permanentlyDenied = remember(refreshTick, activeFeature, activity, hasRequestedBefore, snapshot) {
        helper.isPermanentlyDenied(activity, activeFeature, hasRequestedBefore)
    }

    return MediaPermissionControllerState(
        feature = activeFeature,
        snapshot = snapshot,
        shouldShowRationale = showRationale,
        isPermanentlyDenied = permanentlyDenied,
        launchRequest = { requestedFeature ->
            activeFeature = requestedFeature
            val missing = helper.getMissingPermissions(requestedFeature)
            if (missing.isEmpty()) {
                refreshTick++
                onResult(
                    true,
                    requestedFeature.permissions.associateWith { true }
                )
            } else {
                launcher.launch(missing)
            }
        },
        openAppSettings = {
            helper.openAppSettings(context)
        },
        refresh = {
            refreshTick++
        }
    )
}

@Composable
fun rememberMediaLibraryPermissionState(
    onPermissionsUpdated: (MediaLibraryPermissionSnapshot, Map<String, Boolean>) -> Unit = { _, _ -> }
): MediaLibraryPermissionControllerState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val helper = remember(context) { MediaPermissionHelper(context) }
    val activity = remember(context) { MediaPermissionHelper.findActivity(context) }
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grantResults ->
        refreshTick++
        val snap = helper.evaluateMediaLibrary()
        onPermissionsUpdated(snap, grantResults)
    }

    val snapshot = remember(refreshTick, helper) {
        helper.evaluateMediaLibrary()
    }
    val visualRationale = remember(refreshTick, activity, snapshot) {
        helper.shouldShowRationaleForPermissions(
            activity,
            MediaPermissionHelper.getVisualMediaPermissionsForSdk()
        )
    }
    val audioRationale = remember(refreshTick, activity, snapshot) {
        helper.shouldShowRationaleForPermissions(
            activity,
            MediaPermissionHelper.getAudioLibraryPermissionsForSdk()
        )
    }

    return MediaLibraryPermissionControllerState(
        snapshot = snapshot,
        shouldShowVisualRationale = visualRationale,
        shouldShowAudioRationale = audioRationale,
        requestVisualPermissions = {
            val perms = MediaPermissionHelper.getVisualMediaPermissionsForSdk()
            val toRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && snapshot.hasPartialVisualMediaAccess) {
                perms
            } else {
                perms.filter { !helper.isPermissionGranted(it) }
            }
            if (toRequest.isEmpty()) {
                refreshTick++
                onPermissionsUpdated(helper.evaluateMediaLibrary(), emptyMap())
            } else {
                launcher.launch(toRequest.toTypedArray())
            }
        },
        requestAudioPermissions = {
            val perms = MediaPermissionHelper.getAudioLibraryPermissionsForSdk()
                .filter { !helper.isPermissionGranted(it) }
            if (perms.isEmpty()) {
                refreshTick++
                onPermissionsUpdated(helper.evaluateMediaLibrary(), emptyMap())
            } else {
                launcher.launch(perms.toTypedArray())
            }
        },
        requestAllMediaPermissions = {
            val perms = MediaPermissionHelper.getAllMediaLibraryPermissionsForSdk()
                .filter { !helper.isPermissionGranted(it) || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && snapshot.hasPartialVisualMediaAccess) }
            if (perms.isEmpty()) {
                refreshTick++
                onPermissionsUpdated(helper.evaluateMediaLibrary(), emptyMap())
            } else {
                launcher.launch(perms.toTypedArray())
            }
        },
        openAppSettings = {
            helper.openAppSettings(context)
        },
        refresh = {
            refreshTick++
        }
    )
}
