package com.example.data.ai

import com.example.data.local.ChapterEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.PracticeQuestionEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiSuggestionActionType
import com.example.domain.AiSuggestionItem
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskTier
import com.example.domain.ChapterPriority
import com.example.domain.ChapterRevisionRecord
import com.example.domain.DailyRecommendationItem
import com.example.domain.QuestionType
import com.example.domain.RevisionConfidence
import com.example.domain.SubjectDifficulty
import com.example.domain.SubjectDifficultyProfile
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

data class HscSubjectCatalogEntry(
    val nameBn: String,
    val paperLabel: String,
    val category: String,
    val codeLabel: String,
    val defaultDifficulty: SubjectDifficulty,
    val reasonBn: String,
)

object ContextualAiSuggestionEngine {

    private val HSC_SUBJECT_CATALOG = listOf(
        HscSubjectCatalogEntry(
            nameBn = "অর্থনীতি",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "১০৯",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "HSC ব্যবসায় শিক্ষার অন্যতম গুরুত্বপূর্ণ ঐচ্ছিক/চতুর্থ বিষয়—ব্যষ্টিক অর্থনীতি ও চাহিদা-যোগান অংশ বোর্ড পরীক্ষার জন্য অপরিহার্য।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "অর্থনীতি",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "১১০",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "বাংলাদেশের অর্থনীতি, ব্যাংকিং ও বাণিজ্য কাঠামো বুঝতে অর্থনীতি ২য় পত্র সিলেবাস সম্পূর্ণ করে।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "ফিন্যান্স, ব্যাংকিং ও বীমা",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৯২",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "অর্থের সময়মূল্য, ঝুঁকি ও মূলধন বাজেটিং অংশ গাণিতিক নম্বর বাড়াতে সাহায্য করে।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "ফিন্যান্স, ব্যাংকিং ও বীমা",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৯৩",
            defaultDifficulty = SubjectDifficulty.MEDIUM,
            reasonBn = "ব্যাংকিং, কেন্দ্রীয় ব্যাংক ও বীমা অধ্যায়গুলোতে সৃজনশীল প্রশ্ন খুব কমন আসে।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "উৎপাদন ব্যবস্থাপনা ও বিপণন",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৮৬",
            defaultDifficulty = SubjectDifficulty.MEDIUM,
            reasonBn = "অপেক্ষাকৃত সহজ ও উচ্চ নম্বর তোলার জন্য আদর্শ ব্যবসায় শিক্ষা বিষয়।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "উৎপাদন ব্যবস্থাপনা ও বিপণন",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৮৭",
            defaultDifficulty = SubjectDifficulty.MEDIUM,
            reasonBn = "বিপণন কৌশল, বণ্টন প্রণালী ও বিজ্ঞাপন অধ্যায়গুলো দ্রুত আয়ত্ত করা যায়।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "হিসাববিজ্ঞান",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৫৩",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "জাবেদা, খতিয়ান ও আর্থিক বিবরণী নিয়মিত অনুশীলন না করলে নম্বর কমে যেতে পারে।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "হিসাববিজ্ঞান",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৫৪",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "যৌথমূলধনী কোম্পানির আর্থিক বিবরণী ও নগদ প্রবাহের জন্য নিয়মিত সময় দেওয়া জরুরি।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "ব্যবসায় সংগঠন ও ব্যবস্থাপনা",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৭৭",
            defaultDifficulty = SubjectDifficulty.MEDIUM,
            reasonBn = "ব্যবসায়ের মৌলিক ভিত্তি ও একমালিকানা-অংশীদারি সংগঠন দ্রুত প্রস্তুত করা যায়।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "ব্যবসায় সংগঠন ও ব্যবস্থাপনা",
            paperLabel = "২য় পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "২৭৮",
            defaultDifficulty = SubjectDifficulty.MEDIUM,
            reasonBn = "পরিকল্পনা, নেতৃত্ব ও নিয়ন্ত্রণ অধ্যায়গুলো বোর্ড পরীক্ষায় নিয়মিত আসে।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "পরিসংখ্যান",
            paperLabel = "১ম পত্র",
            category = "ব্যবসায় শিক্ষা",
            codeLabel = "১২৯",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "গড়, মধ্যমা, পরিমিত ব্যবধানের মতো গাণিতিক অধ্যায়ে পূর্ণ নম্বর তোলা সম্ভব।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "তথ্য ও যোগাযোগ প্রযুক্তি",
            paperLabel = "একক পত্র",
            category = "আবশ্যিক",
            codeLabel = "২৭৫",
            defaultDifficulty = SubjectDifficulty.MEDIUM,
            reasonBn = "সংখ্যা পদ্ধতি ও HTML অংশে নিয়মিত অনুশীলন করলে সহজেই A+ পাওয়া যায়।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "বাংলা",
            paperLabel = "১ম পত্র",
            category = "আবশ্যিক",
            codeLabel = "১০১",
            defaultDifficulty = SubjectDifficulty.EASY,
            reasonBn = "আবশ্যিক বিষয় হিসেবে গদ্য-পদ্য ও সৃজনশীল রিভিশন রুটিনে রাখা প্রয়োজন।",
        ),
        HscSubjectCatalogEntry(
            nameBn = "ইংরেজি",
            paperLabel = "১ম পত্র",
            category = "আবশ্যিক",
            codeLabel = "১০৭",
            defaultDifficulty = SubjectDifficulty.HARD,
            reasonBn = "প্যাসেজ, ফ্লোচার্ট ও রাইটিং অংশে প্রতিদিন ধারাবাহিক চর্চা জরুরি।",
        ),
    )

    suspend fun generateSuggestions(
        aiRepository: StudyHubAiRepository,
        surface: AiSuggestionSurface,
        scopeId: Long,
        uidScope: String,
        isAiOnlineEnabled: Boolean,
        runtimeConfig: AiRuntimeConfig,
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        flashcards: List<FlashcardEntity>,
        questions: List<PracticeQuestionEntity>,
        revisionRecords: Map<Long, ChapterRevisionRecord>,
        difficultyProfiles: Map<Long, SubjectDifficultyProfile>,
        todayRecommendations: List<DailyRecommendationItem>,
        dailyMinutes: Int,
        forceRefresh: Boolean = false,
    ): AiContextSuggestionBundle {
        val offlineBundle = buildOfflineFallback(
            surface = surface,
            scopeId = scopeId,
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            flashcards = flashcards,
            questions = questions,
            revisionRecords = revisionRecords,
            difficultyProfiles = difficultyProfiles,
            todayRecommendations = todayRecommendations,
            dailyMinutes = dailyMinutes,
        )

        if (!isAiOnlineEnabled) {
            return offlineBundle
        }

        val cacheKey = "${uidScope}:ctx_sug:${surface.name}:$scopeId:${
            aiRepository.cacheStore.stableHash(
                "${subjects.size}|${chapters.size}|${topics.size}|${flashcards.size}|${questions.size}|$dailyMinutes|${runtimeConfig.modelSelection.name}"
            )
        }"

