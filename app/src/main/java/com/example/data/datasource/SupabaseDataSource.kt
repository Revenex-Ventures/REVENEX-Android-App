package com.example.data.datasource

import com.example.data.model.*
import com.example.data.push.PushRegistrar
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.bodyAsText
import io.github.jan.supabase.auth.mfa.AuthenticatorAssuranceLevel
import io.github.jan.supabase.auth.mfa.FactorType
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicLong
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.util.UUID

@Serializable
data class SupabaseRow(
  val id: String,
  val school_id: String = "",
  val session_id: String = "",
  val section_id: String? = null,
  val student_id: String? = null,
  val profile_id: String? = null,
  val payload: JsonObject = JsonObject(emptyMap()),
  val role: String = "",
  val name: String = "",
  val email: String = "",
  val grade: String = "",
  val class_id: String = "",
  val division: String = "",
  val term: String = "",
  val subject: String = "",
  val obtained: Int = 0,
  val maximum: Int = 100,
  val published: Boolean = false,
  val attendance_date: String = "",
  val session_slot: String = "Morning Roll Call",
  val status: String = "",
  val title: String = "",
  val message: String = "",
  val category: String = "SYSTEM",
  val is_read: Boolean = false,
  val created_at: String = "",
  val assignment_id: String = "",
  val completed: Boolean = false,
  val attachment_ref:String="",
  val attachment_name:String="",
  val note:String="",
  val feedback:String="",
  val review_status:String="SUBMITTED",
  val version:Int=0,
  val submitted_at:String?=null,
  val reviewed_at:String?=null,
  val actionable_id:String="",
  val publication_state:String="PUBLISHED",
  val closes_at:String?=null,
  val review_state:String="DRAFT",
  val required_subjects:List<String> = emptyList(),
  val eligible_student_ids:List<String> = emptyList(),
  val exam_id:String="",
  val published_at:String?=null,
  val action: String = "",
  val table_name: String = "",
  val record_id: String = ""
)

@Serializable
data class ChildTransportSummary(
  val routeNumber: String? = null,
  val routeName: String? = null,
  val vehicleNumber: String? = null,
  val pickupStartTime: String? = null,
  val dropStartTime: String? = null,
  val stops: List<String>? = null,
)

internal fun normalizedModelPayload(row: SupabaseRow, model: kotlin.reflect.KClass<*>): JsonObject {
  val data = row.payload.toMutableMap()
  data["id"] = JsonPrimitive(row.id)
  data["schoolId"] = JsonPrimitive(row.school_id)
  data["sessionId"] = JsonPrimitive(row.session_id)
  if (model == FeeRecord::class) {
    row.student_id?.let { data["studentId"] = JsonPrimitive(it) }
  }
  if (model == Student::class) {
    data["feeStatus"] = JsonPrimitive("PENDING")
    data["feePendingAmount"] = JsonPrimitive(0L)
    data["feeSummaryAvailable"] = JsonPrimitive(false)
  }
  if (model == ExamSchedule::class) {
    if (!data.containsKey("title")) data["title"] = data["name"] ?: JsonPrimitive("")
    if (!data.containsKey("startDate")) data["startDate"] = data["examDate"] ?: JsonPrimitive("")
    if (!data.containsKey("endDate")) data["endDate"] = data["examDate"] ?: JsonPrimitive("")
  }
  return JsonObject(data)
}

data class BackendSyncState(val busy: Boolean = false, val message: String = "", val failed: Boolean = false)

/** Derive summaries only from rows already authorized by PostgreSQL RLS. */
internal fun summarizeSupabaseStudent(student: Student, fees: List<FeeRecord>, attendance: List<SupabaseRow>): Student {
  val permittedFees=fees.filter { it.studentId==student.id }
  return student.copy(
    feeSummaryAvailable=permittedFees.isNotEmpty(),
    feePendingAmount=permittedFees.sumOf { it.pendingAmount },
    feeStatus=permittedFees.firstOrNull { it.status==FeeStatus.OVERDUE }?.status
      ?: permittedFees.firstOrNull { it.pendingAmount>0 }?.status ?: FeeStatus.PAID,
    attendancePercent=schoolAttendanceSummary(student,attendance).percentage,
    rank=0,gpa=0.0
  )
}

/** Submission status is child-specific, even when a guardian can read several children. */
internal fun assignmentForStudent(assignment: HomeworkAssignment, submissions: List<SupabaseRow>, studentId: String): HomeworkAssignment {
  val done=studentId.isNotBlank() && submissions.any {it.assignment_id==assignment.id && it.student_id==studentId && it.completed}
  return assignment.copy(isCompletedByStudent=done,submissionStatus=if(done)"Submitted" else "Pending")
}

/** No sample fallback. PostgreSQL RLS, not these filters, is the authorization boundary. */
class SupabaseDataSource : ErpDataSource {
  private val client get() = SupabaseProvider.client
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val rows = MutableStateFlow<Map<String,List<SupabaseRow>>>(emptyMap())
  private val user = MutableStateFlow(signedOutUser())
  private val presentationStudent = MutableStateFlow("")
  val syncState = MutableStateFlow(BackendSyncState())
  private val capabilities=MutableStateFlow(SchoolBackendCapabilities())
  override fun getBackendCapabilitiesFlow():Flow<SchoolBackendCapabilities> = capabilities
  private suspend fun loadCapabilities():SchoolBackendCapabilities = try {
    client.postgrest.rpc("erp_capabilities").decodeAs<SchoolBackendCapabilities>()
  }catch(e:CancellationException){throw e}catch(_:Exception){SchoolBackendCapabilities()}
  private var liveJob: Job? = null
  private var authenticated = false
  private val lifecycleLock=Mutex()
  private val reconciliationLock=Mutex()
  private val sessionRevision=AtomicLong()
  private val tables = listOf("students","teachers","classes","sections","timetables","notices","attendance",
    "assignments","assignment_submissions","marks","exams","fee_records","study_materials","leave_requests",
    "events","transport_routes","library_books","inventory","notifications","audit_logs")
  private val snapshotTables=tables+listOf("section_teachers","parent_student_links","subjects")

