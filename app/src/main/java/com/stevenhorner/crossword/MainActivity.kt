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
import com.stevenhorner.crossword.ui.PuzzleListScreen
import com.stevenhorner.crossword.ui.PuzzleScreen

class MainActivity : ComponentActivity() {
    private val viewModel: CrosswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CrosswordTheme {
                val state by viewModel.state.collectAsState()
                if (state == null) {
                    PuzzleListScreen(viewModel, onOpen = viewModel::open)
                } else {
                    BackHandler { viewModel.close() }
                    PuzzleScreen(viewModel, onBack = viewModel::close)
                }
            }
        }
    }
}