        if (!forceRefresh) {
            aiRepository.cacheStore.getCachedJsonObject(cacheKey)?.let { cachedObj ->
                val parsed = parseAiResponseJson(
                    root = cachedObj,
                    surface = surface,
                    scopeId = scopeId,
                    subjects = subjects,
                    chapters = chapters,
                    fallbackItems = offlineBundle.items,
                )
                if (parsed.items.isNotEmpty()) {
                    return parsed
                }
            }
        }

        val schema = StudyHubAiRepository.DualSchema.Obj(
            mapOf(
                "summaryBn" to StudyHubAiRepository.DualSchema.Str("1-2 sentences in Bengali summarizing analysis of the user's current context."),
                "items" to StudyHubAiRepository.DualSchema.Arr(
                    StudyHubAiRepository.DualSchema.Obj(
                        mapOf(
                            "titleBn" to StudyHubAiRepository.DualSchema.Str("Short item title in Bengali"),
                            "subtitleBn" to StudyHubAiRepository.DualSchema.Str("Brief subtitle e.g. subject paper/code or chapter label"),
                            "badgeBn" to StudyHubAiRepository.DualSchema.Str("Short tag e.g. কঠিন / বোর্ড ফোকাস / কোড ১০৯"),
                            "reasonBn" to StudyHubAiRepository.DualSchema.Str("1 sentence why this suggestion matters right now"),
                            "actionLabelBn" to StudyHubAiRepository.DualSchema.Str("Short button text in Bengali e.g. + যোগ করুন"),
                            "subjectName" to StudyHubAiRepository.DualSchema.Str("If adding subject, exact Bengali subject name else empty"),
                            "subjectPaper" to StudyHubAiRepository.DualSchema.Str("১ম পত্র or ২য় পত্র or আবশ্যিক else empty"),
                            "subjectCategory" to StudyHubAiRepository.DualSchema.Str("ব্যবসায় শিক্ষা or আবশ্যিক else empty"),
                            "subjectCode" to StudyHubAiRepository.DualSchema.Str("Subject code digits if subject else empty"),
                            "difficulty" to StudyHubAiRepository.DualSchema.Str("EASY or MEDIUM or HARD"),
                            "targetId" to StudyHubAiRepository.DualSchema.IntNum("Existing chapterId or subjectId if applicable, else 0"),
                            "chapterNumber" to StudyHubAiRepository.DualSchema.IntNum("Chapter number if adding chapter, else 1"),
                            "extraText" to StudyHubAiRepository.DualSchema.Str("Note snippet or flashcard answer or question explanation"),
                            "optionA" to StudyHubAiRepository.DualSchema.Str("Option A if MCQ else empty"),
                            "optionB" to StudyHubAiRepository.DualSchema.Str("Option B if MCQ else empty"),
                            "optionC" to StudyHubAiRepository.DualSchema.Str("Option C if MCQ else empty"),
                            "optionD" to StudyHubAiRepository.DualSchema.Str("Option D if MCQ else empty"),
                            "correctAnswer" to StudyHubAiRepository.DualSchema.Str("A/B/C/D if MCQ else empty"),
                        )
                    )
                ),
            )
        )

        val prompt = buildPromptForSurface(
            surface = surface,
            scopeId = scopeId,
            subjects = subjects,
            chapters = chapters,
            topics = topics,
            flashcards = flashcards,
            questions = questions,
            revisionRecords = revisionRecords,
            difficultyProfiles = difficultyProfiles,
            todayRecommendations = todayRecommendations,
            dailyMinutes = dailyMinutes,
        )

        return try {
            val raw = aiRepository.executeStructuredJsonInference(
                runtimeConfig = runtimeConfig,
                taskTier = AiTaskTier.LIGHTWEIGHT,
                prompt = prompt,
                dualSchema = schema,
                maxTokens = 2048,
            )
            val root = JSONObject(raw)
            val parsed = parseAiResponseJson(
                root = root,
                surface = surface,
                scopeId = scopeId,
                subjects = subjects,
                chapters = chapters,
                fallbackItems = offlineBundle.items,
            )
            if (parsed.items.isNotEmpty()) {
                aiRepository.cacheStore.putCachedJsonObject(cacheKey, root)
                parsed
            } else {
                offlineBundle
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            offlineBundle
        }
    }

    private fun normalizeSubjectKey(name: String, paper: String): String {
        val n = name.trim().lowercase().replace("\\s+".toRegex(), " ")
        val p = paper.trim().lowercase().replace("\\s+".toRegex(), " ")
        return "$n|$p"
    }

