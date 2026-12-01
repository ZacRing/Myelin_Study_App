package com.example.myelin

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

//home page with total time studied and a featured plan
@Composable
fun HomeScreen(viewModel: MyelinViewModel, onStartStudyClick: () -> Unit, onPlanClick: (StudyPlan) -> Unit) {
    val totalSeconds by viewModel.totalSeconds.collectAsState()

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

//form to make your own plan
@Composable
fun CreatePlanScreen(viewModel: MyelinViewModel, onDone: () -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var schedule by rememberSaveable { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Create a Plan", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(12.dp))
        TextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(text = "Plan name") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = hours,
            onValueChange = { hours = it },
            label = { Text(text = "Hours per week") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = minutes,
            onValueChange = { minutes = it },
            label = { Text(text = "Minutes per session") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(text = "Description") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = schedule,
            onValueChange = { schedule = it },
            label = { Text(text = "Weekly schedule") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        //only shows if something is wrong
        if (errorMessage != "") {
            Text(text = errorMessage, color = Color.Red)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                //turns the text into a number or null if its not a number
                val hoursNumber = hours.toIntOrNull()
                val minutesNumber = minutes.toIntOrNull()
                if (title == "") {
                    errorMessage = "Give your plan a name"
                } else if (hoursNumber == null || minutesNumber == null) {
                    errorMessage = "Hours and minutes need to be numbers"
                } else {
                    viewModel.createPlan(title, hoursNumber, minutesNumber, description, schedule)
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
        //only your own plans can be deleted not the recommended ones
        if (plan.level == "Custom") {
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
    var subject by rememberSaveable { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        //the time animates every time it changes
        AnimatedContent(targetState = seconds, label = "timer") { time ->
            Text(text = formatTime(time), fontSize = 64.sp)
        }
        Spacer(modifier = Modifier.height(24.dp))
        TextField(
            value = subject,
            onValueChange = { subject = it },
            label = { Text(text = "Subject") }
        )
        Spacer(modifier = Modifier.height(24.dp))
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
        Spacer(modifier = Modifier.height(24.dp))
        LightSensorCard()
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