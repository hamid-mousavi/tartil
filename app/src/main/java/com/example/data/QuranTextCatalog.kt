package com.example.data

object ReciterCatalog {
    const val OFFLINE_RECITER_ID = "faqih"

    val reciters: List<ReciterInfo> = listOf(
        ReciterInfo(
            id = OFFLINE_RECITER_ID,
            displayName = "شیخ محمد الفقیه",
            subtitle = "قاری پیش‌فرض • همراه با هایلایت کلمه‌به‌کلمه",
            isOfflinePrimary = true,
            cdnTemplate = "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/{SSS}.mp3"
        ),
        ReciterInfo(
            id = "afasy",
            displayName = "شیخ مشاری العفاسی",
            subtitle = "قرائت آرام و شمرده",
            isOfflinePrimary = false,
            cdnTemplate = "https://server8.mp3quran.net/afs/{SSS}.mp3"
        ),
        ReciterInfo(
            id = "husary",
            displayName = "شیخ محمود خلیل الحصری",
            subtitle = "قرائت آموزشی و واضح",
            isOfflinePrimary = false,
            cdnTemplate = "https://server13.mp3quran.net/husr/{SSS}.mp3"
        )
    )

    fun getById(id: String): ReciterInfo =
        reciters.firstOrNull { it.id == id } ?: reciters.first()
}

