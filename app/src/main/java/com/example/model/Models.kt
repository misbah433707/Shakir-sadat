package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val raw: String, val pashtoLabel: String) {
  EMPLOYEE("employee", "کارکوونکی"),
  MANAGER("manager", "د پروژې مدیر"),
  ADMIN("admin", "د شرکت مسؤل");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.raw == raw } ?: EMPLOYEE
  }
}

enum class ProjectStatus(val raw: String, val pashtoLabel: String) {
  ACTIVE("active", "فعاله"),
  PAUSED("paused", "ځنډول شوې"),
  COMPLETED("completed", "بشپړه شوې");

  companion object {
    fun fromRaw(raw: String?): ProjectStatus =
      entries.firstOrNull { it.raw == raw } ?: ACTIVE
  }
}

enum class ExpenseCategory(val raw: String, val pashtoLabel: String) {
  MATERIALS("materials", "ساختماني مواد"),
  LABOR("labor", "د کارګرو مزدوري"),
  TRANSPORT("transport", "ترانسپورت او باروړنه"),
  EQUIPMENT("equipment", "ماشینري او وسایل"),
  FOOD("food", "خوراک او اعاشه"),
  OTHER("other", "نور مصارف");

  companion object {
    fun fromRaw(raw: String?): ExpenseCategory =
      entries.firstOrNull { it.raw == raw } ?: OTHER
  }
}

enum class ExpenseStatus(val raw: String, val pashtoLabel: String) {
  PENDING("pending", "د تایید په تمه"),
  APPROVED("approved", "تایید شوی"),
  REJECTED("rejected", "رد شوی");

  companion object {
    fun fromRaw(raw: String?): ExpenseStatus =
      entries.firstOrNull { it.raw == raw } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val jobTitle: String = "",
  val department: String = "",
  val role: String = UserRole.EMPLOYEE.raw,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrivateContact(
  val userId: String = "",
  val email: String = "",
  val phone: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Project(
  @DocumentId val id: String = "",
  val name: String = "",
  val location: String = "",
  val budgetAfn: Double = 0.0,
  val managerId: String = "",
  val managerName: String = "",
  val joinCode: String = "",
  val status: String = ProjectStatus.ACTIVE.raw,
  val memberUids: List<String> = emptyList(),
  val description: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProjectMember(
  @DocumentId val id: String = "",
  val userId: String = "",
  val projectId: String = "",
  val projectManagerId: String = "",
  val fullName: String = "",
  val jobTitle: String = "",
  val role: String = UserRole.EMPLOYEE.raw,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Expense(
  @DocumentId val id: String = "",
  val projectId: String = "",
  val projectName: String = "",
  val employeeId: String = "",
  val employeeName: String = "",
  val managerId: String = "",
  val title: String = "",
  val category: String = ExpenseCategory.MATERIALS.raw,
  val amountAfn: Double = 0.0,
  val expenseDate: String = "",
  val notes: String = "",
  val receiptPhotoBase64: String = "",
  val status: String = ExpenseStatus.PENDING.raw,
  val reviewerId: String = "",
  val reviewerName: String = "",
  val reviewComment: String = "",
  @ServerTimestamp val reviewedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ProjectFinanceSummary(
  val project: Project,
  val approvedTotalAfn: Double,
  val pendingTotalAfn: Double,
  val rejectedTotalAfn: Double,
  val expenseCount: Int,
  val pendingCount: Int,
) {
  val remainingBudgetAfn: Double
    get() = (project.budgetAfn - approvedTotalAfn).coerceAtLeast(0.0)

  val budgetUsageRatio: Float
    get() = if (project.budgetAfn > 0.0) {
      (approvedTotalAfn / project.budgetAfn).toFloat().coerceIn(0f, 1f)
    } else 0f
}
