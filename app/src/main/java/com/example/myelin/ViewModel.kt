package com.example.myelin
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone

//keeps all the data when the screen rotates and is shared by every screen
class MyelinViewModel : ViewModel() {

    private val userRepository = UserRepository()
    private val repository = SessionRepository()
    private val planRepository = PlanRepository()
    private val badgeRepository = BadgeRepository()
    private val quoteRepository = QuoteRepository()
    private val themeRepository = ThemeRepository()

    //true when the app is in dark mode the theme in main activity reads this
    var darkMode by mutableStateOf(false)

    //logging in main activity shows the login screen when this is false
    var isLoggedIn by mutableStateOf(userRepository.isLoggedIn()) //firebase remembers if you were logged in last time
    var userEmail by mutableStateOf(userRepository.getEmail())
    var authError by mutableStateOf("") //the message shown under the boxes if something goes wrong
    var authLoading by mutableStateOf(false) //true while waiting for firebase so the button shows a spinner

    //navigation same as the dog view model
    var selectedIndex by mutableStateOf(0)
    var selectedPlanId by mutableStateOf(1)
    var activePlanId by mutableStateOf(0) //0 means no plan picked yet
    var activePlanTitle by mutableStateOf("") //the name shown in the top bar
    var activePlanMinutes by mutableStateOf(0) //how long each session is in your plan

    //loads all your own data when you get into the app
    fun start() {
        loadQuote()
        loadTheme()
        loadActivePlan()
        loadPlans()
        loadBadges()
        loadSessions()
    }

    //checks the boxes then logs you in with firebase
    fun logIn(email: String, password: String) {
        if (email.trim() == "" || password == "") {
            authError = "Enter your email and password"
            return
        }
        authError = ""
        authLoading = true
        viewModelScope.launch {
            try {
                userRepository.logIn(email.trim(), password)
                userEmail = userRepository.getEmail()
                isLoggedIn = true //main activity swaps to the app
            } catch (e: Exception) {
                authError = getAuthErrorMessage(e)
            }
            authLoading = false
        }
    }

    //checks the boxes then makes a new account with firebase
    fun signUp(email: String, password: String, confirmPassword: String) {
        //checks everything before asking firebase so the user gets a clear message
        if (email.trim() == "" || password == "") {
            authError = "Enter your email and password"
            return
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            authError = "That doesnt look like an email address"
            return
        } else if (password.length < 6) {
            authError = "Your password needs at least 6 characters"
            return
        } else if (password != confirmPassword) {
            authError = "The passwords dont match"
            return
        }
        authError = ""
        authLoading = true
        viewModelScope.launch {
            try {
                userRepository.signUp(email.trim(), password)
                userEmail = userRepository.getEmail()
                isLoggedIn = true //firebase logs you in straight after signing up
            } catch (e: Exception) {
                authError = getAuthErrorMessage(e)
            }
            authLoading = false
        }
    }

    //logs you out and clears your data off the screen so the next person doesnt see it
    fun logOut() {
        userRepository.logOut()
        resetData()
        isLoggedIn = false //main activity swaps back to the login screen
    }

    //clears the error when you switch between log in and sign up
    fun clearAuthError() {
        authError = ""
    }

    //turns the error from firebase into a message a person can understand
    private fun getAuthErrorMessage(e: Exception): String {
        //weak password has to be checked first because its a type of invalid credentials
        if (e is FirebaseAuthWeakPasswordException) {
            return "Your password needs at least 6 characters"
        } else if (e is FirebaseAuthUserCollisionException) {
            return "There is already an account with this email"
        } else if (e is FirebaseAuthInvalidCredentialsException) {
            return "Wrong email or password"
        } else if (e is FirebaseAuthInvalidUserException) {
            return "No account found with this email"
        } else if (e is FirebaseNetworkException) {
            return "No internet connection"
        } else {
            return "Something went wrong please try again"
        }
    }

