package com.example.myelin

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.key
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.concurrent.TimeUnit
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

//card for each plan tap it to see the details
@Composable
fun PlanCard(plan: StudyPlan, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = plan.title, style = MaterialTheme.typography.titleLarge)
            Text(text = "${plan.level}  ${plan.hoursPerWeek} hours a week")
            Text(text = "${plan.sessionMinutes} minute sessions")
        }
    }
}

//card with an icon and some info same as dogs trust
@Composable
fun InfoCard(icon: ImageVector, title: String, text: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(imageVector = icon, contentDescription = title)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleLarge)
                Text(text = text)
            }
        }
    }
}

//card for a saved session with a delete button
@Composable
fun SessionCard(session: StudySession, onDeleteClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = if (session.subject == "") "No subject" else session.subject, style = MaterialTheme.typography.titleLarge)
                Text(text = "Time: ${formatTime(session.durationSeconds)}")
            }
            IconButton(onClick = onDeleteClick) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete session")
            }
        }
    }
}

//shows your level with a bar to the next one and your streak
@Composable
fun StreakLevelCard(streak: Int, totalSeconds: Int) {
    val level = getLevel(totalSeconds)
    val nextLevel = getNextLevel(level)

    //how far you are between this level and the next one from 0 to 1
    var progress = 1f //full bar if you are at the top level
    if (nextLevel != level) {
        val start = level.hoursNeeded * 3600
        val end = nextLevel.hoursNeeded * 3600
        progress = (totalSeconds - start).toFloat() / (end - start)
    }

    //the bar slides up to the right place instead of jumping
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 1000),
        label = "level"
    )

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Level ${level.number}: ${level.name}", style = MaterialTheme.typography.titleLarge)
                Text(text = "🔥 $streak", style = MaterialTheme.typography.titleLarge)
            }
            Text(text = if (streak == 0) "Study today to start a streak" else "$streak day streak")
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (nextLevel == level) {
                Text(text = "Top level reached!")
            } else {
                Text(text = "${formatHours(nextLevel.hoursNeeded * 3600 - totalSeconds)} to ${nextLevel.name}")
            }
        }
    }
}

//home page with your level streak time studied and a featured plan
@Composable
fun HomeScreen(viewModel: MyelinViewModel, onStartStudyClick: () -> Unit, onPlanClick: (StudyPlan) -> Unit) {
    val totalSeconds by viewModel.totalSeconds.collectAsState()
    val streak by viewModel.streak.collectAsState()

    //loads the sessions from firebase when the screen opens
    LaunchedEffect(Unit) {
        viewModel.loadSessions()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Myelin", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = "Disco ergo sum")
        Spacer(modifier = Modifier.height(16.dp))
        StreakLevelCard(streak = streak, totalSeconds = totalSeconds)
        InfoCard(Icons.Default.DateRange, "Time studied", formatTime(totalSeconds))
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onStartStudyClick, modifier = Modifier.fillMaxWidth()) {
            Text(text = "Start Studying")
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Featured Plan", style = MaterialTheme.typography.titleLarge)
        PlanCard(plan = planList[1], onClick = { onPlanClick(planList[1]) })
    }
}

//scrolling list with your plans first then the recommended ones
@Composable
fun PlansListingScreen(viewModel: MyelinViewModel, onPlanClick: (StudyPlan) -> Unit, onCreatePlanClick: () -> Unit) {
    val customPlans by viewModel.customPlans.collectAsState()

    //loads your plans from firebase when the screen opens
    LaunchedEffect(Unit) {
        viewModel.loadPlans()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Button(onClick = onCreatePlanClick, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Text(text = "Create Your Own Plan")
        }
        LazyColumn {
            items(customPlans + planList) { plan ->
                PlanCard(plan = plan, onClick = { onPlanClick(plan) })
            }
        }
    }
}

