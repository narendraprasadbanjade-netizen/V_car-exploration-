package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine.builder.*
import com.example.ui.GameUiState
import com.example.ui.GameViewModel
import com.example.ui.SprintPlanUiState
import com.example.ui.StudioAiViewModel
import com.example.ui.theme.*

@Composable
fun StudioPipelineScreen(
    uiState: GameUiState,
    viewModel: GameViewModel,
    contentPadding: PaddingValues,
    aiViewModel: StudioAiViewModel = viewModel()
) {
    val builder = remember { AndroidProjectBuilderAgent() }
    val modules = remember { builder.listModules() }
    val milestones = remember { builder.listMilestones() }
    val targets = remember { builder.listBuildTargets() }
    val allRoles = remember { StudioAgentFleet.allRoles() }
    val aiState by aiViewModel.state.collectAsStateWithLifecycle()

    var activeSection by remember { mutableIntStateOf(0) } // 0 = 100-Role Roster, 1 = Modules & Build
    var selectedDiscipline by remember { mutableStateOf<AgentDiscipline?>(null) }
    var selectedStatus by remember { mutableStateOf<RoleDeliveryStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredRoles = remember(selectedDiscipline, selectedStatus, searchQuery, allRoles) {
        val q = searchQuery.trim().lowercase()
        allRoles.filter { role ->
            (selectedDiscipline == null || role.discipline == selectedDiscipline) &&
                (selectedStatus == null || role.status == selectedStatus) &&
                (q.isEmpty() ||
                    role.id.lowercase().contains(q) ||
                    role.title.lowercase().contains(q) ||
                    role.goal.lowercase().contains(q) ||
                    role.targetFile.lowercase().contains(q) ||
                    role.discipline.label.lowercase().contains(q))
        }
    }

    val liveCount = remember(allRoles) { allRoles.count { it.status == RoleDeliveryStatus.LIVE } }
    val plannedCount = remember(allRoles) { allRoles.count { it.status == RoleDeliveryStatus.PLANNED } }
    val externalCount = remember(allRoles) { allRoles.count { it.status == RoleDeliveryStatus.EXTERNAL } }

    val totalKb = uiState.assets.sumOf { it.memoryCostKb }
    val totalMb = totalKb / 1024f

    val activeRole = aiState.selectedRole
    if (activeRole != null) {
        RoleAdvisorSheet(
            role = activeRole,
            messages = aiState.activeMessages,
            advisorState = aiState.advisorState,
            onDismiss = { aiViewModel.dismissRoleSheet() },
            onSendQuestion = { aiViewModel.askSelectedRole(it) },
            onClearHistory = { aiViewModel.clearRoleConversation(activeRole.id) }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("STUDIO & BUILDER", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "100-role PC & Android engineering roster powered on-demand by free Gemini AI (Firebase AI Logic — no API key required).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Progress Overview Strip
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SteelSurface,
                border = BorderStroke(1.dp, SteelBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${allRoles.size} ENGINEERING ROLES", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                            Text("$liveCount Live • $plannedCount Planned • $externalCount External PC", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Button(
                            onClick = { viewModel.verifyAssets() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldVerified, contentColor = ObsidianNight),
                            modifier = Modifier.height(48.dp).testTag("verify_assets_button")
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = "Verify assets", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("VERIFY", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { liveCount.toFloat() / allRoles.size.coerceAtLeast(1) },
                        color = EmeraldVerified,
                        trackColor = ObsidianNight,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        "Local decoded asset footprint: ${"%.1f".format(totalMb)} MB • Free models: gemini-4-hydrogen / gemini-3.5-flash-lite",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        // Gemini AI Sprint Brief Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AbyssalSlate,
                border = BorderStroke(1.dp, TealHorizon.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                Text("GEMINI AI SPRINT PLANNER", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                            }
                            Text(
                                selectedDiscipline?.let { "Generate 3 tasks for ${it.label}" } ?: "Prioritize 3 AAA tasks across all 100 roles",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val candidates = filteredRoles.ifEmpty { allRoles }
                                aiViewModel.generateSprintPlan(selectedDiscipline, candidates)
                            },
                            enabled = aiState.sprintState !is SprintPlanUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = TealHorizon, contentColor = ObsidianNight),
                            modifier = Modifier.height(48.dp).testTag("generate_sprint_plan_button")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = "Generate Gemini sprint plan", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (aiState.sprintState is SprintPlanUiState.Loading) "THINKING…" else "PLAN",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    when (val sprint = aiState.sprintState) {
                        is SprintPlanUiState.Idle -> Unit
                        is SprintPlanUiState.Loading -> {
                            LinearProgressIndicator(
                                color = TealHorizon,
                                trackColor = ObsidianNight,
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                            )
                        }
                        is SprintPlanUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SignalCoral.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, contentDescription = "Error", tint = SignalCoral, modifier = Modifier.size(18.dp))
                                    Text(sprint.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { aiViewModel.dismissSprintPlan() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss error", tint = TextSecondary)
                                    }
                                }
                            }
                        }
                        is SprintPlanUiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sprint.plan.focusTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("Generated by ${sprint.plan.modelUsed}", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                                    }
                                    IconButton(onClick = { aiViewModel.dismissSprintPlan() }) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss sprint plan", tint = TextSecondary)
                                    }
                                }
                                Text(sprint.plan.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                sprint.plan.tasks.forEach { task ->
                                    val matchingRole = allRoles.find { it.id.equals(task.roleId, ignoreCase = true) }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = SteelSurface,
                                        border = BorderStroke(1.dp, SteelBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (matchingRole != null) {
                                                    Modifier.clickable { aiViewModel.selectRole(matchingRole) }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "${task.roleId} • ${task.roleTitle} (${task.platform})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberGold
                                                )
                                                Text(task.priority, style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                                            }
                                            Text(task.deliverable, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                            Text("Impact: ${task.impact}", style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    label = { Text("100 ROLES") },
                    modifier = Modifier.height(48.dp).testTag("studio_tab_roster")
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    label = { Text("MODULES & BUILD") },
                    modifier = Modifier.height(48.dp).testTag("studio_tab_modules")
                )
            }
        }

        if (activeSection == 0) {
            // Search box
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search role ID, title, goal, or file…", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TealHorizon,
                        unfocusedBorderColor = SteelBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = SteelSurface,
                        unfocusedContainerColor = SteelSurface
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("roster_search_input")
                )
            }

            // Status filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text("Any Status") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(RoleDeliveryStatus.entries) { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = if (selectedStatus == status) null else status },
                            label = { Text(status.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Discipline filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedDiscipline == null,
                            onClick = { selectedDiscipline = null },
                            label = { Text("All (${allRoles.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(AgentDiscipline.entries) { disc ->
                        FilterChip(
                            selected = selectedDiscipline == disc,
                            onClick = { selectedDiscipline = disc },
                            label = { Text(disc.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            item {
                Text(
                    "Showing ${filteredRoles.size} of ${allRoles.size} roles • Tap any role to consult Gemini AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            if (filteredRoles.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SteelSurface,
                        border = BorderStroke(1.dp, SteelBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.SearchOff, contentDescription = null, tint = TextMuted)
                            Text("No roles match this filter.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            } else {
                items(filteredRoles, key = { it.id }) { role ->
                    val accent = when (role.status) {
                        RoleDeliveryStatus.LIVE -> EmeraldVerified
                        RoleDeliveryStatus.PLANNED -> SkyInfo
                        RoleDeliveryStatus.EXTERNAL -> AmberGold
                    }
                    val hasChat = !aiState.messagesByRole[role.id].isNullOrEmpty()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SteelSurface,
                        border = BorderStroke(1.dp, if (hasChat) TealHorizon.copy(alpha = 0.6f) else SteelBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { aiViewModel.selectRole(role) }
                            .testTag("role_card_${role.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${role.id} • ${role.discipline.label.uppercase()} • ${role.platform.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealHorizon
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(role.status.label, style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                            }
                            Text(role.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(role.goal, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(role.targetFile, style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(1f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Ask Gemini",
                                        tint = AmberGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        if (hasChat) "CONTINUE CHAT" else "ASK GEMINI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Text("PHASE 1 MODULE REGISTRY (${modules.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
            items(modules) { mod ->
                val accent = when (mod.health) {
                    ModuleHealth.VERIFIED -> EmeraldVerified
                    ModuleHealth.EXTERNAL_TARGET -> AmberGold
                    ModuleHealth.NOT_ATTACHED -> SignalCoral
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SteelSurface,
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(mod.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${mod.ownerRole} • ${mod.sourcePath}", style = MaterialTheme.typography.labelSmall, color = TealHorizon)
                            Text(mod.deliverableSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                when (mod.health) {
                                    ModuleHealth.VERIFIED -> "LIVE"
                                    ModuleHealth.EXTERNAL_TARGET -> "EXTERNAL"
                                    ModuleHealth.NOT_ATTACHED -> "NONE"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text("BUILD TARGETS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
            items(targets) { t ->
                val ok = t.status == "READY" || t.status == "PASSING" || t.status == "CONFIGURED"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbyssalSlate,
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${t.runtime} • ${t.command}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Text(t.status, style = MaterialTheme.typography.labelSmall, color = if (ok) EmeraldVerified else AmberGold)
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text("PHASE 1–12 MILESTONES", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
            items(milestones) { ms ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbyssalSlate,
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (ms.completedInAndroid) Icons.Default.CheckCircle else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (ms.completedInAndroid) EmeraldVerified else AmberGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Phase ${ms.phaseNumber}: ${ms.title}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(ms.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
