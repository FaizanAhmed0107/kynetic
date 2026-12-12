package com.kernarix.kynetic.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kernarix.kynetic.core.domain.LocalAppStateRepository
import com.kernarix.kynetic.core.model.LocalAppState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.localAppStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kynetic_local_app_state"
)

@Singleton
class LocalAppStateDataStoreRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : LocalAppStateRepository {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val LAST_BACKUP_EPOCH_MILLIS = longPreferencesKey("last_backup_epoch_millis")
        val BACKUP_REMINDER_DISMISSED_EPOCH_MILLIS = longPreferencesKey("backup_reminder_dismissed_epoch_millis")
    }

    override val state: Flow<LocalAppState> = context.localAppStateDataStore.data.map { prefs ->
        LocalAppState(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            lastBackupEpochMillis = prefs[Keys.LAST_BACKUP_EPOCH_MILLIS],
            backupReminderDismissedAtEpochMillis = prefs[Keys.BACKUP_REMINDER_DISMISSED_EPOCH_MILLIS]
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.localAppStateDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    override suspend fun recordBackupExported(epochMillis: Long) {
        context.localAppStateDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_EPOCH_MILLIS] = epochMillis
            prefs.remove(Keys.BACKUP_REMINDER_DISMISSED_EPOCH_MILLIS)
        }
    }

    override suspend fun dismissBackupReminder(epochMillis: Long) {
        context.localAppStateDataStore.edit { prefs ->
            prefs[Keys.BACKUP_REMINDER_DISMISSED_EPOCH_MILLIS] = epochMillis
        }
    }
}
