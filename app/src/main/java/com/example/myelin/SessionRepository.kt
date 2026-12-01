package com.example.myelin

import com.google.firebase.Firebase
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

//the only class that talks to firebase
class SessionRepository {

    //the sessions collection in the firestore database
    private val sessionsCollection = Firebase.firestore.collection("sessions")

    //suspend so it can wait for the internet without freezing the app
    //dispatchers io is for network and database stuff
    suspend fun saveSession(session: StudySession) = withContext(Dispatchers.IO) {
        val newDoc = sessionsCollection.document() //firestore makes a unique id
        newDoc.set(session.copy(id = newDoc.id)).await() //waits for the save to finish
    }

    //gets all the sessions newest first
    suspend fun getSessions(): List<StudySession> = withContext(Dispatchers.IO) {
        sessionsCollection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(StudySession::class.java)
    }

    //deletes one session using its id
    suspend fun deleteSession(id: String) = withContext(Dispatchers.IO) {
        sessionsCollection.document(id).delete().await()
    }
}