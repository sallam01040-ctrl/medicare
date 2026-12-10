package com.medicare.android.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class FieldErrorDetail(
    val field: String,
    val message: String,
)

@Serializable
data class ProblemDetail(
    val status: Int = 500,
    val title: String? = null,
    val detail: String = "Request failed",
    val code: String? = null,
    val errors: List<FieldErrorDetail> = emptyList(),
)

@Serializable
data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val role: String,
    val status: String,
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String = "en",
    val hasPhoto: Boolean = false,
    val doctorApprovalStatus: String? = null,
    val doctorRejectionReason: String? = null,
    val createdAt: String = "",
)

@Serializable
data class AuthResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val user: UserDto,
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class LogoutRequest(val refreshToken: String)

@Serializable
data class RegisterPatientRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String = "en",
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val bloodType: String? = null,
)

@Serializable
data class RegisterDoctorRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String = "en",
    val specialtyId: String,
    val licenseNumber: String,
    val bio: String? = null,
    val yearsOfExperience: Int,
    val consultationFee: Double,
    val clinicName: String? = null,
    val clinicAddress: String? = null,
    val timeZone: String = "Africa/Cairo",
)

@Serializable
data class ForgotPasswordRequest(val email: String)

@Serializable
data class ForgotPasswordResponse(val message: String)

@Serializable
data class ResetPasswordRequest(val code: String, val newPassword: String)

@Serializable
data class UpdateProfileRequest(
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String,
)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

@Serializable
data class SpecialtyDto(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val descriptionEn: String? = null,
    val descriptionAr: String? = null,
    val active: Boolean = true,
)

@Serializable
data class DoctorScheduleDto(
    val id: String? = null,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
)

@Serializable
data class UpdateDoctorSchedulesRequest(val schedules: List<DoctorScheduleDto>)

@Serializable
data class DoctorTimeOffDto(
    val id: String,
    val startAt: String,
    val endAt: String,
    val reason: String? = null,
    val createdAt: String = "",
)

@Serializable
data class CreateTimeOffRequest(
    val startAt: String,
    val endAt: String,
    val reason: String? = null,
)

@Serializable
data class AvailableSlotDto(
    val startAt: String,
    val endAt: String,
    val localDate: String,
    val localStartTime: String,
    val localEndTime: String,
)

@Serializable
data class DoctorSlotsResponse(
    val doctorId: String,
    val timeZone: String,
    val slotDurationMinutes: Int,
    val slots: List<AvailableSlotDto>,
)

@Serializable
data class DoctorSummaryDto(
    val id: String,
    val fullName: String,
    val clinicName: String? = null,
    val clinicAddress: String? = null,
    val specialtyId: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val yearsOfExperience: Int,
    val consultationFee: Double,
    val approvalStatus: String,
    val timeZone: String,
    val slotDurationMinutes: Int,
    val hasPhoto: Boolean = false,
    val averageRating: Double = 0.0,
    val totalReviews: Long = 0,
)

@Serializable
data class PublicDoctorDetailDto(
    val id: String,
    val fullName: String,
    val bio: String? = null,
    val clinicName: String? = null,
    val clinicAddress: String? = null,
    val specialtyId: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val yearsOfExperience: Int,
    val consultationFee: Double,
    val timeZone: String,
    val slotDurationMinutes: Int,
    val hasPhoto: Boolean = false,
    val averageRating: Double = 0.0,
    val totalReviews: Long = 0,
    val schedules: List<DoctorScheduleDto> = emptyList(),
)

@Serializable
data class MyDoctorProfileDto(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String = "en",
    val licenseNumber: String,
    val bio: String? = null,
    val clinicName: String? = null,
    val clinicAddress: String? = null,
    val specialtyId: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val yearsOfExperience: Int,
    val consultationFee: Double,
    val approvalStatus: String,
    val rejectionReason: String? = null,
    val timeZone: String,
    val slotDurationMinutes: Int,
    val hasPhoto: Boolean = false,
    val averageRating: Double = 0.0,
    val totalReviews: Long = 0,
)

@Serializable
data class UpdateDoctorProfileRequest(
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String? = null,
    val bio: String? = null,
    val yearsOfExperience: Int,
    val consultationFee: Double,
    val clinicName: String? = null,
    val clinicAddress: String? = null,
    val timeZone: String,
    val slotDurationMinutes: Int,
)

@Serializable
data class PatientProfileDto(
    val id: String,
    val email: String,
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String = "en",
    val hasPhoto: Boolean = false,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val bloodType: String? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val address: String? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
)

@Serializable
data class UpdatePatientProfileRequest(
    val fullName: String,
    val phone: String? = null,
    val preferredLanguage: String? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val bloodType: String? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val address: String? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
)

@Serializable
data class MedicalConditionDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val diagnosedOn: String? = null,
    val status: String,
    val notes: String? = null,
    val createdAt: String = "",
)

@Serializable
data class MedicalConditionRequest(
    val name: String,
    val description: String? = null,
    val diagnosedOn: String? = null,
    val status: String,
    val notes: String? = null,
)

@Serializable
data class PatientAllergyDto(
    val id: String,
    val substance: String,
    val reaction: String? = null,
    val severity: String,
    val notes: String? = null,
    val createdAt: String = "",
)

@Serializable
data class PatientAllergyRequest(
    val substance: String,
    val reaction: String? = null,
    val severity: String,
    val notes: String? = null,
)

@Serializable
data class PatientMedicationDto(
    val id: String,
    val name: String,
    val dosage: String,
    val frequency: String,
    val route: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val notes: String? = null,
    val active: Boolean = true,
)

@Serializable
data class PatientMedicationRequest(
    val name: String,
    val dosage: String,
    val frequency: String,
    val route: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val notes: String? = null,
    val active: Boolean = true,
)

