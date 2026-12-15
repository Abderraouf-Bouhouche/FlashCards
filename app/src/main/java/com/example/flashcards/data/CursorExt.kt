package com.example.flashcards.data

import android.database.Cursor

internal fun Cursor.indexOf(name: String): Int = getColumnIndexOrThrow(name)

internal fun Cursor.long(name: String): Long = getLong(indexOf(name))

internal fun Cursor.longOrNull(name: String): Long? {
    val index = indexOf(name)
    return if (isNull(index)) null else getLong(index)
}

internal fun Cursor.int(name: String): Int = getInt(indexOf(name))

internal fun Cursor.double(name: String): Double = getDouble(indexOf(name))

internal fun Cursor.text(name: String): String = getString(indexOf(name)) ?: ""
