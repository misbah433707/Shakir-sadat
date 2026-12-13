package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.ExpenseStatus
import com.example.model.Project
import com.example.model.ProjectMember
import com.example.model.ProjectStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class ConstructionRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("مهرباني وکړئ لومړی د خپل ګوګل حساب سره ننوځئ.")

  fun isBootstrappedAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
  }

  fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
    val activeUid = requireUserId()
    check(activeUid == uid) { "User session changed" }
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeAllCompanyUsers(): Flow<List<UserProfile>> = flow {
    val uid = requireUserId()
    val path = "users"
    emitAll(
      db.collection("users")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.fullName }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveOrUpdateCurrentUserProfile(
    fullName: String,
    jobTitle: String,
    department: String,
    phone: String,
    existingProfile: UserProfile?,
  ): Result<Unit> {
    var docPath = "users/unknown"
    return try {
      val uid = requireUserId()
      val cleanName = fullName.trim().take(80)
      val cleanJob = jobTitle.trim().take(80)
      val cleanDept = department.trim().take(60)
      val cleanPhone = phone.trim().take(30)
      require(cleanName.isNotEmpty()) { "بشپړ نوم اړین دی" }
      require(cleanJob.isNotEmpty()) { "دنده یا مسلک اړین دی" }

      val userRef = db.collection("users").document(uid)
      docPath = userRef.path
      if (existingProfile == null) {
        val defaultRole = if (isBootstrappedAdmin()) UserRole.ADMIN.raw else UserRole.EMPLOYEE.raw
        val payload = buildMap<String, Any> {
          put("userId", uid)
          put("fullName", cleanName)
          put("jobTitle", cleanJob)
          if (cleanDept.isNotEmpty()) put("department", cleanDept)
          put("role", defaultRole)
          put("active", true)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        userRef.set(payload).await()
      } else {
        val updates = buildMap<String, Any> {
          put("fullName", cleanName)
          put("jobTitle", cleanJob)
          if (cleanDept.isNotEmpty()) put("department", cleanDept)
          put("updatedAt", FieldValue.serverTimestamp())
        }
        userRef.update(updates).await()
      }

      val contactRef = userRef.collection("private").document("contact")
      val email = auth.currentUser?.email?.trim()?.take(120).orEmpty()
      val contactPayload = buildMap<String, Any> {
        put("userId", uid)
        if (email.isNotEmpty()) put("email", email)
        if (cleanPhone.isNotEmpty()) put("phone", cleanPhone)
        put("updatedAt", FieldValue.serverTimestamp())
      }
      contactRef.set(contactPayload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateUserProfile(
    targetUserId: String,
    role: UserRole,
    active: Boolean,
    jobTitle: String,
  ): Result<Unit> {
    val docPath = "users/$targetUserId"
    return try {
      requireUserId()
      require(targetUserId.isNotBlank())
      val cleanJob = jobTitle.trim().take(80)
      require(cleanJob.isNotEmpty()) { "دنده تشه نشي پاتې کېدای" }
      db.collection("users").document(targetUserId).update(
        mapOf(
          "role" to role.raw,
          "active" to active,
          "jobTitle" to cleanJob,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun observeProjects(uid: String, isCompanyAdmin: Boolean): Flow<List<Project>> = flow {
    val activeUid = requireUserId()
    check(activeUid == uid)
    val path = "projects"
    val query = if (isCompanyAdmin) {
      db.collection("projects")
    } else {
      db.collection("projects").whereArrayContains("memberUids", uid)
    }
    emitAll(
      query.snapshots()
        .map { snapshot ->
          snapshot.toObjects(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeProjectMembers(
    projectId: String,
    uid: String,
    isCompanyAdmin: Boolean,
    isProjectManager: Boolean,
  ): Flow<List<ProjectMember>> = flow {
    val activeUid = requireUserId()
    check(activeUid == uid)
    val path = "projects/$projectId/members"
    val colRef = db.collection("projects").document(projectId).collection("members")
    val query = when {
      isCompanyAdmin -> colRef
      isProjectManager -> colRef.whereEqualTo("projectManagerId", uid)
      else -> colRef.whereEqualTo("userId", uid)
    }
    emitAll(
      query.snapshots()
        .map { snapshot ->
          snapshot.toObjects(ProjectMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.fullName }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createProject(
    name: String,
    location: String,
    budgetAfn: Double,
    description: String,
    managerProfile: UserProfile,
  ): Result<String> {
    var docPath = "projects"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(100)
      val cleanLocation = location.trim().take(100)
      val cleanDesc = description.trim().take(300)
      require(cleanName.length >= 2) { "د پروژې نوم باید لږ تر لږه ۲ توري وي" }
      require(cleanLocation.isNotEmpty()) { "د پروژې ځای اړین دی" }
      require(budgetAfn > 0.0 && budgetAfn <= 1_000_000_000.0) { "بودجه باید له صفر زیاته وي" }

      val projectRef = db.collection("projects").document()
      docPath = projectRef.path
      val joinCode = generateJoinCode()

      val projectPayload = buildMap<String, Any> {
        put("name", cleanName)
        put("location", cleanLocation)
        put("budgetAfn", budgetAfn)
        put("managerId", uid)
        put("managerName", managerProfile.fullName.take(80))
        put("joinCode", joinCode)
        put("status", ProjectStatus.ACTIVE.raw)
        put("memberUids", listOf(uid))
        if (cleanDesc.isNotEmpty()) put("description", cleanDesc)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      projectRef.set(projectPayload).await()

      val inviteRef = db.collection("project_invites").document(joinCode)
      docPath = inviteRef.path
      inviteRef.set(
        mapOf(
          "projectId" to projectRef.id,
          "projectName" to cleanName,
          "managerId" to uid,
          "managerName" to managerProfile.fullName.take(80),
          "active" to true,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      val memberRef = projectRef.collection("members").document(uid)
      docPath = memberRef.path
      memberRef.set(
        mapOf(
          "userId" to uid,
          "projectId" to projectRef.id,
          "projectManagerId" to uid,
          "fullName" to managerProfile.fullName.take(80),
          "jobTitle" to managerProfile.jobTitle.take(80),
          "role" to UserRole.MANAGER.raw,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      Result.success(joinCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateProject(
    project: Project,
    name: String,
    location: String,
    budgetAfn: Double,
    status: ProjectStatus,
    description: String,
  ): Result<Unit> {
    val docPath = "projects/${project.id}"
    return try {
      requireUserId()
      require(project.id.isNotBlank())
      val cleanName = name.trim().take(100)
      val cleanLocation = location.trim().take(100)
      val cleanDesc = description.trim().take(300)
      require(cleanName.length >= 2) { "د پروژې نوم باید لږ تر لږه ۲ توري وي" }
      require(cleanLocation.isNotEmpty()) { "د پروژې ځای اړین دی" }
      require(budgetAfn > 0.0 && budgetAfn <= 1_000_000_000.0) { "بودجه سمه نه ده" }

      val updates = buildMap<String, Any> {
        put("name", cleanName)
        put("location", cleanLocation)
        put("budgetAfn", budgetAfn)
        put("status", status.raw)
        if (cleanDesc.isNotEmpty()) put("description", cleanDesc)
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("projects").document(project.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun assignEmployeeToProject(
    project: Project,
    employee: UserProfile,
  ): Result<Unit> {
    val docPath = "projects/${project.id}"
    return try {
      requireUserId()
      require(project.id.isNotBlank() && employee.userId.isNotBlank())
      if (!project.memberUids.contains(employee.userId)) {
        val updatedMembers = (project.memberUids + employee.userId).distinct()
        db.collection("projects").document(project.id).update(
          mapOf(
            "memberUids" to updatedMembers,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      val memberRef = db.collection("projects").document(project.id)
        .collection("members").document(employee.userId)
      val roleValue = if (employee.userId == project.managerId) UserRole.MANAGER.raw else UserRole.EMPLOYEE.raw
      if (memberRef.get().await().exists()) {
        memberRef.update(
          mapOf(
            "fullName" to employee.fullName.take(80),
            "jobTitle" to employee.jobTitle.take(80),
            "role" to roleValue,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        memberRef.set(
          mapOf(
            "userId" to employee.userId,
            "projectId" to project.id,
            "projectManagerId" to project.managerId,
            "fullName" to employee.fullName.take(80),
            "jobTitle" to employee.jobTitle.take(80),
            "role" to roleValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun joinProjectByCode(rawCode: String, profile: UserProfile): Result<String> {
    val code = rawCode.trim().uppercase()
    var docPath = "project_invites/$code"
    return try {
      val uid = requireUserId()
      require(code.matches(Regex("^[A-Za-z0-9_\\-]{4,16}$"))) {
        "د پروژې کوډ باید سم او له ۴ تر ۱۶ تورو وي"
      }
      val inviteSnap = db.collection("project_invites").document(code).get().await()
      if (!inviteSnap.exists()) {
        return Result.failure(IllegalArgumentException("دا کوډ سم نه دی یا پروژه نه ده موندل شوې"))
      }
      val active = inviteSnap.getBoolean("active") ?: false
      val projectId = inviteSnap.getString("projectId").orEmpty()
      val projectName = inviteSnap.getString("projectName").orEmpty()
      val managerId = inviteSnap.getString("managerId").orEmpty()
      if (!active || projectId.isBlank()) {
        return Result.failure(IllegalStateException("د دې پروژې د ګډون کوډ فعاله نه دی"))
      }

      val projRef = db.collection("projects").document(projectId)
      docPath = projRef.path
      val projSnap = projRef.get().await()
      val project = projSnap.toObject(Project::class.java)
        ?: return Result.failure(IllegalStateException("پروژه ونه موندل شوه"))

      if (!project.memberUids.contains(uid)) {
        projRef.update(
          mapOf(
            "memberUids" to (project.memberUids + uid),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      val memberRef = projRef.collection("members").document(uid)
      docPath = memberRef.path
      if (memberRef.get().await().exists()) {
        memberRef.update(
          mapOf(
            "fullName" to profile.fullName.take(80),
            "jobTitle" to profile.jobTitle.take(80),
            "role" to UserRole.EMPLOYEE.raw,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        memberRef.set(
          mapOf(
            "userId" to uid,
            "projectId" to projectId,
            "projectManagerId" to managerId,
            "fullName" to profile.fullName.take(80),
            "jobTitle" to profile.jobTitle.take(80),
            "role" to UserRole.EMPLOYEE.raw,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      Result.success(projectName)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeRelevantExpenses(uid: String, isCompanyAdmin: Boolean): Flow<List<Expense>> = flow {
    val activeUid = requireUserId()
    check(activeUid == uid)
    if (isCompanyAdmin) {
      emitAll(
        db.collection("expenses")
          .snapshots()
          .map { snapshot ->
            snapshot.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
          }
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, "expenses")
            }
            throw error
          }
      )
    } else {
      val asEmployeeFlow = db.collection("expenses")
        .whereEqualTo("employeeId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
      val asManagerFlow = db.collection("expenses")
        .whereEqualTo("managerId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

      emitAll(
        combine(asEmployeeFlow, asManagerFlow) { empList, mgrList ->
          (empList + mgrList)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }.catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, "expenses")
          }
          throw error
        }
      )
    }
  }

  suspend fun submitExpense(
    project: Project,
    employeeProfile: UserProfile,
    title: String,
    category: ExpenseCategory,
    amountAfn: Double,
    expenseDate: String,
    notes: String,
    receiptPhotoBase64: String,
  ): Result<Unit> {
    var docPath = "expenses"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(140)
      val cleanNotes = notes.trim().take(500)
      require(project.id.isNotBlank()) { "مهرباني وکړئ پروژه وټاکئ" }
      require(cleanTitle.length >= 2) { "د مصرف سرلیک یا تفصیل ولیکئ" }
      require(amountAfn > 0.0 && amountAfn <= 100_000_000.0) { "مبلغ باید له صفر زیات وي" }
      require(expenseDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "د نېټې بڼه باید YYYY-MM-DD وي" }
      require(receiptPhotoBase64.length <= 700_000) { "د بېل عکس ډېر لوی دی" }

      val docRef = db.collection("expenses").document()
      docPath = docRef.path
      val payload = buildMap<String, Any> {
        put("projectId", project.id)
        put("projectName", project.name.take(100))
        put("employeeId", uid)
        put("employeeName", employeeProfile.fullName.take(80))
        put("managerId", project.managerId)
        put("title", cleanTitle)
        put("category", category.raw)
        put("amountAfn", amountAfn)
        put("expenseDate", expenseDate)
        if (cleanNotes.isNotEmpty()) put("notes", cleanNotes)
        if (receiptPhotoBase64.isNotEmpty()) put("receiptPhotoBase64", receiptPhotoBase64)
        put("status", ExpenseStatus.PENDING.raw)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun reviewExpense(
    expenseId: String,
    approve: Boolean,
    reviewerName: String,
    comment: String,
  ): Result<Unit> {
    val docPath = "expenses/$expenseId"
    return try {
      val uid = requireUserId()
      require(expenseId.isNotBlank())
      val newStatus = if (approve) ExpenseStatus.APPROVED.raw else ExpenseStatus.REJECTED.raw
      val cleanComment = comment.trim().take(300)
      val updates = buildMap<String, Any> {
        put("status", newStatus)
        put("reviewerId", uid)
        put("reviewerName", reviewerName.trim().ifEmpty { "د پروژې مدیر" }.take(80))
        if (cleanComment.isNotEmpty()) put("reviewComment", cleanComment)
        put("reviewedAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
      }
      db.collection("expenses").document(expenseId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePendingExpense(expenseId: String): Result<Unit> {
    val docPath = "expenses/$expenseId"
    return try {
      requireUserId()
      require(expenseId.isNotBlank())
      db.collection("expenses").document(expenseId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private fun generateJoinCode(): String {
    val digits = Random.nextInt(1000, 9999)
    val suffix = ('A'..'Z').random()
    return "SS$digits$suffix"
  }

  companion object {
    const val ADMIN_EMAIL = "misbahullahsadat2@gmail.com"
  }
}
