package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.data.InitialLeaveSeedData
import com.example.data.TnHolidayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class TnHolidayEntity(
  val id: String,
  val dateIso: String,
  val dayOfWeek: String,
  val nameEnglish: String,
  val nameTamil: String,
  val isRestrictedHoliday: Boolean,
  val monthNameTamil: String,
  val sourceOrigin: String = "TN Govt G.O. (Public Misc. Dept)",
  val syncedAtEpochMillis: Long = System.currentTimeMillis()
) {
  fun toDomainModel(): TnHolidayItem = TnHolidayItem(
    dateIso = dateIso,
    dayOfWeek = dayOfWeek,
    nameEnglish = nameEnglish,
    nameTamil = nameTamil,
    isRestrictedHoliday = isRestrictedHoliday,
    monthNameTamil = monthNameTamil
  )

  companion object {
    fun canonicalId(dateIso: String, isRestrictedHoliday: Boolean): String {
      val typePrefix = if (isRestrictedHoliday) "RH" else "GH"
      return "${typePrefix}_$dateIso"
    }

    fun fromDomainModel(
      item: TnHolidayItem,
      sourceOrigin: String = "TN Govt G.O. (Public Misc. Dept)",
      syncedAt: Long = System.currentTimeMillis()
    ): TnHolidayEntity {
      return TnHolidayEntity(
        id = canonicalId(item.dateIso, item.isRestrictedHoliday),
        dateIso = item.dateIso,
        dayOfWeek = item.dayOfWeek,
        nameEnglish = item.nameEnglish,
        nameTamil = item.nameTamil,
        isRestrictedHoliday = item.isRestrictedHoliday,
        monthNameTamil = item.monthNameTamil,
        sourceOrigin = sourceOrigin,
        syncedAtEpochMillis = syncedAt
      )
    }

    /**
     * Merges two entries on the same (dateIso, isRestrictedHoliday) slot so Remote Config /
     * generic API updates never overwrite authoritative bilingual TN G.O. seed names.
     */
    fun mergePreferRicher(existing: TnHolidayEntity, incoming: TnHolidayEntity): TnHolidayEntity {
      val cleanExistingEn = stripGenericSuffix(existing.nameEnglish)
      val cleanIncomingEn = stripGenericSuffix(incoming.nameEnglish)

      val existingIsSeedOrOfficialGo = existing.sourceOrigin.contains("G.O.", ignoreCase = true) ||
        existing.sourceOrigin.contains("Seed", ignoreCase = true) ||
        existing.sourceOrigin.contains("TN RL List", ignoreCase = true)
      val incomingIsExplicitOverride = incoming.sourceOrigin.contains("Override", ignoreCase = true) ||
        incoming.sourceOrigin.contains("Custom", ignoreCase = true) ||
        incoming.sourceOrigin.contains("Local", ignoreCase = true)

      val bestEnglish = when {
        incomingIsExplicitOverride && cleanIncomingEn.isNotBlank() -> incoming.nameEnglish
        cleanExistingEn.equals(cleanIncomingEn, ignoreCase = true) -> {
          // Prefer whichever has cleaner specific wording (e.g. without generic "(TN Govt Public Holiday)")
          if (cleanExistingEn.length >= cleanIncomingEn.length) existing.nameEnglish else cleanIncomingEn
        }
        existingIsSeedOrOfficialGo && cleanExistingEn.contains("/") -> existing.nameEnglish
        existingIsSeedOrOfficialGo && !cleanIncomingEn.contains("/") &&
          !cleanIncomingEn.contains(cleanExistingEn, ignoreCase = true) &&
          cleanExistingEn.length >= 4 -> existing.nameEnglish
        cleanIncomingEn.length > cleanExistingEn.length + 4 && !incoming.nameEnglish.contains("(TN ") -> incoming.nameEnglish
        else -> if (cleanExistingEn.isNotBlank()) existing.nameEnglish else incoming.nameEnglish
      }

      val existingHasTamil = existing.nameTamil.any { it in '\u0B80'..'\u0BFF' }
      val incomingHasTamil = incoming.nameTamil.any { it in '\u0B80'..'\u0BFF' }
      val bestTamil = when {
        existingHasTamil && incomingHasTamil ->
          if (existing.nameTamil.length >= incoming.nameTamil.length) existing.nameTamil else incoming.nameTamil
        existingHasTamil -> existing.nameTamil
        incomingHasTamil -> incoming.nameTamil
        else -> incoming.nameTamil.ifBlank { existing.nameTamil }
      }

      val bestMonthTamil = existing.monthNameTamil.ifBlank { incoming.monthNameTamil }
      val latestEpoch = maxOf(existing.syncedAtEpochMillis, incoming.syncedAtEpochMillis)
      val preferredSource = if (incomingIsExplicitOverride) incoming.sourceOrigin else existing.sourceOrigin

      return existing.copy(
        id = canonicalId(existing.dateIso, existing.isRestrictedHoliday),
        nameEnglish = bestEnglish,
        nameTamil = bestTamil,
        monthNameTamil = bestMonthTamil,
        sourceOrigin = preferredSource,
        syncedAtEpochMillis = latestEpoch
      )
    }

    private fun stripGenericSuffix(raw: String): String {
      return raw
        .replace("(TN Govt Public Holiday)", "", ignoreCase = true)
        .replace("(TN Restricted Holiday)", "", ignoreCase = true)
        .replace("(Notified TN RH)", "", ignoreCase = true)
        .replace("(RH)", "", ignoreCase = true)
        .replace("(GH)", "", ignoreCase = true)
        .trim()
    }
  }
}

