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

//keeps all the data when the screen rotates and is shared by every screen
class MyelinViewModel : ViewModel() {

    private val repository = SessionRepository()
    private val planRepository = PlanRepository()

    //navigation same as the dog view model
    var selectedIndex by mutableStateOf(0)
    var selectedPlanId by mutableStateOf(1)
    var activePlanId by mutableStateOf(0) //0 means no plan picked yet
    var activePlanTitle by mutableStateOf("") //the name shown in the top bar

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
        activePlanId = id
        activePlanTitle = getSelectedPlan().title //saves the name so the top bar can show it
        //saves it to firebase so its still there when you open the app again
        viewModelScope.launch {
            try {
                planRepository.saveActivePlan(ActivePlan(id = activePlanId, title = activePlanTitle))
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

    //the plans you made yourself
    private val _customPlans = MutableStateFlow<List<StudyPlan>>(emptyList())
    val customPlans: StateFlow<List<StudyPlan>> = _customPlans

    //counts up every second without freezing the screen
    fun startTimer() {
        if (_isRunning.value) return
        _isRunning.value = true
        viewModelScope.launch {
            while (_isRunning.value) {
                delay(1000)
                if (_isRunning.value) {
                    _seconds.update { it + 1 }
                }
            }
        }
    }

    //the while loop above stops when this is false
    fun pauseTimer() {
        _isRunning.value = false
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
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    //makes a new plan and saves it to firebase
    fun createPlan(title: String, hoursPerWeek: Int, sessionMinutes: Int, description: String, weeklySchedule: String) {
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
            level = "Custom",
            hoursPerWeek = hoursPerWeek,
            sessionMinutes = sessionMinutes,
            description = description,
            weeklySchedule = weeklySchedule
        )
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