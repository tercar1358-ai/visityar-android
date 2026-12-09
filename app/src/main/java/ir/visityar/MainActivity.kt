package ir.visityar.app

import android.app.Activity
import android.app.role.RoleManager
import android.os.Bundle
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import org.json.JSONArray
import org.json.JSONObject

class Db(context: Context) : SQLiteOpenHelper(context, "visityar.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE clients(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, phone TEXT UNIQUE, notes TEXT)")
        db.execSQL("CREATE TABLE visits(id INTEGER PRIMARY KEY AUTOINCREMENT, client_id INTEGER, date TEXT, tooth_type TEXT, teeth_count REAL, materials REAL, distance REAL, special REAL, treatment TEXT, total REAL)")
        db.execSQL("CREATE TABLE prices(id INTEGER PRIMARY KEY CHECK(id=1), visit REAL, tooth REAL, material REAL, distance REAL, special REAL)")
        db.execSQL("INSERT INTO prices VALUES(1,0,0,0,0,0)")
        db.execSQL("CREATE TABLE messages(id INTEGER PRIMARY KEY AUTOINCREMENT, client_id INTEGER, direction TEXT, body TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP)")
        db.execSQL("CREATE TABLE calls(id INTEGER PRIMARY KEY AUTOINCREMENT, client_id INTEGER, phone TEXT, direction TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP, note TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun addClient(name:String, phone:String, notes:String): Boolean = try {
        val v=ContentValues().apply { put("name",name); put("phone",phone); put("notes",notes) }
        writableDatabase.insertOrThrow("clients", null, v) > 0
    } catch (_:Exception) { false }
    fun clients(): List<Array<String>> {
        val out= mutableListOf<Array<String>>()
        readableDatabase.rawQuery("SELECT id,name,COALESCE(phone,''),COALESCE(notes,'') FROM clients ORDER BY name", null).use { c ->
            while(c.moveToNext()) out.add(arrayOf(c.getString(0),c.getString(1),c.getString(2),c.getString(3)))
        }
        return out
    }
    fun addVisit(clientId:Int, date:String, tooth:String, count:Double, materials:Double, distance:Double, special:Double, treatment:String, total:Double) {
        val v=ContentValues().apply {
            put("client_id",clientId); put("date",date); put("tooth_type",tooth); put("teeth_count",count)
            put("materials",materials); put("distance",distance); put("special",special); put("treatment",treatment); put("total",total)
        }
        writableDatabase.insert("visits",null,v)
    }
    fun priceValues(): DoubleArray {
        readableDatabase.rawQuery("SELECT visit,tooth,material,distance,special FROM prices WHERE id=1",null).use {
            if(it.moveToFirst()) return DoubleArray(5){i->it.getDouble(i)}
        }
        return DoubleArray(5)
    }
    fun savePrices(p:DoubleArray) {
        val v=ContentValues().apply { put("visit",p[0]);put("tooth",p[1]);put("material",p[2]);put("distance",p[3]);put("special",p[4]) }
        writableDatabase.update("prices",v,"id=1",null)
    }
    fun backup(): JSONObject {
        val result=JSONObject()
        for (table in listOf("clients","visits","prices","messages","calls")) {
            val arr=JSONArray()
            readableDatabase.rawQuery("SELECT * FROM $table",null).use { c ->
                while(c.moveToNext()) {
                    val row=JSONObject()
                    for(i in 0 until c.columnCount) row.put(c.getColumnName(i), if(c.isNull(i)) JSONObject.NULL else c.getString(i))
                    arr.put(row)
                }
            }
            result.put(table,arr)
        }
        return result
    }
    fun restore(json:JSONObject) {
        val db=writableDatabase; db.beginTransaction()
        try {
            for(t in listOf("clients","visits","prices","messages","calls")) {
                db.delete(t,null,null)
                val a=json.optJSONArray(t) ?: continue
                for(i in 0 until a.length()) {
                    val o=a.getJSONObject(i); val v=ContentValues(); val keys=o.keys()
                    while(keys.hasNext()) { val k=keys.next(); if(o.isNull(k)) v.putNull(k) else v.put(k,o.getString(k)) }
                    db.insert(t,null,v)
                }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
}

class MainActivity : Activity() {
    private lateinit var db: Db
    private lateinit var body: LinearLayout
    private val purple=0xFF6656C9.toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); db=Db(this)
        val scroll=ScrollView(this)
        val page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(22,22,22,28); setBackgroundColor(0xFFF7F7FC.toInt()) }
        scroll.addView(page); setContentView(scroll)
        page.addView(TextView(this).apply { text="ویزیت‌یار"; textSize=28f; setTextColor(purple); gravity=Gravity.CENTER; setTypeface(null,Typeface.BOLD); setPadding(0,12,0,18) })
        val nav=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }; page.addView(nav)
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(0,18,0,0) }; page.addView(body)
        listOf("خانه","مشتریان","ویزیت جدید","تعریف قیمت‌ها","پشتیبان‌گیری").forEach { label ->
            nav.addView(Button(this).apply { text=label; textSize=10f; setOnClickListener { show(label) } },LinearLayout.LayoutParams(0,-2,1f))
        }
        show("خانه")
    }
    private fun txt(s:String, size:Float=16f)=TextView(this).apply { text=s; textSize=size; setTextColor(0xFF25243A.toInt()); setPadding(4,10,4,10) }
    private fun field(hint:String, numeric:Boolean=false)=EditText(this).apply {
        this.hint=hint; textSize=15f; setSingleLine(true)
        if(numeric) inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }
    private fun button(s:String, action:()->Unit) { body.addView(Button(this).apply { text=s; setOnClickListener { action() } }) }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun show(tab:String) {
        body.removeAllViews(); body.addView(txt(tab,23f))
        when(tab) {
            "خانه" -> {
                body.addView(txt("مدیریت پرونده مشتریان، تماس‌ها و ویزیت‌ها"))
                button("انتخاب ویزیت‌یار به‌عنوان شماره‌گیر پیش‌فرض") {
                    val rm=getSystemService(RoleManager::class.java)
                    if(rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER))
                        startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER),50)
                    else toast(if(rm.isRoleHeld(RoleManager.ROLE_DIALER)) "ویزیت‌یار شماره‌گیر پیش‌فرض است" else "این نقش در دستگاه در دسترس نیست")
                }
                button("ثبت مشتری جدید") { show("مشتریان") }
                button("ثبت ویزیت جدید") { show("ویزیت جدید") }
                body.addView(txt("برای نمایش پرونده هنگام تماس، شماره تماس مشتری باید در بخش مشتریان با همان قالب شماره ثبت شده باشد.",14f))
            }
            "مشتریان" -> {
                val name=field("نام و نام خانوادگی"); val phone=field("شماره تماس"); val notes=field("یادداشت پرونده")
                body.addView(name);body.addView(phone);body.addView(notes)
                button("ذخیره مشتری") {
                    if(name.text.isBlank() || phone.text.isBlank()) toast("نام و شماره تماس الزامی است")
                    else if(db.addClient(name.text.toString(),phone.text.toString(),notes.text.toString())) { toast("مشتری ذخیره شد"); show("مشتریان") }
                    else toast("شماره تکراری است یا ذخیره انجام نشد")
                }
                body.addView(txt("فهرست مشتریان",18f))
                db.clients().forEach { c -> body.addView(txt("${c[1]}   |   ${c[2]}\n${c[3]}").apply { setBackgroundColor(0xFFEAE7FA.toInt()) }) }
            }
            "ویزیت جدید" -> {
                val clients=db.clients()
                if(clients.isEmpty()) { body.addView(txt("ابتدا یک مشتری ثبت کنید.")); return }
                val spinner=Spinner(this); spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,clients.map { "${it[1]} - ${it[2]}" }); body.addView(spinner)
                val date=field("تاریخ ویزیت"); val tooth=field("نوع دندان"); val count=field("تعداد دندان‌ها",true)
                val materials=field("هزینه مواد اضافه بر سازمان",true); val distance=field("هزینه مسافت",true)
                val special=field("هزینه بیماری خاص",true); val treatment=field("طرح درمان / شرح خدمات")
                listOf(date,tooth,count,materials,distance,special,treatment).forEach { body.addView(it) }
                val p=db.priceValues()
                body.addView(txt("تعرفه‌ها: ویزیت ${p[0]} | هر دندان ${p[1]} | مواد ${p[2]} | مسافت ${p[3]} | بیماری خاص ${p[4]}"))
                button("محاسبه و ذخیره فاکتور") {
                    val n=count.text.toString().toDoubleOrNull() ?: 0.0; val m=materials.text.toString().toDoubleOrNull() ?: 0.0
                    val d=distance.text.toString().toDoubleOrNull() ?: 0.0; val sp=special.text.toString().toDoubleOrNull() ?: 0.0
                    val total=p[0]+n*p[1]+m+p[2]+d+p[3]+sp+p[4]
                    db.addVisit(clients[spinner.selectedItemPosition][0].toInt(),date.text.toString(),tooth.text.toString(),n,m,d,sp,treatment.text.toString(),total)
                    toast("فاکتور ذخیره شد. مبلغ کل: ${total.toLong()}")
                }
            }
            "تعریف قیمت‌ها" -> {
                val old=db.priceValues(); val labels=listOf("هزینه پایه ویزیت","قیمت هر دندان","هزینه پایه مواد اضافه","هزینه پایه مسافت","هزینه پایه بیماری خاص")
                val inputs=labels.mapIndexed { i,s -> field("$s (${old[i]})",true).also { body.addView(it) } }
                button("ذخیره تعرفه‌ها") { db.savePrices(DoubleArray(5){i->inputs[i].text.toString().toDoubleOrNull() ?: old[i]}); toast("تعرفه‌ها ذخیره شد") }
            }
            "پشتیبان‌گیری" -> {
                body.addView(txt("فایل JSON شامل پرونده‌ها و اطلاعات برنامه است؛ آن را محرمانه نگه دارید."))
                button("خروجی پشتیبان") {
                    val i=android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(android.content.Intent.CATEGORY_OPENABLE); type="application/json"; putExtra(android.content.Intent.EXTRA_TITLE,"visityar-backup.json") }
                    startActivityForResult(i,41)
                }
                button("بازیابی از فایل") {
                    val i=android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(android.content.Intent.CATEGORY_OPENABLE); type="application/json" }
                    startActivityForResult(i,42)
                }
            }
        }
    }
    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:android.content.Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(resultCode!=RESULT_OK || data?.data==null) return
        try {
            if(requestCode==41) { contentResolver.openOutputStream(data.data!!)?.use { it.write(db.backup().toString(2).toByteArray(Charsets.UTF_8)) }; toast("پشتیبان ساخته شد") }
            else if(requestCode==42) { val raw=contentResolver.openInputStream(data.data!!)?.bufferedReader()?.readText() ?: ""; db.restore(JSONObject(raw)); toast("بازیابی انجام شد"); show("خانه") }
        } catch(e:Exception) { toast("خطا: ${e.message}") }
    }
}
