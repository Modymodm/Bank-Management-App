package com.example.smartbank.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.smartbank.util.PasswordHasher
import com.example.smartbank.util.Validator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The single local database: users, balances and transactions. Money is stored in piasters. */
class BankDb private constructor(context: Context) :
    SQLiteOpenHelper(context, "smartbank.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE users(
                email TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                phone TEXT NOT NULL UNIQUE,
                salt TEXT NOT NULL,
                hash TEXT NOT NULL,
                balance INTEGER NOT NULL DEFAULT 0 CHECK(balance >= 0))"""
        )
        db.execSQL(
            """CREATE TABLE tx(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT NOT NULL,
                type TEXT NOT NULL,
                amount INTEGER NOT NULL,
                counterparty TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT '',
                time INTEGER NOT NULL)"""
        )
        db.execSQL("CREATE INDEX idx_tx_email_time ON tx(email, time)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // No migrations yet (schema version 1).
    }

    // ------------------------------------------------------------ accounts

    /** Creates an account. Returns an error message, or null on success. */
    fun register(name: String, email: String, phone: String, password: String): String? {
        val mail = normalize(email)
        val mobile = phone.trim()
        if (exists("email", mail)) return "This email is already registered"
        if (exists("phone", mobile)) return "This mobile number is already registered"

        val salt = PasswordHasher.newSalt()
        val values = ContentValues().apply {
            put("email", mail)
            put("name", name.trim())
            put("phone", mobile)
            put("salt", salt)
            put("hash", PasswordHasher.hash(password, salt))
            put("balance", 10_000_000L)
        }
        val inserted = writableDatabase.insert("users", null, values)
        if (inserted == -1L) return "Could not create the account"
        insertTx(writableDatabase, mail, TxType.DEPOSIT, 10_000_000L, "SmartBank Demo", "Welcome demo balance", System.currentTimeMillis())
        return null
    }

    /** Mirrors a Firebase-authenticated identity into this device's local demo database. */
    fun syncFirebaseUser(name: String, email: String, phone: String, password: String): String? {
        val mail = normalize(email)
        val mobile = phone.trim()
        if (mail.isBlank() || mobile.isBlank() || password.isBlank()) return "Missing account details"
        val db = writableDatabase
        db.beginTransaction()
        try {
            val phoneOwner = db.rawQuery("SELECT email FROM users WHERE phone = ?", arrayOf(mobile)).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
            if (phoneOwner != null && phoneOwner != mail) return "This phone number is already linked to another local account"

            val salt = PasswordHasher.newSalt()
            val values = ContentValues().apply {
                put("name", name.trim().ifBlank { "Smart Bank Customer" })
                put("phone", mobile)
                put("salt", salt)
                put("hash", PasswordHasher.hash(password, salt))
            }
            val existing = db.rawQuery("SELECT 1 FROM users WHERE email = ?", arrayOf(mail)).use { it.moveToFirst() }
            if (existing) {
                db.update("users", values, "email = ?", arrayOf(mail))
            } else {
                values.put("email", mail)
                values.put("balance", 10_000_000L)
                if (db.insert("users", null, values) == -1L) return "Could not create the local account"
                insertTx(db, mail, TxType.DEPOSIT, 10_000_000L, "SmartBank Demo", "Welcome demo balance", System.currentTimeMillis())
            }
            db.setTransactionSuccessful()
            return null
        } finally {
            db.endTransaction()
        }
    }

    /** Returns the user if the email and password match, otherwise null. */
    fun login(email: String, password: String): User? {
        val mail = normalize(email)
        readableDatabase.rawQuery(
            "SELECT name, phone, salt, hash FROM users WHERE email = ?", arrayOf(mail)
        ).use { c ->
            if (!c.moveToFirst()) return null
            val ok = PasswordHasher.verify(password, c.getString(2), c.getString(3))
            return if (ok) User(mail, c.getString(0), c.getString(1)) else null
        }
    }

    fun verifyPassword(email: String, password: String) = login(email, password) != null

    fun getUser(email: String): User? = queryUser("email = ?", normalize(email))

    /** Finds a user by email or mobile number. */
    fun findUser(identifier: String): User? {
        val text = identifier.trim()
        return queryUser("email = ?", normalize(text)) ?: queryUser("phone = ?", text)
    }

    fun balance(email: String): Long = balanceOf(readableDatabase, normalize(email))

    /** Replaces the local display cache with the authenticated server ledger snapshot. */
    fun replaceRemoteData(email: String, balance: Long, transactions: List<Tx>) {
        val mail = normalize(email)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE users SET balance = ? WHERE email = ?", arrayOf<Any>(balance, mail))
            db.delete("tx", "email = ?", arrayOf(mail))
            transactions.forEach { item ->
                val values = ContentValues().apply {
                    put("id", item.id)
                    put("email", mail)
                    put("type", item.type.name)
                    put("amount", item.amount)
                    put("counterparty", item.counterparty)
                    put("note", item.note)
                    put("time", item.time)
                }
                db.insertWithOnConflict("tx", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ------------------------------------------------------------ money

    fun deposit(email: String, amount: Long): Boolean {
        if (!Validator.isValidAmount(amount)) return false
        val mail = normalize(email)
        val db = writableDatabase
        db.beginTransaction()
        try {
            adjust(db, mail, amount)
            insertTx(db, mail, TxType.DEPOSIT, amount, "", "", System.currentTimeMillis())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return true
    }

    /** Moves money between two users atomically: either both balances change or neither does. */
    fun transfer(fromEmail: String, toIdentifier: String, amount: Long, note: String): TransferResult {
        val sender = getUser(fromEmail) ?: return TransferResult.Failure("Account not found")
        val receiver = findUser(toIdentifier) ?: return TransferResult.Failure("Recipient not found")
        if (sender.email == receiver.email) return TransferResult.Failure("You cannot send money to yourself")
        if (!Validator.isValidAmount(amount)) return TransferResult.Failure("Invalid amount")

        val db = writableDatabase
        db.beginTransaction()
        try {
            if (!Validator.canAfford(balanceOf(db, sender.email), amount)) {
                return TransferResult.Failure("Insufficient balance")
            }
            val now = System.currentTimeMillis()
            adjust(db, sender.email, -amount)
            adjust(db, receiver.email, amount)
            val reference = insertTx(db, sender.email, TxType.TRANSFER_OUT, amount, receiver.name, note, now)
            insertTx(db, receiver.email, TxType.TRANSFER_IN, amount, sender.name, note, now)
            db.setTransactionSuccessful()
            return TransferResult.Success(receiver.name, reference, now)
        } finally {
            db.endTransaction()
        }
    }

    // ------------------------------------------------------------ history

    /** Newest first. Use [limit] = -1 for all rows. */
    fun transactions(email: String, limit: Int = -1): List<Tx> {
        val list = ArrayList<Tx>()
        readableDatabase.rawQuery(
            "SELECT id, type, amount, counterparty, note, time FROM tx WHERE email = ? " +
                "ORDER BY time DESC, id DESC LIMIT $limit",
            arrayOf(normalize(email))
        ).use { c ->
            while (c.moveToNext()) {
                list.add(Tx(c.getLong(0), TxType.valueOf(c.getString(1)), c.getLong(2), c.getString(3), c.getString(4), c.getLong(5)))
            }
        }
        return list
    }

    fun transactionCount(email: String): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM tx WHERE email = ?", arrayOf(normalize(email)))
            .use { if (it.moveToFirst()) it.getInt(0) else 0 }

    /** Balance at the end of each of the last [months] months, oldest first. */
    fun balanceHistory(email: String, months: Int = 6): List<MonthPoint> {
        val all = transactions(email)
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, -(months - 1))
        }
        val monthName = SimpleDateFormat("MMM", Locale.US)
        val points = ArrayList<MonthPoint>()
        repeat(months) {
            val label = monthName.format(cal.time)
            cal.add(Calendar.MONTH, 1)
            val monthEnd = cal.timeInMillis
            points.add(MonthPoint(label, all.filter { it.time < monthEnd }.sumOf { it.signedAmount }))
        }
        return points
    }

    // ------------------------------------------------------------ helpers

    private fun normalize(email: String) = email.trim().lowercase(Locale.ROOT)

    private fun exists(column: String, value: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM users WHERE $column = ?", arrayOf(value)).use { it.moveToFirst() }

    private fun queryUser(where: String, arg: String): User? =
        readableDatabase.rawQuery("SELECT email, name, phone FROM users WHERE $where", arrayOf(arg)).use { c ->
            if (c.moveToFirst()) User(c.getString(0), c.getString(1), c.getString(2)) else null
        }

    private fun balanceOf(db: SQLiteDatabase, email: String): Long =
        db.rawQuery("SELECT balance FROM users WHERE email = ?", arrayOf(email))
            .use { if (it.moveToFirst()) it.getLong(0) else 0L }

    private fun adjust(db: SQLiteDatabase, email: String, delta: Long) =
        db.execSQL("UPDATE users SET balance = balance + ? WHERE email = ?", arrayOf<Any>(delta, email))

    private fun insertTx(
        db: SQLiteDatabase, email: String, type: TxType, amount: Long,
        counterparty: String, note: String, time: Long
    ): Long {
        val values = ContentValues().apply {
            put("email", email)
            put("type", type.name)
            put("amount", amount)
            put("counterparty", counterparty)
            put("note", note)
            put("time", time)
        }
        return db.insert("tx", null, values)
    }

    companion object {
        @Volatile
        private var instance: BankDb? = null

        fun get(context: Context): BankDb =
            instance ?: synchronized(this) {
                instance ?: BankDb(context.applicationContext).also { instance = it }
            }
    }
}
