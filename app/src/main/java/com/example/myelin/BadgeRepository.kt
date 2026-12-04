package com.example.myelin

import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

//talks to firebase for the badges you have unlocked
class BadgeRepository {

    //one document that holds the ids of every badge you have unlocked
    private val badgesDocument = Firebase.firestore.collection("settings").document("badges")

    //saves your unlocked badges on the io thread
    suspend fun saveBadges(unlocked: List<String>) = withContext(Dispatchers.IO) {
        badgesDocument.set(SavedBadges(unlocked)).await()
    }

    //gets your unlocked badges on the io thread
    suspend fun getBadges(): List<String> = withContext(Dispatchers.IO) {
        val result = badgesDocument.get().await().toObject(SavedBadges::class.java)
        //if nothing has been saved yet you have no badges
        if (result == null) {
            emptyList()
        } else {
            result.unlocked
        }
    }
}