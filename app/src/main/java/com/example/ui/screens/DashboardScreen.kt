package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.ExpenseStatus
import com.example.model.Project
import com.example.model.ProjectFinanceSummary
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.Base64ReceiptThumbnail
import com.example.ui.components.ExpenseStatusBadge
import com.example.ui.components.MetricTile
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.formatAfn
import com.example.ui.components.todayIsoDate

@Composable
fun DashboardScreen(
  profile: UserProfile,
  isBootstrappedAdmin: Boolean,
  projects: List<Project>,
  summaries: List<ProjectFinanceSummary>,
  expenses: List<Expense>,
  onOpenAddExpense: () -> Unit,
  onOpenCreateProject: () -> Unit,
  onOpenJoinProject: () -> Unit,
  onNavigateToExpenses: () -> Unit,
  onNavigateToProjects: () -> Unit,
  onQuickApprove: (Expense) -> Unit,
) {
  val today = remember { todayIsoDate() }
  val approvedTotal = remember(expenses) {
    expenses.filter { it.status == ExpenseStatus.APPROVED.raw }.sumOf { it.amountAfn }
  }
  val pendingList = remember(expenses) {
    expenses.filter { it.status == ExpenseStatus.PENDING.raw }
  }
  val pendingTotal = remember(pendingList) { pendingList.sumOf { it.amountAfn } }
  val totalBudget = remember(projects) { projects.sumOf { it.budgetAfn } }
  val todayExpenses = remember(expenses, today) { expenses.filter { it.expenseDate == today } }

  val pendingForManager = remember(pendingList, profile, isBootstrappedAdmin) {
    pendingList.filter { isBootstrappedAdmin || it.managerId == profile.userId }
  }

  var previewExpense by remember { mutableStateOf<Expense?>(null) }

  if (previewExpense != null) {
    ReceiptPreviewDialog(
      title = previewExpense!!.title,
      amountLabel = formatAfn(previewExpense!!.amountAfn),
      base64 = previewExpense!!.receiptPhotoBase64,
      onDismiss = { previewExpense = null },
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
      // Welcome Hero Card
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(152.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_construction),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(Color(0xEB0F2638), Color(0x990F2638))
                  )
                )
            )
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.secondary,
                  shape = RoundedCornerShape(50),
                ) {
                  val roleLabel = if (isBootstrappedAdmin) {
                    UserRole.ADMIN.pashtoLabel
                  } else {
                    UserRole.fromRaw(profile.role).pashtoLabel
                  }
                  Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
                Text(
                  text = today,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color(0xFFE2E8F0),
                )
              }
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "سلام، ${profile.fullName}",
                  style = MaterialTheme.typography.headlineSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${profile.jobTitle} • شاکر سادات ساختماني شرکت",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color(0xFFDCE6F0),
                )
              }
            }
          }
        }
      }

      // KPI Grid
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            label = "تایید شوي مصارف",
            value = formatAfn(approvedTotal),
            subtitle = "نن: ${todayExpenses.size} حسابونه",
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "د تایید په تمه",
            value = formatAfn(pendingTotal),
            subtitle = "${pendingList.size} پاتې بېلونه",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        MetricTile(
          label = "د فعالو پروژو ټوله بودجه",
          value = formatAfn(totalBudget),
          subtitle = "${projects.size} پروژې • پاتې بودجه: ${formatAfn((totalBudget - approvedTotal).coerceAtLeast(0.0))}",
          containerColor = MaterialTheme.colorScheme.surface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Quick Actions
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onOpenAddExpense,
            enabled = projects.isNotEmpty(),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("dashboard_add_expense_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
          ) {
            Icon(Icons.Filled.AddCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("نوی ورځنی مصرف او بېل ثبتول", style = MaterialTheme.typography.titleSmall)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onOpenJoinProject,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("dashboard_join_project_button"),
            ) {
              Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("د پروژې کوډ", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = onOpenCreateProject,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("dashboard_create_project_button"),
            ) {
              Icon(Icons.Filled.Apartment, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("نوې پروژه", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }

      // Empty State if no projects
      if (projects.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_receipts),
                contentDescription = "د پروژو پیل",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(160.dp)
                  .clip(MaterialTheme.shapes.medium),
              )
              Text(
                text = "تر اوسه پروژه نشته",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "که کارکوونکی یاست، د خپل مدیر څخه د پروژې کوډ واخلئ او یوځای شئ. که د پروژې مدیر یاست، نوې پروژه جوړه کړئ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Manager Pending Approvals Queue
      if (pendingForManager.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Filled.HourglassTop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "ستاسو د تایید په تمه (${pendingForManager.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            TextButton(onClick = onNavigateToExpenses) {
              Text("ټول لیدل")
            }
          }
        }

        items(pendingForManager.take(3), key = { "mgr_${it.id}" }) { expense ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (expense.receiptPhotoBase64.isNotBlank()) {
                Base64ReceiptThumbnail(
                  base64 = expense.receiptPhotoBase64,
                  contentDescription = "د بېل عکس",
                  modifier = Modifier.size(56.dp),
                  onClick = { previewExpense = expense },
                )
              } else {
                Box(
                  modifier = Modifier
                    .size(56.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    Icons.Filled.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text = expense.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${expense.employeeName} • ${expense.projectName}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = formatAfn(expense.amountAfn),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.secondary,
                  fontWeight = FontWeight.Bold,
                )
              }
              Button(
                onClick = { onQuickApprove(expense) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.tertiary,
                  contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
              ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("تایید", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      // Project Budget Progress Preview
      if (summaries.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "د پروژو مالي وضعیت",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onNavigateToProjects) {
              Text("ټولې پروژې")
            }
          }
        }

        items(summaries.take(3), key = { "sum_${it.project.id}" }) { summary ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(onClick = onNavigateToProjects),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium,
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = summary.project.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${(summary.budgetUsageRatio * 100).toInt()}٪ مصرف",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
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
                Text(
                  text = "مصرف: ${formatAfn(summary.approvedTotalAfn)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "بودجه: ${formatAfn(summary.project.budgetAfn)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Recent Daily Expenses
      if (expenses.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "وروستي ورځني مصارف",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onNavigateToExpenses) {
              Text("بشپړ لیست")
            }
          }
        }

        items(expenses.take(5), key = { "rec_${it.id}" }) { expense ->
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
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = expense.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "${ExpenseCategory.fromRaw(expense.category).pashtoLabel} • ${expense.expenseDate} • ${expense.employeeName}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = formatAfn(expense.amountAfn),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                ExpenseStatusBadge(expense.status)
              }
            }
          }
        }
      }
    }
  }
}
