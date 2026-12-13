package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.ExpenseStatus
import com.example.model.ProjectFinanceSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.MetricTile
import com.example.ui.components.formatAfn

@Composable
fun TeamFinanceScreen(
  profile: UserProfile,
  isBootstrappedAdmin: Boolean,
  companyUsers: List<UserProfile>,
  expenses: List<Expense>,
  summaries: List<ProjectFinanceSummary>,
  isBusy: Boolean,
  onEditMyProfile: () -> Unit,
  onAdminUpdateUser: (targetUserId: String, role: UserRole, active: Boolean, jobTitle: String) -> Unit,
  onSignOut: () -> Unit,
) {
  val approvedExpenses = remember(expenses) {
    expenses.filter { it.status == ExpenseStatus.APPROVED.raw }
  }
  val totalApproved = remember(approvedExpenses) { approvedExpenses.sumOf { it.amountAfn } }
  val totalPending = remember(expenses) {
    expenses.filter { it.status == ExpenseStatus.PENDING.raw }.sumOf { it.amountAfn }
  }
  val totalRejected = remember(expenses) {
    expenses.filter { it.status == ExpenseStatus.REJECTED.raw }.sumOf { it.amountAfn }
  }

  val categoryBreakdown = remember(approvedExpenses, totalApproved) {
    ExpenseCategory.entries.map { cat ->
      val sum = approvedExpenses.filter { it.category == cat.raw }.sumOf { it.amountAfn }
      val ratio = if (totalApproved > 0.0) (sum / totalApproved).toFloat().coerceIn(0f, 1f) else 0f
      Triple(cat, sum, ratio)
    }.sortedByDescending { it.second }
  }

  var editingEmployee by remember { mutableStateOf<UserProfile?>(null) }

  if (editingEmployee != null) {
    val emp = editingEmployee!!
    var role by remember(emp) { mutableStateOf(UserRole.fromRaw(emp.role)) }
    var active by remember(emp) { mutableStateOf(emp.active) }
    var jobTitle by remember(emp) { mutableStateOf(emp.jobTitle) }

    AlertDialog(
      onDismissRequest = { editingEmployee = null },
      title = { Text("د کارکوونکي اداره - ${emp.fullName}", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = jobTitle,
            onValueChange = { jobTitle = it },
            label = { Text("دنده") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Text("صلاحیت:", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UserRole.entries.forEach { r ->
              FilterChip(
                selected = role == r,
                onClick = { role = r },
                label = { Text(r.pashtoLabel, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("حساب فعال دی", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = active, onCheckedChange = { active = it })
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (jobTitle.trim().isNotEmpty()) {
              onAdminUpdateUser(emp.userId, role, active, jobTitle)
              editingEmployee = null
            }
          },
          enabled = !isBusy,
        ) {
          Text("خوندي کول")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingEmployee = null }) { Text("لغوه") }
      },
    )
  }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Financial Summary Header
      item {
        Text(
          text = "مالي راپور او تحلیل",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            label = "تایید شوي مصارف",
            value = formatAfn(totalApproved),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "پاتې / رد شوي",
            value = formatAfn(totalPending),
            subtitle = "رد شوي: ${formatAfn(totalRejected)}",
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Category Breakdown
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "د تایید شویو مصارفو وېش (د کټګورۍ له مخې)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            categoryBreakdown.forEach { (cat, sum, ratio) ->
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(cat.pashtoLabel, style = MaterialTheme.typography.bodySmall)
                  Text(
                    text = "${formatAfn(sum)} (${(ratio * 100).toInt()}٪)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                LinearProgressIndicator(
                  progress = { ratio },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                  color = MaterialTheme.colorScheme.primary,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
              }
            }
          }
        }
      }

      // Project-wise Finance Table
      if (summaries.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = "د هرې پروژې مالي خلاصه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              summaries.forEachIndexed { index, sum ->
                if (index > 0) HorizontalDivider()
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(sum.project.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                      text = "${sum.expenseCount} حسابونه • ${sum.pendingCount} د تایید په تمه",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text(formatAfn(sum.approvedTotalAfn), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                      text = "پاتې: ${formatAfn(sum.remainingBudgetAfn)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.tertiary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Current User Profile Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text(profile.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    text = "${profile.jobTitle} • ${if (isBootstrappedAdmin) UserRole.ADMIN.pashtoLabel else UserRole.fromRaw(profile.role).pashtoLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              IconButton(onClick = onEditMyProfile) {
                Icon(Icons.Filled.Edit, contentDescription = "د پروفایل سمون")
              }
            }
            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sign_out_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("له حساب څخه وتل")
            }
          }
        }
      }

      // Admin Company Users Management
      if (isBootstrappedAdmin) {
        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text(
              text = "د شرکت کارکوونکي (${companyUsers.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        items(companyUsers, key = { it.userId }) { emp ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(emp.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                  text = "${emp.jobTitle} • ${UserRole.fromRaw(emp.role).pashtoLabel}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  color = if (emp.active) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = if (emp.active) "فعال" else "غیرفعال",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                IconButton(onClick = { editingEmployee = emp }) {
                  Icon(Icons.Filled.Edit, contentDescription = "سمون", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
    }
  }
}
