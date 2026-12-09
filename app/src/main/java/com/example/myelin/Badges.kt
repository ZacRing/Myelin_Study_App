package com.example.myelin

//a badge you unlock by studying named after descartes and the latin he wrote in
data class Badge(
    val id: String,
    val emoji: String,
    val name: String,
    val meaning: String,
    val howToUnlock: String
)

//all the badges in order cogito ergo sum gets spelled out as you go
val badgeList = listOf(
    Badge("cogito", "💭", "Cogito", "I think", "Finish your first study session"),
    Badge("ergo", "🔗", "Ergo", "Therefore", "Study 3 days in a row"),
    Badge("sum", "🧠", "Sum", "I am", "Study 7 days in a row"),
    Badge("methodus", "📜", "Methodus", "The method", "Create your own study plan"),
    Badge("meditationes", "🧘", "Meditationes", "Meditations", "Study for over an hour in one session"),
    Badge("noctua", "🦉", "Noctua", "The owl", "Study after 10pm"),
    Badge("aurora", "🌅", "Aurora", "The dawn", "Study before 8am"),
    Badge("disco", "🎓", "Disco Ergo Sum", "I learn therefore I am", "Study for 10 hours in total")
)

//the list of badges you have unlocked saved in firebase
//it has a default value so firebase can turn it back into this class
data class SavedBadges(
    val unlocked: List<String> = emptyList()
)