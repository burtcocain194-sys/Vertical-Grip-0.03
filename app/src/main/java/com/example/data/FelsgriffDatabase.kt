package com.example.data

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
import com.example.model.CareerCatalog
import com.example.model.CharacterSkills
import com.example.model.SkillType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "route_records")
data class RouteRecord(
    @PrimaryKey val routeId: String,
    val bestTimeMs: Long? = null,
    val bestFalls: Int? = null,
    val completedCount: Int = 0,
    val totalAttempts: Int = 0
)

@Entity(tableName = "career_characters")
data class CareerCharacterEntity(
    @PrimaryKey val characterId: String,
    val unlockedLevel: Int = 1,
    val completedLevels: Int = 0,
    val ausdauer: Float = 18f,
    val kraft: Float = 18f,
    val gelenkigkeit: Float = 18f,
    val mut: Float = 18f,
    val balance: Float = 18f,
    val griffkraft: Float = 18f,
    val konzentration: Float = 18f,
    val gewicht: Float = 72f,
    val muskelUnterarm: Float = 18f,
    val muskelOberarm: Float = 18f,
    val muskelOberschenkel: Float = 18f,
    val muskelWaden: Float = 18f,
    val muskelRumpf: Float = 18f,
    val fatKg: Float = 8.5f,
    val lastClimbedAtMs: Long = 0L,
    val vorstiegUnlocked: Boolean = false,
    val belayExamPassed: Boolean = false,
    val leadClipExamPassed: Boolean = false,
    val isActive: Boolean = false
) {
    fun toSkills(): CharacterSkills = CharacterSkills(
        ausdauer = ausdauer,
        kraft = (muskelUnterarm + muskelOberarm + muskelOberschenkel + muskelWaden + muskelRumpf) / 5f,
        gelenkigkeit = gelenkigkeit,
        mut = mut,
        balance = balance,
        griffkraft = griffkraft,
        konzentration = konzentration,
        gewicht = gewicht,
        muskelUnterarm = muskelUnterarm,
        muskelOberarm = muskelOberarm,
        muskelOberschenkel = muskelOberschenkel,
        muskelWaden = muskelWaden,
        muskelRumpf = muskelRumpf,
        fatKg = fatKg
    )
}

@Dao
interface RouteRecordDao {
    @Query("SELECT * FROM route_records")
    fun observeAll(): Flow<List<RouteRecord>>

    @Query("SELECT * FROM route_records WHERE routeId = :routeId LIMIT 1")
    suspend fun getByRouteId(routeId: String): RouteRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: RouteRecord)
}

@Dao
interface CareerDao {
    @Query("SELECT * FROM career_characters")
    fun observeAll(): Flow<List<CareerCharacterEntity>>

    @Query("SELECT * FROM career_characters WHERE characterId = :id LIMIT 1")
    suspend fun getById(id: String): CareerCharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CareerCharacterEntity)

    @Query("UPDATE career_characters SET isActive = (characterId = :activeId)")
    suspend fun setActive(activeId: String)
}

@Database(
    entities = [RouteRecord::class, CareerCharacterEntity::class],
    version = 5,
    exportSchema = false
)
abstract class FelsgriffDatabase : RoomDatabase() {
    abstract fun routeRecordDao(): RouteRecordDao
    abstract fun careerDao(): CareerDao

