package br.italo.italock.update

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import br.italo.italock.BuildConfig
import br.italo.italock.R
import br.italo.italock.i18n.L10n
import br.italo.italock.data.DiagLog
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Procura versão nova do Ítalock no GitHub (último lançamento publicado). Só pede a versão: não manda nada do
 * aparelho nem de quem usa (User-Agent genérico). Sem internet ou com erro, fica quieto e tenta de novo depois.
 */
object UpdateChecker {
    private const val API = "https://api.github.com/repos/Oitalao/Italock/releases/latest"
    const val DOWNLOAD_URL = "https://github.com/Oitalao/Italock/releases/latest/download/Italock.apk"
    private const val PREFS = "italock_update"
    private const val K_LAST_CHECK = "lastCheck"
    private const val K_LATEST = "latest"
    private const val K_NOTIFIED = "notified"
    const val NOTIF_ID = 3
    private const val INTERVAL_MS = 12 * 60 * 60 * 1000L

    /** Versão nova já conhecida (da última consulta), ou null. Não faz E/S de rede. */
    fun knownNewer(ctx: Context): String? =
        prefs(ctx).getString(K_LATEST, null)?.takeIf { isNewer(it, BuildConfig.VERSION_NAME) }

    /** Consulta o GitHub se a última consulta tiver mais de 12 h (ou [force]). Faz E/S: fora da tela. */
    fun check(ctx: Context, force: Boolean = false): String? {
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        if (!force && now - p.getLong(K_LAST_CHECK, 0) < INTERVAL_MS) return knownNewer(ctx)
        val latest = runCatching { fetchLatest() }.getOrNull()
        if (latest == null) return knownNewer(ctx)
        p.edit().putLong(K_LAST_CHECK, now).putString(K_LATEST, latest).apply()
        return knownNewer(ctx)
    }

    /** Consulta e, se houver versão nova ainda não avisada, mostra uma notificação (uma vez por versão). */
    fun checkAndNotify(ctx: Context, channel: String, color: Int) {
        val newer = check(ctx) ?: return
        val p = prefs(ctx)
        if (p.getString(K_NOTIFIED, null) == newer) return
        val pi = PendingIntent.getActivity(ctx, 78, downloadIntent(), PendingIntent.FLAG_IMMUTABLE)
        ctx.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_lock).setColor(color)
            .setContentTitle(L10n.s(R.string.update_available_title, newer))
            .setContentText(L10n.s(R.string.update_available_text))
            .setContentIntent(pi).setAutoCancel(true).build())
        p.edit().putString(K_NOTIFIED, newer).apply()
        DiagLog.i("Versão nova $newer: aviso mostrado")
    }

    fun downloadIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun fetchLatest(): String? {
        val c = URL(API).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("User-Agent", "Italock")
            c.setRequestProperty("Accept", "application/vnd.github+json")
            if (c.responseCode != 200) return null
            val body = c.inputStream.bufferedReader().use { it.readText() }
            return JSONObject(body).optString("tag_name").trim().removePrefix("v").ifEmpty { null }
        } finally {
            c.disconnect()
        }
    }

    /** "1.10.1" é mais nova que "1.10.0"; compara número a número (texto depois de "-" é ignorado). */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.substringBefore('-').split('.').map { it.trim().toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
