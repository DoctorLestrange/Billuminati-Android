package com.doctorlestrange.billuminati.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.doctorlestrange.billuminati.service.LogoProcessor
import kotlinx.coroutines.launch

class LogoPickerState(
    val isProcessing: Boolean,
    val launch: () -> Unit
)

private fun requiredMediaPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT == Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES
    )
    else -> arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE
    )
}

/**
 * Reliable, cross-API logo picker supporting both Photos & Gallery (`PickVisualMedia`) and
 * Browse Files (`OpenDocument` / `GetContent` fallback). Automatically requests scoped media
 * permissions and retries the same URI if an OEM or legacy picker throws [SecurityException].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberLogoPicker(
    onLogoProcessed: (String) -> Unit,
    onError: (String) -> Unit
): LogoPickerState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnSuccess by rememberUpdatedState(onLogoProcessed)
    val currentOnError by rememberUpdatedState(onError)

    var showSourceSheet by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var pendingRetryUri by remember { mutableStateOf<Uri?>(null) }

    val processRef = remember { arrayOfNulls<(Uri, Boolean) -> Unit>(1) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val uri = pendingRetryUri
        pendingRetryUri = null
        val granted = results.values.any { it }
        if (uri != null && granted) {
            processRef[0]?.invoke(uri, false)
        } else if (!granted) {
            currentOnError(
                "Media permission denied. Use \"Browse Files\" or grant Photos/Media access in App Settings."
            )
        }
    }

    processRef[0] = { uri, allowPermissionRetry ->
        scope.launch {
            isProcessing = true
            try {
                LogoProcessor.processLogoUri(context, uri)
                    .onSuccess { dataUrl -> currentOnSuccess(dataUrl) }
                    .onFailure { err ->
                        if (err is SecurityException && allowPermissionRetry) {
                            val perms = requiredMediaPermissions()
                            val alreadyGranted = perms.any { perm ->
                                ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
                            }
                            if (!alreadyGranted) {
                                pendingRetryUri = uri
                                permissionLauncher.launch(perms)
                                return@launch
                            }
                        }
                        currentOnError(
                            err.message ?: "Could not load selected image. Try choosing a PNG or JPG via Browse Files."
                        )
                    }
            } finally {
                isProcessing = false
            }
        }
    }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) processRef[0]?.invoke(uri, true)
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) processRef[0]?.invoke(uri, true)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processRef[0]?.invoke(uri, true)
    }

    val launchFilesWithFallback = {
        runCatching {
            openDocumentLauncher.launch(arrayOf("image/*"))
        }.onFailure {
            runCatching {
                getContentLauncher.launch("image/*")
            }.onFailure {
                currentOnError("No image file picker found on this device.")
            }
        }
    }

    val launchPhotosWithFallback = {
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            launchFilesWithFallback()
        }
    }

    if (showSourceSheet) {
        ModalBottomSheet(onDismissRequest = { showSourceSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Select Seller Logo",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
                ListItem(
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null
                        )
                    },
                    headlineContent = { Text("Photos & Gallery") },
                    supportingContent = { Text("Pick from camera roll or photo albums") },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showSourceSheet = false
                            launchPhotosWithFallback()
                        }
                )
                ListItem(
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null
                        )
                    },
                    headlineContent = { Text("Browse Files") },
                    supportingContent = { Text("Pick PNG, JPG, or WebP from Downloads, Drive, or File Manager") },
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showSourceSheet = false
                            launchFilesWithFallback()
                        }
                )
            }
        }
    }

    return remember(isProcessing) {
        LogoPickerState(
            isProcessing = isProcessing,
            launch = { if (!isProcessing) showSourceSheet = true }
        )
    }
}
