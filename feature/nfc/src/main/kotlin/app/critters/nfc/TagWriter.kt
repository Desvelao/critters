package app.critters.nfc

import android.app.Activity
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import app.critters.sim.RoutineId

enum class NfcState { Unavailable, Disabled, Ready }

enum class WriteResult { Written, Failed }

/** Writes a routine onto a tag while the screen is open. Nothing is read in the background. */
object TagWriter {
    fun state(activity: Activity): NfcState {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return NfcState.Unavailable
        return if (adapter.isEnabled) NfcState.Ready else NfcState.Disabled
    }

    fun start(activity: Activity, routine: RoutineId, onResult: (WriteResult) -> Unit) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        val message = NdefMessage(arrayOf(NdefRecord.createUri(routineUri(routine))))
        adapter.enableReaderMode(
            activity,
            { tag -> activity.runOnUiThread { onResult(write(tag, message)) } },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null,
        )
    }

    fun stop(activity: Activity) {
        NfcAdapter.getDefaultAdapter(activity)?.disableReaderMode(activity)
    }

    private fun write(tag: Tag, message: NdefMessage): WriteResult = try {
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            ndef.connect()
            ndef.use {
                if (!it.isWritable || it.maxSize < message.byteArrayLength) return WriteResult.Failed
                it.writeNdefMessage(message)
            }
        } else {
            val formatable = NdefFormatable.get(tag) ?: return WriteResult.Failed
            formatable.connect()
            formatable.use { it.format(message) }
        }
        WriteResult.Written
    } catch (e: Exception) {
        WriteResult.Failed
    }
}
