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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReciterInfo
import com.example.data.SurahInfo
import com.example.ui.theme.OfflineBadgeBg
import com.example.ui.theme.ScheherazadeQuranFontFamily

@Composable
fun SurahListScreen(
    surahs: List<SurahInfo>,
    quickAccessSurahs: List<SurahInfo>,
    reciters: List<ReciterInfo>,
    selectedReciter: ReciterInfo,
    offlineReadyCountByReciterId: Map<String, Int>,
    currentSurahId: Int,
    bundledSurahIds: Set<Int>,
    downloadedSurahIds: Set<Int>,
    downloadProgressBySurahId: Map<Int, Float>,
    onSelectReciter: (ReciterInfo) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onDownloadSurah: (Int) -> Unit,
    onRemoveSurahDownload: (Int) -> Unit,
    onDownloadShortSurahsBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val offlineReadyIds = bundledSurahIds + downloadedSurahIds
    val allShortReady = (93..114).all { it in offlineReadyIds }
    val anyShortDownloading = (93..114).any { it in downloadProgressBySurahId }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "surah_list_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "انتخاب سوره",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${surahs.size} سوره",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick reciter selector so users can easily download Surahs for Minshawi & Abdul Basit
            item(key = "surah_list_reciter_bar") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(items = reciters, key = { "chip_${it.id}" }) { reciter ->
                        val selected = reciter.id == selectedReciter.id
                        val readyCount = offlineReadyCountByReciterId[reciter.id] ?: 0
                        val shortName = when (reciter.id) {
                            "faqih" -> "الفقیه"
                            "minshawi" -> "منشاوی"
                            "abdulbasit" -> "عبدالباسط"
                            else -> reciter.displayName
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectReciter(reciter) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("surah_list_reciter_chip_${reciter.id}"),
                            label = {
                                Text(
                                    text = "$shortName ($readyCount)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            if (quickAccessSurahs.isNotEmpty()) {
                item(key = "quick_access_section") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.quick_access_surahs_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(
                                items = quickAccessSurahs,
                                key = { "quick_${it.id}" }
                            ) { quickSurah ->
                                val isSelected = quickSurah.id == currentSurahId
                                val isOfflineReady = quickSurah.id in offlineReadyIds
                                Surface(
                                    onClick = { onSelectSurah(quickSurah.id) },
                                    modifier = Modifier
                                        .widthIn(min = 132.dp)
                                        .testTag("quick_surah_${quickSurah.id}"),
                                    shape = MaterialTheme.shapes.large,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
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
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = quickSurah.arabicName,
                                            fontFamily = ScheherazadeQuranFontFamily,
                                            fontSize = 26.sp,
                                            lineHeight = 42.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isOfflineReady) {
                                                Icon(
                                                    imageVector = Icons.Rounded.OfflinePin,
                                                    contentDescription = null,
                                                    tint = OfflineBadgeBg,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = quickSurah.persianName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Only show batch download button when at least one short Surah (93..114) is not yet offline-ready
            if (!allShortReady) {
                item(key = "batch_download_card") {
                    Button(
                        onClick = onDownloadShortSurahsBatch,
                        enabled = !anyShortDownloading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("batch_download_short_surahs_button"),
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        if (anyShortDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.short_surahs_downloading),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.batch_download_short_surahs),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            items(
                items = surahs,
                key = { it.id }
            ) { surah ->
                val isSelected = surah.id == currentSurahId
                val isBundled = surah.id in bundledSurahIds
                val isDownloaded = surah.id in downloadedSurahIds
                val progress = downloadProgressBySurahId[surah.id]

                Surface(
                    onClick = { onSelectSurah(surah.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "سوره ${surah.id}، ${surah.persianName}، ${surah.verses.size} آیه"
                        }
                        .testTag("surah_item_${surah.id}"),
                    shape = MaterialTheme.shapes.large,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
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
                            .padding(horizontal = 14.dp, vertical = 16.dp),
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
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = surah.id.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = surah.persianName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${surah.verses.size} آیه",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = surah.arabicName,
                            fontFamily = ScheherazadeQuranFontFamily,
                            fontSize = 30.sp,
                            lineHeight = 46.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        when {
                            progress != null -> {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp
                                    )
                                }
                            }
                            isBundled -> {
                                // Bundled inside APK: static indicator only (no download or delete button)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("bundled_surah_badge_${surah.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = stringResource(R.string.bundled_offline_badge),
                                        tint = OfflineBadgeBg,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            isDownloaded -> {
                                // User-downloaded copy: no download button; tap removes download to free space
                                IconButton(
                                    onClick = { onRemoveSurahDownload(surah.id) },
                                    modifier = Modifier.testTag("remove_surah_dl_${surah.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = stringResource(R.string.downloaded_offline_badge),
                                        tint = OfflineBadgeBg,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            else -> {
                                IconButton(
                                    onClick = { onDownloadSurah(surah.id) },
                                    modifier = Modifier.testTag("download_surah_${surah.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DownloadForOffline,
                                        contentDescription = stringResource(R.string.download_offline),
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
