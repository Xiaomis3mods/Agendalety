package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.example.model.EntryType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "agenda_entries")
data class AgendaEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val category: String,
    val entryType: String,
    val caseNumber: String,
    val legalSubject: String = "",
    val courtOrLocation: String,
    val clientName: String = "",
    val clientPhone: String = "",
    val dateEpochDay: Long,
    val timeMinutes: Int,
    val reminderMinutesBefore: Int,
    val completed: Boolean,
    val urgent: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pendingSync: Boolean = false,
    val deletedLocally: Boolean = false
) {
    fun toDomain(): AgendaEntry = AgendaEntry(
        id = id,
        userId = userId,
        title = title,
        description = description,
        category = EntryCategory.fromRaw(category),
        entryType = EntryType.fromRaw(entryType),
        caseNumber = caseNumber,
        legalSubject = legalSubject,
        courtOrLocation = courtOrLocation,
        clientName = clientName,
        clientPhone = clientPhone,
        dateEpochDay = dateEpochDay,
        timeMinutes = timeMinutes,
        reminderMinutesBefore = reminderMinutesBefore,
        completed = completed,
        urgent = urgent,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        pendingSync = pendingSync
    )

    companion object {
        fun fromDomain(
            entry: AgendaEntry,
            pendingSync: Boolean = entry.pendingSync,
            deletedLocally: Boolean = false
        ): AgendaEntryEntity = AgendaEntryEntity(
            id = entry.id,
            userId = entry.userId,
            title = entry.title,
            description = entry.description,
            category = entry.category.firestoreValue,
            entryType = entry.entryType.firestoreValue,
            caseNumber = entry.caseNumber,
            legalSubject = entry.legalSubject,
            courtOrLocation = entry.courtOrLocation,
            clientName = entry.clientName,
            clientPhone = entry.clientPhone,
            dateEpochDay = entry.dateEpochDay,
            timeMinutes = entry.timeMinutes,
            reminderMinutesBefore = entry.reminderMinutesBefore,
            completed = entry.completed,
            urgent = entry.urgent,
            createdAtMillis = entry.createdAtMillis,
            updatedAtMillis = entry.updatedAtMillis,
            pendingSync = pendingSync,
            deletedLocally = deletedLocally
        )
    }
}

@Dao
interface AgendaDao {
    @Query(
        "SELECT * FROM agenda_entries " +
            "WHERE userId = :userId AND deletedLocally = 0 " +
            "ORDER BY completed ASC, dateEpochDay ASC, timeMinutes ASC"
    )
    fun observeEntriesForUser(userId: String): Flow<List<AgendaEntryEntity>>

    @Query("SELECT * FROM agenda_entries WHERE userId = :userId")
    suspend fun getAllForUserOnce(userId: String): List<AgendaEntryEntity>

    @Query("SELECT * FROM agenda_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AgendaEntryEntity?

    @Query("UPDATE agenda_entries SET userId = :accountId, pendingSync = 1, deletedLocally = 0 WHERE userId = :guestId")
    suspend fun transferGuestEntriesToAccount(guestId: String, accountId: String): Int

    @Query("SELECT * FROM agenda_entries WHERE userId = :userId AND pendingSync = 1")
    suspend fun getPendingSyncForUser(userId: String): List<AgendaEntryEntity>

    @Query("SELECT * FROM agenda_entries WHERE deletedLocally = 0 AND completed = 0 AND reminderMinutesBefore >= 0")
    suspend fun getAllActiveReminders(): List<AgendaEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AgendaEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<AgendaEntryEntity>)

    @Query("DELETE FROM agenda_entries WHERE id = :id")
    suspend fun hardDeleteById(id: String)

    @Query("DELETE FROM agenda_entries WHERE id IN (:ids)")
    suspend fun hardDeleteByIds(ids: List<String>)
}

@Database(entities = [AgendaEntryEntity::class], version = 2, exportSchema = false)
abstract class AgendaDatabase : RoomDatabase() {
    abstract fun agendaDao(): AgendaDao

    companion object {
        @Volatile
        private var INSTANCE: AgendaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE agenda_entries ADD COLUMN legalSubject TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE agenda_entries ADD COLUMN clientName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE agenda_entries ADD COLUMN clientPhone TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AgendaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AgendaDatabase::class.java,
                    "agenda_legal_db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
