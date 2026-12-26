package com.medira.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.medira.app.ui.navigation.MediraNavGraph
import com.medira.app.ui.theme.MediraTheme
import com.medira.app.ui.viewmodel.MediraAppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        runCatching {
            val app = FirebaseApp.initializeApp(this)
            if (app != null) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                )
            }
        }

        setContent {
            val vm: MediraAppViewModel = viewModel()
            val darkTheme by vm.darkTheme.collectAsState()
            MediraTheme(darkTheme = darkTheme) {
                MediraNavGraph(vm = vm)
            }
        }
    }
}
