package com.medicare.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.medicare.android.ui.components.AppointmentCard
import com.medicare.android.ui.components.AuthenticatedAvatar
import com.medicare.android.ui.components.AvatarInitials
import com.medicare.android.ui.components.EmptyState
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.HeroBannerCard
import com.medicare.android.ui.components.MediCareCard
import com.medicare.android.ui.components.PrimaryButton
import com.medicare.android.ui.components.RatingStars
import com.medicare.android.ui.components.SecondaryOutlinedButton
import com.medicare.android.ui.components.SectionHeader
import com.medicare.android.ui.components.ShimmerListPlaceholder
import com.medicare.android.ui.components.StatTile
import com.medicare.android.ui.components.StatusBadge
import com.medicare.android.ui.components.SuccessBanner
import com.medicare.android.ui.components.WarningBanner
import com.medicare.android.ui.components.formatFeeAmount
import com.medicare.android.ui.components.formatInstantDisplay
import com.medicare.android.ui.components.localizedDayName
import com.medicare.android.ui.components.localizedStatusLabel
import com.medicare.android.ui.theme.MediCareThemeTokens
import com.medicare.android.ui.theme.tabularNums
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ApprovalStatusBanner(profile: MyDoctorProfileDto?) {
    if (profile == null || profile.approvalStatus == "APPROVED") return
    val isPending = profile.approvalStatus == "PENDING"
    val title = if (isPending) {
        stringResource(R.string.pending_approval_title)
    } else {
        stringResource(R.string.rejected_title)
    }
    val body = if (isPending) {
        stringResource(R.string.pending_approval_banner)
    } else {
        listOfNotNull(
            stringResource(R.string.rejected_banner),
            profile.rejectionReason?.takeIf { it.isNotBlank() },
        ).joinToString(" ")
    }
    WarningBanner(
        title = title,
        message = body,
        isSevere = !isPending,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorDashboardScreen(
    repo: MedicareRepository,
    lang: String,
    onOpenAppointment: (String) -> Unit,
    onOpenAllAppointments: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<MyDoctorProfileDto?>(null) }
    var upcoming by remember { mutableStateOf<List<AppointmentSummaryDto>>(emptyList()) }
    var pendingCount by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchDashboard() {
        error = null
        when (val p = repo.safeCall { it.getMyDoctorProfile() }) {
            is ApiResult.Success -> profile = p.data
            is ApiResult.Error -> error = p.message
        }
        when (val a = repo.safeCall { it.listAppointments(view = "upcoming") }) {
            is ApiResult.Success -> upcoming = a.data.content
            is ApiResult.Error -> {}
        }
        when (val pend = repo.safeCall { it.listAppointments(view = "all", status = "PENDING", size = 10) }) {
            is ApiResult.Success -> pendingCount = pend.data.totalElements.toInt()
            is ApiResult.Error -> {}
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        fetchDashboard()
        loading = false
    }

    val ext = MediCareThemeTokens.colors
    val specialtyText = profile?.let {
        if (lang == "ar") it.specialtyNameAr else it.specialtyNameEn
    }.orEmpty()

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                fetchDashboard()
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
                    badgeText = specialtyText.ifBlank { null },
                    title = stringResource(R.string.doctor_dashboard_title),
                    subtitle = profile?.fullName ?: stringResource(R.string.app_tagline),
                    trailingContent = {
                        profile?.let { doc ->
                            AuthenticatedAvatar(
                                repository = repo,
                                userId = doc.id,
                                hasPhoto = doc.hasPhoto,
                                isPublicDoctor = true,
                                size = 52.dp,
                                name = doc.fullName,
                            )
                        }
                    },
                )
            }

            if (!error.isNullOrBlank()) {
                item { ErrorBanner(error) }
            }

            if (profile != null && profile?.approvalStatus != "APPROVED") {
                item { ApprovalStatusBanner(profile) }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatTile(
                            label = stringResource(R.string.upcoming_short),
                            value = upcoming.size.toString(),
                            icon = Icons.Outlined.CalendarMonth,
                            accentColors = ext.teal,
                            onClick = onOpenAllAppointments,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = stringResource(R.string.doctor_pending_requests),
                            value = pendingCount.toString(),
                            icon = Icons.Outlined.HourglassEmpty,
                            accentColors = ext.amber,
                            onClick = onOpenAllAppointments,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatTile(
                            label = stringResource(R.string.doctor_avg_rating),
                            value = String.format(Locale.US, "%.1f ★", profile?.averageRating ?: 0.0),
                            icon = Icons.Filled.Star,
                            accentColors = ext.emerald,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = stringResource(R.string.consultation_fee),
                            value = "${formatFeeAmount(profile?.consultationFee ?: 0.0)} ${stringResource(R.string.currency_egp)}",
                            icon = Icons.Outlined.Schedule,
                            accentColors = ext.sky,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(2.dp))
                SectionHeader(
                    title = stringResource(R.string.upcoming_appointments),
                    icon = Icons.Outlined.CalendarMonth,
                    actionLabel = stringResource(R.string.action_view_all),
                    onAction = onOpenAllAppointments,
                )
            }

            if (loading) {
                item { ShimmerListPlaceholder(count = 3, cardHeight = 92.dp) }
            } else if (upcoming.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.CalendarMonth,
                        message = stringResource(R.string.empty_results),
                    )
                }
            } else {
                items(upcoming, key = { it.id }) { appt ->
                    AppointmentCard(
                        appt = appt,
                        lang = lang,
                        isDoctorView = true,
                        onClick = { onOpenAppointment(appt.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchList() {
        error = null
        when (val r = repo.safeCall { it.listAppointments(view = "all", status = status) }) {
            is ApiResult.Success -> list = r.data.content
            is ApiResult.Error -> error = r.message
        }
    }

    LaunchedEffect(status) {
        loading = true
        fetchList()
        loading = false
    }

    val teal = MediCareThemeTokens.colors.teal

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_appointments),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = teal.container,
                selectedLabelColor = teal.content,
            )
            listOf(null, "PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "REJECTED", "NO_SHOW").forEach { st ->
                val isSelected = status == st
                FilterChip(
                    selected = isSelected,
                    onClick = { status = st },
                    label = {
                        Text(
                            text = if (st == null) {
                                stringResource(R.string.all_appointments)
                            } else {
                                localizedStatusLabel(st)
                            },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    colors = chipColors,
                )
            }
        }

        ErrorBanner(error)

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    fetchList()
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (loading) {
                ShimmerListPlaceholder(count = 4, cardHeight = 92.dp)
            } else if (list.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.CalendarMonth,
                    message = stringResource(R.string.empty_results),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(list, key = { it.id }) { appt ->
                        AppointmentCard(
                            appt = appt,
                            lang = lang,
                            isDoctorView = true,
                            onClick = { onOpenAppointment(appt.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DoctorEncounterScreen(
    repo: MedicareRepository,
    appointmentId: String,
    lang: String = "en",
) {
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<AppointmentDetailDto?>(null) }
    var summary by remember { mutableStateOf<PatientClinicalSummaryDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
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

    val visitNoteSavedStr = stringResource(R.string.visit_note_saved_msg)
    val rxIssuedStr = stringResource(R.string.prescription_issued_msg)
    val teal = MediCareThemeTokens.colors.teal

    fun load() {
        scope.launch {
            loading = true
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
            loading = false
        }
    }

    LaunchedEffect(appointmentId) { load() }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.reject_appt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                OutlinedTextField(
                    value = rejectReason,
                    onValueChange = { rejectReason = it },
                    label = { Text(stringResource(R.string.decline_reason_prompt)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.action_confirm),
                    enabled = rejectReason.trim().length >= 3,
                    loading = busy,
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    onClick = {
                        busy = true
                        scope.launch {
                            when (val r = repo.safeCall {
                                it.rejectAppointment(appointmentId, ReasonRequest(rejectReason.trim()))
                            }) {
                                is ApiResult.Success -> {
                                    showRejectDialog = false
                                    load()
                                }
                                is ApiResult.Error -> {
                                    error = r.message
                                    showRejectDialog = false
                                }
                            }
                            busy = false
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ErrorBanner(error)
        SuccessBanner(msg)

        if (loading && detail == null) {
            ShimmerListPlaceholder(count = 3, cardHeight = 130.dp)
        } else {
            detail?.let { d ->
                // Patient Encounter Header Card
                MediCareCard(
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        AvatarInitials(name = d.patientName, size = 48.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = d.patientName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusBadge(status = d.status)
                            }
                            Text(
                                text = d.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = formatInstantDisplay(d.startAt, d.doctorTimeZone),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!d.symptoms.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "${stringResource(R.string.symptoms)}: ${d.symptoms}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }

                // Decision Actions
                if (d.status == "PENDING") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(
                            text = stringResource(R.string.confirm_appt),
                            icon = Icons.Outlined.CheckCircleOutline,
                            loading = busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    when (val r = repo.safeCall { it.confirmAppointment(appointmentId) }) {
                                        is ApiResult.Success -> load()
                                        is ApiResult.Error -> error = r.message
                                    }
                                    busy = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryOutlinedButton(
                            text = stringResource(R.string.reject_appt),
                            isDestructive = true,
                            onClick = { showRejectDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (d.status == "CONFIRMED") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PrimaryButton(
                            text = stringResource(R.string.complete_appt),
                            icon = Icons.Outlined.CheckCircleOutline,
                            loading = busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    when (val r = repo.safeCall { it.completeAppointment(appointmentId) }) {
                                        is ApiResult.Success -> load()
                                        is ApiResult.Error -> error = r.message
                                    }
                                    busy = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryOutlinedButton(
                            text = stringResource(R.string.no_show_appt),
                            onClick = {
                                busy = true
                                scope.launch {
                                    when (val r = repo.safeCall { it.noShowAppointment(appointmentId) }) {
                                        is ApiResult.Success -> load()
                                        is ApiResult.Error -> error = r.message
                                    }
                                    busy = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Inspect Patient Clinical Summary
                SecondaryOutlinedButton(
                    text = stringResource(R.string.inspect_patient_history),
                    icon = Icons.Outlined.MedicalInformation,
                    onClick = {
                        scope.launch {
                            when (val r = repo.safeCall { it.getClinicalSummary(d.patientId) }) {
                                is ApiResult.Success -> summary = r.data
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                AnimatedVisibility(
                    visible = summary != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    summary?.let { s ->
                        MediCareCard(
                            containerColor = teal.container.copy(alpha = 0.45f),
                            borderColor = teal.border,
                        ) {
                            SectionHeader(
                                title = stringResource(R.string.patient_summary),
                                icon = Icons.Outlined.MedicalInformation,
                            )
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.tab_allergies),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (s.allergies.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.no_allergies),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        s.allergies.forEach {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text("• ${it.substance}", style = MaterialTheme.typography.bodySmall)
                                                StatusBadge(status = it.severity)
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.tab_conditions),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (s.conditions.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.no_conditions),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        s.conditions.forEach {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text("• ${it.name}", style = MaterialTheme.typography.bodySmall)
                                                StatusBadge(status = it.status)
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.tab_medications),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (s.medications.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.no_medications),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        s.medications.forEach {
                                            Text(
                                                text = "• ${it.name} — ${it.dosage} (${it.frequency})",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Clinical Visit Note Form
                if (d.status == "CONFIRMED" || d.status == "COMPLETED") {
                    MediCareCard(shape = MaterialTheme.shapes.large) {
                        SectionHeader(
                            title = stringResource(R.string.visit_note),
                            icon = Icons.Outlined.Description,
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = chief,
                                onValueChange = { chief = it },
                                label = { Text(stringResource(R.string.chief_complaint)) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = diagnosis,
                                onValueChange = { diagnosis = it },
                                label = { Text(stringResource(R.string.diagnosis)) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MonitorHeart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.vitals_section),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = bp,
                                    onValueChange = { bp = it },
                                    label = { Text(stringResource(R.string.vitals_bp)) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = hr,
                                    onValueChange = { hr = it },
                                    label = { Text(stringResource(R.string.vitals_hr)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = temp,
                                    onValueChange = { temp = it },
                                    label = { Text(stringResource(R.string.vitals_temp)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            OutlinedTextField(
                                value = exam,
                                onValueChange = { exam = it },
                                label = { Text(stringResource(R.string.examination)) },
                                minLines = 2,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = assessment,
                                onValueChange = { assessment = it },
                                label = { Text(stringResource(R.string.assessment)) },
                                minLines = 2,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = plan,
                                onValueChange = { plan = it },
                                label = { Text(stringResource(R.string.plan)) },
                                minLines = 2,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            PrimaryButton(
                                text = stringResource(R.string.action_save),
                                loading = busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        error = null
                                        msg = null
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
                                            is ApiResult.Success -> {
                                                msg = visitNoteSavedStr
                                                load()
                                            }
                                            is ApiResult.Error -> error = r.message
                                        }
                                        busy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Issue Prescription Card
                    MediCareCard(shape = MaterialTheme.shapes.large) {
                        SectionHeader(
                            title = stringResource(R.string.issue_prescription),
                            icon = Icons.Outlined.Medication,
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = medName,
                                onValueChange = { medName = it },
                                label = { Text(stringResource(R.string.medication_name)) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = medDosage,
                                    onValueChange = { medDosage = it },
                                    label = { Text(stringResource(R.string.dosage)) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = medFreq,
                                    onValueChange = { medFreq = it },
                                    label = { Text(stringResource(R.string.frequency)) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = medDays,
                                    onValueChange = { medDays = it },
                                    label = { Text(stringResource(R.string.duration_days)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.weight(0.8f),
                                )
                            }
                            OutlinedTextField(
                                value = rxNotes,
                                onValueChange = { rxNotes = it },
                                label = { Text(stringResource(R.string.prescription_notes_label)) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            PrimaryButton(
                                text = stringResource(R.string.issue_prescription),
                                icon = Icons.Outlined.Add,
                                enabled = medName.isNotBlank() && medDosage.isNotBlank() && medFreq.isNotBlank(),
                                loading = busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        error = null
                                        msg = null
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
                                                    ),
                                                )
                                            )
                                        }) {
                                            is ApiResult.Success -> {
                                                medName = ""
                                                medDosage = ""
                                                medFreq = ""
                                                rxNotes = ""
                                                msg = rxIssuedStr
                                                load()
                                            }
                                            is ApiResult.Error -> error = r.message
                                        }
                                        busy = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                // Existing Issued Prescriptions
                if (d.prescriptions.isNotEmpty()) {
                    SectionHeader(
                        title = stringResource(R.string.tab_prescriptions),
                        icon = Icons.Outlined.Medication,
                    )
                    d.prescriptions.forEach { rx ->
                        MediCareCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusBadge(status = rx.status)
                                if (rx.status == "ACTIVE") {
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                repo.safeCall { it.cancelPrescription(rx.id) }
                                                load()
                                            }
                                        },
                                    ) {
                                        Text(
                                            text = stringResource(R.string.cancel_prescription),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                rx.items.forEach { item ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = "${item.medicationName} — ${item.dosage} (${item.frequency})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorScheduleScreen(repo: MedicareRepository) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<MyDoctorProfileDto?>(null) }
    var blocks by remember { mutableStateOf<List<DoctorScheduleDto>>(emptyList()) }
    var timeOffs by remember { mutableStateOf<List<DoctorTimeOffDto>>(emptyList()) }
    var selectedDay by remember { mutableIntStateOf(1) }
    var dayMenuExpanded by remember { mutableStateOf(false) }
    var startStr by remember { mutableStateOf("09:00") }
    var endStr by remember { mutableStateOf("17:00") }
    var offStart by remember { mutableStateOf("") }
    var offEnd by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }

    val scheduleSavedStr = stringResource(R.string.schedule_saved_msg)
    val teal = MediCareThemeTokens.colors.teal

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
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.nav_schedule),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.schedule_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ErrorBanner(error)
        SuccessBanner(msg)
        ApprovalStatusBanner(profile)

        // Weekly Working Hours Card
        MediCareCard(shape = MaterialTheme.shapes.large) {
            SectionHeader(
                title = stringResource(R.string.weekly_schedule_title),
                icon = Icons.Outlined.Schedule,
            )
            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = dayMenuExpanded,
                    onExpandedChange = { dayMenuExpanded = it },
                ) {
                    OutlinedTextField(
                        value = localizedDayName(selectedDay),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.day_of_week_label)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayMenuExpanded) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = dayMenuExpanded,
                        onDismissRequest = { dayMenuExpanded = false },
                    ) {
                        (1..7).forEach { d ->
                            DropdownMenuItem(
                                text = { Text(localizedDayName(d)) },
                                onClick = {
                                    selectedDay = d
                                    dayMenuExpanded = false
                                },
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startStr,
                        onValueChange = { startStr = it },
                        label = { Text(stringResource(R.string.start_time_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endStr,
                        onValueChange = { endStr = it },
                        label = { Text(stringResource(R.string.end_time_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f),
                    )
                }

                SecondaryOutlinedButton(
                    text = stringResource(R.string.add_schedule_block),
                    icon = Icons.Outlined.Add,
                    onClick = {
                        blocks = blocks + DoctorScheduleDto(
                            dayOfWeek = selectedDay,
                            startTime = startStr,
                            endTime = endStr,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (blocks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_schedule_blocks),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blocks.forEachIndexed { idx, b ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MediCareThemeTokens.colors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Surface(
                                            color = teal.container,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, teal.border),
                                        ) {
                                            Text(
                                                text = localizedDayName(b.dayOfWeek),
                                                color = teal.content,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        Text(
                                            text = "${b.startTime.take(5)} – ${b.endTime.take(5)}",
                                            style = MaterialTheme.typography.bodyMedium.tabularNums(),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    IconButton(
                                        onClick = { blocks = blocks.filterIndexed { i, _ -> i != idx } },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PrimaryButton(
                    text = stringResource(R.string.save_schedule),
                    loading = saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            error = null
                            msg = null
                            when (val r = repo.safeCall {
                                it.replaceMySchedules(UpdateDoctorSchedulesRequest(blocks))
                            }) {
                                is ApiResult.Success -> {
                                    blocks = r.data
                                    msg = scheduleSavedStr
                                }
                                is ApiResult.Error -> error = r.message
                            }
                            saving = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Time Off Card
        MediCareCard(shape = MaterialTheme.shapes.large) {
            SectionHeader(
                title = stringResource(R.string.time_off_blocks),
                icon = Icons.Outlined.EventBusy,
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = offStart,
                    onValueChange = { offStart = it },
                    label = { Text(stringResource(R.string.time_off_start_hint)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = offEnd,
                    onValueChange = { offEnd = it },
                    label = { Text(stringResource(R.string.time_off_end_hint)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton(
                    text = stringResource(R.string.add_time_off),
                    icon = Icons.Outlined.Add,
                    enabled = offStart.isNotBlank() && offEnd.isNotBlank(),
                    onClick = {
                        scope.launch {
                            error = null
                            when (val r = repo.safeCall {
                                it.createTimeOff(CreateTimeOffRequest(offStart.trim(), offEnd.trim()))
                            }) {
                                is ApiResult.Success -> {
                                    offStart = ""
                                    offEnd = ""
                                    load()
                                }
                                is ApiResult.Error -> error = r.message
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (timeOffs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_time_off),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        timeOffs.forEach { t ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${formatInstantDisplay(t.startAt)} – ${formatInstantDisplay(t.endAt)}",
                                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                repo.safeCall { it.deleteTimeOff(t.id) }
                                                load()
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.error,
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
}

@Composable
fun DoctorProfileReviewsScreen(
    repo: MedicareRepository,
    lang: String = "en",
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<MyDoctorProfileDto?>(null) }
    var reviews by remember { mutableStateOf<DoctorReviewsResponse?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    val profileSavedStr = stringResource(R.string.doctor_profile_saved_msg)

    LaunchedEffect(Unit) {
        loading = true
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
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.doctor_profile_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        ErrorBanner(error)
        SuccessBanner(savedMsg)
        ApprovalStatusBanner(profile)

        if (loading && profile == null) {
            ShimmerListPlaceholder(count = 2, cardHeight = 160.dp)
        } else {
            profile?.let { p ->
                var fee by remember(p) { mutableStateOf(formatFeeAmount(p.consultationFee)) }
                var clinic by remember(p) { mutableStateOf(p.clinicName.orEmpty()) }
                var address by remember(p) { mutableStateOf(p.clinicAddress.orEmpty()) }
                var bio by remember(p) { mutableStateOf(p.bio.orEmpty()) }
                var slotMins by remember(p) { mutableStateOf(p.slotDurationMinutes.toString()) }

                MediCareCard(shape = MaterialTheme.shapes.large) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AuthenticatedAvatar(
                            repository = repo,
                            userId = p.id,
                            hasPhoto = p.hasPhoto,
                            isPublicDoctor = true,
                            size = 56.dp,
                            name = p.fullName,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = p.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (lang == "ar") p.specialtyNameAr else p.specialtyNameEn,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Badge,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.license_prefix, p.licenseNumber),
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        StatusBadge(status = p.approvalStatus)
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder)
                    Spacer(Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = fee,
                                onValueChange = { fee = it },
                                label = { Text(stringResource(R.string.consultation_fee)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = slotMins,
                                onValueChange = { slotMins = it },
                                label = { Text(stringResource(R.string.slot_duration_minutes)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = clinic,
                            onValueChange = { clinic = it },
                            label = { Text(stringResource(R.string.clinic_name)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text(stringResource(R.string.clinic_address)) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text(stringResource(R.string.bio)) },
                            minLines = 3,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        PrimaryButton(
                            text = stringResource(R.string.action_save),
                            loading = saving,
                            onClick = {
                                saving = true
                                scope.launch {
                                    error = null
                                    savedMsg = null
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
                                        is ApiResult.Success -> {
                                            profile = r.data
                                            savedMsg = profileSavedStr
                                        }
                                        is ApiResult.Error -> error = r.message
                                    }
                                    saving = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            SectionHeader(
                title = "${stringResource(R.string.nav_reviews)} (${reviews?.totalReviews ?: 0})",
                icon = Icons.Filled.Star,
            )

            val reviewList = reviews?.reviews?.content.orEmpty()
            if (reviewList.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Person,
                    message = stringResource(R.string.no_reviews_yet),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reviewList.forEach { rev ->
                        MediCareCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = rev.patientDisplayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                RatingStars(rating = rev.rating.toDouble())
                            }
                            if (!rev.comment.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = rev.comment,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