//form to make your own plan with a mix of inputs instead of just text boxes
@Composable
fun CreatePlanScreen(viewModel: MyelinViewModel, onDone: () -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf("Balanced") }
    var sessionMinutes by rememberSaveable { mutableStateOf(25) }
    var sessionsPerDay by rememberSaveable { mutableStateOf(2f) } //the slider uses decimal numbers
    var studyDays by remember { mutableStateOf(listOf("Mon", "Wed", "Fri")) }
    var makeCurrent by rememberSaveable { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    val allDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val minuteOptions = listOf(15, 25, 45, 60)
    val levelOptions = listOf("Easy", "Balanced", "Intense")

    //works out the hours a week from the days sessions and minutes so you dont have to
    val sessions = sessionsPerDay.toInt()
    val minutesPerWeek = studyDays.size * sessions * sessionMinutes
    val hoursPerWeek = (minutesPerWeek + 30) / 60 //rounds to the nearest hour

    //scrolls because the form is taller than the screen
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(text = "Create a Plan", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(12.dp))

        //text box for the name
        TextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(text = "Plan name") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        //chips to pick how long each session is
        Text(text = "Session length", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (minutes in minuteOptions) {
                FilterChip(
                    selected = sessionMinutes == minutes,
                    onClick = { sessionMinutes = minutes },
                    label = { Text(text = "$minutes min") }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        //slider for how many sessions a day
        Text(text = "Sessions per day: $sessions", style = MaterialTheme.typography.titleMedium)
        Slider(
            value = sessionsPerDay,
            onValueChange = { sessionsPerDay = it },
            valueRange = 1f..8f,
            steps = 6 //so it snaps to whole numbers 1 to 8
        )
        Spacer(modifier = Modifier.height(8.dp))

        //tap the days you want to study they fill in when picked
        Text(text = "Study days", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (day in allDays) {
                val picked = studyDays.contains(day)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            //takes the day out if it was picked or adds it if it wasnt
                            studyDays = if (picked) studyDays - day else studyDays + day
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day,
                        fontSize = 12.sp,
                        color = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        //chips to pick how hard the plan is
        Text(text = "Intensity", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in levelOptions) {
                FilterChip(
                    selected = level == option,
                    onClick = { level = option },
                    label = { Text(text = option) }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        //text box for the description its optional
        TextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(text = "Description (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        //switch to make it your current plan straight away
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Make this my current plan", style = MaterialTheme.typography.titleMedium)
            Switch(checked = makeCurrent, onCheckedChange = { makeCurrent = it })
        }
        Spacer(modifier = Modifier.height(8.dp))

        //live summary that changes as you pick things
        InfoCard(
            Icons.Default.DateRange,
            if (minutesPerWeek < 60) "$minutesPerWeek minutes a week" else "About $hoursPerWeek hours a week",
            "${studyDays.size} days a week, $sessions sessions of $sessionMinutes minutes a day"
        )

        //only shows if something is wrong
        if (errorMessage != "") {
            Text(text = errorMessage, color = Color.Red)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                if (title == "") {
                    errorMessage = "Give your plan a name"
                } else if (studyDays.isEmpty()) {
                    errorMessage = "Pick at least one day to study"
                } else {
                    //builds the weekly schedule text from the days in order like Mon, Wed, Fri: 2 sessions of 25 minutes
                    var schedule = ""
                    for (day in allDays) {
                        if (studyDays.contains(day)) {
                            if (schedule != "") {
                                schedule += ", "
                            }
                            schedule += day
                        }
                    }
                    schedule += ": $sessions sessions of $sessionMinutes minutes"
                    viewModel.createPlan(
                        title = title,
                        level = level,
                        hoursPerWeek = hoursPerWeek,
                        sessionMinutes = sessionMinutes,
                        description = if (description == "") "My own study plan" else description,
                        weeklySchedule = schedule,
                        makeCurrent = makeCurrent
                    )
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Save Plan")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text(text = "Cancel")
        }
    }
}

//info on the plan you picked
@Composable
fun PlanDetailsScreen(
    plan: StudyPlan,
    isActive: Boolean,
    onStartPlanClick: () -> Unit,
    onBackClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showSchedule by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    //star fades to yellow when its your active plan
    val starColor by animateColorAsState(
        targetValue = if (isActive) Color.Yellow else Color.Gray,
        animationSpec = tween(durationMillis = 500)
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = plan.title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Icon(imageVector = Icons.Default.Star, contentDescription = "Active plan", tint = starColor)
        }
        Text(text = "Level: ${plan.level}")
        Text(text = "${plan.hoursPerWeek} hours a week  ${plan.sessionMinutes} minute sessions")
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = plan.description)
        TextButton(onClick = { showSchedule = !showSchedule }) {
            Text(text = if (showSchedule) "Hide weekly schedule" else "Show weekly schedule")
        }
        //the schedule expands and collapses
        AnimatedVisibility(visible = showSchedule) {
            Text(text = plan.weeklySchedule)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { showDialog = true }, modifier = Modifier.fillMaxWidth()) {
            Text(text = if (isActive) "Plan active start a session" else "Start this plan")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBackClick, modifier = Modifier.fillMaxWidth()) {
            Text(text = "Back to Plans")
        }
        //only your own plans can be deleted they have ids from 101 up
        if (plan.id > 100) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = { showDeleteDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Delete this plan", color = Color.Red)
            }
        }
    }

    //asks before deleting the plan
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "Delete ${plan.title}?") },
            text = { Text(text = "This plan will be gone for good.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteClick()
                }) {
                    Text(text = "Delete", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = "Cancel")
                }
            }
        )
    }

    //confirmation dialog
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(text = "Start ${plan.title}?") },
            text = { Text(text = "This becomes your active plan and takes you to the timer.") },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    onStartPlanClick()
                }) {
                    Text(text = "Start")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}

