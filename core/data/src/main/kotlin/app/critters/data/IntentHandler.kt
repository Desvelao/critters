package app.critters.data

import android.content.Intent

/**
 * Lets a feature react to an intent that launched or re-opened the app (for example an NFC tag).
 * Returns true when it handled the intent.
 */
fun interface IntentHandler {
    suspend fun handle(intent: Intent): Boolean
}
