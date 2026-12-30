package com.bahoz.voyager.core.navigation

import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.bahoz.voyager.presentation.auth.AuthScreen
import com.bahoz.voyager.presentation.auth.AuthViewModel
import com.bahoz.voyager.presentation.home.HomeScreen
import com.bahoz.voyager.presentation.planner.PlannerScreen
import com.bahoz.voyager.presentation.planner.JourneyDetailsScreen
import com.bahoz.voyager.presentation.planner.TripDetailsScreen
import com.bahoz.voyager.presentation.planner.PlannerViewModel
import com.bahoz.voyager.presentation.profile.AboutScreen
import com.bahoz.voyager.presentation.profile.HelpCenterScreen
import com.bahoz.voyager.presentation.profile.LanguageSettingsScreen
import com.bahoz.voyager.presentation.profile.OfflineSettingsScreen
import com.bahoz.voyager.presentation.profile.PassSettingsScreen
import com.bahoz.voyager.presentation.profile.ProfileDetailsScreen
import com.bahoz.voyager.presentation.profile.ProfileScreen
import com.bahoz.voyager.presentation.profile.ProfileViewModel
import com.bahoz.voyager.presentation.profile.ThemeSettingsScreen
import com.bahoz.voyager.presentation.profile.TravelRoutingSettingsScreen
import com.bahoz.voyager.presentation.search.PlannerSearchScreen
import com.bahoz.voyager.presentation.search.JourneyResultsScreen
import com.bahoz.voyager.presentation.search.JourneyViewModel

@Composable
fun AppNavigation(
    backStack: NavBackStack<NavKey>,
    authViewModel: AuthViewModel? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) {
        var currentContext = context
        while (currentContext is ContextWrapper) {
            if (currentContext is ComponentActivity) break
            currentContext = currentContext.baseContext
        }
        currentContext as ComponentActivity
    }
    
    NavDisplay(
        backStack = backStack,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            (fadeIn(animationSpec = tween(180)) +
                scaleIn(initialScale = 0.97f, animationSpec = tween(220, easing = FastOutSlowInEasing))) togetherWith
                fadeOut(animationSpec = tween(130))
        },
        popTransitionSpec = {
            fadeIn(animationSpec = tween(180)) togetherWith
                (fadeOut(animationSpec = tween(160)) +
                    slideOutHorizontally(targetOffsetX = { it / 8 }, animationSpec = tween(200, easing = FastOutSlowInEasing)))
        },
        predictivePopTransitionSpec = { _ ->
            fadeIn(animationSpec = tween(180)) togetherWith
                (fadeOut(animationSpec = tween(160)) +
                    slideOutHorizontally(targetOffsetX = { it / 8 }, animationSpec = tween(200, easing = FastOutSlowInEasing)))
        }
    ) { key ->
        val route = key as Route
        when (route) {
            Route.Auth -> NavEntry(key) {
                val aViewModel: AuthViewModel = authViewModel ?: hiltViewModel(activity)
                AuthScreen(
                    viewModel = aViewModel,
                    onAuthSuccess = {
                        backStack.remove(key)
                    }
                )
            }

            Route.Home -> NavEntry(key) { 
                val viewModel: JourneyViewModel = hiltViewModel(activity)
                HomeScreen(
                    viewModel = viewModel,
                    contentPadding = contentPadding,
                    onNavigateToResults = {
                        backStack.add(Route.Results)
                    }
                ) 
            }
            Route.Planner -> NavEntry(key) { 
                val viewModel: JourneyViewModel = hiltViewModel(activity)
                val plannerViewModel: PlannerViewModel = hiltViewModel(activity)
                PlannerScreen(
                    journeyViewModel = viewModel,
                    plannerViewModel = plannerViewModel,
                    contentPadding = contentPadding,
                    onNavigateToTripDetails = { tripId ->
                        backStack.add(Route.TripDetails(tripId))
                    },
                    onNavigateToDetails = {
                        backStack.add(Route.Details)
                    }
                ) 
            }
            Route.Profile -> NavEntry(key) { 
                val pViewModel: ProfileViewModel = hiltViewModel(activity)
                ProfileScreen(
                    viewModel = pViewModel,
                    contentPadding = contentPadding,
                    onNavigateToAuth = { backStack.add(Route.Auth) },
                    onNavigateToProfileDetails = { backStack.add(Route.ProfileDetails) },
                    onNavigateToTravelRouting = { backStack.add(Route.TravelRoutingSettings) },
                    onNavigateToTheme = { backStack.add(Route.ThemeSettings) },
                    onNavigateToLanguage = { backStack.add(Route.LanguageSettings) },
                    onNavigateToPass = { backStack.add(Route.PassSettings) },
                    onNavigateToOffline = { backStack.add(Route.OfflineSettings) },
                    onNavigateToHelp = { backStack.add(Route.HelpCenter) },
                    onNavigateToAbout = { backStack.add(Route.About) }
                ) 
            }
            
            Route.Search -> NavEntry(key) {
                val viewModel: JourneyViewModel = hiltViewModel(activity)
                PlannerSearchScreen(
                    viewModel = viewModel,
                    onNavigateToResults = {
                        backStack.add(Route.Results)
                    }
                )
            }
            
            Route.Results -> NavEntry(key) {
                val viewModel: JourneyViewModel = hiltViewModel(activity)
                JourneyResultsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { backStack.remove(key) },
                    onNavigateToDetails = {
                        backStack.add(Route.Details)
                    }
                )
            }
            
            Route.Details -> NavEntry(key) {
                val viewModel: JourneyViewModel = hiltViewModel(activity)
                JourneyDetailsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            is Route.TripDetails -> NavEntry(key) {
                val jViewModel: JourneyViewModel = hiltViewModel(activity)
                val pViewModel: PlannerViewModel = hiltViewModel(activity)
                TripDetailsScreen(
                    tripId = route.tripId,
                    journeyViewModel = jViewModel,
                    plannerViewModel = pViewModel,
                    onNavigateBack = { backStack.remove(key) },
                    onNavigateToJourneyDetails = {
                        backStack.add(Route.Details)
                    }
                )
            }

            // Profile & Settings Sub-screens
            Route.ProfileDetails -> NavEntry(key) {
                val pViewModel: ProfileViewModel = hiltViewModel(activity)
                ProfileDetailsScreen(
                    viewModel = pViewModel,
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.ThemeSettings -> NavEntry(key) {
                val pViewModel: ProfileViewModel = hiltViewModel(activity)
                ThemeSettingsScreen(
                    viewModel = pViewModel,
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.LanguageSettings -> NavEntry(key) {
                val pViewModel: ProfileViewModel = hiltViewModel(activity)
                LanguageSettingsScreen(
                    viewModel = pViewModel,
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.TravelRoutingSettings -> NavEntry(key) {
                val pViewModel: ProfileViewModel = hiltViewModel(activity)
                TravelRoutingSettingsScreen(
                    viewModel = pViewModel,
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.PassSettings -> NavEntry(key) {
                PassSettingsScreen(
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.OfflineSettings -> NavEntry(key) {
                OfflineSettingsScreen(
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.HelpCenter -> NavEntry(key) {
                HelpCenterScreen(
                    onNavigateBack = { backStack.remove(key) }
                )
            }

            Route.About -> NavEntry(key) {
                AboutScreen(
                    onNavigateBack = { backStack.remove(key) }
                )
            }
        }
    }
}
