package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.ExpenseStatus
import com.example.model.Project
import com.example.ui.components.Base64ReceiptThumbnail
import com.example.ui.components.ExpenseStatusBadge
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.formatAfn

@Composable
fun ExpensesScreen(
  currentUserId: String,
  isBootstrappedAdmin: Boolean,
  projects: List<Project>,
  expenses: List<Expense>,
  isBusy: Boolean,
  onOpenAddExpense: () -> Unit,
  onReviewExpense: (expenseId: String, approve: Boolean, comment: String) -> Unit,
  onDeletePendingExpense: (expenseId: String) -> Unit,
) {
  var selectedStatus by remember { mutableStateOf<ExpenseStatus?>(null) }
  var selectedProjectId by remember { mutableStateOf<String?>(null) }
  var previewExpense by remember { mutableStateOf<Expense?>(null) }
  var reviewTarget by remember { mutableStateOf<Pair<Expense, Boolean>?>(null) }
  var reviewComment by remember { mutableStateOf("") }

  val filteredExpenses = remember(expenses, selectedStatus, selectedProjectId) {
    expenses.filter { exp ->
      val statusMatch = selectedStatus == null || exp.status == selectedStatus!!.raw
      val projectMatch = selectedProjectId == null || exp.projectId == selectedProjectId
      statusMatch && projectMatch
    }
  }

  if (previewExpense != null) {
    ReceiptPreviewDialog(
      title = previewExpense!!.title,
      amountLabel = "${formatAfn(previewExpense!!.amountAfn)} • ${previewExpense!!.employeeName}",
      base64 = previewExpense!!.receiptPhotoBase64,
      onDismiss = { previewExpense = null },
    )
  }

  if (reviewTarget != null) {
    val (exp, approve) = reviewTarget!!
    AlertDialog(
      onDismissRequest = { reviewTarget = null },
      title = {
        Text(
          text = if (approve) "د مصرف تایید" else "د مصرف رد کول",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "${exp.title} (${formatAfn(exp.amountAfn)}) - ${exp.employeeName}",
            style = MaterialTheme.typography.bodyMedium,
          )
          OutlinedTextField(
            value = reviewComment,
            onValueChange = { reviewComment = it },
            label = { Text(if (approve) "یادښت (اختیاري)" else "د رد دلیل ولیکئ") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onReviewExpense(exp.id, approve, reviewComment)
            reviewComment = ""
            reviewTarget = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = if (approve) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
          ),
        ) {
          Text(if (approve) "تاییدول" else "ردول")
        }
      },
      dismissButton = {
        TextButton(onClick = { reviewTarget = null }) {
          Text("لغوه")
        }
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
      // Status Filter Row
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = selectedStatus == null,
            onClick = { selectedStatus = null },
            label = { Text("ټول (${expenses.size})") },
          )
        }
        items(ExpenseStatus.entries) { status ->
          val count = expenses.count { it.status == status.raw }
          FilterChip(
            selected = selectedStatus == status,
            onClick = { selectedStatus = if (selectedStatus == status) null else status },
            label = { Text("${status.pashtoLabel} ($count)") },
          )
        }
      }

      if (projects.size > 1) {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = selectedProjectId == null,
              onClick = { selectedProjectId = null },
              label = { Text("ټولې پروژې") },
            )
          }
          items(projects, key = { it.id }) { proj ->
            FilterChip(
              selected = selectedProjectId == proj.id,
              onClick = { selectedProjectId = if (selectedProjectId == proj.id) null else proj.id },
              label = { Text(proj.name) },
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
      }

      if (filteredExpenses.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_empty_receipts),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .width(240.dp)
                .height(160.dp)
                .clip(MaterialTheme.shapes.medium),
            )
            Text(
              text = "په دې برخه کې کوم مصرف نشته",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "د + تڼۍ په کېکاږلو سره خپل ورځنی مصرف او د بېل عکس ثبت کړئ.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(filteredExpenses, key = { it.id }) { expense ->
            val canReview = expense.status == ExpenseStatus.PENDING.raw &&
              (isBootstrappedAdmin || expense.managerId == currentUserId)
            val canDelete = (isBootstrappedAdmin ||
              (expense.employeeId == currentUserId && expense.status == ExpenseStatus.PENDING.raw))

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = MaterialTheme.shapes.large,
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                      text = expense.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${expense.projectName} • ${ExpenseCategory.fromRaw(expense.category).pashtoLabel}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Medium,
                    )
                    Text(
                      text = "کارکوونکی: ${expense.employeeName} • نېټه: ${expense.expenseDate}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = formatAfn(expense.amountAfn),
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.secondary,
                      fontWeight = FontWeight.Bold,
                    )
                    ExpenseStatusBadge(expense.status)
                  }
                }

                if (expense.notes.isNotBlank()) {
                  Text(
                    text = expense.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                if (expense.receiptPhotoBase64.isNotBlank()) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Base64ReceiptThumbnail(
                      base64 = expense.receiptPhotoBase64,
                      contentDescription = "د بېل عکس کتل",
                      modifier = Modifier.size(72.dp),
                      onClick = { previewExpense = expense },
                    )
                    OutlinedButton(
                      onClick = { previewExpense = expense },
                      modifier = Modifier.height(40.dp),
                    ) {
                      Icon(Icons.Filled.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("د بېل عکس لوی لیدل", style = MaterialTheme.typography.labelLarge)
                    }
                  }
                }

                if (expense.reviewerName.isNotBlank() || expense.reviewComment.isNotBlank()) {
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = buildString {
                        if (expense.reviewerName.isNotBlank()) append("کتونکی: ${expense.reviewerName}")
                        if (expense.reviewComment.isNotBlank()) {
                          if (isNotEmpty()) append(" — ")
                          append(expense.reviewComment)
                        }
                      },
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(10.dp),
                    )
                  }
                }

                if (canReview || canDelete) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (canReview) {
                      Button(
                        onClick = {
                          reviewComment = ""
                          reviewTarget = expense to true
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                          .weight(1f)
                          .height(48.dp)
                          .testTag("approve_expense_${expense.id}"),
                        colors = ButtonDefaults.buttonColors(
                          containerColor = MaterialTheme.colorScheme.tertiary,
                          contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                      ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تایید")
                      }
                      OutlinedButton(
                        onClick = {
                          reviewComment = ""
                          reviewTarget = expense to false
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                          .weight(1f)
                          .height(48.dp)
                          .testTag("reject_expense_${expense.id}"),
                        colors = ButtonDefaults.outlinedButtonColors(
                          contentColor = MaterialTheme.colorScheme.error,
                        ),
                      ) {
                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ردول")
                      }
                    }
                    if (canDelete) {
                      IconButton(
                        onClick = { onDeletePendingExpense(expense.id) },
                        enabled = !isBusy,
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "حذفول",
                          tint = MaterialTheme.colorScheme.error,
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
    }

    if (projects.isNotEmpty()) {
      FloatingActionButton(
        onClick = onOpenAddExpense,
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("fab_add_expense"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "نوی ورځنی مصرف")
      }
    }
  }
}
