package com.prakash.agentvisitapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.prakash.agentvisitapp.ui.navigation.AppNavHost
import com.prakash.agentvisitapp.ui.theme.AgentVisitAppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AgentVisitAppTheme {
                AppNavHost()
            }
        }
    }
}
