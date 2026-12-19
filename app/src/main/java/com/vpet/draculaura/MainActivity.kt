package com.vpet.draculaura

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vpet.draculaura.ui.MainScreen
import com.vpet.draculaura.ui.VPetViewModel
import com.vpet.draculaura.ui.theme.DraculauraVPetTheme

class MainActivity : ComponentActivity() {
    private val viewModel: VPetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sincroniza o jogo com o relógio real do celular ao voltar ou sair do app
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResume()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onAppPause()
                else -> Unit
            }
        })

        setContent {
            DraculauraVPetTheme {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
