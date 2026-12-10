package com.koshelek.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.koshelek.app.data.AppTheme
import com.koshelek.app.ui.AppRoot
import com.koshelek.app.ui.WalletViewModel
import com.koshelek.app.ui.theme.KoshelekTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val walletViewModel: WalletViewModel = viewModel()
            val state by walletViewModel.state.collectAsStateWithLifecycle()
            val snapshot = state
            val preferences = snapshot?.preferences

            KoshelekTheme(
                theme = preferences?.theme ?: AppTheme.SYSTEM,
                dynamicColor = preferences?.dynamicColor ?: true,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    if (snapshot == null) {
                        LoadingScreen()
                    } else {
                        AppRoot(viewModel = walletViewModel, data = snapshot)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text("Кошелёк", style = MaterialTheme.typography.titleMedium)
        }
    }
}
