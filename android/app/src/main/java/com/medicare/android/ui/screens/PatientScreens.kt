package com.medicare.android.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.medicare.android.R
import com.medicare.android.data.model.AppointmentDetailDto
import com.medicare.android.data.model.AppointmentSummaryDto
import com.medicare.android.data.model.AvailableSlotDto
import com.medicare.android.data.model.BookAppointmentRequest
import com.medicare.android.data.model.CreateReviewRequest
import com.medicare.android.data.model.DoctorReviewsResponse
import com.medicare.android.data.model.DoctorSummaryDto
import com.medicare.android.data.model.MedicalConditionDto
import com.medicare.android.data.model.MedicalConditionRequest
import com.medicare.android.data.model.PatientAllergyDto
import com.medicare.android.data.model.PatientAllergyRequest
import com.medicare.android.data.model.PatientMedicationDto
import com.medicare.android.data.model.PatientMedicationRequest
import com.medicare.android.data.model.PatientProfileDto
import com.medicare.android.data.model.PrescriptionDto
import com.medicare.android.data.model.PublicDoctorDetailDto
import com.medicare.android.data.model.ReasonRequest
import com.medicare.android.data.model.RescheduleAppointmentRequest
import com.medicare.android.data.model.SpecialtyDto
import com.medicare.android.data.model.UpdatePatientProfileRequest
import com.medicare.android.data.model.UserDto
import com.medicare.android.data.model.VisitNoteDto
import com.medicare.android.data.repository.ApiResult
import com.medicare.android.data.repository.MedicareRepository
import com.medicare.android.ui.components.AuthenticatedAvatar
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.StarSelector
import com.medicare.android.ui.components.StatusChip
import com.medicare.android.ui.components.formatInstantDisplay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun PatientHomeScreen(
    repo: MedicareRepository,
    user: UserDto,
    lang: String,
    onOpenAppointment: (String) -> Unit,
    onFindDoctors: () -> Unit,
) {
    var upcoming by remember { mutableStateOf<List<AppointmentSummaryDto>>(emptyList()) }
    var medCount by remember { mutableIntStateOf(0) }
    var condCount by remember { mutableIntStateOf(0) }
    var allergyCount by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        when (val r = repo.safeCall { it.listAppointments(view = "upcoming", size = 5) }) {
            is ApiResult.Success -> upcoming = r.data.content
            is ApiResult.Error -> error = r.message
        }
        when (val r = repo.safeCall { it.listMedications() }) {
            is ApiResult.Success -> medCount = r.data.count { it.active }
            is ApiResult.Error -> {}
        }
        when (val r = repo.safeCall { it.listConditions() }) {
            is ApiResult.Success -> condCount = r.data.size
            is ApiResult.Error -> {}
        }
        when (val r = repo.safeCall { it.listAllergies() }) {
            is ApiResult.Success -> allergyCount = r.data.size
            is ApiResult.Error -> {}
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(stringResource(R.string.patient_home_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(user.fullName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { ErrorBanner(error) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(stringResource(R.string.tab_medications), medCount.toString(), Modifier.weight(1f))
                StatCard(stringResource(R.string.tab_conditions), condCount.toString(), Modifier.weight(1f))
                StatCard(stringResource(R.string.tab_allergies), allergyCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            Button(onClick = onFindDoctors, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.book_appointment))
            }
        }
        item {
            Text(stringResource(R.string.upcoming_appointments), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (loading) {
            item { CircularProgressIndicator() }
        } else if (upcoming.isEmpty()) {
            item { Text(stringResource(R.string.empty_results), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(upcoming) { appt ->
                AppointmentSummaryCard(appt, lang) { onOpenAppointment(appt.id) }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AppointmentSummaryCard(appt: AppointmentSummaryDto, lang: String, isDoctorView: Boolean = false, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isDoctorView) appt.patientName else appt.doctorName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusChip(appt.status)
            }
            Text(
                text = if (lang == "ar") appt.specialtyNameAr else appt.specialtyNameEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(appt.reason, style = MaterialTheme.typography.bodySmall)
            Text(
                text = formatInstantDisplay(appt.startAt, appt.doctorTimeZone),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DoctorsSearchScreen(
    repo: MedicareRepository,
    lang: String,
    onOpenDoctor: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var specialties by remember { mutableStateOf<List<SpecialtyDto>>(emptyList()) }
    var selectedSpecId by remember { mutableStateOf<String?>(null) }
    var doctors by remember { mutableStateOf<List<DoctorSummaryDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            error = null
            when (val r = repo.safeCall {
                it.searchDoctors(query = query.trim().ifBlank { null }, specialtyId = selectedSpecId)
            }) {
                is ApiResult.Success -> doctors = r.data.content
                is ApiResult.Error -> error = r.message
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        when (val s = repo.safeCall { it.getSpecialties() }) {
            is ApiResult.Success -> specialties = s.data
            is ApiResult.Error -> {}
        }
        load()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_doctors_hint)) },
            trailingIcon = {
                IconButton(onClick = { load() }) {
                    Icon(Icons.Default.Search, contentDescription = null)
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedSpecId == null,
                onClick = { selectedSpecId = null; load() },
                label = { Text(stringResource(R.string.all_specialties)) },
            )
            specialties.forEach { s ->
                FilterChip(
                    selected = selectedSpecId == s.id,
                    onClick = { selectedSpecId = s.id; load() },
                    label = { Text(if (lang == "ar") s.nameAr else s.nameEn) },
                )
            }
        }

        ErrorBanner(error)

        if (loading) {
            CircularProgressIndicator()
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(doctors) { doc ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onOpenDoctor(doc.id) }) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AuthenticatedAvatar(repo, doc.id, doc.hasPhoto, isPublicDoctor = true)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(doc.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (lang == "ar") doc.specialtyNameAr else doc.specialtyNameEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFD97706))
                                    Text("${doc.averageRating} (${doc.totalReviews})", style = MaterialTheme.typography.labelSmall)
                                    Text("· ${doc.consultationFee} ${stringResource(R.string.currency_egp)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoctorDetailBookingScreen(
    repo: MedicareRepository,
    doctorId: String,
    lang: String,
    onBooked: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<PublicDoctorDetailDto?>(null) }
    var slots by remember { mutableStateOf<List<AvailableSlotDto>>(emptyList()) }
    var reviews by remember { mutableStateOf<DoctorReviewsResponse?>(null) }
    var selectedSlot by remember { mutableStateOf<AvailableSlotDto?>(null) }
    var reason by remember { mutableStateOf("") }
    var symptoms by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var booking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun loadAll() {
        scope.launch {
            loading = true
            when (val d = repo.safeCall { it.getPublicDoctor(doctorId) }) {
                is ApiResult.Success -> detail = d.data
                is ApiResult.Error -> error = d.message
            }
            val from = LocalDate.now().toString()
            val to = LocalDate.now().plusDays(6).toString()
            when (val s = repo.safeCall { it.getDoctorSlots(doctorId, from, to) }) {
                is ApiResult.Success -> slots = s.data.slots
                is ApiResult.Error -> {}
            }
            when (val r = repo.safeCall { it.getDoctorReviews(doctorId) }) {
                is ApiResult.Success -> reviews = r.data
                is ApiResult.Error -> {}
            }
            loading = false
        }
    }

    LaunchedEffect(doctorId) { loadAll() }

    if (selectedSlot != null) {
        AlertDialog(
            onDismissRequest = { selectedSlot = null },
            title = { Text(stringResource(R.string.book_appointment)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${selectedSlot!!.localDate} · ${selectedSlot!!.localStartTime} – ${selectedSlot!!.localEndTime}")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(stringResource(R.string.visit_reason)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = symptoms,
                        onValueChange = { symptoms = it },
                        label = { Text(stringResource(R.string.symptoms)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !booking && reason.trim().length >= 3,
                    onClick = {
                        booking = true
                        scope.launch {
                            when (val res = repo.safeCall {
                                it.bookAppointment(
                                    BookAppointmentRequest(
                                        doctorId = doctorId,
                                        startAt = selectedSlot!!.startAt,
                                        reason = reason.trim(),
                                        symptoms = symptoms.trim().ifBlank { null },
                                    )
                                )
                            }) {
                                is ApiResult.Success -> {
                                    selectedSlot = null
                                    onBooked(res.data.id)
                                }
                                is ApiResult.Error -> {
                                    error = res.message
                                    selectedSlot = null
                                }
                            }
                            booking = false
                        }
                    },
                ) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { selectedSlot = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ErrorBanner(error)
        if (loading) {
            CircularProgressIndicator()
        } else detail?.let { doc ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AuthenticatedAvatar(repo, doc.id, doc.hasPhoto, isPublicDoctor = true, size = 56.dp)
                Column {
                    Text(doc.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (lang == "ar") doc.specialtyNameAr else doc.specialtyNameEn, color = MaterialTheme.colorScheme.primary)
                    Text("${doc.consultationFee} ${stringResource(R.string.currency_egp)} · ${doc.slotDurationMinutes} ${stringResource(R.string.minutes_short)}")
                }
            }
            if (!doc.bio.isNullOrBlank()) {
                Text(doc.bio, style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(R.string.available_slots), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (slots.isEmpty()) {
                Text(stringResource(R.string.empty_results))
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.take(24).forEach { slot ->
                        OutlinedButton(onClick = { selectedSlot = slot }) {
                            Text("${slot.localDate.substring(5)} ${slot.localStartTime}")
                        }
                    }
                }
            }
            Text("${stringResource(R.string.nav_reviews)} (${reviews?.totalReviews ?: 0})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            reviews?.reviews?.content?.forEach { rev ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rev.patientDisplayName, fontWeight = FontWeight.SemiBold)
                            Text("${rev.rating} / 5 ★", color = Color(0xFFD97706))
                        }
                        if (!rev.comment.isNullOrBlank()) Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun PatientAppointmentsScreen(
    repo: MedicareRepository,
    lang: String,
    onOpenDetail: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var view by remember { mutableStateOf("upcoming") }
    var list by remember { mutableStateOf<List<AppointmentSummaryDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    fun load(targetView: String) {
        scope.launch {
            loading = true
            when (val r = repo.safeCall { it.listAppointments(view = targetView) }) {
                is ApiResult.Success -> list = r.data.content
                is ApiResult.Error -> error = r.message
            }
            loading = false
        }
    }

    LaunchedEffect(view) { load(view) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "upcoming" to R.string.upcoming_appointments,
                "past" to R.string.past_appointments,
                "all" to R.string.all_appointments,
            ).forEach { (key, resId) ->
                FilterChip(
                    selected = view == key,
                    onClick = { view = key },
                    label = { Text(stringResource(resId)) },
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
                    AppointmentSummaryCard(appt, lang) { onOpenDetail(appt.id) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientAppointmentDetailScreen(
    repo: MedicareRepository,
    appointmentId: String,
    lang: String,
) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<AppointmentDetailDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    var showReschedule by remember { mutableStateOf(false) }
    var slots by remember { mutableStateOf<List<AvailableSlotDto>>(emptyList()) }
    var showReview by remember { mutableStateOf(false) }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    fun load() {
        scope.launch {
            loading = true
            when (val r = repo.safeCall { it.getAppointmentDetail(appointmentId) }) {
                is ApiResult.Success -> detail = r.data
                is ApiResult.Error -> error = r.message
            }
            loading = false
        }
    }

    LaunchedEffect(appointmentId) { load() }

    if (showReschedule && detail != null) {
        LaunchedEffect(showReschedule) {
            val from = LocalDate.now().toString()
            val to = LocalDate.now().plusDays(7).toString()
            when (val r = repo.safeCall { it.getDoctorSlots(detail!!.doctorId, from, to) }) {
                is ApiResult.Success -> slots = r.data.slots
                is ApiResult.Error -> error = r.message
            }
        }
        AlertDialog(
            onDismissRequest = { showReschedule = false },
            title = { Text(stringResource(R.string.reschedule)) },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    slots.take(12).forEach { s ->
                        OutlinedButton(onClick = {
                            scope.launch {
                                when (val r = repo.safeCall {
                                    it.rescheduleAppointment(appointmentId, RescheduleAppointmentRequest(s.startAt))
                                }) {
                                    is ApiResult.Success -> { showReschedule = false; load() }
                                    is ApiResult.Error -> { error = r.message; showReschedule = false }
                                }
                            }
                        }) { Text("${s.localDate.substring(5)} ${s.localStartTime}") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReschedule = false }) { Text(stringResource(R.string.action_close)) }
            },
        )
    }

    if (showReview) {
        AlertDialog(
            onDismissRequest = { showReview = false },
            title = { Text(stringResource(R.string.leave_review)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StarSelector(rating) { rating = it }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(stringResource(R.string.review_comment)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        when (val r = repo.safeCall {
                            it.submitReview(appointmentId, CreateReviewRequest(rating, comment.trim().ifBlank { null }))
                        }) {
                            is ApiResult.Success -> { showReview = false; load() }
                            is ApiResult.Error -> { error = r.message; showReview = false }
                        }
                    }
                }) { Text(stringResource(R.string.submit_review)) }
            },
            dismissButton = {
                TextButton(onClick = { showReview = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ErrorBanner(error)
        if (loading) {
            CircularProgressIndicator()
        } else detail?.let { d ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.reason, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusChip(d.status)
                    }
                    Text("${d.doctorName} · ${if (lang == "ar") d.specialtyNameAr else d.specialtyNameEn}")
                    Text(formatInstantDisplay(d.startAt, d.doctorTimeZone))
                    if (!d.symptoms.isNullOrBlank()) Text("${stringResource(R.string.symptoms)}: ${d.symptoms}")
                }
            }

            if (d.status == "PENDING" || d.status == "CONFIRMED") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showReschedule = true }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.reschedule))
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            when (val r = repo.safeCall { it.cancelAppointment(appointmentId, ReasonRequest("Cancelled by patient")) }) {
                                is ApiResult.Success -> load()
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.cancel_appointment))
                    }
                }
            }

            if (d.status == "COMPLETED" && d.review == null) {
                Button(onClick = { showReview = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.leave_review))
                }
            }

            d.visitNote?.let { vn ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.visit_note), fontWeight = FontWeight.Bold)
                        if (!vn.diagnosis.isNullOrBlank()) Text("${stringResource(R.string.diagnosis)}: ${vn.diagnosis}")
                        Text("${stringResource(R.string.assessment)}: ${vn.assessment}")
                        Text("${stringResource(R.string.plan)}: ${vn.plan}")
                    }
                }
            }

            d.prescriptions.forEach { rx ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.tab_prescriptions), fontWeight = FontWeight.Bold)
                            StatusChip(rx.status)
                        }
                        rx.items.forEach { item ->
                            Text("• ${item.medicationName} — ${item.dosage}, ${item.frequency}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PatientHealthHubScreen(repo: MedicareRepository, lang: String) {
    val scope = rememberCoroutineScope()
    var tabIdx by remember { mutableIntStateOf(0) }
    var profile by remember { mutableStateOf<PatientProfileDto?>(null) }
    var conditions by remember { mutableStateOf<List<MedicalConditionDto>>(emptyList()) }
    var allergies by remember { mutableStateOf<List<PatientAllergyDto>>(emptyList()) }
    var medications by remember { mutableStateOf<List<PatientMedicationDto>>(emptyList()) }
    var notes by remember { mutableStateOf<List<VisitNoteDto>>(emptyList()) }
    var prescriptions by remember { mutableStateOf<List<PrescriptionDto>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    // Form inputs
    var condName by remember { mutableStateOf("") }
    var allergySubst by remember { mutableStateOf("") }
    var allergyReact by remember { mutableStateOf("") }
    var medName by remember { mutableStateOf("") }
    var medDose by remember { mutableStateOf("") }
    var medFreq by remember { mutableStateOf("") }

    fun reloadAll() {
        scope.launch {
            when (val r = repo.safeCall { it.getMyPatientProfile() }) {
                is ApiResult.Success -> profile = r.data
                is ApiResult.Error -> error = r.message
            }
            when (val r = repo.safeCall { it.listConditions() }) {
                is ApiResult.Success -> conditions = r.data
                is ApiResult.Error -> {}
            }
            when (val r = repo.safeCall { it.listAllergies() }) {
                is ApiResult.Success -> allergies = r.data
                is ApiResult.Error -> {}
            }
            when (val r = repo.safeCall { it.listMedications() }) {
                is ApiResult.Success -> medications = r.data
                is ApiResult.Error -> {}
            }
            when (val r = repo.safeCall { it.listMyVisitNotes() }) {
                is ApiResult.Success -> notes = r.data
                is ApiResult.Error -> {}
            }
            when (val r = repo.safeCall { it.listMyPrescriptions() }) {
                is ApiResult.Success -> prescriptions = r.data
                is ApiResult.Error -> {}
            }
        }
    }

    LaunchedEffect(Unit) { reloadAll() }

    val tabs = listOf(
        R.string.tab_profile,
        R.string.tab_conditions,
        R.string.tab_allergies,
        R.string.tab_medications,
        R.string.tab_visit_notes,
        R.string.tab_prescriptions,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, resId ->
                Tab(selected = tabIdx == idx, onClick = { tabIdx = idx }, text = { Text(stringResource(resId)) })
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ErrorBanner(error)
            if (savedMsg != null) Text(savedMsg!!, color = MaterialTheme.colorScheme.primary)

            when (tabIdx) {
                0 -> profile?.let { p ->
                    var dob by remember(p) { mutableStateOf(p.dateOfBirth ?: "") }
                    var blood by remember(p) { mutableStateOf(p.bloodType ?: "") }
                    var height by remember(p) { mutableStateOf(p.heightCm?.toString() ?: "") }
                    var weight by remember(p) { mutableStateOf(p.weightKg?.toString() ?: "") }
                    var address by remember(p) { mutableStateOf(p.address ?: "") }
                    var emName by remember(p) { mutableStateOf(p.emergencyContactName ?: "") }
                    var emPhone by remember(p) { mutableStateOf(p.emergencyContactPhone ?: "") }

                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text(stringResource(R.string.date_of_birth)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = blood, onValueChange = { blood = it }, label = { Text(stringResource(R.string.blood_type)) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text(stringResource(R.string.height_cm)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text(stringResource(R.string.weight_kg)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(stringResource(R.string.address)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emName, onValueChange = { emName = it }, label = { Text(stringResource(R.string.emergency_name)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emPhone, onValueChange = { emPhone = it }, label = { Text(stringResource(R.string.emergency_phone)) }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        scope.launch {
                            error = null; savedMsg = null
                            when (val r = repo.safeCall {
                                it.updateMyPatientProfile(
                                    UpdatePatientProfileRequest(
                                        fullName = p.fullName,
                                        phone = p.phone,
                                        preferredLanguage = p.preferredLanguage,
                                        dateOfBirth = dob.trim().ifBlank { null },
                                        gender = p.gender,
                                        bloodType = blood.trim().ifBlank { null },
                                        heightCm = height.toDoubleOrNull(),
                                        weightKg = weight.toDoubleOrNull(),
                                        address = address.trim().ifBlank { null },
                                        emergencyContactName = emName.trim().ifBlank { null },
                                        emergencyContactPhone = emPhone.trim().ifBlank { null },
                                    )
                                )
                            }) {
                                is ApiResult.Success -> { profile = r.data; savedMsg = "Saved" }
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_save)) }
                }

                1 -> {
                    OutlinedTextField(value = condName, onValueChange = { condName = it }, label = { Text(stringResource(R.string.condition_name)) }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        if (condName.isBlank()) return@Button
                        scope.launch {
                            when (val r = repo.safeCall { it.createCondition(MedicalConditionRequest(condName.trim(), status = "CHRONIC")) }) {
                                is ApiResult.Success -> { condName = ""; reloadAll() }
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }) { Text(stringResource(R.string.action_add)) }
                    conditions.forEach { c ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, fontWeight = FontWeight.SemiBold)
                                    StatusChip(c.status)
                                }
                                IconButton(onClick = { scope.launch { repo.safeCall { it.deleteCondition(c.id) }; reloadAll() } }) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    OutlinedTextField(value = allergySubst, onValueChange = { allergySubst = it }, label = { Text(stringResource(R.string.allergen_substance)) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = allergyReact, onValueChange = { allergyReact = it }, label = { Text(stringResource(R.string.allergy_reaction)) }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        if (allergySubst.isBlank()) return@Button
                        scope.launch {
                            when (val r = repo.safeCall {
                                it.createAllergy(PatientAllergyRequest(allergySubst.trim(), allergyReact.trim().ifBlank { null }, "MODERATE"))
                            }) {
                                is ApiResult.Success -> { allergySubst = ""; allergyReact = ""; reloadAll() }
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }) { Text(stringResource(R.string.action_add)) }
                    allergies.forEach { a ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.substance, fontWeight = FontWeight.SemiBold)
                                    StatusChip(a.severity)
                                }
                                IconButton(onClick = { scope.launch { repo.safeCall { it.deleteAllergy(a.id) }; reloadAll() } }) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                3 -> {
                    OutlinedTextField(value = medName, onValueChange = { medName = it }, label = { Text(stringResource(R.string.medication_name)) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = medDose, onValueChange = { medDose = it }, label = { Text(stringResource(R.string.dosage)) }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = medFreq, onValueChange = { medFreq = it }, label = { Text(stringResource(R.string.frequency)) }, modifier = Modifier.weight(1f))
                    }
                    Button(onClick = {
                        if (medName.isBlank() || medDose.isBlank() || medFreq.isBlank()) return@Button
                        scope.launch {
                            when (val r = repo.safeCall {
                                it.createMedication(PatientMedicationRequest(medName.trim(), medDose.trim(), medFreq.trim(), "ORAL"))
                            }) {
                                is ApiResult.Success -> { medName = ""; medDose = ""; medFreq = ""; reloadAll() }
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    }) { Text(stringResource(R.string.action_add)) }
                    medications.forEach { m ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.name} (${m.dosage})", fontWeight = FontWeight.SemiBold)
                                    Text(m.frequency, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { scope.launch { repo.safeCall { it.deleteMedication(m.id) }; reloadAll() } }) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                }
                            }
                        }
                    }
                }

                4 -> {
                    if (notes.isEmpty()) Text(stringResource(R.string.empty_results))
                    notes.forEach { n ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.doctorName, fontWeight = FontWeight.Bold)
                                Text(if (lang == "ar") n.specialtyNameAr else n.specialtyNameEn, color = MaterialTheme.colorScheme.primary)
                                if (!n.diagnosis.isNullOrBlank()) Text("${stringResource(R.string.diagnosis)}: ${n.diagnosis}")
                                Text("${stringResource(R.string.plan)}: ${n.plan}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                5 -> {
                    if (prescriptions.isEmpty()) Text(stringResource(R.string.empty_results))
                    prescriptions.forEach { rx ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(rx.doctorName, fontWeight = FontWeight.Bold)
                                    StatusChip(rx.status)
                                }
                                rx.items.forEach { item ->
                                    Text("• ${item.medicationName} — ${item.dosage} (${item.frequency})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
