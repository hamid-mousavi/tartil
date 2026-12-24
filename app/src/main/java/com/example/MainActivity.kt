package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.OfflineConnectionDialog
import com.example.ui.screens.DailyDhikrScreen
import com.example.ui.screens.DuaHomeScreen
import com.example.ui.screens.DuaListScreen
import com.example.ui.screens.DuaReadingScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReadingHighlightScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahListScreen
import com.example.ui.theme.TartilTheme
import com.example.viewmodel.QuranUiState
import com.example.viewmodel.QuranViewModel

private enum class HomeTab {
    QURAN,
    DUA
}

private enum class AppDestination {
    HOME,
    SURAH_LIST,
    READING,
    DUA_LIST,
    DUA_READING,
    DAILY_DHIKR,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: QuranViewModel = viewModel(
                factory = QuranViewModel.factory(application)
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }
            TartilTheme(darkTheme = darkTheme) {
                TartilAccessibleApp(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun TartilAccessibleApp(
    state: QuranUiState,
    viewModel: QuranViewModel
) {
    var activeHomeTab by rememberSaveable { mutableStateOf(HomeTab.QURAN) }
    var currentScreen by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var surahListReturnTarget by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var duaListReturnTarget by rememberSaveable { mutableStateOf(AppDestination.HOME) }

    LaunchedEffect(viewModel) {
        viewModel.voiceAutoOpenSurahEvents.collect { surahId ->
            viewModel.onSelectSurahWithNameAnnouncement(surahId)
            currentScreen = AppDestination.READING
        }
    }

    if (currentScreen != AppDestination.HOME) {
        BackHandler {
            currentScreen = when (currentScreen) {
                AppDestination.SURAH_LIST -> surahListReturnTarget
                AppDestination.DUA_LIST -> duaListReturnTarget
                AppDestination.READING -> AppDestination.HOME
                AppDestination.DUA_READING -> AppDestination.HOME
                AppDestination.DAILY_DHIKR -> AppDestination.HOME
                AppDestination.SETTINGS -> AppDestination.HOME
                AppDestination.HOME -> AppDestination.HOME
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (currentScreen == AppDestination.HOME) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 3.dp
                ) {
                    val itemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationBarItem(
                        selected = activeHomeTab == HomeTab.QURAN,
                        onClick = { activeHomeTab = HomeTab.QURAN },
                        modifier = Modifier
                            .heightIn(min = 64.dp)
                            .testTag("bottom_tab_quran"),
                        colors = itemColors,
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.quran_tab_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                    NavigationBarItem(
                        selected = activeHomeTab == HomeTab.DUA,
                        onClick = { activeHomeTab = HomeTab.DUA },
                        modifier = Modifier
                            .heightIn(min = 64.dp)
                            .testTag("bottom_tab_dua"),
                        colors = itemColors,
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.dua_tab_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                AppDestination.HOME -> {
                    when (activeHomeTab) {
                        HomeTab.QURAN -> {
                            HomeScreen(
                                state = state,
                                onPlayGuide = viewModel::onPlayHomeGuide,
                                onContinueQuran = {
                                    viewModel.onResumeSavedReading()
                                    currentScreen = AppDestination.READING
                                },
                                onOpenSurahList = {
                                    surahListReturnTarget = AppDestination.HOME
                                    currentScreen = AppDestination.SURAH_LIST
                                },
                                onSelectFavoriteSurah = { surahId ->
                                    viewModel.onSelectSurah(surahId, autoPlay = true)
                                    currentScreen = AppDestination.READING
                                },
                                onPlaySurahName = viewModel::onPlaySurahName,
                                onOpenSettings = {
                                    currentScreen = AppDestination.SETTINGS
                                }
                            )
                        }

                        HomeTab.DUA -> {
                            DuaHomeScreen(
                                state = state,
                                onPlayGuide = viewModel::onPlayDuaHomeGuide,
                                onContinueDua = {
                                    viewModel.onResumeSavedDua()
                                    currentScreen = AppDestination.DUA_READING
                                },
                                onOpenDuaList = {
                                    duaListReturnTarget = AppDestination.HOME
                                    currentScreen = AppDestination.DUA_LIST
                                },
                                onOpenDailyDhikr = {
                                    currentScreen = AppDestination.DAILY_DHIKR
                                },
                                onSelectFavoriteDua = { duaId ->
                                    viewModel.onSelectDua(duaId, autoPlay = true)
                                    currentScreen = AppDestination.DUA_READING
                                },
                                onPlayDuaName = viewModel::onPlayDuaName,
                                onOpenSettings = {
                                    currentScreen = AppDestination.SETTINGS
                                }
                            )
                        }
                    }
                }

                AppDestination.SURAH_LIST -> {
                    SurahListScreen(
                        surahs = state.surahs,
                        currentSurahId = state.currentSurah.id,
                        speakingSurahId = state.speakingSurahId,
                        voiceSearchUiState = state.voiceSearchUiState,
                        onNavigateHome = {
                            viewModel.onStopVoiceListening()
                            activeHomeTab = HomeTab.QURAN
                            currentScreen = AppDestination.HOME
                        },
                        onSelectSurah = { surahId ->
                            viewModel.onDismissVoiceCandidates()
                            viewModel.onSelectSurah(surahId, autoPlay = true)
                            currentScreen = AppDestination.READING
                        },
                        onPlaySurahName = viewModel::onPlaySurahName,
                        onVoiceSearchClicked = viewModel::onVoiceSearchButtonClicked,
                        onConfirmMicPermissionExplanation = viewModel::onConfirmMicPermissionExplanation,
                        onCancelMicPermissionExplanation = viewModel::onCancelMicPermissionExplanation,
                        onMicPermissionResult = viewModel::onMicPermissionResult,
                        onStopVoiceListening = viewModel::onStopVoiceListening,
                        onRetryVoiceSearch = viewModel::beginOfflineVoiceListening,
                        onDismissVoiceCandidates = viewModel::onDismissVoiceCandidates
                    )
                }

                AppDestination.READING -> {
                    ReadingHighlightScreen(
                        state = state,
                        onNavigateHome = {
                            activeHomeTab = HomeTab.QURAN
                            currentScreen = AppDestination.HOME
                        },
                        onOpenSurahList = {
                            surahListReturnTarget = AppDestination.READING
                            currentScreen = AppDestination.SURAH_LIST
                        },
                        onTapVerse = viewModel::onTapVerse,
                        onTapWord = viewModel::onTapWord,
                        onTogglePlayPause = viewModel::onTogglePlayPause,
                        onPreviousSurah = viewModel::onPreviousSurah,
                        onNextSurah = viewModel::onNextSurah,
                        onIncreaseFontSize = viewModel::onIncreaseFontSize,
                        onDecreaseFontSize = viewModel::onDecreaseFontSize,
                        onToggleSlowMode = viewModel::onToggleSlowMode,
                        onToggleRepeatVerse = viewModel::onToggleRepeatVerse,
                        onToggleAutoPlayNext = viewModel::onToggleAutoPlayNext,
                        onCycleSleepTimer = viewModel::onCycleSleepTimer,
                        onAnnounceTouchLock = viewModel::onAnnounceTouchLock
                    )
                }

                AppDestination.DUA_LIST -> {
                    DuaListScreen(
                        duas = state.duas,
                        currentDuaId = state.currentDua.id,
                        speakingDuaId = state.speakingDuaId,
                        downloadedDuaIds = state.downloadedDuaIds,
                        downloadingDuaProgressById = state.downloadingDuaProgressById,
                        onNavigateHome = {
                            activeHomeTab = HomeTab.DUA
                            currentScreen = AppDestination.HOME
                        },
                        onSelectDua = { duaId ->
                            viewModel.onSelectDua(duaId, autoPlay = true)
                            currentScreen = AppDestination.DUA_READING
                        },
                        onPlayDuaName = viewModel::onPlayDuaName,
                        onDownloadDua = viewModel::onDownloadDua,
                        onCancelDuaDownload = viewModel::onCancelDuaDownload
                    )
                }

                AppDestination.DUA_READING -> {
                    DuaReadingScreen(
                        state = state,
                        onNavigateHome = {
                            activeHomeTab = HomeTab.DUA
                            currentScreen = AppDestination.HOME
                        },
                        onOpenDuaList = {
                            duaListReturnTarget = AppDestination.DUA_READING
                            currentScreen = AppDestination.DUA_LIST
                        },
                        onTapPhrase = viewModel::onTapDuaPhrase,
                        onTogglePlayPause = viewModel::onToggleDuaPlayPause,
                        onPreviousDua = viewModel::onPreviousDua,
                        onNextDua = viewModel::onNextDua,
                        onIncreaseFontSize = viewModel::onIncreaseFontSize,
                        onDecreaseFontSize = viewModel::onDecreaseFontSize,
                        onToggleSlowMode = viewModel::onToggleSlowMode,
                        onToggleRepeatPhrase = viewModel::onToggleRepeatDuaPhrase,
                        onToggleAutoPlayNext = viewModel::onToggleAutoPlayNext,
                        onCycleSleepTimer = viewModel::onCycleSleepTimer,
                        onAnnounceTouchLock = viewModel::onAnnounceTouchLock
                    )
                }

                AppDestination.DAILY_DHIKR -> {
                    DailyDhikrScreen(
                        state = state,
                        onNavigateHome = {
                            activeHomeTab = HomeTab.DUA
                            currentScreen = AppDestination.HOME
                        },
                        onPlayGuide = viewModel::onPlayDhikrGuide,
                        onSelectDhikr = viewModel::onSelectDailyDhikr,
                        onIncrementDhikr = viewModel::onIncrementDailyDhikr,
                        onResetDhikr = viewModel::onResetDailyDhikr,
                        onPlayDhikrAudio = viewModel::onPlayDailyDhikr
                    )
                }

                AppDestination.SETTINGS -> {
                    SettingsScreen(
                        state = state,
                        onNavigateHome = { currentScreen = AppDestination.HOME },
                        onSelectReciter = { reciter ->
                            viewModel.onSelectReciter(reciter, autoPlay = false)
                        },
                        onDownloadFavoritesBatch = viewModel::onDownloadFavoriteSurahsBatch,
                        onDownloadShortSurahsBatch = viewModel::onDownloadShortSurahsBatch,
                        onDownloadSurah = { surahId -> viewModel.onDownloadSurah(surahId) },
                        onCancelSurahDownload = { surahId -> viewModel.onCancelSurahDownload(surahId) },
                        onCancelAllSurahDownloads = viewModel::onCancelAllSurahDownloadsForSelectedReciter,
                        onRemoveSurahDownload = { surahId -> viewModel.onRemoveSurahDownload(surahId) },
                        onClearAllDownloadsForReciter = viewModel::onClearAllDownloadsForSelectedReciter,
                        onDownloadSyncedDuasBatch = viewModel::onDownloadSyncedDuasBatch,
                        onDownloadDua = viewModel::onDownloadDua,
                        onCancelDuaDownload = viewModel::onCancelDuaDownload,
                        onCancelAllDuaDownloads = viewModel::onCancelAllDuaDownloads,
                        onRemoveDuaDownload = viewModel::onRemoveDuaDownload,
                        onClearAllDuaDownloads = viewModel::onClearAllDuaDownloads,
                        onSetThemeMode = viewModel::onSetThemeMode
                    )
                }
            }
        }
    }

    if (state.isOfflineErrorVisible) {
        OfflineConnectionDialog(
            isDuaContext = state.isOfflineErrorForDua,
            fallbackReciterName = state.offlineFallbackReciter?.displayName,
            onSwitchToOfflineReciter = viewModel::onFallbackToOfflineReciter,
            onDismiss = viewModel::onDismissOfflineError
        )
    }

    val context = LocalContext.current
    if (state.isHomeGuideDialogVisible) {
        VoiceGuideFallbackDialog(
            title = stringResource(R.string.guide_dialog_title),
            body = stringResource(R.string.guide_dialog_body),
            onOpenTtsSettings = { openDeviceTtsSettings(context) },
            onDismiss = viewModel::onDismissHomeGuideDialog
        )
    } else if (state.isTtsUnavailableDialogVisible) {
        VoiceGuideFallbackDialog(
            title = stringResource(R.string.tts_unavailable_title),
            body = stringResource(R.string.tts_unavailable_body),
            onOpenTtsSettings = { openDeviceTtsSettings(context) },
            onDismiss = viewModel::onDismissTtsUnavailableDialog
        )
    }
}

@Composable
private fun VoiceGuideFallbackDialog(
    title: String,
    body: String,
    onOpenTtsSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.close_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    onOpenTtsSettings()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.open_tts_settings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

private fun openDeviceTtsSettings(context: Context) {
    val candidates = listOf(
        Intent("com.android.settings.TTS_SETTINGS"),
        Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
        Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
    )
    for (intent in candidates) {
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (launched) return
    }
}
