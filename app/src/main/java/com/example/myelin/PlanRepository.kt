package com.example.myelin

import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

//talks to firebase for the plans you make yourself
class PlanRepository {

    //your plans inside your own folder in firestore
    //functions so they use your user id at the time they are called after you have signed in
    private fun plansCollection() = userDocument().collection("plans")

    //one document in your folder that holds the plan you have started
    private fun activePlanDocument() = userDocument().collection("settings").document("activePlan")

    //saves a new plan on the io thread
    suspend fun savePlan(plan: StudyPlan) = withContext(Dispatchers.IO) {
        plansCollection().add(plan).await() //firestore makes the document and waits for it to save
    }

    //gets all your plans newest first on the io thread
    //newer plans have bigger ids so biggest first puts the newest at the top
    suspend fun getPlans(): List<StudyPlan> = withContext(Dispatchers.IO) {
        plansCollection()
            .orderBy("id", Query.Direction.DESCENDING)
            .get()
            .await()
            .toObjects(StudyPlan::class.java)
    }

    //finds the plan with this id and deletes it
    suspend fun deletePlan(id: Int) = withContext(Dispatchers.IO) {
        val result = plansCollection().whereEqualTo("id", id).get().await()
        for (document in result.documents) {
            document.reference.delete().await()
        }
    }

    //saves which plan you have started on the io thread
    suspend fun saveActivePlan(activePlan: ActivePlan) = withContext(Dispatchers.IO) {
        activePlanDocument().set(activePlan).await()
    }

    //gets the plan you have started on the io thread
    suspend fun getActivePlan(): ActivePlan = withContext(Dispatchers.IO) {
        val result = activePlanDocument().get().await().toObject(ActivePlan::class.java)
        //if nothing has been saved yet there is no active plan
        if (result == null) {
            ActivePlan()
        } else {
            result
        }
    }
}