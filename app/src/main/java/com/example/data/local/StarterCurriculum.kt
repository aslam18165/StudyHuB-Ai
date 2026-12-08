package com.example.data.local

import com.example.domain.AiEngineMode
import com.example.domain.AiModelSelection
import com.example.domain.ChapterPriority
import com.example.domain.DailyIntensity
import com.example.domain.MaterialThemeStyle
import com.example.domain.QuestionType
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.domain.UiEffectSettings
import com.example.domain.VerificationStatus
import com.example.ui.theme.DEFAULT_CUSTOM_ACCENT_ARGB

data class SeedChapter(
    val number: Int,
    val title: String,
    val summary: String,
    val topics: List<Pair<String, String>>,
)

data class SeedSubject(
    val nameBn: String,
    val paperLabel: String,
    val category: String,
    val codeLabel: String,
    val chapters: List<SeedChapter>,
)

object StarterCurriculum {
    val subjects: List<SeedSubject> = listOf(
        SeedSubject(
            nameBn = "হিসাববিজ্ঞান",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৫৩",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "হিসাববিজ্ঞান পরিচিতি",
                    summary = "হিসাববিজ্ঞানের ধারণা, উদ্দেশ্য, ব্যবহারকারী ও হিসাব সমীকরণ",
                    topics = listOf(
                        "হিসাববিজ্ঞানের ধারণা ও পরিধি" to "হিসাববিজ্ঞান তথ্যব্যবস্থা, অভ্যন্তরীণ ও বাহ্যিক ব্যবহারকারী",
                        "হিসাব সমীকরণ (A = L + OE)" to "লেনদেনের প্রভাব বিশ্লেষণ, মালিকানাস্বত্বের উপাদান",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "হিসাবের বইসমূহ",
                    summary = "জাবেদা, খতিয়ান, নগদান বই ও ডেবিট-ক্রেডিট নির্ণয়",
                    topics = listOf(
                        "দুতরফা দাখিলা পদ্ধতি ও জাবেদা" to "সাধারণ জাবেদা, বিশেষ জাবেদা ও ডেবিট-ক্রেডিট নীতি",
                        "খতিয়ান ও নগদান বই" to "টি ছক, চলমান জের ছক, দুঘরা ও তিনঘরা নগদান বই",
                    ),
                ),
                SeedChapter(
                    number = 3,
                    title = "ব্যাংক সমন্বয় বিবরণী",
                    summary = "নগদান বই ও ব্যাংক বিবরণীর গরমিলের কারণ ও সমন্বয়",
                    topics = listOf(
                        "গরমিলের কারণ বিশ্লেষণ" to "বকেয়া চেক, ট্রানজিটে জমা, ব্যাংক চার্জ ও সুদ",
                        "সমন্বয় বিবরণী প্রস্তুত" to "একক জের ও সংশোধিত জের পদ্ধতি",
                    ),
                ),
                SeedChapter(
                    number = 4,
                    title = "রেওয়ামিল ও আর্থিক বিবরণী",
                    summary = "রেওয়ামিলের শুদ্ধতা যাচাই, সমন্বয় দাখিলা ও বিশদ আয় বিবরণী",
                    topics = listOf(
                        "রেওয়ামিল ও অনিশ্চিত হিসাব" to "ভুল সংশোধনী দাখিলা ও রেওয়ামিলের সীমাবদ্ধতা",
                        "আর্থিক অবস্থার বিবরণী" to "বিশদ আয় বিবরণী, মালিকানাস্বত্ব ও আর্থিক অবস্থার বিবরণী",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "হিসাববিজ্ঞান",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৫৪",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "অব্যবসায়ী প্রতিষ্ঠানের হিসাব",
                    summary = "প্রাপ্তি ও প্রদান হিসাব, আয়-ব্যয় হিসাব ও মূলধন তহবিল",
                    topics = listOf(
                        "চাঁদা ও অনুদান সমন্বয়" to "বকেয়া ও অগ্রিম চাঁদার হিসাবায়ন",
                        "আয়-ব্যয় হিসাব ও উদ্বৃত্তপত্র" to "প্রারম্ভিক মূলধন তহবিল নির্ণয়",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "অংশীদারি ব্যবসায়ের হিসাব",
                    summary = "লাভ-লোকসান আবণ্টন হিসাব ও অংশীদারদের মূলধন হিসাব",
                    topics = listOf(
                        "মূলধন ও উত্তোলনের সুদ" to "চুক্তিপত্র অনুযায়ী আবণ্টন নীতি",
                        "সুনাম মূল্যায়ন ও পুনর্গঠন" to "নতুন অংশীদার প্রবেশ ও অবসর গ্রহণ",
                    ),
                ),
                SeedChapter(
                    number = 3,
                    title = "যৌথ মূলধনি কোম্পানির মূলধন ও আর্থিক বিবরণী",
                    summary = "শেয়ার ইস্যু, কোম্পানির আয় বিবরণী ও আর্থিক অবস্থার বিবরণী",
                    topics = listOf(
                        "শেয়ার ইস্যু জাবেদা" to "সমহারে, অধিহারে ও অবহারে শেয়ার ইস্যু",
                        "অনুপাত বিশ্লেষণ" to "তারল্য, মুনাফা অর্জন ও সচ্ছলতা অনুপাত",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "ব্যবসায় সংগঠন ও ব্যবস্থাপনা",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৭৭",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "ব্যবসায়ের মৌলিক ধারণা",
                    summary = "শিল্প, বাণিজ্য ও প্রত্যক্ষ সেবার আওতা ও গুরুত্ব",
                    topics = listOf(
                        "ব্যবসায়ের প্রকৃতি ও কার্যাবলি" to "উৎপাদন, বণ্টন ও উপযোগ সৃষ্টি",
                        "ব্যবসায়িক পরিবেশের উপাদান" to "অর্থনৈতিক, সামাজিক, রাজনৈতিক ও আইনগত পরিবেশ",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "এক-মালিকানা ও অংশীদারি ব্যবসায়",
                    summary = "বৈশিষ্ট্য, গঠন প্রক্রিয়া ও অংশীদারি চুক্তিপত্র",
                    topics = listOf(
                        "এক-মালিকানা ব্যবসায়ের উপযোগিতা" to "সুবিধা, সীমাবদ্ধতা ও প্রসারের কারণ",
                        "অংশীদারি ব্যবসায়ের নিবন্ধন ও বিলোপসাধন" to "অংশীদারদের প্রকারভেদ ও দায়বদ্ধতা",
                    ),
                ),
                SeedChapter(
                    number = 3,
                    title = "যৌথ মূলধনি ব্যবসায় ও সমবায় সমিতি",
                    summary = "কোম্পানি গঠন, স্মারকলিপি, পরিমেল নিয়মাবলি ও সমবায় নীতি",
                    topics = listOf(
                        "স্মারকলিপি ও পরিমেল নিয়মাবলি" to "প্রাইভেট ও পাবলিক লিমিটেড কোম্পানির পার্থক্য",
                        "সমবায় সমিতির মূলনীতি" to "সমবায়ের প্রকারভেদ ও আর্থ-সামাজিক অবদান",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "ব্যবসায় সংগঠন ও ব্যবস্থাপনা",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৭৮",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "ব্যবস্থাপনার ধারণা ও নীতিমালা",
                    summary = "ব্যবস্থাপনার কার্যাবলি ও হেনরি ফেয়লের ১৪টি নীতি",
                    topics = listOf(
                        "ব্যবস্থাপনা চক্র" to "পরিকল্পনা, সংগঠন, কর্মীসংস্থান, নির্দেশনা, প্রেষণা ও নিয়ন্ত্রণ",
                        "বৈজ্ঞানিক ও আধুনিক ব্যবস্থাপনা" to "এফ. ডব্লিউ. টেলর ও হেনরি ফেয়লের অবদান",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "পরিকল্পনা ও সংগঠন কাঠামো",
                    summary = "পরিকল্পনার প্রকারভেদ ও সংগঠন কাঠামোর ধরণ",
                    topics = listOf(
                        "পরিকল্পনার ধাপ ও সীমাবদ্ধতা" to "লক্ষ্য, নীতি, পদ্ধতি, বাজেট ও কৌশল",
                        "কর্তৃত্ব অর্পণ ও বিকেন্দ্রীকরণ" to "সরলরৈখিক, কার্যভিত্তিক ও ম্যাট্রিক্স সংগঠন",
                    ),
                ),
                SeedChapter(
                    number = 3,
                    title = "নেতৃত্ব, প্রেষণা ও নিয়ন্ত্রণ",
                    summary = "নেতৃত্বের ধরন, ম্যাসলোর চাহিদা সোপান ও নিয়ন্ত্রণ কৌশল",
                    topics = listOf(
                        "প্রেষণা তত্ত্বসমূহ" to "ম্যাসলো, হার্জবার্গ ও ম্যাকগ্রেগরের তত্ত্ব",
                        "নিয়ন্ত্রণ প্রক্রিয়া" to "আদর্শ মান নির্ণয়, বিচ্যুতি বিশ্লেষণ ও সংশোধন",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "ফিন্যান্স, ব্যাংকিং ও বিমা",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৯২",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "অর্থায়নের সূচনা",
                    summary = "অর্থায়নের নীতিমালা, লক্ষ্য ও ব্যবসায় অর্থায়নের ভূমিকা",
                    topics = listOf(
                        "মুনাফা সর্বাধিকরণ বনাম সম্পদ সর্বাধিকরণ" to "ঝুঁকি-মুনাফা সমন্বয় ও তারল্য নীতি",
                        "আর্থিক ব্যবস্থাপকের কার্যাবলি" to "বিনিয়োগ, অর্থায়ন ও লভ্যাংশ সিদ্ধান্ত",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "অর্থের সময়মূল্য",
                    summary = "ভবিষ্যৎ মূল্য, বর্তমান মূল্য, বার্ষিক বৃত্তি ও কার্যকরী সুদের হার",
                    topics = listOf(
                        "চক্রবৃদ্ধিকরণ ও বাট্টাকরণ" to "এককালীন অর্থ ও মিশ্র নগদ প্রবাহের মূল্যায়ন",
                        "প্রকৃত সুদের হার (EAR)" to "বছরে একাধিকবার চক্রবৃদ্ধির প্রভাব",
                    ),
                ),
                SeedChapter(
                    number = 3,
                    title = "মূলধন বাজেটিং ও মূলধন ব্যয়",
                    summary = "NPV, IRR, Payback Period এবং WACC নির্ণয়",
                    topics = listOf(
                        "বিনিয়োগ মূল্যায়ন কৌশল" to "গড় মুনাফার হার, পরিশোধকাল, নিট বর্তমান মূল্য",
                        "ভারযুক্ত গড় মূলধন ব্যয় (WACC)" to "ঋণ, অগ্রাধিকার ও সাধারণ শেয়ারের ব্যয়",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "ফিন্যান্স, ব্যাংকিং ও বিমা",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৯৩",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "ব্যাংক ব্যবস্থার প্রাথমিক ধারণা ও কেন্দ্রীয় ব্যাংক",
                    summary = "ব্যাংকের শ্রেণিবিভাগ, কেন্দ্রীয় ব্যাংকের ঋণ নিয়ন্ত্রণ পদ্ধতি",
                    topics = listOf(
                        "বাণিজ্যিক বনাম কেন্দ্রীয় ব্যাংক" to "তালিকাভুক্ত ব্যাংক ও অর্থনৈতিক উন্নয়নে ভূমিকা",
                        "ঋণ নিয়ন্ত্রণ নীতি" to "ব্যাংক হার, খোলাবাজার নীতি ও নগদ জমার অনুপাত",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "ইলেকট্রনিক ব্যাংকিং ও হস্তান্তরযোগ্য ঋণের দলিল",
                    summary = "এটিএম, মোবাইল ব্যাংকিং, চেক ও বিনিময় বিল",
                    topics = listOf(
                        "আধুনিক ব্যাংকিং সেবা" to "অনলাইন ব্যাংকিং, RTGS, EFT ও কার্ড সেবা",
                        "চেকের প্রকারভেদ ও অমর্যাদা" to "বাহক, হুকুম ও দাগকাটা চেকের বৈশিষ্ট্য",
                    ),
                ),
                SeedChapter(
                    number = 3,
                    title = "বিমার মৌলিক ধারণা",
                    summary = "জীবন বিমা, অগ্নি ও নৌ বিমার নীতিমালা",
                    topics = listOf(
                        "বিমাযোগ্য স্বার্থ ও চরম সদ্বিশ্বাস" to "ক্ষতিপূরণ, স্থলাভিষিক্তকরণ ও আনুপাতিক অংশগ্রহণ",
                        "জীবন ও সাধারণ বিমা" to "প্রিমিয়াম, সমর্পণ মূল্য ও দাবি নিষ্পত্তি",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "উৎপাদন ব্যবস্থাপনা ও বিপণন",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৮৬",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "উৎপাদন ও উৎপাদনের উপকরণ",
                    summary = "উপযোগ সৃষ্টি, উৎপাদনশীলতা ও ভূমি-শ্রম-মূলধন-সংগঠন",
                    topics = listOf(
                        "উপযোগের প্রকারভেদ" to "রূপগত, স্থানগত, সময়গত, স্বত্বগত ও সেবাগত উপযোগ",
                        "উৎপাদনশীলতা পরিমাপ" to "মোট, শ্রম, যন্ত্র ও মূলধন উৎপাদনশীলতা",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "উৎপাদনের মাত্রা ও বিন্যাস",
                    summary = "কারখানার অবস্থান নির্বাচন, পণ্যের মান ব্যবস্থাপনা (TQM)",
                    topics = listOf(
                        "কাম্য উৎপাদন মাত্রা" to "অভ্যন্তরীণ ও বাহ্যিক ব্যয় সংকোচ",
                        "পণ্য বিন্যাস ও মান নিয়ন্ত্রণ" to "ISO মানদণ্ড ও মান চক্র",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "উৎপাদন ব্যবস্থাপনা ও বিপণন",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "নমুনা-২৮৭",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "বিপণন পরিচিতি ও বিপণন পরিবেশ",
                    summary = "প্রয়োজন, অভাব, চাহিদা, বাজারজাতকরণ মিশ্রণ (4P)",
                    topics = listOf(
                        "বিপণন মতবাদসমূহ" to "উৎপাদন, পণ্য, বিক্রয়, বিপণন ও সামাজিক বিপণন",
                        "বিপণন মিশ্রণ (4P)" to "পণ্য, মূল্য, স্থান ও প্রসার কৌশল",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "পণ্য, মূল্য নির্ধারণ ও বণ্টন প্রণালি",
                    summary = "পণ্যের জীবনচক্র, ব্র্যান্ডিং, প্যাকেজিং ও বিজ্ঞাপন",
                    topics = listOf(
                        "পণ্যের জীবনচক্র (PLC)" to "সূচনা, প্রবৃদ্ধি, পূর্ণতা ও পতন স্তর",
                        "বণ্টন ও প্রসার কৌশল" to "পাইকার, খুচরা বিক্রেতা ও বিক্রয় প্রসার",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "বাংলা",
            paperLabel = "১ম পত্র",
            category = "আবশ্যিক",
            codeLabel = "নমুনা-১০১",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "গদ্য অংশ (পাঠ্যবই অনুযায়ী যাচাই করুন)",
                    summary = "সৃজনশীল ও বহুনির্বাচনি প্রস্তুতির জন্য পাঠ্য গদ্যসমূহ যোগ/যাচাই করুন",
                    topics = listOf(
                        "মূলভাব ও লেখক পরিচিতি" to "গদ্যের প্রেক্ষাপট, শব্দার্থ ও চরিত্র বিশ্লেষণ",
                        "সৃজনশীল অনুশীলন" to "জ্ঞান, অনুধাবন, প্রয়োগ ও উচ্চতর দক্ষতা",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "পদ্য ও সহপাঠ অংশ",
                    summary = "কবিতা, নাটক ও উপন্যাস বোর্ড সিলেবাস অনুযায়ী যাচাই করুন",
                    topics = listOf(
                        "কবিতার মূলভাব ও ছন্দ-অলংকার" to "চরণ বিশ্লেষণ ও সৃজনশীল প্রশ্ন",
                        "সহপাঠ (উপন্যাস ও নাটক)" to "প্রধান চরিত্র ও ঘটনাপ্রবাহ",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "বাংলা",
            paperLabel = "২য় পত্র",
            category = "আবশ্যিক",
            codeLabel = "নমুনা-১০২",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "বাংলা ব্যাকরণ",
                    summary = "উচ্চারণ রীতি, বানান নিয়ম, সমাস, উপসর্গ ও বাক্যতত্ত্ব",
                    topics = listOf(
                        "শব্দ গঠন ও বানান শুদ্ধি" to "বাংলা একাডেমির প্রমিত বানান নিয়ম",
                        "বাক্য প্রকরণ ও পারিভাষিক শব্দ" to "বাক্য রূপান্তর ও প্রায়োগিক ব্যাকরণ",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "নির্মিতি অংশ",
                    summary = "আবেদনপত্র, প্রতিবেদন, ভাবসম্প্রসারণ, সংলাপ ও প্রবন্ধ রচনা",
                    topics = listOf(
                        "প্রতিবেদন ও পত্রলিখন" to "বাণিজ্যিক পত্র, সংবাদ প্রতিবেদন ও আবেদনপত্র",
                        "প্রবন্ধ ও ভাবসম্প্রসারণ" to "তথ্যভিত্তিক কাঠামো ও উপস্থাপন",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "ইংরেজি",
            paperLabel = "১ম ও ২য় পত্র",
            category = "আবশ্যিক",
            codeLabel = "নমুনা-১০৭/১০৮",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "Reading Comprehension & Vocabulary",
                    summary = "Seen/Unseen passage, Flow-chart, Summary ও Cloze test",
                    topics = listOf(
                        "Passage & Flow-Chart Practice" to "Information transfer and summary writing",
                        "Cloze Test & Rearranging" to "Context-based vocabulary and cohesion",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "Grammar & Composition",
                    summary = "Preposition, Right Form of Verbs, Narration, Modifiers ও Essay",
                    topics = listOf(
                        "Core Grammar Rules" to "Sentence connectors, modifiers, completing sentences",
                        "Formal Writing" to "Formal letter, report, paragraph & composition",
                    ),
                ),
            ),
        ),
        SeedSubject(
            nameBn = "তথ্য ও যোগাযোগ প্রযুক্তি (ICT)",
            paperLabel = "আবশ্যিক",
            category = "আবশ্যিক",
            codeLabel = "নমুনা-২৭৫",
            chapters = listOf(
                SeedChapter(
                    number = 1,
                    title = "বিশ্ব ও বাংলাদেশ প্রেক্ষিত ও কমিউনিকেশন সিস্টেম",
                    summary = "ভার্চুয়াল রিয়েলিটি, AI, বায়োমেট্রিক্স, নেটওয়ার্ক টপোলজি",
                    topics = listOf(
                        "ডেটা কমিউনিকেশন ও নেটওয়ার্ক" to "ব্যান্ডউইথ, মাধ্যম, ওয়্যারলেস প্রযুক্তি ও টপোলজি",
                        "তথ্যপ্রযুক্তির নৈতিকতা ও ব্যবহার" to "ক্লাউড কম্পিউটিং ও সাইবার নিরাপত্তা",
                    ),
                ),
                SeedChapter(
                    number = 2,
                    title = "সংখ্যা পদ্ধতি, ডিজিটাল ডিভাইস, HTML ও C প্রোগ্রামিং",
                    summary = "রূপান্তর, লজিক গেইট, ওয়েব ডিজাইন ও প্রোগ্রামিং লজিক",
                    topics = listOf(
                        "সংখ্যা পদ্ধতি ও লজিক গেইট" to "বাইনারি-হেক্সা রূপান্তর, ২-এর পরিপূরক, মৌলিক ও সার্বজনীন গেইট",
                        "HTML এবং C প্রোগ্রামিং ও ডেটাবেজ" to "টেবিল, হাইপারলিঙ্ক, লুপ, শর্ত এবং SQL কুয়েরি",
                    ),
                ),
            ),
        ),
    )

    suspend fun seedIntoDatabase(dao: StudyDao) {
        subjects.forEachIndexed { sIdx, seedSubject ->
            val subjectId = dao.insertSubject(
                SubjectEntity(
                    nameBn = seedSubject.nameBn,
                    paperLabel = seedSubject.paperLabel,
                    category = seedSubject.category,
                    codeLabel = seedSubject.codeLabel,
                    displayOrder = sIdx + 1,
                    isStarterTemplate = true,
                )
            )
            seedSubject.chapters.forEachIndexed { cIdx, seedChapter ->
                val chapterId = dao.insertChapter(
                    ChapterEntity(
                        subjectId = subjectId,
                        chapterNumber = seedChapter.number,
                        titleBn = seedChapter.title,
                        summaryBn = seedChapter.summary,
                        isCompleted = false,
                        isBookmarked = false,
                        noteText = "",
                        noteUpdatedAt = 0L,
                        verificationStatus = VerificationStatus.STARTER_UNVERIFIED,
                        orderIndex = cIdx + 1,
                        priorityLevel = ChapterPriority.NORMAL,
                    )
                )
                seedChapter.topics.forEachIndexed { tIdx, (title, subtopics) ->
                    dao.insertTopic(
                        SyllabusTopicEntity(
                            chapterId = chapterId,
                            titleBn = title,
                            subtopicsText = subtopics,
                            isCompleted = false,
                            isBookmarked = false,
                            verificationStatus = VerificationStatus.STARTER_UNVERIFIED,
                            orderIndex = tIdx + 1,
                        )
                    )
                }
            }
        }
    }
}

data class BackupChapterNode(
    val chapter: ChapterEntity,
    val topics: List<SyllabusTopicEntity>,
    val flashcards: List<FlashcardEntity>,
    val practiceQuestions: List<PracticeQuestionEntity>,
)

data class BackupSubjectNode(
    val subject: SubjectEntity,
    val chapters: List<BackupChapterNode>,
)

data class BackupPreferencesSnapshot(
    val dailyIntensity: DailyIntensity = DailyIntensity.BALANCED,
    val targetDays: Int? = null,
    val dailyStudyMinutes: Int? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val materialThemeStyle: MaterialThemeStyle = MaterialThemeStyle.MATERIAL_YOU,
    val themeColorPreset: ThemeColorPreset = ThemeColorPreset.DYNAMIC,
    val customAccentColorArgb: Long = DEFAULT_CUSTOM_ACCENT_ARGB,
    val textMergeMode: TextMergeMode = TextMergeMode.OFF,
    val aiModelSelection: AiModelSelection = AiModelSelection.AUTO,
    val aiEngineMode: AiEngineMode = AiEngineMode.FIREBASE_AI_LOGIC,
    val preferOfflineMode: Boolean = false,
    val uiEffects: UiEffectSettings? = null,
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: Long,
    val subjects: List<BackupSubjectNode>,
    val activityDays: List<StudyActivityDayEntity>,
    val preferences: BackupPreferencesSnapshot? = null,
)

internal fun VerificationStatus.toLabelBn(): String = when (this) {
    VerificationStatus.USER_VERIFIED -> "ব্যবহারকারী যাচাইকৃত"
    VerificationStatus.AI_APPROVED -> "AI অনুমোদিত"
    VerificationStatus.STARTER_UNVERIFIED -> "নমুনা (যাচাই বাকি)"
}