interface TnHolidayDao {
  fun observeAllHolidays(): Flow<List<TnHolidayEntity>>
  suspend fun getAllHolidaysOnce(): List<TnHolidayEntity>
  suspend fun getHolidayCount(): Int
  suspend fun upsertHolidays(items: List<TnHolidayEntity>)
  suspend fun upsertSingleHoliday(item: TnHolidayEntity)
  suspend fun deleteHolidayById(id: String)
}

/**
 * Lightweight, zero-KSP native Android SQLite cache preserving the exact `tn_medleave_holidays.db`
 * file and `tn_holidays` table schema for seamless local caching of synced TN Govt holidays.
 */
class TnHolidayDatabase private constructor(context: Context) {

  private val openHelper = HolidaySqliteOpenHelper(context.applicationContext)
  private val daoInstance: TnHolidayDao = SqliteTnHolidayDao(openHelper)

  fun holidayDao(): TnHolidayDao = daoInstance

  private class HolidaySqliteOpenHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
      db.execSQL(CREATE_TABLE_SQL)
    }

    override fun onOpen(db: SQLiteDatabase) {
      super.onOpen(db)
      if (!db.isReadOnly) {
        db.execSQL(CREATE_TABLE_SQL)
      }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
      db.execSQL(CREATE_TABLE_SQL)
      // Preserve existing rows and deduplicate legacy multi-ID entries in-place when upgrading
    }
  }

  private class SqliteTnHolidayDao(
    private val helper: HolidaySqliteOpenHelper
  ) : TnHolidayDao {

    private val lock = Any()
    private val holidaysState = MutableStateFlow<List<TnHolidayEntity>>(emptyList())
    @Volatile
    private var initializedFromDisk = false

    private fun readRawEntitiesFromDbSync(db: SQLiteDatabase): List<TnHolidayEntity> {
      val result = mutableListOf<TnHolidayEntity>()
      db.query(
        TABLE_NAME,
        arrayOf(
          "id",
          "dateIso",
          "dayOfWeek",
          "nameEnglish",
          "nameTamil",
          "isRestrictedHoliday",
          "monthNameTamil",
          "sourceOrigin",
          "syncedAtEpochMillis"
        ),
        null,
        null,
        null,
        null,
        "dateIso ASC"
      ).use { cursor ->
        while (cursor.moveToNext()) {
          result.add(
            TnHolidayEntity(
              id = cursor.getString(0),
              dateIso = cursor.getString(1),
              dayOfWeek = cursor.getString(2),
              nameEnglish = cursor.getString(3),
              nameTamil = cursor.getString(4),
              isRestrictedHoliday = cursor.getInt(5) != 0,
              monthNameTamil = cursor.getString(6),
              sourceOrigin = cursor.getString(7),
              syncedAtEpochMillis = cursor.getLong(8)
            )
          )
        }
      }
      return result
    }

    /**
     * Repairs legacy `tn_holidays` databases that stored multiple primary keys per date+type
     * (e.g., `GH_2026-12-25_Christmas` + `GH_2026-12-25_Christmas_(TN_Go`) and removes known
     * stale default-RC conflicting rows (`2026-11-09` RC bridge, `2027-01-14` Bhogi RH vs Pongal GH,
     * `2027-01-17` duplicate Uzhavar Thirunal GH).
     */
    private fun deduplicateAndCanonicalizeTableIfNeededSync(db: SQLiteDatabase, rows: List<TnHolidayEntity>): List<TnHolidayEntity> {
      val staleRcConflicts = rows.filter { row ->
        (row.dateIso == "2026-11-09" && row.isRestrictedHoliday && row.nameEnglish.contains("Deepavali Non-bu", ignoreCase = true)) ||
          (row.dateIso == "2027-01-14" && row.isRestrictedHoliday && row.nameEnglish.contains("Bhogi", ignoreCase = true)) ||
          (row.dateIso == "2027-01-17" && !row.isRestrictedHoliday && row.nameEnglish.contains("Uzhavar Thirunal", ignoreCase = true))
      }

      val filteredRows = rows.filterNot { it in staleRcConflicts }
      val grouped = linkedMapOf<String, TnHolidayEntity>()
      var needsRewrite = staleRcConflicts.isNotEmpty()

      filteredRows.forEach { entity ->
        val canonId = TnHolidayEntity.canonicalId(entity.dateIso, entity.isRestrictedHoliday)
        if (entity.id != canonId) {
          needsRewrite = true
        }
        val current = grouped[canonId]
        grouped[canonId] = if (current == null) {
          entity.copy(id = canonId)
        } else {
          needsRewrite = true
          TnHolidayEntity.mergePreferRicher(current, entity).copy(id = canonId)
        }
      }

      val cleanList = grouped.values.sortedBy { it.dateIso }
      if (needsRewrite && !db.isReadOnly) {
        db.beginTransaction()
        try {
          db.delete(TABLE_NAME, null, null)
          cleanList.forEach { item ->
            db.insertWithOnConflict(
              TABLE_NAME,
              null,
              item.toContentValues(),
              SQLiteDatabase.CONFLICT_REPLACE
            )
          }
          db.setTransactionSuccessful()
        } finally {
          db.endTransaction()
        }
      }
      return cleanList
    }

    private fun readAllSortedSync(): List<TnHolidayEntity> {
      synchronized(lock) {
        val db = helper.writableDatabase
        val raw = readRawEntitiesFromDbSync(db)
        val clean = deduplicateAndCanonicalizeTableIfNeededSync(db, raw)
        initializedFromDisk = true
        return clean
      }
    }

    private fun refreshStateSync(): List<TnHolidayEntity> {
      val rows = readAllSortedSync()
      holidaysState.value = rows
      return rows
    }

    override fun observeAllHolidays(): Flow<List<TnHolidayEntity>> {
      if (!initializedFromDisk) {
        runCatching { refreshStateSync() }
      }
      return holidaysState.asStateFlow()
    }

    override suspend fun getAllHolidaysOnce(): List<TnHolidayEntity> = withContext(Dispatchers.IO) {
      refreshStateSync()
    }

    override suspend fun getHolidayCount(): Int = withContext(Dispatchers.IO) {
      synchronized(lock) {
        val db = helper.readableDatabase
        db.rawQuery("SELECT COUNT(*) FROM $TABLE_NAME", null).use { cursor ->
          if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
      }
    }

    override suspend fun upsertHolidays(items: List<TnHolidayEntity>) = withContext(Dispatchers.IO) {
      if (items.isEmpty()) return@withContext
      synchronized(lock) {
        val db = helper.writableDatabase
        val existingById = deduplicateAndCanonicalizeTableIfNeededSync(db, readRawEntitiesFromDbSync(db))
          .associateBy { it.id }
          .toMutableMap()

        db.beginTransaction()
        try {
          items.forEach { rawItem ->
            val canonId = TnHolidayEntity.canonicalId(rawItem.dateIso, rawItem.isRestrictedHoliday)
            val canonicalIncoming = rawItem.copy(id = canonId)
            val prev = existingById[canonId]
            val merged = if (prev != null) {
              TnHolidayEntity.mergePreferRicher(prev, canonicalIncoming)
            } else {
              canonicalIncoming
            }
            existingById[canonId] = merged
            db.insertWithOnConflict(
              TABLE_NAME,
              null,
              merged.toContentValues(),
              SQLiteDatabase.CONFLICT_REPLACE
            )
          }
          db.setTransactionSuccessful()
        } finally {
          db.endTransaction()
        }
      }
      refreshStateSync()
      Unit
    }

    override suspend fun upsertSingleHoliday(item: TnHolidayEntity) = withContext(Dispatchers.IO) {
      upsertHolidays(listOf(item))
    }

    override suspend fun deleteHolidayById(id: String) = withContext(Dispatchers.IO) {
      synchronized(lock) {
        val db = helper.writableDatabase
        db.delete(TABLE_NAME, "id = ?", arrayOf(id))
      }
      refreshStateSync()
      Unit
    }

    private fun TnHolidayEntity.toContentValues(): ContentValues = ContentValues().apply {
      put("id", id)
      put("dateIso", dateIso)
      put("dayOfWeek", dayOfWeek)
      put("nameEnglish", nameEnglish)
      put("nameTamil", nameTamil)
      put("isRestrictedHoliday", if (isRestrictedHoliday) 1 else 0)
      put("monthNameTamil", monthNameTamil)
      put("sourceOrigin", sourceOrigin)
      put("syncedAtEpochMillis", syncedAtEpochMillis)
    }
  }

  companion object {
    private const val DB_NAME = "tn_medleave_holidays.db"
    private const val DB_VERSION = 2
    private const val TABLE_NAME = "tn_holidays"

    private const val CREATE_TABLE_SQL = """
      CREATE TABLE IF NOT EXISTS tn_holidays (
        id TEXT NOT NULL PRIMARY KEY,
        dateIso TEXT NOT NULL,
        dayOfWeek TEXT NOT NULL,
        nameEnglish TEXT NOT NULL,
        nameTamil TEXT NOT NULL,
        isRestrictedHoliday INTEGER NOT NULL,
        monthNameTamil TEXT NOT NULL,
        sourceOrigin TEXT NOT NULL,
        syncedAtEpochMillis INTEGER NOT NULL
      )
    """

    @Volatile
    private var INSTANCE: TnHolidayDatabase? = null

    fun getInstance(context: Context): TnHolidayDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: TnHolidayDatabase(context.applicationContext).also { INSTANCE = it }
      }
    }
  }
}

