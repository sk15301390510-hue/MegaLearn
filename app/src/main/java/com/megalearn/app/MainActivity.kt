package com.megalearn.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.megalearn.app.data.Course
import com.megalearn.app.data.CourseRepository
import com.megalearn.app.data.LearnerProgress
import com.megalearn.app.data.ProgressDao
import com.megalearn.app.data.ProgressDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import android.speech.tts.TextToSpeech
import android.widget.Toast

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = ProgressDatabase.create(applicationContext)
        val courses = CourseRepository(applicationContext)
        setContent {
            MegaLearnTheme {
                MegaLearnApp(courses, database.progressDao())
            }
        }
    }
}

@Composable
private fun MegaLearnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Green,
            onPrimary = White,
            secondary = Orange,
            background = Cream,
            surface = White,
            onSurface = Ink
        ),
        content = content
    )
}

private val Green = androidx.compose.ui.graphics.Color(0xFF58CC02)
private val DarkGreen = androidx.compose.ui.graphics.Color(0xFF45A800)
private val Orange = androidx.compose.ui.graphics.Color(0xFFFFB020)
private val Cream = androidx.compose.ui.graphics.Color(0xFFF7FAF3)
private val Ink = androidx.compose.ui.graphics.Color(0xFF263238)
private val Muted = androidx.compose.ui.graphics.Color(0xFF708078)
private val White = androidx.compose.ui.graphics.Color.White
private val PaleGreen = androidx.compose.ui.graphics.Color(0xFFEAF8DC)
private val Red = androidx.compose.ui.graphics.Color(0xFFE75B58)

private fun currentDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun yesterdayDate(): String {
    val calendar = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
}

private fun isCorrectAnswer(answer: String, question: com.megalearn.app.data.QuizQuestion): Boolean =
    answer.trim().equals(question.answer.trim(), ignoreCase = true)

private enum class Screen {
    Splash, Welcome, Languages, Home, Courses, Lesson, Quiz, Result, Rewards, Progress, Profile, Settings
}

