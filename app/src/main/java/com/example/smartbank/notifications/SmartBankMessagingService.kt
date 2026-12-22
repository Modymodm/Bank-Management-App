package com.example.smartbank.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class SmartBankMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        SmartBankNotifications.updateToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Smart Bank"
        val body = message.notification?.body ?: message.data["body"] ?: "You have a new update."
        SmartBankNotifications.show(this, title, body)
    }
}
