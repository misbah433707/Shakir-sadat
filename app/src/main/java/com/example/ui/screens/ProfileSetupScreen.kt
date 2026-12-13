package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
  isBootstrappedAdmin: Boolean,
  existingProfile: UserProfile?,
  isBusy: Boolean,
  feedbackMessage: String?,
  onSaveProfile: (fullName: String, jobTitle: String, department: String, phone: String) -> Unit,
  onSignOut: () -> Unit,
) {
  val authUser = Firebase.auth.currentUser
  var fullName by remember(existingProfile) {
    mutableStateOf(existingProfile?.fullName ?: authUser?.displayName.orEmpty())
  }
  var jobTitle by remember(existingProfile) {
    mutableStateOf(
      existingProfile?.jobTitle
        ?: if (isBootstrappedAdmin) "د شرکت مسؤل او مدیر" else "ساحوي کارکوونکی"
    )
  }
  var department by remember(existingProfile) {
    mutableStateOf(existingProfile?.department.orEmpty())
  }
  var phone by remember { mutableStateOf("") }
  var validationError by remember { mutableStateOf<String?>(null) }

  val suggestedTitles = listOf(
    "ساحوي انجنیر",
    "ساختماني کارکوونکی",
    "د پروژې مدیر",
    "مالي مسؤل",
    "د موادو مسؤل",
  )

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp)
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = "شاکر سادات ساختماني شرکت",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = if (existingProfile == null) "د کارکوونکي حساب بشپړ کړئ" else "د پروفایل سمون",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "ستاسو نوم او دنده به د ورځنیو مصارفو په بېلونو او د پروژې په راپورونو کې ښکاري.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isBootstrappedAdmin) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
              )
              Text(
                text = "دا حساب د شاکر سادات شرکت اصلي مدیر (Admin) په توګه پېژندل شوی دی.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            OutlinedTextField(
              value = fullName,
              onValueChange = { fullName = it; validationError = null },
              label = { Text("بشپړ نوم") },
              leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_name_input"),
            )

            OutlinedTextField(
              value = jobTitle,
              onValueChange = { jobTitle = it; validationError = null },
              label = { Text("دنده یا مسلک") },
              leadingIcon = { Icon(Icons.Filled.Engineering, contentDescription = null) },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_job_input"),
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              suggestedTitles.forEach { title ->
                FilterChip(
                  selected = jobTitle == title,
                  onClick = { jobTitle = title },
                  label = { Text(title, style = MaterialTheme.typography.labelMedium) },
                )
              }
            }

            OutlinedTextField(
              value = department,
              onValueChange = { department = it },
              label = { Text("څانګه یا ساحه (اختیاري)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
              value = phone,
              onValueChange = { phone = it },
              label = { Text("د اړیکې شمېره (اختیاري - محرم)") },
              leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        val err = validationError ?: feedbackMessage
        if (err != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Button(
          onClick = {
            if (fullName.trim().isEmpty()) {
              validationError = "مهرباني وکړئ خپل بشپړ نوم ولیکئ"
              return@Button
            }
            if (jobTitle.trim().isEmpty()) {
              validationError = "مهرباني وکړئ خپله دنده وټاکئ"
              return@Button
            }
            onSaveProfile(fullName, jobTitle, department, phone)
          },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("save_profile_button"),
          shape = MaterialTheme.shapes.medium,
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text("خوندي کېږي...")
          } else {
            Text("ثبت او دوام ورکول", style = MaterialTheme.typography.titleMedium)
          }
        }

        OutlinedButton(
          onClick = onSignOut,
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("له حساب څخه وتل")
        }
      }
    }
  }
}
