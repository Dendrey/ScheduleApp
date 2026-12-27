package com.example.scheduleapp.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleDtoSmokeTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun `decodes ruz sample without crashing and keeps key fields`() {
        val rawJson = loadResource("ruz_sample_44964.json")

        val dto = json.decodeFromString<ScheduleWeekDto>(rawJson)

        assertEquals("2026.12.07", dto.week.dateStart)
        assertEquals("2026.12.13", dto.week.dateEnd)
        assertTrue(dto.week.isOdd)

        assertFalse("Days list should not be empty", dto.days.isEmpty())
        val firstDay = dto.days.first()
        assertEquals("2026-12-07", firstDay.date)

        val firstLesson = firstDay.lessons.firstOrNull()
        assertNotNull("Expected at least one lesson on first day", firstLesson)
        assertTrue(firstLesson!!.subject.isNotBlank())
        assertTrue(firstLesson.timeStart.isNotBlank())
        assertTrue(firstLesson.timeEnd.isNotBlank())

        assertEquals(44964, dto.group?.id)
    }

    @Test
    fun `ignores unknown fields and handles empty urls`() {
        val rawJson = """
            {
              "unknown_root_field": 123,
              "week": {
                "date_start": "2026.12.07",
                "date_end": "2026.12.13",
                "is_odd": false,
                "extra_flag": true
              },
              "days": [
                {
                  "weekday": 1,
                  "date": "2026-12-07",
                  "lessons": [
                    {
                      "subject": "Тест",
                      "time_start": "09:00",
                      "time_end": "10:35",
                      "webinar_url": "",
                      "lms_url": "",
                      "unexpected_obj": { "a": 1 }
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val dto = json.decodeFromString<ScheduleWeekDto>(rawJson)

        assertEquals("", dto.days.first().lessons.first().webinarUrl)
        assertEquals(emptyList<TeacherDto>(), dto.days.first().lessons.first().teachers)
    }

    private fun loadResource(name: String): String {
        val stream = javaClass.classLoader?.getResourceAsStream(name)
            ?: error("Resource not found: $name")
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
