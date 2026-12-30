package `in`.koreatech.koin.data.response.timetable

import com.google.gson.annotations.SerializedName
import `in`.koreatech.koin.domain.model.timetable.response.TimetableLecture

@Deprecated("use TimetableLectureResponseV3 instead")
data class TimetableLectureResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("lecture_id")
    val lectureId: Int?,
    // "38"
    @SerializedName("regular_number")
    val regularNumber: String?,
    // "ARB244"
    @SerializedName("code")
    val code: String?,
    // "0"
    @SerializedName("design_score")
    val designScore: String?,
    @SerializedName("class_infos")
    val classInfos: List<TimetableLectureClassInfoResponse>,
    @SerializedName("memo")
    val memo: String?,
    // "3"
    @SerializedName("grades")
    val grades: String?,
    // "한국사"
    @SerializedName("class_title")
    val classTitle: String?,
    // "01"
    @SerializedName("lecture_class")
    val lectureClass: String?,
    // "디자 1 건축"
    @SerializedName("target")
    val target: String?,
    // "이돈우"
    @SerializedName("professor")
    val professor: String?,
    // "디자인ㆍ건축공학부"
    @SerializedName("department")
    val department: String?
) {
    fun toTimetableLecture() = TimetableLecture(
        id = id,
        lectureId = lectureId ?: 0,
        regularNumber = regularNumber.orEmpty(),
        code = code.orEmpty(),
        designScore = designScore.orEmpty(),
        classInfos = classInfos.map { it.toTimetableLectureClassInfo() },
        memo = memo.orEmpty(),
        grades = grades.orEmpty(),
        classTitle = classTitle.orEmpty(),
        lectureClass = lectureClass.orEmpty(),
        target = target.orEmpty(),
        professor = professor.orEmpty(),
        department = department.orEmpty()
    )
}
