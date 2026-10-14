package nz.co.clarkbrothers.traccarauto

import android.content.Context
import androidx.preference.PreferenceManager

object Prefs {
    fun serverUrl(ctx: Context): String? =
        PreferenceManager.getDefaultSharedPreferences(ctx)
            .getString("server_url", null)
            ?.trimEnd('/')

    fun bearerToken(ctx: Context): String? =
        PreferenceManager.getDefaultSharedPreferences(ctx)
            .getString("bearer_token", null)
}
