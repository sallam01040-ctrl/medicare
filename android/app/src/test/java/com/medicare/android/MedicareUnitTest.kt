package com.medicare.android

import com.medicare.android.data.model.AuthResponse
import com.medicare.android.data.model.DoctorSlotsResponse
import com.medicare.android.data.repository.ProblemParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicareUnitTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Test
    fun problemParserExtractsCodeAndFieldErrors() {
        val body = """
            {
              "status": 409,
              "title": "Conflict",
              "detail": "The selected appointment slot is no longer available.",
              "code": "SLOT_UNAVAILABLE",
              "errors": [{"field": "startAt", "message": "Taken"}]
            }
        """.trimIndent()

        val err = ProblemParser.parse(json, 409, body)
        assertEquals(409, err.status)
        assertEquals("SLOT_UNAVAILABLE", err.code)
        assertTrue(err.message.contains("no longer available"))
        assertTrue(err.message.contains("startAt: Taken"))
    }

    @Test
    fun deserializesAuthAndSlotsResponsesCleanly() {
        val authJson = """
            {
              "accessToken": "acc.jwt.token",
              "refreshToken": "ref.token",
              "expiresInSeconds": 900,
              "user": {
                "id": "11111111-1111-1111-1111-111111111111",
                "email": "patient@medicare.local",
                "role": "PATIENT",
                "status": "ACTIVE",
                "fullName": "Ahmed Samir",
                "preferredLanguage": "ar",
                "hasPhoto": false
              }
            }
        """.trimIndent()

        val auth = json.decodeFromString<AuthResponse>(authJson)
        assertEquals("PATIENT", auth.user.role)
        assertEquals("ar", auth.user.preferredLanguage)
        assertEquals(900L, auth.expiresInSeconds)

        val slotsJson = """
            {
              "doctorId": "22222222-2222-2222-2222-222222222222",
              "timeZone": "Africa/Cairo",
              "slotDurationMinutes": 30,
              "slots": [
                {
                  "startAt": "2026-12-15T08:00:00Z",
                  "endAt": "2026-12-15T08:30:00Z",
                  "localDate": "2026-12-15",
                  "localStartTime": "10:00",
                  "localEndTime": "10:30"
                }
              ]
            }
        """.trimIndent()

        val slots = json.decodeFromString<DoctorSlotsResponse>(slotsJson)
        assertEquals(1, slots.slots.size)
        assertEquals("10:00", slots.slots[0].localStartTime)
    }
}
