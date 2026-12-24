package com.example.data

import java.util.Calendar

data class DhikrStage(
    val arabicText: String,
    val persianReading: String,
    val count: Int
)

data class DailyDhikrItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val arabicText: String,
    val persianReading: String,
    val targetCount: Int,
    val weekdayCalendarValue: Int? = null,
    val stages: List<DhikrStage> = emptyList()
) {
    val isMultiStage: Boolean get() = stages.isNotEmpty()
}

data class ActiveDhikrStageInfo(
    val arabicText: String,
    val persianReading: String,
    val stageCurrent: Int,
    val stageTarget: Int,
    val stageLabel: String
)

object DailyDhikrCatalog {

    val items: List<DailyDhikrItem> = listOf(
        DailyDhikrItem(
            id = "tasbih_zahra",
            title = "تسبیحات حضرت زهرا (س)",
            subtitle = "۳۴ اللّٰهُ أَکْبَرُ • ۳۳ اَلْحَمْدُ لِلّٰهِ • ۳۳ سُبْحانَ اللّٰهِ",
            arabicText = "اللّٰهُ أَكْبَرُ • الْحَمْدُ لِلّٰهِ • سُبْحَانَ اللّٰهِ",
            persianReading = "۳۴ مرتبه الله اکبر، ۳۳ مرتبه الحمدلله، ۳۳ مرتبه سبحان الله",
            targetCount = 100,
            stages = listOf(
                DhikrStage("اللّٰهُ أَكْبَرُ", "الله اکبر", 34),
                DhikrStage("الْحَمْدُ لِلّٰهِ", "الحمدلله", 33),
                DhikrStage("سُبْحَانَ اللّٰهِ", "سبحان الله", 33)
            )
        ),
        DailyDhikrItem(
            id = "salawat",
            title = "صلوات بر پیامبر و آل (ع)",
            subtitle = "۱۰۰ مرتبه",
            arabicText = "اللّٰهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَآلِ مُحَمَّدٍ",
            persianReading = "اللهم صل علی محمد و آل محمد",
            targetCount = 100
        ),
        DailyDhikrItem(
            id = "istighfar",
            title = "استغفار روزانه",
            subtitle = "۷۰ مرتبه",
            arabicText = "أَسْتَغْفِرُ اللّٰهَ رَبِّي وَأَتُوبُ إِلَيْهِ",
            persianReading = "استغفرالله ربی و اتوب الیه",
            targetCount = 70
        ),
        DailyDhikrItem(
            id = "yunusiyyah",
            title = "ذکر یونسیه",
            subtitle = "۱۰۰ مرتبه • رفع غم و اندوه",
            arabicText = "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
            persianReading = "لا اله الا انت سبحانک انی کنت من الظالمین",
            targetCount = 100
        ),
        DailyDhikrItem(
            id = "saturday",
            title = "ذکر روز شنبه",
            subtitle = "۱۰۰ مرتبه • ای پروردگار جهانیان",
            arabicText = "يَا رَبَّ الْعَالَمِينَ",
            persianReading = "ذکر روز شنبه: یا رب العالمین",
            targetCount = 100,
            weekdayCalendarValue = Calendar.SATURDAY
        ),
        DailyDhikrItem(
            id = "sunday",
            title = "ذکر روز یکشنبه",
            subtitle = "۱۰۰ مرتبه • ای صاحب جلال و بزرگواری",
            arabicText = "يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            persianReading = "ذکر روز یکشنبه: یا ذالجلال و الاکرام",
            targetCount = 100,
            weekdayCalendarValue = Calendar.SUNDAY
        ),
        DailyDhikrItem(
            id = "monday",
            title = "ذکر روز دوشنبه",
            subtitle = "۱۰۰ مرتبه • ای برآورنده حاجت‌ها",
            arabicText = "يَا قَاضِيَ الْحَاجَاتِ",
            persianReading = "ذکر روز دوشنبه: یا قاضی الحاجات",
            targetCount = 100,
            weekdayCalendarValue = Calendar.MONDAY
        ),
        DailyDhikrItem(
            id = "tuesday",
            title = "ذکر روز سه‌شنبه",
            subtitle = "۱۰۰ مرتبه • ای مهربان‌ترین مهربانان",
            arabicText = "يَا أَرْحَمَ الرَّاحِمِينَ",
            persianReading = "ذکر روز سه‌شنبه: یا ارحم الراحمین",
            targetCount = 100,
            weekdayCalendarValue = Calendar.TUESDAY
        ),
        DailyDhikrItem(
            id = "wednesday",
            title = "ذکر روز چهارشنبه",
            subtitle = "۱۰۰ مرتبه • ای زنده و پاینده",
            arabicText = "يَا حَيُّ يَا قَيُّومُ",
            persianReading = "ذکر روز چهارشنبه: یا حی یا قیوم",
            targetCount = 100,
            weekdayCalendarValue = Calendar.WEDNESDAY
        ),
        DailyDhikrItem(
            id = "thursday",
            title = "ذکر روز پنج‌شنبه",
            subtitle = "۱۰۰ مرتبه",
            arabicText = "لَا إِلَٰهَ إِلَّا اللّٰهُ الْمَلِكُ الْحَقُّ الْمُبِينُ",
            persianReading = "ذکر روز پنج‌شنبه: لا اله الا الله الملک الحق المبین",
            targetCount = 100,
            weekdayCalendarValue = Calendar.THURSDAY
        ),
        DailyDhikrItem(
            id = "friday",
            title = "ذکر روز جمعه",
            subtitle = "۱۰۰ مرتبه • صلوات تعجیل فرج",
            arabicText = "اللّٰهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَآلِ مُحَمَّدٍ وَعَجِّلْ فَرَجَهُمْ",
            persianReading = "ذکر روز جمعه: اللهم صل علی محمد و آل محمد و عجل فرجهم",
            targetCount = 100,
            weekdayCalendarValue = Calendar.FRIDAY
        )
    )

    fun getById(id: String): DailyDhikrItem =
        items.firstOrNull { it.id == id } ?: items.first()

    fun getTodayWeekdayDhikr(calendarDayOfWeek: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)): DailyDhikrItem =
        items.firstOrNull { it.weekdayCalendarValue == calendarDayOfWeek } ?: getById("friday")

    fun resolveActiveStage(item: DailyDhikrItem, totalCount: Int): ActiveDhikrStageInfo {
        val clamped = totalCount.coerceIn(0, item.targetCount)
        if (!item.isMultiStage) {
            return ActiveDhikrStageInfo(
                arabicText = item.arabicText,
                persianReading = item.persianReading,
                stageCurrent = clamped,
                stageTarget = item.targetCount,
                stageLabel = item.title
            )
        }

        var remaining = clamped
        for ((index, stage) in item.stages.withIndex()) {
            val isLast = index == item.stages.lastIndex
            if (remaining < stage.count || isLast) {
                val stageCurrent = remaining.coerceIn(0, stage.count)
                return ActiveDhikrStageInfo(
                    arabicText = stage.arabicText,
                    persianReading = stage.persianReading,
                    stageCurrent = stageCurrent,
                    stageTarget = stage.count,
                    stageLabel = "مرحله ${index + 1} از ${item.stages.size}"
                )
            }
            remaining -= stage.count
        }

        val last = item.stages.last()
        return ActiveDhikrStageInfo(
            arabicText = last.arabicText,
            persianReading = last.persianReading,
            stageCurrent = last.count,
            stageTarget = last.count,
            stageLabel = item.title
        )
    }
}