    companion object {
        @Volatile
        private var INSTANCE: FelsgriffDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS career_characters (
                        characterId TEXT NOT NULL PRIMARY KEY,
                        unlockedLevel INTEGER NOT NULL,
                        completedLevels INTEGER NOT NULL,
                        ausdauer REAL NOT NULL,
                        kraft REAL NOT NULL,
                        gelenkigkeit REAL NOT NULL,
                        mut REAL NOT NULL,
                        balance REAL NOT NULL,
                        griffkraft REAL NOT NULL,
                        konzentration REAL NOT NULL,
                        isActive INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE career_characters ADD COLUMN gewicht REAL NOT NULL DEFAULT 26.0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN vorstiegUnlocked INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE career_characters ADD COLUMN belayExamPassed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN leadClipExamPassed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE career_characters SET belayExamPassed = vorstiegUnlocked, leadClipExamPassed = vorstiegUnlocked")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE career_characters ADD COLUMN muskelUnterarm REAL NOT NULL DEFAULT 18.0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN muskelOberarm REAL NOT NULL DEFAULT 18.0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN muskelOberschenkel REAL NOT NULL DEFAULT 18.0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN muskelWaden REAL NOT NULL DEFAULT 18.0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN muskelRumpf REAL NOT NULL DEFAULT 18.0")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN fatKg REAL NOT NULL DEFAULT 8.5")
                db.execSQL("ALTER TABLE career_characters ADD COLUMN lastClimbedAtMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    UPDATE career_characters
                    SET muskelUnterarm = kraft,
                        muskelOberarm = kraft,
                        muskelOberschenkel = kraft,
                        muskelWaden = kraft,
                        muskelRumpf = kraft
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): FelsgriffDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FelsgriffDatabase::class.java,
                    "felsgriff_logbook.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class RouteProgressRepository(private val dao: RouteRecordDao) {
    val allRecords: Flow<List<RouteRecord>> = dao.observeAll()

    suspend fun recordAttempt(routeId: String) {
        val existing = dao.getByRouteId(routeId) ?: RouteRecord(routeId = routeId)
        dao.upsert(existing.copy(totalAttempts = existing.totalAttempts + 1))
    }

    suspend fun recordSummit(routeId: String, timeMs: Long, falls: Int): Boolean {
        val existing = dao.getByRouteId(routeId) ?: RouteRecord(routeId = routeId)
        val isNewBest = existing.bestTimeMs == null || timeMs < existing.bestTimeMs
        val updatedBestFalls = when {
            existing.bestFalls == null -> falls
            falls < existing.bestFalls -> falls
            else -> existing.bestFalls
        }
        dao.upsert(
            existing.copy(
                bestTimeMs = if (isNewBest) timeMs else existing.bestTimeMs,
                bestFalls = updatedBestFalls,
                completedCount = existing.completedCount + 1
            )
        )
        return isNewBest
    }
}

class CareerRepository(private val dao: CareerDao) {
    val allCharacters: Flow<List<CareerCharacterEntity>> = dao.observeAll()

    private fun entityWithSkills(
        existing: CareerCharacterEntity,
        skills: CharacterSkills,
        lastClimbedAtMs: Long = existing.lastClimbedAtMs
    ): CareerCharacterEntity = existing.copy(
        ausdauer = skills.ausdauer,
        kraft = skills.muscleAverage,
        gelenkigkeit = skills.gelenkigkeit,
        mut = skills.mut,
        balance = skills.balance,
        griffkraft = skills.griffkraft,
        konzentration = skills.konzentration,
        gewicht = skills.bodyWeightKg(),
        muskelUnterarm = skills.muskelUnterarm,
        muskelOberarm = skills.muskelOberarm,
        muskelOberschenkel = skills.muskelOberschenkel,
        muskelWaden = skills.muskelWaden,
        muskelRumpf = skills.muskelRumpf,
        fatKg = skills.fatKg,
        lastClimbedAtMs = lastClimbedAtMs
    )

    private fun defaultEntity(characterId: String, active: Boolean = false): CareerCharacterEntity {
        val base = CareerCatalog.characterById(characterId).baseSkills
        return CareerCharacterEntity(
            characterId = characterId,
            unlockedLevel = 1,
            completedLevels = 0,
            ausdauer = base.ausdauer,
            kraft = base.muscleAverage,
            gelenkigkeit = base.gelenkigkeit,
            mut = base.mut,
            balance = base.balance,
            griffkraft = base.griffkraft,
            konzentration = base.konzentration,
            gewicht = base.bodyWeightKg(),
            muskelUnterarm = base.muskelUnterarm,
            muskelOberarm = base.muskelOberarm,
            muskelOberschenkel = base.muskelOberschenkel,
            muskelWaden = base.muskelWaden,
            muskelRumpf = base.muskelRumpf,
            fatKg = base.fatKg,
            lastClimbedAtMs = System.currentTimeMillis(),
            vorstiegUnlocked = false,
            isActive = active
        )
    }

    suspend fun selectCharacter(characterId: String): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        val refreshed = applyDetraining(existing, System.currentTimeMillis())
        dao.upsert(refreshed.copy(isActive = true))
        dao.setActive(characterId)
        return refreshed.copy(isActive = true)
    }

