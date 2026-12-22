package com.example.data

import kotlin.math.roundToInt

data class MatchBreakdown(
    val totalPercent: Int,
    val subjectScore: Int,
    val classScore: Int,
    val qualificationScore: Int,
    val experienceScore: Int,
    val salaryScore: Int,
    val locationScore: Int,
    val mediumScore: Int,
    val availabilityScore: Int,
    val salaryLabelEn: String,
    val salaryLabelHi: String,
    val summaryEn: String,
    val summaryHi: String
)

object MatchingEngine {

    private val QUALIFICATION_RANK = mapOf(
        "10th Pass" to 1,
        "12th Pass" to 2,
        "D.El.Ed" to 3,
        "Graduate" to 3,
        "B.Ed" to 4,
        "Postgraduate" to 5,
        "M.Ed" to 6,
        "Ph.D" to 7
    )

    private fun teacherRank(teacher: TeacherProfileEntity): Int {
        var rank = QUALIFICATION_RANK[teacher.highestQualification] ?: 2
        if (teacher.postGraduateQualification.isNotBlank()) rank = maxOf(rank, 5)
        if (teacher.hasBEd) rank = maxOf(rank, 4)
        if (teacher.hasDElEd) rank = maxOf(rank, 3)
        if (teacher.hasCTET || teacher.hasBTET) rank += 1
        return rank
    }

    private fun requiredRank(minQual: String): Int =
        QUALIFICATION_RANK.entries.firstOrNull { minQual.contains(it.key, ignoreCase = true) }?.value ?: 3

    fun calculateMatch(
        teacher: TeacherProfileEntity,
        teacherSubjects: List<String>,
        teacherClasses: List<String>,
        vacancy: VacancyEntity
    ): MatchBreakdown {
        // 1. Subject compatibility (25 pts)
        val subjectScore = when {
            teacherSubjects.any { it.equals(vacancy.subject, ignoreCase = true) } -> 25
            teacher.graduationSubject.equals(vacancy.subject, ignoreCase = true) -> 22
            teacherSubjects.any { vacancy.subject.contains(it, ignoreCase = true) || it.contains(vacancy.subject, ignoreCase = true) } -> 16
            teacherSubjects.isEmpty() -> 8
            else -> 4
        }

        // 2. Class compatibility (15 pts)
        val classScore = when {
            teacherClasses.any { vacancy.requiredClasses.contains(it, ignoreCase = true) || it.contains(vacancy.requiredClasses, ignoreCase = true) } -> 15
            teacherClasses.isNotEmpty() -> 7
            else -> 5
        }

        // 3. Educational qualification (15 pts)
        val tRank = teacherRank(teacher)
        val rRank = requiredRank(vacancy.minQualification)
        val qualificationScore = when {
            tRank >= rRank + 1 -> 15
            tRank >= rRank -> 12
            tRank == rRank - 1 -> 7
            else -> 3
        }

        // 4. Teaching experience (10 pts)
        val experienceScore = when {
            teacher.experienceYears >= vacancy.requiredExperienceYears + 2 -> 10
            teacher.experienceYears >= vacancy.requiredExperienceYears -> 8
            teacher.experienceYears + 1 >= vacancy.requiredExperienceYears -> 5
            else -> 2
        }

        // 5. Salary compatibility (15 pts)
        val minS = vacancy.minSalaryMonthly
        val maxS = vacancy.maxSalaryMonthly
        val exp = teacher.expectedSalary
        val (salaryScore, salaryEn, salaryHi) = when {
            exp <= 0 -> Triple(10, "Set expected salary for exact match", "सटीक वेतन मिलान के लिए अपेक्षित वेतन जोड़ें")
            exp in minS..maxS -> Triple(15, "Good Salary Match", "अच्छा वेतन मेल")
            exp < minS -> Triple(14, "Above Expected Budget", "अपेक्षित से बेहतर वेतन")
            exp <= maxS + 2000 && teacher.isNegotiable -> Triple(11, "Moderate Salary Match (Negotiable)", "मध्यम वेतन मेल (बातचीत योग्य)")
            teacher.minAcceptableSalary in 1..maxS -> Triple(9, "Within Minimum Acceptable Range", "न्यूनतम स्वीकार्य वेतन में")
            else -> Triple(3, "Salary Gap", "वेतन अंतर")
        }

        // 6. Location / Purnia block compatibility (10 pts)
        val locationScore = when {
            teacher.block.equals(vacancy.schoolBlock, ignoreCase = true) -> 10
            teacher.district.equals(vacancy.schoolDistrict, ignoreCase = true) -> 6
            else -> 2
        }

        // 7. Teaching medium (5 pts)
        val mediumScore = when {
            teacher.teachingMedium.equals("Both", ignoreCase = true) || vacancy.teachingMedium.equals("Both", ignoreCase = true) -> 5
            teacher.teachingMedium.equals(vacancy.teachingMedium, ignoreCase = true) -> 5
            else -> 1
        }

        // 8. Availability / employment preference (5 pts)
        val availabilityScore = when {
            teacher.employmentPreference.equals(vacancy.employmentType, ignoreCase = true) -> 5
            else -> 2
        }

        val total = (subjectScore + classScore + qualificationScore + experienceScore +
            salaryScore + locationScore + mediumScore + availabilityScore).coerceIn(0, 100)

        val summaryEn = "School Budget: ₹$minS–₹$maxS • Expected: ₹$exp ($salaryEn)"
        val summaryHi = "स्कूल बजट: ₹$minS–₹$maxS • अपेक्षित: ₹$exp ($salaryHi)"

        return MatchBreakdown(
            totalPercent = total,
            subjectScore = subjectScore,
            classScore = classScore,
            qualificationScore = qualificationScore,
            experienceScore = experienceScore,
            salaryScore = salaryScore,
            locationScore = locationScore,
            mediumScore = mediumScore,
            availabilityScore = availabilityScore,
            salaryLabelEn = salaryEn,
            salaryLabelHi = salaryHi,
            summaryEn = summaryEn,
            summaryHi = summaryHi
        )
    }

    fun formatInr(amount: Int): String {
        val text = amount.toString()
        if (text.length <= 3) return "₹$text"
        val lastThree = text.takeLast(3)
        val rest = text.dropLast(3)
        val formattedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "₹$formattedRest,$lastThree"
    }
}
