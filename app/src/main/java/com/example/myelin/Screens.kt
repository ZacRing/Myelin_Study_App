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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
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

//scrolling list with a card for each plan
@Composable
fun PlansListingScreen(onPlanClick: (StudyPlan) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(planList) { plan ->
            PlanCard(plan = plan, onClick = { onPlanClick(plan) })
        }
    }
}

//info on the plan you picked
@Composable
fun PlanDetailsScreen(
    plan: StudyPlan,
    isActive: Boolean,
    onStartPlanClick: () -> Unit,
    onBackClick: () -> Unit
) {
    var showSchedule by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }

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

    //loads the sessions from firebase when the screen opens
    LaunchedEffect(Unit) {
        viewModel.loadSessions()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Your Progress", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = "Total studied: ${formatTime(totalSeconds)}")
        Spacer(modifier = Modifier.height(12.dp))
        if (sessions.isEmpty()) {
            Text(text = "No sessions yet. Finish a session on the Study tab and it will show here.")
        }
        LazyColumn {
            items(sessions) { session ->
                InfoCard(
                    Icons.Default.DateRange,
                    if (session.subject == "") "No subject" else session.subject,
                    "Time: ${formatTime(session.durationSeconds)}"
                )
            }
        }
    }
}