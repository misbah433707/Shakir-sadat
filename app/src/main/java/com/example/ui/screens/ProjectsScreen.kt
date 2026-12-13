package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Project
import com.example.model.ProjectFinanceSummary
import com.example.model.ProjectMember
import com.example.model.ProjectStatus
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.ProjectStatusBadge
import com.example.ui.components.formatAfn
import kotlinx.coroutines.flow.Flow

@Composable
fun ProjectsScreen(
  currentUserId: String,
  isBootstrappedAdmin: Boolean,
  summaries: List<ProjectFinanceSummary>,
  companyUsers: List<UserProfile>,
  isBusy: Boolean,
  observeMembers: (Project) -> Flow<List<ProjectMember>>,
  onOpenCreateProject: () -> Unit,
  onOpenJoinProject: () -> Unit,
  onUpdateProject: (Project, String, String, Double, ProjectStatus, String) -> Unit,
  onAssignEmployee: (Project, UserProfile) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val clipboardManager = LocalClipboardManager.current
  var selectedProject by remember { mutableStateOf<Project?>(null) }
  var editingProject by remember { mutableStateOf<Project?>(null) }
  var assignTargetProject by remember { mutableStateOf<Project?>(null) }

  if (selectedProject != null) {
    val proj = selectedProject!!
    val members by observeMembers(proj).collectAsStateWithLifecycle(initialValue = emptyList())
    val canManage = isBootstrappedAdmin || proj.managerId == currentUserId

    AlertDialog(
      onDismissRequest = { selectedProject = null },
      title = {
        Text(proj.name, fontWeight = FontWeight.Bold)
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("ځای: ${proj.location}", style = MaterialTheme.typography.bodySmall)
          Text("د پروژې مدیر: ${proj.managerName}", style = MaterialTheme.typography.bodySmall)
          Text("د ګډون کوډ: ${proj.joinCode}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
          if (proj.description.isNotBlank()) {
            Text(proj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          HorizontalDivider()
          Text(
            text = "د پروژې کارکوونکي (${proj.memberUids.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          if (members.isEmpty()) {
            Text(
              text = "د ټیم لیست بارېږي...",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            members.forEach { member ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("${member.fullName} (${member.jobTitle})", style = MaterialTheme.typography.bodySmall)
                Text(
                  text = UserRole.fromRaw(member.role).pashtoLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
          if (canManage && isBootstrappedAdmin && companyUsers.isNotEmpty()) {
            OutlinedButton(
              onClick = {
                assignTargetProject = proj
                selectedProject = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("کارکوونکی پروژې ته زیاتول")
            }
          }
        }
      },
      confirmButton = {
        if (canManage && proj.status != ProjectStatus.COMPLETED.raw) {
          Button(onClick = {
            editingProject = proj
            selectedProject = null
          }) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("سمون")
          }
        } else {
          TextButton(onClick = { selectedProject = null }) {
            Text("بندول")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { selectedProject = null }) {
          Text("بندول")
        }
      },
    )
  }

  if (editingProject != null) {
    EditProjectDialog(
      project = editingProject!!,
      isBusy = isBusy,
      onDismiss = { editingProject = null },
      onSave = { name, location, budget, status, desc ->
        onUpdateProject(editingProject!!, name, location, budget, status, desc)
        editingProject = null
      },
    )
  }

  if (assignTargetProject != null) {
    val proj = assignTargetProject!!
    val unassigned = companyUsers.filter { !proj.memberUids.contains(it.userId) && it.active }
    AlertDialog(
      onDismissRequest = { assignTargetProject = null },
      title = { Text("کارکوونکی زیاتول - ${proj.name}") },
      text = {
        if (unassigned.isEmpty()) {
          Text("ټول فعال کارکوونکي لا دمخه په دې پروژه کې شامل دي.")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            unassigned.forEach { emp ->
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    onAssignEmployee(proj, emp)
                    assignTargetProject = null
                  },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.small,
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(emp.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(emp.jobTitle, style = MaterialTheme.typography.bodySmall)
                  }
                  Icon(Icons.Filled.PersonAdd, contentDescription = "زیاتول", tint = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { assignTargetProject = null }) { Text("بندول") }
      },
    )
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp)
        .align(Alignment.TopCenter),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onOpenJoinProject,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("projects_join_code_button"),
        ) {
          Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("د کوډ سره ګډون")
        }
        Button(
          onClick = onOpenCreateProject,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("projects_create_button"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("نوې پروژه")
        }
      }

      if (summaries.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "تاسو تر اوسه په کومه پروژه کې شامل نه یاست. نوې پروژه جوړه کړئ یا د پروژې کوډ ولیکئ.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(summaries, key = { it.project.id }) { summary ->
            val proj = summary.project
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { selectedProject = proj },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = MaterialTheme.shapes.large,
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = proj.name,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = "${proj.location} • مدیر: ${proj.managerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  ProjectStatusBadge(proj.status)
                }

                LinearProgressIndicator(
                  progress = { summary.budgetUsageRatio },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                  color = MaterialTheme.colorScheme.secondary,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column {
                    Text("تایید شوی مصرف", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatAfn(summary.approvedTotalAfn), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  }
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("پاتې بودجه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatAfn(summary.remainingBudgetAfn), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text("ټوله بودجه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatAfn(proj.budgetAfn), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  }
                }

                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                  shape = MaterialTheme.shapes.small,
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "د ګډون کوډ: ${proj.joinCode}  •  غړي: ${proj.memberUids.size}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                      onClick = {
                        clipboardManager.setText(AnnotatedString(proj.joinCode))
                        onShowToast("د پروژې کوډ (${proj.joinCode}) کاپي شو")
                      },
                      modifier = Modifier.size(36.dp),
                    ) {
                      Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = "کوډ کاپي کول",
                        modifier = Modifier.size(18.dp),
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

    FloatingActionButton(
      onClick = onOpenCreateProject,
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp),
    ) {
      Icon(Icons.Filled.Add, contentDescription = "نوې پروژه")
    }
  }
}

@Composable
fun CreateProjectDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onCreate: (name: String, location: String, budgetAfn: Double, description: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var location by remember { mutableStateOf("") }
  var budgetText by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("نوې ساختماني پروژه", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it; errorMsg = null },
          label = { Text("د پروژې نوم") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_name_input"),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it; errorMsg = null },
          label = { Text("ځای / ولایت") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_location_input"),
        )
        OutlinedTextField(
          value = budgetText,
          onValueChange = { budgetText = it; errorMsg = null },
          label = { Text("بودجه (افغانی)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("project_budget_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("تفصیل (اختیاري)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val budget = budgetText.trim().toDoubleOrNull()
          when {
            name.trim().length < 2 -> errorMsg = "د پروژې نوم باید لږ تر لږه ۲ توري وي"
            location.trim().isEmpty() -> errorMsg = "د پروژې ځای ولیکئ"
            budget == null || budget <= 0.0 -> errorMsg = "سمه بودجه ولیکئ"
            else -> onCreate(name, location, budget, description)
          }
        },
        enabled = !isBusy,
        modifier = Modifier.testTag("submit_create_project_button"),
      ) {
        Text("جوړول")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("لغوه") }
    },
  )
}

@Composable
fun JoinProjectDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onJoin: (code: String) -> Unit,
) {
  var code by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("پروژې سره یوځای کېدل", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "هغه کوډ ولیکئ چې د پروژې مدیر درته درکړی دی (مثلاً SS4821A).",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it.uppercase(); errorMsg = null },
          label = { Text("د پروژې کوډ") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("join_code_input"),
        )
        if (errorMsg != null) {
          Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (code.trim().length < 4) {
            errorMsg = "سم کوډ ولیکئ"
          } else {
            onJoin(code)
          }
        },
        enabled = !isBusy,
        modifier = Modifier.testTag("submit_join_code_button"),
      ) {
        Text("ګډون کول")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("لغوه") }
    },
  )
}

@Composable
private fun EditProjectDialog(
  project: Project,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (String, String, Double, ProjectStatus, String) -> Unit,
) {
  var name by remember(project) { mutableStateOf(project.name) }
  var location by remember(project) { mutableStateOf(project.location) }
  var budgetText by remember(project) { mutableStateOf(project.budgetAfn.toLong().toString()) }
  var status by remember(project) { mutableStateOf(ProjectStatus.fromRaw(project.status)) }
  var description by remember(project) { mutableStateOf(project.description) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("د پروژې سمون") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("د پروژې نوم") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("ځای") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = budgetText,
          onValueChange = { budgetText = it },
          label = { Text("بودجه (افغانی)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ProjectStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.pashtoLabel, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("تفصیل") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val budget = budgetText.trim().toDoubleOrNull()
          if (name.trim().length < 2 || location.trim().isEmpty() || budget == null || budget <= 0.0) {
            errorMsg = "ټول اړین معلومات سم ولیکئ"
          } else {
            onSave(name, location, budget, status, description)
          }
        },
        enabled = !isBusy,
      ) {
        Text("خوندي کول")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("لغوه") }
    },
  )
}
