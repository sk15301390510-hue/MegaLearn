package com.megalearn.app.data

import android.content.Context
import org.json.JSONObject

data class Vocabulary(
    val word: String,
    val meaning: String,
    val pronunciation: String
)

data class QuizQuestion(
    val prompt: String,
    val answer: String,
    val options: List<String>,
    val mode: String,
    val picture: String
)

data class Course(
    val id: String,
    val name: String,
    val flag: String,
    val locale: String,
    val vocabulary: List<Vocabulary>,
    val sentence: String,
    val sentenceMeaning: String,
    val grammar: String,
    val quiz: List<QuizQuestion>
)

class CourseRepository(context: Context) {
    val courses: List<Course> = context.assets.open("lessons.json").bufferedReader().use { reader ->
        val root = JSONObject(reader.readText())
        val courseArray = root.getJSONArray("courses")
        (0 until courseArray.length()).map { index ->
            val course = courseArray.getJSONObject(index)
            val words = course.getJSONArray("vocabulary")
            val vocabulary = (0 until words.length()).map { wordIndex ->
                val word = words.getJSONObject(wordIndex)
                Vocabulary(
                    word = word.getString("word"),
                    meaning = word.getString("meaning"),
                    pronunciation = word.getString("pronunciation")
                )
            }
            val questions = course.getJSONArray("quiz")
            val quiz = (0 until questions.length()).map { questionIndex ->
                val question = questions.getJSONObject(questionIndex)
                val options = question.getJSONArray("options")
                QuizQuestion(
                    prompt = question.getString("prompt"),
                    answer = question.getString("answer"),
                    options = (0 until options.length()).map(options::getString),
                    mode = question.optString("mode", "choice"),
                    picture = question.optString("picture", "")
                )
            }
            Course(
                id = course.getString("id"),
                name = course.getString("name"),
                flag = course.getString("flag"),
                locale = course.getString("locale"),
                vocabulary = vocabulary,
                sentence = course.getString("sentence"),
                sentenceMeaning = course.getString("sentenceMeaning"),
                grammar = course.getString("grammar"),
                quiz = quiz
            )
        }
    }

    fun course(id: String): Course = courses.firstOrNull { it.id == id }
        ?: error("No offline course is available for language id: $id")
}