class LocalHolidayRepository(private val dao: TnHolidayDao) {

  val allHolidaysFlow: Flow<List<TnHolidayEntity>> = dao.observeAllHolidays()

  val domainHolidaysFlow: Flow<Pair<List<TnHolidayItem>, List<TnHolidayItem>>> =
    dao.observeAllHolidays().map { entities ->
      syncEntitiesIntoInMemoryKnowledgeBase(entities)
      val gh = entities.filter { !it.isRestrictedHoliday }.distinctBy { it.dateIso }.map { it.toDomainModel() }
      val rh = entities.filter { it.isRestrictedHoliday }.distinctBy { it.dateIso }.map { it.toDomainModel() }
      Pair(gh, rh)
    }

  suspend fun ensureSeededWithDefaultsIfEmpty(): Int {
    val allExisting = dao.getAllHolidaysOnce()
    val has2026 = allExisting.any { it.dateIso.startsWith("2026-") }
    val has2027 = allExisting.any { it.dateIso.startsWith("2027-") }
    if (has2026 && has2027) {
      refreshInMemoryCacheFromRoom()
      return 0
    }
    val now = System.currentTimeMillis()
    val seedEntities = buildList {
      if (!has2026) {
        InitialLeaveSeedData.defaultGovtPublicHolidays2026.forEach { gh ->
          add(
            TnHolidayEntity.fromDomainModel(
              item = gh,
              sourceOrigin = "TN Public (Misc) Dept G.O. 2026",
              syncedAt = now
            )
          )
        }
        InitialLeaveSeedData.defaultRestrictedHolidays2026.forEach { rh ->
          add(
            TnHolidayEntity.fromDomainModel(
              item = rh,
              sourceOrigin = "TN RL List 2026 Notification",
              syncedAt = now
            )
          )
        }
      }
      if (!has2027) {
        com.example.domain.TnHolidays2027Catalog.defaultGovtPublicHolidays2027.forEach { gh27 ->
          add(
            TnHolidayEntity.fromDomainModel(
              item = gh27,
              sourceOrigin = "TN Public (Misc) Dept G.O. 2027",
              syncedAt = now
            )
          )
        }
        com.example.domain.TnHolidays2027Catalog.defaultRestrictedHolidays2027.forEach { rh27 ->
          add(
            TnHolidayEntity.fromDomainModel(
              item = rh27,
              sourceOrigin = "TN RL List 2027 Notification",
              syncedAt = now
            )
          )
        }
      }
    }
    if (seedEntities.isNotEmpty()) {
      dao.upsertHolidays(seedEntities)
    }
    refreshInMemoryCacheFromRoom()
    return seedEntities.size
  }

