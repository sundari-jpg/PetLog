package com.example.petlog

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.firebase.auth.FirebaseAuth

class PetDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "petlog.db"
        private const val DATABASE_VERSION = 6

        // Tabel hewan
        private const val TABLE_PETS = "pets"
        private const val COLUMN_ID = "id"
        private const val COLUMN_NAME = "name"
        private const val COLUMN_TYPE = "type"
        private const val COLUMN_BREED = "breed"
        private const val COLUMN_AGE = "age"
        private const val COLUMN_AGE_UNIT = "age_unit"
        private const val COLUMN_GENDER = "gender"
        private const val COLUMN_NOTES = "notes"
        private const val COLUMN_PHOTO_PATH = "photo_path"

        // Tabel kesehatan
        private const val TABLE_HEALTH = "health_records"
        private const val COLUMN_HEALTH_ID = "id"
        private const val COLUMN_PET_ID = "pet_id"
        private const val COLUMN_RECORD_TYPE = "record_type"
        private const val COLUMN_RECORD_DATE = "record_date"
        private const val COLUMN_VET_NAME = "vet_name"
        private const val COLUMN_HEALTH_NOTES = "notes"

        // Tabel jadwal
        private const val TABLE_SCHEDULES = "care_schedules"
        private const val COLUMN_SCHEDULE_ID = "id"
        private const val COLUMN_SCHEDULE_PET_ID = "pet_id"
        private const val COLUMN_SCHEDULE_TITLE = "title"
        private const val COLUMN_SCHEDULE_DATE = "schedule_date"
        private const val COLUMN_SCHEDULE_TIME = "schedule_time"
        private const val COLUMN_SCHEDULE_NOTES = "notes"

        // Identitas pemilik data Firebase
        private const val COLUMN_OWNER_UID = "owner_uid"
    }

    // ==========================================
    // DATABASE CREATION
    // ==========================================

    override fun onCreate(db: SQLiteDatabase) {
        createPetTable(db)
        createHealthTable(db)
        createCareScheduleTable(db)
    }

    private fun createPetTable(
        db: SQLiteDatabase,
        includeOwnerUid: Boolean = true
    ) {
        val ownerColumn = if (includeOwnerUid) {
            ", $COLUMN_OWNER_UID TEXT NOT NULL"
        } else {
            ""
        }

        val createTable = """
            CREATE TABLE $TABLE_PETS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_NAME TEXT NOT NULL,
                $COLUMN_TYPE TEXT NOT NULL,
                $COLUMN_BREED TEXT NOT NULL,
                $COLUMN_AGE INTEGER NOT NULL,
                $COLUMN_AGE_UNIT TEXT NOT NULL DEFAULT 'Tahun',
                $COLUMN_GENDER TEXT NOT NULL,
                $COLUMN_NOTES TEXT,
                $COLUMN_PHOTO_PATH TEXT NOT NULL DEFAULT ''
                $ownerColumn
            )
        """.trimIndent()

        db.execSQL(createTable)
    }

    private fun createHealthTable(
        db: SQLiteDatabase,
        includeOwnerUid: Boolean = true
    ) {
        val ownerColumn = if (includeOwnerUid) {
            ", $COLUMN_OWNER_UID TEXT NOT NULL"
        } else {
            ""
        }

        val createTable = """
            CREATE TABLE $TABLE_HEALTH (
                $COLUMN_HEALTH_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_PET_ID INTEGER NOT NULL,
                $COLUMN_RECORD_TYPE TEXT NOT NULL,
                $COLUMN_RECORD_DATE TEXT NOT NULL,
                $COLUMN_VET_NAME TEXT,
                $COLUMN_HEALTH_NOTES TEXT
                $ownerColumn
            )
        """.trimIndent()

        db.execSQL(createTable)
    }

    private fun createCareScheduleTable(
        db: SQLiteDatabase,
        includeOwnerUid: Boolean = true
    ) {
        val ownerColumn = if (includeOwnerUid) {
            ", $COLUMN_OWNER_UID TEXT NOT NULL"
        } else {
            ""
        }

        val createTable = """
            CREATE TABLE $TABLE_SCHEDULES (
                $COLUMN_SCHEDULE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_SCHEDULE_PET_ID INTEGER NOT NULL,
                $COLUMN_SCHEDULE_TITLE TEXT NOT NULL,
                $COLUMN_SCHEDULE_DATE TEXT NOT NULL,
                $COLUMN_SCHEDULE_TIME TEXT NOT NULL,
                $COLUMN_SCHEDULE_NOTES TEXT
                $ownerColumn
            )
        """.trimIndent()

        db.execSQL(createTable)
    }

    // ==========================================
    // DATABASE MIGRATION
    // ==========================================

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

        if (oldVersion < 2) {
            db.execSQL(
                """
                ALTER TABLE $TABLE_PETS
                ADD COLUMN $COLUMN_AGE_UNIT TEXT NOT NULL DEFAULT 'Tahun'
                """.trimIndent()
            )
        }

        if (oldVersion < 3) {
            createHealthTable(db, includeOwnerUid = false)
        }

        if (oldVersion < 4) {
            createCareScheduleTable(db, includeOwnerUid = false)
        }

        if (oldVersion < 5) {
            addOwnerUidColumnIfMissing(db, TABLE_PETS)
            addOwnerUidColumnIfMissing(db, TABLE_HEALTH)
            addOwnerUidColumnIfMissing(db, TABLE_SCHEDULES)
        }

        if (oldVersion < 6) {
    db.execSQL(
        """
        ALTER TABLE $TABLE_PETS
        ADD COLUMN $COLUMN_PHOTO_PATH TEXT NOT NULL DEFAULT ''
        """.trimIndent()
    )
}
    }

    private fun addOwnerUidColumnIfMissing(
        db: SQLiteDatabase,
        tableName: String
    ) {
        if (!hasColumn(db, tableName, COLUMN_OWNER_UID)) {
            db.execSQL(
                "ALTER TABLE $tableName ADD COLUMN $COLUMN_OWNER_UID TEXT"
            )
        }
    }

    private fun hasColumn(
        db: SQLiteDatabase,
        tableName: String,
        columnName: String
    ): Boolean {
        val cursor = db.rawQuery(
            "PRAGMA table_info($tableName)",
            null
        )

        cursor.use {
            while (it.moveToNext()) {
                val name = it.getString(
                    it.getColumnIndexOrThrow("name")
                )

                if (name == columnName) {
                    return true
                }
            }
        }

        return false
    }

    // ==========================================
    // USER AUTHENTICATION HELPERS
    // ==========================================

    private fun getCurrentUserUid(): String? {
        return FirebaseAuth.getInstance().currentUser?.uid
    }

    /*
     * Data lama dari database versi 4 belum mempunyai owner_uid.
     *
     * Data tersebut akan dihubungkan dengan akun Firebase
     * yang pertama kali membuka database setelah migrasi.
     *
     * Proses dilakukan dalam transaksi agar tidak setengah jadi.
     */

    private fun assignLegacyDataToUser(
        db: SQLiteDatabase,
        uid: String
    ) {
        val values = ContentValues().apply {
            put(COLUMN_OWNER_UID, uid)
        }

        db.beginTransaction()

        try {
            db.update(
                TABLE_PETS,
                values,
                "$COLUMN_OWNER_UID IS NULL",
                null
            )

            db.update(
                TABLE_HEALTH,
                values,
                "$COLUMN_OWNER_UID IS NULL",
                null
            )

            db.update(
                TABLE_SCHEDULES,
                values,
                "$COLUMN_OWNER_UID IS NULL",
                null
            )

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun isPetOwnedByUser(
        db: SQLiteDatabase,
        petId: Int,
        uid: String
    ): Boolean {
        val cursor = db.query(
            TABLE_PETS,
            arrayOf(COLUMN_ID),
            "$COLUMN_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(petId.toString(), uid),
            null,
            null,
            null,
            "1"
        )

        cursor.use {
            return it.moveToFirst()
        }
    }

    // ==========================================
    // CRUD DATA HEWAN
    // ==========================================

    fun insertPet(pet: Pet): Long {
        val uid = getCurrentUserUid() ?: return -1L
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        val values = ContentValues().apply {
            put(COLUMN_NAME, pet.name)
            put(COLUMN_TYPE, pet.type)
            put(COLUMN_BREED, pet.breed)
            put(COLUMN_AGE, pet.age)
            put(COLUMN_AGE_UNIT, pet.ageUnit)
            put(COLUMN_GENDER, pet.gender)
            put(COLUMN_NOTES, pet.notes)
            put(COLUMN_OWNER_UID, uid)
            put(COLUMN_PHOTO_PATH, pet.photoPath)
        }

        return db.insert(TABLE_PETS, null, values)
    }

    
fun getAllPets(): ArrayList<Pet> {
    val pets = ArrayList<Pet>()
    val uid = getCurrentUserUid() ?: return pets
    val db = readableDatabase

    assignLegacyDataToUser(db, uid)

    val cursor = db.query(
        TABLE_PETS,
        null,
        "$COLUMN_OWNER_UID = ?",
        arrayOf(uid),
        null,
        null,
        "$COLUMN_ID DESC"
    )

    cursor.use {
        while (it.moveToNext()) {
            pets.add(
                Pet(
                    id = it.getInt(
                        it.getColumnIndexOrThrow(COLUMN_ID)
                    ),
                    name = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_NAME)
                    ),
                    type = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_TYPE)
                    ),
                    breed = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_BREED)
                    ),
                    age = it.getInt(
                        it.getColumnIndexOrThrow(COLUMN_AGE)
                    ),
                    ageUnit = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_AGE_UNIT)
                    ),
                    gender = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_GENDER)
                    ),
                    notes = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_NOTES)
                    ) ?: "",
                    photoPath = it.getString(
                        it.getColumnIndexOrThrow(COLUMN_PHOTO_PATH)
                    ) ?: ""
                )
            )
        }
    }

    return pets
}

    fun updatePet(pet: Pet): Int {
        val uid = getCurrentUserUid() ?: return 0
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        val values = ContentValues().apply {
            put(COLUMN_NAME, pet.name)
            put(COLUMN_TYPE, pet.type)
            put(COLUMN_BREED, pet.breed)
            put(COLUMN_AGE, pet.age)
            put(COLUMN_AGE_UNIT, pet.ageUnit)
            put(COLUMN_GENDER, pet.gender)
            put(COLUMN_NOTES, pet.notes)
            put(COLUMN_PHOTO_PATH, pet.photoPath)
        }

        return db.update(
            TABLE_PETS,
            values,
            "$COLUMN_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(pet.id.toString(), uid)
        )
    }

    fun deletePet(id: Int): Int {
        val uid = getCurrentUserUid() ?: return 0
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        return db.delete(
            TABLE_PETS,
            "$COLUMN_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(id.toString(), uid)
        )
    }

    // ==========================================
    // CRUD CATATAN KESEHATAN
    // ==========================================

    fun insertHealthRecord(record: HealthRecord): Long {
        val uid = getCurrentUserUid() ?: return -1L
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        if (!isPetOwnedByUser(db, record.petId, uid)) {
            return -1L
        }

        val values = ContentValues().apply {
            put(COLUMN_PET_ID, record.petId)
            put(COLUMN_RECORD_TYPE, record.recordType)
            put(COLUMN_RECORD_DATE, record.recordDate)
            put(COLUMN_VET_NAME, record.vetName)
            put(COLUMN_HEALTH_NOTES, record.notes)
            put(COLUMN_OWNER_UID, uid)
        }

        return db.insert(TABLE_HEALTH, null, values)
    }

    fun getAllHealthRecords(): ArrayList<HealthRecord> {
        val records = ArrayList<HealthRecord>()
        val uid = getCurrentUserUid() ?: return records
        val db = readableDatabase

        assignLegacyDataToUser(db, uid)

        val query = """
            SELECT
                h.$COLUMN_HEALTH_ID AS id,
                h.$COLUMN_PET_ID AS pet_id,
                p.$COLUMN_NAME AS pet_name,
                h.$COLUMN_RECORD_TYPE AS record_type,
                h.$COLUMN_RECORD_DATE AS record_date,
                h.$COLUMN_VET_NAME AS vet_name,
                h.$COLUMN_HEALTH_NOTES AS notes
            FROM $TABLE_HEALTH h
            LEFT JOIN $TABLE_PETS p
                ON h.$COLUMN_PET_ID = p.$COLUMN_ID
                AND h.$COLUMN_OWNER_UID = p.$COLUMN_OWNER_UID
            WHERE h.$COLUMN_OWNER_UID = ?
            ORDER BY h.$COLUMN_HEALTH_ID DESC
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(uid))

        cursor.use {
            while (it.moveToNext()) {
                records.add(
                    HealthRecord(
                        id = it.getInt(
                            it.getColumnIndexOrThrow("id")
                        ),
                        petId = it.getInt(
                            it.getColumnIndexOrThrow("pet_id")
                        ),
                        petName = it.getString(
                            it.getColumnIndexOrThrow("pet_name")
                        ) ?: "Hewan tidak ditemukan",
                        recordType = it.getString(
                            it.getColumnIndexOrThrow("record_type")
                        ),
                        recordDate = it.getString(
                            it.getColumnIndexOrThrow("record_date")
                        ),
                        vetName = it.getString(
                            it.getColumnIndexOrThrow("vet_name")
                        ) ?: "",
                        notes = it.getString(
                            it.getColumnIndexOrThrow("notes")
                        ) ?: ""
                    )
                )
            }
        }

        return records
    }

    fun getHealthRecordsByPet(
        petId: Int
    ): ArrayList<HealthRecord> {
        return ArrayList(
            getAllHealthRecords().filter { it.petId == petId }
        )
    }

    fun updateHealthRecord(record: HealthRecord): Int {
        val uid = getCurrentUserUid() ?: return 0
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        if (!isPetOwnedByUser(db, record.petId, uid)) {
            return 0
        }

        val values = ContentValues().apply {
            put(COLUMN_PET_ID, record.petId)
            put(COLUMN_RECORD_TYPE, record.recordType)
            put(COLUMN_RECORD_DATE, record.recordDate)
            put(COLUMN_VET_NAME, record.vetName)
            put(COLUMN_HEALTH_NOTES, record.notes)
        }

        return db.update(
            TABLE_HEALTH,
            values,
            "$COLUMN_HEALTH_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(record.id.toString(), uid)
        )
    }

    fun deleteHealthRecord(id: Int): Int {
        val uid = getCurrentUserUid() ?: return 0
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        return db.delete(
            TABLE_HEALTH,
            "$COLUMN_HEALTH_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(id.toString(), uid)
        )
    }

    // ==========================================
    // CRUD JADWAL PERAWATAN
    // ==========================================

    fun insertCareSchedule(schedule: CareSchedule): Long {
        val uid = getCurrentUserUid() ?: return -1L
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        if (!isPetOwnedByUser(db, schedule.petId, uid)) {
            return -1L
        }

        val values = ContentValues().apply {
            put(COLUMN_SCHEDULE_PET_ID, schedule.petId)
            put(COLUMN_SCHEDULE_TITLE, schedule.title)
            put(COLUMN_SCHEDULE_DATE, schedule.scheduleDate)
            put(COLUMN_SCHEDULE_TIME, schedule.scheduleTime)
            put(COLUMN_SCHEDULE_NOTES, schedule.notes)
            put(COLUMN_OWNER_UID, uid)
        }

        return db.insert(TABLE_SCHEDULES, null, values)
    }

    fun getAllCareSchedules(): ArrayList<CareSchedule> {
        val schedules = ArrayList<CareSchedule>()
        val uid = getCurrentUserUid() ?: return schedules
        val db = readableDatabase

        assignLegacyDataToUser(db, uid)

        val query = """
            SELECT
                s.$COLUMN_SCHEDULE_ID AS id,
                s.$COLUMN_SCHEDULE_PET_ID AS pet_id,
                p.$COLUMN_NAME AS pet_name,
                s.$COLUMN_SCHEDULE_TITLE AS title,
                s.$COLUMN_SCHEDULE_DATE AS schedule_date,
                s.$COLUMN_SCHEDULE_TIME AS schedule_time,
                s.$COLUMN_SCHEDULE_NOTES AS notes
            FROM $TABLE_SCHEDULES s
            LEFT JOIN $TABLE_PETS p
                ON s.$COLUMN_SCHEDULE_PET_ID = p.$COLUMN_ID
                AND s.$COLUMN_OWNER_UID = p.$COLUMN_OWNER_UID
            WHERE s.$COLUMN_OWNER_UID = ?
            ORDER BY s.$COLUMN_SCHEDULE_DATE ASC,
                     s.$COLUMN_SCHEDULE_TIME ASC
        """.trimIndent()

        val cursor = db.rawQuery(query, arrayOf(uid))

        cursor.use {
            while (it.moveToNext()) {
                schedules.add(
                    CareSchedule(
                        id = it.getInt(
                            it.getColumnIndexOrThrow("id")
                        ),
                        petId = it.getInt(
                            it.getColumnIndexOrThrow("pet_id")
                        ),
                        petName = it.getString(
                            it.getColumnIndexOrThrow("pet_name")
                        ) ?: "Hewan tidak ditemukan",
                        title = it.getString(
                            it.getColumnIndexOrThrow("title")
                        ),
                        scheduleDate = it.getString(
                            it.getColumnIndexOrThrow("schedule_date")
                        ),
                        scheduleTime = it.getString(
                            it.getColumnIndexOrThrow("schedule_time")
                        ),
                        notes = it.getString(
                            it.getColumnIndexOrThrow("notes")
                        ) ?: ""
                    )
                )
            }
        }

        return schedules
    }

    fun updateCareSchedule(schedule: CareSchedule): Int {
        val uid = getCurrentUserUid() ?: return 0
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        if (!isPetOwnedByUser(db, schedule.petId, uid)) {
            return 0
        }

        val values = ContentValues().apply {
            put(COLUMN_SCHEDULE_PET_ID, schedule.petId)
            put(COLUMN_SCHEDULE_TITLE, schedule.title)
            put(COLUMN_SCHEDULE_DATE, schedule.scheduleDate)
            put(COLUMN_SCHEDULE_TIME, schedule.scheduleTime)
            put(COLUMN_SCHEDULE_NOTES, schedule.notes)
        }

        return db.update(
            TABLE_SCHEDULES,
            values,
            "$COLUMN_SCHEDULE_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(schedule.id.toString(), uid)
        )
    }

    fun deleteCareSchedule(id: Int): Int {
        val uid = getCurrentUserUid() ?: return 0
        val db = writableDatabase

        assignLegacyDataToUser(db, uid)

        return db.delete(
            TABLE_SCHEDULES,
            "$COLUMN_SCHEDULE_ID = ? AND $COLUMN_OWNER_UID = ?",
            arrayOf(id.toString(), uid)
        )
    }
}
