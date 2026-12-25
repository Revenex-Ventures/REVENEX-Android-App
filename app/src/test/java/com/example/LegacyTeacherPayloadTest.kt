package com.example

import com.example.data.model.Teacher
import com.example.data.model.ExamSchedule
import com.example.data.model.FeeRecord
import com.example.data.datasource.SupabaseRow
import com.example.data.datasource.normalizedModelPayload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LegacyTeacherPayloadTest {
  @Test fun feeUsesAuthoritativeStudentColumn() {
    val row = SupabaseRow(id = "fee", student_id = "student", payload = Json.parseToJsonElement("""{"studentId":"stale"}""").jsonObject)
    assertEquals("\"student\"", normalizedModelPayload(row, FeeRecord::class)["studentId"].toString())
  }

  private val adapter = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build().adapter(Teacher::class.java)

  @Test fun legacyTeacherWithMissingOptionalDetailsRemainsReadable() {
    val teacher = requireNotNull(adapter.fromJson("""{"id":"legacy","employeeId":"EMP-1","name":"Synthetic Teacher","assignedClasses":[],"subjects":[]}"""))
    assertEquals("Synthetic Teacher", teacher.name)
    assertEquals("", teacher.dob)
    assertEquals("", teacher.department)
    assertEquals(0, teacher.weeklyPeriods)
    assertEquals("", teacher.email)
  }

  @Test fun minimalPublicationExamKeepsUnknownScheduleAndPassingCriteriaUnset() {
    val row = SupabaseRow(id = "exam", payload = Json.parseToJsonElement("""{"name":"Synthetic exam","term":"Term 1","subjects":[{"subjectName":"Mathematics","maxMarks":100}]}""").jsonObject)
    val payload = normalizedModelPayload(row, ExamSchedule::class)
    val exam = requireNotNull(Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build().adapter(ExamSchedule::class.java).fromJson(payload.toString()))
    assertEquals("Synthetic exam", exam.title)
    assertEquals("", exam.subjects.single().date)
    assertEquals(null, exam.subjects.single().passingMarks)
  }

  @Test fun missingRequiredIdentityStillFails() {
    assertThrows(JsonDataException::class.java) { adapter.fromJson("""{"id":"legacy","employeeId":"EMP-1"}""") }
  }
}
