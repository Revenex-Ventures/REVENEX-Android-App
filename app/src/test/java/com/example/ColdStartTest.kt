package com.example

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A cold start, as a phone does it: a fresh process, an empty state, the real MainActivity,
 * the real sign-in screen, and then the role's home actually drawing.
 *
 * Each test method gets its own Robolectric application and its own activity, so nothing
 * carries over from the test before it. A blank first frame or a crash on the way to the
 * home fails here instead of on the device.
 */
@RunWith(RobolectricTestRunner::class)
class ColdStartTest {
  @get:Rule val rule = createAndroidComposeRule<MainActivity>()

  private fun count(tag: String): Int = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

  private fun settle() {
    rule.mainClock.advanceTimeBy(1_500)
    rule.mainClock.advanceTimeBy(1_500)
    rule.waitForIdle()
  }

  /** The first screen has to draw something. A repaint that leaves it blank fails here. */
  private fun assertFirstScreenDrawn() {
    settle()
    check(count("role_select_admin") > 0) {
      "cold start drew no sign-in screen: the persona list is missing"
    }
    check(rule.onAllNodes(hasText("Enter", substring = true)).fetchSemanticsNodes().isNotEmpty()) {
      "cold start drew no Enter button"
    }
  }

  private fun coldStartInto(roleTag: String, homeTag: String) {
    assertFirstScreenDrawn()
    rule.onNodeWithTag("role_select_$roleTag").performScrollTo().performClick()
    rule.onAllNodes(hasText("Enter", substring = true))[0].performScrollTo().performClick()
    settle()
    runCatching { rule.waitUntil(timeoutMillis = 45_000) { count(homeTag) > 0 } }
    val drawn = listOf(
      "admin_dashboard_list", "principal_dashboard_list", "teacher_dashboard_list",
      "student_dashboard_list", "parent_dashboard_list"
    ).filter { count(it) > 0 }
    check(drawn.contains(homeTag)) {
      "cold start as $roleTag never drew $homeTag; on screen: $drawn"
    }
  }

  @Test
  @Config(sdk = [34])
  fun admin_home_draws_from_a_cold_start() = coldStartInto("admin", "admin_dashboard_list")

  @Test
  @Config(sdk = [34])
  fun principal_home_draws_from_a_cold_start() = coldStartInto("principal", "principal_dashboard_list")

  @Test
  @Config(sdk = [34])
  fun teacher_home_draws_from_a_cold_start() = coldStartInto("teacher", "teacher_dashboard_list")

  @Test
  @Config(sdk = [34])
  fun student_home_draws_from_a_cold_start() = coldStartInto("student", "student_dashboard_list")

  /**
   * This build ships no supabase.local.properties, so there is no backend to switch to.
   * The toggle has to say so and stay put instead of moving the app into a mode that
   * cannot sign anyone in.
   */
  @Test
  @Config(sdk = [34])
  fun supabase_toggle_stays_closed_without_configuration() {
    assertFirstScreenDrawn()
    val chip = rule.onAllNodes(hasText("Not configured", substring = true))
    check(chip.fetchSemanticsNodes().isNotEmpty()) {
      "the Supabase toggle does not say it is not configured in this build"
    }
    check(rule.onAllNodes(hasText("not configured in this build", substring = true)).fetchSemanticsNodes().isNotEmpty()) {
      "nothing on screen explains why the toggle is closed"
    }
    runCatching { chip[0].performClick() }
    settle()
    check(count("role_select_admin") > 0) {
      "tapping the closed toggle moved the app off the demo sign-in screen"
    }
  }
}
