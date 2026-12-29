package com.nash.dayloop.ui.settings

import com.nash.dayloop.data.settings.DayloopUserPreferences

enum class PreferencesSaveStatus {
    IDLE,
    SAVING,
    SUCCESS,
    ERROR
}

data class PreferencesDraftState(
    val saved: DayloopUserPreferences,
    val draft: DayloopUserPreferences = saved,
    val status: PreferencesSaveStatus = PreferencesSaveStatus.IDLE,
    val errorMessage: String? = null
) {
    val hasUnsavedChanges: Boolean
        get() = draft != saved

    val isSaving: Boolean
        get() = status == PreferencesSaveStatus.SAVING

    val canSave: Boolean
        get() = hasUnsavedChanges && !isSaving

    val isDraftValid: Boolean
        get() = isValidPreferences(draft)

    fun updateDraft(transform: (DayloopUserPreferences) -> DayloopUserPreferences): PreferencesDraftState {
        if (isSaving) return this
        val nextDraft = transform(draft)
        return copy(
            draft = nextDraft,
            status = if (status == PreferencesSaveStatus.SUCCESS || status == PreferencesSaveStatus.ERROR) {
                PreferencesSaveStatus.IDLE
            } else {
                status
            },
            errorMessage = if (status == PreferencesSaveStatus.ERROR) null else errorMessage
        )
    }

    fun syncSaved(latestSaved: DayloopUserPreferences): PreferencesDraftState {
        if (isSaving) return this
        return if (!hasUnsavedChanges) {
            copy(saved = latestSaved, draft = latestSaved)
        } else {
            copy(saved = latestSaved)
        }
    }

    fun beginSave(): PreferencesDraftState {
        if (!canSave) return this
        return copy(status = PreferencesSaveStatus.SAVING, errorMessage = null)
    }

    fun onSaveSucceeded(submitted: DayloopUserPreferences): PreferencesDraftState = copy(
        saved = submitted,
        draft = submitted,
        status = PreferencesSaveStatus.SUCCESS,
        errorMessage = null
    )

    fun onSaveFailed(message: String): PreferencesDraftState = copy(
        status = PreferencesSaveStatus.ERROR,
        errorMessage = message
    )

    fun clearFeedback(): PreferencesDraftState = if (status == PreferencesSaveStatus.SUCCESS) {
        copy(status = PreferencesSaveStatus.IDLE)
    } else {
        this
    }

    fun discardChanges(): PreferencesDraftState = copy(
        draft = saved,
        status = PreferencesSaveStatus.IDLE,
        errorMessage = null
    )

    companion object {
        fun isValidPreferences(preferences: DayloopUserPreferences): Boolean =
            preferences.defaultTaskDurationMinutes in DayloopUserPreferences.TASK_DURATION_OPTIONS
    }
}