    fun buildOfflineFallback(
        surface: AiSuggestionSurface,
        scopeId: Long,
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        flashcards: List<FlashcardEntity>,
        questions: List<PracticeQuestionEntity>,
        revisionRecords: Map<Long, ChapterRevisionRecord>,
        difficultyProfiles: Map<Long, SubjectDifficultyProfile>,
        todayRecommendations: List<DailyRecommendationItem>,
        dailyMinutes: Int,
    ): AiContextSuggestionBundle {
        val subjectsById = subjects.associateBy { it.id }
        val topicsByChapter = topics.groupBy { it.chapterId }

        return when (surface) {
            AiSuggestionSurface.SUBJECTS -> {
                val existingKeys = subjects.map { normalizeSubjectKey(it.nameBn, it.paperLabel) }.toSet()
                val existingNames = subjects.map { it.nameBn.trim().lowercase() }.toSet()
                val missing = HSC_SUBJECT_CATALOG.filter { entry ->
                    val key = normalizeSubjectKey(entry.nameBn, entry.paperLabel)
                    key !in existingKeys &&
                        !(entry.paperLabel == "একক পত্র" && entry.nameBn.lowercase() in existingNames)
                }.take(4)

                val items = missing.mapIndexed { idx, entry ->
                    AiSuggestionItem(
                        id = "sug_sub_${idx}_${entry.codeLabel}",
                        titleBn = "${entry.nameBn} (${entry.paperLabel})",
                        subtitleBn = "${entry.category} • কোড: ${entry.codeLabel} • ${entry.defaultDifficulty.labelBn}",
                        badgeBn = entry.defaultDifficulty.labelBn,
                        reasonBn = entry.reasonBn,
                        actionLabelBn = "+ বিষয় যোগ",
                        actionType = AiSuggestionActionType.ADD_SUBJECT,
                        subjectName = entry.nameBn,
                        subjectPaper = entry.paperLabel,
                        subjectCategory = entry.category,
                        subjectCode = entry.codeLabel,
                        suggestedDifficulty = entry.defaultDifficulty,
                    )
                }

                AiContextSuggestionBundle(
                    surface = surface,
                    scopeId = scopeId,
                    summaryBn = if (items.isNotEmpty()) {
                        "আপনার বর্তমান ${GuidanceEngine.toBanglaDigits(subjects.size)}টি বিষয় বিশ্লেষণ করে HSC সিলেবাসের ${GuidanceEngine.toBanglaDigits(items.size)}টি প্রয়োজনীয় বাদ পড়া বিষয় খুঁজে পাওয়া গেছে।"
                    } else {
                        "HSC ব্যবসায় শিক্ষার প্রায় সব মূল বিষয় ইতিমধ্যে আপনার তালিকায় যুক্ত রয়েছে।"
                    },
                    isFromOnlineAi = false,
                    items = items,
                )
            }

            AiSuggestionSurface.CHAPTERS -> {
                val subject = subjectsById[scopeId] ?: subjects.firstOrNull()
                val subChapters = if (subject != null) {
                    chapters.filter { it.subjectId == subject.id }.sortedBy { it.chapterNumber }
                } else {
                    emptyList()
                }
                val existingNumbers = subChapters.map { it.chapterNumber }.toSet()
                val baseNumber = (subChapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1
                val items = mutableListOf<AiSuggestionItem>()

                val suggestedTemplates = chapterSuggestionsForSubject(subject?.nameBn.orEmpty(), subject?.paperLabel.orEmpty())
                val candidateTitles = suggestedTemplates.filter { (num, title) ->
                    num !in existingNumbers && subChapters.none { it.titleBn.equals(title, ignoreCase = true) }
                }

                candidateTitles.take(3).forEachIndexed { idx, (num, title, summary) ->
                    items.add(
                        AiSuggestionItem(
                            id = "sug_ch_${scopeId}_$num",
                            titleBn = "অধ্যায় ${GuidanceEngine.toBanglaDigits(num)}: $title",
                            subtitleBn = "${subject?.nameBn ?: "বিষয়"} (${subject?.paperLabel.orEmpty()})",
                            badgeBn = "নতুন অধ্যায়",
                            reasonBn = summary,
                            actionLabelBn = "+ অধ্যায় যোগ",
                            actionType = AiSuggestionActionType.ADD_CHAPTER,
                            targetSubjectId = subject?.id,
                            chapterNumber = num,
                            subjectName = title,
                            extraText = summary,
                        )
                    )
                }

                if (items.isEmpty() && subject != null) {
                    val nextNum = baseNumber
                    items.add(
                        AiSuggestionItem(
                            id = "sug_ch_extra_${subject.id}_$nextNum",
                            titleBn = "অধ্যায় ${GuidanceEngine.toBanglaDigits(nextNum)}: বোর্ড প্রশ্ন ও কেস স্টাডি অনুশীলন",
                            subtitleBn = "${subject.nameBn} (${subject.paperLabel})",
                            badgeBn = "প্রস্তুতি",
                            reasonBn = "অধ্যায়ভিত্তিক সৃজনশীল ও বিগত বোর্ড প্রশ্ন অনুশীলনের জন্য একটি বিশেষ অধ্যায় যোগ করতে পারেন।",
                            actionLabelBn = "+ অধ্যায় যোগ",
                            actionType = AiSuggestionActionType.ADD_CHAPTER,
                            targetSubjectId = subject.id,
                            chapterNumber = nextNum,
                            subjectName = "বোর্ড প্রশ্ন ও কেস স্টাডি অনুশীলন",
                            extraText = "বিগত ৫ বছরের সৃজনশীল ও বহুনির্বাচনি প্রশ্ন সমাধান",
                        )
                    )
                }

                // Also suggest highest-priority incomplete chapter in this book for today's target
                val pendingPriority = subChapters.firstOrNull { !it.isCompleted && it.priorityLevel == ChapterPriority.BOARD_FOCUS }
                    ?: subChapters.firstOrNull { !it.isCompleted }
                if (pendingPriority != null && subject != null) {
                    items.add(
                        AiSuggestionItem(
                            id = "sug_ch_today_${pendingPriority.id}",
                            titleBn = "আজ পড়ুন: অধ্যায় ${GuidanceEngine.toBanglaDigits(pendingPriority.chapterNumber)}: ${pendingPriority.titleBn}",
                            subtitleBn = "${subject.nameBn} • ${pendingPriority.priorityLevel.labelBn}",
                            badgeBn = "টার্গেট",
                            reasonBn = "এই বইয়ের বাকি অধ্যায়গুলোর মধ্যে এটি দ্রুত শুরু করলে সামগ্রিক অগ্রগতি বাড়বে।",
                            actionLabelBn = "+ টার্গেটে যোগ",
                            actionType = AiSuggestionActionType.ADD_TO_TODAY_TARGET,
                            targetSubjectId = subject.id,
                            targetChapterId = pendingPriority.id,
                        )
                    )
                }

                AiContextSuggestionBundle(
                    surface = surface,
                    scopeId = scopeId,
                    summaryBn = "${subject?.nameBn ?: "নির্বাচিত বইয়ের"} বিদ্যমান ${GuidanceEngine.toBanglaDigits(subChapters.size)}টি অধ্যায় বিশ্লেষণ করে পরবর্তী প্রয়োজনীয় পদক্ষেপ সাজানো হয়েছে।",
                    isFromOnlineAi = false,
                    items = items,
                )
            }

            AiSuggestionSurface.TODAY_TARGET -> {
                val todayIds = todayRecommendations.map { it.chapterId }.toSet()
                val candidates = chapters
                    .filter { !it.isCompleted && it.id !in todayIds }
                    .sortedWith(
                        compareByDescending<ChapterEntity> { difficultyProfiles[it.subjectId]?.effectiveWeight ?: 1.0f }
                            .thenByDescending { it.priorityLevel == ChapterPriority.BOARD_FOCUS }
                            .thenByDescending { it.isBookmarked }
                            .thenBy { it.orderIndex }
                    )
                    .take(3)

                val items = candidates.map { ch ->
                    val sub = subjectsById[ch.subjectId]
                    val diff = difficultyProfiles[ch.subjectId]?.effectiveDifficulty ?: SubjectDifficulty.MEDIUM
                    val suggestedMins = when (diff) {
                        SubjectDifficulty.HARD -> 45
                        SubjectDifficulty.MEDIUM -> 35
                        SubjectDifficulty.EASY -> 25
                    }
                    AiSuggestionItem(
                        id = "sug_today_${ch.id}",
                        titleBn = "অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                        subtitleBn = "${sub?.nameBn ?: "বিষয়"} (${sub?.paperLabel.orEmpty()}) • আনুমানিক ${GuidanceEngine.toBanglaDigits(suggestedMins)} মিনিট",
                        badgeBn = "${diff.labelBn} • ${ch.priorityLevel.labelBn}",
                        reasonBn = "দৈনিক ${GuidanceEngine.toBanglaDigits(dailyMinutes)} মিনিট রুটিনের ভারসাম্য ও ${diff.labelBn} বিষয় অগ্রাধিকার অনুযায়ী সুপারিশ।",
                        actionLabelBn = "+ টার্গেটে যোগ",
                        actionType = AiSuggestionActionType.ADD_TO_TODAY_TARGET,
                        targetSubjectId = ch.subjectId,
                        targetChapterId = ch.id,
                        chapterNumber = suggestedMins,
                    )
                }

                AiContextSuggestionBundle(
                    surface = surface,
                    scopeId = scopeId,
                    summaryBn = "আপনার ${GuidanceEngine.toBanglaDigits(dailyMinutes)} মিনিট সময় ও বইগুলোর সহজ-কঠিন মান বিশ্লেষণ করে আজকের অতিরিক্ত ফোকাস অধ্যায় বাছাই করা হয়েছে।",
                    isFromOnlineAi = false,
                    items = items,
                )
            }

            AiSuggestionSurface.REVISION -> {
                val weakFlashcardsByChapter = flashcards.groupBy { it.chapterId }
                val weakQuestionsByChapter = questions.groupBy { it.chapterId }

                val scoredChapters = chapters.map { ch ->
                    val rec = revisionRecords[ch.id]
                    val revCount = rec?.revisionCount ?: 0
                    val weakQ = weakQuestionsByChapter[ch.id].orEmpty().count { it.needsRevision }
                    val weakF = weakFlashcardsByChapter[ch.id].orEmpty().count { it.masteryLevel < 2 }
                    val score = (if (rec?.confidence == RevisionConfidence.NEEDS_WORK) 100 else 0) +
                        (if (revCount == 0) 50 else 0) +
                        (weakQ * 10) +
                        (weakF * 6) +
                        (if (ch.priorityLevel == ChapterPriority.BOARD_FOCUS) 25 else 0)
                    ch to score
                }.sortedByDescending { it.second }.take(3)

                val items = scoredChapters.mapIndexed { idx, (ch, _) ->
                    val sub = subjectsById[ch.subjectId]
                    val rec = revisionRecords[ch.id]
                    val qCount = weakQuestionsByChapter[ch.id].orEmpty().count { it.needsRevision }
                    val isQuizBest = idx == 0 && (questions.any { it.chapterId == ch.id })
                    AiSuggestionItem(
                        id = "sug_rev_${ch.id}",
                        titleBn = "অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                        subtitleBn = "${sub?.nameBn ?: "বিষয়"} (${sub?.paperLabel.orEmpty()})",
                        badgeBn = when {
                            rec?.confidence == RevisionConfidence.NEEDS_WORK -> "দুর্বল অধ্যায়"
                            (rec?.revisionCount ?: 0) == 0 -> "রিভিশন বাকি"
                            else -> "কুইজ চর্চা"
                        },
                        reasonBn = when {
                            qCount > 0 -> "এই অধ্যায়ে ${GuidanceEngine.toBanglaDigits(qCount)}টি প্রশ্নে আরও রিভিশন দরকার।"
                            rec?.confidence == RevisionConfidence.NEEDS_WORK -> "'আবার দেখতে হবে' হিসেবে চিহ্নিত—দ্রুত রিভিশন দিন।"
                            else -> "এখনো রিভিশন রেকর্ড হয়নি; র‍্যাপিড রিভিশন দিয়ে আত্মবিশ্বাস যাচাই করুন।"
                        },
                        actionLabelBn = if (isQuizBest) "কুইজ দিন" else "রিভিশন নিন",
                        actionType = if (isQuizBest) AiSuggestionActionType.START_REVISION_QUIZ else AiSuggestionActionType.START_REVISION_CHAPTER,
                        targetSubjectId = ch.subjectId,
                        targetChapterId = ch.id,
                    )
                }

                AiContextSuggestionBundle(
                    surface = surface,
                    scopeId = scopeId,
                    summaryBn = "দুর্বল অধ্যায়, রিভিশন সংখ্যা ও অনুশীলন স্কোর বিশ্লেষণ করে সবচেয়ে জরুরি রিভিশন অগ্রাধিকার তৈরি করা হয়েছে।",
                    isFromOnlineAi = false,
                    items = items,
                )
            }

            AiSuggestionSurface.CHAPTER_NOTES -> {
                val chapter = chapters.firstOrNull { it.id == scopeId }
                val sub = chapter?.let { subjectsById[it.subjectId] }
                val chTopics = topicsByChapter[scopeId].orEmpty()
                val items = mutableListOf<AiSuggestionItem>()

                chTopics.take(2).forEachIndexed { idx, topic ->
                    val detailLine = if (topic.subtopicsText.isNotBlank()) {
                        topic.subtopicsText
                    } else {
                        "মূল সংজ্ঞা, বৈশিষ্ট্য এবং উদাহরণ"
                    }
                    val noteSnippet = "▪ ${topic.titleBn}: $detailLine — পরীক্ষায় সৃজনশীল (গ ও ঘ) প্রশ্নে উদাহরণসহ ব্যাখ্যা অনুশীলন করতে হবে।"
                    items.add(
                        AiSuggestionItem(
                            id = "sug_note_${scopeId}_$idx",
                            titleBn = "মূল নোট পয়েন্ট: ${topic.titleBn}",
                            subtitleBn = chapter?.titleBn.orEmpty(),
                            badgeBn = "নোট সংযোজন",
                            reasonBn = "এই টপিকের সংক্ষিপ্ত কাঠামো আপনার অফলাইন নোটে সরাসরি যুক্ত করলে রিভিশন দ্রুত হবে।",
                            actionLabelBn = "+ নোটে যোগ",
                            actionType = AiSuggestionActionType.APPEND_CHAPTER_NOTE,
                            targetChapterId = scopeId,
                            extraText = noteSnippet,
                        )
                    )
                }

                if (items.isEmpty() && chapter != null) {
                    val noteSnippet = "▪ ${chapter.titleBn} — পরীক্ষার সারসংক্ষেপ:\n১) মূল সংজ্ঞা ও ধারণা\n২) সূত্র / নীতি ও প্রয়োগ\n৩) বিগত বোর্ড প্রশ্নের ধরন"
                    items.add(
                        AiSuggestionItem(
                            id = "sug_note_gen_$scopeId",
                            titleBn = "অধ্যায় সারসংক্ষেপ কাঠামো",
                            subtitleBn = "${sub?.nameBn ?: "বিষয়"} • অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}",
                            badgeBn = "রিভিশন কাঠামো",
                            reasonBn = "অধ্যায়ের নোট শুরু বা গুছানোর জন্য একটি পরিচ্ছন্ন ৩-ধাপের টেমপ্লেট।",
                            actionLabelBn = "+ নোটে যোগ",
                            actionType = AiSuggestionActionType.APPEND_CHAPTER_NOTE,
                            targetChapterId = scopeId,
                            extraText = noteSnippet,
                        )
                    )
                }

                AiContextSuggestionBundle(
                    surface = surface,
                    scopeId = scopeId,
                    summaryBn = "অধ্যায়ের টপিক ও সংরক্ষিত নোট যাচাই করে পরীক্ষার জন্য গুরুত্বপূর্ণ সংযোজন তৈরি করা হয়েছে।",
                    isFromOnlineAi = false,
                    items = items,
                )
            }

            AiSuggestionSurface.PRACTICE -> {
                val chapter = chapters.firstOrNull { it.id == scopeId }
                val sub = chapter?.let { subjectsById[it.subjectId] }
                val chTopics = topicsByChapter[scopeId].orEmpty()
                val firstTopic = chTopics.firstOrNull()?.titleBn ?: chapter?.titleBn ?: "মূল ধারণা"
                val items = listOf(
                    AiSuggestionItem(
                        id = "sug_fc_${scopeId}_1",
                        titleBn = "ফ্ল্যাশকার্ড: $firstTopic কী?",
                        subtitleBn = "${chapter?.titleBn.orEmpty()} • মূল ধারণা",
                        badgeBn = "ফ্ল্যাশকার্ড",
                        reasonBn = "সক্রিয় স্মরণ (Active Recall) বাড়াতে সংজ্ঞা-ভিত্তিক একটি ফ্ল্যাশকার্ড যোগ করুন।",
                        actionLabelBn = "+ কার্ড যোগ",
                        actionType = AiSuggestionActionType.ADD_FLASHCARD,
                        targetChapterId = scopeId,
                        subjectName = "$firstTopic-এর মূল সংজ্ঞা ও গুরুত্ব কী?",
                        extraText = "$firstTopic হলো ${sub?.nameBn ?: "এই বিষয়ের"} একটি মৌলিক ধারণা যা সৃজনশীল ও বহুনির্বাচনি উভয় প্রশ্নে আসে।",
                    ),
                    AiSuggestionItem(
                        id = "sug_mcq_${scopeId}_1",
                        titleBn = "অনুশীলন MCQ: $firstTopic সম্পর্কে কোনটি সঠিক?",
                        subtitleBn = "${sub?.nameBn ?: "বিষয়"} • বহুনির্বাচনি",
                        badgeBn = "MCQ প্রশ্ন",
                        reasonBn = "অধ্যায়ের বহুনির্বাচনি প্রস্তুতি যাচাই করতে একটি নমুনা প্রশ্ন অনুশীলন তালিকায় রাখুন।",
                        actionLabelBn = "+ প্রশ্ন যোগ",
                        actionType = AiSuggestionActionType.ADD_PRACTICE_QUESTION,
                        targetChapterId = scopeId,
                        questionType = QuestionType.MCQ,
                        subjectName = "‘$firstTopic’ বিষয়ে বোর্ড পরীক্ষায় কোন দিকটি সবচেয়ে গুরুত্বপূর্ণ?",
                        optionA = "মৌলিক সংজ্ঞা ও সঠিক প্রয়োগ বোঝা",
                        optionB = "কেবল মুখস্থ সংজ্ঞা লেখা",
                        optionC = "উদাহরণ পরিহার করা",
                        optionD = "কোনোটিই নয়",
                        correctAnswer = "A",
                        extraText = "বোর্ড পরীক্ষায় সংজ্ঞার পাশাপাশি বাস্তব প্রয়োগ ও উদাহরণ দিলে পূর্ণ নম্বর পাওয়া যায়।",
                    ),
                )

                AiContextSuggestionBundle(
                    surface = surface,
                    scopeId = scopeId,
                    summaryBn = "এই অধ্যায়ের অনুশীলন কার্ড ও প্রশ্নের ঘাটতি পূরণে দ্রুত যোগযোগ্য আইটেম তৈরি করা হয়েছে।",
                    isFromOnlineAi = false,
                    items = items,
                )
            }
        }
    }

    private data class ChapterTemplate(val number: Int, val title: String, val summary: String)

    private fun chapterSuggestionsForSubject(nameBn: String, paperLabel: String): List<ChapterTemplate> {
        val lower = nameBn.lowercase()
        return when {
            "অর্থনীতি" in lower && "১ম" in paperLabel -> listOf(
                ChapterTemplate(1, "মৌলিক অর্থনৈতিক সমস্যা ও সমাধান", "দুষ্প্রাপ্যতা, নির্বাচন ও উৎপাদন সম্ভাবনা রেখা"),
                ChapterTemplate(2, "ভোক্তা ও উৎপাদকের আচরণ", "চাহিদা, যোগান ও বাজার ভারসাম্য"),
                ChapterTemplate(3, "উৎপাদন, উৎপাদন ব্যয় ও আয়", "মোট, গড় ও প্রান্তিক উৎপাদন ও ব্যয়"),
                ChapterTemplate(4, "বাজার", "পূর্ণ প্রতিযোগিতা ও একচেটিয়া বাজারের ভারসাম্য"),
            )
            "অর্থনীতি" in lower && "২য়" in paperLabel -> listOf(
                ChapterTemplate(1, "বাংলাদেশের অর্থনীতি পরিচিতি", "অর্থনীতির খাতসমূহ ও উন্নয়ন নির্দেশক"),
                ChapterTemplate(2, "বাংলাদেশের কৃষি", "কৃষি আধুনিকায়ন, ঋণ ও বিপণন সমস্যা"),
                ChapterTemplate(4, "জনসংখ্যা, মানবসম্পদ ও আত্মকর্মসংস্থান", "মানবসম্পদ উন্নয়ন ও দারিদ্র্য বিমোচন"),
                ChapterTemplate(7, "মুদ্রাস্ফীতি", "কারণ, প্রভাব ও মুদ্রাস্ফীতি নিয়ন্ত্রণ কৌশল"),
            )
            "উৎপাদন" in lower -> listOf(
                ChapterTemplate(1, "উৎপাদন", "উৎপাদনের উপকরণ, উপযোগ ও গুরুত্ব"),
                ChapterTemplate(2, "উৎপাদনের উপকরণ", "ভূমি, শ্রম, মূলধন ও সংগঠন"),
                ChapterTemplate(4, "উৎপাদন মাত্রা", "কাম্য উৎপাদন মাত্রা ও বৃহদায়তন উৎপাদন"),
            )
            "পরিসংখ্যান" in lower -> listOf(
                ChapterTemplate(1, "পরিসংখ্যান, চলক ও প্রতীকের ধারণা", "চলক, ধ্রুবক ও সমষ্টি প্রতীক"),
                ChapterTemplate(2, "তথ্য সংগ্রহ, সংক্ষিপ্তকরণ ও উপস্থাপন", "গণসংখ্যা নিবেশন ও লেখচিত্র"),
                ChapterTemplate(3, "কেন্দ্রীয় প্রবণতার পরিমাপ", "গাণিতিক গড়, মধ্যমা ও প্রচুরক"),
            )
            else -> listOf(
                ChapterTemplate(1, "প্রাথমিক ধারণা ও পরিধি", "মৌলিক সংজ্ঞা, গুরুত্ব ও কাঠামো"),
                ChapterTemplate(2, "মূল নীতি ও পদ্ধতি", "গুরুত্বপূর্ণ সূত্র ও শ্রেণিবিভাগ"),
                ChapterTemplate(3, "বাস্তব প্রয়োগ ও সমস্যা সমাধান", "বোর্ড পরীক্ষার উপযোগী প্রয়োগমূলক অংশ"),
            )
        }
    }

    private fun buildPromptForSurface(
        surface: AiSuggestionSurface,
        scopeId: Long,
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        topics: List<SyllabusTopicEntity>,
        flashcards: List<FlashcardEntity>,
        questions: List<PracticeQuestionEntity>,
        revisionRecords: Map<Long, ChapterRevisionRecord>,
        difficultyProfiles: Map<Long, SubjectDifficultyProfile>,
        todayRecommendations: List<DailyRecommendationItem>,
        dailyMinutes: Int,
    ): String {
        val subjectsSummary = subjects.joinToString("\n") { sub ->
            val diff = difficultyProfiles[sub.id]?.effectiveDifficulty?.labelBn ?: "মাঝারি"
            "- id=${sub.id} | ${sub.nameBn} (${sub.paperLabel}) | কোড=${sub.codeLabel} | কঠিনতা=$diff"
        }.ifBlank { "কোনো বিষয় নেই" }

        return when (surface) {
            AiSuggestionSurface.SUBJECTS -> """
আপনি বাংলাদেশের HSC (বিজনেস স্টাডিজ ও সাধারণ) শিক্ষা পরামর্শক।
শিক্ষার্থীর বর্তমান বিষয়সমূহ:
$subjectsSummary

কাজ: তালিকা বিশ্লেষণ করে শিক্ষার্থী এখনো যোগ করেনি এমন ৩ থেকে ৪টি প্রয়োজনীয় HSC বিষয় (যেমন: অর্থনীতি, ফিন্যান্স, উৎপাদন ব্যবস্থাপনা ও বিপণন, পরিসংখ্যান, বা বাকি থাকা আবশ্যিক বিষয়) সাজেস্ট করুন।
বিদ্যমান বিষয়ের সাথে একই নাম+পত্রের পুনরাবৃত্তি করবেন না।
প্রতিটি আইটেমে `subjectName`, `subjectPaper` (`১ম পত্র` / `২য় পত্র` / `আবশ্যিক`), `subjectCategory` (`ব্যবসায় শিক্ষা` / `আবশ্যিক`), `subjectCode`, `difficulty` (`EASY` / `MEDIUM` / `HARD`), `reasonBn` বাংলায় দিন এবং `actionLabelBn` এ `+ বিষয় যোগ` লিখুন।
""".trim()

            AiSuggestionSurface.CHAPTERS -> {
                val sub = subjects.firstOrNull { it.id == scopeId }
                val subChapters = chapters.filter { it.subjectId == scopeId }.sortedBy { it.chapterNumber }
                val existingList = subChapters.joinToString("\n") {
                    "- id=${it.id} | অধ্যায় ${it.chapterNumber}: ${it.titleBn} | সম্পন্ন=${it.isCompleted}"
                }.ifBlank { "কোনো অধ্যায় নেই" }
                """
আপনি বাংলাদেশের HSC পাঠ্যসূচি সহকারী।
বই: ${sub?.nameBn ?: "অজানা"} (${sub?.paperLabel.orEmpty()}) [subjectId=$scopeId]
বিদ্যমান অধ্যায়সমূহ:
$existingList

কাজ: এই বইয়ের বিদ্যমান অধ্যায় দেখে বাদ পড়া ২–৩টি পরবর্তী মূল অধ্যায় (`chapterNumber`, `subjectName` = অধ্যায়ের নাম, `extraText` = সংক্ষিপ্ত বিবরণ, `targetId` = $scopeId, `actionLabelBn` = `+ অধ্যায় যোগ`) সাজেস্ট করুন। বিদ্যমান অধ্যায়ের সাথে পুনরাবৃত্তি করবেন না।
""".trim()
            }

            AiSuggestionSurface.TODAY_TARGET -> {
                val todayIds = todayRecommendations.map { it.chapterId }.toSet()
                val subjectsById = subjects.associateBy { it.id }
                val available = chapters.filter { !it.isCompleted && it.id !in todayIds }.take(25).joinToString("\n") { ch ->
                    val sub = subjectsById[ch.subjectId]
                    val diff = difficultyProfiles[ch.subjectId]?.effectiveDifficulty?.labelBn ?: "মাঝারি"
                    "- chapterId=${ch.id} | ${sub?.nameBn} (${sub?.paperLabel}) [$diff] | অধ্যায় ${ch.chapterNumber}: ${ch.titleBn} | গুরুত্ব=${ch.priorityLevel.labelBn}"
                }
                """
আপনি HSC স্টাডি কোচ।
দৈনিক পড়ার সময়: $dailyMinutes মিনিট।
আজকের টার্গেটের বাইরে থাকা অসমাপ্ত অধ্যায়সমূহ:
$available

কাজ: উপরের তালিকা থেকে কেবল বাস্তব `chapterId` ব্যবহার করে ২–৩টি সেরা অধ্যায় `targetId` হিসেবে সাজেস্ট করুন যা আজকের টার্গেটে যোগ করলে প্রস্তুতি সবচেয়ে ভালো হবে। `actionLabelBn` = `+ টার্গেটে যোগ`, `chapterNumber` = প্রস্তাবিত মিনিট।
""".trim()
            }

            AiSuggestionSurface.REVISION -> {
                val subjectsById = subjects.associateBy { it.id }
                val summary = chapters.take(25).joinToString("\n") { ch ->
                    val sub = subjectsById[ch.subjectId]
                    val rec = revisionRecords[ch.id]
                    val conf = rec?.confidence?.labelBn ?: "রিভিশন হয়নি"
                    val weakQ = questions.count { it.chapterId == ch.id && it.needsRevision }
                    "- chapterId=${ch.id} | ${sub?.nameBn} | অধ্যায় ${ch.chapterNumber}: ${ch.titleBn} | অবস্থা=$conf | দুর্বল প্রশ্ন=$weakQ"
                }
                """
আপনি HSC রিভিশন বিশেষজ্ঞ।
অধ্যায়সমূহের অবস্থা:
$summary

কাজ: উপরের তালিকা থেকে কেবল বাস্তব `chapterId` দিয়ে ২–৩টি সবচেয়ে জরুরি রিভিশন পদক্ষেপ সাজেস্ট করুন (`targetId` = chapterId, `actionLabelBn` = `রিভিশন নিন` বা `কুইজ দিন`)।
""".trim()
            }

            AiSuggestionSurface.CHAPTER_NOTES -> {
                val ch = chapters.firstOrNull { it.id == scopeId }
                val sub = ch?.let { s -> subjects.firstOrNull { it.id == s.subjectId } }
                val topicLines = topics.filter { it.chapterId == scopeId }.joinToString(", ") { it.titleBn }
                """
আপনি HSC ব্যবসায় শিক্ষা নোট সহকারী।
বিষয়: ${sub?.nameBn.orEmpty()} (${sub?.paperLabel.orEmpty()})
অধ্যায়: ${ch?.titleBn.orEmpty()}
টপিকসমূহ: ${topicLines.ifBlank { "মূল ধারণা" }}
বর্তমান নোটের দৈর্ঘ্য: ${ch?.noteText?.length ?: 0} অক্ষর

কাজ: শিক্ষার্থীর অফলাইন নোটে ১ ট্যাপে যোগ করার মতো ২–৩টি মূল সংজ্ঞা/পয়েন্ট/পরীক্ষার টিপস তৈরি করুন। `titleBn` ছোট শিরোনাম, `extraText` = মূল নোট টেক্সট, `targetId` = $scopeId, `actionLabelBn` = `+ নোটে যোগ` দিন।
""".trim()
            }

            AiSuggestionSurface.PRACTICE -> {
                val ch = chapters.firstOrNull { it.id == scopeId }
                val sub = ch?.let { s -> subjects.firstOrNull { it.id == s.subjectId } }
                val topicLines = topics.filter { it.chapterId == scopeId }.joinToString(", ") { it.titleBn }
                """
আপনি HSC প্রশ্ন ও ফ্ল্যাশকার্ড প্রণেতা।
বিষয়: ${sub?.nameBn.orEmpty()} (${sub?.paperLabel.orEmpty()})
অধ্যায়: ${ch?.titleBn.orEmpty()}
টপিকসমূহ: ${topicLines.ifBlank { "মূল ধারণা" }}
বর্তমান ফ্ল্যাশকার্ড=${flashcards.count { it.chapterId == scopeId }}, প্রশ্ন=${questions.count { it.chapterId == scopeId }}

কাজ: এই অধ্যায়ের জন্য ১টি মানসম্মত ফ্ল্যাশকার্ড এবং ১–২টি HSC মানের MCQ প্রশ্ন সাজেস্ট করুন।
- ফ্ল্যাশকার্ডের জন্য `optionA` খালি রাখুন, `subjectName` = প্রশ্ন/সামনের অংশ, `extraText` = উত্তর/পিছনের অংশ, `actionLabelBn` = `+ কার্ড যোগ` দিন।
- MCQ প্রশ্নের জন্য `subjectName` = প্রশ্ন, `optionA`..`optionD`, `correctAnswer` (A/B/C/D), `extraText` = ব্যাখ্যা, `actionLabelBn` = `+ প্রশ্ন যোগ` দিন।
""".trim()
            }
        }
    }

    private fun parseAiResponseJson(
        root: JSONObject,
        surface: AiSuggestionSurface,
        scopeId: Long,
        subjects: List<SubjectEntity>,
        chapters: List<ChapterEntity>,
        fallbackItems: List<AiSuggestionItem>,
    ): AiContextSuggestionBundle {
        val summaryBn = root.optString("summaryBn").trim()
        val arr = root.optJSONArray("items") ?: JSONArray()
        val existingSubjectKeys = subjects.map { normalizeSubjectKey(it.nameBn, it.paperLabel) }.toSet()
        val validChapterIds = chapters.map { it.id }.toSet()
        val parsedItems = mutableListOf<AiSuggestionItem>()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("titleBn").trim()
            val reason = obj.optString("reasonBn").trim()
            if (title.isEmpty() || reason.isEmpty()) continue
            val subtitle = obj.optString("subtitleBn").trim()
            val badge = obj.optString("badgeBn").trim().ifBlank { "AI সাজেশন" }
            val actionLabel = obj.optString("actionLabelBn").trim().ifBlank { "+ যোগ করুন" }
            val subName = obj.optString("subjectName").trim()
            val subPaper = obj.optString("subjectPaper").trim().ifBlank { "১ম পত্র" }
            val subCat = obj.optString("subjectCategory").trim().ifBlank { "ব্যবসায় শিক্ষা" }
            val subCode = obj.optString("subjectCode").trim().ifBlank { "কাস্টম" }
            val diff = when (obj.optString("difficulty").trim().uppercase()) {
                "EASY" -> SubjectDifficulty.EASY
                "HARD" -> SubjectDifficulty.HARD
                else -> SubjectDifficulty.MEDIUM
            }
            val targetId = obj.optLong("targetId", 0L).takeIf { it > 0L }
            val chapterNum = maxOf(1, obj.optInt("chapterNumber", i + 1))
            val extraText = obj.optString("extraText").trim()
            val optionA = obj.optString("optionA").trim()
            val optionB = obj.optString("optionB").trim()
            val optionC = obj.optString("optionC").trim()
            val optionD = obj.optString("optionD").trim()
            val correctAns = obj.optString("correctAnswer").trim().uppercase().take(1).ifBlank { "A" }

            when (surface) {
                AiSuggestionSurface.SUBJECTS -> {
                    val cleanName = subName.ifBlank { title.substringBefore(" (").trim() }
                    if (normalizeSubjectKey(cleanName, subPaper) in existingSubjectKeys) continue
                    parsedItems.add(
                        AiSuggestionItem(
                            id = "ai_sub_${i}_${cleanName.hashCode()}",
                            titleBn = title,
                            subtitleBn = subtitle.ifBlank { "$subCat • কোড: $subCode" },
                            badgeBn = badge,
                            reasonBn = reason,
                            actionLabelBn = actionLabel,
                            actionType = AiSuggestionActionType.ADD_SUBJECT,
                            subjectName = cleanName,
                            subjectPaper = subPaper,
                            subjectCategory = subCat,
                            subjectCode = subCode,
                            suggestedDifficulty = diff,
                        )
                    )
                }

                AiSuggestionSurface.CHAPTERS -> {
                    val chTitle = subName.ifBlank { title }
                    val existingTitles = chapters.filter { it.subjectId == scopeId }.map { it.titleBn.lowercase() }.toSet()
                    if (chTitle.lowercase() in existingTitles) continue
                    parsedItems.add(
                        AiSuggestionItem(
                            id = "ai_ch_${scopeId}_$i",
                            titleBn = title,
                            subtitleBn = subtitle,
                            badgeBn = badge,
                            reasonBn = reason,
                            actionLabelBn = actionLabel,
                            actionType = AiSuggestionActionType.ADD_CHAPTER,
                            targetSubjectId = scopeId.takeIf { it > 0L },
                            chapterNumber = chapterNum,
                            subjectName = chTitle,
                            extraText = extraText,
                        )
                    )
                }

                AiSuggestionSurface.TODAY_TARGET -> {
                    val cid = targetId?.takeIf { it in validChapterIds } ?: continue
                    parsedItems.add(
                        AiSuggestionItem(
                            id = "ai_today_${cid}_$i",
                            titleBn = title,
                            subtitleBn = subtitle,
                            badgeBn = badge,
                            reasonBn = reason,
                            actionLabelBn = actionLabel,
                            actionType = AiSuggestionActionType.ADD_TO_TODAY_TARGET,
                            targetChapterId = cid,
                            chapterNumber = chapterNum.coerceIn(15, 180),
                        )
                    )
                }

                AiSuggestionSurface.REVISION -> {
                    val cid = targetId?.takeIf { it in validChapterIds } ?: continue
                    val isQuiz = "কুইজ" in actionLabel
                    parsedItems.add(
                        AiSuggestionItem(
                            id = "ai_rev_${cid}_$i",
                            titleBn = title,
                            subtitleBn = subtitle,
                            badgeBn = badge,
                            reasonBn = reason,
                            actionLabelBn = actionLabel,
                            actionType = if (isQuiz) AiSuggestionActionType.START_REVISION_QUIZ else AiSuggestionActionType.START_REVISION_CHAPTER,
                            targetChapterId = cid,
                            targetSubjectId = chapters.firstOrNull { it.id == cid }?.subjectId,
                        )
                    )
                }

                AiSuggestionSurface.CHAPTER_NOTES -> {
                    if (extraText.isBlank()) continue
                    parsedItems.add(
                        AiSuggestionItem(
                            id = "ai_note_${scopeId}_$i",
                            titleBn = title,
                            subtitleBn = subtitle,
                            badgeBn = badge,
                            reasonBn = reason,
                            actionLabelBn = actionLabel,
                            actionType = AiSuggestionActionType.APPEND_CHAPTER_NOTE,
                            targetChapterId = scopeId.takeIf { it > 0L },
                            extraText = extraText,
                        )
                    )
                }

                AiSuggestionSurface.PRACTICE -> {
                    val isMcq = optionA.isNotBlank() && optionB.isNotBlank()
                    val front = subName.ifBlank { title }
                    if (front.isBlank() || extraText.isBlank()) continue
                    parsedItems.add(
                        AiSuggestionItem(
                            id = "ai_prac_${scopeId}_$i",
                            titleBn = title,
                            subtitleBn = subtitle,
                            badgeBn = badge,
                            reasonBn = reason,
                            actionLabelBn = actionLabel,
                            actionType = if (isMcq) AiSuggestionActionType.ADD_PRACTICE_QUESTION else AiSuggestionActionType.ADD_FLASHCARD,
                            targetChapterId = scopeId.takeIf { it > 0L },
                            subjectName = front,
                            extraText = extraText,
                            optionA = optionA,
                            optionB = optionB,
                            optionC = optionC,
                            optionD = optionD,
                            correctAnswer = correctAns,
                            questionType = QuestionType.MCQ,
                        )
                    )
                }
            }
        }

        return AiContextSuggestionBundle(
            surface = surface,
            scopeId = scopeId,
            summaryBn = summaryBn.ifBlank { "AI কনটেক্সট বিশ্লেষণ সম্পন্ন হয়েছে।" },
            isFromOnlineAi = true,
            items = parsedItems.ifEmpty { fallbackItems },
        )
    }
}
