package com.bahoz.voyager.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bahoz.voyager.presentation.search.JourneyViewModel
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.rememberNavBackStack
import com.bahoz.voyager.R
import com.bahoz.voyager.core.navigation.AppNavigation
import com.bahoz.voyager.core.navigation.Route
import com.bahoz.voyager.core.theme.LocalSnackbarHostState
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.presentation.auth.AuthScreen
import com.bahoz.voyager.presentation.auth.AuthViewModel
import com.bahoz.voyager.presentation.components.EuropeanRailMapCanvas
import com.bahoz.voyager.presentation.components.VoyagerBottomBar
import com.bahoz.voyager.presentation.components.VoyagerNavItem

@Composable
fun MainScreen(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authState by authViewModel.authState.collectAsState()
    val palette = VoyagerTokens.Palette

    when (authState) {
        is AuthState.Loading -> {
            // Sleek loading splash
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg.base),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.brand.c500.copy(alpha = 0.25f),
                                    Color.Transparent
                                ),
                                center = Offset(500f, 600f),
                                radius = 700f
                            )
                        )
                )
                CircularProgressIndicator(
                    color = palette.brand.c500,
                    modifier = Modifier.size(36.dp),
                    strokeWidth = 2.5.dp
                )
            }
        }

        is AuthState.Unauthenticated -> {
            AuthScreen(
                viewModel = authViewModel,
                onAuthSuccess = {}
            )
        }

        is AuthState.Authenticated, is AuthState.Guest -> {
            AuthenticatedAppScaffold(authViewModel = authViewModel)
        }
    }
}

@Composable
private fun AuthenticatedAppScaffold(
    authViewModel: AuthViewModel
) {
    val backStack = rememberNavBackStack(Route.Home)
    val currentRoute = backStack.lastOrNull() as? Route
    val hostCtx = LocalContext.current
    val hostAct = remember(hostCtx) { var c = hostCtx; while (c is ContextWrapper) { if (c is ComponentActivity) break; c = c.baseContext }; c as ComponentActivity }
    val jvm: JourneyViewModel = hiltViewModel(hostAct)
    val pendingOpenAlert by jvm.pendingOpenAlert.collectAsStateWithLifecycle()
    LaunchedEffect(pendingOpenAlert) {
        val alert = pendingOpenAlert ?: return@LaunchedEffect
        jvm.openAlertSearch(alert)
        if (backStack.firstOrNull() != Route.Home) { backStack.clear(); backStack.add(Route.Home) }
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        backStack.add(Route.Results)
        jvm.consumePendingOpenAlert()
    }
    val palette = VoyagerTokens.Palette

    val showNavigation = currentRoute is Route.Home || currentRoute is Route.Planner || currentRoute is Route.Profile

    val navSearchLabel = stringResource(R.string.nav_search)
    val navPlannerLabel = stringResource(R.string.nav_planner)
    val navProfileLabel = stringResource(R.string.nav_profile)
    val navItems = remember(navSearchLabel, navPlannerLabel, navProfileLabel) {
        listOf(
            VoyagerNavItem(title = navSearchLabel, icon = Icons.Outlined.Home),
            VoyagerNavItem(title = navPlannerLabel, icon = Icons.Outlined.TravelExplore, hasBadge = true),
            VoyagerNavItem(title = navProfileLabel, icon = Icons.Outlined.Person)
        )
    }

    val selectedIndex = when (currentRoute) {
        is Route.Planner -> 1
        is Route.Profile -> 2
        else -> 0
    }

    val snackbarHostState = remember { SnackbarHostState() }

    CompositionLocalProvider(
        LocalSnackbarHostState provides snackbarHostState
    ) {
        Scaffold(
            containerColor = palette.bg.base,
            contentColor = palette.text.primary,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (showNavigation) 8.dp else 0.dp)
                )
            },
            bottomBar = {
                if (showNavigation) {
                    VoyagerBottomBar(
                        items = navItems,
                        selectedIndex = selectedIndex,
                        onSelect = { index ->
                            val targetRoute = when (index) {
                                1 -> Route.Planner
                                2 -> Route.Profile
                                else -> Route.Home
                            }
                            if (currentRoute != targetRoute) {
                                if (backStack.firstOrNull() != Route.Home) {
                                    backStack.clear()
                                    backStack.add(Route.Home)
                                } else {
                                    while (backStack.size > 1) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                }
                                if (targetRoute != Route.Home) {
                                    backStack.add(targetRoute)
                                }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bg.base)
            ) {
                // Persistent European Rail Map Canvas behind all primary tabs (Search, Planner, Profile)
                if (showNavigation) {
                    EuropeanRailMapCanvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                    )
                }

                AppNavigation(
                    backStack = backStack,
                    authViewModel = authViewModel,
                    contentPadding = innerPadding,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
