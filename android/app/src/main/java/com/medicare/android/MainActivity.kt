package com.medicare.android

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medicare.android.data.model.UserDto
import com.medicare.android.ui.SessionViewModel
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

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val sessionVm: SessionViewModel = viewModel()
            val themeMode by sessionVm.themeMode.collectAsState()
            val language by sessionVm.language.collectAsState()
            val baseUrl by sessionVm.baseUrl.collectAsState()
            val user by sessionVm.user.collectAsState()
            val unreadCount by sessionVm.unreadCount.collectAsState()
            val initializing by sessionVm.initializing.collectAsState()

            MediCareTheme(themeMode = themeMode) {
                when {
                    initializing -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    user == null -> {
                        AuthRootScreen(
                            sessionVm = sessionVm,
                            currentLang = language,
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

private data class BottomTab(val route: String, val labelRes: Int, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    sessionVm: SessionViewModel,
    user: UserDto,
    unreadCount: Long,
    language: String,
    themeMode: com.medicare.android.data.local.ThemeMode,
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
            BottomTab("doc_home", R.string.nav_home, Icons.Default.Home),
            BottomTab("doc_appts", R.string.nav_appointments, Icons.Default.CalendarMonth),
            BottomTab("doc_schedule", R.string.nav_schedule, Icons.Default.Schedule),
            BottomTab("doc_profile", R.string.nav_reviews, Icons.Default.Person),
            BottomTab("settings", R.string.nav_settings, Icons.Default.Settings),
        )
        "ADMIN" -> listOf(
            BottomTab("admin_home", R.string.nav_admin, Icons.Default.AdminPanelSettings),
            BottomTab("settings", R.string.nav_settings, Icons.Default.Settings),
        )
        else -> listOf(
            BottomTab("pat_home", R.string.nav_home, Icons.Default.Home),
            BottomTab("pat_doctors", R.string.nav_doctors, Icons.Default.MedicalServices),
            BottomTab("pat_appts", R.string.nav_appointments, Icons.Default.CalendarMonth),
            BottomTab("pat_health", R.string.nav_records, Icons.Default.Favorite),
            BottomTab("settings", R.string.nav_settings, Icons.Default.Settings),
        )
    }

    val isTopLevel = tabs.any { it.route == currentRoute }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                navigationIcon = {
                    if (!isTopLevel) {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { nav.navigate("notifications") }) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text(unreadCount.toString()) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = stringResource(R.string.nav_notifications))
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = startRoute,
            modifier = Modifier.padding(padding),
        ) {
            // Patient routes
            composable("pat_home") {
                PatientHomeScreen(
                    repo = sessionVm.repository,
                    user = user,
                    lang = language,
                    onOpenAppointment = { id -> nav.navigate("pat_appt/$id") },
                    onFindDoctors = { nav.navigate("pat_doctors") },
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
                DoctorEncounterScreen(repo = sessionVm.repository, appointmentId = apptId)
            }
            composable("doc_schedule") {
                DoctorScheduleScreen(repo = sessionVm.repository)
            }
            composable("doc_profile") {
                DoctorProfileReviewsScreen(repo = sessionVm.repository)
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
