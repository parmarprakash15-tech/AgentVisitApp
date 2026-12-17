package com.prakash.agentvisitapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.prakash.agentvisitapp.ui.log.LogVisitRoute
import com.prakash.agentvisitapp.ui.visits.VisitListRoute
import kotlinx.serialization.Serializable

/** Type-safe navigation destinations. */
@Serializable
data object VisitListDestination

@Serializable
data object LogVisitDestination

@Composable
fun AppNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = VisitListDestination,
        modifier = modifier,
    ) {
        composable<VisitListDestination> {
            VisitListRoute(
                // dropUnlessResumed ignores double taps while a transition is running.
                onLogVisit = dropUnlessResumed { navController.navigate(LogVisitDestination) },
            )
        }
        composable<LogVisitDestination> {
            LogVisitRoute(
                // Both "saved" and the back arrow can call this; only the first pop happens.
                onDone = dropUnlessResumed { navController.popBackStack() },
            )
        }
    }
}
