package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.ai.AiSprintPlan
import com.example.engine.ai.ChatMessage
import com.example.engine.ai.GeminiStudioAssistant
import com.example.engine.builder.AgentDiscipline
import com.example.engine.builder.StudioAgentRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudioAiViewModel"

sealed interface AdvisorUiState {
    data object Idle : AdvisorUiState
    data object Loading : AdvisorUiState
    data class Streaming(val partialText: String, val modelUsed: String) : AdvisorUiState
    data class Success(val modelUsed: String) : AdvisorUiState
    data class Error(val message: String) : AdvisorUiState
}

sealed interface SprintPlanUiState {
    data object Idle : SprintPlanUiState
    data object Loading : SprintPlanUiState
    data class Success(val plan: AiSprintPlan) : SprintPlanUiState
    data class Error(val message: String) : SprintPlanUiState
}

data class StudioAiUiSnapshot(
    val selectedRole: StudioAgentRole? = null,
    val messagesByRole: Map<String, List<ChatMessage>> = emptyMap(),
    val advisorState: AdvisorUiState = AdvisorUiState.Idle,
    val sprintState: SprintPlanUiState = SprintPlanUiState.Idle
) {
    val activeMessages: List<ChatMessage>
        get() = selectedRole?.let { messagesByRole[it.id].orEmpty() }.orEmpty()
}

class StudioAiViewModel : ViewModel() {

    private val assistant = GeminiStudioAssistant()

    private val _state = MutableStateFlow(StudioAiUiSnapshot())
    val state: StateFlow<StudioAiUiSnapshot> = _state.asStateFlow()

    private var activeChatJob: Job? = null
    private var activeSprintJob: Job? = null

    fun selectRole(role: StudioAgentRole) {
        activeChatJob?.cancel()
        _state.update {
            it.copy(
                selectedRole = role,
                advisorState = AdvisorUiState.Idle
            )
        }
    }

    fun dismissRoleSheet() {
        activeChatJob?.cancel()
        _state.update {
            it.copy(
                selectedRole = null,
                advisorState = AdvisorUiState.Idle
            )
        }
    }

    fun clearRoleConversation(roleId: String) {
        activeChatJob?.cancel()
        _state.update { snap ->
            snap.copy(
                messagesByRole = snap.messagesByRole - roleId,
                advisorState = AdvisorUiState.Idle
            )
        }
    }

    fun askSelectedRole(question: String) {
        val role = _state.value.selectedRole ?: return
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        activeChatJob?.cancel()
        val priorHistory = _state.value.messagesByRole[role.id].orEmpty()
        val withUserMessage = priorHistory + ChatMessage(isUser = true, text = trimmed)

        _state.update { snap ->
            snap.copy(
                messagesByRole = snap.messagesByRole + (role.id to withUserMessage),
                advisorState = AdvisorUiState.Loading
            )
        }

        activeChatJob = viewModelScope.launch {
            try {
                val (replyText, modelUsed) = assistant.askRoleStream(
                    role = role,
                    history = priorHistory,
                    userQuestion = trimmed,
                    onPartialText = { partial, model ->
                        _state.update { it.copy(advisorState = AdvisorUiState.Streaming(partial, model)) }
                    }
                )
                if (replyText.isNotBlank()) {
                    _state.update { snap ->
                        val updated = snap.messagesByRole[role.id].orEmpty() +
                            ChatMessage(isUser = false, text = replyText, modelBadge = modelUsed)
                        snap.copy(
                            messagesByRole = snap.messagesByRole + (role.id to updated),
                            advisorState = AdvisorUiState.Success(modelUsed)
                        )
                    }
                } else {
                    _state.update {
                        it.copy(advisorState = AdvisorUiState.Error("Gemini returned an empty response. Please try again."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Role chat timed out for ${role.id}", e)
                _state.update {
                    it.copy(advisorState = AdvisorUiState.Error("Request timed out across primary and fallback models. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Role chat failed for ${role.id}", e)
                _state.update {
                    it.copy(
                        advisorState = AdvisorUiState.Error(
                            e.localizedMessage ?: "Gemini request failed. Check network connection."
                        )
                    )
                }
            }
        }
    }

    fun generateSprintPlan(
        disciplineFilter: AgentDiscipline?,
        candidateRoles: List<StudioAgentRole>
    ) {
        activeSprintJob?.cancel()
        _state.update { it.copy(sprintState = SprintPlanUiState.Loading) }

        activeSprintJob = viewModelScope.launch {
            try {
                val plan = assistant.generateSprintPlan(disciplineFilter, candidateRoles)
                _state.update { it.copy(sprintState = SprintPlanUiState.Success(plan)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Sprint plan generation timed out", e)
                _state.update {
                    it.copy(sprintState = SprintPlanUiState.Error("Sprint plan generation timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sprint plan generation failed", e)
                _state.update {
                    it.copy(
                        sprintState = SprintPlanUiState.Error(
                            e.localizedMessage ?: "Failed to generate sprint plan from Gemini."
                        )
                    )
                }
            }
        }
    }

    fun dismissSprintPlan() {
        activeSprintJob?.cancel()
        _state.update { it.copy(sprintState = SprintPlanUiState.Idle) }
    }
}