//the study timer saves to firebase when you finish
@Composable
fun TimerScreen(viewModel: MyelinViewModel) {
    val seconds by viewModel.seconds.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val breakSecondsLeft by viewModel.breakSecondsLeft.collectAsState()
    var subject by rememberSaveable { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var confettiKey by remember { mutableStateOf(0) } //goes up by one every time you save which fires the confetti

    //how long the focus part lasts in pomodoro mode
    val focusSeconds = viewModel.getFocusMinutes() * 60

    //box so the confetti can go on top of everything else
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            //on a break it shows the break countdown instead of the timer
            if (viewModel.onBreak) {
                Text(text = "Break time", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                AnimatedContent(targetState = breakSecondsLeft, label = "break") { time ->
                    Text(text = formatTime(time), fontSize = 64.sp)
                }
                Text(text = "Stretch get some water and rest your eyes")
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(onClick = { viewModel.skipBreak() }, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Skip break")
                }
            } else {
                //pick stopwatch or pomodoro the filled button is the one thats on
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (viewModel.pomodoroMode) {
                        OutlinedButton(onClick = { viewModel.changeMode(false) }, modifier = Modifier.weight(1f)) {
                            Text(text = "Stopwatch")
                        }
                        Button(onClick = { }, modifier = Modifier.weight(1f)) {
                            Text(text = "Pomodoro")
                        }
                    } else {
                        Button(onClick = { }, modifier = Modifier.weight(1f)) {
                            Text(text = "Stopwatch")
                        }
                        OutlinedButton(onClick = { viewModel.changeMode(true) }, modifier = Modifier.weight(1f)) {
                            Text(text = "Pomodoro")
                        }
                    }
                }
                //pomodoro needs a plan so it knows how long each session is
                if (viewModel.activePlanId == 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Start a study plan to use Pomodoro", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(16.dp))
                if (viewModel.pomodoroMode) {
                    //the ring fills up as the focus time goes on and the time counts down
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { seconds.toFloat() / focusSeconds },
                            modifier = Modifier.size(200.dp),
                            strokeWidth = 10.dp
                        )
                        AnimatedContent(targetState = focusSeconds - seconds, label = "pomodoro") { time ->
                            Text(text = formatTime(time), fontSize = 48.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "${viewModel.getFocusMinutes()} minutes focus then a ${viewModel.breakMinutes} minute break")
                } else {
                    //the time animates every time it changes
                    AnimatedContent(targetState = seconds, label = "timer") { time ->
                        Text(text = formatTime(time), fontSize = 64.sp)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                TextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(text = "Subject") }
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { if (isRunning) viewModel.pauseTimer() else viewModel.startTimer() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = if (isRunning) "Pause" else "Start")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { if (seconds > 0) showDialog = true }, //only saves if the timer has been started
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Finish and Save")
                }
                Spacer(modifier = Modifier.height(16.dp))
                LightSensorCard()
            }
        }

        //the confetti a new key makes a new burst every time you save
        if (confettiKey > 0) {
            key(confettiKey) {
                KonfettiView(
                    modifier = Modifier.fillMaxSize(),
                    parties = celebrationParty()
                )
            }
        }
    }

    //asks before saving
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(text = "Session complete!") },
            text = { Text(text = "You studied for ${formatTime(seconds)}. Save it?") },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    viewModel.finishSession(subject)
                    playCelebrationSound(context) //plays the sound
                    confettiKey++ //fires the confetti
                }) {
                    Text(text = "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(text = "Keep going")
                }
            }
        )
    }

    //shows when the pomodoro focus time runs out
    if (viewModel.focusFinished) {
        AlertDialog(
            onDismissRequest = { }, //you have to pick one of the buttons
            title = { Text(text = "Focus session done!") },
            text = { Text(text = "You focused for ${formatTime(seconds)}. Time for a ${viewModel.breakMinutes} minute break.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.finishSession(subject)
                    playCelebrationSound(context)
                    confettiKey++
                    viewModel.startBreak()
                }) {
                    Text(text = "Save and take a break")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.finishSession(subject)
                    playCelebrationSound(context)
                    confettiKey++
                    viewModel.focusFinished = false
                }) {
                    Text(text = "Just save")
                }
            }
        )
    }
}

