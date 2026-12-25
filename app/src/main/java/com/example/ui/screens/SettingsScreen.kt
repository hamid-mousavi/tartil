package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DuaInfo
import com.example.data.ReciterInfo
import com.example.data.SurahInfo
import com.example.ui.theme.OfflineBadgeBg
import com.example.ui.theme.OfflineBadgeContent
import com.example.ui.theme.OnlineBadgeBg
import com.example.ui.theme.OnlineBadgeContent
import com.example.viewmodel.QuranUiState
import com.example.voice.VoiceSurahMatcher

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: QuranUiState,
    onNavigateHome: () -> Unit,
    onSelectReciter: (ReciterInfo) -> Unit,
    onDownloadFavoritesBatch: () -> Unit,
    onDownloadShortSurahsBatch: () -> Unit,
    onDownloadSurah: (Int) -> Unit,
    onCancelSurahDownload: (Int) -> Unit = {},
    onCancelAllSurahDownloads: () -> Unit = {},
    onRemoveSurahDownload: (Int) -> Unit,
    onClearAllDownloadsForReciter: () -> Unit,
    onDownloadSyncedDuasBatch: () -> Unit,
    onDownloadDua: (Int) -> Unit,
    onCancelDuaDownload: (Int) -> Unit = {},
    onCancelAllDuaDownloads: () -> Unit = {},
    onRemoveDuaDownload: (Int) -> Unit,
    onClearAllDuaDownloads: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showIndividualDownloadSheet by rememberSaveable { mutableStateOf(false) }
    var showDuaDownloadSheet by rememberSaveable { mutableStateOf(false) }

    val favoriteTargets = listOf(1, 36, 55, 56, 67)
    val shortTargets = (78..114).toList()
    val allSurahsOffline = state.offlineReadySurahIds.size >= state.surahs.size
    val allFavoritesReady = favoriteTargets.all { it in state.offlineReadySurahIds }
    val allShortReady = shortTargets.all { it in state.offlineReadySurahIds }
    val activeDownloadsCount = state.downloadProgressBySurahId.size
    val syncedDuas = state.duas.filter { it.hasPhraseTiming }
    val allSyncedDuasReady = syncedDuas.isNotEmpty() && syncedDuas.all { it.id in state.downloadedDuaIds }
    val allDuasOffline = state.duas.isNotEmpty() && state.downloadedDuaIds.size >= state.duas.size
    val activeDuaDownloadsCount = state.downloadingDuaProgressById.size

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_header") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    OutlinedButton(
                        onClick = onNavigateHome,
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics {
                                contentDescription = "بازگشت به صفحه خانه"
                            }
                            .testTag("settings_home_button"),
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

            // Section 1: Reciter Selection
            item(key = "reciter_section_header") {
                Text(
                    text = stringResource(R.string.reciter_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(items = state.reciters, key = { it.id }) { reciter ->
                val isSelected = reciter.id == state.selectedReciter.id
                val readyCount = state.offlineReadyCountByReciterId[reciter.id] ?: 0
                SettingsReciterCard(
                    reciter = reciter,
                    isSelected = isSelected,
                    offlineSurahCount = readyCount,
                    totalSurahCount = state.surahs.size,
                    onClick = { onSelectReciter(reciter) }
                )
            }

            // Section 2: Offline Downloads for Selected Reciter
            item(key = "downloads_section_header") {
                Text(
                    text = "${stringResource(R.string.downloads_section_title)} • ${state.selectedReciter.displayName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (allSurahsOffline) {
                item(key = "all_ready_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = OfflineBadgeBg.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, OfflineBadgeBg.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = OfflineBadgeBg,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.all_surahs_offline_ready),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OfflineBadgeBg
                            )
                        }
                    }
                }
            } else {
                if (activeDownloadsCount > 0) {
                    item(key = "active_downloads_banner") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 3.dp
                                    )
                                    Text(
                                        text = "در حال دانلود $activeDownloadsCount سوره",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCancelAllSurahDownloads,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_stop_surah_downloads_button"),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.stop_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                if (!allFavoritesReady) {
                    item(key = "dl_favorites_btn") {
                        Button(
                            onClick = onDownloadFavoritesBatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .testTag("settings_download_favorites_button"),
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.download_favorites_batch),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (!allShortReady) {
                    item(key = "dl_short_btn") {
                        FilledTonalButton(
                            onClick = onDownloadShortSurahsBatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .testTag("settings_download_short_button"),
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.download_short_surahs_batch),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item(key = "dl_individual_btn") {
                    OutlinedButton(
                        onClick = { showIndividualDownloadSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("settings_download_individual_button"),
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.download_individual_surah),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (state.downloadedSurahIds.isNotEmpty()) {
                item(key = "clear_downloads_btn") {
                    TextButton(
                        onClick = onClearAllDownloadsForReciter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("settings_clear_downloads_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.clear_downloads)} (${state.downloadedSurahIds.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Section 2.5: Offline Downloads for Duas
            item(key = "dua_downloads_section_header") {
                Text(
                    text = stringResource(R.string.dua_downloads_section_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (allDuasOffline) {
                item(key = "all_duas_ready_card") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = OfflineBadgeBg.copy(alpha = 0.14f),
                        border = BorderStroke(1.5.dp, OfflineBadgeBg.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = OfflineBadgeBg,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.all_duas_offline_ready),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OfflineBadgeBg
                            )
                        }
                    }
                }
            } else {
                if (activeDuaDownloadsCount > 0) {
                    item(key = "active_dua_downloads_banner") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 3.dp
                                    )
                                    Text(
                                        text = "در حال دانلود $activeDuaDownloadsCount دعا",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCancelAllDuaDownloads,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_stop_dua_downloads_button"),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.stop_label),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                if (!allSyncedDuasReady) {
                    item(key = "dl_synced_duas_btn") {
                        FilledTonalButton(
                            onClick = onDownloadSyncedDuasBatch,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .testTag("settings_download_synced_duas_button"),
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.download_synced_duas_batch),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item(key = "dl_individual_dua_btn") {
                    OutlinedButton(
                        onClick = { showDuaDownloadSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .testTag("settings_download_individual_dua_button"),
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.download_individual_dua),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (state.downloadedDuaIds.isNotEmpty()) {
                item(key = "clear_dua_downloads_btn") {
                    TextButton(
                        onClick = onClearAllDuaDownloads,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("settings_clear_dua_downloads_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.clear_downloads)} (${state.downloadedDuaIds.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Section 3: Theme Mode
            item(key = "theme_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.theme_section_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            Triple("SYSTEM", stringResource(R.string.theme_system), Icons.Rounded.BrightnessMedium),
                            Triple("LIGHT", stringResource(R.string.theme_light), Icons.Rounded.LightMode),
                            Triple("DARK", stringResource(R.string.theme_dark), Icons.Rounded.DarkMode)
                        ).forEach { (modeKey, label, icon) ->
                            val selected = state.themeMode == modeKey
                            FilledTonalButton(
                                onClick = { onSetThemeMode(modeKey) },
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("settings_theme_${modeKey.lowercase()}"),
                                shape = MaterialTheme.shapes.large,
                                colors = if (selected) {
                                    ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    ButtonDefaults.filledTonalButtonColors()
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Section 4: Sources
            item(key = "sources_section") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.sources_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• قاریان قرآن: mp3quran.net و Quran.com",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• متن قرآن: AlQuran Cloud",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• ادعیه: Duas.org",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "settings_bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showIndividualDownloadSheet) {
        IndividualDownloadSheet(
            surahs = state.surahs,
            reciterName = state.selectedReciter.displayName,
            bundledSurahIds = state.bundledSurahIds,
            downloadedSurahIds = state.downloadedSurahIds,
            downloadProgressBySurahId = state.downloadProgressBySurahId,
            onDownloadSurah = onDownloadSurah,
            onCancelSurahDownload = onCancelSurahDownload,
            onRemoveSurahDownload = onRemoveSurahDownload,
            onDismiss = { showIndividualDownloadSheet = false }
        )
    }

    if (showDuaDownloadSheet) {
        IndividualDuaDownloadSheet(
            duas = state.duas,
            downloadedDuaIds = state.downloadedDuaIds,
            downloadingDuaProgressById = state.downloadingDuaProgressById,
            onDownloadDua = onDownloadDua,
            onCancelDuaDownload = onCancelDuaDownload,
            onRemoveDuaDownload = onRemoveDuaDownload,
            onDismiss = { showDuaDownloadSheet = false }
        )
    }
}

@Composable
private fun SettingsReciterCard(
    reciter: ReciterInfo,
    isSelected: Boolean,
    offlineSurahCount: Int,
    totalSurahCount: Int,
    onClick: () -> Unit
) {
    val isFullOffline = offlineSurahCount >= totalSurahCount && totalSurahCount > 0
    val hasAnyOffline = offlineSurahCount > 0
    val badgeBg = if (hasAnyOffline) OfflineBadgeBg else OnlineBadgeBg
    val badgeContent = if (hasAnyOffline) OfflineBadgeContent else OnlineBadgeContent
    val badgeLabel = when {
        isFullOffline -> stringResource(R.string.offline_full_badge)
        hasAnyOffline -> "$offlineSurahCount سوره آفلاین"
        else -> stringResource(R.string.online_badge)
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .semantics {
                contentDescription = "${reciter.displayName}، $badgeLabel"
            }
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
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = reciter.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAnyOffline) {
                                Icons.Rounded.OfflinePin
                            } else {
                                Icons.Rounded.Cloud
                            },
                            contentDescription = null,
                            tint = badgeContent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = badgeLabel,
                            softWrap = false,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeContent
                        )
                    }
                }
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "قاری انتخاب‌شده",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IndividualDownloadSheet(
    surahs: List<SurahInfo>,
    reciterName: String,
    bundledSurahIds: Set<Int>,
    downloadedSurahIds: Set<Int>,
    downloadProgressBySurahId: Map<Int, Float>,
    onDownloadSurah: (Int) -> Unit,
    onCancelSurahDownload: (Int) -> Unit,
    onRemoveSurahDownload: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.download_individual_surah),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = reciterName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("individual_dl_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_label),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = surahs, key = { "dl_sheet_${it.id}" }) { surah ->
                    val shortName = VoiceSurahMatcher.formatShortPersianName(surah.persianName)
                    val isBundled = surah.id in bundledSurahIds
                    val isDownloaded = surah.id in downloadedSurahIds
                    val progress = downloadProgressBySurahId[surah.id]

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${surah.id}. $shortName",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            when {
                                progress != null -> {
                                    IconButton(
                                        onClick = { onCancelSurahDownload(surah.id) },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("sheet_cancel_dl_${surah.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.size(34.dp),
                                                strokeWidth = 3.dp
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "${stringResource(R.string.stop_download)} $shortName",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                isBundled -> {
                                    Box(
                                        modifier = Modifier.size(56.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OfflinePin,
                                            contentDescription = stringResource(R.string.offline_ready_badge),
                                            tint = OfflineBadgeBg,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                isDownloaded -> {
                                    IconButton(
                                        onClick = { onRemoveSurahDownload(surah.id) },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("sheet_remove_dl_${surah.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "${stringResource(R.string.remove_download)} $shortName",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                else -> {
                                    IconButton(
                                        onClick = { onDownloadSurah(surah.id) },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("sheet_start_dl_${surah.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadForOffline,
                                            contentDescription = "${stringResource(R.string.download_offline)} $shortName",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IndividualDuaDownloadSheet(
    duas: List<DuaInfo>,
    downloadedDuaIds: Set<Int>,
    downloadingDuaProgressById: Map<Int, Float>,
    onDownloadDua: (Int) -> Unit,
    onCancelDuaDownload: (Int) -> Unit,
    onRemoveDuaDownload: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.download_individual_dua),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("individual_dua_dl_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_label),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = duas, key = { "dua_dl_sheet_${it.id}" }) { dua ->
                    val isDownloaded = dua.id in downloadedDuaIds
                    val progress = downloadingDuaProgressById[dua.id]

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 68.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${dua.id}. ${dua.persianTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )

                            when {
                                progress != null -> {
                                    IconButton(
                                        onClick = { onCancelDuaDownload(dua.id) },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("dua_sheet_cancel_dl_${dua.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.size(34.dp),
                                                strokeWidth = 3.dp
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "${stringResource(R.string.stop_download)} ${dua.persianTitle}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                isDownloaded -> {
                                    IconButton(
                                        onClick = { onRemoveDuaDownload(dua.id) },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("dua_sheet_remove_dl_${dua.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "${stringResource(R.string.remove_download)} ${dua.persianTitle}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                else -> {
                                    IconButton(
                                        onClick = { onDownloadDua(dua.id) },
                                        modifier = Modifier
                                            .size(56.dp)
                                            .testTag("dua_sheet_start_dl_${dua.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DownloadForOffline,
                                            contentDescription = "${stringResource(R.string.download_offline)} ${dua.persianTitle}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
