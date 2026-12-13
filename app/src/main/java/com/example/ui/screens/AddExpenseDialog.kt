package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.ImageCompression
import com.example.model.ExpenseCategory
import com.example.model.Project
import com.example.model.ProjectStatus
import com.example.ui.components.todayIsoDate
import com.example.ui.components.yesterdayIsoDate
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
  projects: List<Project>,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (
    project: Project,
    title: String,
    category: ExpenseCategory,
    amountAfn: Double,
    expenseDate: String,
    notes: String,
    receiptPhotoBase64: String,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val activeProjects = remember(projects) {
    projects.filter { it.status == ProjectStatus.ACTIVE.raw }.ifEmpty { projects }
  }

  var selectedProject by remember(activeProjects) { mutableStateOf(activeProjects.firstOrNull()) }
  var projectDropdownExpanded by remember { mutableStateOf(false) }
  var title by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(ExpenseCategory.MATERIALS) }
  var amountText by remember { mutableStateOf("") }
  var expenseDate by remember { mutableStateOf(todayIsoDate()) }
  var notes by remember { mutableStateOf("") }
  var receiptBase64 by remember { mutableStateOf("") }
  var isCompressing by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

  fun processSelectedImage(uri: Uri) {
    scope.launch {
      isCompressing = true
      errorMsg = null
      val result = ImageCompression.uriToCompressedBase64(context, uri)
      isCompressing = false
      result.fold(
        onSuccess = { encoded -> receiptBase64 = encoded },
        onFailure = { err -> errorMsg = err.localizedMessage ?: "د عکس پروسس ناکام شو" },
      )
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      processSelectedImage(uri)
    }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
  ) { success ->
    val uri = pendingCameraUri
    if (success && uri != null) {
      processSelectedImage(uri)
    }
  }

  fun launchCamera() {
    val uri = createTempReceiptUri(context)
    pendingCameraUri = uri
    cameraLauncher.launch(uri)
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      launchCamera()
    } else {
      errorMsg = "د کمرې اجازه ورنه کړل شوه. تاسو کولی شئ له ګالرۍ څخه عکس وټاکئ."
    }
  }

  val previewBitmap = remember(receiptBase64) {
    ImageCompression.decodeBase64ToBitmap(receiptBase64)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "نوی ورځنی مصرف",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "حسابي او د بېل عکس د مدیر تایید ته واستوئ",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "بندول")
          }
        }

        // Project Selector
        ExposedDropdownMenuBox(
          expanded = projectDropdownExpanded,
          onExpandedChange = { projectDropdownExpanded = !projectDropdownExpanded },
        ) {
          OutlinedTextField(
            value = selectedProject?.name ?: "پروژه وټاکئ",
            onValueChange = {},
            readOnly = true,
            label = { Text("پروژه") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = projectDropdownExpanded) },
            modifier = Modifier
              .menuAnchor(MenuAnchorType.PrimaryNotEditable)
              .fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = projectDropdownExpanded,
            onDismissRequest = { projectDropdownExpanded = false },
          ) {
            activeProjects.forEach { proj ->
              DropdownMenuItem(
                text = { Text("${proj.name} (${proj.location})") },
                onClick = {
                  selectedProject = proj
                  projectDropdownExpanded = false
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it; errorMsg = null },
          label = { Text("د مصرف سرلیک (مثلاً: ۲۵ بورۍ سمنټ)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_title_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "د مصرف کټګوري",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            ExpenseCategory.entries.forEach { item ->
              FilterChip(
                selected = category == item,
                onClick = { category = item },
                label = { Text(item.pashtoLabel, style = MaterialTheme.typography.labelMedium) },
              )
            }
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it; errorMsg = null },
          label = { Text("مبلغ (افغانی)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_amount_input"),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(
            value = expenseDate,
            onValueChange = { expenseDate = it; errorMsg = null },
            label = { Text("نېټه (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = expenseDate == todayIsoDate(),
              onClick = { expenseDate = todayIsoDate() },
              label = { Text("نن") },
            )
            FilterChip(
              selected = expenseDate == yesterdayIsoDate(),
              onClick = { expenseDate = yesterdayIsoDate() },
              label = { Text("پرون") },
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("اضافي تفصیل (اختیاري)") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )

        // Receipt Photo Section
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "د بېل یا رسید عکس",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                val hasPermission = ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                  launchCamera()
                } else {
                  cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
              },
              enabled = !isCompressing && !isBusy,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("capture_receipt_camera_button"),
            ) {
              Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("کمره", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              enabled = !isCompressing && !isBusy,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("pick_receipt_gallery_button"),
            ) {
              Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("ګالري", style = MaterialTheme.typography.labelLarge)
            }
          }

          if (isCompressing) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text("د بېل عکس چمتو کېږي...", style = MaterialTheme.typography.bodySmall)
            }
          } else if (previewBitmap != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(12.dp)),
            ) {
              Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "د بېل ټاکل شوی عکس",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(170.dp),
              )
              IconButton(
                onClick = { receiptBase64 = "" },
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(6.dp)
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(50)),
              ) {
                Icon(
                  imageVector = Icons.Filled.Delete,
                  contentDescription = "عکس لرې کول",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }

        if (errorMsg != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorMsg!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
          ) {
            Text("لغوه")
          }
          Button(
            onClick = {
              val proj = selectedProject
              val amount = amountText.trim().toDoubleOrNull()
              when {
                proj == null -> errorMsg = "مهرباني وکړئ پروژه وټاکئ"
                title.trim().length < 2 -> errorMsg = "د مصرف سرلیک باید لږ تر لږه ۲ توري وي"
                amount == null || amount <= 0.0 -> errorMsg = "سم مبلغ په افغانیو ولیکئ"
                !expenseDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")) ->
                  errorMsg = "نېټه باید YYYY-MM-DD وي"
                else -> onSubmit(proj, title, category, amount, expenseDate, notes, receiptBase64)
              }
            },
            enabled = !isBusy && !isCompressing,
            modifier = Modifier
              .weight(2f)
              .height(48.dp)
              .testTag("submit_expense_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
            } else {
              Text("ثبت او تایید ته لېږل")
            }
          }
        }
      }
    }
  }
}

private fun createTempReceiptUri(context: Context): Uri {
  val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
  val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
  return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