@Composable
private fun MegaLearnApp(repository: CourseRepository, dao: ProgressDao) {
    val progressValue by dao.observe().collectAsStateWithLifecycle(initialValue = null)
    val progress = progressValue ?: LearnerProgress()
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(Screen.Splash) }
    var selectedCourseId by remember { mutableStateOf("") }
    var questionIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var chosenAnswer by remember { mutableStateOf<String?>(null) }
    var typedAnswer by remember { mutableStateOf("") }
    var resultScore by remember { mutableIntStateOf(0) }

    LaunchedEffect(progressValue) {
        if (screen == Screen.Splash && progressValue != null) {
            delay(650)
            screen = if (progress.selectedCourseId.isBlank()) Screen.Welcome else Screen.Home
        }
    }
    LaunchedEffect(Unit) {
        if (dao.get() == null) dao.save(LearnerProgress())
    }

    val course = repository.courses.firstOrNull { it.id == progress.selectedCourseId }
    val activeCourse = repository.courses.firstOrNull { it.id == selectedCourseId } ?: course
    val navScreens = setOf(Screen.Home, Screen.Courses, Screen.Progress, Screen.Profile)
    val isTopLevel = screen in navScreens

    Scaffold(
        containerColor = Cream,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(containerColor = White) {
                    listOf(
                        Triple(Screen.Home, "🏠", "होम"),
                        Triple(Screen.Courses, "🗺️", "कोर्स"),
                        Triple(Screen.Progress, "📈", "प्रगति"),
                        Triple(Screen.Profile, "👤", "प्रोफ़ाइल")
                    ).forEach { (destination, emoji, label) ->
                        NavigationBarItem(
                            selected = screen == destination,
                            onClick = { screen = destination },
                            icon = { Text(emoji, fontSize = 19.sp) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (screen) {
                Screen.Splash -> SplashScreen()
                Screen.Welcome -> WelcomeScreen(
                    onStart = { screen = Screen.Languages }
                )
                Screen.Languages -> LanguageSelectionScreen(
                    courses = repository.courses,
                    selectedId = progress.selectedCourseId,
                    onSelect = { chosen ->
                        selectedCourseId = chosen.id
                        scope.launch {
                            dao.save(progress.copy(selectedCourseId = chosen.id))
                            screen = Screen.Home
                        }
                    },
                    onBack = { screen = Screen.Welcome }
                )
                Screen.Home -> HomeScreen(
                    course = course,
                    progress = progress,
                    onStart = {
                        if (course == null) screen = Screen.Languages else screen = Screen.Lesson
                    },
                    onChooseLanguage = { screen = Screen.Languages },
                    onRewards = { screen = Screen.Rewards }
                )
                Screen.Courses -> CourseSelectionScreen(
                    courses = repository.courses,
                    selectedId = progress.selectedCourseId,
                    completedLessons = progress.completedLessons,
                    onSelect = { chosen ->
                        selectedCourseId = chosen.id
                        scope.launch {
                            dao.save(progress.copy(selectedCourseId = chosen.id))
                            screen = Screen.Lesson
                        }
                    }
                )
                Screen.Lesson -> if (activeCourse != null) {
                    LessonScreen(
                        course = activeCourse,
                        completedLessons = progress.completedLessons,
                        onBack = { screen = Screen.Home },
                        onStartQuiz = {
                            questionIndex = 0
                            correctCount = 0
                            chosenAnswer = null
                            typedAnswer = ""
                            screen = Screen.Quiz
                        }
                    )
                } else {
                    EmptyCourseScreen(onChoose = { screen = Screen.Languages })
                }
                Screen.Quiz -> {
                    val quizCourse = activeCourse
                    if (quizCourse == null) {
                        EmptyCourseScreen(onChoose = { screen = Screen.Languages })
                    } else {
                        val question = quizCourse.quiz[questionIndex]
                        QuizScreen(
                            course = quizCourse,
                            question = question,
                            questionNumber = questionIndex + 1,
                            questionCount = quizCourse.quiz.size,
                            hearts = progress.hearts,
                            selectedAnswer = chosenAnswer,
                            typedAnswer = typedAnswer,
                            onChooseAnswer = { if (chosenAnswer == null) chosenAnswer = it },
                            onTypedAnswer = { typedAnswer = it },
                            onContinue = {
                                if (question.mode == "write" && chosenAnswer == null) {
                                    chosenAnswer = typedAnswer.trim()
                                } else {
                                    val correctNow = correctCount + if (isCorrectAnswer(chosenAnswer.orEmpty(), question)) 1 else 0
                                    if (questionIndex + 1 == quizCourse.quiz.size) {
                                        correctCount = correctNow
                                        resultScore = correctNow
                                        scope.launch {
                                            val current = dao.get() ?: progress
                                            val today = currentDate()
                                            val yesterday = yesterdayDate()
                                            val streak = when (current.lastStudyDate) {
                                                today -> current.streak.coerceAtLeast(1)
                                                yesterday -> current.streak + 1
                                                else -> 1
                                            }
                                            val missed = quizCourse.quiz.size - correctNow
                                            dao.save(
                                                current.copy(
                                                    xp = current.xp + correctNow * 10 + if (correctNow == quizCourse.quiz.size) 5 else 0,
                                                    hearts = (current.hearts - missed).coerceIn(0, 5),
                                                    streak = streak,
                                                    completedLessons = current.completedLessons + 1,
                                                    totalCorrect = current.totalCorrect + correctNow,
                                                    lastStudyDate = today
                                                )
                                            )
                                            screen = Screen.Result
                                        }
                                    } else {
                                        correctCount = correctNow
                                        questionIndex++
                                        chosenAnswer = null
                                        typedAnswer = ""
                                    }
                                }
                            },
                            onExit = { screen = Screen.Lesson }
                        )
                    }
                }
                Screen.Result -> ResultScreen(
                    course = activeCourse ?: course,
                    correct = resultScore,
                    total = activeCourse?.quiz?.size ?: 0,
                    progress = progress,
                    onContinue = { screen = Screen.Home },
                    onRewards = { screen = Screen.Rewards }
                )
                Screen.Rewards -> RewardsScreen(progress, onBack = { screen = Screen.Home })
                Screen.Progress -> ProgressScreen(progress, onRewards = { screen = Screen.Rewards })
                Screen.Profile -> ProfileScreen(
                    course = course,
                    progress = progress,
                    onSettings = { screen = Screen.Settings },
                    onLanguage = { screen = Screen.Languages },
                    onRewards = { screen = Screen.Rewards }
                )
                Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Profile })
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        Modifier.fillMaxSize().background(Green),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🦉", fontSize = 74.sp)
            Text("मेगा लर्न", color = White, fontSize = 32.sp, fontWeight = FontWeight.Black)
            Text("सीखना हुआ मज़ेदार!", color = White.copy(alpha = 0.9f), fontSize = 16.sp)
        }
    }
}

@Composable
private fun WelcomeScreen(onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🦉", fontSize = 90.sp)
        Text("नमस्ते, भाषा सीखें!", fontSize = 30.sp, fontWeight = FontWeight.Black, color = Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text("हिंदी में सीखें 12 भाषाएँ — छोटे पाठ, मज़ेदार सवाल और आपकी अपनी गति।", color = Muted, fontSize = 17.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        InfoPill("📶", "इंटरनेट की ज़रूरत नहीं")
        Spacer(Modifier.height(12.dp))
        InfoPill("🇮🇳", "हर पाठ की व्याख्या हिंदी में")
        Spacer(Modifier.height(30.dp))
        PrimaryButton("चलो शुरू करें", onStart)
        Spacer(Modifier.height(12.dp))
        Text("सीखने का डेटा इसी डिवाइस पर सेव होता है।", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun LanguageSelectionScreen(
    courses: List<Course>,
    selectedId: String,
    onSelect: (Course) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageHeader("अपनी भाषा चुनें", "सिखाने की भाषा: हिंदी", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(courses, key = { it.id }) { course ->
                LanguageCard(course, selectedId == course.id) { onSelect(course) }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    course: Course?,
    progress: LearnerProgress,
    onStart: () -> Unit,
    onChooseLanguage: () -> Unit,
    onRewards: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("नमस्ते! 👋", color = Muted, fontSize = 15.sp)
                    Text("सीखने का समय", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip("🔥", progress.streak.toString())
                    StatChip("💎", progress.xp.toString())
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Green),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("आज का लक्ष्य", color = White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Text("एक छोटा पाठ पूरा करें", color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { if (progress.lastStudyDate == currentDate()) 1f else 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = White,
                        trackColor = White.copy(alpha = 0.3f)
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = DarkGreen),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (course == null) "भाषा चुनें" else "पाठ शुरू करें", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("आपका कोर्स", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                TextButton(onClick = onChooseLanguage) { Text("बदलें") }
            }
            if (course == null) {
                EmptyCourseScreen(onChoose = onChooseLanguage)
            } else {
                CourseOverviewCard(course, progress, onStart)
            }
        }
        item {
            Text("दैनिक मिशन", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(8.dp))
            MissionCard(
                complete = progress.lastStudyDate == currentDate(),
                onRewards = onRewards
            )
        }
        item {
            Text("सीखने का रास्ता", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(8.dp))
            PathCard(progress.completedLessons)
        }
    }
}

@Composable
private fun CourseSelectionScreen(
    courses: List<Course>,
    selectedId: String,
    completedLessons: Int,
    onSelect: (Course) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageHeader("आपके कोर्स", "हर भाषा हिंदी में सीखें")
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(courses, key = { it.id }) { course ->
                LanguageCard(course, selectedId == course.id) { onSelect(course) }
            }
            item {
                Spacer(Modifier.height(8.dp))
                PathCard(completedLessons)
            }
        }
    }
}

@Composable
private fun LessonScreen(
    course: Course,
    completedLessons: Int,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { PageHeader("${course.flag} ${course.name}", "पाठ ${completedLessons + 1} · शुरुआती शब्द", onBack) }
        item {
            Text("आज के शब्द", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        items(course.vocabulary) { vocab ->
            VocabularyCard(vocab.word, vocab.meaning, vocab.pronunciation, course.locale)
        }
        item {
            LessonInfoCard("🗣️ वाक्य अभ्यास", course.sentence, course.sentenceMeaning)
        }
        item {
            LessonInfoCard("💡 व्याकरण", course.grammar, null)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = PaleGreen), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("🎮 अभ्यास", color = DarkGreen, fontWeight = FontWeight.Bold)
                    Text("सीखे हुए शब्दों पर 3 सवाल हल करें और XP पाएँ।", color = Ink, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
        item {
            PrimaryButton("क्विज़ शुरू करें  →", onStartQuiz)
        }
    }
}

@Composable
private fun QuizScreen(
    course: Course,
    question: com.megalearn.app.data.QuizQuestion,
    questionNumber: Int,
    questionCount: Int,
    hearts: Int,
    selectedAnswer: String?,
    typedAnswer: String,
    onChooseAnswer: (String) -> Unit,
    onTypedAnswer: (String) -> Unit,
    onContinue: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit) { Text("✕", color = Muted, fontSize = 20.sp) }
            LinearProgressIndicator(
                progress = { questionNumber.toFloat() / questionCount },
                modifier = Modifier.weight(1f).height(10.dp),
                color = Green,
                trackColor = PaleGreen
            )
            Spacer(Modifier.width(12.dp))
            Text("${"❤️".repeat(hearts)}${"🖤".repeat(5 - hearts)}", color = Red, fontWeight = FontWeight.Bold)
        }
        Text(
            if (question.mode == "write") "लिखकर अभ्यास करें" else "सही जवाब चुनें",
            fontSize = 14.sp,
            color = Muted
        )
        Text(question.prompt, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = Ink)
        if (question.picture.isNotBlank()) {
            Text(question.picture, fontSize = 58.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        Text("${course.flag} ${course.name} → हिंदी", color = DarkGreen, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        if (question.mode == "write") {
            OutlinedTextField(
                value = typedAnswer,
                onValueChange = onTypedAnswer,
                enabled = selectedAnswer == null,
                label = { Text("अपना जवाब लिखें") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )
        } else {
            question.options.forEach { option ->
                val isSelected = selectedAnswer == option
                val isCorrectAnswer = selectedAnswer != null && isCorrectAnswer(option, question)
                val background = when {
                    isCorrectAnswer -> PaleGreen
                    isSelected && !isCorrectAnswer(option, question) -> androidx.compose.ui.graphics.Color(0xFFFFE7E5)
                    else -> White
                }
                Card(
                    onClick = { onChooseAnswer(option) },
                    enabled = selectedAnswer == null,
                    colors = CardDefaults.cardColors(containerColor = background),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        when {
                            isCorrectAnswer -> Green
                            isSelected -> Red
                            else -> androidx.compose.ui.graphics.Color(0xFFE1E9DD)
                        }
                    )
                ) {
                    Text(option, modifier = Modifier.fillMaxWidth().padding(17.dp), color = Ink, fontSize = 17.sp)
                }
            }
        }
        if (selectedAnswer != null) {
            val isCorrect = isCorrectAnswer(selectedAnswer, question)
            Text(
                if (isCorrect) "बहुत बढ़िया! सही जवाब 🎉" else "सही जवाब: ${question.answer}",
                color = if (isCorrect) DarkGreen else Red,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            when {
                question.mode == "write" && selectedAnswer == null -> "जवाब जाँचें"
                questionNumber == questionCount -> "परिणाम देखें"
                else -> "जारी रखें"
            },
            onContinue,
            enabled = selectedAnswer != null || (question.mode == "write" && typedAnswer.isNotBlank())
        )
    }
}

@Composable
private fun ResultScreen(
    course: Course?,
    correct: Int,
    total: Int,
    progress: LearnerProgress,
    onContinue: () -> Unit,
    onRewards: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(if (correct == total) "🏆" else "⭐", fontSize = 78.sp)
        Text("पाठ पूरा हुआ!", fontWeight = FontWeight.Black, fontSize = 28.sp, color = Ink)
        Spacer(Modifier.height(8.dp))
        Text("${course?.name ?: "आपका पाठ"} · $correct / $total सही", fontSize = 17.sp, color = Muted)
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = PaleGreen), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("+${correct * 10 + if (correct == total) 5 else 0} XP", fontSize = 30.sp, fontWeight = FontWeight.Black, color = DarkGreen)
                Text("कुल ${progress.xp} XP  ·  🔥 ${progress.streak} दिन की streak", color = Ink)
            }
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton("आगे बढ़ें", onContinue)
        TextButton(onClick = onRewards) { Text("मेरे इनाम देखें") }
    }
}

@Composable
private fun RewardsScreen(progress: LearnerProgress, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("XP और इनाम", "हर सही जवाब आपको आगे ले जाता है", onBack)
        Card(colors = CardDefaults.cardColors(containerColor = PaleGreen), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("💎", fontSize = 44.sp)
                Text("${progress.xp} XP", color = DarkGreen, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("कुल अनुभव अंक", color = Muted)
            }
        }
        Text("आपके बैज", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        AchievementCard("🌱", "पहला कदम", "पहला पाठ पूरा करें", progress.completedLessons >= 1)
        AchievementCard("🔥", "लगातार सीखें", "3 दिन की streak बनाएँ", progress.streak >= 3)
        AchievementCard("⭐", "शब्द साधक", "10 सही जवाब दें", progress.totalCorrect >= 10)
        AchievementCard("🏅", "XP चैंपियन", "100 XP कमाएँ", progress.xp >= 100)
    }
}

@Composable
private fun ProgressScreen(progress: LearnerProgress, onRewards: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("आपकी प्रगति", "सीखने का सफ़र यहीं सेव होता है")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("💎", "${progress.xp}", "कुल XP", Modifier.weight(1f))
            SummaryCard("🔥", "${progress.streak}", "दिन की streak", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("📚", "${progress.completedLessons}", "पाठ", Modifier.weight(1f))
            SummaryCard("✅", "${progress.totalCorrect}", "सही जवाब", Modifier.weight(1f))
        }
        Text("स्थानीय लीडरबोर्ड", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(18.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🥇", fontSize = 26.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("आपका डिवाइस स्कोर", color = Ink, fontWeight = FontWeight.Bold)
                        Text("केवल आपके डिवाइस पर", color = Muted, fontSize = 12.sp)
                    }
                }
                Text("${progress.xp} XP", color = DarkGreen, fontWeight = FontWeight.Bold)
            }
        }
        Text("स्कोर स्थानीय है; इसे ऑनलाइन साझा नहीं किया जाता।", color = Muted, fontSize = 13.sp)
        PrimaryButton("बैज और इनाम देखें", onRewards)
    }
}

@Composable
private fun ProfileScreen(
    course: Course?,
    progress: LearnerProgress,
    onSettings: () -> Unit,
    onLanguage: () -> Unit,
    onRewards: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("प्रोफ़ाइल", "आपकी सीखने की जगह")
        Card(colors = CardDefaults.cardColors(containerColor = Green), shape = RoundedCornerShape(24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = White.copy(alpha = 0.25f), modifier = Modifier.size(64.dp)) {
                    Box(contentAlignment = Alignment.Center) { Text("🦉", fontSize = 36.sp) }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("भाषा सीखने वाले", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("${progress.xp} XP · 🔥 ${progress.streak} दिन", color = White.copy(alpha = 0.9f))
                }
            }
        }
        MenuCard("🌐", "सीखने की भाषा", course?.let { "${it.flag} ${it.name}" } ?: "अभी चुनें", onLanguage)
        MenuCard("🏆", "XP और बैज", "${progress.completedLessons} पाठ पूरे", onRewards)
        MenuCard("⚙️", "सेटिंग्स", "ऑफ़लाइन और ऐप जानकारी", onSettings)
        Text("MegaLearn · सीखें, बढ़ें, मुस्कुराएँ 😊", color = Muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PageHeader("सेटिंग्स", "आपकी सीखने की प्राथमिकताएँ", onBack)
        MenuCard("📡", "ऑफ़लाइन मोड", "पाठ और प्रगति डिवाइस पर", {})
        MenuCard("🔊", "उच्चारण", "Android की उपलब्ध टेक्स्ट-टू-स्पीच आवाज़", {})
        MenuCard("🇮🇳", "व्याख्या की भाषा", "हिंदी", {})
        Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("डेटा और गोपनीयता", fontWeight = FontWeight.Bold, color = Ink)
                Text("MegaLearn इंटरनेट अनुमति नहीं माँगता। आपकी प्रगति इस डिवाइस के Room डेटाबेस में रहती है।", color = Muted, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun LanguageCard(course: Course, selected: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = if (selected) PaleGreen else White),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (selected) Green else androidx.compose.ui.graphics.Color(0xFFE7ECE4))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(course.flag, fontSize = 30.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(course.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("हिंदी में शुरुआती पाठ", fontSize = 13.sp, color = Muted)
            }
            Text(if (selected) "✓" else "›", color = if (selected) DarkGreen else Muted, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CourseOverviewCard(course: Course, progress: LearnerProgress, onStart: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(course.flag, fontSize = 36.sp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(course.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                    Text("सिखाने की भाषा: हिंदी", color = Muted, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("पाठ ${progress.completedLessons + 1} · रोज़मर्रा के शब्द", color = Ink)
            Spacer(Modifier.height(10.dp))
            PrimaryButton("सीखना जारी रखें", onStart)
        }
    }
}

@Composable
private fun VocabularyCard(word: String, meaning: String, pronunciation: String, locale: String) {
    val context = LocalContext.current
    val textToSpeech = remember {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.ERROR) {
                Toast.makeText(context, "इस डिवाइस पर टेक्स्ट-टू-स्पीच उपलब्ध नहीं है।", Toast.LENGTH_SHORT).show()
            }
        }
    }
    DisposableEffect(textToSpeech) {
        onDispose { textToSpeech.shutdown() }
    }
    Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(word, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("हिंदी: $meaning", color = DarkGreen, fontSize = 15.sp)
                Text("उच्चारण: $pronunciation", color = Muted, fontSize = 13.sp)
            }
            TextButton(onClick = {
                val language = textToSpeech.setLanguage(Locale.forLanguageTag(locale))
                if (language == TextToSpeech.LANG_MISSING_DATA || language == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(context, "इस भाषा की ऑफ़लाइन आवाज़ इंस्टॉल नहीं है।", Toast.LENGTH_SHORT).show()
                } else {
                    textToSpeech.speak(word, TextToSpeech.QUEUE_FLUSH, null, "word-$word")
                }
            }) {
                Text("🔊", fontSize = 23.sp)
            }
        }
    }
}

@Composable
private fun LessonInfoCard(title: String, content: String, translation: String?) {
    Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(content, color = Ink, fontSize = 18.sp, modifier = Modifier.padding(top = 8.dp))
            if (translation != null) {
                Text("हिंदी अर्थ: $translation", color = DarkGreen, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun MissionCard(complete: Boolean, onRewards: () -> Unit) {
    Card(onClick = onRewards, colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (complete) "✅" else "🎯", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (complete) "आज का पाठ पूरा!" else "एक पाठ पूरा करें", color = Ink, fontWeight = FontWeight.Bold)
                Text(if (complete) "आपका दैनिक मिशन पूरा हुआ।" else "इनाम: XP और एक नई उपलब्धि", color = Muted, fontSize = 13.sp)
            }
            Text("›", color = Muted, fontSize = 24.sp)
        }
    }
}

@Composable
private fun PathCard(completedLessons: Int) {
    Card(colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PathNode("⭐", true)
                Divider(Modifier.weight(1f).padding(horizontal = 8.dp), color = Green, thickness = 3.dp)
                PathNode("📖", completedLessons >= 1)
                Divider(Modifier.weight(1f).padding(horizontal = 8.dp), color = if (completedLessons >= 2) Green else PaleGreen, thickness = 3.dp)
                PathNode("🏆", completedLessons >= 3)
            }
            Spacer(Modifier.height(10.dp))
            Text("शुरुआत → नए शब्द → पहला मील का पत्थर", color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PathNode(emoji: String, complete: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (complete) PaleGreen else Cream,
        border = androidx.compose.foundation.BorderStroke(2.dp, if (complete) Green else androidx.compose.ui.graphics.Color(0xFFE1E9DD)),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 21.sp) }
    }
}

@Composable
private fun AchievementCard(emoji: String, name: String, description: String, unlocked: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = if (unlocked) PaleGreen else White), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (unlocked) emoji else "🔒", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = Ink, fontWeight = FontWeight.Bold)
                Text(description, color = Muted, fontSize = 13.sp)
            }
            if (unlocked) Text("✓", color = DarkGreen, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SummaryCard(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 25.sp)
            Text(value, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Text(label, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MenuCard(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = White), shape = RoundedCornerShape(16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(emoji, fontSize = 25.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 13.sp)
            }
            Text("›", color = Muted, fontSize = 23.sp)
        }
    }
}

@Composable
private fun InfoPill(emoji: String, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, color = Ink, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatChip(emoji: String, value: String) {
    Surface(color = White, shape = RoundedCornerShape(20.dp)) {
        Text("$emoji $value", modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), color = Ink, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PageHeader(title: String, subtitle: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack) { Text("‹", fontSize = 28.sp, color = Ink) }
        }
        Column {
            Text(title, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun EmptyCourseScreen(onChoose: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🌍", fontSize = 35.sp)
        Text("पहले एक भाषा चुनें", color = Ink, fontWeight = FontWeight.Bold)
        TextButton(onClick = onChoose) { Text("भाषाएँ देखें") }
    }
}

@Composable
private fun PrimaryButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Green,
            contentColor = White,
            disabledContainerColor = androidx.compose.ui.graphics.Color(0xFFC9D8C1),
            disabledContentColor = White
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
