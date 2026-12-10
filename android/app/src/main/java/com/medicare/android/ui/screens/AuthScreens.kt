package com.medicare.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.medicare.android.R
import com.medicare.android.data.model.ForgotPasswordRequest
import com.medicare.android.data.model.LoginRequest
import com.medicare.android.data.model.RegisterDoctorRequest
import com.medicare.android.data.model.RegisterPatientRequest
import com.medicare.android.data.model.ResetPasswordRequest
import com.medicare.android.data.model.SpecialtyDto
import com.medicare.android.data.repository.ApiResult
import com.medicare.android.ui.SessionViewModel
import com.medicare.android.ui.components.ErrorBanner
import kotlinx.coroutines.launch

private enum class AuthMode { LOGIN, REGISTER_PATIENT, REGISTER_DOCTOR, FORGOT, RESET }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthRootScreen(
    sessionVm: SessionViewModel,
    currentLang: String,
    currentBaseUrl: String,
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var showServerDialog by remember { mutableStateOf(false) }
    var serverUrlDraft by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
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
            title = { Text(stringResource(R.string.server_url)) },
            text = {
                OutlinedTextField(
                    value = serverUrlDraft,
                    onValueChange = { serverUrlDraft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    sessionVm.updateBaseUrl(serverUrlDraft)
                    showServerDialog = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        sessionVm.setLanguage(if (currentLang == "ar") "en" else "ar")
                    }) {
                        Icon(Icons.Default.Language, contentDescription = stringResource(R.string.language_label))
                    }
                    IconButton(onClick = { showServerDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.server_url))
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = when (mode) {
                    AuthMode.LOGIN -> stringResource(R.string.sign_in)
                    AuthMode.REGISTER_PATIENT -> stringResource(R.string.register_patient)
                    AuthMode.REGISTER_DOCTOR -> stringResource(R.string.register_doctor)
                    AuthMode.FORGOT -> stringResource(R.string.forgot_password)
                    AuthMode.RESET -> stringResource(R.string.reset_password)
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            ErrorBanner(error)
            if (infoMsg != null) {
                Text(
                    text = infoMsg!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (mode == AuthMode.REGISTER_PATIENT || mode == AuthMode.REGISTER_DOCTOR) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(stringResource(R.string.full_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (mode != AuthMode.RESET) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.email)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (mode == AuthMode.REGISTER_PATIENT || mode == AuthMode.REGISTER_DOCTOR) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.phone)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (mode == AuthMode.LOGIN || mode == AuthMode.REGISTER_PATIENT || mode == AuthMode.REGISTER_DOCTOR) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (mode == AuthMode.REGISTER_DOCTOR) {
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
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = specMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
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
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearsExp,
                        onValueChange = { yearsExp = it },
                        label = { Text(stringResource(R.string.years_experience)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fee,
                        onValueChange = { fee = it },
                        label = { Text(stringResource(R.string.consultation_fee)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = clinicName,
                    onValueChange = { clinicName = it },
                    label = { Text(stringResource(R.string.clinic_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = clinicAddress,
                    onValueChange = { clinicAddress = it },
                    label = { Text(stringResource(R.string.clinic_address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (mode == AuthMode.RESET) {
                OutlinedTextField(
                    value = resetCode,
                    onValueChange = { resetCode = it },
                    label = { Text(stringResource(R.string.reset_code)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(stringResource(R.string.new_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            val sentInfoStr = stringResource(R.string.reset_sent_info)
            val resetSuccessStr = stringResource(R.string.reset_success)

            Button(
                enabled = !loading,
                onClick = {
                    error = null
                    infoMsg = null
                    loading = true
                    scope.launch {
                        when (mode) {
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
                                    error = "Select a specialty"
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
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(
                    when (mode) {
                        AuthMode.LOGIN -> stringResource(R.string.sign_in)
                        AuthMode.REGISTER_PATIENT -> stringResource(R.string.register_patient)
                        AuthMode.REGISTER_DOCTOR -> stringResource(R.string.register_doctor)
                        AuthMode.FORGOT -> stringResource(R.string.send_reset_code)
                        AuthMode.RESET -> stringResource(R.string.reset_password)
                    }
                )
            }

            Spacer(Modifier.height(4.dp))

            if (mode == AuthMode.LOGIN) {
                TextButton(onClick = { error = null; mode = AuthMode.FORGOT }) {
                    Text(stringResource(R.string.forgot_password))
                }
                OutlinedButton(
                    onClick = { error = null; mode = AuthMode.REGISTER_PATIENT },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.register_patient)) }
                OutlinedButton(
                    onClick = { error = null; mode = AuthMode.REGISTER_DOCTOR },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.register_doctor)) }
            } else {
                TextButton(onClick = { error = null; mode = AuthMode.LOGIN }) {
                    Text(stringResource(R.string.sign_in))
                }
            }
        }
    }
}
