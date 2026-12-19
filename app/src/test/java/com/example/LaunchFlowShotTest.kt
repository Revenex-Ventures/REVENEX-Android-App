package com.example

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The app really opening and really taking input: real MainActivity, real sign-in, real nav. */
@RunWith(RobolectricTestRunner::class)
class LaunchFlowShotTest {
  @get:Rule val rule = createAndroidComposeRule<MainActivity>()

  private fun count(tag: String): Int = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

  private fun settle() {
    rule.mainClock.advanceTimeBy(1_500)
    rule.mainClock.advanceTimeBy(1_500)
    rule.waitForIdle()
  }

  private fun tap(label: String) {
    val matches = rule.onAllNodes(hasText(label, substring = true, ignoreCase = true))
    matches[0].performClick()
  }

  private fun enter(roleTag: String, tag: String) {
    // The persona row carries its own tag; its label text also appears in the app bar.
    // The persona list scrolls; teacher and student sit below the fold on this device.
    rule.onNodeWithTag("role_select_" + roleTag).performScrollTo().performClick()
    rule.onAllNodes(hasText("Enter", substring = true))[0].performScrollTo().performClick()
    settle()
    runCatching { rule.waitUntil(timeoutMillis = 45_000) { count(tag) > 0 } }
    val found = listOf("admin_dashboard_list","principal_dashboard_list","teacher_dashboard_list","student_dashboard_list","parent_dashboard_list")
      .filter { count(it) > 0 }
    check(found.contains(tag)) { "wanted $tag for $roleTag, on screen: $found" }
  }

  @Test
  @Config(sdk = [34])
  fun admin_reaches_home() = enter("admin", "admin_dashboard_list")

  @Test
  @Config(sdk = [34])
  fun principal_reaches_home() = enter("principal", "principal_dashboard_list")

  @Test
  @Config(sdk = [34])
  fun teacher_reaches_home() = enter("teacher", "teacher_dashboard_list")

  @Test
  @Config(sdk = [34])
  fun student_reaches_home() = enter("student", "student_dashboard_list")

  /** The home must scroll: the last period has to come into view. */
  @Test
  @Config(sdk = [34])
  fun student_home_scrolls() {
    enter("student", "student_dashboard_list")
    val list = rule.onNodeWithTag("student_dashboard_list")
    list.performTouchInput { swipeUp() }
    rule.waitForIdle()
    list.performTouchInput { swipeUp() }
    rule.waitForIdle()
    val lastPeriod = rule.onAllNodes(hasText("13:00", substring = true)).fetchSemanticsNodes().size
    check(lastPeriod > 0) { "the last period never came into view, the home does not scroll" }
  }

  /** Each dock destination the app registers must take us off the home screen. */
  @Test
  @Config(sdk = [34])
  fun teacher_dock_destinations() {
    enter("teacher", "teacher_dashboard_list")
    // Routes are lowercase; the dock tags use the route.
    val targets = mapOf(
      "Homework" to "homework",
      "Timetable" to "timetable",
      "More" to "operations_hub"
    )
    for ((label, route) in targets) {
      rule.onNodeWithTag("dock_tab_$route").performClick()
      settle()
      check(count("teacher_dashboard_list") == 0) { "tapping $label left us on the teacher home" }
      rule.onNodeWithTag("dock_tab_dashboard").performClick()
      settle()
      check(count("teacher_dashboard_list") > 0) { "could not get back to the teacher home" }
    }
  }
}
