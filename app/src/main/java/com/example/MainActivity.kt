package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.signOut
import com.example.data.ConstructionRepository
import com.example.model.UiState
import com.example.ui.screens.AddExpenseDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateProjectDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.JoinProjectDialog
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.TeamFinanceScreen
import com.example.ui.theme.ShakirSadatTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_EXPENSES = "expenses"
const val ROUTE_PROJECTS = "projects"
const val ROUTE_FINANCE_TEAM = "finance_team"

private data class NavDestination(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      ShakirSadatTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          AppRoot()
        }
      }
    }
  }
}

@Composable
fun AppRoot() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    key(user.uid) {
      AuthenticatedAppShell(currentUserId = user.uid)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedAppShell(currentUserId: String) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val viewModel: MainViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        MainViewModel(ConstructionRepository(db), currentUserId)
      }
    },
  )

  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
  val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
  val companyUsersState by viewModel.companyUsersState.collectAsStateWithLifecycle()
  val summaries by viewModel.projectSummaries.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedbackMessage) {
    val msg = feedbackMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearFeedback()
  }

  var showEditProfile by remember { mutableStateOf(false) }

  when (val pState = profileState) {
    is UiState.Loading -> {
      Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator()
            Text("د شرکت معلومات بارېږي...", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }
    }

    is UiState.Error -> {
      Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Text(pState.message, color = MaterialTheme.colorScheme.error)
        }
      }
    }

    is UiState.Success -> {
      val profile = pState.data
      if (profile == null || showEditProfile) {
        ProfileSetupScreen(
          isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
          existingProfile = profile,
          isBusy = isBusy,
          feedbackMessage = feedbackMessage,
          onSaveProfile = { fullName, jobTitle, department, phone ->
            viewModel.saveProfile(
              fullName = fullName,
              jobTitle = jobTitle,
              department = department,
              phone = phone,
              existingProfile = profile,
              onSuccess = { showEditProfile = false },
            )
          },
          onSignOut = {
            signOut(credentialManager, scope)
          },
        )
      } else {
        val projects = (projectsState as? UiState.Success)?.data.orEmpty()
        val expenses = (expensesState as? UiState.Success)?.data.orEmpty()
        val companyUsers = (companyUsersState as? UiState.Success)?.data.orEmpty()

        var showAddExpenseDialog by remember { mutableStateOf(false) }
        var showCreateProjectDialog by remember { mutableStateOf(false) }
        var showJoinProjectDialog by remember { mutableStateOf(false) }
        var localToast by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(localToast) {
          val t = localToast ?: return@LaunchedEffect
          snackbarHostState.showSnackbar(t)
          localToast = null
        }

        if (showAddExpenseDialog) {
          AddExpenseDialog(
            projects = projects,
            isBusy = isBusy,
            onDismiss = { showAddExpenseDialog = false },
            onSubmit = { project, title, category, amountAfn, date, notes, photoBase64 ->
              viewModel.submitExpense(
                project = project,
                employeeProfile = profile,
                title = title,
                category = category,
                amountAfn = amountAfn,
                expenseDate = date,
                notes = notes,
                receiptPhotoBase64 = photoBase64,
                onSuccess = { showAddExpenseDialog = false },
              )
            },
          )
        }

        if (showCreateProjectDialog) {
          CreateProjectDialog(
            isBusy = isBusy,
            onDismiss = { showCreateProjectDialog = false },
            onCreate = { name, location, budget, description ->
              viewModel.createProject(
                name = name,
                location = location,
                budgetAfn = budget,
                description = description,
                managerProfile = profile,
                onSuccess = { showCreateProjectDialog = false },
              )
            },
          )
        }

        if (showJoinProjectDialog) {
          JoinProjectDialog(
            isBusy = isBusy,
            onDismiss = { showJoinProjectDialog = false },
            onJoin = { code ->
              viewModel.joinProjectByCode(
                code = code,
                profile = profile,
                onSuccess = { showJoinProjectDialog = false },
              )
            },
          )
        }

        val destinations = remember {
          listOf(
            NavDestination(ROUTE_DASHBOARD, "عمومي", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
            NavDestination(ROUTE_EXPENSES, "مصارف", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
            NavDestination(ROUTE_PROJECTS, "پروژې", Icons.Filled.Apartment, Icons.Outlined.Apartment),
            NavDestination(ROUTE_FINANCE_TEAM, "مالي او ټیم", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
          )
        }

        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

        fun navigateTab(route: String) {
          navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
          }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val useNavRail = maxWidth >= 600.dp

          Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
              CenterAlignedTopAppBar(
                title = {
                  Text(
                    text = "شاکر سادات ساختماني شرکت",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                  containerColor = MaterialTheme.colorScheme.background,
                ),
              )
            },
            bottomBar = {
              if (!useNavRail) {
                NavigationBar {
                  destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                      selected = selected,
                      onClick = { navigateTab(dest.route) },
                      icon = {
                        Icon(
                          imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                          contentDescription = dest.label,
                        )
                      },
                      label = { Text(dest.label) },
                    )
                  }
                }
              }
            },
          ) { innerPadding ->
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            ) {
              if (useNavRail) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                  destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationRailItem(
                      selected = selected,
                      onClick = { navigateTab(dest.route) },
                      icon = {
                        Icon(
                          imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                          contentDescription = dest.label,
                        )
                      },
                      label = { Text(dest.label) },
                    )
                  }
                }
              }

              NavHost(
                navController = navController,
                startDestination = ROUTE_DASHBOARD,
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                composable(ROUTE_DASHBOARD) {
                  DashboardScreen(
                    profile = profile,
                    isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
                    projects = projects,
                    summaries = summaries,
                    expenses = expenses,
                    onOpenAddExpense = { showAddExpenseDialog = true },
                    onOpenCreateProject = { showCreateProjectDialog = true },
                    onOpenJoinProject = { showJoinProjectDialog = true },
                    onNavigateToExpenses = { navigateTab(ROUTE_EXPENSES) },
                    onNavigateToProjects = { navigateTab(ROUTE_PROJECTS) },
                    onQuickApprove = { exp ->
                      viewModel.reviewExpense(
                        expenseId = exp.id,
                        approve = true,
                        reviewerName = profile.fullName,
                        comment = "تایید شوی",
                      )
                    },
                  )
                }

                composable(ROUTE_EXPENSES) {
                  ExpensesScreen(
                    currentUserId = currentUserId,
                    isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
                    projects = projects,
                    expenses = expenses,
                    isBusy = isBusy,
                    onOpenAddExpense = { showAddExpenseDialog = true },
                    onReviewExpense = { expenseId, approve, comment ->
                      viewModel.reviewExpense(
                        expenseId = expenseId,
                        approve = approve,
                        reviewerName = profile.fullName,
                        comment = comment,
                      )
                    },
                    onDeletePendingExpense = { expenseId ->
                      viewModel.deletePendingExpense(expenseId)
                    },
                  )
                }

                composable(ROUTE_PROJECTS) {
                  ProjectsScreen(
                    currentUserId = currentUserId,
                    isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
                    summaries = summaries,
                    companyUsers = companyUsers,
                    isBusy = isBusy,
                    observeMembers = { proj -> viewModel.observeProjectMembers(proj) },
                    onOpenCreateProject = { showCreateProjectDialog = true },
                    onOpenJoinProject = { showJoinProjectDialog = true },
                    onUpdateProject = { proj, name, location, budget, status, desc ->
                      viewModel.updateProject(proj, name, location, budget, status, desc)
                    },
                    onAssignEmployee = { proj, emp ->
                      viewModel.assignEmployeeToProject(proj, emp)
                    },
                    onShowToast = { msg -> localToast = msg },
                  )
                }

                composable(ROUTE_FINANCE_TEAM) {
                  TeamFinanceScreen(
                    profile = profile,
                    isBootstrappedAdmin = viewModel.isBootstrappedAdmin,
                    companyUsers = companyUsers,
                    expenses = expenses,
                    summaries = summaries,
                    isBusy = isBusy,
                    onEditMyProfile = { showEditProfile = true },
                    onAdminUpdateUser = { uid, role, active, jobTitle ->
                      viewModel.adminUpdateUser(uid, role, active, jobTitle)
                    },
                    onSignOut = { signOut(credentialManager, scope) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
