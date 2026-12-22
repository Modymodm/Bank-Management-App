package com.example.smartbank.data

import android.os.Handler
import android.os.Looper
import com.example.smartbank.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Authenticated Cloudflare Worker API. Firestore is the source of truth for balances and ledger. */
object BankCloudRepository {
    private val network = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    data class Recipient(val uid: String, val email: String, val name: String, val phone: String)
    data class TransferReceipt(val reference: String, val time: Long, val receiverName: String)

    private fun request(path: String, body: JSONObject?, onDone: (JSONObject?, String?) -> Unit) {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) { onDone(null, "Please sign in again."); return }
        user.getIdToken(false).addOnSuccessListener { tokenResult ->
            val idToken = tokenResult.token
            if (idToken.isNullOrBlank()) { onDone(null, "Could not obtain Firebase sign-in token."); return@addOnSuccessListener }
            network.execute {
                var connection: HttpURLConnection? = null
                try {
                    connection = (URL("${BuildConfig.SMARTBANK_API_URL.trimEnd('/')}$path").openConnection() as HttpURLConnection).apply {
                        requestMethod = if (body == null) "GET" else "POST"
                        connectTimeout = 15000
                        readTimeout = 30000
                        setRequestProperty("Authorization", "Bearer $idToken")
                        if (body != null) {
                            doOutput = true
                            setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        }
                    }
                    if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = connection.responseCode
                    val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                    val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val parsed = runCatching { JSONObject(raw) }.getOrNull()
                    if (code in 200..299 && parsed != null) main.post { onDone(parsed, null) }
                    else {
                        val error = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                            ?: "Server request failed (HTTP $code)."
                        main.post { onDone(null, error) }
                    }
                } catch (e: Exception) {
                    main.post { onDone(null, e.localizedMessage ?: "Could not contact SmartBank server.") }
                } finally { connection?.disconnect() }
            }
        }.addOnFailureListener { e -> onDone(null, e.localizedMessage ?: "Could not authenticate request.") }
    }

    fun ensureProfile(name: String, phone: String, onDone: (Boolean, String?) -> Unit) {
        request("/ensure-profile", JSONObject().put("name", name).put("phone", phone)) { data, error ->
            onDone(data != null, error)
        }
    }

    fun lookupRecipient(email: String, onDone: (Recipient?, String?) -> Unit) {
        request("/lookup-recipient", JSONObject().put("email", email.trim().lowercase())) { data, error ->
            if (data == null) onDone(null, error)
            else onDone(Recipient(data.optString("uid"), data.optString("email"),
                data.optString("name", "Smart Bank Customer"), data.optString("phone")), null)
        }
    }

    fun transfer(receiverUid: String, amountPiasters: Long, note: String, onDone: (TransferReceipt?, String?) -> Unit) {
        request("/transfer", JSONObject().put("receiverUid", receiverUid).put("amount", amountPiasters).put("note", note)) { data, error ->
            if (data == null) onDone(null, error)
            else onDone(TransferReceipt(data.optString("reference"), data.optLong("time", System.currentTimeMillis()),
                data.optString("receiverName", "Recipient")), null)
        }
    }

    /** Demo-only credit. This is not a real deposit/payment integration. */
    fun demoDeposit(amountPiasters: Long, onDone: (Boolean, String?) -> Unit) {
        request("/demo-deposit", JSONObject().put("amount", amountPiasters)) { data, error -> onDone(data != null, error) }
    }

    fun syncLocal(db: BankDb, email: String, onDone: ((Boolean, String?) -> Unit)? = null) {
        request("/my-bank-data", null) { data, error ->
            if (data == null) { onDone?.invoke(false, error); return@request }
            val balance = data.optLong("balance", 0L)
            val source = data.optJSONArray("transactions") ?: JSONArray()
            val txs = (0 until source.length()).mapNotNull { index ->
                val row = source.optJSONObject(index) ?: return@mapNotNull null
                val type = runCatching { TxType.valueOf(row.optString("type")) }.getOrNull() ?: return@mapNotNull null
                val rawId = row.optString("id")
                val id = rawId.hashCode().toLong().let { if (it == Long.MIN_VALUE) 1L else kotlin.math.abs(it).coerceAtLeast(1L) }
                Tx(id, type, row.optLong("amount"), row.optString("counterparty"), row.optString("note"), row.optLong("time"))
            }
            db.replaceRemoteData(email, balance, txs)
            onDone?.invoke(true, null)
        }
    }
}
