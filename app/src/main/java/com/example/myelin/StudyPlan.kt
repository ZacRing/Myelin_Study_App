package com.example.myelin

// the outline for a study plan and its attributes
// every field has a default value so firebase can turn a document back into a plan
data class StudyPlan(
    val id: Int = 0,
    val title: String = "",
    val level: String = "",
    val hoursPerWeek: Int = 0,
    val sessionMinutes: Int = 0,
    val description: String = "",
    val weeklySchedule: String = ""
)

// the recommended plans stored in the app
val planList = listOf(
    StudyPlan(1, "Exam Cram", "Intense", 20, 50,
        "A focused plan for the last few weeks before exams.",
        "Mon to Fri: 3 sessions a day. Sat: 2 review sessions. Sun: rest."),
    StudyPlan(2, "Steady Semester", "Balanced", 10, 25,
        "Short Pomodoro sessions spread across the week to keep on top of lectures.",
        "Mon to Fri: 4 short sessions after college. Weekend: off."),
    StudyPlan(3, "Weekend Warrior", "Balanced", 8, 45,
        "For people who work during the week and study at weekends.",
        "Sat and Sun: 5 sessions each, with a long break at lunch."),
    StudyPlan(4, "Light Start", "Easy", 4, 25,
        "A gentle plan to build a study habit from scratch.",
        "Mon, Wed, Fri: 3 short sessions. Increase when it feels easy."),
    StudyPlan(5, "Night Owl", "Balanced", 12, 40,
        "Sessions scheduled for the evening when you focus best.",
        "Mon to Thu: 4 sessions from 8pm. Fri: 2 review sessions.")
)

//the plan you have started saved to firebase so it stays after closing the app
//every field has a default value so firebase can turn it back into this class
data class ActivePlan(
    val id: Int = 0,
    val title: String = "",
    val sessionMinutes: Int = 0 //used for the pomodoro timer
)