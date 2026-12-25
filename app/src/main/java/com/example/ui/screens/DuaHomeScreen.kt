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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DuaInfo
import com.example.ui.theme.FavoriteCardBgLight
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.QuranUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuaHomeScreen(
    state: QuranUiState,
    onPlayGuide: () -> Unit,
    onContinueDua: () -> Unit,
    onOpenDuaList: () -> Unit,
    onSelectFavoriteDua: (Int) -> Unit,
    onPlayDuaName: (Int) -> Unit,
    onOpenDailyDhikr: () -> Unit = {},
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showFavoritesSheet by rememberSaveable { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                Text(
                    text = stringResource(R.string.dua_tab_title),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )

                val isGuideSpeaking = state.isDuaHomeGuideSpeaking
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayGuide()
                    },
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .semantics {
                            contentDescription = if (isGuideSpeaking) {
                                "توقف راهنمای صوتی بخش ادعیه"
                            } else {
                                "راهنما: پخش راهنمای صوتی بخش ادعیه"
                            }
                        }
                        .testTag("dua_home_guide_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    colors = if (isGuideSpeaking) {
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isGuideSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isGuideSpeaking) R.string.guide_stop_button else R.string.guide_button
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val currentPhraseDisp = state.currentDua.phrases
                .firstOrNull { it.index == state.activeDuaPhraseIndex }
                ?.displayNumber
                ?: state.activeDuaPhraseIndex
            val resumeSubtitle = "${state.currentDua.persianTitle}، فراز $currentPhraseDisp"
            DuaHomeActionCard(
                title = stringResource(R.string.continue_dua),
                subtitle = resumeSubtitle,
                icon = Icons.Rounded.PlayCircle,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                iconTint = MaterialTheme.colorScheme.onPrimary,
                border = null,
                testTag = "dua_home_continue_button",
                accessibilityText = "ادامه دعا، $resumeSubtitle",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onContinueDua()
                }
            )

            val selectBg = if (isDark) MaterialTheme.colorScheme.secondaryContainer else WarmAmberContainer
            val selectContent = if (isDark) MaterialTheme.colorScheme.onSecondaryContainer else OnWarmAmberContainer
            DuaHomeActionCard(
                title = stringResource(R.string.select_dua),
                subtitle = null,
                icon = Icons.AutoMirrored.Rounded.ListAlt,
                containerColor = selectBg,
                contentColor = selectContent,
                iconTint = selectContent,
                border = null,
                testTag = "dua_home_select_button",
                accessibilityText = "انتخاب دعا و زیارت از فهرست ادعیه",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenDuaList()
                }
            )

            val favBg = if (isDark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else FavoriteCardBgLight
            val favContent = MaterialTheme.colorScheme.onSurface
            DuaHomeActionCard(
                title = stringResource(R.string.favorite_duas),
                subtitle = null,
                icon = Icons.Rounded.Star,
                containerColor = favBg,
                contentColor = favContent,
                iconTint = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                testTag = "dua_home_favorites_button",
                accessibilityText = "ادعیه پرکاربرد: زیارت عاشورا، عهد، فرج، کمیل، توسل و حدیث کسا",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showFavoritesSheet = true
                }
            )

            DuaHomeActionCard(
                title = stringResource(R.string.daily_dhikr_title),
                subtitle = state.todayWeekdayDhikr.title,
                icon = Icons.Rounded.Spa,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                iconTint = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                testTag = "dua_home_daily_dhikr_button",
                accessibilityText = "ذکرهای روزانه و تسبیحات، ${state.todayWeekdayDhikr.title}",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenDailyDhikr()
                }
            )

            Spacer(modifier = Modifier.weight(1f, fill = false))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    },
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .semantics {
                            contentDescription = "تنظیمات: دانلود آفلاین، قاری و نمایش"
                        }
                        .testTag("dua_home_settings_button"),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_button),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showFavoritesSheet) {
        FavoriteDuasSheet(
            favorites = state.favoriteDuas,
            speakingDuaId = state.speakingDuaId,
            onSelectDua = { duaId ->
                showFavoritesSheet = false
                onSelectFavoriteDua(duaId)
            },
            onPlayDuaName = onPlayDuaName,
            onDismiss = { showFavoritesSheet = false }
        )
    }
}

@Composable
private fun DuaHomeActionCard(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconTint: Color,
    border: BorderStroke?,
    testTag: String,
    accessibilityText: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 136.dp)
            .semantics {
                contentDescription = accessibilityText
            }
            .testTag(testTag),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        border = border,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoriteDuasSheet(
    favorites: List<DuaInfo>,
    speakingDuaId: Int?,
    onSelectDua: (Int) -> Unit,
    onPlayDuaName: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val speakerBg = if (isDark) MaterialTheme.colorScheme.secondaryContainer else WarmAmberContainer
    val speakerTint = if (isDark) MaterialTheme.colorScheme.onSecondaryContainer else OnWarmAmberContainer

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.favorite_duas),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("dua_favorites_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_label),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            favorites.forEachIndexed { idx, dua ->
                Surface(
                    onClick = { onSelectDua(dua.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp)
                        .semantics {
                            contentDescription = "پخش ${dua.persianTitle}، ${dua.recitedPhraseCount} فراز"
                        }
                        .testTag("favorite_dua_${dua.id}"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = (idx + 1).toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dua.persianTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (dua.hasPhraseTiming) {
                                        "${dua.recitedPhraseCount} فراز • همگام‌سازی خودکار"
                                    } else {
                                        "${dua.recitedPhraseCount} فراز • ${dua.occasion}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = dua.arabicTitle,
                            fontFamily = ScheherazadeQuranFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 36.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        val isSpeakingThisDua = speakingDuaId == dua.id
                        IconButton(
                            onClick = { onPlayDuaName(dua.id) },
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("favorite_dua_speak_${dua.id}"),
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
                                    "توقف خواندن نام ${dua.persianTitle}"
                                } else {
                                    "شنیدن نام ${dua.persianTitle}"
                                },
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
