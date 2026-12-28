package com.example.scheduleapp.data.remote
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * @essence модель JSON-ответа RUZ API для расписания недели.
 * @why десериализация ответа `kotlinx.serialization` на границе сети.
 */
@Serializable
data class ScheduleWeekDto(
    val week: WeekInfoDto,
    val days: List<ScheduleDayDto> = emptyList(),
    val group: GroupDto? = null
)

@Serializable
data class WeekInfoDto(
    @SerialName("date_start") val dateStart: String,
    @SerialName("date_end") val dateEnd: String,
    @SerialName("is_odd") val isOdd: Boolean = false
)

@Serializable
data class ScheduleDayDto(
    val weekday: Int,
    val date: String,
    val lessons: List<LessonDto> = emptyList()
)

@Serializable
data class LessonDto(
    val subject: String,
    @SerialName("subject_short") val subjectShort: String = "",
    val type: Int = 0,
    @SerialName("additional_info") val additionalInfo: String = "",
    @SerialName("time_start") val timeStart: String,
    @SerialName("time_end") val timeEnd: String,
    val parity: Int = 0,
    val typeObj: LessonTypeDto? = null,
    val groups: List<GroupDto> = emptyList(),
    val teachers: List<TeacherDto> = emptyList(),
    val auditories: List<AuditoryDto> = emptyList(),
    @SerialName("webinar_url") val webinarUrl: String = "",
    @SerialName("lms_url") val lmsUrl: String = ""
)

@Serializable
data class LessonTypeDto(
    val id: Int,
    val name: String,
    val abbr: String = ""
)

@Serializable
data class GroupDto(
    val id: Int,
    val name: String,
    val level: Int = 0,
    val type: String = "",
    val kind: Int = 0,
    val spec: String = "",
    val year: Int = 0,
    val faculty: FacultyDto? = null
)

@Serializable
data class FacultyDto(
    val id: Int,
    val name: String,
    val abbr: String = ""
)

@Serializable
data class TeacherDto(
    val id: Int,
    val oid: Int = 0,
    @SerialName("full_name") val fullName: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("middle_name") val middleName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val grade: String = "",
    val chair: String = ""
)

@Serializable
data class AuditoryDto(
    val id: Int,
    val name: String = "",
    val building: BuildingDto? = null
)

@Serializable
data class BuildingDto(
    val id: Int,
    val name: String = "",
    val abbr: String = "",
    val address: String = ""
)
