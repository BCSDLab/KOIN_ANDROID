package `in`.koreatech.koin.data.response.timetable

import com.google.gson.annotations.SerializedName
import `in`.koreatech.koin.domain.model.timetable.response.Lecture

@Deprecated("use LectureResponseV3 instead")
data class LectureResponse(
    @SerializedName("id")
    val id: Int,
    // "HRD011"
    @SerializedName("code")
    val code: String?,
    // "직업능력개발훈련평가"
    @SerializedName("name")
    val name: String?,
    // "2"
    @SerializedName("grades")
    val grades: String?,
    // "01"
    @SerializedName("lecture_class")
    val lectureClass: String?,
    // "40"
    @SerializedName("regular_number")
    val regularNumber: String?,
    // "HRD학과"
    @SerializedName("department")
    val department: String?,
    // "기공3"
    @SerializedName("target")
    val target: String?,
    // "홍길동"
    @SerializedName("professor")
    val professor: String?,
    // "0" : false / "1" : true
    @SerializedName("is_english")
    val isEnglish: String?,
    // "0"
    @SerializedName("design_score")
    val designScore: String?,
    @SerializedName("is_elearning")
    val isElearning: String?,
    @SerializedName("class_time")
    val classTime: List<Int>
) {
    fun toLecture() = Lecture(
        id = id,
        code = code.orEmpty(),
        name = name.orEmpty(),
        grades = grades.orEmpty(),
        lectureClass = lectureClass.orEmpty(),
        regularNumber = regularNumber.orEmpty(),
        department = department.orEmpty(),
        target = target.orEmpty(),
        professor = professor.orEmpty(),
        isEnglish = isEnglish.orEmpty(),
        designScore = designScore.orEmpty(),
        isElearning = isElearning.orEmpty(),
        classTime = classTime
    )
}
