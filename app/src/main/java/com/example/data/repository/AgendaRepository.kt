package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.AgendaDao
import com.example.data.local.AgendaEntryEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.model.AgendaEntry
import com.example.model.FirestoreAgendaEntry
import com.example.notifications.ReminderScheduler
import com.example.widget.AgendaWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed interface CloudSyncStatus {
    data object Syncing : CloudSyncStatus
    data class Synced(val count: Int, val timestampMillis: Long = System.currentTimeMillis()) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

class AgendaRepository(
    private val db: FirebaseFirestore,
    private val dao: AgendaDao,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debe iniciar sesión con Google para sincronizar.")
    }

    private fun entriesCollection(userId: String) =
        db.collection("users").document(userId).collection("entries")

    fun observeLocalEntries(userId: String): Flow<List<AgendaEntry>> =
        dao.observeEntriesForUser(userId).map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeCloudSync(userId: String): Flow<CloudSyncStatus> = flow {
        if (auth.currentUser == null) {
            emit(CloudSyncStatus.Error("Modo local: inicia sesión con Google si deseas sincronizar."))
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "La sesión de Google cambió." }
        emit(CloudSyncStatus.Syncing)

        val path = "users/$uid/entries"
        entriesCollection(uid)
            .snapshots()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
            .collect { snapshot ->
                val remoteItems = snapshot.toObjects(
                    FirestoreAgendaEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.toDomain() }

                reconcileRemoteWithLocal(uid, remoteItems)
                pushPendingLocalChanges(uid)
                emit(CloudSyncStatus.Synced(remoteItems.size))
            }
    }

    private suspend fun reconcileRemoteWithLocal(userId: String, remoteEntries: List<AgendaEntry>) {
        val localRows = dao.getAllForUserOnce(userId)
        val localById = localRows.associateBy { it.id }
        val remoteIds = remoteEntries.map { it.id }.toSet()

        val toUpsert = remoteEntries.mapNotNull { remote ->
            val existingLocal = localById[remote.id]
            if (existingLocal != null && existingLocal.pendingSync) {
                null // Keep local unsynced changes until pushed
            } else {
                AgendaEntryEntity.fromDomain(remote, pendingSync = false, deletedLocally = false)
            }
        }
        if (toUpsert.isNotEmpty()) {
            dao.upsertAll(toUpsert)
        }

        val deletedInCloud = localRows
            .filter { !it.pendingSync && !it.deletedLocally && it.id !in remoteIds }
            .map { it.id }
        if (deletedInCloud.isNotEmpty()) {
            dao.hardDeleteByIds(deletedInCloud)
            deletedInCloud.forEach { ReminderScheduler.cancelForEntry(appContext, it) }
        }
        AgendaWidgetProvider.notifyAllWidgets(appContext)
    }

    suspend fun syncPendingToCloud(userId: String): Result<Int> {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val pushed = pushPendingLocalChanges(uid)
            val remoteSnapshot = entriesCollection(uid).get().await()
            val remoteItems = remoteSnapshot.toObjects(
                FirestoreAgendaEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { it.toDomain() }
            reconcileRemoteWithLocal(uid, remoteItems)
            Result.success(pushed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/entries")
            Result.failure(e)
        }
    }

    private suspend fun pushPendingLocalChanges(userId: String): Int {
        val pending = dao.getPendingSyncForUser(userId)
        var syncedCount = 0
        for (entity in pending) {
            if (entity.deletedLocally) {
                val res = deleteRemoteOnly(userId, entity.id)
                if (res.isSuccess) {
                    dao.hardDeleteById(entity.id)
                    syncedCount++
                }
            } else {
                val res = upsertRemoteOnly(userId, entity.toDomain())
                if (res.isSuccess) {
                    dao.upsert(entity.copy(pendingSync = false))
                    syncedCount++
                }
            }
        }
        return syncedCount
    }

    suspend fun saveEntry(
        entry: AgendaEntry,
        isNew: Boolean,
        notificationsEnabled: Boolean
    ): Result<AgendaEntry> {
        val sanitized = entry.copy(
            id = if (isNew || entry.id.isBlank()) UUID.randomUUID().toString() else entry.id,
            title = entry.title.trim().take(160),
            description = entry.description.trim().take(1200),
            caseNumber = entry.caseNumber.trim().take(80),
            legalSubject = entry.legalSubject.trim().take(120),
            courtOrLocation = entry.courtOrLocation.trim().take(160),
            clientName = entry.clientName.trim().take(160),
            clientPhone = entry.clientPhone.trim().take(40),
            updatedAtMillis = System.currentTimeMillis(),
            pendingSync = true
        )

        val localEntity = AgendaEntryEntity.fromDomain(sanitized, pendingSync = true, deletedLocally = false)
        dao.upsert(localEntity)
        ReminderScheduler.scheduleForEntry(appContext, sanitized, notificationsEnabled)
        AgendaWidgetProvider.notifyAllWidgets(appContext)

        if (auth.currentUser == null) {
            dao.upsert(localEntity.copy(pendingSync = false))
            return Result.success(sanitized.copy(pendingSync = false))
        }

        val remoteResult = upsertRemoteOnly(sanitized.userId, sanitized)
        return if (remoteResult.isSuccess) {
            dao.upsert(localEntity.copy(pendingSync = false))
            Result.success(sanitized.copy(pendingSync = false))
        } else {
            // Local Room write already succeeded; surface cloud sync failure non-fatally
            Result.failure(remoteResult.exceptionOrNull() ?: Exception("Pendiente de sincronización"))
        }
    }

    suspend fun toggleCompleted(
        entry: AgendaEntry,
        completed: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val updated = entry.copy(
            completed = completed,
            updatedAtMillis = System.currentTimeMillis(),
            pendingSync = true
        )
        val entity = AgendaEntryEntity.fromDomain(updated, pendingSync = true, deletedLocally = false)
        dao.upsert(entity)
        ReminderScheduler.scheduleForEntry(appContext, updated, notificationsEnabled)
        AgendaWidgetProvider.notifyAllWidgets(appContext)

        if (auth.currentUser == null) {
            dao.upsert(entity.copy(pendingSync = false))
            return Result.success(Unit)
        }

        val docPath = "users/${entry.userId}/entries/${entry.id}"
        return try {
            val uid = requireUserId()
            check(uid == entry.userId)
            val docRef = entriesCollection(uid).document(entry.id)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(buildCreatePayload(uid, updated)).await()
            }
            dao.upsert(entity.copy(pendingSync = false))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(entry: AgendaEntry): Result<Unit> {
        ReminderScheduler.cancelForEntry(appContext, entry.id)
        val localExisting = dao.getById(entry.id)
        if (auth.currentUser == null) {
            dao.hardDeleteById(entry.id)
            AgendaWidgetProvider.notifyAllWidgets(appContext)
            return Result.success(Unit)
        }
        if (localExisting != null) {
            dao.upsert(localExisting.copy(deletedLocally = true, pendingSync = true))
        }
        AgendaWidgetProvider.notifyAllWidgets(appContext)
        val remoteResult = deleteRemoteOnly(entry.userId, entry.id)
        if (remoteResult.isSuccess) {
            dao.hardDeleteById(entry.id)
        }
        return remoteResult
    }

    private suspend fun upsertRemoteOnly(userId: String, entry: AgendaEntry): Result<Unit> {
        val docPath = "users/$userId/entries/${entry.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuario no coincide con la sesión activa." }
            require(entry.title.isNotBlank()) { "El título no puede estar vacío." }

            val docRef = entriesCollection(uid).document(entry.id)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(buildCreatePayload(uid, entry)).await()
            } else {
                docRef.update(buildUpdatePayload(entry)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AgendaRepository", "Cloud upsert deferred for ${entry.id}: ${e.message}")
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteRemoteOnly(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/entries/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            entriesCollection(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun buildCreatePayload(uid: String, entry: AgendaEntry): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to entry.title.take(160),
        "description" to entry.description.take(1200),
        "category" to entry.category.firestoreValue,
        "entryType" to entry.entryType.firestoreValue,
        "caseNumber" to entry.caseNumber.take(80),
        "legalSubject" to entry.legalSubject.take(120),
        "courtOrLocation" to entry.courtOrLocation.take(160),
        "clientName" to entry.clientName.take(160),
        "clientPhone" to entry.clientPhone.take(40),
        "dateEpochDay" to entry.dateEpochDay,
        "timeMinutes" to entry.timeMinutes.toLong(),
        "reminderMinutesBefore" to entry.reminderMinutesBefore.toLong(),
        "completed" to entry.completed,
        "urgent" to entry.urgent,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildUpdatePayload(entry: AgendaEntry): Map<String, Any> = mapOf(
        "title" to entry.title.take(160),
        "description" to entry.description.take(1200),
        "category" to entry.category.firestoreValue,
        "entryType" to entry.entryType.firestoreValue,
        "caseNumber" to entry.caseNumber.take(80),
        "legalSubject" to entry.legalSubject.take(120),
        "courtOrLocation" to entry.courtOrLocation.take(160),
        "clientName" to entry.clientName.take(160),
        "clientPhone" to entry.clientPhone.take(40),
        "dateEpochDay" to entry.dateEpochDay,
        "timeMinutes" to entry.timeMinutes.toLong(),
        "reminderMinutesBefore" to entry.reminderMinutesBefore.toLong(),
        "completed" to entry.completed,
        "urgent" to entry.urgent,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
