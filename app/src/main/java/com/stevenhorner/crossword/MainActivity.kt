package com.stevenhorner.crossword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.stevenhorner.crossword.ui.CrosswordTheme
import com.stevenhorner.crossword.ui.CrosswordViewModel
import com.stevenhorner.crossword.ui.HomeScreen
import com.stevenhorner.crossword.ui.PuzzleListScreen
import com.stevenhorner.crossword.ui.PuzzleScreen
import com.stevenhorner.crossword.ui.Screen

class MainActivity : ComponentActivity() {
    private val viewModel: CrosswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsState()
            CrosswordTheme(largeText = settings.largeText) {
                val state by viewModel.state.collectAsState()
                val screen by viewModel.screen.collectAsState()
                when {
                    state != null -> {
                        BackHandler { viewModel.close() }
                        PuzzleScreen(viewModel, onBack = viewModel::close)
                    }
                    screen == Screen.ALL_PUZZLES -> {
                        BackHandler { viewModel.showHome() }
                        PuzzleListScreen(viewModel, onOpen = viewModel::open, onBack = viewModel::showHome)
                    }
                    else -> HomeScreen(viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Look for new puzzles whenever the app comes back to the front.
        viewModel.refreshFeed()
    }
}
