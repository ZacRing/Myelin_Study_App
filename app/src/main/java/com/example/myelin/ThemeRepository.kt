package com.example.myelin

import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

//firebase needs default values so it can turn the document back into this
data class ThemeSetting(val darkMode: Boolean = false)

//talks to firebase to remember if you picked dark or light mode
class ThemeRepository {

    //one document that holds your dark mode choice
    private val themeDocument = Firebase.firestore.collection("settings").document("theme")

    //saves your choice on the io thread
    suspend fun saveTheme(darkMode: Boolean) = withContext(Dispatchers.IO) {
        themeDocument.set(ThemeSetting(darkMode)).await()
    }

    //gets your choice on the io thread
    suspend fun getTheme(): Boolean = withContext(Dispatchers.IO) {
        val result = themeDocument.get().await().toObject(ThemeSetting::class.java)
        //if nothing has been saved yet it starts in light mode
        if (result == null) {
            false
        } else {
            result.darkMode
        }
    }
}

