package com.example.smartbank.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.smartbank.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import java.security.MessageDigest

object SmartBankNotifications {
    private const val CHANNEL_ID = "smartbank_transfers"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Transfer notifications", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Successful transfers and incoming money" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Stores the FCM token under the Firebase Auth UID; never trusts an email supplied by the client. */
    fun registerDevice() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token -> storeToken(uid, token) }
    }

    fun updateToken(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        storeToken(uid, token)
    }

    fun unregisterDevice(onDone: () -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) { onDone(); return }
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                FirebaseFirestore.getInstance().collection("users").document(uid)
                    .collection("devices").document(sha256(token)).delete()
                    .addOnCompleteListener { onDone() }
            }
            .addOnFailureListener { onDone() }
    }

    private fun storeToken(uid: String, token: String) {
        val docId = sha256(token)
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .collection("devices").document(docId)
            .set(mapOf("token" to token, "updatedAt" to System.currentTimeMillis()))
    }

    fun show(context: Context, title: String, body: String) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}
