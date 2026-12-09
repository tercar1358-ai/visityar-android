package ir.visityar.app

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService

class VisitInCallService : InCallService() {
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        activeCall = call
        val number = call.details.handle?.schemeSpecificPart.orEmpty()
        val direction = if (call.details.callDirection == Call.Details.DIRECTION_INCOMING) "ورودی" else "خروجی"
        val intent = Intent(this, CallScreenActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("phone", number)
            putExtra("direction", direction)
        }
        startActivity(intent)
        call.registerCallback(object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                CallScreenActivity.refreshRequested = true
            }
        })
    }

    override fun onCallRemoved(call: Call) {
        val number = call.details.handle?.schemeSpecificPart.orEmpty()
        val direction = if (call.details.callDirection == Call.Details.DIRECTION_INCOMING) "ورودی" else "خروجی"
        try {
            val values = android.content.ContentValues().apply {
                put("phone", number)
                put("direction", direction)
                put("created_at", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date()))
                put("note", "ثبت‌شده توسط شماره‌گیر ویزیت‌یار")
            }
            Db(this).writableDatabase.insert("calls", null, values)
        } catch (_: Exception) { }
        if (activeCall === call) activeCall = null
        super.onCallRemoved(call)
    }

    companion object {
        @Volatile var activeCall: Call? = null
    }
}
