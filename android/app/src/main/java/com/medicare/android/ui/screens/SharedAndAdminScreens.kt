package com.medicare.android.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.formatInstantDisplay
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
fun NotificationsScreen(
    sessionVm: SessionViewModel,
    onOpenAppointment: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<NotificationDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            when (val r = sessionVm.repository.safeCall { it.listNotifications() }) {
                is ApiResult.Success -> list = r.data.content
                is ApiResult.Error -> error = r.message
            }
            loading = false
            sessionVm.refreshUnreadCount()
        }
    }

    LaunchedEffect(Unit) { load() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nav_notifications), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = {
                scope.launch {
                    sessionVm.repository.safeCall { it.markAllNotificationsRead() }
                    load()
                }
            }) { Text(stringResource(R.string.mark_all_read)) }
        }
        ErrorBanner(error)
        if (loading) {
            CircularProgressIndicator()
        } else if (list.isEmpty()) {
            Text(stringResource(R.string.empty_results))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { n ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            scope.launch {
                                if (!n.read) sessionVm.repository.safeCall { it.markNotificationRead(n.id) }
                                sessionVm.refreshUnreadCount()
                                if (!n.appointmentId.isNullOrBlank()) {
                                    onOpenAppointment(n.appointmentId)
                                } else {
                                    load()
                                }
                            }
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold)
                            Text(n.body, style = MaterialTheme.typography.bodySmall)
                            Text(formatInstantDisplay(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    var baseUrlDraft by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }
    var photoKey by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }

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
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ErrorBanner(error)
        if (msg != null) Text(msg!!, color = MaterialTheme.colorScheme.primary)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AuthenticatedAvatar(sessionVm.repository, user.id, user.hasPhoto, refreshKey = photoKey, size = 56.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text(stringResource(R.string.action_upload_photo)) }
                if (user.hasPhoto) {
                    OutlinedButton(onClick = {
                        scope.launch {
                            when (val r = sessionVm.repository.safeCall { it.deletePhoto() }) {
                                is ApiResult.Success -> { sessionVm.updateUserSnapshot(r.data); photoKey++ }
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }) { Text(stringResource(R.string.action_remove_photo)) }
                }
            }
        }

        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(stringResource(R.string.full_name)) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(stringResource(R.string.phone)) }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                error = null; msg = null
                when (val r = sessionVm.repository.safeCall {
                    it.updateMe(UpdateProfileRequest(fullName.trim(), phone.trim().ifBlank { null }, currentLang))
                }) {
                    is ApiResult.Success -> { sessionVm.updateUserSnapshot(r.data); msg = "Saved" }
                    is ApiResult.Error -> error = r.message
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_save)) }

        Text(stringResource(R.string.language_label), fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = currentLang == "en", onClick = { sessionVm.setLanguage("en") }, label = { Text(stringResource(R.string.language_en)) })
            FilterChip(selected = currentLang == "ar", onClick = { sessionVm.setLanguage("ar") }, label = { Text(stringResource(R.string.language_ar)) })
        }

        Text(stringResource(R.string.theme_label), fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = currentTheme == ThemeMode.SYSTEM, onClick = { sessionVm.setThemeMode(ThemeMode.SYSTEM) }, label = { Text(stringResource(R.string.theme_system)) })
            FilterChip(selected = currentTheme == ThemeMode.LIGHT, onClick = { sessionVm.setThemeMode(ThemeMode.LIGHT) }, label = { Text(stringResource(R.string.theme_light)) })
            FilterChip(selected = currentTheme == ThemeMode.DARK, onClick = { sessionVm.setThemeMode(ThemeMode.DARK) }, label = { Text(stringResource(R.string.theme_dark)) })
        }

        Text(stringResource(R.string.change_password), fontWeight = FontWeight.SemiBold)
        OutlinedTextField(value = currentPw, onValueChange = { currentPw = it }, label = { Text(stringResource(R.string.current_password)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newPw, onValueChange = { newPw = it }, label = { Text(stringResource(R.string.new_password)) }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                error = null; msg = null
                when (val r = sessionVm.repository.safeCall { it.changePassword(ChangePasswordRequest(currentPw, newPw)) }) {
                    is ApiResult.Success -> { currentPw = ""; newPw = ""; msg = "Password updated" }
                    is ApiResult.Error -> error = r.message
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.change_password)) }

        OutlinedTextField(value = baseUrlDraft, onValueChange = { baseUrlDraft = it }, label = { Text(stringResource(R.string.server_url)) }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { sessionVm.updateBaseUrl(baseUrlDraft); msg = "Server URL updated" }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_save))
        }

        OutlinedButton(onClick = { sessionVm.signOut() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_sign_out), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun AdminOverviewScreen(repo: MedicareRepository, lang: String) {
    val scope = rememberCoroutineScope()
    var dashboard by remember { mutableStateOf<DashboardResponse?>(null) }
    var pendingDoctors by remember { mutableStateOf<List<AdminDoctorDto>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            when (val d = repo.safeCall { it.getAdminDashboard() }) {
                is ApiResult.Success -> dashboard = d.data
                is ApiResult.Error -> error = d.message
            }
            when (val docs = repo.safeCall { it.getAdminDoctors("PENDING") }) {
                is ApiResult.Success -> pendingDoctors = docs.data.content
                is ApiResult.Error -> {}
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text(stringResource(R.string.nav_admin), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item { ErrorBanner(error) }
        dashboard?.let { d ->
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Users", d.totalUsers.toString(), Modifier.weight(1f))
                    StatCard("Doctors", d.approvedDoctors.toString(), Modifier.weight(1f))
                    StatCard("Appts", d.totalAppointments.toString(), Modifier.weight(1f))
                }
            }
        }
        item { Text(stringResource(R.string.pending_doctors), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (pendingDoctors.isEmpty()) {
            item { Text(stringResource(R.string.empty_results)) }
        } else {
            items(pendingDoctors) { doc ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.fullName, fontWeight = FontWeight.SemiBold)
                            Text(if (lang == "ar") doc.specialtyNameAr else doc.specialtyNameEn, style = MaterialTheme.typography.bodySmall)
                            Text(doc.licenseNumber, style = MaterialTheme.typography.labelSmall)
                        }
                        Button(onClick = {
                            scope.launch {
                                repo.safeCall { it.approveDoctor(doc.id) }
                                load()
                            }
                        }) { Text(stringResource(R.string.approve_doctor)) }
                    }
                }
            }
        }
    }
}