  private suspend fun readCompleteTable(name:String):List<SupabaseRow> = readCompleteRows(id=SupabaseRow::id) { after, size ->
    val response=client.from(name).select {
      count(Count.EXACT);order("id",Order.ASCENDING);limit(size.toLong())
      if(after!=null)filter{gt("id",after)}
    }
    SchoolPage(response.decodeList<SupabaseRow>(),response.countOrNull())
  }

  private fun requireSession() { check(authenticated) { "Sign in to the Supabase demo first." } }
  private inline fun <reified T:Any> models(table: String): Flow<List<T>> = rows.map { all ->
    all[table].orEmpty().map { row -> decode<T>(row) }
  }
  private inline fun <reified T:Any> decode(row: SupabaseRow): T {
    val data = normalizedModelPayload(row, T::class)
    return requireNotNull(moshi.adapter(T::class.java).fromJson(data.toString()))
  }
  private fun table(name: String) = rows.value[name].orEmpty()
  suspend fun childTransport(studentId: String): ChildTransportSummary? {
    requireSession()
    check(user.value.role == UserRole.PARENT && table("students").any { it.id == studentId })
    val revision = sessionRevision.get()
    val value = client.postgrest.rpc("child_transport", buildJsonObject {
      put("p_student", studentId)
    }).decodeAs<JsonElement>()
    check(authenticated && sessionRevision.get() == revision)
    return if (value == JsonNull) null else SupabaseProvider.json.decodeFromJsonElement<ChildTransportSummary>(value)
  }

  suspend fun refreshVerifiedPaymentData() {
    requireSession()
    listOf("fee_records","notifications","audit_logs").forEach { refresh(it) }
  }
  private suspend fun refresh(name: String) {
    val revision=sessionRevision.get()
    val result = readCompleteTable(name)
    val summaries=if(capabilities.value.attendance_summaries && name in setOf("attendance","students","marks"))readCompleteTable("attendance_summaries")else null
    rows.update { previous -> if(authenticated && sessionRevision.get()==revision)
      (previous+(name to result)).let{if(summaries!=null)it+("attendance_summaries" to summaries)else it}
        .also{validateAttendanceSummaryCompleteness(it)} else previous }
  }
  /** Atomic replacement drops revoked rows and catches missed submission/allocation events. */
  suspend fun reconcileSchoolData() = reconciliationLock.withLock {
    requireSession()
    val revision=sessionRevision.get();val actor=user.value;val session=activeSession
    try {
      val snapshot=fetchSchoolSnapshot(actor,session)
      rows.update { old -> if(authenticated && sessionRevision.get()==revision) snapshot.first else old }
      if(authenticated && sessionRevision.get()==revision)capabilities.value=snapshot.second
      if(sessionRevision.get()==revision && !syncState.value.busy)syncState.value=BackendSyncState(message="School data reconciled")
    } catch(e:Exception) {
      if(e is CancellationException)throw e
      if(sessionRevision.get()==revision && e is SchoolAccessChanged){
        sessionRevision.incrementAndGet();authenticated=false;rows.value=emptyMap();presentationStudent.value=""
        user.value=signedOutUser();activeSession="";capabilities.value=SchoolBackendCapabilities()
        syncState.value=BackendSyncState(message=e.message.orEmpty(),failed=true)
        liveJob?.cancel()
        withContext(NonCancellable){runCatching{withTimeout(5000){client.realtime.removeAllChannels();client.auth.clearSession()}}}
      } else if(sessionRevision.get()==revision){
        syncState.value=BackendSyncState(message="Unable to reconcile school data. Displayed data may be stale; retry when connected.",failed=true)
      }
      throw e
    }
  }
  private suspend fun fetchSchoolSnapshot(actor:UserProfile,session:String,beforeRead:(String)->Unit={}):Pair<Map<String,List<SupabaseRow>>,SchoolBackendCapabilities> {
    suspend fun profile()=client.from("profiles").select{filter{eq("id",actor.id)}}.decodeList<SupabaseRow>().singleOrNull()
    validateReconciledScope(actor,session,profile(),emptyMap())
    val available=loadCapabilities()
    check(available.loaded){"School backend capabilities could not be verified. No partial data was loaded."}
    val names=snapshotTables+if(available.attendance_summaries)listOf("attendance_summaries")else emptyList()
    val completeNames=names+if(available.result_batches)listOf("result_publication_scopes")else emptyList()
    val snapshot=completeNames.associateWith { beforeRead(it);readCompleteTable(it) }
    validateReconciledScope(actor,session,profile(),snapshot)
    validateAttendanceSummaryCompleteness(snapshot)
    return snapshot to available
  }
  private val mfaPrompt = MutableStateFlow<PrincipalMfaPrompt?>(null)
  val principalMfaPrompt = mfaPrompt.asStateFlow()
  private var pendingPrincipal: SupabaseRow? = null
  private var unverifiedFactor: String? = null
  private var securityPendingFactor: Pair<String, String>? = null

  private fun hasVerifiedAssurance() =
    client.auth.mfa.getAuthenticatorAssuranceLevel().current == AuthenticatorAssuranceLevel.AAL2

