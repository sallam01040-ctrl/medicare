package com.medicare.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.medicare.android.R
import com.medicare.android.data.model.AppointmentDetailDto
import com.medicare.android.data.model.AppointmentSummaryDto
import com.medicare.android.data.model.CreateTimeOffRequest
import com.medicare.android.data.model.DoctorReviewsResponse
import com.medicare.android.data.model.DoctorScheduleDto
import com.medicare.android.data.model.DoctorTimeOffDto
import com.medicare.android.data.model.MyDoctorProfileDto
import com.medicare.android.data.model.PatientClinicalSummaryDto
import com.medicare.android.data.model.PrescriptionItemDto
import com.medicare.android.data.model.ReasonRequest
import com.medicare.android.data.model.SavePrescriptionRequest
import com.medicare.android.data.model.UpdateDoctorProfileRequest
import com.medicare.android.data.model.UpdateDoctorSchedulesRequest
import com.medicare.android.data.model.UpsertVisitNoteRequest
import com.medicare.android.data.repository.ApiResult
import com.medicare.android.data.repository.MedicareRepository
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.StatusChip
import com.medicare.android.ui.components.formatInstantDisplay
import kotlinx.coroutines.launch

@Composable
fun ApprovalStatusBanner(profile: MyDoctorProfileDto?) {
    if (profile == null || profile.approvalStatus == "APPROVED") return
    val text = if (profile.approvalStatus == "PENDING") {
        stringResource(R.string.pending_approval_banner)
    } else {
        "${stringResource(R.string.rejected_banner)} ${profile.rejectionReason.orEmpty()}"
    }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun DoctorDashboardScreen(
    repo: MedicareRepository,
    lang: String,
    onOpenAppointment: (String) -> Unit,
) {
    var profile by remember { mutableStateOf<MyDoctorProfileDto?>(null) }
    var upcoming by remember { mutableStateOf<List<AppointmentSummaryDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        when (val p = repo.safeCall { it.getMyDoctorProfile() }) {
            is ApiResult.Success -> profile = p.data
            is ApiResult.Error -> error = p.message
        }
        when (val a = repo.safeCall { it.listAppointments(view = "upcoming") }) {
            is ApiResult.Success -> upcoming = a.data.content
            is ApiResult.Error -> {}
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(stringResource(R.string.doctor_dashboard_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            profile?.let { Text(it.fullName, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        item { ErrorBanner(error) }
        item { ApprovalStatusBanner(profile) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(stringResource(R.string.upcoming_appointments), upcoming.size.toString(), Modifier.weight(1f))
                StatCard(stringResource(R.string.nav_reviews), profile?.averageRating?.toString() ?: "0.0", Modifier.weight(1f))
            }
        }
        if (loading) {
            item { CircularProgressIndicator() }
        } else {
            items(upcoming) { appt ->
                AppointmentSummaryCard(appt, lang, isDoctorView = true) { onOpenAppointment(appt.id) }
            }
        }
    }
}

@Composable
fun DoctorAppointmentsScreen(
    repo: MedicareRepository,
    lang: String,
    onOpenAppointment: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var list by remember { mutableStateOf<List<AppointmentSummaryDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            when (val r = repo.safeCall { it.listAppointments(view = "all", status = status) }) {
                is ApiResult.Success -> list = r.data.content
                is ApiResult.Error -> error = r.message
            }
            loading = false
        }
    }

    LaunchedEffect(status) { load() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(null to R.string.all_appointments, "PENDING" to R.string.confirm_appt, "CONFIRMED" to R.string.complete_appt).forEach { (st, _) ->
                FilterChip(
                    selected = status == st,
                    onClick = { status = st },
                    label = { Text(st ?: stringResource(R.string.all_appointments)) },
                )
            }
        }
        ErrorBanner(error)
        if (loading) {
            CircularProgressIndicator()
        } else if (list.isEmpty()) {
            Text(stringResource(R.string.empty_results))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list) { appt ->
                    AppointmentSummaryCard(appt, lang, isDoctorView = true) { onOpenAppointment(appt.id) }
                }
            }
        }
    }
}

@Composable
fun DoctorEncounterScreen(
    repo: MedicareRepository,
    appointmentId: String,
) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<AppointmentDetailDto?>(null) }
    var summary by remember { mutableStateOf<PatientClinicalSummaryDto?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }

    // Visit note state
    var chief by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf("") }
    var exam by remember { mutableStateOf("") }
    var assessment by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf("") }
    var bp by remember { mutableStateOf("") }
    var hr by remember { mutableStateOf("") }
    var temp by remember { mutableStateOf("") }

    // Prescription builder state
    var rxNotes by remember { mutableStateOf("") }
    var medName by remember { mutableStateOf("") }
    var medDosage by remember { mutableStateOf("") }
    var medFreq by remember { mutableStateOf("") }
    var medDays by remember { mutableStateOf("7") }

    fun load() {
        scope.launch {
            when (val r = repo.safeCall { it.getAppointmentDetail(appointmentId) }) {
                is ApiResult.Success -> {
                    detail = r.data
                    val vn = r.data.visitNote
                    if (vn != null) {
                        chief = vn.chiefComplaint
                        diagnosis = vn.diagnosis.orEmpty()
                        exam = vn.examination.orEmpty()
                        assessment = vn.assessment
                        plan = vn.plan
                        bp = vn.vitalsBp.orEmpty()
                        hr = vn.vitalsHeartRate?.toString().orEmpty()
                        temp = vn.vitalsTemperatureC?.toString().orEmpty()
                    } else {
                        chief = r.data.reason
                    }
                }
                is ApiResult.Error -> error = r.message
            }
        }
    }

    LaunchedEffect(appointmentId) { load() }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text(stringResource(R.string.reject_appt)) },
            text = {
                OutlinedTextField(value = rejectReason, onValueChange = { rejectReason = it }, label = { Text("Reason") })
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        when (val r = repo.safeCall { it.rejectAppointment(appointmentId, ReasonRequest(rejectReason)) }) {
                            is ApiResult.Success -> { showRejectDialog = false; load() }
                            is ApiResult.Error -> { error = r.message; showRejectDialog = false }
                        }
                    }
                }) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ErrorBanner(error)
        if (msg != null) Text(msg!!, color = MaterialTheme.colorScheme.primary)

        detail?.let { d ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.patientName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusChip(d.status)
                    }
                    Text(d.reason)
                    Text(formatInstantDisplay(d.startAt, d.doctorTimeZone), style = MaterialTheme.typography.labelSmall)
                    if (!d.symptoms.isNullOrBlank()) Text("${stringResource(R.string.symptoms)}: ${d.symptoms}")
                }
            }

            if (d.status == "PENDING") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            when (val r = repo.safeCall { it.confirmAppointment(appointmentId) }) {
                                is ApiResult.Success -> load()
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.confirm_appt)) }
                    OutlinedButton(onClick = { showRejectDialog = true }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.reject_appt))
                    }
                }
            }

            if (d.status == "CONFIRMED") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            when (val r = repo.safeCall { it.completeAppointment(appointmentId) }) {
                                is ApiResult.Success -> load()
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.complete_appt)) }
                    OutlinedButton(onClick = {
                        scope.launch {
                            when (val r = repo.safeCall { it.noShowAppointment(appointmentId) }) {
                                is ApiResult.Success -> load()
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.no_show_appt)) }
                }
            }

            OutlinedButton(onClick = {
                scope.launch {
                    when (val r = repo.safeCall { it.getClinicalSummary(d.patientId) }) {
                        is ApiResult.Success -> summary = r.data
                        is ApiResult.Error -> error = r.message
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.patient_summary)) }

            summary?.let { s ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.tab_allergies), fontWeight = FontWeight.Bold)
                        s.allergies.forEach { Text("• ${it.substance} (${it.severity})") }
                        Text(stringResource(R.string.tab_conditions), fontWeight = FontWeight.Bold)
                        s.conditions.forEach { Text("• ${it.name} (${it.status})") }
                        Text(stringResource(R.string.tab_medications), fontWeight = FontWeight.Bold)
                        s.medications.forEach { Text("• ${it.name} ${it.dosage}") }
                    }
                }
            }

            if (d.status == "CONFIRMED" || d.status == "COMPLETED") {
                Text(stringResource(R.string.visit_note), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = chief, onValueChange = { chief = it }, label = { Text(stringResource(R.string.chief_complaint)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = diagnosis, onValueChange = { diagnosis = it }, label = { Text(stringResource(R.string.diagnosis)) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = bp, onValueChange = { bp = it }, label = { Text(stringResource(R.string.vitals_bp)) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hr, onValueChange = { hr = it }, label = { Text(stringResource(R.string.vitals_hr)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = temp, onValueChange = { temp = it }, label = { Text(stringResource(R.string.vitals_temp)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = exam, onValueChange = { exam = it }, label = { Text(stringResource(R.string.examination)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = assessment, onValueChange = { assessment = it }, label = { Text(stringResource(R.string.assessment)) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = plan, onValueChange = { plan = it }, label = { Text(stringResource(R.string.plan)) }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    scope.launch {
                        error = null; msg = null
                        when (val r = repo.safeCall {
                            it.upsertVisitNote(
                                appointmentId,
                                UpsertVisitNoteRequest(
                                    chiefComplaint = chief.trim(),
                                    diagnosis = diagnosis.trim().ifBlank { null },
                                    examination = exam.trim().ifBlank { null },
                                    assessment = assessment.trim(),
                                    plan = plan.trim(),
                                    vitalsBp = bp.trim().ifBlank { null },
                                    vitalsHeartRate = hr.toIntOrNull(),
                                    vitalsTemperatureC = temp.toDoubleOrNull(),
                                )
                            )
                        }) {
                            is ApiResult.Success -> { msg = "Saved visit note"; load() }
                            is ApiResult.Error -> error = r.message
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_save)) }

                Text(stringResource(R.string.issue_prescription), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = medName, onValueChange = { medName = it }, label = { Text(stringResource(R.string.medication_name)) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = medDosage, onValueChange = { medDosage = it }, label = { Text(stringResource(R.string.dosage)) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = medFreq, onValueChange = { medFreq = it }, label = { Text(stringResource(R.string.frequency)) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = medDays, onValueChange = { medDays = it }, label = { Text(stringResource(R.string.duration_days)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = rxNotes, onValueChange = { rxNotes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    scope.launch {
                        error = null; msg = null
                        when (val r = repo.safeCall {
                            it.createPrescription(
                                appointmentId,
                                SavePrescriptionRequest(
                                    notes = rxNotes.trim().ifBlank { null },
                                    items = listOf(
                                        PrescriptionItemDto(
                                            medicationName = medName.trim(),
                                            dosage = medDosage.trim(),
                                            frequency = medFreq.trim(),
                                            route = "ORAL",
                                            durationDays = medDays.toIntOrNull(),
                                        )
                                    )
                                )
                            )
                        }) {
                            is ApiResult.Success -> {
                                medName = ""; medDosage = ""; medFreq = ""; rxNotes = ""
                                msg = "Prescription issued"
                                load()
                            }
                            is ApiResult.Error -> error = r.message
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.issue_prescription)) }
            }

            d.prescriptions.forEach { rx ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusChip(rx.status)
                            if (rx.status == "ACTIVE") {
                                TextButton(onClick = {
                                    scope.launch { repo.safeCall { it.cancelPrescription(rx.id) }; load() }
                                }) { Text(stringResource(R.string.cancel_prescription)) }
                            }
                        }
                        rx.items.forEach { Text("• ${it.medicationName} — ${it.dosage} (${it.frequency})") }
                    }
                }
            }
        }
    }
}

@Composable
fun DoctorScheduleScreen(repo: MedicareRepository) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<MyDoctorProfileDto?>(null) }
    var blocks by remember { mutableStateOf<List<DoctorScheduleDto>>(emptyList()) }
    var timeOffs by remember { mutableStateOf<List<DoctorTimeOffDto>>(emptyList()) }
    var dayStr by remember { mutableStateOf("1") }
    var startStr by remember { mutableStateOf("09:00") }
    var endStr by remember { mutableStateOf("17:00") }
    var offStart by remember { mutableStateOf("") }
    var offEnd by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            when (val p = repo.safeCall { it.getMyDoctorProfile() }) {
                is ApiResult.Success -> profile = p.data
                is ApiResult.Error -> error = p.message
            }
            when (val s = repo.safeCall { it.getMySchedules() }) {
                is ApiResult.Success -> blocks = s.data
                is ApiResult.Error -> {}
            }
            when (val t = repo.safeCall { it.getMyTimeOff() }) {
                is ApiResult.Success -> timeOffs = t.data
                is ApiResult.Error -> {}
            }
        }
    }

    LaunchedEffect(Unit) { load() }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.nav_schedule), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        ErrorBanner(error)
        if (msg != null) Text(msg!!, color = MaterialTheme.colorScheme.primary)
        ApprovalStatusBanner(profile)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = dayStr, onValueChange = { dayStr = it }, label = { Text("Day 1-7") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            OutlinedTextField(value = startStr, onValueChange = { startStr = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = endStr, onValueChange = { endStr = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val dow = (dayStr.toIntOrNull() ?: 1).coerceIn(1, 7)
                blocks = blocks + DoctorScheduleDto(dayOfWeek = dow, startTime = startStr, endTime = endStr)
            }) { Text(stringResource(R.string.add_schedule_block)) }
            Button(onClick = {
                scope.launch {
                    error = null; msg = null
                    when (val r = repo.safeCall { it.replaceMySchedules(UpdateDoctorSchedulesRequest(blocks)) }) {
                        is ApiResult.Success -> { blocks = r.data; msg = "Schedule saved" }
                        is ApiResult.Error -> error = r.message
                    }
                }
            }) { Text(stringResource(R.string.save_schedule)) }
        }

        blocks.forEachIndexed { idx, b ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Day ${b.dayOfWeek}: ${b.startTime} – ${b.endTime}", modifier = Modifier.weight(1f))
                    IconButton(onClick = { blocks = blocks.filterIndexed { i, _ -> i != idx } }) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                    }
                }
            }
        }

        Text(stringResource(R.string.time_off_blocks), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = offStart, onValueChange = { offStart = it }, label = { Text("Start ISO (2026-12-20T09:00:00Z)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = offEnd, onValueChange = { offEnd = it }, label = { Text("End ISO (2026-12-20T17:00:00Z)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            scope.launch {
                when (val r = repo.safeCall { it.createTimeOff(CreateTimeOffRequest(offStart.trim(), offEnd.trim())) }) {
                    is ApiResult.Success -> { offStart = ""; offEnd = ""; load() }
                    is ApiResult.Error -> error = r.message
                }
            }
        }) { Text(stringResource(R.string.add_time_off)) }

        timeOffs.forEach { t ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${formatInstantDisplay(t.startAt)} – ${formatInstantDisplay(t.endAt)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { scope.launch { repo.safeCall { it.deleteTimeOff(t.id) }; load() } }) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
fun DoctorProfileReviewsScreen(repo: MedicareRepository) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<MyDoctorProfileDto?>(null) }
    var reviews by remember { mutableStateOf<DoctorReviewsResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        when (val p = repo.safeCall { it.getMyDoctorProfile() }) {
            is ApiResult.Success -> {
                profile = p.data
                if (p.data.approvalStatus == "APPROVED") {
                    when (val r = repo.safeCall { it.getDoctorReviews(p.data.id) }) {
                        is ApiResult.Success -> reviews = r.data
                        is ApiResult.Error -> {}
                    }
                }
            }
            is ApiResult.Error -> error = p.message
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ErrorBanner(error)
        if (savedMsg != null) Text(savedMsg!!, color = MaterialTheme.colorScheme.primary)
        profile?.let { p ->
            var fee by remember(p) { mutableStateOf(p.consultationFee.toString()) }
            var clinic by remember(p) { mutableStateOf(p.clinicName.orEmpty()) }
            var address by remember(p) { mutableStateOf(p.clinicAddress.orEmpty()) }
            var bio by remember(p) { mutableStateOf(p.bio.orEmpty()) }
            var slotMins by remember(p) { mutableStateOf(p.slotDurationMinutes.toString()) }

            OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text(stringResource(R.string.consultation_fee)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = slotMins, onValueChange = { slotMins = it }, label = { Text("Slot Minutes") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = clinic, onValueChange = { clinic = it }, label = { Text(stringResource(R.string.clinic_name)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(stringResource(R.string.clinic_address)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text(stringResource(R.string.bio)) }, modifier = Modifier.fillMaxWidth())

            Button(onClick = {
                scope.launch {
                    when (val r = repo.safeCall {
                        it.updateMyDoctorProfile(
                            UpdateDoctorProfileRequest(
                                fullName = p.fullName,
                                phone = p.phone,
                                preferredLanguage = p.preferredLanguage,
                                bio = bio.trim().ifBlank { null },
                                yearsOfExperience = p.yearsOfExperience,
                                consultationFee = fee.toDoubleOrNull() ?: p.consultationFee,
                                clinicName = clinic.trim().ifBlank { null },
                                clinicAddress = address.trim().ifBlank { null },
                                timeZone = p.timeZone,
                                slotDurationMinutes = slotMins.toIntOrNull() ?: p.slotDurationMinutes,
                            )
                        )
                    }) {
                        is ApiResult.Success -> { profile = r.data; savedMsg = "Profile saved" }
                        is ApiResult.Error -> error = r.message
                    }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_save)) }
        }

        Text("${stringResource(R.string.nav_reviews)} (${reviews?.totalReviews ?: 0})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        reviews?.reviews?.content?.forEach { rev ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rev.patientDisplayName, fontWeight = FontWeight.SemiBold)
                        Text("${rev.rating} / 5 ★")
                    }
                    if (!rev.comment.isNullOrBlank()) Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
