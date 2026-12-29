package com.example

import androidx.startup.Initializer
import androidx.test.core.app.ApplicationProvider
import com.example.data.datasource.SupabaseDataSource
import com.example.data.model.AttendanceStatus
import com.example.data.model.StudentAttendance
import com.example.data.model.parseSchoolDate
import com.example.data.model.schoolDate
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LocalSupabaseAttendanceAcceptanceTest {
  @Test fun studentAndParentReadProviderSettledFee() = runBlocking {
    val fixture = System.getenv("REVENEX_LOCAL_ANDROID_FIXTURE")
    assumeTrue(BuildConfig.LOCAL_ACCEPTANCE && !fixture.isNullOrBlank() &&
      System.getenv("REVENEX_LOCAL_PAID_FEE") == "acceptance_fee")
    val expectedPaid = System.getenv("REVENEX_LOCAL_PAID_FEE_PAISE")?.toLongOrNull() ?: 500_000L
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    for (name in listOf("auth.SupabaseInitializer", "storage.SupabaseInitializer")) {
      val initializer = Class.forName("io.github.jan.supabase.$name")
        .getDeclaredConstructor().newInstance() as Initializer<*>
      initializer.create(application)
    }
    val passwords = Json.parseToJsonElement(File(requireNotNull(fixture)).readText()).jsonObject
    val source = SupabaseDataSource()
    Dispatchers.setMain(Dispatchers.Default)
    try {
      withTimeout(60_000) {
        for (role in listOf("student", "parent")) {
          val email = "$role@revenex.test"
          assertTrue(source.authenticate(email, passwords.getValue(email).jsonPrimitive.content))
          val fee = source.getFeeRecordsFlow().first().single { it.id == "acceptance_fee" }
          assertEquals("acceptance_student", fee.studentId)
          assertEquals(500_000L, fee.totalFee)
          assertEquals(expectedPaid, fee.paidAmount)
          assertEquals(500_000L - expectedPaid, fee.pendingAmount)
          if (expectedPaid < 500_000L) assertTrue(fee.transactions.any {
            it.method == "Razorpay Test Refund" && it.amount == expectedPaid - 500_000L && it.status == "REFUNDED"
          })
          source.logout()
        }
      }
    } finally {
      runCatching { source.logout() }
      Dispatchers.resetMain()
    }
  }

  @Test fun teacherSavesAndParentReadsTheVersionedRegister() = runBlocking {
    val fixture = System.getenv("REVENEX_LOCAL_ANDROID_FIXTURE")
    assumeTrue(BuildConfig.LOCAL_ACCEPTANCE && !fixture.isNullOrBlank())
    val application = ApplicationProvider.getApplicationContext<android.app.Application>()
    for (name in listOf("auth.SupabaseInitializer", "storage.SupabaseInitializer")) {
      val initializer = Class.forName("io.github.jan.supabase.$name")
        .getDeclaredConstructor().newInstance() as Initializer<*>
      initializer.create(application)
    }
    val passwords = Json.parseToJsonElement(File(requireNotNull(fixture)).readText()).jsonObject
    val source = SupabaseDataSource()
    val slot = "Morning Roll Call"
    val date = schoolDate()
    val expectedDay = requireNotNull(parseSchoolDate(date))
    var stage = "teacher sign-in"
    Dispatchers.setMain(Dispatchers.Default)
    try {
      withTimeout(60_000) {
        val teacher = "teacher@revenex.test"
        assertTrue(source.authenticate(teacher, passwords.getValue(teacher).jsonPrimitive.content))
        stage = "write register"
        val student = source.getStudentsFlow().first().single()
        assertEquals("acceptance_student", student.id)
        val saved = source.getClassAttendanceFlow().first().values
          .firstOrNull { it.sessionSlot == slot && parseSchoolDate(it.date) == expectedDay }
          ?.studentList?.singleOrNull()
        source.saveRollCall(student.classGrade, student.division, date, listOf(
          StudentAttendance(student.id, student.name, student.rollNumber, AttendanceStatus.PRESENT,
            revision = saved?.revision ?: 0)
        ), slot)
        stage = "parent read-back"
        source.logout()
        val parent = "parent@revenex.test"
        assertTrue(source.authenticate(parent, passwords.getValue(parent).jsonPrimitive.content))
        val records = source.getClassAttendanceFlow().first().values.filter {
          it.sessionSlot == slot && parseSchoolDate(it.date) == expectedDay
        }
        val attendance = records.single().studentList.single()
        assertEquals(student.id, attendance.studentId)
        assertEquals(AttendanceStatus.PRESENT, attendance.status)
      }
    } catch (failure: Throwable) {
      throw AssertionError("Local Android adapter failed at $stage (${failure.javaClass.simpleName}).")
    } finally {
      runCatching { source.logout() }
      Dispatchers.resetMain()
    }
  }
}
