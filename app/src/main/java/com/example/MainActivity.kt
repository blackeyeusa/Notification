package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.PurnoViewModel
import com.example.ui.components.MessageDetailSheet
import com.example.ui.screens.PurnoFeedScreen
import com.example.ui.screens.PurnoSettingsScreen
import com.example.ui.theme.PurnoTheme
import com.example.util.PermissionHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PurnoTheme {
                PurnoRootApp()
            }
        }
    }
}

@Composable
fun PurnoRootApp(
    viewModel: PurnoViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val copiedMessageText = context.getString(R.string.detail_copied_toast)

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AnimatedContent(
        targetState = uiState.showSettings,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "purno_screen_transition"
    ) { isSettingsOpen ->
        if (isSettingsOpen) {
            PurnoSettingsScreen(
                uiState = uiState,
                onBack = viewModel::onCloseSettings,
                onSelectMaxLimit = viewModel::onMaxLimitChanged,
                onClearAllConfirmed = viewModel::onClearAllMessages,
                onOpenNotificationSettings = {
                    PermissionHelper.openNotificationListenerSettings(context)
                },
                onOpenBatterySettings = {
                    PermissionHelper.openBatteryOptimizationSettings(context)
                }
            )
        } else {
            PurnoFeedScreen(
                uiState = uiState,
                snackbarHostState = snackbarHostState,
                onSearchQueryChange = viewModel::onSearchQueryChanged,
                onFilterSelect = viewModel::onFilterSelected,
                onMessageClick = viewModel::onMessageSelected,
                onOpenSettings = viewModel::onOpenSettings,
                onEnableNotificationAccess = {
                    PermissionHelper.openNotificationListenerSettings(context)
                },
                onDisableBatteryOptimization = {
                    PermissionHelper.openBatteryOptimizationSettings(context)
                },
                onDismissBatteryBanner = viewModel::onDismissBatteryBanner
            )
        }
    }

    val selectedMessage = uiState.selectedMessage
    if (selectedMessage != null) {
        MessageDetailSheet(
            message = selectedMessage,
            onDismiss = { viewModel.onMessageSelected(null) },
            onCopy = { text ->
                copyToClipboard(context, text)
                viewModel.onMessageSelected(null)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(copiedMessageText)
                }
            },
            onDelete = { id ->
                viewModel.onDeleteMessage(id)
            }
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Purno message", text))
}