    //puts everything back to how it is when the app first opens
    private fun resetData() {
        pauseTimer()
        _seconds.value = 0
        _sessions.value = emptyList()
        _totalSeconds.value = 0
        _todaySeconds.value = 0
        _weekSeconds.value = 0
        _streak.value = 0
        _customPlans.value = emptyList()
        _unlockedBadges.value = emptyList()
        _newBadges.value = emptyList()
        _recommendation.value = Recommendation(planList[3], "You are just getting started so build the habit gently")
        badgesLoaded = false
        activePlanId = 0
        activePlanTitle = ""
        activePlanMinutes = 0
        pomodoroMode = false
        focusFinished = false
        onBreak = false
        darkMode = false
        selectedIndex = 0
        userEmail = ""
    }

    //switches between dark and light mode and saves it to firebase so it stays the same next time
    fun toggleDarkMode() {
        darkMode = !darkMode
        viewModelScope.launch {
            try {
                themeRepository.saveTheme(darkMode)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //gets your dark or light choice from firebase when the app opens
    fun loadTheme() {
        viewModelScope.launch {
            try {
                darkMode = themeRepository.getTheme()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun selectTab(index: Int) {
        selectedIndex = index
    }

    fun selectPlan(id: Int) {
        selectedPlanId = id
    }

    //get the plan that was tapped from your plans or the recommended ones
    fun getSelectedPlan(): StudyPlan {
        val allPlans = _customPlans.value + planList
        for (plan in allPlans) {
            if (plan.id == selectedPlanId) {
                return plan
            }
        }
        return planList[0] //if the plan was deleted show the first one so the app doesnt crash
    }

    fun startPlan(id: Int) {
        setActivePlan(getSelectedPlan())
    }

    //makes a plan your current one and saves it to firebase so its still there when you open the app again
    fun setActivePlan(plan: StudyPlan) {
        activePlanId = plan.id
        activePlanTitle = plan.title //the top bar shows this
        activePlanMinutes = plan.sessionMinutes //the pomodoro timer uses this
        viewModelScope.launch {
            try {
                planRepository.saveActivePlan(
                    ActivePlan(id = activePlanId, title = activePlanTitle, sessionMinutes = activePlanMinutes)
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //gets the plan you had started from firebase when the app opens
    fun loadActivePlan() {
        viewModelScope.launch {
            try {
                val activePlan = planRepository.getActivePlan()
                activePlanId = activePlan.id
                activePlanTitle = activePlan.title
                activePlanMinutes = activePlan.sessionMinutes
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //timer and sessions use stateflow because they use coroutines
    private val _seconds = MutableStateFlow(0)
    val seconds: StateFlow<Int> = _seconds

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning

    private val _sessions = MutableStateFlow<List<StudySession>>(emptyList())
    val sessions: StateFlow<List<StudySession>> = _sessions

    private val _totalSeconds = MutableStateFlow(0)
    val totalSeconds: StateFlow<Int> = _totalSeconds

    private val _todaySeconds = MutableStateFlow(0)
    val todaySeconds: StateFlow<Int> = _todaySeconds

    private val _weekSeconds = MutableStateFlow(0)
    val weekSeconds: StateFlow<Int> = _weekSeconds

    //how many days in a row you have studied
    private val _streak = MutableStateFlow(0)
    val streak: StateFlow<Int> = _streak

    //the plan recommended on the home screen when you dont have a current plan
    //starts as light start until your sessions have loaded
    private val _recommendation = MutableStateFlow(
        Recommendation(planList[3], "You are just getting started so build the habit gently")
    )
    val recommendation: StateFlow<Recommendation> = _recommendation

    //the plans you made yourself
    private val _customPlans = MutableStateFlow<List<StudyPlan>>(emptyList())
    val customPlans: StateFlow<List<StudyPlan>> = _customPlans

    //pomodoro mode
    var pomodoroMode by mutableStateOf(false) //false means the normal stopwatch
    var focusFinished by mutableStateOf(false) //true when the focus time runs out
    var onBreak by mutableStateOf(false) //true while you are on a break
    val breakMinutes = 5

    private val _breakSecondsLeft = MutableStateFlow(0)
    val breakSecondsLeft: StateFlow<Int> = _breakSecondsLeft

    //the ids of every badge you have unlocked
    private val _unlockedBadges = MutableStateFlow<List<String>>(emptyList())
    val unlockedBadges: StateFlow<List<String>> = _unlockedBadges

    //badges you just unlocked the pop up shows these
    private val _newBadges = MutableStateFlow<List<Badge>>(emptyList())
    val newBadges: StateFlow<List<Badge>> = _newBadges

    //stops badges being checked before your saved ones have loaded
    private var badgesLoaded = false

    //the quote of the day starts as a backup quote until the real one loads
    private val _quote = MutableStateFlow(backupQuotes[0])
    val quote: StateFlow<Quote> = _quote
    private var quoteLoaded = false //so it only asks the api once

    //counts up every second without freezing the screen
    fun startTimer() {
        if (_isRunning.value) return
        _isRunning.value = true
        viewModelScope.launch {
            while (_isRunning.value) {
                delay(1000)
                if (_isRunning.value) {
                    _seconds.update { it + 1 }
                    //in pomodoro mode stop when the focus time is up
                    if (pomodoroMode && _seconds.value >= getFocusMinutes() * 60) {
                        pauseTimer()
                        focusFinished = true
                    }
                }
            }
        }
    }

    //the while loop above stops when this is false
    fun pauseTimer() {
        _isRunning.value = false
    }

    //uses the session length from your current plan
    fun getFocusMinutes(): Int {
        //looks for your current plan in your plans and the recommended ones
        val allPlans = _customPlans.value + planList
        for (plan in allPlans) {
            if (plan.id == activePlanId && plan.sessionMinutes > 0) {
                return plan.sessionMinutes
            }
        }
        //if your plans havent loaded yet it uses the length saved with your current plan
        if (activePlanMinutes > 0) {
            return activePlanMinutes
        }
        return 25 //should never get here because pomodoro needs a plan
    }

    //switches between stopwatch and pomodoro but only before you start
    fun changeMode(pomodoro: Boolean) {
        //pomodoro needs a plan so it knows how long each session is
        if (pomodoro && activePlanId == 0) {
            return
        }
        if (!_isRunning.value && _seconds.value == 0) {
            pomodoroMode = pomodoro
        }
    }

    //counts down the break the same way the timer counts up
    fun startBreak() {
        focusFinished = false
        onBreak = true
        _breakSecondsLeft.value = breakMinutes * 60
        viewModelScope.launch {
            while (onBreak && _breakSecondsLeft.value > 0) {
                delay(1000)
                if (onBreak) {
                    _breakSecondsLeft.update { it - 1 }
                }
            }
            onBreak = false //break is over back to studying
        }
    }

    fun skipBreak() {
        onBreak = false
    }

    //stops the timer and saves the session to firebase
    fun finishSession(subject: String) {
        pauseTimer()
        val session = StudySession(
            subject = subject,
            durationSeconds = _seconds.value,
            timestamp = System.currentTimeMillis() //the time right now so we can sort newest first
        )
        _seconds.value = 0
        viewModelScope.launch {
            try {
                repository.saveSession(session)
                loadSessions()
            } catch (e: Exception) {
                e.printStackTrace() //if theres no internet the app doesnt crash
            }
        }
    }

    //gets the sessions from firebase and adds up the total today and this week
    fun loadSessions() {
        viewModelScope.launch {
            try {
                val list = repository.getSessions()
                _sessions.value = list
                //adding up is cpu work so it uses dispatchers default
                withContext(Dispatchers.Default) {
                    val now = System.currentTimeMillis()
                    val oneDay = 24 * 60 * 60 * 1000L //one day in milliseconds
                    var total = 0
                    var today = 0
                    var week = 0
                    for (session in list) {
                        total += session.durationSeconds
                        //if the session was in the last 24 hours
                        if (now - session.timestamp < oneDay) {
                            today += session.durationSeconds
                        }
                        //if the session was in the last 7 days
                        if (now - session.timestamp < 7 * oneDay) {
                            week += session.durationSeconds
                        }
                    }
                    _totalSeconds.value = total
                    _todaySeconds.value = today
                    _weekSeconds.value = week

                    //works out your streak by finding every day you studied
                    val daysStudied = mutableSetOf<Long>()
                    for (session in list) {
                        daysStudied.add(getDayNumber(session.timestamp))
                    }
                    var day = getDayNumber(now)
                    //if you havent studied yet today the streak still counts from yesterday
                    if (!daysStudied.contains(day)) {
                        day = day - 1
                    }
                    //counts back one day at a time until a day was missed
                    var streakCount = 0
                    while (daysStudied.contains(day)) {
                        streakCount++
                        day = day - 1
                    }
                    _streak.value = streakCount

                    //picks a plan for you based on when and how much you study
                    _recommendation.value = recommendPlan(list, total, week)
                }
                checkBadges() //sees if you unlocked anything new
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //looks at your sessions and picks the recommended plan that suits you best
    //the plans in planList are in id order so planList[0] is id 1
    fun recommendPlan(list: List<StudySession>, total: Int, week: Int): Recommendation {
        //adds up how much you studied at night and at the weekend
        var nightSeconds = 0
        var weekendSeconds = 0
        for (session in list) {
            val hour = getHourOfDay(session.timestamp)
            if (hour >= 20 || hour < 4) {
                nightSeconds += session.durationSeconds
            }
            val day = getDayOfWeek(session.timestamp)
            if (day == 5 || day == 6) { //saturday or sunday
                weekendSeconds += session.durationSeconds
            }
        }

        if (total < 3600) {
            return Recommendation(planList[3], "You are just getting started so build the habit gently")
        } else if (week >= 15 * 3600) {
            return Recommendation(planList[0], "You studied over 15 hours this week so you are ready for a big push")
        } else if (nightSeconds * 2 > total) {
            return Recommendation(planList[4], "Most of your studying happens at night")
        } else if (weekendSeconds * 2 > total) {
            return Recommendation(planList[2], "You do most of your studying at the weekend")
        } else {
            return Recommendation(planList[1], "You study regularly so a steady weekly plan suits you")
        }
    }

    //makes a new plan and saves it to firebase
    fun createPlan(
        title: String,
        level: String,
        hoursPerWeek: Int,
        sessionMinutes: Int,
        description: String,
        weeklySchedule: String,
        makeCurrent: Boolean
    ) {
        //finds the biggest id so the new plan gets a new one even after deleting
        var biggestId = 100 //your plans start at 101 so they dont clash with the recommended ones
        for (customPlan in _customPlans.value) {
            if (customPlan.id > biggestId) {
                biggestId = customPlan.id
            }
        }
        val plan = StudyPlan(
            id = biggestId + 1,
            title = title,
            level = level,
            hoursPerWeek = hoursPerWeek,
            sessionMinutes = sessionMinutes,
            description = description,
            weeklySchedule = weeklySchedule
        )
        //if the switch was on it becomes your current plan straight away
        if (makeCurrent) {
            setActivePlan(plan)
        }
        viewModelScope.launch {
            try {
                planRepository.savePlan(plan)
                loadPlans()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //gets your plans from firebase
    fun loadPlans() {
        viewModelScope.launch {
            try {
                _customPlans.value = planRepository.getPlans()
                checkBadges() //making a plan unlocks methodus
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //deletes a session from firebase then reloads the list
    fun deleteSession(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteSession(id)
                loadSessions()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //deletes one of your plans from firebase then reloads the list
    fun deletePlan(id: Int) {
        //if it was your active plan there isnt one anymore
        val wasActive = activePlanId == id
        if (wasActive) {
            activePlanId = 0
            activePlanTitle = "" //clears the top bar
            activePlanMinutes = 0
            pomodoroMode = false //no plan means no pomodoro
        }
        viewModelScope.launch {
            try {
                //clears the active plan in firebase too
                if (wasActive) {
                    planRepository.saveActivePlan(ActivePlan())
                }
                planRepository.deletePlan(id)
                loadPlans()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //gets the badges you already unlocked from firebase when the app opens
    fun loadBadges() {
        viewModelScope.launch {
            try {
                _unlockedBadges.value = badgeRepository.getBadges()
                badgesLoaded = true
                checkBadges()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //works out which badges you have earned and saves any new ones
    fun checkBadges() {
        //waits until your saved badges have loaded so old ones dont pop up again
        if (!badgesLoaded) return

        val sessionList = _sessions.value
        val earned = mutableListOf<String>()
        if (sessionList.isNotEmpty()) {
            earned.add("cogito")
        }
        if (_streak.value >= 3) {
            earned.add("ergo")
        }
        if (_streak.value >= 7) {
            earned.add("sum")
        }
        if (_customPlans.value.isNotEmpty()) {
            earned.add("methodus")
        }
        for (session in sessionList) {
            if (session.durationSeconds >= 3600) {
                earned.add("meditationes")
            }
            val hour = getHourOfDay(session.timestamp)
            if (hour >= 22 || hour < 4) {
                earned.add("noctua")
            }
            if (hour >= 4 && hour < 8) {
                earned.add("aurora")
            }
        }
        if (_totalSeconds.value >= 10 * 3600) {
            earned.add("disco")
        }

        //finds the ones you didnt have before
        val allUnlocked = _unlockedBadges.value.toMutableList()
        val newOnes = mutableListOf<Badge>()
        for (badge in badgeList) {
            if (earned.contains(badge.id) && !allUnlocked.contains(badge.id)) {
                allUnlocked.add(badge.id)
                newOnes.add(badge)
            }
        }

        //shows the pop up and saves them to firebase
        if (newOnes.isNotEmpty()) {
            _unlockedBadges.value = allUnlocked
            _newBadges.value = _newBadges.value + newOnes
            viewModelScope.launch {
                try {
                    badgeRepository.saveBadges(allUnlocked)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    //closes the badge unlocked pop up
    fun dismissNewBadges() {
        _newBadges.value = emptyList()
    }

    //gets the quote of the day from the api or a backup one if theres no internet
    fun loadQuote() {
        if (quoteLoaded) return
        viewModelScope.launch {
            try {
                _quote.value = quoteRepository.getQuoteOfTheDay()
                quoteLoaded = true
            } catch (e: Exception) {
                e.printStackTrace()
                _quote.value = backupQuotes.random() //picks a random one from the app
            }
        }
    }
}

//turns 125 seconds into 02:05
fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val minutesText = if (minutes < 10) "0$minutes" else "$minutes"
    val secondsText = if (seconds < 10) "0$seconds" else "$seconds"
    return "$minutesText:$secondsText"
}

//turns 7530 seconds into 2h 5m 30s
fun formatHours(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return "${hours}h ${minutes}m ${seconds}s"
}

//turns a time into a day number so we can tell which days you studied
fun getDayNumber(time: Long): Long {
    val offset = TimeZone.getDefault().getOffset(time) //so the day changes at midnight where you live
    return (time + offset) / (24 * 60 * 60 * 1000L)
}

//gets the day of the week 0 is monday and 6 is sunday
//day 0 was a thursday so adding 3 lines it up with monday
fun getDayOfWeek(time: Long): Int {
    return ((getDayNumber(time) + 3) % 7).toInt()
}

//a recommended plan and the reason it was picked for you
data class Recommendation(
    val plan: StudyPlan,
    val reason: String
)

//gets the hour of the day from 0 to 23 so we can tell if you studied late or early
fun getHourOfDay(time: Long): Int {
    val offset = TimeZone.getDefault().getOffset(time)
    val millisIntoDay = (time + offset) % (24 * 60 * 60 * 1000L)
    return (millisIntoDay / (60 * 60 * 1000L)).toInt()
}