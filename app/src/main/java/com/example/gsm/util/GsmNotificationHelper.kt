package com.example.gsm.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.gsm.MainActivity
import com.example.gsm.R

/**
 * Gestor de Notificaciones Nativas y Canales de Sistema para GSM.
 * - Canales separados: Tickets, Chat y Alertas SLA.
 * - Agrupación por ticket (`setGroup`) y Deep Link directo a `chat` o `detalle`.
 * - Supresión en primer plano si el usuario ya está mirando ese mismo chat.
 * - Respeta preferencias locales de `gsm_notif_prefs`.
 */
object GsmNotificationHelper {

    private const val TAG = "GsmNotificationHelper"

    const val PREFS_NOTIFICACIONES = "gsm_notif_prefs"
    const val PREF_CHAT_HABILITADO = "chat_enabled"
    const val PREF_TICKETS_HABILITADO = "tickets_enabled"
    const val PREF_SLA_HABILITADO = "sla_enabled"

    const val CHANNEL_ID_TICKETS = "gsm_channel_tickets"
    const val CHANNEL_NAME_TICKETS = "Actualizaciones de Tickets GSM"
    const val CHANNEL_DESC_TICKETS = "Cambios de estado, asignaciones y resolución de soporte"

    const val CHANNEL_ID_CHAT = "gsm_channel_chat"
    const val CHANNEL_NAME_CHAT = "Mensajes y Chat GSM"
    const val CHANNEL_DESC_CHAT = "Respuestas y mensajes de soporte en tiempo real"

    const val CHANNEL_ID_SLA = "gsm_channel_sla"
    const val CHANNEL_NAME_SLA = "Alertas Preventivas SLA"
    const val CHANNEL_DESC_SLA = "Avisos cuando un ticket supera el 75% de su plazo límite"

    // Claves de Intent para Deep Link
    const val EXTRA_SOLICITUD_ID = "solicitud_id"
    const val EXTRA_CODIGO_TICKET = "codigo_ticket"
    const val EXTRA_DESTINO = "destino"
    const val DESTINO_CHAT = "chat"
    const val DESTINO_DETALLE = "detalle"

    // ID del ticket cuyo chat está visible actualmente (evita alertas duplicadas en primer plano)
    @Volatile
    var ticketChatActivoId: Int = 0

    fun crearCanalesNotificacion(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val canales = listOf(
                NotificationChannel(CHANNEL_ID_TICKETS, CHANNEL_NAME_TICKETS, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = CHANNEL_DESC_TICKETS
                    enableVibration(true)
                    setShowBadge(true)
                },
                NotificationChannel(CHANNEL_ID_CHAT, CHANNEL_NAME_CHAT, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = CHANNEL_DESC_CHAT
                    enableVibration(true)
                    setShowBadge(true)
                },
                NotificationChannel(CHANNEL_ID_SLA, CHANNEL_NAME_SLA, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = CHANNEL_DESC_SLA
                    enableVibration(true)
                    setShowBadge(true)
                }
            )
            canales.forEach { nm.createNotificationChannel(it) }
        }
    }

    fun mostrarNotificacionNativa(
        context: Context,
        titulo: String,
        mensaje: String,
        solicitudId: Int = 0,
        codigoTicket: String? = null,
        esChat: Boolean = false,
        esSla: Boolean = false,
        notificacionId: Int = (System.currentTimeMillis() % 100000).toInt()
    ) {
        // 1. Supresión inteligente si el usuario ya está leyendo este chat
        if (esChat && solicitudId > 0 && solicitudId == ticketChatActivoId) {
            return
        }

        // 2. Respeta preferencias configuradas en Perfil
        val prefs = context.getSharedPreferences(PREFS_NOTIFICACIONES, Context.MODE_PRIVATE)
        val permitida = when {
            esChat -> prefs.getBoolean(PREF_CHAT_HABILITADO, true)
            esSla -> prefs.getBoolean(PREF_SLA_HABILITADO, true)
            else -> prefs.getBoolean(PREF_TICKETS_HABILITADO, true)
        }
        if (!permitida) return

        // 3. Permiso Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permiso = ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (permiso != PackageManager.PERMISSION_GRANTED) return
        }

        try {
            val canalId = when {
                esChat -> CHANNEL_ID_CHAT
                esSla -> CHANNEL_ID_SLA
                else -> CHANNEL_ID_TICKETS
            }
            val destino = if (esChat) DESTINO_CHAT else DESTINO_DETALLE

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_SOLICITUD_ID, solicitudId)
                putExtra(EXTRA_DESTINO, destino)
                if (!codigoTicket.isNullOrBlank()) {
                    putExtra(EXTRA_CODIGO_TICKET, codigoTicket)
                }
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                notificacionId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, canalId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .apply {
                    if (solicitudId > 0) {
                        setGroup("gsm_ticket_$solicitudId")
                    }
                    setCategory(if (esChat) NotificationCompat.CATEGORY_MESSAGE else NotificationCompat.CATEGORY_STATUS)
                }

            NotificationManagerCompat.from(context).notify(notificacionId, builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Error al mostrar notificación nativa: ${e.message}", e)
        }
    }
}