  suspend fun authenticate(email: String, password: String, schoolCode: String? = null): Boolean = lifecycleLock.withLock {
    authenticateSession(email,password,schoolCode)
  }
  @OptIn(SupabaseExperimental::class)
  private suspend fun authenticateSession(email: String, password: String, schoolCode: String? = null): Boolean {
    SupabaseProvider.configuration.validate()
    liveJob?.cancelAndJoin()
    sessionRevision.incrementAndGet()
    rows.value=emptyMap();presentationStudent.value=""; authenticated=false;user.value=signedOutUser();activeSession="";capabilities.value=SchoolBackendCapabilities()
    runCatching { client.realtime.removeAllChannels() }
    discardPendingMfa()
    discardSecurityEnrollment()
    securityPendingFactor = null
    client.auth.clearSession()
    syncState.value=BackendSyncState(true,"Signing in and loading school data…")
    var signInStage="auth"
    try {
      if (schoolCode == null) {
        client.auth.signInWith(Email) { this.email=email.trim(); this.password=password }
      } else {
        val body = buildJsonObject {
          put("school_code", schoolCode.trim())
          put("login_id", email.trim())
          put("password", password)
        }
        val response = client.functions.invoke("login-id", body = body)
        check(response.status.value in 200..299) { "School Code, ID or password is incorrect, or ID sign-in is unavailable." }
        val session = SupabaseProvider.json.decodeFromString<io.github.jan.supabase.auth.user.UserSession>(response.bodyAsText())
        client.auth.importSession(session)
        client.auth.retrieveUserForCurrentSession(updateSession = true)
      }
      val uid = requireNotNull(client.auth.currentUserOrNull()).id
      signInStage="profile"
      val profile = client.from("profiles").select { filter { eq("id",uid) } }.decodeList<SupabaseRow>().singleOrNull() ?: error("School profile not provisioned")
      signInStage="role"
      // Additional enum roles exist in SQL, but no dashboard is fabricated for them.
      val role = UserRole.entries.firstOrNull { it.name==profile.role }
        ?: error("This account role does not have a supported demo dashboard.")
      // Preserve the backend ADMIN identity, but never load or route its mobile portal.
      MobileRoleAccess.requireSupported(role)
      signInStage="MFA"
      // The build is pinned to local loopback; the database must also confirm
      // this signed-in synthetic account belongs to the isolated demo stack.
      val confirmedDemo = if (SupabaseProvider.configuration.localAcceptance) {
        runCatching { client.postgrest.rpc("revenex_demo_mode").decodeAs<Boolean>() }
          .getOrDefault(false)
      } else false
      if (requiresPrincipalMfa(role, confirmedDemo || (role == UserRole.PRINCIPAL && hasVerifiedAssurance()))) {
        preparePrincipalMfa(profile)
        syncState.value=BackendSyncState(message="Authenticator verification required")
        return false
      }
      finishSchoolSignIn(profile,role,confirmedDemo){signInStage=it}
      return true
    } catch (e: Exception) {
      failSignIn(signInStage,e)
    }
  }

  private suspend fun preparePrincipalMfa(profile: SupabaseRow) {
    pendingPrincipal = profile
    val prompt = withTimeoutOrNull(15_000) {
      val verified = client.auth.mfa.retrieveFactorsForCurrentUser().filter { it.isVerified }
      val choices = verified.filter { it.factorType == "totp" }.mapIndexed { index, factor ->
        AuthenticatorChoice(factor.id, factor.friendlyName?.takeIf { it.isNotBlank() } ?: "Authenticator ${index + 1}")
      }
      if (choices.isNotEmpty()) {
        PrincipalMfaPrompt(choices)
      } else {
        check(verified.isEmpty()) { "A verified factor exists but is unsupported on Android." }
        val factor = client.auth.mfa.enroll(FactorType.TOTP)
        unverifiedFactor = factor.id
        PrincipalMfaPrompt(listOf(AuthenticatorChoice(factor.id,"New authenticator")), factor.data.secret, factor.data.uri)
      }
    } ?: error("Authenticator setup timed out.")
    mfaPrompt.value = prompt
  }

  suspend fun verifyPrincipalMfa(factorId: String, code: String): Unit = lifecycleLock.withLock {
    val profile = pendingPrincipal ?: error("Sign in again to verify your authenticator.")
    check(mfaPrompt.value?.factors?.any { it.id == factorId } == true && isAuthenticatorCode(code)) {
      "Choose an authenticator and enter its six-digit code."
    }
    if (client.auth.currentUserOrNull()?.id != profile.id) {
      failSignIn("MFA",IllegalStateException("The sign-in session changed."))
    }
    try {
      // Each attempt uses a fresh challenge, including a retry after a timeout.
      val verified = withTimeoutOrNull(15_000) {
        client.auth.mfa.createChallengeAndVerify(factorId,code)
        isVerifiedPrincipalSession(profile.id,client.auth.currentUserOrNull()?.id,hasVerifiedAssurance())
      } ?: false
      check(verified)
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      error("Could not verify that code. Try a fresh code, or cancel and sign in again.")
    }
    unverifiedFactor = null
    var stage = "school data"
    try {
      finishSchoolSignIn(profile,UserRole.PRINCIPAL){stage=it}
      pendingPrincipal = null
      mfaPrompt.value = null
    } catch (e: Exception) {
      failSignIn(stage,e)
    }
  }

  private suspend fun discardPendingMfa() {
    val pendingFactor = unverifiedFactor
    val owner = pendingPrincipal?.id
    unverifiedFactor = null
    pendingPrincipal = null
    mfaPrompt.value = null
    if (pendingFactor != null && owner != null && client.auth.currentUserOrNull()?.id == owner) {
      withContext(NonCancellable) {
        runCatching { withTimeout(5_000) {
          val factor = client.auth.mfa.retrieveFactorsForCurrentUser().firstOrNull { it.id == pendingFactor }
          if (factor?.isVerified == false) client.auth.mfa.unenroll(pendingFactor)
        } }
      }
    }
  }

  // ---- Verified authenticator management (same-account AAL2 session only) ----

  private fun requireFactorManager(): String {
    val actor = user.value
    val sameUser = client.auth.currentUserOrNull()?.id == actor.id && actor.id.isNotBlank()
    check(authenticated && canManagePrincipalFactors(actor.role, cloud = true, verified = hasVerifiedAssurance(), sameUser = sameUser)) {
      "Sign in again to manage your authenticators."
    }
    return actor.id
  }

  suspend fun listAuthenticators(): List<AuthenticatorChoice> = lifecycleLock.withLock {
    val owner = requireFactorManager()
    val factors = withTimeout(15_000) { client.auth.mfa.retrieveFactorsForCurrentUser() }
    check(requireFactorManager() == owner)
    factors.filter { it.isVerified && it.factorType == "totp" }.mapIndexed { index, factor ->
      AuthenticatorChoice(factor.id, factor.friendlyName?.takeIf { it.isNotBlank() } ?: "Authenticator ${index + 1}")
    }
  }

  suspend fun beginAddAuthenticator(): AuthenticatorEnrollment = lifecycleLock.withLock {
    val owner = requireFactorManager()
    discardSecurityEnrollment()
    check(securityPendingFactor == null && requireFactorManager() == owner)
    withTimeout(15_000) {
      val factor = client.auth.mfa.enroll(FactorType.TOTP)
      securityPendingFactor = owner to factor.id
      check(requireFactorManager() == owner)
      AuthenticatorEnrollment(factor.id, factor.data.secret, factor.data.uri)
    }
  }

