package br.com.esportesnatv.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import br.com.esportesnatv.MainActivity
import br.com.esportesnatv.R
import br.com.esportesnatv.domain.model.SportCategory

data class FormattedNotificationContent(
    val title: String,
    val shortText: String,
    val bigText: String
)

object NotificationHelper {

    const val CHANNEL_ID = "esportes_na_tv_alerts"
    const val EXTRA_EVENT_ID = "extra_event_id"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            enableVibration(true)
            enableLights(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun formatNotificationContent(
        attractionTitle: String,
        competition: String,
        sport: SportCategory,
        timeDisplay: String,
        channelsSummary: String,
        leadMinutes: Int
    ): FormattedNotificationContent {
        val timingText = when {
            leadMinutes <= 0 -> "começa agora!"
            leadMinutes == 1 -> "em 1 min"
            else -> "em $leadMinutes min"
        }

        val cleanAttraction = attractionTitle.trim()
        val title = "${sport.emoji} $cleanAttraction ($timingText)"
        val cleanChannels = channelsSummary.trim().ifEmpty { "Consulte a programação no app" }
        val shortText = "$timeDisplay • Onde assistir: $cleanChannels"

        val bigTextBuilder = StringBuilder()
        if (competition.isNotBlank() && !cleanAttraction.contains(competition, ignoreCase = true)) {
            bigTextBuilder.append(competition).append(" • ")
        }
        bigTextBuilder.append("Início às $timeDisplay (Brasília)")
        bigTextBuilder.append("\n📺 Onde assistir: ").append(cleanChannels)

        return FormattedNotificationContent(
            title = title,
            shortText = shortText,
            bigText = bigTextBuilder.toString()
        )
    }

    fun showEventNotification(
        context: Context,
        eventId: String,
        attractionTitle: String,
        competition: String,
        sport: SportCategory,
        timeDisplay: String,
        channelsSummary: String,
        leadMinutes: Int,
        youtubeUrl: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val formatted = formatNotificationContent(
            attractionTitle = attractionTitle,
            competition = competition,
            sport = sport,
            timeDisplay = timeDisplay,
            channelsSummary = channelsSummary,
            leadMinutes = leadMinutes
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_EVENT_ID, eventId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            eventId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sports)
            .setContentTitle(formatted.title)
            .setContentText(formatted.shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(formatted.bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (!youtubeUrl.isNullOrBlank()) {
            val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(youtubeUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val ytPendingIntent = PendingIntent.getActivity(
                context,
                (eventId + "_yt").hashCode(),
                ytIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_notification_sports,
                "Assistir no YouTube",
                ytPendingIntent
            )
        }

        NotificationManagerCompat.from(context).notify(eventId.hashCode(), builder.build())
    }

    fun sendTestNotification(context: Context) {
        showEventNotification(
            context = context,
            eventId = "test_notification_demo",
            attractionTitle = "Superliga Feminina: Praia Clube x Minas",
            competition = "Superliga Feminina",
            sport = SportCategory.VOLEI,
            timeDisplay = "18:30",
            channelsSummary = "sportv2 • Ge TV (YouTube)",
            leadMinutes = 15,
            youtubeUrl = "https://www.youtube.com/@ge"
        )
    }
}
