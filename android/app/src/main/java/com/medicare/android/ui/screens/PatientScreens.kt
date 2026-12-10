package com.medicare.android.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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
import com.medicare.android.ui.components.AppointmentCard
import com.medicare.android.ui.components.AuthenticatedAvatar
import com.medicare.android.ui.components.DoctorCard
import com.medicare.android.ui.components.EmptyState
import com.medicare.android.ui.components.ErrorBanner
import com.medicare.android.ui.components.HeroBannerCard
import com.medicare.android.ui.components.MediCareCard
import com.medicare.android.ui.components.PrimaryButton
import com.medicare.android.ui.components.RatingStars
import com.medicare.android.ui.components.SecondaryOutlinedButton
import com.medicare.android.ui.components.SectionHeader
import com.medicare.android.ui.components.ShimmerListPlaceholder
import com.medicare.android.ui.components.StarSelector
import com.medicare.android.ui.components.StatTile
import com.medicare.android.ui.components.StatusBadge
import com.medicare.android.ui.components.SuccessBanner
import com.medicare.android.ui.components.WarningBanner
import com.medicare.android.ui.components.formatFeeAmount
import com.medicare.android.ui.components.formatInstantDisplay
import com.medicare.android.ui.components.formatLocalDateFriendly
import com.medicare.android.ui.components.localizedDayName
import com.medicare.android.ui.components.localizedStatusLabel
import com.medicare.android.ui.theme.MediCareThemeTokens
import com.medicare.android.ui.theme.tabularNums
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientHomeScreen(
    repo: MedicareRepository,
    user: UserDto,
    lang: String,
    onOpenAppointment: (String) -> Unit,
    onFindDoctors: () -> Unit,
    onOpenAllAppointments: () -> Unit = {},
    onOpenHealthHub: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var upcoming by remember { mutableStateOf<List<AppointmentSummaryDto>>(emptyList()) }
    var medCount by remember { mutableIntStateOf(0) }
    var condCount by remember { mutableIntStateOf(0) }
    var allergies by remember { mutableStateOf<List<PatientAllergyDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchDashboard() {
        error = null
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
            is ApiResult.Success -> allergies = r.data
            is ApiResult.Error -> {}
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        fetchDashboard()
        loading = false
    }

    val ext = MediCareThemeTokens.colors
    val severeAllergies = remember(allergies) { allergies.filter { it.severity == "SEVERE" } }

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
                    badgeText = user.fullName,
                    title = stringResource(R.string.patient_home_title),
                    subtitle = stringResource(R.string.patient_hero_subtitle),
                    actionText = stringResource(R.string.book_appointment),
                    actionIcon = Icons.Outlined.CalendarMonth,
                    onAction = onFindDoctors,
                    trailingContent = {
                        AuthenticatedAvatar(
                            repository = repo,
                            userId = user.id,
                            hasPhoto = user.hasPhoto,
                            size = 52.dp,
                            name = user.fullName,
                        )
                    },
                )
            }

            if (!error.isNullOrBlank()) {
                item { ErrorBanner(error) }
            }

            if (severeAllergies.isNotEmpty()) {
                item {
                    WarningBanner(
                        title = stringResource(R.string.severe_allergy_alert),
                        message = severeAllergies.joinToString(", ") { a ->
                            if (!a.reaction.isNullOrBlank()) "${a.substance} (${a.reaction})" else a.substance
                        },
                        isSevere = true,
                    )
                }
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
                            label = stringResource(R.string.tab_medications),
                            value = medCount.toString(),
                            icon = Icons.Outlined.Medication,
                            accentColors = ext.emerald,
                            onClick = onOpenHealthHub,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatTile(
                            label = stringResource(R.string.tab_conditions),
                            value = condCount.toString(),
                            icon = Icons.Outlined.FavoriteBorder,
                            accentColors = ext.sky,
                            onClick = onOpenHealthHub,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = stringResource(R.string.tab_allergies),
                            value = allergies.size.toString(),
                            icon = Icons.Outlined.WarningAmber,
                            accentColors = if (severeAllergies.isNotEmpty()) ext.rose else ext.amber,
                            onClick = onOpenHealthHub,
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
                        actionLabel = stringResource(R.string.book_appointment),
                        onAction = onFindDoctors,
                    )
                }
            } else {
                items(upcoming, key = { it.id }) { appt ->
                    AppointmentCard(
                        appt = appt,
                        lang = lang,
                        onClick = { onOpenAppointment(appt.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    StatTile(
        label = label,
        value = value,
        icon = Icons.Outlined.MedicalInformation,
        modifier = modifier,
    )
}

@Composable
fun AppointmentSummaryCard(
    appt: AppointmentSummaryDto,
    lang: String,
    isDoctorView: Boolean = false,
    onClick: () -> Unit,
) {
    AppointmentCard(
        appt = appt,
        lang = lang,
        isDoctorView = isDoctorView,
        onClick = onClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorsSearchScreen(
    repo: MedicareRepository,
    lang: String,
    onOpenDoctor: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var specialties by remember { mutableStateOf<List<SpecialtyDto>>(emptyList()) }
    var selectedSpecId by remember { mutableStateOf<String?>(null) }
    var doctors by remember { mutableStateOf<List<DoctorSummaryDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun performSearch() {
        error = null
        when (val r = repo.safeCall {
            it.searchDoctors(query = query.trim().ifBlank { null }, specialtyId = selectedSpecId)
        }) {
            is ApiResult.Success -> doctors = r.data.content
            is ApiResult.Error -> error = r.message
        }
    }

    fun triggerSearch() {
        scope.launch {
            loading = true
            performSearch()
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        when (val s = repo.safeCall { it.getSpecialties() }) {
            is ApiResult.Success -> specialties = s.data
            is ApiResult.Error -> {}
        }
        loading = true
        performSearch()
        loading = false
    }

    val teal = MediCareThemeTokens.colors.teal

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.find_specialists_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.find_specialists_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_doctors_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                query = ""
                                triggerSearch()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(R.string.action_reset),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            triggerSearch()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    triggerSearch()
                },
            ),
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chipColors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = teal.container,
                selectedLabelColor = teal.content,
            )
            FilterChip(
                selected = selectedSpecId == null,
                onClick = {
                    selectedSpecId = null
                    triggerSearch()
                },
                label = {
                    Text(
                        text = stringResource(R.string.all_specialties),
                        fontWeight = if (selectedSpecId == null) FontWeight.Bold else FontWeight.Medium,
                    )
                },
                colors = chipColors,
            )
            specialties.forEach { s ->
                val isSelected = selectedSpecId == s.id
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedSpecId = s.id
                        triggerSearch()
                    },
                    label = {
                        Text(
                            text = if (lang == "ar") s.nameAr else s.nameEn,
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
                    performSearch()
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (loading) {
                ShimmerListPlaceholder(count = 3, cardHeight = 148.dp)
            } else if (doctors.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.MedicalServices,
                    message = stringResource(R.string.empty_results),
                    actionLabel = stringResource(R.string.action_reset),
                    onAction = {
                        query = ""
                        selectedSpecId = null
                        triggerSearch()
                    },
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(doctors, key = { it.id }) { doc ->
                        DoctorCard(
                            repository = repo,
                            doctor = doc,
                            lang = lang,
                            onClick = { onOpenDoctor(doc.id) },
                        )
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
    val locale = remember(lang) { if (lang == "ar") Locale("ar") else Locale.ENGLISH }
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
            error = null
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

    val teal = MediCareThemeTokens.colors.teal

    if (selectedSlot != null) {
        val slot = selectedSlot!!
        AlertDialog(
            onDismissRequest = { if (!booking) selectedSlot = null },
            title = {
                Text(
                    text = stringResource(R.string.book_appointment),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = teal.container,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, teal.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = teal.content,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${slot.localDate} · ${slot.localStartTime} – ${slot.localEndTime}",
                                color = teal.content,
                                style = MaterialTheme.typography.labelLarge.tabularNums(),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(stringResource(R.string.visit_reason)) },
                        supportingText = { Text(stringResource(R.string.visit_reason_hint)) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = symptoms,
                        onValueChange = { symptoms = it },
                        label = { Text(stringResource(R.string.symptoms)) },
                        shape = MaterialTheme.shapes.small,
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.action_confirm),
                    enabled = reason.trim().length >= 3,
                    loading = booking,
                    onClick = {
                        booking = true
                        scope.launch {
                            when (val res = repo.safeCall {
                                it.bookAppointment(
                                    BookAppointmentRequest(
                                        doctorId = doctorId,
                                        startAt = slot.startAt,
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
                )
            },
            dismissButton = {
                TextButton(
                    enabled = !booking,
                    onClick = { selectedSlot = null },
                ) {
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ErrorBanner(error)

        if (loading) {
            ShimmerListPlaceholder(count = 3, cardHeight = 140.dp)
        } else {
            detail?.let { doc ->
                // Physician Profile Header Card
                MediCareCard(
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        AuthenticatedAvatar(
                            repository = repo,
                            userId = doc.id,
                            hasPhoto = doc.hasPhoto,
                            isPublicDoctor = true,
                            size = 64.dp,
                            name = doc.fullName,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = doc.fullName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                color = teal.container,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, teal.border),
                            ) {
                                Text(
                                    text = if (lang == "ar") doc.specialtyNameAr else doc.specialtyNameEn,
                                    color = teal.content,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RatingStars(
                                    rating = doc.averageRating,
                                    reviewCount = doc.totalReviews,
                                )
                                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = stringResource(R.string.years_exp_short, doc.yearsOfExperience),
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (!doc.clinicName.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = buildString {
                                    append(doc.clinicName)
                                    if (!doc.clinicAddress.isNullOrBlank()) {
                                        append(" — ")
                                        append(doc.clinicAddress)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = teal.container.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, teal.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.consultation_fee),
                                style = MaterialTheme.typography.labelMedium,
                                color = teal.content,
                            )
                            Text(
                                text = "${formatFeeAmount(doc.consultationFee)} ${stringResource(R.string.currency_egp)} · ${doc.slotDurationMinutes} ${stringResource(R.string.minutes_short)}",
                                style = MaterialTheme.typography.titleMedium.tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = teal.content,
                            )
                        }
                    }

                    if (!doc.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = doc.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (doc.schedules.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.weekly_schedule_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            doc.schedules.forEach { s ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MediCareThemeTokens.colors.cardBorder),
                                ) {
                                    Text(
                                        text = "${localizedDayName(s.dayOfWeek)}: ${s.startTime.take(5)}–${s.endTime.take(5)}",
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Available Slots Card grouped by date
                MediCareCard(
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    SectionHeader(
                        title = stringResource(R.string.available_slots),
                        icon = Icons.Outlined.CalendarMonth,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${stringResource(R.string.select_slot_hint)} (${doc.timeZone})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))

                    if (slots.isEmpty()) {
                        EmptyState(
                            icon = Icons.Outlined.EventBusy,
                            message = stringResource(R.string.no_slots_available),
                        )
                    } else {
                        val grouped = remember(slots) { slots.take(36).groupBy { it.localDate } }
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            grouped.forEach { (dateStr, daySlots) ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "${formatLocalDateFriendly(dateStr, locale)} · $dateStr",
                                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        daySlots.forEach { slot ->
                                            Surface(
                                                onClick = { selectedSlot = slot },
                                                shape = MaterialTheme.shapes.small,
                                                color = teal.container.copy(alpha = 0.55f),
                                                border = BorderStroke(1.dp, teal.border),
                                                modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                ) {
                                                    Text(
                                                        text = "${slot.localStartTime} – ${slot.localEndTime}",
                                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = teal.content,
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

                // Patient Reviews Section
                SectionHeader(
                    title = "${stringResource(R.string.nav_reviews)} (${reviews?.totalReviews ?: 0})",
                    icon = Icons.Filled.Star,
                )

                val reviewItems = reviews?.reviews?.content.orEmpty()
                if (reviewItems.isEmpty()) {
                    EmptyState(
                        icon = Icons.Filled.Star,
                        message = stringResource(R.string.no_reviews_yet),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        reviewItems.forEach { rev ->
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
}

@OptIn(ExperimentalMaterial3Api::class)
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
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun fetchList(targetView: String) {
        error = null
        when (val r = repo.safeCall { it.listAppointments(view = targetView) }) {
            is ApiResult.Success -> list = r.data.content
            is ApiResult.Error -> error = r.message
        }
    }

    LaunchedEffect(view) {
        loading = true
        fetchList(view)
        loading = false
    }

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

        // Segmented Clinical Filter Bar matching Web
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MediCareThemeTokens.colors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    "upcoming" to R.string.upcoming_short,
                    "past" to R.string.past_appointments,
                    "all" to R.string.all_appointments,
                ).forEach { (key, resId) ->
                    val selected = view == key
                    Surface(
                        onClick = { view = key },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = stringResource(resId),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }

        ErrorBanner(error)

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    fetchList(view)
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
                            onClick = { onOpenDetail(appt.id) },
                        )
                    }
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
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    var showReschedule by remember { mutableStateOf(false) }
    var slots by remember { mutableStateOf<List<AvailableSlotDto>>(emptyList()) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showReview by remember { mutableStateOf(false) }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    val defaultCancelReason = stringResource(R.string.cancel_reason_default)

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

    val teal = MediCareThemeTokens.colors.teal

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
            title = {
                Text(
                    text = stringResource(R.string.reschedule),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.reschedule_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (slots.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_slots_available),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            slots.take(12).forEach { s ->
                                Surface(
                                    onClick = {
                                        scope.launch {
                                            when (val r = repo.safeCall {
                                                it.rescheduleAppointment(
                                                    appointmentId,
                                                    RescheduleAppointmentRequest(s.startAt),
                                                )
                                            }) {
                                                is ApiResult.Success -> {
                                                    showReschedule = false
                                                    load()
                                                }
                                                is ApiResult.Error -> {
                                                    error = r.message
                                                    showReschedule = false
                                                }
                                            }
                                        }
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = teal.container,
                                    border = BorderStroke(1.dp, teal.border),
                                ) {
                                    Text(
                                        text = "${s.localDate.substring(5)} ${s.localStartTime}",
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = teal.content,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReschedule = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.cancel_appointment),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                OutlinedTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it },
                    label = { Text(stringResource(R.string.cancel_reason_prompt)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.action_confirm),
                    loading = busy,
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                    onClick = {
                        busy = true
                        scope.launch {
                            val reasonStr = cancelReason.trim().ifBlank { defaultCancelReason }
                            when (val r = repo.safeCall {
                                it.cancelAppointment(appointmentId, ReasonRequest(reasonStr))
                            }) {
                                is ApiResult.Success -> {
                                    showCancelDialog = false
                                    load()
                                }
                                is ApiResult.Error -> {
                                    error = r.message
                                    showCancelDialog = false
                                }
                            }
                            busy = false
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showReview) {
        AlertDialog(
            onDismissRequest = { showReview = false },
            title = {
                Text(
                    text = stringResource(R.string.leave_review),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StarSelector(rating) { rating = it }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(stringResource(R.string.review_comment)) },
                        shape = MaterialTheme.shapes.small,
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = stringResource(R.string.submit_review),
                    loading = busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            when (val r = repo.safeCall {
                                it.submitReview(
                                    appointmentId,
                                    CreateReviewRequest(rating, comment.trim().ifBlank { null }),
                                )
                            }) {
                                is ApiResult.Success -> {
                                    showReview = false
                                    load()
                                }
                                is ApiResult.Error -> {
                                    error = r.message
                                    showReview = false
                                }
                            }
                            busy = false
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showReview = false }) {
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

        if (loading) {
            ShimmerListPlaceholder(count = 3, cardHeight = 120.dp)
        } else {
            detail?.let { d ->
                // Main Visit Overview Card
                MediCareCard(
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = d.reason,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${d.doctorName} · ${if (lang == "ar") d.specialtyNameAr else d.specialtyNameEn}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        StatusBadge(status = d.status)
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = formatInstantDisplay(d.startAt, d.doctorTimeZone),
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${formatFeeAmount(d.consultationFee)} ${stringResource(R.string.currency_egp)}",
                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (!d.clinicName.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = buildString {
                                    append(d.clinicName)
                                    if (!d.clinicAddress.isNullOrBlank()) append(" — ${d.clinicAddress}")
                                },
                                style = MaterialTheme.typography.bodySmall,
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

                    if (!d.rejectionReason.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        ErrorBanner(d.rejectionReason)
                    }
                    if (!d.cancellationReason.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        WarningBanner(title = null, message = d.cancellationReason)
                    }
                }

                if (d.status == "PENDING" || d.status == "CONFIRMED") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryOutlinedButton(
                            text = stringResource(R.string.reschedule),
                            icon = Icons.Outlined.Schedule,
                            onClick = { showReschedule = true },
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryOutlinedButton(
                            text = stringResource(R.string.cancel_appointment),
                            isDestructive = true,
                            onClick = { showCancelDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (d.status == "COMPLETED" && d.review == null) {
                    PrimaryButton(
                        text = stringResource(R.string.leave_review),
                        icon = Icons.Filled.Star,
                        onClick = { showReview = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                d.review?.let { rev ->
                    MediCareCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.your_review_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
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

                d.visitNote?.let { vn ->
                    MediCareCard {
                        SectionHeader(
                            title = stringResource(R.string.visit_note),
                            icon = Icons.Outlined.Description,
                        )
                        Spacer(Modifier.height(10.dp))
                        if (!vn.diagnosis.isNullOrBlank()) {
                            Surface(
                                color = teal.container,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, teal.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.diagnosis)}: ${vn.diagnosis}",
                                    color = teal.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${stringResource(R.string.chief_complaint)}: ${vn.chiefComplaint}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (!vn.examination.isNullOrBlank()) {
                                Text(
                                    text = "${stringResource(R.string.examination)}: ${vn.examination}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Text(
                                text = "${stringResource(R.string.assessment)}: ${vn.assessment}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "${stringResource(R.string.plan)}: ${vn.plan}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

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
                                Text(
                                    text = formatInstantDisplay(rx.issuedAt, d.doctorTimeZone),
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                StatusBadge(status = rx.status)
                            }
                            if (!rx.notes.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = rx.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                rx.items.forEach { item ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.medicationName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = "${item.dosage} · ${item.frequency}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (item.durationDays != null) {
                                                Text(
                                                    text = stringResource(R.string.duration_days_short, item.durationDays),
                                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (d.history.isNotEmpty()) {
                    MediCareCard {
                        SectionHeader(
                            title = stringResource(R.string.status_timeline_title),
                            icon = Icons.Outlined.History,
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            d.history.forEach { h ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        StatusBadge(status = h.toStatus)
                                        if (!h.reason.isNullOrBlank()) {
                                            Text(
                                                text = h.reason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatInstantDisplay(h.changedAt, d.doctorTimeZone),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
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
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    // Form inputs
    var condName by remember { mutableStateOf("") }
    var condStatus by remember { mutableStateOf("CHRONIC") }
    var allergySubst by remember { mutableStateOf("") }
    var allergyReact by remember { mutableStateOf("") }
    var allergySeverity by remember { mutableStateOf("MODERATE") }
    var medName by remember { mutableStateOf("") }
    var medDose by remember { mutableStateOf("") }
    var medFreq by remember { mutableStateOf("") }

    val profileSavedStr = stringResource(R.string.profile_saved_msg)
    val teal = MediCareThemeTokens.colors.teal

    fun reloadAll() {
        scope.launch {
            loading = true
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
            loading = false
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
        SecondaryScrollableTabRow(
            selectedTabIndex = tabIdx,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 16.dp,
            divider = { HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder) },
        ) {
            tabs.forEachIndexed { idx, resId ->
                val selected = tabIdx == idx
                Tab(
                    selected = selected,
                    onClick = {
                        savedMsg = null
                        error = null
                        tabIdx = idx
                    },
                    text = {
                        Text(
                            text = stringResource(resId),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ErrorBanner(error)
            SuccessBanner(savedMsg)

            if (loading && profile == null) {
                ShimmerListPlaceholder(count = 3, cardHeight = 100.dp)
            } else {
                AnimatedContent(
                    targetState = tabIdx,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "healthHubTab",
                ) { activeTab ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (activeTab) {
                            0 -> profile?.let { p ->
                                var dob by remember(p) { mutableStateOf(p.dateOfBirth ?: "") }
                                var blood by remember(p) { mutableStateOf(p.bloodType ?: "") }
                                var height by remember(p) { mutableStateOf(p.heightCm?.toString() ?: "") }
                                var weight by remember(p) { mutableStateOf(p.weightKg?.toString() ?: "") }
                                var address by remember(p) { mutableStateOf(p.address ?: "") }
                                var emName by remember(p) { mutableStateOf(p.emergencyContactName ?: "") }
                                var emPhone by remember(p) { mutableStateOf(p.emergencyContactPhone ?: "") }

                                MediCareCard {
                                    SectionHeader(
                                        title = stringResource(R.string.demographics_section),
                                        icon = Icons.Outlined.MedicalInformation,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = dob,
                                            onValueChange = { dob = it },
                                            label = { Text(stringResource(R.string.date_of_birth)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = blood,
                                            onValueChange = { blood = it },
                                            label = { Text(stringResource(R.string.blood_type)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedTextField(
                                                value = height,
                                                onValueChange = { height = it },
                                                label = { Text(stringResource(R.string.height_cm)) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.weight(1f),
                                            )
                                            OutlinedTextField(
                                                value = weight,
                                                onValueChange = { weight = it },
                                                label = { Text(stringResource(R.string.weight_kg)) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        OutlinedTextField(
                                            value = address,
                                            onValueChange = { address = it },
                                            label = { Text(stringResource(R.string.address)) },
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )

                                        Spacer(Modifier.height(4.dp))
                                        HorizontalDivider(color = MediCareThemeTokens.colors.cardBorder)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.emergency_section),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )

                                        OutlinedTextField(
                                            value = emName,
                                            onValueChange = { emName = it },
                                            label = { Text(stringResource(R.string.emergency_name)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = emPhone,
                                            onValueChange = { emPhone = it },
                                            label = { Text(stringResource(R.string.emergency_phone)) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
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

                            1 -> {
                                MediCareCard {
                                    SectionHeader(
                                        title = stringResource(R.string.add_condition_title),
                                        icon = Icons.Outlined.FavoriteBorder,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = condName,
                                            onValueChange = { condName = it },
                                            label = { Text(stringResource(R.string.condition_name)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf("CHRONIC", "ACTIVE", "MANAGED", "RESOLVED").forEach { st ->
                                                FilterChip(
                                                    selected = condStatus == st,
                                                    onClick = { condStatus = st },
                                                    label = { Text(localizedStatusLabel(st)) },
                                                )
                                            }
                                        }
                                        PrimaryButton(
                                            text = stringResource(R.string.action_add),
                                            icon = Icons.Outlined.Add,
                                            enabled = condName.isNotBlank(),
                                            onClick = {
                                                scope.launch {
                                                    when (val r = repo.safeCall {
                                                        it.createCondition(
                                                            MedicalConditionRequest(
                                                                name = condName.trim(),
                                                                status = condStatus,
                                                            )
                                                        )
                                                    }) {
                                                        is ApiResult.Success -> {
                                                            condName = ""
                                                            reloadAll()
                                                        }
                                                        is ApiResult.Error -> error = r.message
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                if (conditions.isEmpty()) {
                                    EmptyState(
                                        icon = Icons.Outlined.FavoriteBorder,
                                        message = stringResource(R.string.no_conditions),
                                    )
                                } else {
                                    conditions.forEach { c ->
                                        MediCareCard(contentPadding = PaddingValues(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = c.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    StatusBadge(status = c.status)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            repo.safeCall { it.deleteCondition(c.id) }
                                                            reloadAll()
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

                            2 -> {
                                MediCareCard {
                                    SectionHeader(
                                        title = stringResource(R.string.add_allergy_title),
                                        icon = Icons.Outlined.WarningAmber,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = allergySubst,
                                            onValueChange = { allergySubst = it },
                                            label = { Text(stringResource(R.string.allergen_substance)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = allergyReact,
                                            onValueChange = { allergyReact = it },
                                            label = { Text(stringResource(R.string.allergy_reaction)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf("MILD", "MODERATE", "SEVERE").forEach { sev ->
                                                FilterChip(
                                                    selected = allergySeverity == sev,
                                                    onClick = { allergySeverity = sev },
                                                    label = { Text(localizedStatusLabel(sev)) },
                                                )
                                            }
                                        }
                                        PrimaryButton(
                                            text = stringResource(R.string.action_add),
                                            icon = Icons.Outlined.Add,
                                            enabled = allergySubst.isNotBlank(),
                                            onClick = {
                                                scope.launch {
                                                    when (val r = repo.safeCall {
                                                        it.createAllergy(
                                                            PatientAllergyRequest(
                                                                substance = allergySubst.trim(),
                                                                reaction = allergyReact.trim().ifBlank { null },
                                                                severity = allergySeverity,
                                                            )
                                                        )
                                                    }) {
                                                        is ApiResult.Success -> {
                                                            allergySubst = ""
                                                            allergyReact = ""
                                                            reloadAll()
                                                        }
                                                        is ApiResult.Error -> error = r.message
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                if (allergies.isEmpty()) {
                                    EmptyState(
                                        icon = Icons.Outlined.WarningAmber,
                                        message = stringResource(R.string.no_allergies),
                                    )
                                } else {
                                    allergies.forEach { a ->
                                        MediCareCard(contentPadding = PaddingValues(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Text(
                                                            text = a.substance,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        StatusBadge(status = a.severity)
                                                    }
                                                    if (!a.reaction.isNullOrBlank()) {
                                                        Text(
                                                            text = a.reaction,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            repo.safeCall { it.deleteAllergy(a.id) }
                                                            reloadAll()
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

                            3 -> {
                                MediCareCard {
                                    SectionHeader(
                                        title = stringResource(R.string.add_medication_title),
                                        icon = Icons.Outlined.Medication,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = medName,
                                            onValueChange = { medName = it },
                                            label = { Text(stringResource(R.string.medication_name)) },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedTextField(
                                                value = medDose,
                                                onValueChange = { medDose = it },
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
                                        }
                                        PrimaryButton(
                                            text = stringResource(R.string.action_add),
                                            icon = Icons.Outlined.Add,
                                            enabled = medName.isNotBlank() && medDose.isNotBlank() && medFreq.isNotBlank(),
                                            onClick = {
                                                scope.launch {
                                                    when (val r = repo.safeCall {
                                                        it.createMedication(
                                                            PatientMedicationRequest(
                                                                name = medName.trim(),
                                                                dosage = medDose.trim(),
                                                                frequency = medFreq.trim(),
                                                                route = "ORAL",
                                                            )
                                                        )
                                                    }) {
                                                        is ApiResult.Success -> {
                                                            medName = ""
                                                            medDose = ""
                                                            medFreq = ""
                                                            reloadAll()
                                                        }
                                                        is ApiResult.Error -> error = r.message
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }

                                if (medications.isEmpty()) {
                                    EmptyState(
                                        icon = Icons.Outlined.Medication,
                                        message = stringResource(R.string.no_medications),
                                    )
                                } else {
                                    medications.forEach { m ->
                                        MediCareCard(contentPadding = PaddingValues(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Text(
                                                            text = m.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                        )
                                                        StatusBadge(status = if (m.active) "ACTIVE" else "INACTIVE")
                                                    }
                                                    Text(
                                                        text = "${m.dosage} · ${m.frequency}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        scope.launch {
                                                            repo.safeCall { it.deleteMedication(m.id) }
                                                            reloadAll()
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

                            4 -> {
                                if (notes.isEmpty()) {
                                    EmptyState(
                                        icon = Icons.Outlined.Description,
                                        message = stringResource(R.string.no_visit_notes),
                                    )
                                } else {
                                    notes.forEach { n ->
                                        MediCareCard {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = n.doctorName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = if (lang == "ar") n.specialtyNameAr else n.specialtyNameEn,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                                Text(
                                                    text = formatInstantDisplay(n.appointmentStartAt ?: n.createdAt),
                                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (!n.diagnosis.isNullOrBlank()) {
                                                Spacer(Modifier.height(10.dp))
                                                Surface(
                                                    color = teal.container,
                                                    shape = MaterialTheme.shapes.small,
                                                    border = BorderStroke(1.dp, teal.border),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(
                                                        text = "${stringResource(R.string.diagnosis)}: ${n.diagnosis}",
                                                        color = teal.content,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(10.dp),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = "${stringResource(R.string.chief_complaint)}: ${n.chiefComplaint}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${stringResource(R.string.assessment)}: ${n.assessment}",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${stringResource(R.string.plan)}: ${n.plan}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }

                            5 -> {
                                if (prescriptions.isEmpty()) {
                                    EmptyState(
                                        icon = Icons.Outlined.Medication,
                                        message = stringResource(R.string.no_prescriptions),
                                    )
                                } else {
                                    prescriptions.forEach { rx ->
                                        MediCareCard {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = rx.doctorName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = formatInstantDisplay(rx.issuedAt),
                                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                StatusBadge(status = rx.status)
                                            }
                                            if (!rx.notes.isNullOrBlank()) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = rx.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(Modifier.height(8.dp))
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
            }
        }
    }
}