  suspend fun confirmAddAuthenticator(factorId: String, code: String) = lifecycleLock.withLock {
    val owner = requireFactorManager()
    check(securityPendingFactor == (owner to factorId) && isAuthenticatorCode(code))
    val verified = withTimeoutOrNull(15_000) {
      client.auth.mfa.createChallengeAndVerify(factorId, code)
      isVerifiedPrincipalSession(owner, client.auth.currentUserOrNull()?.id, hasVerifiedAssurance())
    } ?: false
    check(verified)
    securityPendingFactor = null
  }

  suspend fun removeAuthenticator(factorId: String) = lifecycleLock.withLock {
    val owner = requireFactorManager()
    withTimeout(15_000) {
      val verified = client.auth.mfa.retrieveFactorsForCurrentUser()
        .filter { it.isVerified && it.factorType == "totp" }
        .map { it.id }
      check(requireFactorManager() == owner && canRemoveAuthenticator(factorId, verified))
      client.auth.mfa.unenroll(factorId)
    }
    Unit
  }

  suspend fun cancelAddAuthenticator(factorId: String) = lifecycleLock.withLock {
    if (securityPendingFactor?.second == factorId) discardSecurityEnrollment()
  }

  private suspend fun discardSecurityEnrollment() {
    val (owner, factorId) = securityPendingFactor ?: return
    securityPendingFactor = null
    if (client.auth.currentUserOrNull()?.id != owner) return
    withContext(NonCancellable) {
      runCatching {
        withTimeout(5_000) {
          val pending = client.auth.mfa.retrieveFactorsForCurrentUser().firstOrNull { it.id == factorId }
          // Verification might have succeeded remotely even if its response never arrived.
          if (pending?.isVerified == false && client.auth.currentUserOrNull()?.id == owner) {
            client.auth.mfa.unenroll(factorId)
          }
        }
      }.onFailure {
        // Retry this known enrollment before the next add or when signing out.
        securityPendingFactor = owner to factorId
      }
    }
  }

  private suspend fun failSignIn(stage: String, e: Exception): Nothing {
    discardPendingMfa()
    liveJob?.cancel()
    liveJob = null
    authenticated = false
    rows.value = emptyMap()
    capabilities.value=SchoolBackendCapabilities()
    user.value = signedOutUser()
    activeSession = ""
    withContext(NonCancellable){runCatching{withTimeout(5000){client.realtime.removeAllChannels();client.auth.clearSession()}}}
    if(e is CancellationException){syncState.value=BackendSyncState();throw e}
    syncState.value = BackendSyncState(message = supabaseSignInFailure(stage,e), failed = true)
    throw IllegalStateException(syncState.value.message)
  }

