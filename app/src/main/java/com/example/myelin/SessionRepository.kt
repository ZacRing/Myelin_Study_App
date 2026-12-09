package com.example.myelin

import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

//talks to firebase for your study sessions
class SessionRepository {

    //your sessions inside your own folder in firestore
    //its a function so it uses your user id at the time its called after you have signed in
    private fun sessionsCollection() = userDocument().collection("sessions")

    //suspend so it can wait for the internet without freezing the app
    //dispatchers io is for network and database stuff
    suspend fun saveSession(session: StudySession) = withContext(Dispatchers.IO) {
        val newDoc = sessionsCollection().document() //firestore makes a unique id
        newDoc.set(session.copy(id = newDoc.id)).await() //waits for the save to finish
    }

    //gets all your sessions newest first
    suspend fun getSessions(): List<StudySession> = withContext(Dispatchers.IO) {
        sessionsCollection()
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(StudySession::class.java)
    }

    //deletes one session using its id
    suspend fun deleteSession(id: String) = withContext(Dispatchers.IO) {
        sessionsCollection().document(id).delete().await()
    }
}