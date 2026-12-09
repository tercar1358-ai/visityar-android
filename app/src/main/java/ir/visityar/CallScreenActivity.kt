package ir.visityar.app

import android.app.Activity
import android.os.Bundle
import android.telecom.Call
import android.view.Gravity
import android.widget.*

class CallScreenActivity : Activity() {
    private lateinit var info: TextView
    private var phone = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        phone = intent.getStringExtra("phone").orEmpty()
        val direction = intent.getStringExtra("direction").orEmpty()
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 32, 24, 32)
            setBackgroundColor(0xFFF7F7FC.toInt())
        }
        info = TextView(this).apply {
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(0xFF25243A.toInt())
        }
        layout.addView(TextView(this).apply {
            text = "تماس $direction"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(0xFF6656C9.toInt())
        })
        layout.addView(info)
        val answer = Button(this).apply {
            text = "پاسخ به تماس"
            setOnClickListener {
                VisitInCallService.activeCall?.answer(0)
                refresh()
            }
        }
        val end = Button(this).apply {
            text = "پایان تماس"
            setOnClickListener {
                VisitInCallService.activeCall?.disconnect()
                finish()
            }
        }
        val close = Button(this).apply { text = "بستن صفحه"; setOnClickListener { finish() } }
        layout.addView(answer); layout.addView(end); layout.addView(close)
        setContentView(layout)
        refresh()
    }
    private fun refresh() {
        val client = findClient(phone)
        info.text = buildString {
            append("شماره: $phone\n\n")
            if (client == null) append("این شماره هنوز در ویزیت‌یار ثبت نشده است.")
            else append("مشتری: ${client[0]}\nیادداشت پرونده: ${client[1]}")
        }
    }
    private fun findClient(number: String): Array<String>? {
        val db = Db(this).readableDatabase
        db.rawQuery("SELECT name,COALESCE(notes,'') FROM clients WHERE phone=? LIMIT 1", arrayOf(number)).use {
            if (it.moveToFirst()) return arrayOf(it.getString(0), it.getString(1))
        }
        return null
    }
    companion object { @Volatile var refreshRequested = false }
}
