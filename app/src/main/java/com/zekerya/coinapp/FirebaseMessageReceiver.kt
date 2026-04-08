package com.zekerya.coinapp.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.zekerya.coinapp.presentation.MainActivity

class FirebaseMessageReceiver : FirebaseMessagingService() {

    // Yeni bir FCM token oluşturulduğunda tetiklenir
    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }

    // Firebase üzerinden uygulamaya bildirim/mesaj geldiğinde çalışır
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Gelen bildirimin başlık ve içeriğini alıyoruz, boşsa varsayılan değerleri atıyoruz
        val title = remoteMessage.notification?.title ?: "CoinApp"
        val message = remoteMessage.notification?.body ?: "Yeni bildirim"

        showNotification(title, message, remoteMessage)
    }

    // Bildirimi inşa edip ekranda göstermek için oluşturduğumuz metod
    private fun showNotification(title: String, message: String, remoteMessage: RemoteMessage) {

        // Bildirime tıklandığında MainActivity'e yönlendirme yapıyoruz
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)



        //11111111

        // Firebase'den gönderilen özel veri yükünü (Custom Data Payload) kontrol ediyoruz
        // Eğer coinName gibi ek veriler varsa, bunları yönlendirme (Routing) için intent'e ekliyoruz
        if (remoteMessage.data.isNotEmpty()) {
            for ((key, value) in remoteMessage.data) {
                intent.putExtra(key, value)
            }
        }

        // Intent'i bildirim tıklamasına bağlamak için PendingIntent kullanıyoruz
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = "coinapp_notification_channel"



        //222222


        // Bildirimleri gruplandırmak (Notification Bundling) için ortak bir anahtar (key) belirliyoruz
        val GROUP_KEY_COIN_ALERTS = "com.zekerya.coinapp.ALERTS"

        // Bildirimin arayüz özelliklerini ve davranışlarını ayarlıyoruz
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true) // Tıklandıktan sonra bildirimi otomatik temizle
            .setContentIntent(pendingIntent)
            .setGroup(GROUP_KEY_COIN_ALERTS) // Bildirimleri tek bir grupta toplama işlemi

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Android 8.0 (Oreo) ve üzeri sürümler için bildirim kanalı (Notification Channel) zorunluluğu kontrolü
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "CoinApp Bildirimleri",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }


        //3333

        // Bildirimlerin birbirinin üzerine yazılmasını engellemek için, her birine o anki zamanı ID olarak atıyoruz
        val notificationId = System.currentTimeMillis().toInt()

        // Hazırlanan bildirimi sisteme iletiyoruz
        notificationManager.notify(notificationId, builder.build())
    }
}