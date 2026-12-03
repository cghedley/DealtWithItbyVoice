package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.theme.ActionRequiredRed
import com.example.ui.theme.CopilotBlue
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.RemediatedGreen
import com.example.ui.theme.TeamsPurple
import com.example.ui.viewmodel.TeamsAppViewModel

@Composable
fun LogIncidentScreen(
    viewModel: TeamsAppViewModel,
    brandColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val isActiveUser = currentUser.isActive
    val formState by viewModel.formState.collectAsState()
    val isRecording by viewModel.audioHelper.isRecording.collectAsState()
    val elapsedSeconds by viewModel.audioHelper.elapsedSeconds.collectAsState()
    val amplitudes by viewModel.audioHelper.amplitudes.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()

    var forceOfflineMode by remember { mutableStateOf(false) }

    // Audio permission launcher
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startAudioRecording()
        } else {
            Toast.makeText(context, "Microphone permission needed to record incident voice notes", Toast.LENGTH_SHORT).show()
        }
    }

    // Photo picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            viewModel.addPhoto(uri.toString())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (!isActiveUser) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ActionRequiredRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ActionRequiredRed.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("inactive_user_reporting_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = ActionRequiredRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Account Inactive (Active = No)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = ActionRequiredRed
                        )
                        Text(
                            text = "${currentUser.userName} is marked Active = No in the 'Dealt_With_It_Users' MS List. Only active users can submit or view reports.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Banner: 4W-A+F Mission
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = brandColor.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, brandColor.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = brandColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Voice-First Incident Remediation",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Record what you fixed. Copilot structures Who, What, Where, When, Action + Further Action into your MS List.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Step 1: Voice Note Audio Recording
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "1. Record Voice Message",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isRecording) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ActionRequiredRed.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "● REC ${String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)}",
                                color = ActionRequiredRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    } else if (formState.audioPath != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RemediatedGreen.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Recorded ✓",
                                color = RemediatedGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Waveform Canvas
                AudioWaveformVisualizer(
                    amplitudes = amplitudes,
                    isRecording = isRecording,
                    waveColor = brandColor
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Record / Stop Button
                    Button(
                        onClick = {
                            if (isRecording) {
                                viewModel.stopAudioRecording()
                            } else {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasPermission) {
                                    viewModel.startAudioRecording()
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        enabled = isActiveUser,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) ActionRequiredRed else brandColor
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("record_audio_button")
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isRecording) "Stop Recording" else "Record Audio"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRecording) "Stop Recording" else "Tap to Speak")
                    }

                    // Quick Field Audio Samples (for testing without microphone speech)
                    Text(
                        text = "or load scenario:",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Sample Scenarios Chips
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val presets = listOf(
                        "Hi, this is Sarah Jenkins from the science department. I'm reporting a slip hazard in the main reception area, near the lift. A student spilled a large bottle of water about ten minutes ago. I've placed a wet floor sign and cordoned off the area.",
                        "Last week on Wednesday the 2nd of September, myself and Sue Baker did a walk-around, we had two dealt with it. Two fire exits in the food court and in Cafe Repro had sort of slightly blocked, so we unblocked them.",
                        "High voltage cable conduit unbolted near walkway, insulated temporarily"
                    )
                    items(presets) { preset ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable {
                                viewModel.updateVoiceTranscript(preset)
                                Toast.makeText(context, "Scenario loaded!", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(
                                text = preset.take(30) + "...",
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Editable transcript / notes
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = formState.voiceTranscript,
                    onValueChange = { viewModel.updateVoiceTranscript(it) },
                    enabled = isActiveUser,
                    label = { Text("Voice Transcript / Incident Notes") },
                    placeholder = { Text("Speak or type the hazard details and what you dealt with...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transcript_input"),
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = brandColor
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Step 2: Optional Photos (Evidence of hazard + remediation)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. Photos (Optional)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formState.photos.size} attached",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        enabled = isActiveUser,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("add_photo_button")
                    ) {
                        Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = "Add Photo")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attach Photo")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Quick photo simulation button for testing
                    OutlinedButton(
                        onClick = {
                            val sample = "file:///sample_hazard_${System.currentTimeMillis()}.jpg"
                            viewModel.addPhoto(sample)
                        },
                        enabled = isActiveUser,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("+ Sample Photo", fontSize = 11.sp)
                    }
                }

                if (formState.photos.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(formState.photos) { photo ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, brandColor.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Photo: ${photo.takeLast(14)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { viewModel.removePhoto(photo) },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove",
                                            tint = ActionRequiredRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Offline Simulation Toggle (Tests offline caching as requested by user)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Simulate Offline Mode (Field/Basement)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (forceOfflineMode) "Will cache in Room DB and sync when online" else "Will sync immediately to MS List",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = forceOfflineMode,
                onCheckedChange = { forceOfflineMode = it },
                enabled = isActiveUser,
                modifier = Modifier.testTag("offline_mode_toggle")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Step 3: Primary 'Submit Report' Button + Optional 4W-A+F Preview
        Button(
            onClick = {
                viewModel.submitIncident(forceOffline = forceOfflineMode) {
                    Toast.makeText(
                        context,
                        if (forceOfflineMode) "Report cached offline in Room DB! Will sync when reconnected." else "Report submitted & synced to Microsoft List!",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("submit_incident_button"),
            colors = ButtonDefaults.buttonColors(containerColor = brandColor),
            shape = RoundedCornerShape(8.dp),
            enabled = isActiveUser && !formState.isAnalyzing
        ) {
            if (formState.isAnalyzing) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submitting & Structuring 4W-A+F...")
            } else {
                Icon(imageVector = Icons.Default.Send, contentDescription = "Submit Report")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isActiveUser) "Submit Report" else "Reporting Disabled (Active = No)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { viewModel.runCopilotAnalysis() },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("analyze_copilot_button"),
            shape = RoundedCornerShape(8.dp),
            enabled = isActiveUser && !formState.isAnalyzing
        ) {
            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Preview 4W-A+F", tint = CopilotBlue)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (formState.hasExtracted) "Refresh 4W-A+F Field Preview" else "Preview & Edit 4W-A+F Fields Before Submitting",
                color = CopilotBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Step 4: 4W-A+F Structured Fields Review
        AnimatedVisibility(visible = formState.hasExtracted || formState.who.isNotBlank()) {
            Column(modifier = Modifier.padding(top = 16.dp)) {
                Text(
                    text = "3. Review & Confirm 4W-A+F Fields",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Verify the AI-structured fields before saving to your Microsoft List.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // WHO
                OutlinedTextField(
                    value = formState.who,
                    onValueChange = { viewModel.updateFormField(who = it) },
                    label = { Text("Who (Reporter / Crew)") },
                    modifier = Modifier.fillMaxWidth().testTag("field_who")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // WHAT
                OutlinedTextField(
                    value = formState.what,
                    onValueChange = { viewModel.updateFormField(what = it) },
                    label = { Text("What (The Hazard / Near Miss)") },
                    modifier = Modifier.fillMaxWidth().testTag("field_what")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // WHERE
                OutlinedTextField(
                    value = formState.whereLocation,
                    onValueChange = { viewModel.updateFormField(where = it) },
                    label = { Text("Where (Location / Work Area)") },
                    modifier = Modifier.fillMaxWidth().testTag("field_where")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // WHEN
                OutlinedTextField(
                    value = formState.whenTime,
                    onValueChange = { viewModel.updateFormField(whenTime = it) },
                    label = { Text("When (Date & Time)") },
                    modifier = Modifier.fillMaxWidth().testTag("field_when")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // ACTION TAKEN
                OutlinedTextField(
                    value = formState.actionTaken,
                    onValueChange = { viewModel.updateFormField(action = it) },
                    label = { Text("Action Taken (Remediation Executed)") },
                    modifier = Modifier.fillMaxWidth().testTag("field_action")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // +F FURTHER ACTION REQUIRED CARD (The Key Innovation)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (formState.furtherActionRequired) ActionRequiredRed.copy(alpha = 0.12f) else RemediatedGreen.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (formState.furtherActionRequired) ActionRequiredRed.copy(alpha = 0.5f) else RemediatedGreen.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (formState.furtherActionRequired) Icons.Default.Warning else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (formState.furtherActionRequired) ActionRequiredRed else RemediatedGreen
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Is Further Action Required?",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (formState.furtherActionRequired) "Requires engineering or maintenance follow-up" else "Fully resolved on the spot",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = formState.furtherActionRequired,
                                onCheckedChange = { viewModel.updateFormField(furtherRequired = it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ActionRequiredRed,
                                    checkedTrackColor = ActionRequiredRed.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.testTag("further_action_toggle")
                            )
                        }

                        if (formState.furtherActionRequired) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = formState.furtherActionDescription,
                                onValueChange = { viewModel.updateFormField(furtherDescription = it) },
                                label = { Text("What Further Action Should Be Taken?") },
                                placeholder = { Text("e.g. Order part TB-402, conduct dielectric test, inspect conduit") },
                                modifier = Modifier.fillMaxWidth().testTag("field_further_description"),
                                minLines = 2
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = formState.furtherActionOwner,
                                    onValueChange = { viewModel.updateFormField(furtherOwner = it) },
                                    label = { Text("Action Owner") },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedTextField(
                                    value = formState.furtherActionPriority,
                                    onValueChange = { viewModel.updateFormField(furtherPriority = it) },
                                    label = { Text("Priority") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Remediation Status Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Remediation Status:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = formState.remediationStatus == "Fully Remediated",
                        onClick = { viewModel.updateFormField(status = "Fully Remediated") },
                        label = { Text("Fully Remediated") }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    FilterChip(
                        selected = formState.remediationStatus == "Partially Remediated",
                        onClick = { viewModel.updateFormField(status = "Partially Remediated") },
                        label = { Text("Partially Remediated") }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // SUBMIT BUTTON (from expanded preview)
                Button(
                    onClick = {
                        viewModel.submitIncident(forceOffline = forceOfflineMode) {
                            Toast.makeText(
                                context,
                                if (forceOfflineMode) "Report cached in Room DB! Will sync when reconnected." else "Report submitted & synced to Microsoft List!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_submit_report_button"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                ) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = "Submit Report")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Submit Report",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}