    private fun applyDetraining(existing: CareerCharacterEntity, nowMs: Long): CareerCharacterEntity {
        if (existing.lastClimbedAtMs <= 0L) return existing.copy(lastClimbedAtMs = nowMs)
        val days = ((nowMs - existing.lastClimbedAtMs) / 86_400_000f).coerceAtLeast(0f)
        if (days <= 7f) return existing
        val decayed = existing.toSkills().applyDetraining(days)
        return entityWithSkills(existing, decayed, lastClimbedAtMs = nowMs)
    }

    suspend fun checkDetraining(characterId: String, nowMs: Long = System.currentTimeMillis()): Float {
        val existing = dao.getById(characterId) ?: return 0f
        if (existing.lastClimbedAtMs <= 0L) return 0f
        val days = ((nowMs - existing.lastClimbedAtMs) / 86_400_000f).coerceAtLeast(0f)
        if (days > 7f) {
            dao.upsert(applyDetraining(existing, nowMs))
            return days
        }
        return 0f
    }

    suspend fun completeCareerLevel(
        characterId: String,
        levelNumber: Int,
        grantFlatBonus: Boolean = true
    ): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        val nextUnlocked = maxOf(existing.unlockedLevel, (levelNumber + 1).coerceAtMost(5))
        val nextCompleted = maxOf(existing.completedLevels, levelNumber)
        val boosted = if (grantFlatBonus) existing.toSkills().addAll(2.8f) else existing.toSkills()
        val updated = entityWithSkills(existing, boosted, lastClimbedAtMs = System.currentTimeMillis())
            .copy(unlockedLevel = nextUnlocked, completedLevels = nextCompleted)
        dao.upsert(updated)
        return updated
    }

    suspend fun applySkillGain(characterId: String, skill: SkillType, amount: Float): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        val skills = existing.toSkills().add(skill, amount)
        val updated = entityWithSkills(existing, skills, lastClimbedAtMs = System.currentTimeMillis())
        dao.upsert(updated)
        return updated
    }

    suspend fun applyHolisticGain(characterId: String, amountEach: Float): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        val skills = existing.toSkills().addAll(amountEach)
        val updated = entityWithSkills(existing, skills, lastClimbedAtMs = System.currentTimeMillis())
        dao.upsert(updated)
        return updated
    }

    suspend fun applySkillGains(
        characterId: String,
        gains: Map<SkillType, Float>,
        muscleGains: Map<com.example.model.MuscleGroup, Float> = emptyMap(),
        fatDeltaKg: Float = 0f
    ): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        var skills = existing.toSkills()
        for ((skill, delta) in gains) {
            if (delta > 0f && skill != SkillType.KRAFT && skill != SkillType.GEWICHT) {
                skills = skills.add(skill, delta)
            } else if (delta > 0f && skill == SkillType.KRAFT && muscleGains.isEmpty()) {
                skills = skills.add(skill, delta)
            }
        }
        for ((group, delta) in muscleGains) {
            if (delta > 0f) {
                skills = skills.addMuscle(group, delta)
            }
        }
        if (fatDeltaKg != 0f) {
            skills = skills.adjustFat(fatDeltaKg)
        }
        val updated = entityWithSkills(existing, skills, lastClimbedAtMs = System.currentTimeMillis())
        dao.upsert(updated)
        return updated
    }

    suspend fun markBelayExamPassed(characterId: String): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        val boosted = existing.toSkills()
            .add(SkillType.MUT, 2.0f)
            .add(SkillType.KONZENTRATION, 2.5f)
        val bothPassed = true && existing.leadClipExamPassed
        val updated = existing.copy(
            belayExamPassed = true,
            vorstiegUnlocked = bothPassed || existing.vorstiegUnlocked,
            mut = boosted.mut,
            konzentration = boosted.konzentration
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun markLeadClipExamPassed(characterId: String): CareerCharacterEntity {
        val existing = dao.getById(characterId) ?: defaultEntity(characterId, active = true)
        val boosted = existing.toSkills()
            .add(SkillType.MUT, 2.5f)
            .add(SkillType.KONZENTRATION, 2.0f)
        val bothPassed = existing.belayExamPassed && true
        val updated = existing.copy(
            leadClipExamPassed = true,
            vorstiegUnlocked = bothPassed,
            mut = boosted.mut,
            konzentration = boosted.konzentration
        )
        dao.upsert(updated)
        return updated
    }

    suspend fun unlockVorstieg(characterId: String): CareerCharacterEntity =
        markBelayExamPassed(characterId)
}
