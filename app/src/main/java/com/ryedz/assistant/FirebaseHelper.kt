package com.ryedz.assistant

import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue

object FirebaseHelper {
    private val db = FirebaseDatabase.getInstance().reference

    fun saveHistory(q: String, a: String) {
        val data = mapOf("q" to q, "a" to a, "ts" to ServerValue.TIMESTAMP)
        db.child("history").push().setValue(data)
    }
}
