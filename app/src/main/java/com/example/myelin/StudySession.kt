package com.example.myelin

// one study session saved to Firestore as a document
// every field needs a default value so Firestore can turn a document back into this class
data class StudySession(
    val id: String = "",
    val subject: String = "",
    val durationSeconds: Int = 0,
    val timestamp: Long = 0L
)