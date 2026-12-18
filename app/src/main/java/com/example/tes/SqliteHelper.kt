package com.example.tes

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class SqliteHelper(context: Context) : SQLiteOpenHelper(context, "GudangOffline.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE barang (id INTEGER PRIMARY KEY, kode TEXT, nama TEXT, stok INTEGER, harga REAL, foto TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        db.execSQL("DROP TABLE IF EXISTS barang")
        onCreate(db)
    }

    fun simpanCacheBarang(list: List<ModelBarang>) {
        val db = writableDatabase
        db.delete("barang", null, null)
        list.forEach {
            val v = ContentValues().apply {
                put("id", it.id); put("kode", it.kode); put("nama", it.nama)
                put("stok", it.stok); put("harga", it.harga); put("foto", it.foto)
            }
            db.insert("barang", null, v)
        }
        db.close()
    }

    fun ambilCacheBarang(): List<ModelBarang> {
        val list = mutableListOf<ModelBarang>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM barang", null)
        if (cursor.moveToFirst()) {
            do {
                list.add(ModelBarang(cursor.getInt(0), cursor.getString(1), cursor.getString(2), cursor.getInt(3), cursor.getDouble(4), cursor.getString(5) ?: ""))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }
}