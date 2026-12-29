package com.nash.dayloop

import com.nash.dayloop.data.settings.DateDisplayFormat
import com.nash.dayloop.data.settings.DayloopUserPreferences
import com.nash.dayloop.data.settings.TimeDisplayFormat
import com.nash.dayloop.data.settings.WeekStart
import com.nash.dayloop.ui.settings.PreferencesDraftState
import com.nash.dayloop.ui.settings.PreferencesSaveStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesDraftStateTest {

    private val baseline = DayloopUserPreferences(
        weekStart = WeekStart.MONDAY,
        timeFormat = TimeDisplayFormat.TWELVE_HOUR,
        dateFormat = DateDisplayFormat.DAY_MONTH_YEAR,
        defaultTaskDurationMinutes = 30
    )

    @Test
    fun initialStateHasNoUnsavedChangesAndCannotSave() {
        val state = PreferencesDraftState(saved = baseline)
        assertFalse(state.hasUnsavedChanges)
        assertFalse(state.canSave)
        assertFalse(state.isSaving)
        assertEquals(PreferencesSaveStatus.IDLE, state.status)
        assertEquals(baseline, state.draft)
    }

    @Test
    fun changingSinglePreferenceEnablesSaveWithoutMutatingSaved() {
        val updated = PreferencesDraftState(saved = baseline)
            .updateDraft { it.copy(weekStart = WeekStart.SUNDAY) }

        assertTrue(updated.hasUnsavedChanges)
        assertTrue(updated.canSave)
        assertEquals(WeekStart.MONDAY, updated.saved.weekStart)
        assertEquals(WeekStart.SUNDAY, updated.draft.weekStart)
    }

    @Test
    fun changingMultiplePreferencesRetainsAllDraftEditsUntilSaved() {
        val edited = PreferencesDraftState(saved = baseline)
            .updateDraft { it.copy(weekStart = WeekStart.SUNDAY) }
            .updateDraft { it.copy(timeFormat = TimeDisplayFormat.TWENTY_FOUR_HOUR) }
            .updateDraft { it.copy(dateFormat = DateDisplayFormat.YEAR_MONTH_DAY) }
            .updateDraft { it.copy(defaultTaskDurationMinutes = 60) }

        assertTrue(edited.hasUnsavedChanges)
        assertEquals(baseline, edited.saved)
        assertEquals(
            DayloopUserPreferences(
                weekStart = WeekStart.SUNDAY,
                timeFormat = TimeDisplayFormat.TWENTY_FOUR_HOUR,
                dateFormat = DateDisplayFormat.YEAR_MONTH_DAY,
                defaultTaskDurationMinutes = 60
            ),
            edited.draft
        )

        val saving = edited.beginSave()
        assertTrue(saving.isSaving)
        assertFalse(saving.canSave)

        val saved = saving.onSaveSucceeded(edited.draft)
        assertFalse(saved.hasUnsavedChanges)
        assertFalse(saved.canSave)
        assertEquals(PreferencesSaveStatus.SUCCESS, saved.status)
        assertEquals(edited.draft, saved.saved)

        val settled = saved.clearFeedback()
        assertEquals(PreferencesSaveStatus.IDLE, settled.status)
        assertFalse(settled.canSave)
    }

    @Test
    fun revertingDraftBackToSavedDisablesSaveChanges() {
        val reverted = PreferencesDraftState(saved = baseline)
            .updateDraft { it.copy(timeFormat = TimeDisplayFormat.TWENTY_FOUR_HOUR) }
            .updateDraft { it.copy(timeFormat = TimeDisplayFormat.TWELVE_HOUR) }

        assertFalse(reverted.hasUnsavedChanges)
        assertFalse(reverted.canSave)
    }

    @Test
    fun duplicateSaveAndEditsAreBlockedWhileSaving() {
        val saving = PreferencesDraftState(saved = baseline)
            .updateDraft { it.copy(defaultTaskDurationMinutes = 45) }
            .beginSave()

        assertEquals(saving, saving.beginSave())
        assertEquals(saving, saving.updateDraft { it.copy(defaultTaskDurationMinutes = 90) })
    }

    @Test
    fun saveFailurePreservesDraftAndAllowsRetry() {
        val edited = PreferencesDraftState(saved = baseline)
            .updateDraft {
                it.copy(
                    weekStart = WeekStart.SUNDAY,
                    defaultTaskDurationMinutes = 90
                )
            }

        val failed = edited
            .beginSave()
            .onSaveFailed("Couldn’t save preferences.")

        assertEquals(PreferencesSaveStatus.ERROR, failed.status)
        assertEquals("Couldn’t save preferences.", failed.errorMessage)
        assertEquals(baseline, failed.saved)
        assertEquals(edited.draft, failed.draft)
        assertTrue(failed.hasUnsavedChanges)
        assertTrue(failed.canSave)

        val retry = failed.beginSave()
        assertTrue(retry.isSaving)
        assertNull(retry.errorMessage)
    }

    @Test
    fun discardRestoresSavedValuesAndClearsFeedback() {
        val discarded = PreferencesDraftState(saved = baseline)
            .updateDraft {
                it.copy(
                    weekStart = WeekStart.SUNDAY,
                    dateFormat = DateDisplayFormat.MONTH_DAY_YEAR,
                    defaultTaskDurationMinutes = 15
                )
            }
            .onSaveFailed("Temporary error")
            .discardChanges()

        assertEquals(baseline, discarded.draft)
        assertEquals(baseline, discarded.saved)
        assertFalse(discarded.hasUnsavedChanges)
        assertFalse(discarded.canSave)
        assertEquals(PreferencesSaveStatus.IDLE, discarded.status)
        assertNull(discarded.errorMessage)
    }

    @Test
    fun syncSavedUpdatesCleanStateButPreservesDirtyDraft() {
        val remoteUpdate = baseline.copy(timeFormat = TimeDisplayFormat.TWENTY_FOUR_HOUR)

        val cleanSynced = PreferencesDraftState(saved = baseline).syncSaved(remoteUpdate)
        assertEquals(remoteUpdate, cleanSynced.saved)
        assertEquals(remoteUpdate, cleanSynced.draft)
        assertFalse(cleanSynced.hasUnsavedChanges)

        val dirtyDraft = baseline.copy(weekStart = WeekStart.SUNDAY)
        val dirtySynced = PreferencesDraftState(saved = baseline, draft = dirtyDraft)
            .syncSaved(remoteUpdate)
        assertEquals(remoteUpdate, dirtySynced.saved)
        assertEquals(dirtyDraft, dirtySynced.draft)
        assertTrue(dirtySynced.hasUnsavedChanges)
    }

    @Test
    fun validationRejectsUnsupportedTaskDuration() {
        val invalid = baseline.copy(defaultTaskDurationMinutes = 12)
        assertFalse(PreferencesDraftState.isValidPreferences(invalid))
        assertTrue(PreferencesDraftState.isValidPreferences(baseline))
        assertFalse(PreferencesDraftState(saved = baseline, draft = invalid).isDraftValid)
    }
}