//list of saved sessions from firebase
@Composable
fun ProgressScreen(viewModel: MyelinViewModel) {
    val sessions by viewModel.sessions.collectAsState()
    val totalSeconds by viewModel.totalSeconds.collectAsState()
    val todaySeconds by viewModel.todaySeconds.collectAsState()
    val weekSeconds by viewModel.weekSeconds.collectAsState()
    var sessionToDeleteId by remember { mutableStateOf("") } //empty means nothing is being deleted

    //loads the sessions from firebase when the screen opens
    LaunchedEffect(Unit) {
        viewModel.loadSessions()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Your Progress", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        InfoCard(Icons.Default.DateRange, "Last 24 hours", formatHours(todaySeconds))
        InfoCard(Icons.Default.DateRange, "Last 7 days", formatHours(weekSeconds))
        InfoCard(Icons.Default.DateRange, "All time", formatHours(totalSeconds))
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "Sessions", style = MaterialTheme.typography.titleLarge)
        if (sessions.isEmpty()) {
            Text(text = "No sessions yet. Finish a session on the Study tab and it will show here.")
        }
        LazyColumn {
            items(sessions) { session ->
                SessionCard(session = session, onDeleteClick = { sessionToDeleteId = session.id })
            }
        }
    }

    //asks before deleting the session
    if (sessionToDeleteId != "") {
        AlertDialog(
            onDismissRequest = { sessionToDeleteId = "" },
            title = { Text(text = "Delete this session?") },
            text = { Text(text = "It will be taken off your progress for good.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSession(sessionToDeleteId)
                    sessionToDeleteId = ""
                }) {
                    Text(text = "Delete", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDeleteId = "" }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}

//shows how bright the room is using the light sensor
@Composable
fun LightSensorCard() {
    val context = LocalContext.current
    //holds the light sensor value
    var lightValue by remember { mutableStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        val lightSensorListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event != null) {
                    lightValue = event.values[0] //gets the light value
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        //some phones dont have a light sensor so check first
        if (lightSensor == null) {
            hasSensor = false
        } else {
            sensorManager.registerListener(
                lightSensorListener,
                lightSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        //stops listening when you leave the screen so it doesnt waste battery
        onDispose {
            sensorManager.unregisterListener(lightSensorListener)
        }
    }

    //picks a message depending on how bright it is
    val message = if (!hasSensor) {
        "This phone has no light sensor"
    } else if (lightValue < 50) {
        "Too dark to study turn on a light"
    } else if (lightValue < 300) {
        "A bit dim but okay"
    } else {
        "Good light for studying"
    }

    InfoCard(Icons.Default.Info, "Light: $lightValue lx", message)
}

//plays the celebration sound when a session is saved
fun playCelebrationSound(context: Context) {
    val mediaPlayer = MediaPlayer.create(context, R.raw.celebrate)
    mediaPlayer.start()
    //frees up the player when the sound is finished
    mediaPlayer.setOnCompletionListener {
        mediaPlayer.release()
    }
}


//the confetti burst for finishing a session in myelins colours
fun celebrationParty(): List<Party> {
    val party = Party(
        speed = 0f,
        maxSpeed = 30f,
        damping = 0.9f, //how quickly the pieces slow down
        spread = 360, //shoots out in every direction
        colors = listOf(0x7C4DFF, 0x448AFF, 0xFFC107, 0x69F0AE, 0xFF4081), //purple blue gold green pink
        emitter = Emitter(duration = 100, TimeUnit.MILLISECONDS).max(100), //100 pieces in one quick burst
        position = Position.Relative(0.5, 0.3) //middle of the screen near the top
    )
    return listOf(party)
}


//a bigger burst of confetti from both sides for unlocking a badge
fun badgeParty(): List<Party> {
    val left = Party(
        speed = 0f,
        maxSpeed = 40f,
        damping = 0.9f,
        spread = 360,
        colors = listOf(0x7C4DFF, 0x448AFF, 0xFFC107, 0x69F0AE, 0xFF4081),
        emitter = Emitter(duration = 300, TimeUnit.MILLISECONDS).max(150),
        position = Position.Relative(0.25, 0.3)
    )
    val right = Party(
        speed = 0f,
        maxSpeed = 40f,
        damping = 0.9f,
        spread = 360,
        colors = listOf(0x7C4DFF, 0x448AFF, 0xFFC107, 0x69F0AE, 0xFF4081),
        emitter = Emitter(duration = 300, TimeUnit.MILLISECONDS).max(150),
        position = Position.Relative(0.75, 0.3)
    )
    return listOf(left, right)
}

//all the badges unlocked ones in colour and locked ones faded with a lock
@Composable
fun BadgesScreen(viewModel: MyelinViewModel) {
    val unlocked by viewModel.unlockedBadges.collectAsState()

    //counts how many you have unlocked
    var count = 0
    for (badge in badgeList) {
        if (unlocked.contains(badge.id)) {
            count++
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Achievements", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = "Cogito ergo sum. Disco ergo sum.", fontStyle = FontStyle.Italic)
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = "$count of ${badgeList.size} unlocked")
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { count.toFloat() / badgeList.size },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        //two badges in each row
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(badgeList) { badge ->
                BadgeCard(badge = badge, isUnlocked = unlocked.contains(badge.id))
            }
        }
    }
}

//one badge card faded with a lock if you havent unlocked it yet
@Composable
fun BadgeCard(badge: Badge, isUnlocked: Boolean) {
    Card(modifier = Modifier.fillMaxWidth().alpha(if (isUnlocked) 1f else 0.4f)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = if (isUnlocked) badge.emoji else "🔒", fontSize = 36.sp)
            Text(text = badge.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(text = badge.meaning, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = badge.howToUnlock, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

//pop up when you unlock a badge with a big confetti burst on top
@Composable
fun BadgeUnlockedPopup(badges: List<Badge>, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)) //darkens the screen behind
            .clickable { }, //stops taps going through to the screen behind
        contentAlignment = Alignment.Center
    ) {
        Card(modifier = Modifier.padding(32.dp)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (badges.size == 1) "Badge unlocked!" else "${badges.size} badges unlocked!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                for (badge in badges) {
                    Text(text = badge.emoji, fontSize = 48.sp)
                    Text(text = badge.name, style = MaterialTheme.typography.titleLarge)
                    Text(text = badge.meaning, fontStyle = FontStyle.Italic)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                Button(onClick = onDismiss) {
                    Text(text = "Disco ergo sum")
                }
            }
        }
        //the confetti goes over the top of the card
        KonfettiView(
            modifier = Modifier.fillMaxSize(),
            parties = badgeParty()
        )
    }
}