  @OptIn(SupabaseExperimental::class, ExperimentalCoroutinesApi::class)
  private suspend fun finishSchoolSignIn(
    profile: SupabaseRow,
    role: UserRole,
    confirmedDemo: Boolean = false,
    beforeRead: (String) -> Unit,
  ) {
    val uid = profile.id
    if (role == UserRole.PRINCIPAL) {
      check(confirmedDemo || isVerifiedPrincipalSession(uid,client.auth.currentUserOrNull()?.id,hasVerifiedAssurance())) {
        "Authenticator verification is required."
      }
    }
    val actor=UserProfile(uid,profile.name,profile.email,role,role.displayName,"",profile.name.split(" ").mapNotNull { it.firstOrNull() }.joinToString("").take(2),schoolId=profile.school_id)
    beforeRead("school data")
    val snapshot=fetchSchoolSnapshot(actor,profile.session_id,beforeRead)
    if (role == UserRole.PRINCIPAL) {
      beforeRead("dashboard authorization")
      check(confirmedDemo || isVerifiedPrincipalSession(uid,client.auth.currentUserOrNull()?.id,hasVerifiedAssurance())) {
        "Authenticator verification is required."
      }
    }
    activeSession=profile.session_id
    rows.value=snapshot.first
    capabilities.value=snapshot.second
    val students=table("students")
    val own = students.firstOrNull { it.profile_id==uid } ?: if(role==UserRole.PARENT) students.firstOrNull() else null
    val section = table("sections").firstOrNull { it.id == own?.section_id }
    val grade = table("classes").firstOrNull { it.id == section?.class_id }?.grade
    val associatedClass = if (role == UserRole.TEACHER) {
      authoritativeTeacherClasses(uid, snapshot.first).firstOrNull().orEmpty()
    } else if (grade != null && section != null) {
      "$grade-${section.division}"
    } else ""
    authenticated=true
    user.value=actor.copy(associatedStudentId=own?.id.orEmpty(),
      associatedClass=associatedClass,
      associatedChildNames=if(role==UserRole.PARENT) students.map { it.id } else emptyList())
    PushRegistrar.registerAsync()
    syncState.value=BackendSyncState(message="School data loaded. Connecting live updates…")
    val liveRevision=sessionRevision.get()
    liveJob=CoroutineScope(Dispatchers.IO+SupervisorJob()).launch {
      // Realtime is a hint, not a durable inbox. Re-read authorized rows after
      // interrupted delivery; this child job is cancelled on every identity change.
      launch {
        while (isActive && sessionRevision.get()==liveRevision) {
          delay(30_000)
          try {
            reconcileSchoolData()
            if (sessionRevision.get()==liveRevision && !syncState.value.busy) {
              syncState.value=BackendSyncState(message="School inbox and task data reconciled")
            }
          } catch (e: Exception) {
            if (e is CancellationException) throw e
            if (sessionRevision.get()==liveRevision) syncState.value=BackendSyncState(
              message="Unable to refresh school updates. Displayed data may be stale; retrying automatically.",failed=true)
          }
        }
      }
      // DELETE messages do not have row-level authorization in Postgres Changes.
      // Periodic and foreground reconciliation above handles removals through RLS.
      val channel = client.channel("school:${actor.schoolId}:${profile.session_id}")
      try {
        for (name in tables) {
          val inserts = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = name
            filter("school_id", FilterOperator.EQ, actor.schoolId)
          }
          val updates = channel.postgresChangeFlow<PostgresAction.Update>(schema = "public") {
            table = name
            filter("school_id", FilterOperator.EQ, actor.schoolId)
          }
          launch(start = CoroutineStart.UNDISPATCHED) {
            merge(inserts, updates).conflate().collect {
              if (sessionRevision.get() != liveRevision) return@collect
              try {
                refresh(name)
              } catch (e: CancellationException) {
                throw e
              } catch (_: Exception) {
                if (sessionRevision.get() == liveRevision) {
                  syncState.value = BackendSyncState(message = "Live refresh failed. The next school sync will retry.", failed = true)
                }
              }
            }
          }
        }
        try {
          withTimeout(15_000) { channel.subscribe(blockUntilSubscribed = true) }
          if (sessionRevision.get() == liveRevision && !syncState.value.busy) {
            syncState.value = BackendSyncState(message = "School data loaded • live updates connected")
          }
        } catch (_: TimeoutCancellationException) {
          if (sessionRevision.get() == liveRevision) syncState.value = BackendSyncState(
            message = "Live connection is delayed. School data refresh will continue.")
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          if (sessionRevision.get() == liveRevision) syncState.value = BackendSyncState(
            message = "Live connection is unavailable. School data refresh will continue.")
        }
        awaitCancellation()
      } finally {
        withContext(NonCancellable) { runCatching { withTimeout(5_000) { client.realtime.removeChannel(channel) } } }
      }
    }
  }
  private var activeSession=""
  private fun boundary(id: String, sectionId: String?=null, studentId: String?=null) = buildJsonObject {
    put("id",id);put("school_id",user.value.schoolId);put("session_id",activeSession)
    sectionId?.let { put("section_id",it) };studentId?.let { put("student_id",it) }
  }
  private fun section(grade: String, division: String): String {
    val classId=table("classes").firstOrNull { it.grade==grade }?.id
    return table("sections").firstOrNull { it.class_id==classId && it.division==division }?.id
      ?: error("No accessible class section matches this selection.")
  }
  private inline fun <reified T:Any> payload(value:T): JsonElement = Json.parseToJsonElement(moshi.adapter(T::class.java).toJson(value))
  private suspend fun <T> confirmedChange(persist: suspend () -> T, reload: suspend () -> Unit): T =
    confirmInSession({sessionRevision.get()},{authenticated},persist,reload)
  private suspend fun write(table: String, body: JsonObject) {
    requireSession();val revision=sessionRevision.get()
    syncState.value=BackendSyncState(true,"Saving to school database…")
    try {
      confirmedChange({client.from(table).upsert(body)},{refresh(table)})
      syncState.value=BackendSyncState(message="Saved to school database")
    } catch(e:Exception) {
      if(e is CancellationException) throw e
      if(sessionRevision.get()!=revision) throw IllegalStateException("Account changed. Check the original account before retrying.")
      syncState.value=BackendSyncState(message="Save was not confirmed. Check connection and access before retrying.",failed=true)
      throw IllegalStateException(syncState.value.message)
    }
  }
  private suspend inline fun <reified T:Any> save(table:String,id:String,value:T,sectionId:String?=null) {
    write(table,JsonObject(boundary(id,sectionId)+("payload" to payload(value))))
  }
  override fun isProductionMode()=false
  override fun getCurrentUserFlow():Flow<UserProfile> = user
  override suspend fun setCurrentUser(user:UserProfile):Unit=error("Cloud identities can only be established by Supabase Auth.")
  override suspend fun switchRole(role:UserRole):Unit=error("Cloud roles are assigned by the school operator.")
  override suspend fun login(email:String,role:UserRole,name:String):Unit=error("Use your Supabase email and password.")
  override suspend fun logout() = lifecycleLock.withLock {
    sessionRevision.incrementAndGet()
    discardPendingMfa()
    discardSecurityEnrollment()
    securityPendingFactor = null
    if (authenticated) PushRegistrar.unregister()
    liveJob?.cancelAndJoin();liveJob=null;authenticated=false;rows.value=emptyMap();presentationStudent.value="";user.value=signedOutUser();activeSession=""
    syncState.value=BackendSyncState();capabilities.value=SchoolBackendCapabilities()
    runCatching { client.realtime.removeAllChannels() }
    runCatching { withTimeout(5000) { client.auth.signOut(io.github.jan.supabase.auth.SignOutScope.LOCAL) } }
    // Always erase the in-memory credential even if the network logout fails.
    runCatching { client.auth.clearSession() }
    Unit
  }
  override fun getStudentsFlow():Flow<List<Student>> = rows.map { all ->
    val fees=all["fee_records"].orEmpty().map { decode<FeeRecord>(it) }
    all["students"].orEmpty().map { row ->
      val student=decode<Student>(row)
      summarizeSupabaseStudent(student,fees,all["attendance"].orEmpty()).copy(attendancePercent=attendanceFromSnapshot(student,all).percentage)
    }
  }
  override fun getTeachersFlow():Flow<List<Teacher>> = rows.map { all ->
    all["teachers"].orEmpty().map { row -> decode<Teacher>(row).copy(assignedClasses=authoritativeTeacherClasses(row.profile_id.orEmpty(),all)) }
  }
  override suspend fun addStudent(student:Student) { enrollStudent(student,0L) }
  suspend fun enrollStudent(student:Student,feeAmount:Long) {
    requireSession()
    require(user.value.role in setOf(UserRole.PRINCIPAL,UserRole.ADMIN)) { "Only the principal or school administrator can enroll students." }
    require(feeAmount in 0L..1000000000L) { "Invalid fee amount." }
    val revision=sessionRevision.get()
    syncState.value=BackendSyncState(true,"Saving enrollment to Supabase…")
    try {
      confirmedChange({ client.postgrest.rpc("enroll_student",buildJsonObject {
        put("p_id",student.id);put("p_section",section(student.classGrade,student.division))
        put("p_payload",payload(student));put("p_fee_amount",feeAmount)
      }) }, { listOf("students","fee_records","notifications","audit_logs").forEach { refresh(it) } })
      syncState.value=BackendSyncState(message="Student enrolled in school database. School inbox updated.")
    } catch(e:Exception) {
      if(e is CancellationException) throw e
      if(sessionRevision.get()!=revision) throw IllegalStateException("Account changed. Check the original account before retrying.")
      syncState.value=BackendSyncState(message="Enrollment was not confirmed. Check the student directory before retrying. Contact your school administrator if the record is missing.",failed=true)
      throw IllegalStateException(syncState.value.message)
    }
  }
  override suspend fun updateStudent(student:Student):Unit=error("Student identity changes are operator-managed in this demo.")
  override suspend fun deleteStudent(studentId:String):Unit=error("Student deletion is disabled in this demo.")
  override suspend fun addTeacher(teacher:Teacher):Unit=error("Teacher provisioning is operator-managed in this demo.")
  override suspend fun updateTeacher(teacher:Teacher):Unit=error("Teacher identity changes are operator-managed in this demo.")
  override fun getFeeRecordsFlow()=models<FeeRecord>("fee_records")
  override suspend fun processFeePayment(studentId:String,amountPaid:Long,paymentMethod:String,feeHead:String,razorpayPaymentId:String?,razorpayOrderId:String?,razorpaySignature:String?):FeePaymentTransaction = error("Payments are disabled. Demo fees are read-only.")
  override fun getClassAttendanceFlow():Flow<Map<String,ClassAttendanceRecord>> = rows.map { all ->
    all["attendance"].orEmpty().groupBy { "${it.section_id}_${it.attendance_date}_${it.session_slot}" }.mapValues { (_,records) ->
      val st=records.map { record ->
        val student=all["students"].orEmpty().firstOrNull { it.id==record.student_id }?.let { decode<Student>(it) }
        StudentAttendance(record.student_id!!,student?.name.orEmpty(),student?.rollNumber ?: 0,
          AttendanceStatus.valueOf(record.status),record.payload["remark"]?.jsonPrimitive?.content.orEmpty(),record.version)
      }
      val first=records.first();val student=all["students"].orEmpty().firstOrNull { it.id==first.student_id }?.let { decode<Student>(it) }
      ClassAttendanceRecord(first.id,student?.classGrade.orEmpty(),student?.division.orEmpty(),date=first.attendance_date,sessionSlot=first.session_slot,totalStudents=st.size,
        presentCount=st.count { it.status==AttendanceStatus.PRESENT },absentCount=st.count { it.status==AttendanceStatus.ABSENT },lateCount=st.count { it.status==AttendanceStatus.LATE },
        excusedCount=st.count { it.status==AttendanceStatus.EXCUSED },leaveCount=st.count { it.status==AttendanceStatus.LEAVE },markedBy="School faculty",studentList=st,schoolId=first.school_id,sessionId=first.session_id)
    }
  }
  override suspend fun saveClassAttendance(classGrade:String,division:String,date:String,markedBy:String,studentList:List<StudentAttendance>) {
    saveRollCall(classGrade,division,date,studentList,"Morning Roll Call")
  }
  suspend fun saveRollCall(classGrade:String,division:String,date:String,studentList:List<StudentAttendance>,slot:String) {
    requireSession();val sec=section(classGrade,division)
    check(capabilities.value.loaded&&capabilities.value.attendance){"School attendance backend update required. Your register was not submitted."}
    require(studentList.isNotEmpty()) { "Select a populated class before saving attendance." }
    val day=parseSchoolDate(date)?:error("Attendance date is invalid.")
    val batch=buildJsonArray { studentList.forEach { st -> add(buildJsonObject {
      put("student_id",st.studentId);put("status",st.status.name);put("remark",st.remark);put("expected_version",st.revision)
    }) } }
    syncState.value=BackendSyncState(true,"Saving attendance…")
    val revision=sessionRevision.get()
    try { confirmedChange({client.postgrest.rpc("save_roll_call",buildJsonObject{
      put("p_section",sec);put("p_date",day.toString());put("p_slot",slot);put("p_entries",batch)
    })},{refresh("attendance")});syncState.value=BackendSyncState(message="Attendance saved") }
    catch(e:Exception) { if(e is CancellationException) throw e;if(sessionRevision.get()!=revision) throw IllegalStateException("Account changed. Check the original account before retrying.");syncState.value=BackendSyncState(message="Attendance was not saved. Check access and network.",failed=true);throw IllegalStateException(syncState.value.message) }
  }
  fun selectStudentForPresentation(id: String) {
    requireSession()
    check(user.value.role==UserRole.PARENT && table("students").any {it.id==id}) {"Student is not available to this account."}
    presentationStudent.value=id
  }
  override fun getAssignmentsFlow():Flow<List<HomeworkAssignment>> = combine(rows,presentationStudent,user) {all,selected,actor ->
    val child=if(actor.role==UserRole.PARENT && all["students"].orEmpty().any {it.id==selected}) selected else actor.associatedStudentId
    all["assignments"].orEmpty().map { row -> assignmentForStudent(decode<HomeworkAssignment>(row).copy(publicationState=row.publication_state,revision=row.version,closesAt=row.closes_at.orEmpty()),all["assignment_submissions"].orEmpty(),child) }
  }
  override suspend fun createAssignment(assignment:HomeworkAssignment) {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.assignments){"School assignment backend update required. Refresh after setup."}
    val due=listOf(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE,java.time.format.DateTimeFormatter.ofPattern("dd MMM uuuu",java.util.Locale.US))
      .firstNotNullOfOrNull{runCatching{java.time.LocalDate.parse(assignment.dueDate,it)}.getOrNull()}
      ?:error("Use a valid due date, for example 28 Oct 2026.")
    confirmedChange({client.postgrest.rpc("write_assignment",buildJsonObject{
      put("p_id",assignment.id);put("p_section",section(assignment.classGrade,assignment.division));put("p_payload",payload(assignment))
      put("p_due_date",due.toString());put("p_publish",assignment.publicationState=="PUBLISHED");put("p_expected_version",assignment.revision)
    })},{listOf("assignments","notifications").forEach{refresh(it)}})
  }
  override suspend fun toggleAssignmentCompletion(assignmentId:String) {
    error("Open the assignment and submit a file or note. Cloud submissions cannot be changed by a completion toggle.")
  }
  private fun submission(row:SupabaseRow,all:Map<String,List<SupabaseRow>> = rows.value)=AssignmentSubmission(
    row.id,row.assignment_id,row.student_id.orEmpty(),all["students"].orEmpty().firstOrNull{it.id==row.student_id}?.payload?.get("name")?.jsonPrimitive?.content.orEmpty(),
    row.attachment_ref,row.attachment_name,row.note,row.feedback,row.review_status,row.version,row.submitted_at.orEmpty(),row.reviewed_at.orEmpty(),row.school_id,row.session_id)
  override fun getAssignmentSubmissionsFlow():Flow<List<AssignmentSubmission>> = rows.map{all->
    all["assignment_submissions"].orEmpty().filter{it.completed&&it.version>0}.map{submission(it,all)}
  }
  override suspend fun submitAssignment(assignmentId:String,attachmentRef:String,note:String,expectedVersion:Int):AssignmentSubmission {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.submissions){"School submission backend update required. Your draft is retained."}
    check(user.value.role==UserRole.STUDENT){"Only the linked student can submit work."}
    require(note.length<=8000 && (note.isNotBlank() || attachmentRef.isNotBlank()) && expectedVersion>=0)
    val saved=confirmedChange({client.postgrest.rpc("submit_assignment",buildJsonObject{
      put("p_assignment",assignmentId);put("p_attachment",attachmentRef);put("p_note",note);put("p_expected_version",expectedVersion)
    }).decodeAs<SupabaseRow>()},{listOf("assignment_submissions","notifications").forEach{refresh(it)}})
    return submission(saved)
  }
  override suspend fun reviewSubmission(id:String,feedback:String,expectedVersion:Int):AssignmentSubmission {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.submissions){"School submission backend update required."}
    check(user.value.role in setOf(UserRole.TEACHER,UserRole.PRINCIPAL,UserRole.ADMIN)){"Staff review access required."}
    require(feedback.trim().length in 1..4000 && expectedVersion>=0)
    val saved=confirmedChange({client.postgrest.rpc("review_submission",buildJsonObject{
      put("p_submission",id);put("p_feedback",feedback);put("p_expected_version",expectedVersion)
    }).decodeAs<SupabaseRow>()},{listOf("assignment_submissions","notifications").forEach{refresh(it)}})
    return submission(saved)
  }
  override fun getStudyMaterialsFlow()=models<StudyMaterial>("study_materials")
  override suspend fun uploadStudyMaterial(material:StudyMaterial) {
    val sections=table("sections").filter { sec -> table("classes").any { it.id==sec.class_id && it.grade==material.classGrade } }
    check(sections.size==1) { "Choose an unambiguous class before sharing material." }
    save("study_materials",material.id,material,sections.single().id)
  }
  override fun getReportCardsFlow():Flow<List<ReportCard>> = rows.map { all ->
    all["marks"].orEmpty().groupBy { Triple(it.school_id,it.session_id,it.student_id to it.term) }.mapNotNull { (_,scores) ->
      val first=scores.first();val s=all["students"].orEmpty().firstOrNull { it.id==first.student_id }?.let { decode<Student>(it) } ?: return@mapNotNull null
      if(first.school_id!=s.schoolId || first.session_id!=s.sessionId)return@mapNotNull null
      val attendance=attendanceFromSnapshot(s,all,first.term)
      ReportCard("${s.id}_${first.term}",s.id,s.name,s.classGrade,s.division,s.rollNumber,first.term,first.session_id,
        scores.map { SubjectScore(it.subject,it.maximum,it.obtained,SubjectScore.calculateCbseGrade(it.obtained,it.maximum),"",it.payload["checkedPaperUrl"]?.jsonPrimitive?.content.orEmpty(),it.payload["answerKeyUrl"]?.jsonPrimitive?.content.orEmpty(),it.version,it.review_state) },
        attendance.percentage,0,0,"","",s.schoolId,first.session_id,scores.all { it.published },
        attendance.scope,attendance.start,attendance.end)
    }
  }
  override suspend fun saveStudentMarks(studentId:String,term:String,subjectName:String,obtainedMarks:Int,maxMarks:Int) {
    error("Reload the marks editor before saving. Blind cloud mark updates are disabled.")
  }
  override suspend fun saveDraftMarks(studentId:String,term:String,subject:String,obtained:Int,maximum:Int,expectedVersion:Int):Int {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.marks){"School marks backend update required. Your draft is retained."}
    return confirmedChange({ client.postgrest.rpc("save_draft_mark", buildJsonObject {
      put("p_student",studentId); put("p_term",term.trim()); put("p_subject",subject.trim())
      put("p_obtained",obtained); put("p_maximum",maximum);put("p_expected_version",expectedVersion)
    }).decodeAs<SupabaseRow>() }, { refresh("marks") }).version
  }
  override suspend fun submitMarksForReview(studentId:String,term:String,subject:String,expectedVersion:Int):Int {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.marks){"School marks backend update required."}
    return confirmedChange({client.postgrest.rpc("submit_mark_review",buildJsonObject{
      put("p_student",studentId);put("p_term",term);put("p_subject",subject);put("p_expected_version",expectedVersion)
    }).decodeAs<SupabaseRow>()},{listOf("marks","notifications").forEach{refresh(it)}}).version
  }
  override suspend fun saveCheckedPaper(studentId:String,term:String,subjectName:String,checkedPaperUrl:String) {
    updateMarkAttachments(table("marks").filter { it.student_id==studentId && it.term==term && it.subject==subjectName },"checkedPaperUrl",checkedPaperUrl)
  }
  override suspend fun saveAnswerKey(classGrade:String,term:String,subjectName:String,answerKeyUrl:String) {
    val ids=table("students").filter { it.payload["classGrade"]?.jsonPrimitive?.content==classGrade }.map { it.id }
    updateMarkAttachments(table("marks").filter { it.student_id in ids && it.term==term && it.subject==subjectName },"answerKeyUrl",answerKeyUrl)
  }
  private suspend fun updateMarkAttachments(marks:List<SupabaseRow>,key:String,url:String) {
    check(marks.isNotEmpty()) { "Save marks before attaching documents." }
    marks.forEach { m -> confirmedChange({client.postgrest.rpc("attach_mark_document",buildJsonObject{
      put("p_id",m.id);put("p_field",key);put("p_ref",url);put("p_expected_version",m.version)
    })},{refresh("marks")}) }
  }
  override suspend fun publishReportCard(studentId:String,term:String,published:Boolean) {
    requireSession()
    check(user.value.role in setOf(UserRole.PRINCIPAL,UserRole.ADMIN)) { "Result publication requires school approval." }
    check(published){"Published result corrections require an authorized, reasoned review workflow. It is not configured."}
    val current=table("marks").filter{it.student_id==studentId&&it.term==term}
    if(current.isNotEmpty()&&current.all{it.published}) {
      confirmedChange({client.postgrest.rpc("set_result_publication",buildJsonObject{
        put("p_student",studentId);put("p_term",term);put("p_published",true)
      })},{refresh("marks")})
      return
    }
    check(capabilities.value.result_batches){"School result-batch backend update required. No results were published."}
    val (scope,observed)=observedResultBatch(studentId,term,table("result_publication_scopes"),table("marks"))
    confirmedChange({client.postgrest.rpc("publish_result_batch",buildJsonObject{
      put("p_scope",scope.id);put("p_expected_scope_version",scope.version);put("p_expected_marks",observed)
    })},{listOf("marks","notifications","result_publication_scopes").forEach{refresh(it)}})
  }
  override fun getExamSchedulesFlow()=models<ExamSchedule>("exams")
  override fun getTimetableFlow()=models<TimetableSlot>("timetables")
  override fun getEventsFlow()=models<SchoolEvent>("events")
  override fun getNoticesFlow():Flow<List<SchoolNotice>> = rows.map{all->all["notices"].orEmpty().map{decode<SchoolNotice>(it).copy(revision=it.version)}}
  override suspend fun publishNotice(notice:SchoolNotice) {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.targeted_notices){"School notice backend update required. Your notice was not submitted."}
    val target=if(notice.targetAudience=="Class")section(notice.targetClass.substringBeforeLast('-'),notice.targetClass.substringAfterLast('-'))else null
    confirmedChange({client.postgrest.rpc("write_notice",buildJsonObject{
      put("p_id",notice.id);put("p_payload",payload(notice));put("p_audience",notice.targetAudience)
      put("p_section",target?.let{JsonPrimitive(it)}?:JsonNull);put("p_expected_version",notice.revision)
    })},{listOf("notices","notifications").forEach{refresh(it)}})
  }
  override fun getNotificationsFlow():Flow<List<ErpNotification>> = rows.map { all ->
    all["notifications"].orEmpty().sortedByDescending { it.created_at }.map { n ->
      ErpNotification(n.id,n.title,n.message,runCatching { NotificationCategory.valueOf(n.category) }.getOrDefault(NotificationCategory.SYSTEM),n.created_at,n.is_read,actionableId=n.actionable_id,schoolId=n.school_id)
    }
  }
  override suspend fun addNotification(title:String,message:String,category:NotificationCategory,targetRole:UserRole?):Unit = error("The database creates notifications from saved school events.")
  override suspend fun markNotificationAsRead(id:String) {
    requireSession()
    val revision = sessionRevision.get()
    check(table("notifications").any { it.id==id }) { "This update is no longer available on your account." }
    client.from("notifications").update(buildJsonObject { put("is_read",true) }) { filter { eq("id",id) } }
    refresh("notifications")
    check(sessionRevision.get()==revision && table("notifications").any { it.id==id && it.is_read }) {
      "Read status could not be confirmed. Refresh the inbox and retry."
    }
  }
  override suspend fun markAllNotificationsAsRead() {
    requireSession()
    val revision = sessionRevision.get(); val recipient = user.value.id
    client.from("notifications").update(buildJsonObject { put("is_read",true) }) { filter { eq("recipient_id",recipient) } }
    refresh("notifications")
    check(sessionRevision.get()==revision && table("notifications").all { it.is_read }) { "Inbox read state was not confirmed." }
  }
  override fun getLeaveRequestsFlow()=models<LeaveRequest>("leave_requests")
  override suspend fun requestLeave(id:String,type:String,start:String,end:String,reason:String) {
    requireSession()
    check(capabilities.value.loaded&&capabilities.value.leaves){"School leave backend update required. Your request was not submitted."}
    val first=parseSchoolDate(start)?:error("Enter a valid start date.")
    val last=parseSchoolDate(end)?:error("Enter a valid end date.")
    confirmedChange({client.postgrest.rpc("request_leave",buildJsonObject{
      put("p_id",id);put("p_type",type);put("p_start",first.toString());put("p_end",last.toString());put("p_reason",reason)
    })},{listOf("leave_requests","notifications").forEach{refresh(it)}})
  }
  override suspend fun applyLeave(applicantName:String,applicantRole:UserRole,applicantId:String,classOrDept:String,leaveType:String,startDate:String,endDate:String,daysCount:Int,reason:String) {
    error("Use the confirmed leave form so retries retain the original request reference.")
  }
  override suspend fun updateLeaveStatus(leaveId:String,status:LeaveStatus,approverRemark:String) {
    requireSession()
    confirmedChange({client.postgrest.rpc("decide_leave",buildJsonObject { put("p_id",leaveId);put("p_status",status.name);put("p_remark",approverRemark) })},{refresh("leave_requests")})
  }
  override fun getTransportRoutesFlow()=models<TransportRoute>("transport_routes")
  override fun getLibraryBooksFlow()=models<LibraryBook>("library_books")
  override suspend fun issueBook(bookId:String):Unit=error("Library circulation is not enabled in the Supabase demo yet.")
  override suspend fun returnBook(bookId:String):Unit=error("Library circulation is not enabled in the Supabase demo yet.")
  override fun getInventoryFlow()=models<InventoryAsset>("inventory")
  fun auditFlow():Flow<List<AuditLogEntry>> = rows.map { all -> all["audit_logs"].orEmpty().sortedByDescending { it.created_at }.map { AuditLogEntry(it.id,"School account","",it.action,"${it.table_name}: ${it.action}",it.created_at,it.record_id) } }
  fun gradebookFlow():Flow<List<GradebookEntry>> = rows.map { all ->
    all["marks"].orEmpty().mapNotNull { mark ->
      val student=all["students"].orEmpty().firstOrNull { it.id==mark.student_id }?.let { decode<Student>(it) } ?: return@mapNotNull null
      GradebookEntry(mark.id,student.id,student.name,student.fullClass,mark.term,mark.subject,mark.obtained,mark.maximum,
        SubjectScore.calculateCbseGrade(mark.obtained,mark.maximum),0.0,date="",instructorName="School faculty")
    }
  }
  fun sessionId():String { requireSession();return activeSession }
  private fun signedOutUser()=UserProfile("","","",UserRole.STUDENT,"","","",schoolId="")
}