@Serializable
data class PatientClinicalSummaryDto(
    val patient: PatientProfileDto,
    val conditions: List<MedicalConditionDto>,
    val allergies: List<PatientAllergyDto>,
    val medications: List<PatientMedicationDto>,
)

@Serializable
data class BookAppointmentRequest(
    val doctorId: String,
    val startAt: String,
    val reason: String,
    val symptoms: String? = null,
    val symptomsStartedOn: String? = null,
    val notes: String? = null,
)

@Serializable
data class ReasonRequest(val reason: String? = null)

@Serializable
data class RescheduleAppointmentRequest(val newStartAt: String, val reason: String? = null)

@Serializable
data class AppointmentSummaryDto(
    val id: String,
    val patientId: String,
    val patientName: String,
    val doctorId: String,
    val doctorName: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val clinicName: String? = null,
    val doctorTimeZone: String,
    val consultationFee: Double? = null,
    val startAt: String,
    val endAt: String,
    val status: String,
    val reason: String,
    val hasVisitNote: Boolean = false,
    val hasReview: Boolean = false,
)

@Serializable
data class StatusHistoryDto(
    val id: String,
    val fromStatus: String? = null,
    val toStatus: String,
    val reason: String? = null,
    val newStartAt: String? = null,
    val changedAt: String,
)

@Serializable
data class VisitNoteSummaryDto(
    val id: String,
    val chiefComplaint: String,
    val diagnosis: String? = null,
    val examination: String? = null,
    val assessment: String,
    val plan: String,
    val vitalsBp: String? = null,
    val vitalsHeartRate: Int? = null,
    val vitalsTemperatureC: Double? = null,
    val followUpDate: String? = null,
)

@Serializable
data class PrescriptionItemDto(
    val id: String? = null,
    val medicationName: String,
    val dosage: String,
    val frequency: String,
    val route: String,
    val durationDays: Int? = null,
    val instructions: String? = null,
)

@Serializable
data class PrescriptionSummaryDto(
    val id: String,
    val status: String,
    val notes: String? = null,
    val issuedAt: String,
    val items: List<PrescriptionItemDto>,
)

@Serializable
data class ReviewSummaryDto(
    val id: String,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String,
)

@Serializable
data class AppointmentDetailDto(
    val id: String,
    val patientId: String,
    val patientName: String,
    val patientEmail: String,
    val patientPhone: String? = null,
    val doctorId: String,
    val doctorName: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val clinicName: String? = null,
    val clinicAddress: String? = null,
    val doctorTimeZone: String,
    val consultationFee: Double,
    val startAt: String,
    val endAt: String,
    val status: String,
    val reason: String,
    val symptoms: String? = null,
    val rejectionReason: String? = null,
    val cancellationReason: String? = null,
    val cancelledBy: String? = null,
    val history: List<StatusHistoryDto> = emptyList(),
    val visitNote: VisitNoteSummaryDto? = null,
    val prescriptions: List<PrescriptionSummaryDto> = emptyList(),
    val review: ReviewSummaryDto? = null,
)

@Serializable
data class VisitNoteDto(
    val id: String,
    val appointmentId: String,
    val doctorName: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val appointmentStartAt: String? = null,
    val chiefComplaint: String,
    val diagnosis: String? = null,
    val examination: String? = null,
    val assessment: String,
    val plan: String,
    val vitalsBp: String? = null,
    val vitalsHeartRate: Int? = null,
    val vitalsTemperatureC: Double? = null,
    val followUpDate: String? = null,
    val createdAt: String = "",
)

@Serializable
data class UpsertVisitNoteRequest(
    val chiefComplaint: String,
    val diagnosis: String? = null,
    val examination: String? = null,
    val assessment: String,
    val plan: String,
    val vitalsBp: String? = null,
    val vitalsHeartRate: Int? = null,
    val vitalsTemperatureC: Double? = null,
    val followUpDate: String? = null,
)

@Serializable
data class PrescriptionDto(
    val id: String,
    val appointmentId: String,
    val doctorName: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val notes: String? = null,
    val status: String,
    val issuedAt: String,
    val items: List<PrescriptionItemDto>,
)

@Serializable
data class SavePrescriptionRequest(
    val notes: String? = null,
    val items: List<PrescriptionItemDto>,
)

@Serializable
data class CreateReviewRequest(val rating: Int, val comment: String? = null)

@Serializable
data class ReviewDto(
    val id: String,
    val appointmentId: String,
    val doctorId: String,
    val patientDisplayName: String,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String,
)

@Serializable
data class DoctorReviewsResponse(
    val averageRating: Double,
    val totalReviews: Long,
    val reviews: PageResponse<ReviewDto>,
)

@Serializable
data class NotificationDto(
    val id: String,
    val type: String,
    val appointmentId: String? = null,
    val params: Map<String, JsonElement> = emptyMap(),
    val title: String,
    val body: String,
    val read: Boolean,
    val createdAt: String,
)

@Serializable
data class UnreadCountResponse(val count: Long)

@Serializable
data class MarkAllReadResponse(val updated: Int)

@Serializable
data class DashboardResponse(
    val totalUsers: Long,
    val totalPatients: Long,
    val totalDoctors: Long,
    val approvedDoctors: Long,
    val pendingDoctors: Long,
    val totalAppointments: Long,
    val activeSpecialties: Long,
)

@Serializable
data class AdminDoctorDto(
    val id: String,
    val email: String,
    val fullName: String,
    val specialtyNameEn: String,
    val specialtyNameAr: String,
    val licenseNumber: String,
    val approvalStatus: String,
    val consultationFee: Double,
)
