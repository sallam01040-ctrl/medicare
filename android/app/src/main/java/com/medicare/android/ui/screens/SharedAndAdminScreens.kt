package com.medicare.android.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medicare.android.R
import com.medicare.android.data.local.ThemeMode
import com.medicare.android.data.model.AdminDoctorDto
import com.medicare.android.data.model.ChangePasswordRequest
import com.medicare.android.data.model.DashboardResponse
import com.medicare.android.data.model.NotificationDto
import com.medicare.android.data.model.UpdateProfileRequest
import com.medicare.android.data.model.UserDto
import com.medicare.android.data.repository.ApiResult
import com.medicare.android.data.repository.MedicareRepository
import com.medicare.android.ui.SessionViewModel
import com.medicare.android.ui.components.AuthenticatedAvatar
import com.medicare.android.ui.components.AvatarInitials
import com.medicare.android.ui.components.EmptyState
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.HeroBannerCard
import com.medicare.android.ui.components.MediCareCard
import com.medicare.android.ui.components.PrimaryButton
import com.medicare.android.ui.components.SecondaryOutlinedButton
import com.medicare.android.ui.components.SectionHeader
import com.medicare.android.ui.components.ShimmerListPlaceholder
import com.medicare.android.ui.components.StatTile
import com.medicare.android.ui.components.StatusBadge
import com.medicare.android.ui.components.SuccessBanner
import com.medicare.android.ui.components.formatFeeAmount
import com.medicare.android.ui.components.formatInstantDisplay
import com.medicare.android.ui.theme.MediCareThemeTokens
import com.medicare.android.ui.theme.tabularNums
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    sessionVm: SessionViewModel,
    onOpenAppointment: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchNotifications() {
        error = null
        when (val r = sessionVm.repository.safeCall { it.listNotifications() }) {
            is ApiResult.Success -> list = r.data.content
            is ApiResult.Error -> error = r.message
        }
        sessionVm.refreshUnreadCount()
    }

    LaunchedEffect(Unit) {
        loading = true
        fetchNotifications()
        loading = false
    }

    val teal = MediCareThemeTokens.colors.teal

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_notifications),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (list.any { !it.read }) {
                SecondaryOutlinedButton(
                    text = stringResource(R.string.mark_all_read),
                    icon = Icons.Outlined.DoneAll,
                    onClick = {
                        scope.launch {
                            sessionVm.repository.safeCall { it.markAllNotificationsRead() }
                            fetchNotifications()
                        }
                    },
                )
            }
        }

        ErrorBanner(error)

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    fetchNotifications()
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (loading) {
                ShimmerListPlaceholder(count = 4, cardHeight = 88.dp)
            } else if (list.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.NotificationsNone,
                    message = stringResource(R.string.notifications_empty),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(list, key = { it.id }) { n ->
                        MediCareCard(
                            containerColor = if (n.read) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                teal.container.copy(alpha = 0.55f)
                            },
                            borderColor = if (n.read) {
                                MediCareThemeTokens.colors.cardBorder
                            } else {
                                teal.border
                            },
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                scope.launch {
                                    if (!n.read) {
                                        sessionVm.repository.safeCall { it.markNotificationRead(n.id) }
                                    }
                                    sessionVm.refreshUnreadCount()
                                    if (!n.appointmentId.isNullOrBlank()) {
                                        onOpenAppointment(n.appointmentId)
                                    } else {
                                        fetchNotifications()
                                    }
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (!n.read) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = n.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (n.read) FontWeight.SemiBold else FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = n.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatInstantDisplay(n.createdAt),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!n.appointmentId.isNullOrBlank()) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    sessionVm: SessionViewModel,
    user: UserDto,
    currentTheme: ThemeMode,
    currentLang: String,
    currentBaseUrl: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(user) { mutableStateOf(user.fullName) }
    var phone by remember(user) { mutableStateOf(user.phone.orEmpty()) }
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var baseUrlDraft by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }
    var photoKey by remember { mutableIntStateOf(0) }
    var savingAccount by remember { mutableStateOf(false) }
    var savingPassword by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }

    val accountSavedStr = stringResource(R.string.account_saved_msg)
    val pwUpdatedStr = stringResource(R.string.password_updated_msg)
    val serverSavedStr = stringResource(R.string.server_url_saved_msg)

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            error = null
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val reqBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", "avatar.jpg", reqBody)
                when (val r = sessionVm.repository.safeCall { it.uploadPhoto(part) }) {
                    is ApiResult.Success -> {
                        sessionVm.updateUserSnapshot(r.data)
                        photoKey++
                    }
                    is ApiResult.Error -> error = r.message
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        ErrorBanner(error)
        SuccessBanner(msg)

        // Identity & Photo Card
        MediCareCard(shape = MaterialTheme.shapes.large) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AuthenticatedAvatar(
                    repository = sessionVm.repository,
                    userId = user.id,
                    hasPhoto = user.hasPhoto,
                    refreshKey = photoKey,
                    size = 64.dp,
                    name = user.fullName,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    StatusBadge(status = user.role)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryOutlinedButton(
                    text = stringResource(R.string.action_upload_photo),
                    icon = Icons.Outlined.PhotoCamera,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f),
                )
                if (user.hasPhoto) {
                    SecondaryOutlinedButton(
                        text = stringResource(R.string.action_remove_photo),
                        isDestructive = true,
                        onClick = {
                            scope.launch {
                                when (val r = sessionVm.repository.safeCall { it.deletePhoto() }) {
                                    is ApiResult.Success -> {
                                        sessionVm.updateUserSnapshot(r.data)
                                        photoKey++
                                    }
                                    is ApiResult.Error -> error = r.message
                                }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.profile_photo_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Appearance & Language Preferences Card (matching Web SettingsPage)
        MediCareCard(shape = MaterialTheme.shapes.large) {
            SectionHeader(
                title = stringResource(R.string.preferences_section_title),
                icon = Icons.Outlined.Language,
            )
            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.language_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "en" to stringResource(R.string.language_en),
                    "ar" to stringResource(R.string.language_ar),
                ).forEach { (langCode, label) ->
                    val selected = currentLang == langCode
                    Surface(
                        onClick = { sessionVm.setLanguage(langCode) },
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.theme_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                    ThemeMode.LIGHT to stringResource(R.string.theme_light),
                    ThemeMode.DARK to stringResource(R.string.theme_dark),
                ).forEach { (mode, label) ->
                    val selected = currentTheme == mode
                    Surface(
                        onClick = { sessionVm.setThemeMode(mode) },
                        shape = MaterialTheme.shapes.small,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }

        // Personal Details Card
        MediCareCard(shape = MaterialTheme.shapes.large) {
            SectionHeader(
                title = stringResource(R.string.account_details_title),
                icon = Icons.Outlined.Person,
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(stringResource(R.string.full_name)) },
                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.phone)) },
                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    text = stringResource(R.string.action_save),
                    loading = savingAccount,
                    onClick = {
                        savingAccount = true
                        scope.launch {
                            error = null
                            msg = null
                            when (val r = sessionVm.repository.safeCall {
                                it.updateMe(
                                    UpdateProfileRequest(
                                        fullName = fullName.trim(),
                                        phone = phone.trim().ifBlank { null },
                                        preferredLanguage = currentLang,
                                    )
                                )
                            }) {
                                is ApiResult.Success -> {
                                    sessionVm.updateUserSnapshot(r.data)
                                    msg = accountSavedStr
                                }
                                is ApiResult.Error -> error = r.message
                            }
                            savingAccount = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Security / Password Card
        MediCareCard(shape = MaterialTheme.shapes.large) {
            SectionHeader(
                title = stringResource(R.string.change_password),
                icon = Icons.Outlined.Lock,
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val transformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation()
                OutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it },
                    label = { Text(stringResource(R.string.current_password)) },
                    visualTransformation = transformation,
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text(stringResource(R.string.new_password)) },
                    visualTransformation = transformation,
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(
                                imageVector = if (showPw) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                            )
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    text = stringResource(R.string.change_password),
                    enabled = currentPw.isNotBlank() && newPw.length >= 8,
                    loading = savingPassword,
                    onClick = {
                        savingPassword = true
                        scope.launch {
                            error = null
                            msg = null
                            when (val r = sessionVm.repository.safeCall {
                                it.changePassword(ChangePasswordRequest(currentPw, newPw))
                            }) {
                                is ApiResult.Success -> {
                                    currentPw = ""
                                    newPw = ""
                                    msg = pwUpdatedStr
                                }
                                is ApiResult.Error -> error = r.message
                            }
                            savingPassword = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Server Endpoint Card
        MediCareCard(shape = MaterialTheme.shapes.large) {
            SectionHeader(
                title = stringResource(R.string.server_url),
                icon = Icons.Outlined.SettingsEthernet,
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = baseUrlDraft,
                    onValueChange = { baseUrlDraft = it },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryOutlinedButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        sessionVm.updateBaseUrl(baseUrlDraft)
                        msg = serverSavedStr
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SecondaryOutlinedButton(
            text = stringResource(R.string.action_sign_out),
            icon = Icons.AutoMirrored.Outlined.Logout,
            isDestructive = true,
            onClick = { sessionVm.signOut() },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOverviewScreen(repo: MedicareRepository, lang: String) {
    val scope = rememberCoroutineScope()
    var dashboard by remember { mutableStateOf<DashboardResponse?>(null) }
    var pendingDoctors by remember { mutableStateOf<List<AdminDoctorDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchAdminData() {
        error = null
        when (val d = repo.safeCall { it.getAdminDashboard() }) {
            is ApiResult.Success -> dashboard = d.data
            is ApiResult.Error -> error = d.message
        }
        when (val docs = repo.safeCall { it.getAdminDoctors("PENDING") }) {
            is ApiResult.Success -> pendingDoctors = docs.data.content
            is ApiResult.Error -> {}
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        fetchAdminData()
        loading = false
    }

    val ext = MediCareThemeTokens.colors

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                fetchAdminData()
                refreshing = false
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HeroBannerCard(
                    title = stringResource(R.string.admin_console_title),
                    subtitle = stringResource(R.string.admin_console_subtitle),
                )
            }

            if (!error.isNullOrBlank()) {
                item { ErrorBanner(error) }
            }

            if (loading && dashboard == null) {
                item { ShimmerListPlaceholder(count = 3, cardHeight = 96.dp) }
            } else {
                dashboard?.let { d ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                StatTile(
                                    label = stringResource(R.string.admin_total_users),
                                    value = d.totalUsers.toString(),
                                    icon = Icons.Outlined.Groups,
                                    accentColors = ext.teal,
                                    modifier = Modifier.weight(1f),
                                )
                                StatTile(
                                    label = stringResource(R.string.admin_total_patients),
                                    value = d.totalPatients.toString(),
                                    icon = Icons.Outlined.PeopleOutline,
                                    accentColors = ext.sky,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                StatTile(
                                    label = stringResource(R.string.admin_approved_doctors),
                                    value = d.approvedDoctors.toString(),
                                    icon = Icons.Outlined.MedicalServices,
                                    accentColors = ext.emerald,
                                    modifier = Modifier.weight(1f),
                                )
                                StatTile(
                                    label = stringResource(R.string.admin_pending_count),
                                    value = d.pendingDoctors.toString(),
                                    icon = Icons.Outlined.HourglassEmpty,
                                    accentColors = ext.amber,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                StatTile(
                                    label = stringResource(R.string.admin_total_appts),
                                    value = d.totalAppointments.toString(),
                                    icon = Icons.Outlined.CalendarMonth,
                                    accentColors = ext.teal,
                                    modifier = Modifier.weight(1f),
                                )
                                StatTile(
                                    label = stringResource(R.string.admin_specialties_count),
                                    value = d.activeSpecialties.toString(),
                                    icon = Icons.Outlined.Category,
                                    accentColors = ext.slate,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(2.dp))
                    SectionHeader(
                        title = stringResource(R.string.pending_doctors),
                        icon = Icons.Outlined.Badge,
                    )
                }

                if (pendingDoctors.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Outlined.CheckCircleOutline,
                            message = stringResource(R.string.no_pending_doctors),
                        )
                    }
                } else {
                    items(pendingDoctors, key = { it.id }) { doc ->
                        MediCareCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                AvatarInitials(name = doc.fullName, size = 46.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = doc.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = doc.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Surface(
                                        color = ext.teal.container,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, ext.teal.border),
                                    ) {
                                        Text(
                                            text = if (lang == "ar") doc.specialtyNameAr else doc.specialtyNameEn,
                                            color = ext.teal.content,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.license_prefix, doc.licenseNumber),
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "· ${formatFeeAmount(doc.consultationFee)} ${stringResource(R.string.currency_egp)}",
                                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = stringResource(R.string.approve_doctor),
                                icon = Icons.Outlined.CheckCircleOutline,
                                onClick = {
                                    scope.launch {
                                        repo.safeCall { it.approveDoctor(doc.id) }
                                        fetchAdminData()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
