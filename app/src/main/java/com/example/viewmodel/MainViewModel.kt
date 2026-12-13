package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ConstructionRepository
import com.example.data.unwrapFirestoreError
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.ExpenseStatus
import com.example.model.Project
import com.example.model.ProjectFinanceSummary
import com.example.model.ProjectMember
import com.example.model.ProjectStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
  private val repository: ConstructionRepository,
  val currentUserId: String,
) : ViewModel() {

  val isBootstrappedAdmin: Boolean = repository.isBootstrappedAdmin()

  val userProfileState: StateFlow<UiState<UserProfile?>> =
    repository.observeCurrentUserProfile(currentUserId)
      .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
      .catch { error ->
        val rootError = unwrapFirestoreError(error)
        Log.w(TAG, "Error observing user profile", rootError)
        emit(UiState.Error(rootError.message ?: "د کارونکي پروفایل لوستل ناکام شول"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val projectsState: StateFlow<UiState<List<Project>>> =
    repository.observeProjects(currentUserId, isBootstrappedAdmin)
      .map<List<Project>, UiState<List<Project>>> { UiState.Success(it) }
      .catch { error ->
        val rootError = unwrapFirestoreError(error)
        Log.w(TAG, "Error observing projects", rootError)
        emit(UiState.Error(rootError.message ?: "د پروژو لوستل ناکام شول"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val expensesState: StateFlow<UiState<List<Expense>>> =
    repository.observeRelevantExpenses(currentUserId, isBootstrappedAdmin)
      .map<List<Expense>, UiState<List<Expense>>> { UiState.Success(it) }
      .catch { error ->
        val rootError = unwrapFirestoreError(error)
        Log.w(TAG, "Error observing expenses", rootError)
        emit(UiState.Error(rootError.message ?: "د مصارفو لوستل ناکام شول"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val companyUsersState: StateFlow<UiState<List<UserProfile>>> =
    if (isBootstrappedAdmin) {
      repository.observeAllCompanyUsers()
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .catch { error ->
          val rootError = unwrapFirestoreError(error)
          Log.w(TAG, "Error observing company users", rootError)
          emit(UiState.Error(rootError.message ?: "د کارکوونکو لیست لوستل ناکام شول"))
        }
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Loading,
        )
    } else {
      flowOf<UiState<List<UserProfile>>>(UiState.Success(emptyList()))
        .stateIn(
          scope = viewModelScope,
          started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
          initialValue = UiState.Success(emptyList()),
        )
    }

  val projectSummaries: StateFlow<List<ProjectFinanceSummary>> =
    combine(projectsState, expensesState) { projState, expState ->
      val projects = (projState as? UiState.Success)?.data.orEmpty()
      val expenses = (expState as? UiState.Success)?.data.orEmpty()
      projects.map { project ->
        val projExpenses = expenses.filter { it.projectId == project.id }
        val approved = projExpenses
          .filter { it.status == ExpenseStatus.APPROVED.raw }
          .sumOf { it.amountAfn }
        val pendingList = projExpenses.filter { it.status == ExpenseStatus.PENDING.raw }
        val pending = pendingList.sumOf { it.amountAfn }
        val rejected = projExpenses
          .filter { it.status == ExpenseStatus.REJECTED.raw }
          .sumOf { it.amountAfn }
        ProjectFinanceSummary(
          project = project,
          approvedTotalAfn = approved,
          pendingTotalAfn = pending,
          rejectedTotalAfn = rejected,
          expenseCount = projExpenses.size,
          pendingCount = pendingList.size,
        )
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun observeProjectMembers(project: Project): kotlinx.coroutines.flow.Flow<List<ProjectMember>> =
    repository.observeProjectMembers(
      projectId = project.id,
      uid = currentUserId,
      isCompanyAdmin = isBootstrappedAdmin,
      isProjectManager = project.managerId == currentUserId,
    ).catch { error ->
      val rootError = unwrapFirestoreError(error)
      Log.w(TAG, "Error observing project members", rootError)
      emit(emptyList())
    }

  fun saveProfile(
    fullName: String,
    jobTitle: String,
    department: String,
    phone: String,
    existingProfile: UserProfile?,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = {
        repository.saveOrUpdateCurrentUserProfile(
          fullName = fullName,
          jobTitle = jobTitle,
          department = department,
          phone = phone,
          existingProfile = existingProfile,
        )
      },
      successMsg = "ستاسو پروفایل په بریالیتوب سره خوندي شو",
      onSuccess = { onSuccess() },
    )
  }

  fun createProject(
    name: String,
    location: String,
    budgetAfn: Double,
    description: String,
    managerProfile: UserProfile,
    onSuccess: (String) -> Unit = {},
  ) {
    runMutation(
      action = {
        repository.createProject(
          name = name,
          location = location,
          budgetAfn = budgetAfn,
          description = description,
          managerProfile = managerProfile,
        )
      },
      successMsg = null,
      onSuccess = { joinCode ->
        _feedbackMessage.value = "پروژه جوړه شوه! د کارکوونکو د ګډون کوډ: $joinCode"
        onSuccess(joinCode)
      },
    )
  }

  fun updateProject(
    project: Project,
    name: String,
    location: String,
    budgetAfn: Double,
    status: ProjectStatus,
    description: String,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = {
        repository.updateProject(project, name, location, budgetAfn, status, description)
      },
      successMsg = "د پروژې معلومات تازه شول",
      onSuccess = { onSuccess() },
    )
  }

  fun joinProjectByCode(
    code: String,
    profile: UserProfile,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = { repository.joinProjectByCode(code, profile) },
      successMsg = null,
      onSuccess = { projectName ->
        _feedbackMessage.value = "تاسو د \"$projectName\" پروژې سره یوځای شوئ"
        onSuccess()
      },
    )
  }

  fun assignEmployeeToProject(project: Project, employee: UserProfile) {
    runMutation(
      action = { repository.assignEmployeeToProject(project, employee) },
      successMsg = "${employee.fullName} پروژې ته زیات شو",
    )
  }

  fun adminUpdateUser(
    targetUserId: String,
    role: UserRole,
    active: Boolean,
    jobTitle: String,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = { repository.adminUpdateUserProfile(targetUserId, role, active, jobTitle) },
      successMsg = "د کارکوونکي دنده او صلاحیت تازه شول",
      onSuccess = { onSuccess() },
    )
  }

  fun submitExpense(
    project: Project,
    employeeProfile: UserProfile,
    title: String,
    category: ExpenseCategory,
    amountAfn: Double,
    expenseDate: String,
    notes: String,
    receiptPhotoBase64: String,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = {
        repository.submitExpense(
          project = project,
          employeeProfile = employeeProfile,
          title = title,
          category = category,
          amountAfn = amountAfn,
          expenseDate = expenseDate,
          notes = notes,
          receiptPhotoBase64 = receiptPhotoBase64,
        )
      },
      successMsg = "ورځنی مصرف ثبت شو او د پروژې مدیر تایید ته ولېږل شو",
      onSuccess = { onSuccess() },
    )
  }

  fun reviewExpense(
    expenseId: String,
    approve: Boolean,
    reviewerName: String,
    comment: String,
    onSuccess: () -> Unit = {},
  ) {
    runMutation(
      action = { repository.reviewExpense(expenseId, approve, reviewerName, comment) },
      successMsg = if (approve) "مصرف تایید شو" else "مصرف رد شو",
      onSuccess = { onSuccess() },
    )
  }

  fun deletePendingExpense(expenseId: String) {
    runMutation(
      action = { repository.deletePendingExpense(expenseId) },
      successMsg = "پاتې مصرف حذف شو",
    )
  }

  private fun <T> runMutation(
    action: suspend () -> Result<T>,
    successMsg: String?,
    onSuccess: (T) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        val result = action()
        result.fold(
          onSuccess = { value ->
            if (successMsg != null) {
              _feedbackMessage.value = successMsg
            }
            onSuccess(value)
          },
          onFailure = { error ->
            _feedbackMessage.value = error.localizedMessage ?: "عملیه ناکامه شوه"
          },
        )
      } catch (e: CancellationException) {
        throw e
      } finally {
        _isBusy.value = false
      }
    }
  }

  private companion object {
    const val TAG = "MainViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
