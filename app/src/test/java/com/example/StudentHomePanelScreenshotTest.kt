package com.example

import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.screens.dashboard.HomeLateWork
import com.example.ui.screens.dashboard.HomePeriod
import com.example.ui.screens.dashboard.StudentHomeModel
import com.example.ui.screens.dashboard.StudentHomePanel
import com.example.ui.theme.ScholaTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the student home panel at the approved render's own pixel size
 * (780 x 1688 at 2x, i.e. 390 x 844 dp) so the output can be diffed against
 * the approved file without rescaling.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StudentHomePanelScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun save(name: String) {
    val dir = File("build/reports/screenshots")
    if (!dir.exists()) dir.mkdirs()
    composeTestRule.onRoot().captureRoboImage(filePath = "build/reports/screenshots/$name.png")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_approved() {
    composeTestRule.setContent {
      ScholaTheme {
        StudentHomePanel(approvedStudentHomeModel())
      }
    }
    save("student_home")
  }

  /** Her widths exactly, height raised to 112 dp: vertical stretch only. Held, not sent. */
  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_figures_stretch() {
    composeTestRule.setContent {
      ScholaTheme {
        StudentHomePanel(
          approvedStudentHomeModel(),
          figureHeight = 112.dp,
          figureStretch = true
        )
      }
    }
    save("student_home_figstretch")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_rail_a() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 1) } }
    save("student_home_rail_a")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_rail_b() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 2) } }
    save("student_home_rail_b")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_rail_c() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 3) } }
    save("student_home_rail_c")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_rail_d() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 4) } }
    save("student_home_rail_d")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_marker_1() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 5) } }
    save("student_home_marker_1")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_marker_2() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 6) } }
    save("student_home_marker_2")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_marker_3() {
    composeTestRule.setContent { ScholaTheme { StudentHomePanel(approvedStudentHomeModel(), railStyle = 7) } }
    save("student_home_marker_3")
  }

  @Test
  @Config(qualifiers = "w390dp-h844dp-xhdpi", sdk = [34])
  fun student_home_hero_300() {
    composeTestRule.setContent {
      ScholaTheme {
        StudentHomePanel(approvedStudentHomeModel(), heroHeight = 300.dp)
      }
    }
    save("student_home_hero300")
  }
}

/** The exact content of the approved render. */
fun approvedStudentHomeModel() = StudentHomeModel(
  dateLabel = "MON 31 AUG",
  periodLabel = "PERIOD 1 OF 6 · CLASS 10-A",
  firstName = "Aarav",
  roll = "15",
  attendance = "98.2%",
  inClass = "1st",
  lateWork = HomeLateWork(
    subject = "English",
    title = "Critical essay, Merchant of Venice",
    badge = "2 DAYS LATE"
  ),
  lateWorkMore = listOf(
    HomeLateWork(
      subject = "Mathematics",
      title = "Revise integration, Exercise 7.4",
      badge = "DUE TODAY"
    )
  ),
  periods = listOf(
    HomePeriod("08:40", "Mathematics", "Prof. Sunita Rao", "Room 204", "NOW", 35),
    HomePeriod("09:15", "Physics", "Dr. Rajesh Mukhopadhyay", "Physics Lab", "NEXT"),
    HomePeriod("10:15", "English Literature", "Mrs. Meenakshi Sundaram", "Room 204"),
    HomePeriod("11:00", "Social Studies", "Mr. Vikramaditya Singh", "Room 204"),
    HomePeriod("12:15", "Computer Science", "Mrs. Priya Kulkarni", "Computer Lab 1"),
    HomePeriod("13:00", "Physical Education", "Mr. Amit Deshmukh", "Main Sports Ground")
  ),
  periodCount = 6
)
