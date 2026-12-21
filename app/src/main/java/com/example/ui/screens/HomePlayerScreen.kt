package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReciterInfo
import com.example.ui.theme.OfflineBadgeBg
import com.example.ui.theme.OfflineBadgeContent
import com.example.ui.theme.OnlineBadgeBg
import com.example.ui.theme.OnlineBadgeContent
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.viewmodel.QuranUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomePlayerScreen(
    state: QuranUiState,
    onTogglePlayPause: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSelectReciter: (ReciterInfo) -> Unit,
    onDownloadCurrentSurah: () -> Unit,
    onDownloadCurrentSurahForReciter: (ReciterInfo) -> Unit,
    onRemoveCurrentSurahDownload: () -> Unit,
    onOpenReadingScreen: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onCycleThemeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDuration = state.durationMs.coerceAtLeast(1L)
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    val displayedPositionMs = if (isDraggingSlider) {
        dragPositionMs.toLong()
    } else {
        state.currentPositionMs.coerceIn(0L, totalDuration)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "main_player_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.currentSurah.arabicName,
                            fontFamily = ScheherazadeQuranFontFamily,
                            fontSize = 42.sp,
                            lineHeight = 68.sp,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${state.currentSurah.id}. ${state.currentSurah.persianName} • آیه ${state.activeVerseNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        val playPauseLabel = if (state.isPlaying) {
                            stringResource(R.string.pause_cd)
                        } else {
                            stringResource(R.string.play_cd)
                        }

                        // Giant One-Tap Play / Pause Button
                        Button(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(124.dp)
                                .semantics {
                                    contentDescription = "$playPauseLabel ${state.currentSurah.persianName}"
                                }
                                .testTag("home_play_pause_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                        ) {
                            when {
                                state.isBuffering -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(48.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 4.dp
                                    )
                                }
                                state.isPlaying -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Pause,
                                        contentDescription = stringResource(R.string.pause_cd),
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(R.string.play_cd),
                                        modifier = Modifier.size(68.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (state.isPlaying) "در حال پخش" else "یک لمس برای پخش",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Slider(
                            value = displayedPositionMs.toFloat(),
                            onValueChange = {
                                isDraggingSlider = true
                                dragPositionMs = it
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                onSeekTo(dragPositionMs.toLong())
                            },
                            valueRange = 0f..totalDuration.toFloat(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics {
                                    contentDescription = "نوار زمان پخش سوره"
                                }
                                .testTag("home_seek_slider"),
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(14.dp),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            },
                            thumb = {
                                Surface(
                                    modifier = Modifier.size(30.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(3.dp, MaterialTheme.colorScheme.surface),
                                    shadowElevation = 4.dp
                                ) {}
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDurationMs(displayedPositionMs),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDurationMs(state.durationMs),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPreviousSurah,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .testTag("home_prev_surah_button"),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Icon(
                                    // In RTL, Previous is on the right so the icon points right (▶|)
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.prev_surah),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            FilledTonalButton(
                                onClick = onNextSurah,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .testTag("home_next_surah_button"),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Text(
                                    text = stringResource(R.string.next_surah),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    // In RTL, Next is on the left so the icon points left (|◀)
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onOpenReadingScreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("open_reading_highlight_button"),
                            shape = MaterialTheme.shapes.large,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "نمایش متن قرآن و هایلایت کلمه",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 1-Tap Playback Speed & High-Contrast Theme Mode chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onCyclePlaybackSpeed,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("home_speed_button"),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${stringResource(R.string.playback_speed_label)}: ${formatSpeedPersian(state.playbackSpeed)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            val themeIcon = when (state.themeMode) {
                                "LIGHT" -> Icons.Rounded.LightMode
                                "DARK" -> Icons.Rounded.DarkMode
                                else -> Icons.Rounded.BrightnessMedium
                            }
                            val themeLabel = when (state.themeMode) {
                                "LIGHT" -> stringResource(R.string.theme_light)
                                "DARK" -> stringResource(R.string.theme_dark)
                                else -> stringResource(R.string.theme_system)
                            }
                            FilledTonalButton(
                                onClick = onCycleThemeMode,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("home_theme_button"),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "نمایش: $themeLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Hide download button completely when the current Surah is already offline-ready
                        when {
                            state.currentSurahDownloadProgress != null -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.downloading_progress)} ${(state.currentSurahDownloadProgress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        LinearProgressIndicator(
                                            progress = { state.currentSurahDownloadProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                        )
                                    }
                                }
                            }
                            state.isCurrentSurahBundled -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("current_surah_bundled_badge"),
                                    shape = MaterialTheme.shapes.large,
                                    color = OfflineBadgeBg.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, OfflineBadgeBg.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OfflinePin,
                                            contentDescription = null,
                                            tint = OfflineBadgeBg,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.bundled_offline_badge),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = OfflineBadgeBg
                                        )
                                    }
                                }
                            }
                            state.isCurrentSurahDownloaded -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("current_surah_downloaded_badge"),
                                    shape = MaterialTheme.shapes.large,
                                    color = OfflineBadgeBg.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, OfflineBadgeBg.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.OfflinePin,
                                                contentDescription = null,
                                                tint = OfflineBadgeBg,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.downloaded_offline_badge),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = OfflineBadgeBg
                                            )
                                        }
                                        IconButton(
                                            onClick = onRemoveCurrentSurahDownload,
                                            modifier = Modifier.testTag("remove_current_download_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.remove_download),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onDownloadCurrentSurah,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("download_current_surah_button"),
                                    shape = MaterialTheme.shapes.large
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DownloadForOffline,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.download_offline),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "reciter_section_title") {
                Text(
                    text = "انتخاب قاری و دانلود آفلاین",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(
                items = state.reciters,
                key = { it.id }
            ) { reciter ->
                val isSelected = reciter.id == state.selectedReciter.id
                val offlineCount = state.offlineReadyCountByReciterId[reciter.id] ?: 0
                val isCurrentReady = reciter.id in state.currentSurahDownloadedByReciterId
                val reciterDownloadProgress = state.currentSurahProgressByReciterId[reciter.id]
                ReciterSelectionCard(
                    reciter = reciter,
                    isSelected = isSelected,
                    offlineSurahCount = offlineCount,
                    isCurrentSurahReady = isCurrentReady,
                    currentSurahProgress = reciterDownloadProgress,
                    onClick = { onSelectReciter(reciter) },
                    onDownloadCurrentForReciter = { onDownloadCurrentSurahForReciter(reciter) }
                )
            }

            item(key = "home_sources_footer") {
                Text(
                    text = "منابع: صوت از mp3quran.net و QuranicAudio • متن عثمانی از AlQuran Cloud • زمان‌بندی از Quran.com • فونت Scheherazade New",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            item(key = "home_bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ReciterSelectionCard(
    reciter: ReciterInfo,
    isSelected: Boolean,
    offlineSurahCount: Int,
    isCurrentSurahReady: Boolean,
    currentSurahProgress: Float?,
    onClick: () -> Unit,
    onDownloadCurrentForReciter: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reciter_card_${reciter.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reciter.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (reciter.isOfflinePrimary) OfflineBadgeBg else OnlineBadgeBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (reciter.isOfflinePrimary) {
                                    Icons.Rounded.OfflinePin
                                } else {
                                    Icons.Rounded.Cloud
                                },
                                contentDescription = null,
                                tint = if (reciter.isOfflinePrimary) OfflineBadgeContent else OnlineBadgeContent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (reciter.isOfflinePrimary) {
                                    stringResource(R.string.offline_badge)
                                } else {
                                    stringResource(R.string.online_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reciter.isOfflinePrimary) OfflineBadgeContent else OnlineBadgeContent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${reciter.subtitle} • $offlineSurahCount سوره آفلاین",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    currentSurahProgress != null -> {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { currentSurahProgress },
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 3.dp
                            )
                        }
                    }
                    !isCurrentSurahReady -> {
                        IconButton(
                            onClick = onDownloadCurrentForReciter,
                            modifier = Modifier.testTag("download_current_for_${reciter.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = "${stringResource(R.string.download_for_reciter)} ${reciter.displayName}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    isCurrentSurahReady && !isSelected -> {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = stringResource(R.string.offline_ready_badge),
                                tint = OfflineBadgeBg,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "قاری انتخاب‌شده",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

private fun formatSpeedPersian(speed: Float): String = when {
    speed < 0.9f -> "۰.۸×"
    speed > 1.1f -> "۱.۲×"
    else -> "۱.۰×"
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
