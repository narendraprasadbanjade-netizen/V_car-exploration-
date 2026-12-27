package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.ai.ChatMessage
import com.example.engine.builder.RoleDeliveryStatus
import com.example.engine.builder.StudioAgentRole
import com.example.ui.AdvisorUiState
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleAdvisorSheet(
    role: StudioAgentRole,
    messages: List<ChatMessage>,
    advisorState: AdvisorUiState,
    onDismiss: () -> Unit,
    onSendQuestion: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    var draft by remember(role.id) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = advisorState is AdvisorUiState.Loading || advisorState is AdvisorUiState.Streaming

    LaunchedEffect(messages.size, advisorState) {
        val lastIdx = (messages.size + if (advisorState is AdvisorUiState.Streaming || advisorState is AdvisorUiState.Loading) 1 else 0) - 1
        if (lastIdx >= 0) {
            listState.animateScrollToItem(lastIdx)
        }
    }

    val quickPrompts = remember(role.id) {
        listOf(
            "Architecture Plan" to "Give a concise architecture plan and next 3 concrete tasks for ${role.targetFile} to achieve: ${role.goal}",
            "Kotlin / Code Outline" to "Provide a clean, minimal code outline or interface signature for ${role.title} (${role.platform.label}) targeting ${role.targetFile}.",
            "60/120Hz Perf Tips" to "List the top 4 frame-time and memory optimization tactics specifically for ${role.title} on Android and PC.",
            "QA Test Checklist" to "Write a 5-point automated test and QA checklist to validate ${role.title}."
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianNight,
        dragHandle = { BottomSheetDefaults.DragHandle(color = SteelBorder) },
        modifier = Modifier.testTag("role_advisor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            val statusAccent = when (role.status) {
                RoleDeliveryStatus.LIVE -> EmeraldVerified
                RoleDeliveryStatus.PLANNED -> SkyInfo
                RoleDeliveryStatus.EXTERNAL -> AmberGold
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "Gemini AI Specialist",
                            tint = TealHorizon,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "${role.id} • ${role.discipline.label.uppercase()} • ${role.platform.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealHorizon
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(statusAccent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(role.status.label, style = MaterialTheme.typography.labelSmall, color = statusAccent)
                        }
                    }
                    Text(role.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(role.goal, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(role.targetFile, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Row {
                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_role_chat_button")
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Clear conversation",
                                tint = TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_role_advisor_button")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close specialist sheet",
                            tint = TextSecondary
                        )
                    }
                }
            }

            // Quick prompts
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickPrompts) { (label, prompt) ->
                    AssistChip(
                        onClick = { if (!isBusy) onSendQuestion(prompt) },
                        enabled = !isBusy,
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = SteelSurface,
                            labelColor = TextPrimary,
                            leadingIconContentColor = AmberGold
                        ),
                        border = BorderStroke(1.dp, SteelBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            HorizontalDivider(color = SteelBorder)

            // Conversation stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                if (messages.isEmpty() && advisorState is AdvisorUiState.Idle) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SteelSurface,
                            border = BorderStroke(1.dp, SteelBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = TealHorizon,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    "Free Gemini Specialist Ready",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    "Tap a quick prompt above or ask anything about ${role.title}. Powered by Firebase AI Logic (no API key required).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                items(messages) { msg ->
                    ChatBubble(msg)
                }

                if (advisorState is AdvisorUiState.Loading) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SteelSurface,
                            border = BorderStroke(1.dp, TealHorizon.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = TealHorizon,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Consulting ${role.id} via Gemini…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                if (advisorState is AdvisorUiState.Streaming) {
                    item {
                        ChatBubble(
                            ChatMessage(
                                isUser = false,
                                text = advisorState.partialText,
                                modelBadge = "${advisorState.modelUsed} • streaming"
                            )
                        )
                    }
                }

                if (advisorState is AdvisorUiState.Error) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SignalCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.ErrorOutline,
                                    contentDescription = "Gemini error",
                                    tint = SignalCoral,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    advisorState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask ${role.id} (${role.title})…", color = TextMuted) },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealHorizon,
                        unfocusedBorderColor = SteelBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = SteelSurface,
                        unfocusedContainerColor = SteelSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("role_advisor_input")
                )
                FilledIconButton(
                    onClick = {
                        val toSend = draft.trim()
                        if (toSend.isNotEmpty() && !isBusy) {
                            draft = ""
                            onSendQuestion(toSend)
                        }
                    },
                    enabled = draft.isNotBlank() && !isBusy,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = AmberGold,
                        contentColor = ObsidianNight
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("role_advisor_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt to Gemini"
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val bgColor = if (message.isUser) AmberGold.copy(alpha = 0.16f) else SteelSurface
    val borderColor = if (message.isUser) AmberGold.copy(alpha = 0.45f) else SteelBorder
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(if (message.isUser) 0.88f else 0.98f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!message.isUser && !message.modelBadge.isNullOrBlank()) {
                    Text(
                        message.modelBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = TealHorizon
                    )
                }
                Text(
                    message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}
