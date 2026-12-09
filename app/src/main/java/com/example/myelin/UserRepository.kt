package com.example.myelin

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

//talks to firebase authentication for logging in signing up and logging out
class UserRepository {

    //true if someone is already logged in firebase remembers you even after closing the app
    fun isLoggedIn(): Boolean {
        return FirebaseAuth.getInstance().currentUser != null
    }

    //the email of whoever is logged in
    fun getEmail(): String {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            return ""
        }
        return user.email ?: "" //?: means use an empty string if the email is missing
    }

    //logs in with an email and password on the io thread
    suspend fun logIn(email: String, password: String) = withContext(Dispatchers.IO) {
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).await()
    }

    //makes a new account firebase logs you in straight away after
    suspend fun signUp(email: String, password: String) = withContext(Dispatchers.IO) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password).await()
    }

    //logs you out on this phone
    fun logOut() {
        FirebaseAuth.getInstance().signOut()
    }
}

//your own folder in firestore it looks like users then your user id
//every repository saves inside this so you only ever see your own data
fun userDocument(): DocumentReference {
    val user = FirebaseAuth.getInstance().currentUser
    if (user == null) {
        throw Exception("not logged in") //the try catch in the view model stops this crashing the app
    }
    return FirebaseFirestore.getInstance().collection("users").document(user.uid)
}