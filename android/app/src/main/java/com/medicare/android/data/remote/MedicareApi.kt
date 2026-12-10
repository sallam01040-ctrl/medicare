package com.medicare.android.data.remote

import com.medicare.android.data.model.AdminDoctorDto
import com.medicare.android.data.model.AppointmentDetailDto
import com.medicare.android.data.model.AppointmentSummaryDto
import com.medicare.android.data.model.AuthResponse
import com.medicare.android.data.model.BookAppointmentRequest
import com.medicare.android.data.model.ChangePasswordRequest
import com.medicare.android.data.model.CreateReviewRequest
import com.medicare.android.data.model.CreateTimeOffRequest
import com.medicare.android.data.model.DashboardResponse
import com.medicare.android.data.model.DoctorReviewsResponse
import com.medicare.android.data.model.DoctorScheduleDto
import com.medicare.android.data.model.DoctorSlotsResponse
import com.medicare.android.data.model.DoctorSummaryDto
import com.medicare.android.data.model.DoctorTimeOffDto
import com.medicare.android.data.model.ForgotPasswordRequest
import com.medicare.android.data.model.ForgotPasswordResponse
import com.medicare.android.data.model.LoginRequest
import com.medicare.android.data.model.LogoutRequest
import com.medicare.android.data.model.MarkAllReadResponse
import com.medicare.android.data.model.MedicalConditionDto
import com.medicare.android.data.model.MedicalConditionRequest
import com.medicare.android.data.model.MyDoctorProfileDto
import com.medicare.android.data.model.NotificationDto
import com.medicare.android.data.model.PageResponse
import com.medicare.android.data.model.PatientAllergyDto
import com.medicare.android.data.model.PatientAllergyRequest
import com.medicare.android.data.model.PatientClinicalSummaryDto
import com.medicare.android.data.model.PatientMedicationDto
import com.medicare.android.data.model.PatientMedicationRequest
import com.medicare.android.data.model.PatientProfileDto
import com.medicare.android.data.model.PrescriptionDto
import com.medicare.android.data.model.PublicDoctorDetailDto
import com.medicare.android.data.model.ReasonRequest
import com.medicare.android.data.model.RefreshRequest
import com.medicare.android.data.model.RegisterDoctorRequest
import com.medicare.android.data.model.RegisterPatientRequest
import com.medicare.android.data.model.RescheduleAppointmentRequest
import com.medicare.android.data.model.ResetPasswordRequest
import com.medicare.android.data.model.ReviewDto
import com.medicare.android.data.model.SavePrescriptionRequest
import com.medicare.android.data.model.SpecialtyDto
import com.medicare.android.data.model.UnreadCountResponse
import com.medicare.android.data.model.UpdateDoctorProfileRequest
import com.medicare.android.data.model.UpdateDoctorSchedulesRequest
import com.medicare.android.data.model.UpdatePatientProfileRequest
import com.medicare.android.data.model.UpdateProfileRequest
import com.medicare.android.data.model.UpsertVisitNoteRequest
import com.medicare.android.data.model.UserDto
import com.medicare.android.data.model.VisitNoteDto
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface MedicareApi {

    // Auth
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/v1/auth/register/patient")
    suspend fun registerPatient(@Body request: RegisterPatientRequest): Response<AuthResponse>

    @POST("api/v1/auth/register/doctor")
    suspend fun registerDoctor(@Body request: RegisterDoctorRequest): Response<AuthResponse>

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Response<AuthResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body request: LogoutRequest): Response<Unit>

    @POST("api/v1/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @POST("api/v1/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<Unit>

    // Users
    @GET("api/v1/users/me")
    suspend fun getMe(): Response<UserDto>

    @PUT("api/v1/users/me")
    suspend fun updateMe(@Body request: UpdateProfileRequest): Response<UserDto>

    @POST("api/v1/users/me/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<Unit>

    @Multipart
    @POST("api/v1/users/me/photo")
    suspend fun uploadPhoto(@Part file: MultipartBody.Part): Response<UserDto>

    @DELETE("api/v1/users/me/photo")
    suspend fun deletePhoto(): Response<UserDto>

    // Specialties & Public Doctors
    @GET("api/v1/specialties")
    suspend fun getSpecialties(): Response<List<SpecialtyDto>>

    @GET("api/v1/doctors")
    suspend fun searchDoctors(
        @Query("query") query: String? = null,
        @Query("specialtyId") specialtyId: String? = null,
        @Query("availableDate") availableDate: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
    ): Response<PageResponse<DoctorSummaryDto>>

    @GET("api/v1/doctors/{id}")
    suspend fun getPublicDoctor(@Path("id") id: String): Response<PublicDoctorDetailDto>

    @GET("api/v1/doctors/{id}/slots")
    suspend fun getDoctorSlots(
        @Path("id") id: String,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
    ): Response<DoctorSlotsResponse>

    @GET("api/v1/doctors/{id}/reviews")
    suspend fun getDoctorReviews(
        @Path("id") id: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20,
    ): Response<DoctorReviewsResponse>

    // Doctor Self-Service
    @GET("api/v1/doctors/me")
    suspend fun getMyDoctorProfile(): Response<MyDoctorProfileDto>

    @PUT("api/v1/doctors/me")
    suspend fun updateMyDoctorProfile(@Body request: UpdateDoctorProfileRequest): Response<MyDoctorProfileDto>

    @GET("api/v1/doctors/me/schedules")
    suspend fun getMySchedules(): Response<List<DoctorScheduleDto>>

    @PUT("api/v1/doctors/me/schedules")
    suspend fun replaceMySchedules(@Body request: UpdateDoctorSchedulesRequest): Response<List<DoctorScheduleDto>>

    @GET("api/v1/doctors/me/time-off")
    suspend fun getMyTimeOff(): Response<List<DoctorTimeOffDto>>

    @POST("api/v1/doctors/me/time-off")
    suspend fun createTimeOff(@Body request: CreateTimeOffRequest): Response<DoctorTimeOffDto>

    @DELETE("api/v1/doctors/me/time-off/{id}")
    suspend fun deleteTimeOff(@Path("id") id: String): Response<Unit>

    // Patient Self-Service
    @GET("api/v1/patients/me")
    suspend fun getMyPatientProfile(): Response<PatientProfileDto>

    @PUT("api/v1/patients/me")
    suspend fun updateMyPatientProfile(@Body request: UpdatePatientProfileRequest): Response<PatientProfileDto>

    @GET("api/v1/patients/me/conditions")
    suspend fun listConditions(): Response<List<MedicalConditionDto>>

    @POST("api/v1/patients/me/conditions")
    suspend fun createCondition(@Body request: MedicalConditionRequest): Response<MedicalConditionDto>

    @DELETE("api/v1/patients/me/conditions/{id}")
    suspend fun deleteCondition(@Path("id") id: String): Response<Unit>

    @GET("api/v1/patients/me/allergies")
    suspend fun listAllergies(): Response<List<PatientAllergyDto>>

    @POST("api/v1/patients/me/allergies")
    suspend fun createAllergy(@Body request: PatientAllergyRequest): Response<PatientAllergyDto>

    @DELETE("api/v1/patients/me/allergies/{id}")
    suspend fun deleteAllergy(@Path("id") id: String): Response<Unit>

    @GET("api/v1/patients/me/medications")
    suspend fun listMedications(): Response<List<PatientMedicationDto>>

    @POST("api/v1/patients/me/medications")
    suspend fun createMedication(@Body request: PatientMedicationRequest): Response<PatientMedicationDto>

    @DELETE("api/v1/patients/me/medications/{id}")
    suspend fun deleteMedication(@Path("id") id: String): Response<Unit>

    @GET("api/v1/patients/{id}/clinical-summary")
    suspend fun getClinicalSummary(@Path("id") patientId: String): Response<PatientClinicalSummaryDto>

    // Appointments
    @POST("api/v1/appointments")
    suspend fun bookAppointment(@Body request: BookAppointmentRequest): Response<AppointmentDetailDto>

    @GET("api/v1/appointments")
    suspend fun listAppointments(
        @Query("view") view: String = "all",
        @Query("status") status: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 30,
    ): Response<PageResponse<AppointmentSummaryDto>>

    @GET("api/v1/appointments/{id}")
    suspend fun getAppointmentDetail(@Path("id") id: String): Response<AppointmentDetailDto>

    @POST("api/v1/appointments/{id}/confirm")
    suspend fun confirmAppointment(@Path("id") id: String): Response<AppointmentDetailDto>

    @POST("api/v1/appointments/{id}/reject")
    suspend fun rejectAppointment(@Path("id") id: String, @Body request: ReasonRequest): Response<AppointmentDetailDto>

    @POST("api/v1/appointments/{id}/cancel")
    suspend fun cancelAppointment(@Path("id") id: String, @Body request: ReasonRequest): Response<AppointmentDetailDto>

    @POST("api/v1/appointments/{id}/reschedule")
    suspend fun rescheduleAppointment(
        @Path("id") id: String,
        @Body request: RescheduleAppointmentRequest,
    ): Response<AppointmentDetailDto>

    @POST("api/v1/appointments/{id}/complete")
    suspend fun completeAppointment(@Path("id") id: String): Response<AppointmentDetailDto>

    @POST("api/v1/appointments/{id}/no-show")
    suspend fun noShowAppointment(@Path("id") id: String): Response<AppointmentDetailDto>

    // Clinical & Reviews
    @PUT("api/v1/appointments/{id}/visit-note")
    suspend fun upsertVisitNote(
        @Path("id") appointmentId: String,
        @Body request: UpsertVisitNoteRequest,
    ): Response<VisitNoteDto>

    @GET("api/v1/patients/me/visit-notes")
    suspend fun listMyVisitNotes(): Response<List<VisitNoteDto>>

    @POST("api/v1/appointments/{id}/prescriptions")
    suspend fun createPrescription(
        @Path("id") appointmentId: String,
        @Body request: SavePrescriptionRequest,
    ): Response<PrescriptionDto>

    @POST("api/v1/prescriptions/{id}/cancel")
    suspend fun cancelPrescription(@Path("id") id: String): Response<PrescriptionDto>

    @GET("api/v1/patients/me/prescriptions")
    suspend fun listMyPrescriptions(): Response<List<PrescriptionDto>>

    @POST("api/v1/appointments/{id}/review")
    suspend fun submitReview(
        @Path("id") appointmentId: String,
        @Body request: CreateReviewRequest,
    ): Response<ReviewDto>

    // Notifications
    @GET("api/v1/notifications")
    suspend fun listNotifications(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 30,
    ): Response<PageResponse<NotificationDto>>

    @GET("api/v1/notifications/unread-count")
    suspend fun unreadNotificationCount(): Response<UnreadCountResponse>

    @POST("api/v1/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): Response<NotificationDto>

    @POST("api/v1/notifications/read-all")
    suspend fun markAllNotificationsRead(): Response<MarkAllReadResponse>

    // Admin overview fallback
    @GET("api/v1/admin/dashboard")
    suspend fun getAdminDashboard(): Response<DashboardResponse>

    @GET("api/v1/admin/doctors")
    suspend fun getAdminDoctors(
        @Query("approvalStatus") status: String? = "PENDING",
        @Query("size") size: Int = 20,
    ): Response<PageResponse<AdminDoctorDto>>

    @POST("api/v1/admin/doctors/{id}/approve")
    suspend fun approveDoctor(@Path("id") id: String): Response<AdminDoctorDto>
}