  suspend fun upsertSyncedHolidays(items: List<TnHolidayEntity>) {
    if (items.isNotEmpty()) {
      dao.upsertHolidays(items)
      refreshInMemoryCacheFromRoom()
    }
  }

  suspend fun addCustomOrLocalHoliday(item: TnHolidayItem, sourceOrigin: String) {
    val entity = TnHolidayEntity.fromDomainModel(
      item = item,
      sourceOrigin = sourceOrigin,
      syncedAt = System.currentTimeMillis()
    )
    dao.upsertSingleHoliday(entity)
    refreshInMemoryCacheFromRoom()
  }

  suspend fun refreshInMemoryCacheFromRoom() {
    val all = dao.getAllHolidaysOnce()
    syncEntitiesIntoInMemoryKnowledgeBase(all)
  }

  private fun syncEntitiesIntoInMemoryKnowledgeBase(all: List<TnHolidayEntity>) {
    if (all.isNotEmpty()) {
      val gh2026 = all
        .filter { !it.isRestrictedHoliday && it.dateIso.startsWith("2026-") }
        .distinctBy { it.dateIso }
        .map { it.toDomainModel() }
      val rh2026 = all
        .filter { it.isRestrictedHoliday && it.dateIso.startsWith("2026-") }
        .distinctBy { it.dateIso }
        .map { it.toDomainModel() }
      if (gh2026.isNotEmpty() || rh2026.isNotEmpty()) {
        InitialLeaveSeedData.updateLiveHolidayCache(ghList = gh2026, rhList = rh2026)
      }

      val gh2027Plus = all
        .filter { !it.isRestrictedHoliday && it.dateIso >= "2027-01-01" }
        .distinctBy { it.dateIso }
        .map { it.toDomainModel() }
      val rh2027Plus = all
        .filter { it.isRestrictedHoliday && it.dateIso >= "2027-01-01" }
        .distinctBy { it.dateIso }
        .map { it.toDomainModel() }
      if (gh2027Plus.isNotEmpty() || rh2027Plus.isNotEmpty()) {
        com.example.domain.TnHolidays2027Catalog.updateLiveHolidayCache2027(
          ghList2027Plus = gh2027Plus,
          rhList2027Plus = rh2027Plus
        )
      }
    }
  }
}
