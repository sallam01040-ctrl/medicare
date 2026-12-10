package com.medicare.android

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medicare.android.data.local.ThemeMode
import com.medicare.android.data.model.UserDto
import com.medicare.android.ui.SessionViewModel
import com.medicare.android.ui.components.MediCareBrandBadge
import com.medicare.android.ui.components.MediCareBrandLockup
import com.medicare.android.ui.screens.AdminOverviewScreen
import com.medicare.android.ui.screens.AuthRootScreen
import com.medicare.android.ui.screens.DoctorAppointmentsScreen
import com.medicare.android.ui.screens.DoctorDashboardScreen
import com.medicare.android.ui.screens.DoctorDetailBookingScreen
import com.medicare.android.ui.screens.DoctorEncounterScreen
import com.medicare.android.ui.screens.DoctorProfileReviewsScreen
import com.medicare.android.ui.screens.DoctorScheduleScreen
import com.medicare.android.ui.screens.DoctorsSearchScreen
import com.medicare.android.ui.screens.NotificationsScreen
import com.medicare.android.ui.screens.PatientAppointmentDetailScreen
import com.medicare.android.ui.screens.PatientAppointmentsScreen
import com.medicare.android.ui.screens.PatientHealthHubScreen
import com.medicare.android.ui.screens.PatientHomeScreen
import com.medicare.android.ui.screens.SettingsScreen
import com.medicare.android.ui.theme.MediCareTheme
import com.medicare.android.ui.theme.MediCareThemeTokens
import com.medicare.android.ui.theme.tabularNums

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val sessionVm: SessionViewModel = viewModel()
            val themeMode by sessionVm.themeMode.collectAsState()
            val language by sessionVm.language.collectAsState()
            val baseUrl by sessionVm.baseUrl.collectAsState()
            val user by sessionVm.user.collectAsState()
            val unreadCount by sessionVm.unreadCount.collectAsState()
            val initializing by sessionVm.initializing.collectAsState()

            MediCareTheme(themeMode = themeMode, language = language) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    when {
                        initializing -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    MediCareBrandBadge(size = 56.dp)
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 2.5.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        user == null -> {
                            AuthRootScreen(
                                sessionVm = sessionVm,
                                currentLang = language,
                                currentTheme = themeMode,
                                currentBaseUrl = baseUrl,
                            )
                        }
                        else -> {
                            AuthenticatedShell(
                                sessionVm = sessionVm,
                                user = user!!,
                                unreadCount = unreadCount,
                                language = language,
                                themeMode = themeMode,
                                baseUrl = baseUrl,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    sessionVm: SessionViewModel,
    user: UserDto,
    unreadCount: Long,
    language: String,
    themeMode: ThemeMode,
    baseUrl: String,
) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val startRoute = when (user.role) {
        "DOCTOR" -> "doc_home"
        "ADMIN" -> "admin_home"
        else -> "pat_home"
    }

    val tabs = when (user.role) {
        "DOCTOR" -> listOf(
            BottomTab("doc_home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
            BottomTab("doc_appts", R.string.nav_appointments, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            BottomTab("doc_schedule", R.string.nav_schedule, Icons.Filled.Schedule, Icons.Outlined.Schedule),
            BottomTab("doc_profile", R.string.nav_reviews, Icons.Filled.Person, Icons.Outlined.Person),
            BottomTab("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
        )
        "ADMIN" -> listOf(
            BottomTab("admin_home", R.string.nav_admin, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
            BottomTab("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
        )
        else -> listOf(
            BottomTab("pat_home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
            BottomTab("pat_doctors", R.string.nav_doctors, Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
            BottomTab("pat_appts", R.string.nav_appointments, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            BottomTab("pat_health", R.string.nav_records, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            BottomTab("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
        )
    }

    val tabRoutes = tabs.map { it.route }.toSet()
    val isTopLevel = currentRoute == null || currentRoute in tabRoutes

    val detailTitleRes = when {
        currentRoute == "notifications" -> R.string.nav_notifications
        currentRoute?.startsWith("pat_doc/") == true -> R.string.book_appointment
        currentRoute?.startsWith("pat_appt/") == true -> R.string.nav_appointments
        currentRoute?.startsWith("doc_appt/") == true -> R.string.visit_note
        else -> R.string.app_name
    }

    fun navigateToTab(route: String) {
        nav.navigate(route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun cycleTheme() {
        val next = when (themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        sessionVm.setThemeMode(next)
    }

    val themeIcon = when (themeMode) {
        ThemeMode.LIGHT -> Icons.Filled.LightMode
        ThemeMode.DARK -> Icons.Filled.DarkMode
        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    title = {
                        if (isTopLevel) {
                            MediCareBrandLockup(showTagline = false, badgeSize = 32.dp)
                        } else {
                            Text(
                                text = stringResource(detailTitleRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = { nav.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                )
                            }
                        }
                    },
                    actions = {
                        // Quick language toggle pill matching Web AppShell
                        Surface(
                            onClick = {
                                sessionVm.setLanguage(if (language == "ar") "en" else "ar")
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MediCareThemeTokens.colors.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = stringResource(R.string.language_label),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (language == "ar") "EN" else "عربي",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        IconButton(onClick = { cycleTheme() }) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = stringResource(R.string.theme_label),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        IconButton(
                            onClick = {
                                if (currentRoute != "notifications") {
                                    nav.navigate("notifications") { launchSingleTop = true }
                                }
                            },
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) {
                                            Text(
                                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = if (currentRoute == "notifications") {
                                        Icons.Filled.Notifications
                                    } else {
                                        Icons.Outlined.Notifications
                                    },
                                    contentDescription = stringResource(R.string.nav_notifications),
                                    tint = if (currentRoute == "notifications") {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    },
                )
                HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder)
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes),
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MediCareThemeTokens.colors.teal.container,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            enterTransition = {
                val fromTab = initialState.destination.route in tabRoutes
                val toTab = targetState.destination.route in tabRoutes
                if (fromTab && toTab) {
                    fadeIn(animationSpec = tween(200))
                } else {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(260),
                    ) + fadeIn(animationSpec = tween(220))
                }
            },
            exitTransition = {
                val fromTab = initialState.destination.route in tabRoutes
                val toTab = targetState.destination.route in tabRoutes
                if (fromTab && toTab) {
                    fadeOut(animationSpec = tween(160))
                } else {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(240),
                        targetOffset = { it / 4 },
                    ) + fadeOut(animationSpec = tween(180))
                }
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(260),
                    initialOffset = { it / 4 },
                ) + fadeIn(animationSpec = tween(220))
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(240),
                ) + fadeOut(animationSpec = tween(180))
            },
        ) {
            // Patient routes
            composable("pat_home") {
                PatientHomeScreen(
                    repo = sessionVm.repository,
                    user = user,
                    lang = language,
                    onOpenAppointment = { id -> nav.navigate("pat_appt/$id") },
                    onFindDoctors = { navigateToTab("pat_doctors") },
                    onOpenAllAppointments = { navigateToTab("pat_appts") },
                    onOpenHealthHub = { navigateToTab("pat_health") },
                )
            }
            composable("pat_doctors") {
                DoctorsSearchScreen(
                    repo = sessionVm.repository,
                    lang = language,
                    onOpenDoctor = { docId -> nav.navigate("pat_doc/$docId") },
                )
            }
            composable(
                route = "pat_doc/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val docId = entry.arguments?.getString("id") ?: return@composable
                DoctorDetailBookingScreen(
                    repo = sessionVm.repository,
                    doctorId = docId,
                    lang = language,
                    onBooked = { apptId ->
                        nav.navigate("pat_appt/$apptId") {
                            popUpTo("pat_doctors")
                        }
                    },
                )
            }
            composable("pat_appts") {
                PatientAppointmentsScreen(
                    repo = sessionVm.repository,
                    lang = language,
                    onOpenDetail = { id -> nav.navigate("pat_appt/$id") },
                )
            }
            composable(
                route = "pat_appt/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val apptId = entry.arguments?.getString("id") ?: return@composable
                PatientAppointmentDetailScreen(
                    repo = sessionVm.repository,
                    appointmentId = apptId,
                    lang = language,
                )
            }
            composable("pat_health") {
                PatientHealthHubScreen(repo = sessionVm.repository, lang = language)
            }

            // Doctor routes
            composable("doc_home") {
                DoctorDashboardScreen(
                    repo = sessionVm.repository,
                    lang = language,
                    onOpenAppointment = { id -> nav.navigate("doc_appt/$id") },
                    onOpenAllAppointments = { navigateToTab("doc_appts") },
                )
            }
            composable("doc_appts") {
                DoctorAppointmentsScreen(
                    repo = sessionVm.repository,
                    lang = language,
                    onOpenAppointment = { id -> nav.navigate("doc_appt/$id") },
                )
            }
            composable(
                route = "doc_appt/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val apptId = entry.arguments?.getString("id") ?: return@composable
                DoctorEncounterScreen(
                    repo = sessionVm.repository,
                    appointmentId = apptId,
                    lang = language,
                )
            }
            composable("doc_schedule") {
                DoctorScheduleScreen(repo = sessionVm.repository)
            }
            composable("doc_profile") {
                DoctorProfileReviewsScreen(repo = sessionVm.repository, lang = language)
            }

            // Admin route
            composable("admin_home") {
                AdminOverviewScreen(repo = sessionVm.repository, lang = language)
            }

            // Shared routes
            composable("notifications") {
                NotificationsScreen(
                    sessionVm = sessionVm,
                    onOpenAppointment = { id ->
                        if (user.role == "DOCTOR") nav.navigate("doc_appt/$id")
                        else if (user.role == "PATIENT") nav.navigate("pat_appt/$id")
                    },
                )
            }
            composable("settings") {
                SettingsScreen(
                    sessionVm = sessionVm,
                    user = user,
                    currentTheme = themeMode,
                    currentLang = language,
                    currentBaseUrl = baseUrl,
                )
            }
        }
    }
}
