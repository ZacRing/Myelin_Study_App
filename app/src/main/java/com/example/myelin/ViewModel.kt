package com.example.myelin
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    private val repository = SessionRepository()
    private val planRepository = PlanRepository()
    private val badgeRepository = BadgeRepository()

    //navigation same as the dog view model
    var selectedIndex by mutableStateOf(0)
    var selectedPlanId by mutableStateOf(1)
    var activePlanId by mutableStateOf(0) //0 means no plan picked yet
    var activePlanTitle by mutableStateOf("") //the name shown in the top bar
    var activePlanMinutes by mutableStateOf(0) //how long each session is in your plan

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
                }
                checkBadges() //sees if you unlocked anything new
            } catch (e: Exception) {
                e.printStackTrace()
            }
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

//gets the hour of the day from 0 to 23 so we can tell if you studied late or early
fun getHourOfDay(time: Long): Int {
    val offset = TimeZone.getDefault().getOffset(time)
    val millisIntoDay = (time + offset) % (24 * 60 * 60 * 1000L)
    return (millisIntoDay / (60 * 60 * 1000L)).toInt()
}