package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.OfflineConnectionDialog
import com.example.ui.screens.HomePlayerScreen
import com.example.ui.screens.ReadingHighlightScreen
import com.example.ui.screens.SurahListScreen
import com.example.ui.theme.TartilTheme
import com.example.viewmodel.QuranUiState
import com.example.viewmodel.QuranViewModel

private enum class MvpTab {
    PLAYER,
    READING,
    SURAHS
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
                AccessibleQuranMvpApp(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun AccessibleQuranMvpApp(
    state: QuranUiState,
    viewModel: QuranViewModel
) {
    var activeTab by rememberSaveable { mutableStateOf(MvpTab.PLAYER) }

    if (activeTab != MvpTab.PLAYER) {
        BackHandler {
            activeTab = MvpTab.PLAYER
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.height(84.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                NavigationBarItem(
                    selected = activeTab == MvpTab.PLAYER,
                    onClick = { activeTab = MvpTab.PLAYER },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = stringResource(R.string.tab_player),
                            modifier = Modifier.size(30.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.tab_player),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_player")
                )

                NavigationBarItem(
                    selected = activeTab == MvpTab.READING,
                    onClick = { activeTab = MvpTab.READING },
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = stringResource(R.string.tab_reading),
                            modifier = Modifier.size(30.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.tab_reading),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_reading")
                )

                NavigationBarItem(
                    selected = activeTab == MvpTab.SURAHS,
                    onClick = { activeTab = MvpTab.SURAHS },
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.List,
                            contentDescription = stringResource(R.string.tab_surahs),
                            modifier = Modifier.size(30.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.tab_surahs),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_surahs")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                MvpTab.PLAYER -> {
                    HomePlayerScreen(
                        state = state,
                        onTogglePlayPause = viewModel::onTogglePlayPause,
                        onPreviousSurah = viewModel::onPreviousSurah,
                        onNextSurah = viewModel::onNextSurah,
                        onSeekTo = viewModel::onSeekTo,
                        onSelectReciter = viewModel::onSelectReciter,
                        onDownloadCurrentSurah = {
                            viewModel.onDownloadSurah(state.currentSurah.id)
                        },
                        onDownloadCurrentSurahForReciter = { reciter ->
                            viewModel.onDownloadSurah(state.currentSurah.id, reciter)
                        },
                        onRemoveCurrentSurahDownload = {
                            viewModel.onRemoveSurahDownload(state.currentSurah.id)
                        },
                        onOpenReadingScreen = { activeTab = MvpTab.READING },
                        onCyclePlaybackSpeed = viewModel::onCyclePlaybackSpeed,
                        onCycleThemeMode = viewModel::onCycleThemeMode
                    )
                }

                MvpTab.READING -> {
                    ReadingHighlightScreen(
                        state = state,
                        onTapWord = viewModel::onTapWord,
                        onTogglePlayPause = viewModel::onTogglePlayPause,
                        onPreviousSurah = viewModel::onPreviousSurah,
                        onNextSurah = viewModel::onNextSurah,
                        onIncreaseFontSize = viewModel::onIncreaseFontSize,
                        onDecreaseFontSize = viewModel::onDecreaseFontSize,
                        onCyclePlaybackSpeed = viewModel::onCyclePlaybackSpeed,
                        onToggleRepeatVerse = viewModel::onToggleRepeatVerse
                    )
                }

                MvpTab.SURAHS -> {
                    SurahListScreen(
                        surahs = state.surahs,
                        quickAccessSurahs = state.quickAccessSurahs,
                        reciters = state.reciters,
                        selectedReciter = state.selectedReciter,
                        offlineReadyCountByReciterId = state.offlineReadyCountByReciterId,
                        currentSurahId = state.currentSurah.id,
                        bundledSurahIds = state.bundledSurahIds,
                        downloadedSurahIds = state.downloadedSurahIds,
                        downloadProgressBySurahId = state.downloadProgressBySurahId,
                        onSelectReciter = { reciter ->
                            viewModel.onSelectReciter(reciter, autoPlay = false)
                        },
                        onSelectSurah = { surahId ->
                            viewModel.onSelectSurah(surahId, autoPlay = true)
                            activeTab = MvpTab.READING
                        },
                        onDownloadSurah = { surahId -> viewModel.onDownloadSurah(surahId) },
                        onRemoveSurahDownload = { surahId -> viewModel.onRemoveSurahDownload(surahId) },
                        onDownloadShortSurahsBatch = viewModel::onDownloadShortSurahsBatch
                    )
                }
            }
        }
    }

    if (state.isOfflineErrorVisible) {
        OfflineConnectionDialog(
            onSwitchToOfflineReciter = viewModel::onFallbackToOfflineReciter,
            onDismiss = viewModel::onDismissOfflineError
        )
    }
}
