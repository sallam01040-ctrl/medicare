package com.medicare.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.medicare.android.R
import com.medicare.android.data.local.ThemeMode
import com.medicare.android.data.model.ForgotPasswordRequest
import com.medicare.android.data.model.LoginRequest
import com.medicare.android.data.model.RegisterDoctorRequest
import com.medicare.android.data.model.RegisterPatientRequest
import com.medicare.android.data.model.ResetPasswordRequest
import com.medicare.android.data.model.SpecialtyDto
import com.medicare.android.data.repository.ApiResult
import com.medicare.android.ui.SessionViewModel
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.MediCareBrandBadge
import com.medicare.android.ui.components.MediCareBrandLockup
import com.medicare.android.ui.components.MediCareCard
import com.medicare.android.ui.components.PrimaryButton
import com.medicare.android.ui.components.SecondaryOutlinedButton
import com.medicare.android.ui.components.SuccessBanner
import com.medicare.android.ui.theme.MediCareThemeTokens
import kotlinx.coroutines.launch

private enum class AuthMode { LOGIN, REGISTER_PATIENT, REGISTER_DOCTOR, FORGOT, RESET }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthRootScreen(
    sessionVm: SessionViewModel,
    currentLang: String,
    currentBaseUrl: String,
    currentTheme: ThemeMode = ThemeMode.SYSTEM,
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var showServerDialog by remember { mutableStateOf(false) }
    var serverUrlDraft by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    // Doctor registration fields
    var specialties by remember { mutableStateOf<List<SpecialtyDto>>(emptyList()) }
    var selectedSpecialty by remember { mutableStateOf<SpecialtyDto?>(null) }
    var specMenuExpanded by remember { mutableStateOf(false) }
    var licenseNumber by remember { mutableStateOf("") }
    var yearsExp by remember { mutableStateOf("5") }
    var fee by remember { mutableStateOf("500") }
    var clinicName by remember { mutableStateOf("") }
    var clinicAddress by remember { mutableStateOf("") }

    // Reset fields
    var resetCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    val selectSpecErr = stringResource(R.string.select_specialty_error)
    val sentInfoStr = stringResource(R.string.reset_sent_info)
    val resetSuccessStr = stringResource(R.string.reset_success)
    val serverSavedStr = stringResource(R.string.server_url_saved_msg)

    LaunchedEffect(mode) {
        if (mode == AuthMode.REGISTER_DOCTOR && specialties.isEmpty()) {
            when (val res = sessionVm.repository.safeCall { it.getSpecialties() }) {
                is ApiResult.Success -> {
                    specialties = res.data
                    selectedSpecialty = res.data.firstOrNull()
                }
                is ApiResult.Error -> error = res.message
            }
        }
    }

    if (showServerDialog) {
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.server_url),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.server_url_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = serverUrlDraft,
                        onValueChange = { serverUrlDraft = it },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        sessionVm.updateBaseUrl(serverUrlDraft)
                        infoMsg = serverSavedStr
                        showServerDialog = false
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val themeIcon = when (currentTheme) {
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
                    ),
                    navigationIcon = {
                        if (mode != AuthMode.LOGIN) {
                            IconButton(
                                onClick = {
                                    error = null
                                    mode = AuthMode.LOGIN
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                )
                            }
                        }
                    },
                    title = {
                        MediCareBrandLockup(showTagline = false, badgeSize = 32.dp)
                    },
                    actions = {
                        Surface(
                            onClick = {
                                sessionVm.setLanguage(if (currentLang == "ar") "en" else "ar")
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MediCareThemeTokens.colors.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = stringResource(R.string.language_label),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (currentLang == "ar") "English" else "العربية",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val next = when (currentTheme) {
                                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.SYSTEM
                                }
                                sessionVm.setThemeMode(next)
                            },
                        ) {
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = stringResource(R.string.theme_label),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(onClick = { showServerDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.SettingsEthernet,
                                contentDescription = stringResource(R.string.server_url),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Brand Hero Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MediCareBrandBadge(size = 48.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            ErrorBanner(error)
            SuccessBanner(infoMsg)

            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                },
                label = "authModeContent",
            ) { activeMode ->
                MediCareCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = when (activeMode) {
                                    AuthMode.LOGIN -> stringResource(R.string.sign_in_title)
                                    AuthMode.REGISTER_PATIENT -> stringResource(R.string.register_patient)
                                    AuthMode.REGISTER_DOCTOR -> stringResource(R.string.register_doctor)
                                    AuthMode.FORGOT -> stringResource(R.string.forgot_password)
                                    AuthMode.RESET -> stringResource(R.string.reset_password)
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when (activeMode) {
                                    AuthMode.LOGIN -> stringResource(R.string.sign_in_subtitle)
                                    AuthMode.REGISTER_PATIENT -> stringResource(R.string.register_patient_subtitle)
                                    AuthMode.REGISTER_DOCTOR -> stringResource(R.string.register_doctor_subtitle)
                                    AuthMode.FORGOT -> stringResource(R.string.forgot_password_subtitle)
                                    AuthMode.RESET -> stringResource(R.string.reset_password_subtitle)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (activeMode == AuthMode.REGISTER_PATIENT || activeMode == AuthMode.REGISTER_DOCTOR) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text(stringResource(R.string.full_name)) },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (activeMode != AuthMode.RESET) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text(stringResource(R.string.email)) },
                                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (activeMode == AuthMode.REGISTER_PATIENT || activeMode == AuthMode.REGISTER_DOCTOR) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(stringResource(R.string.phone)) },
                                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (activeMode == AuthMode.LOGIN || activeMode == AuthMode.REGISTER_PATIENT || activeMode == AuthMode.REGISTER_DOCTOR) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(R.string.password)) },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                imageVector = if (passwordVisible) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = if (passwordVisible) {
                                                    stringResource(R.string.hide_password)
                                                } else {
                                                    stringResource(R.string.show_password)
                                                },
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (activeMode != AuthMode.LOGIN) {
                                    Text(
                                        text = stringResource(R.string.password_hint),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (activeMode == AuthMode.LOGIN) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = {
                                        error = null
                                        infoMsg = null
                                        mode = AuthMode.FORGOT
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.forgot_password),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        if (activeMode == AuthMode.REGISTER_DOCTOR) {
                            ExposedDropdownMenuBox(
                                expanded = specMenuExpanded,
                                onExpandedChange = { specMenuExpanded = it },
                            ) {
                                val label = selectedSpecialty?.let {
                                    if (currentLang == "ar") it.nameAr else it.nameEn
                                } ?: ""
                                OutlinedTextField(
                                    value = label,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.specialty)) },
                                    leadingIcon = { Icon(Icons.Outlined.MedicalServices, contentDescription = null) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = specMenuExpanded) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                                )
                                ExposedDropdownMenu(
                                    expanded = specMenuExpanded,
                                    onDismissRequest = { specMenuExpanded = false },
                                ) {
                                    specialties.forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text(if (currentLang == "ar") s.nameAr else s.nameEn) },
                                            onClick = {
                                                selectedSpecialty = s
                                                specMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = licenseNumber,
                                onValueChange = { licenseNumber = it },
                                label = { Text(stringResource(R.string.license_number)) },
                                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = yearsExp,
                                    onValueChange = { yearsExp = it },
                                    label = { Text(stringResource(R.string.years_experience)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = fee,
                                    onValueChange = { fee = it },
                                    label = { Text(stringResource(R.string.consultation_fee)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = clinicName,
                                onValueChange = { clinicName = it },
                                label = { Text(stringResource(R.string.clinic_name)) },
                                leadingIcon = { Icon(Icons.Outlined.LocalHospital, contentDescription = null) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = clinicAddress,
                                onValueChange = { clinicAddress = it },
                                label = { Text(stringResource(R.string.clinic_address)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (activeMode == AuthMode.RESET) {
                            OutlinedTextField(
                                value = resetCode,
                                onValueChange = { resetCode = it },
                                label = { Text(stringResource(R.string.reset_code)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text(stringResource(R.string.new_password)) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) {
                                                Icons.Outlined.VisibilityOff
                                            } else {
                                                Icons.Outlined.Visibility
                                            },
                                            contentDescription = null,
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        PrimaryButton(
                            text = when (activeMode) {
                                AuthMode.LOGIN -> stringResource(R.string.sign_in)
                                AuthMode.REGISTER_PATIENT -> stringResource(R.string.register_patient)
                                AuthMode.REGISTER_DOCTOR -> stringResource(R.string.register_doctor)
                                AuthMode.FORGOT -> stringResource(R.string.send_reset_code)
                                AuthMode.RESET -> stringResource(R.string.reset_password)
                            },
                            loading = loading,
                            onClick = {
                                error = null
                                infoMsg = null
                                loading = true
                                scope.launch {
                                    when (activeMode) {
                                        AuthMode.LOGIN -> {
                                            when (val r = sessionVm.repository.safeCall {
                                                it.login(LoginRequest(email.trim(), password))
                                            }) {
                                                is ApiResult.Success -> sessionVm.onAuthSuccess(r.data)
                                                is ApiResult.Error -> error = r.message
                                            }
                                        }
                                        AuthMode.REGISTER_PATIENT -> {
                                            when (val r = sessionVm.repository.safeCall {
                                                it.registerPatient(
                                                    RegisterPatientRequest(
                                                        email = email.trim(),
                                                        password = password,
                                                        fullName = fullName.trim(),
                                                        phone = phone.trim().ifBlank { null },
                                                        preferredLanguage = currentLang,
                                                    )
                                                )
                                            }) {
                                                is ApiResult.Success -> sessionVm.onAuthSuccess(r.data)
                                                is ApiResult.Error -> error = r.message
                                            }
                                        }
                                        AuthMode.REGISTER_DOCTOR -> {
                                            val specId = selectedSpecialty?.id
                                            if (specId == null) {
                                                error = selectSpecErr
                                            } else {
                                                when (val r = sessionVm.repository.safeCall {
                                                    it.registerDoctor(
                                                        RegisterDoctorRequest(
                                                            email = email.trim(),
                                                            password = password,
                                                            fullName = fullName.trim(),
                                                            phone = phone.trim().ifBlank { null },
                                                            preferredLanguage = currentLang,
                                                            specialtyId = specId,
                                                            licenseNumber = licenseNumber.trim(),
                                                            yearsOfExperience = yearsExp.toIntOrNull() ?: 0,
                                                            consultationFee = fee.toDoubleOrNull() ?: 0.0,
                                                            clinicName = clinicName.trim().ifBlank { null },
                                                            clinicAddress = clinicAddress.trim().ifBlank { null },
                                                        )
                                                    )
                                                }) {
                                                    is ApiResult.Success -> sessionVm.onAuthSuccess(r.data)
                                                    is ApiResult.Error -> error = r.message
                                                }
                                            }
                                        }
                                        AuthMode.FORGOT -> {
                                            when (val r = sessionVm.repository.safeCall {
                                                it.forgotPassword(ForgotPasswordRequest(email.trim()))
                                            }) {
                                                is ApiResult.Success -> {
                                                    infoMsg = r.data.message.ifBlank { sentInfoStr }
                                                    mode = AuthMode.RESET
                                                }
                                                is ApiResult.Error -> error = r.message
                                            }
                                        }
                                        AuthMode.RESET -> {
                                            when (val r = sessionVm.repository.safeCall {
                                                it.resetPassword(ResetPasswordRequest(resetCode.trim(), newPassword))
                                            }) {
                                                is ApiResult.Success -> {
                                                    infoMsg = resetSuccessStr
                                                    mode = AuthMode.LOGIN
                                                }
                                                is ApiResult.Error -> error = r.message
                                            }
                                        }
                                    }
                                    loading = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (activeMode == AuthMode.FORGOT) {
                            TextButton(
                                onClick = {
                                    error = null
                                    mode = AuthMode.RESET
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text(stringResource(R.string.have_reset_code))
                            }
                        }
                    }
                }
            }

            if (mode == AuthMode.LOGIN) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.new_to_medicare),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SecondaryOutlinedButton(
                        text = stringResource(R.string.register_patient),
                        icon = Icons.Outlined.PersonAdd,
                        onClick = {
                            error = null
                            infoMsg = null
                            mode = AuthMode.REGISTER_PATIENT
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SecondaryOutlinedButton(
                        text = stringResource(R.string.register_doctor),
                        icon = Icons.Outlined.MedicalServices,
                        onClick = {
                            error = null
                            infoMsg = null
                            mode = AuthMode.REGISTER_DOCTOR
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                SecondaryOutlinedButton(
                    text = stringResource(R.string.back_to_sign_in),
                    onClick = {
                        error = null
                        mode = AuthMode.LOGIN
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
