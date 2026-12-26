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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DuaPhrase
import com.example.ui.theme.ActiveWordPillBgDark
import com.example.ui.theme.ActiveWordPillBgLight
import com.example.ui.theme.ActiveWordPillTextDark
import com.example.ui.theme.ActiveWordPillTextLight
import com.example.ui.theme.ActiveWordPillUnderlineDark
import com.example.ui.theme.ActiveWordPillUnderlineLight
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.QuranUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DuaReadingScreen(
    state: QuranUiState,
    onNavigateHome: () -> Unit,
    onOpenDuaList: () -> Unit,
    onTapPhrase: (phraseIndex: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousDua: () -> Unit,
    onNextDua: () -> Unit,
    onIncreaseFontSize: () -> Unit,
    onDecreaseFontSize: () -> Unit,
    onToggleSlowMode: () -> Unit,
    onToggleFastMode: () -> Unit = {},
    onToggleRepeatPhrase: () -> Unit,
    onToggleAutoPlayNext: () -> Unit = {},
    onCycleSleepTimer: () -> Unit = {},
    onAnnounceTouchLock: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val dua = state.currentDua
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val zoomBg = if (isDark) MaterialTheme.colorScheme.secondaryContainer else WarmAmberContainer
    val zoomTint = if (isDark) MaterialTheme.colorScheme.onSecondaryContainer else OnWarmAmberContainer

    var showPlaybackSheet by rememberSaveable { mutableStateOf(false) }
    var showHeaderToolsSheet by rememberSaveable { mutableStateOf(false) }
    var isTouchLocked by rememberSaveable { mutableStateOf(false) }

    val keepAwake = state.isDuaPlaying || state.isDuaBuffering
    DisposableEffect(view, keepAwake) {
        view.keepScreenOn = keepAwake
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(dua.id, state.activeDuaPhraseIndex, state.isDuaPlaying) {
        if (dua.phrases.isEmpty()) return@LaunchedEffect
        val listPos = dua.phrases.indexOfFirst { it.index == state.activeDuaPhraseIndex }
            .takeIf { it >= 0 } ?: 0
        val headerOffset = if (dua.hasPhraseTiming) 1 else 2
        val targetIndex = (listPos + headerOffset).coerceIn(0, dua.phrases.size - 1 + headerOffset)
        listState.animateScrollToItem(targetIndex)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isTouchLocked) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isTouchLocked = false
                        onAnnounceTouchLock(false)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("dua_reading_touch_unlock_button"),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = zoomBg,
                        contentColor = zoomTint
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.touch_lock_banner),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Single-row Header: Home button + Dua title▾ dropdown trigger + Three-dot tools chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateHome()
                    },
                    enabled = !isTouchLocked,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .semantics {
                            contentDescription = "بازگشت به صفحه خانه ادعیه"
                        }
                        .testTag("dua_reading_home_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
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
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDuaList()
                    },
                    enabled = !isTouchLocked,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .semantics {
                            contentDescription = "${dua.persianTitle}، برای انتخاب دعای دیگر لمس کنید"
                        }
                        .testTag("dua_reading_picker_button"),
                    shape = CircleShape,
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dua.persianTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = stringResource(R.string.open_dua_list_cd),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showHeaderToolsSheet = true
                    },
                    enabled = !isTouchLocked,
                    modifier = Modifier
                        .size(56.dp)
                        .semantics {
                            contentDescription = "اندازه متن و قفل صفحه"
                        }
                        .testTag("dua_reading_header_menu_button"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.reading_tools_menu_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "dua_reading_title_banner") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (dua.arabicTitle.isNotBlank()) {
                                Text(
                                    text = dua.arabicTitle,
                                    fontFamily = ScheherazadeQuranFontFamily,
                                    fontSize = (state.arabicFontSizeSp + 2f).coerceAtLeast(28f).sp,
                                    lineHeight = ((state.arabicFontSizeSp + 2f) * 1.9f).sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (dua.reciterName.isNotBlank()) {
                                Text(
                                    text = dua.reciterName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (!dua.hasPhraseTiming) {
                        item(key = "dua_no_timing_notice") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = stringResource(R.string.dua_no_timing_notice),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    items(
                        items = dua.phrases,
                        key = { "${dua.id}_phrase_${it.index}" }
                    ) { phrase ->
                        val isActive = state.activeDuaPhraseIndex == phrase.index
                        val isRepeated = dua.hasPhraseTiming &&
                            state.isRepeatDuaPhraseEnabled &&
                            state.repeatedDuaPhraseIndex == phrase.index
                        DuaPhraseBlock(
                            phrase = phrase,
                            fontSizeSp = state.arabicFontSizeSp,
                            isActive = isActive,
                            isRepeated = isRepeated,
                            isTouchLocked = isTouchLocked,
                            hasPhraseTiming = dua.hasPhraseTiming,
                            onTap = {
                                if (!isTouchLocked) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTapPhrase(phrase.index)
                                }
                            }
                        )
                    }
                }
            }

            val hasAnyPlaybackSettingActive = state.isSlowModeEnabled ||
                state.isFastModeEnabled ||
                (dua.hasPhraseTiming && state.isRepeatDuaPhraseEnabled) ||
                state.isAutoPlayNextEnabled ||
                state.sleepTimerRemainingMinutes != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousDua()
                        },
                        enabled = !isTouchLocked,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("dua_reading_prev_button"),
                        shape = MaterialTheme.shapes.large,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.prev_dua),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlayPause()
                        },
                        enabled = !isTouchLocked,
                        modifier = Modifier
                            .width(88.dp)
                            .height(68.dp)
                            .testTag("dua_reading_play_pause_button"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        when {
                            state.isDuaBuffering -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 3.dp
                                )
                            }
                            state.isDuaPlaying -> {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = stringResource(R.string.pause_cd),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.play_cd),
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }
                    }

                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextDua()
                        },
                        enabled = !isTouchLocked,
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("dua_reading_next_button"),
                        shape = MaterialTheme.shapes.large,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.next_dua),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showPlaybackSheet = true
                        },
                        enabled = !isTouchLocked,
                        modifier = Modifier
                            .size(64.dp)
                            .semantics {
                                contentDescription = if (hasAnyPlaybackSettingActive) {
                                    "تنظیم پخش، حالت ویژه روشن است"
                                } else {
                                    "تنظیم پخش"
                                }
                            }
                            .testTag("dua_reading_playback_settings_button"),
                        shape = MaterialTheme.shapes.large,
                        color = if (hasAnyPlaybackSettingActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (hasAnyPlaybackSettingActive) 2.dp else 1.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.playback_settings_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    if (hasAnyPlaybackSettingActive) {
                        Surface(
                            modifier = Modifier
                                .offset(x = (-4).dp, y = 4.dp)
                                .size(14.dp)
                                .testTag("dua_playback_settings_active_badge"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
                        ) {}
                    }
                }
            }
        }
    }

    if (showHeaderToolsSheet) {
        DuaReadingToolsSheet(
            arabicFontSizeSp = state.arabicFontSizeSp,
            zoomBg = zoomBg,
            zoomTint = zoomTint,
            onIncreaseFontSize = onIncreaseFontSize,
            onDecreaseFontSize = onDecreaseFontSize,
            onLockTouch = {
                isTouchLocked = true
                showHeaderToolsSheet = false
                onAnnounceTouchLock(true)
            },
            onDismiss = { showHeaderToolsSheet = false }
        )
    }

    if (showPlaybackSheet) {
        DuaPlaybackSettingsSheet(
            isSlowModeEnabled = state.isSlowModeEnabled,
            isFastModeEnabled = state.isFastModeEnabled,
            hasPhraseTiming = dua.hasPhraseTiming,
            isRepeatPhraseEnabled = state.isRepeatDuaPhraseEnabled,
            repeatedPhraseDisplayNumber = dua.phrases
                .firstOrNull { it.index == state.repeatedDuaPhraseIndex }
                ?.displayNumber,
            isAutoPlayNextEnabled = state.isAutoPlayNextEnabled,
            sleepTimerRemainingMinutes = state.sleepTimerRemainingMinutes,
            onToggleSlowMode = onToggleSlowMode,
            onToggleFastMode = onToggleFastMode,
            onToggleRepeatPhrase = onToggleRepeatPhrase,
            onToggleAutoPlayNext = onToggleAutoPlayNext,
            onCycleSleepTimer = onCycleSleepTimer,
            onDismiss = { showPlaybackSheet = false }
        )
    }
}

