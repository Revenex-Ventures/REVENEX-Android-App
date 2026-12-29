package com.example

import android.content.ContentResolver
import android.graphics.pdf.PdfRenderer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.repository.ErpDataRepository
import com.example.data.repository.SampleData
import com.example.ui.screens.academics.exportPublishedStudentReport
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineReviewDeviceTest {
  @get:Rule val compose = createAndroidComposeRule<MainActivity>()

  @Test fun principalDashboardOpens() = openDashboard("principal", "principal_dashboard_list")

  @Test fun teacherDashboardOpens() = openDashboard("teacher", "teacher_dashboard_list")

  @Test fun studentDashboardOpens() = openDashboard("student", "student_dashboard_list")

  @Test fun guardianDashboardOpens() = openDashboard("parent", "student_dashboard_list")

  @Test fun publishedReportOpensAsPdf() {
    assumeTrue(BuildConfig.APPLICATION_ID.endsWith(".review"))
    val context = compose.activity
    val report = SampleData.initialReportCards.first { it.published }
    val student = SampleData.initialStudents.first { it.id == report.studentId }
      .copy(name = "Synthetic Device PDF")
    assertNull(exportPublishedStudentReport(context, student, report.copy(published = false)))
    assertNull(exportPublishedStudentReport(context, student, report.copy(schoolId = "other-school")))
    val uri = requireNotNull(exportPublishedStudentReport(context, student, report))
    try {
      // PdfRenderer owns the descriptor after a successful construction.
      val descriptor = requireNotNull(context.contentResolver.openFileDescriptor(uri, "r"))
      PdfRenderer(descriptor).use { pdf ->
        assertEquals(1, pdf.pageCount)
        pdf.openPage(0).use { assertTrue(it.width > 0 && it.height > 0) }
      }
    } finally {
      if (uri.scheme == ContentResolver.SCHEME_FILE) File(requireNotNull(uri.path)).delete()
      else context.contentResolver.delete(uri, null, null)
    }
  }

  private fun openDashboard(role: String, dashboard: String) {
    assumeTrue(BuildConfig.APPLICATION_ID.endsWith(".review"))
    compose.runOnIdle { ErpDataRepository.getInstance().logout() }
    waitFor("try_demo")
    compose.onNodeWithTag("try_demo").performClick()
    compose.onNodeWithTag("role_select_$role").performScrollTo().performClick()
    compose.onNodeWithTag("submit_login_button").performScrollTo().performClick()
    waitFor(dashboard)
    compose.onNodeWithTag(dashboard).assertIsDisplayed()
  }

  private fun waitFor(tag: String) {
    compose.waitUntil(15_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
  }
}
