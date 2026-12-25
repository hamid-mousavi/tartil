package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.DuaInfo
import com.example.ui.components.DuaMicListeningOverlayCard
import com.example.ui.components.DuaMicPermissionExplanationCard
import com.example.ui.components.DuaVoiceCandidatesOverlayCard
import com.example.ui.components.DuaVoiceConfirmOverlayCard
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.DuaVoiceSearchUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuaListScreen(
    duas: List<DuaInfo>,
    currentDuaId: Int,
    speakingDuaId: Int?,
    downloadedDuaIds: Set<Int>,
    downloadingDuaProgressById: Map<Int, Float>,
    duaVoiceSearchUiState: DuaVoiceSearchUiState = DuaVoiceSearchUiState.Idle,
    onNavigateHome: () -> Unit,
    onSelectDua: (Int) -> Unit,
    onPlayDuaName: (Int) -> Unit,
    onDownloadDua: (Int) -> Unit,
    onCancelDuaDownload: (Int) -> Unit = {},
    onVoiceSearchClicked: (hasMicPermission: Boolean) -> Unit = {},
    onConfirmMicPermissionExplanation: () -> Unit = {},
    onCancelMicPermissionExplanation: () -> Unit = {},
    onMicPermissionResult: (Boolean) -> Unit = {},
    onStopVoiceListening: () -> Unit = {},
    onRetryVoiceSearch: () -> Unit = {},
    onDismissVoiceCandidates: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val speakerBg = if (isDark) MaterialTheme.colorScheme.secondaryContainer else WarmAmberContainer
    val speakerTint = if (isDark) MaterialTheme.colorScheme.onSecondaryContainer else OnWarmAmberContainer

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onMicPermissionResult(granted)
    }

    if (duaVoiceSearchUiState !is DuaVoiceSearchUiState.Idle) {
        BackHandler {
            when (duaVoiceSearchUiState) {
                is DuaVoiceSearchUiState.Listening -> onStopVoiceListening()
                is DuaVoiceSearchUiState.MicPermissionExplanation -> onCancelMicPermissionExplanation()
                is DuaVoiceSearchUiState.ConfirmMatch -> onDismissVoiceCandidates()
                is DuaVoiceSearchUiState.AmbiguousCandidates -> onDismissVoiceCandidates()
                is DuaVoiceSearchUiState.Idle -> Unit
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "dua_list_header") {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = stringResource(R.string.select_dua),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNavigateHome()
                        },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics {
                                contentDescription = "بازگشت به صفحه خانه ادعیه"
                            }
                            .testTag("dua_list_home_button"),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_button),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item(key = "voice_dua_button") {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        onVoiceSearchClicked(hasPerm)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .semantics {
                            contentDescription = "نام دعا یا زیارت را بگویید برای پیدا کردن آفلاین با صدا"
                        }
                        .testTag("voice_search_dua_button"),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.voice_say_dua),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(
                items = duas,
                key = { it.id }
            ) { dua ->
                val isSelected = dua.id == currentDuaId
                val isDownloaded = dua.id in downloadedDuaIds
                val progress = downloadingDuaProgressById[dua.id]
                val shortTitle = dua.persianTitle.substringBefore("(").trim()

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDua(dua.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp)
                        .semantics {
                            contentDescription = shortTitle
                        }
                        .testTag("dua_item_${dua.id}"),
                    shape = MaterialTheme.shapes.large,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = dua.id.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Text(
                                text = shortTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            when {
                                progress != null -> {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCancelDuaDownload(dua.id)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("dua_list_cancel_download_${dua.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.size(32.dp),
                                                strokeWidth = 3.dp
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "${stringResource(R.string.stop_download)} $shortTitle",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                !isDownloaded -> {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDownloadDua(dua.id)
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("dua_list_download_${dua.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadForOffline,
                                            contentDescription = "${stringResource(R.string.download_offline)} $shortTitle",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }

                            val isSpeakingThisDua = speakingDuaId == dua.id
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlayDuaName(dua.id)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dua_speak_${dua.id}"),
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = if (isSpeakingThisDua) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        speakerBg
                                    },
                                    contentColor = if (isSpeakingThisDua) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        speakerTint
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingThisDua) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = if (isSpeakingThisDua) {
                                        "توقف خواندن نام $shortTitle"
                                    } else {
                                        "شنیدن نام $shortTitle"
                                    },
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = duaVoiceSearchUiState !is DuaVoiceSearchUiState.Idle,
            enter = fadeIn(animationSpec = tween(180)),
            exit = fadeOut(animationSpec = tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.58f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        when (duaVoiceSearchUiState) {
                            is DuaVoiceSearchUiState.Listening -> onStopVoiceListening()
                            is DuaVoiceSearchUiState.MicPermissionExplanation -> onCancelMicPermissionExplanation()
                            is DuaVoiceSearchUiState.ConfirmMatch -> onDismissVoiceCandidates()
                            is DuaVoiceSearchUiState.AmbiguousCandidates -> onDismissVoiceCandidates()
                            is DuaVoiceSearchUiState.Idle -> Unit
                        }
                    }
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                when (duaVoiceSearchUiState) {
                    is DuaVoiceSearchUiState.Listening -> {
                        DuaMicListeningOverlayCard(
                            isPreparingModel = duaVoiceSearchUiState.isPreparingModel,
                            onStop = onStopVoiceListening
                        )
                    }

                    is DuaVoiceSearchUiState.MicPermissionExplanation -> {
                        DuaMicPermissionExplanationCard(
                            onConfirm = {
                                onConfirmMicPermissionExplanation()
                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onCancel = onCancelMicPermissionExplanation
                        )
                    }

                    is DuaVoiceSearchUiState.ConfirmMatch -> {
                        DuaVoiceConfirmOverlayCard(
                            dua = duaVoiceSearchUiState.dua,
                            speakingDuaId = speakingDuaId,
                            speakerBg = speakerBg,
                            speakerTint = speakerTint,
                            onConfirm = onSelectDua,
                            onPlayDuaName = onPlayDuaName,
                            onRetry = onRetryVoiceSearch,
                            onDismiss = onDismissVoiceCandidates
                        )
                    }

                    is DuaVoiceSearchUiState.AmbiguousCandidates -> {
                        DuaVoiceCandidatesOverlayCard(
                            candidates = duaVoiceSearchUiState.candidates,
                            speakingDuaId = speakingDuaId,
                            speakerBg = speakerBg,
                            speakerTint = speakerTint,
                            onSelectDua = onSelectDua,
                            onPlayDuaName = onPlayDuaName,
                            onRetry = onRetryVoiceSearch,
                            onDismiss = onDismissVoiceCandidates
                        )
                    }

                    is DuaVoiceSearchUiState.Idle -> Unit
                }
            }
        }
    }
}