@Composable
private fun DuaPhraseBlock(
    phrase: DuaPhrase,
    fontSizeSp: Float,
    isActive: Boolean,
    isRepeated: Boolean,
    isTouchLocked: Boolean,
    hasPhraseTiming: Boolean,
    onTap: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) ActiveWordPillBgDark else ActiveWordPillBgLight
    val pillText = if (isDark) ActiveWordPillTextDark else ActiveWordPillTextLight
    val underlineColor = if (isDark) ActiveWordPillUnderlineDark else ActiveWordPillUnderlineLight

    if (phrase.isInstruction) {
        Surface(
            onClick = onTap,
            enabled = !isTouchLocked,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dua_instruction_${phrase.index}"),
            shape = MaterialTheme.shapes.large,
            color = if (isActive) pillBg else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            border = if (isActive) BorderStroke(1.5.dp, underlineColor) else null
        ) {
            Text(
                text = phrase.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = if (isActive) pillText else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
        return
    }

    val containerBg = when {
        isActive -> pillBg
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
    }

    Surface(
        onClick = onTap,
        enabled = !isTouchLocked,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isActive) {
                    Modifier.drawBehind {
                        val strokeWidth = 3.5.dp.toPx()
                        drawLine(
                            color = underlineColor,
                            start = Offset(12.dp.toPx(), size.height - strokeWidth / 2f),
                            end = Offset(size.width - 12.dp.toPx(), size.height - strokeWidth / 2f),
                            strokeWidth = strokeWidth
                        )
                    }
                } else {
                    Modifier
                }
            )
            .semantics {
                val actionText = if (hasPhraseTiming) "برای پخش از این فراز لمس کنید" else "فراز دعا"
                contentDescription = "فراز ${phrase.displayNumber ?: phrase.index}، $actionText: ${phrase.text}"
            }
            .testTag("dua_phrase_${phrase.index}"),
        shape = MaterialTheme.shapes.large,
        color = containerBg,
        border = when {
            isRepeated -> BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
            isActive -> BorderStroke(1.5.dp, underlineColor)
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = buildString {
                    append(phrase.text)
                    phrase.displayNumber?.let { num ->
                        append(" ﴿")
                        append(toArabicIndicDigitsDua(num))
                        append("﴾")
                    }
                },
                fontFamily = ScheherazadeQuranFontFamily,
                fontSize = (fontSizeSp + 1f).sp,
                lineHeight = ((fontSizeSp + 1f) * 1.9f).sp,
                color = if (isActive) pillText else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DuaPlaybackSettingsSheet(
    isSlowModeEnabled: Boolean,
    isFastModeEnabled: Boolean,
    hasPhraseTiming: Boolean,
    isRepeatPhraseEnabled: Boolean,
    repeatedPhraseDisplayNumber: Int?,
    isAutoPlayNextEnabled: Boolean,
    sleepTimerRemainingMinutes: Int?,
    onToggleSlowMode: () -> Unit,
    onToggleFastMode: () -> Unit,
    onToggleRepeatPhrase: () -> Unit,
    onToggleAutoPlayNext: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.playback_settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("dua_playback_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_label),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleSlowMode()
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .testTag("dua_sheet_slow_mode_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = if (isSlowModeEnabled) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    border = if (isSlowModeEnabled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_turtle),
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = stringResource(R.string.slow_mode_label),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleFastMode()
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .testTag("dua_sheet_fast_mode_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = if (isFastModeEnabled) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    border = if (isFastModeEnabled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = stringResource(R.string.fast_mode_label),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (hasPhraseTiming) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleRepeatPhrase()
                        },
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .widthIn(min = 140.dp)
                            .heightIn(min = 96.dp)
                            .testTag("dua_sheet_repeat_phrase_button"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = if (isRepeatPhraseEnabled) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        border = if (isRepeatPhraseEnabled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RepeatOne,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = if (isRepeatPhraseEnabled && repeatedPhraseDisplayNumber != null) {
                                    "${stringResource(R.string.repeat_mode_label)} ${toArabicIndicDigitsDua(repeatedPhraseDisplayNumber)}"
                                } else {
                                    stringResource(R.string.repeat_mode_label)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Auto-play next Dua toggle
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleAutoPlayNext()
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .testTag("dua_sheet_auto_next_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = if (isAutoPlayNextEnabled) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    border = if (isAutoPlayNextEnabled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = stringResource(R.string.auto_next_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Sleep timer cycle button
                val sleepActive = sleepTimerRemainingMinutes != null
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCycleSleepTimer()
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .testTag("dua_sheet_sleep_timer_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = if (sleepActive) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    border = if (sleepActive) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (sleepTimerRemainingMinutes != null) {
                                "${toArabicIndicDigitsDua(sleepTimerRemainingMinutes)} دقیقه"
                            } else {
                                stringResource(R.string.sleep_timer_label)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DuaReadingToolsSheet(
    arabicFontSizeSp: Float,
    zoomBg: Color,
    zoomTint: Color,
    onIncreaseFontSize: () -> Unit,
    onDecreaseFontSize: () -> Unit,
    onLockTouch: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.reading_tools_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("dua_reading_tools_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_label),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncreaseFontSize()
                    },
                    enabled = arabicFontSizeSp < 43.5f,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .testTag("dua_reading_font_increase_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = zoomBg,
                        contentColor = zoomTint
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.font_increase_cd),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.font_increase_short),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDecreaseFontSize()
                    },
                    enabled = arabicFontSizeSp > 26.5f,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .testTag("dua_reading_font_decrease_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = zoomBg,
                        contentColor = zoomTint
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = stringResource(R.string.font_decrease_cd),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.font_decrease_short),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLockTouch()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .testTag("dua_reading_touch_lock_button"),
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = stringResource(R.string.touch_lock_enable_cd),
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.touch_lock_button_label),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun toArabicIndicDigitsDua(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