object QuranTextCatalog {
    val surahs: List<SurahInfo> = listOf(
        SurahInfo(
            id = 1,
            arabicName = "الفَاتِحَة",
            persianName = "سوره حمد (فاتحه)",
            verses = listOf(
                QuranVerse(1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"),
                QuranVerse(2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ"),
                QuranVerse(3, "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"),
                QuranVerse(4, "مَـٰلِكِ يَوْمِ ٱلدِّينِ"),
                QuranVerse(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"),
                QuranVerse(6, "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ"),
                QuranVerse(7, "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ")
            )
        ),
        SurahInfo(
            id = 2,
            arabicName = "البَقَرَة",
            persianName = "سوره بقره (آغاز)",
            verses = listOf(
                QuranVerse(1, "الٓمٓ"),
                QuranVerse(2, "ذَٰلِكَ ٱلْكِتَـٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ"),
                QuranVerse(3, "ٱلَّذِينَ يُؤْمِنُونَ بِٱلْغَيْبِ وَيُقِيمُونَ ٱلصَّلَوٰةَ وَمِمَّا رَزَقْنَـٰهُمْ يُنفِقُونَ"),
                QuranVerse(4, "وَٱلَّذِينَ يُؤْمِنُونَ بِمَآ أُنزِلَ إِلَيْكَ وَمَآ أُنزِلَ مِن قَبْلِكَ وَبِٱلْـَٔاخِرَةِ هُمْ يُوقِنُونَ"),
                QuranVerse(5, "أُو۟لَـٰٓئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ ۖ وَأُو۟لَـٰٓئِكَ هُمُ ٱلْمُفْلِحُونَ")
            )
        ),
        SurahInfo(
            id = 103,
            arabicName = "العَصْر",
            persianName = "سوره عصر",
            verses = listOf(
                QuranVerse(1, "وَٱلْعَصْرِ"),
                QuranVerse(2, "إِنَّ ٱلْإِنسَـٰنَ لَفِى خُسْرٍ"),
                QuranVerse(3, "إِلَّا ٱلَّذِينَ ءَامَنُوا۟ وَعَمِلُوا۟ ٱلصَّـٰلِحَـٰتِ وَتَوَاصَوْا۟ بِٱلْحَقِّ وَتَوَاصَوْا۟ بِٱلصَّبْرِ")
            )
        ),
        SurahInfo(
            id = 105,
            arabicName = "الفِيل",
            persianName = "سوره فیل",
            verses = listOf(
                QuranVerse(1, "أَلَمْ تَرَ كَيْفَ فَعَلَ رَبُّكَ بِأَصْحَـٰبِ ٱلْفِيلِ"),
                QuranVerse(2, "أَلَمْ يَجْعَلْ كَيْدَهُمْ فِى تَضْلِيلٍ"),
                QuranVerse(3, "وَأَرْسَلَ عَلَيْهِمْ طَيْرًا أَبَابِيلَ"),
                QuranVerse(4, "تَرْمِيهِم بِحِجَارَةٍ مِّن سِجِّيلٍ"),
                QuranVerse(5, "فَجَعَلَهُمْ كَعَصْفٍ مَّأْكُولٍۭ")
            )
        ),
        SurahInfo(
            id = 106,
            arabicName = "قُرَيْش",
            persianName = "سوره قریش",
            verses = listOf(
                QuranVerse(1, "لِإِيلَـٰفِ قُرَيْشٍ"),
                QuranVerse(2, "إِۦلَـٰفِهِمْ رِحْلَةَ ٱلشِّتَآءِ وَٱلصَّيْفِ"),
                QuranVerse(3, "فَلْيَعْبُدُوا۟ رَبَّ هَـٰذَا ٱلْبَيْتِ"),
                QuranVerse(4, "ٱلَّذِىٓ أَطْعَمَهُم مِّن جُوعٍ وَءَامَنَهُم مِّنْ خَوْفٍۭ")
            )
        ),
        SurahInfo(
            id = 107,
            arabicName = "المَاعُون",
            persianName = "سوره ماعون",
            verses = listOf(
                QuranVerse(1, "أَرَءَيْتَ ٱلَّذِى يُكَذِّبُ بِٱلدِّينِ"),
                QuranVerse(2, "فَذَٰلِكَ ٱلَّذِى يَدُعُّ ٱلْيَتِيمَ"),
                QuranVerse(3, "وَلَا يَحُضُّ عَلَىٰ طَعَامِ ٱلْمِسْكِينِ"),
                QuranVerse(4, "فَوَيْلٌ لِّلْمُصَلِّينَ"),
                QuranVerse(5, "ٱلَّذِينَ هُمْ عَن صَلَاتِهِمْ سَاهُونَ"),
                QuranVerse(6, "ٱلَّذِينَ هُمْ يُرَآءُونَ"),
                QuranVerse(7, "وَيَمْنَعُونَ ٱلْمَاعُونَ")
            )
        ),
        SurahInfo(
            id = 108,
            arabicName = "الكَوْثَر",
            persianName = "سوره کوثر",
            verses = listOf(
                QuranVerse(1, "إِنَّآ أَعْطَيْنَـٰكَ ٱلْكَوْثَرَ"),
                QuranVerse(2, "فَصَلِّ لِرَبِّكَ وَٱنْحَرْ"),
                QuranVerse(3, "إِنَّ شَانِئَكَ هُوَ ٱلْأَبْتَرُ")
            )
        ),
        SurahInfo(
            id = 109,
            arabicName = "الكَافِرُون",
            persianName = "سوره کافرون",
            verses = listOf(
                QuranVerse(1, "قُلْ يَـٰٓأَيُّهَا ٱلْكَـٰفِرُونَ"),
                QuranVerse(2, "لَآ أَعْبُدُ مَا تَعْبُدُونَ"),
                QuranVerse(3, "وَلَآ أَنتُمْ عَـٰبِدُونَ مَآ أَعْبُدُ"),
                QuranVerse(4, "وَلَآ أَنَا۠ عَابِدٌ مَّا عَبَدتُّمْ"),
                QuranVerse(5, "وَلَآ أَنتُمْ عَـٰبِدُونَ مَآ أَعْبُدُ"),
                QuranVerse(6, "لَكُمْ دِينُكُمْ وَلِىَ دِينِ")
            )
        ),
        SurahInfo(
            id = 110,
            arabicName = "النَّصْر",
            persianName = "سوره نصر",
            verses = listOf(
                QuranVerse(1, "إِذَا جَآءَ نَصْرُ ٱللَّهِ وَٱلْفَتْحُ"),
                QuranVerse(2, "وَرَأَيْتَ ٱلنَّاسَ يَدْخُلُونَ فِى دِينِ ٱللَّهِ أَفْوَاجًا"),
                QuranVerse(3, "فَسَبِّحْ بِحَمْدِ رَبِّكَ وَٱسْتَغْفِرْهُ ۚ إِنَّهُۥ كَانَ تَوَّابًۢا")
            )
        ),
        SurahInfo(
            id = 111,
            arabicName = "المَسَد",
            persianName = "سوره مسد",
            verses = listOf(
                QuranVerse(1, "تَبَّتْ يَدَآ أَبِى لَهَبٍ وَتَبَّ"),
                QuranVerse(2, "مَآ أَغْنَىٰ عَنْهُ مَالُهُۥ وَمَا كَسَبَ"),
                QuranVerse(3, "سَيَصْلَىٰ نَارًا ذَاتَ لَهَبٍ"),
                QuranVerse(4, "وَٱمْرَأَتُهُۥ حَمَّالَةَ ٱلْحَطَبِ"),
                QuranVerse(5, "فِى جِيدِهَا حَبْلٌ مِّن مَّسَدٍۭ")
            )
        ),
        SurahInfo(
            id = 112,
            arabicName = "الإِخْلَاص",
            persianName = "سوره توحید (اخلاص)",
            verses = listOf(
                QuranVerse(1, "قُلْ هُوَ ٱللَّهُ أَحَدٌ"),
                QuranVerse(2, "ٱللَّهُ ٱلصَّمَدُ"),
                QuranVerse(3, "لَمْ يَلِدْ وَلَمْ يُولَدْ"),
                QuranVerse(4, "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ")
            )
        ),
        SurahInfo(
            id = 113,
            arabicName = "الفَلَق",
            persianName = "سوره فلق",
            verses = listOf(
                QuranVerse(1, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ"),
                QuranVerse(2, "مِن شَرِّ مَا خَلَقَ"),
                QuranVerse(3, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ"),
                QuranVerse(4, "وَمِن شَرِّ ٱلنَّفَّـٰثَـٰتِ فِى ٱلْعُقَدِ"),
                QuranVerse(5, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ")
            )
        ),
        SurahInfo(
            id = 114,
            arabicName = "النَّاس",
            persianName = "سوره ناس",
            verses = listOf(
                QuranVerse(1, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ"),
                QuranVerse(2, "مَلِكِ ٱلنَّاسِ"),
                QuranVerse(3, "إِلَـٰهِ ٱلنَّاسِ"),
                QuranVerse(4, "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ"),
                QuranVerse(5, "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ"),
                QuranVerse(6, "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ")
            )
        )
    )

    fun getSurahById(surahId: Int): SurahInfo =
        surahs.firstOrNull { it.id == surahId } ?: surahs.first()

    fun getNextSurahId(currentSurahId: Int): Int {
        val index = surahs.indexOfFirst { it.id == currentSurahId }
        return if (index in 0 until surahs.lastIndex) surahs[index + 1].id else surahs.first().id
    }

    fun getPreviousSurahId(currentSurahId: Int): Int {
        val index = surahs.indexOfFirst { it.id == currentSurahId }
        return if (index > 0) surahs[index - 1].id else surahs.last().id
    }
}
