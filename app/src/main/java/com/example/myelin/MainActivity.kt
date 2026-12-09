package com.example.myelin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myelin.ui.theme.MyelinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //enableEdgeToEdge()
        setContent {
            //the view model is made out here so the theme can read dark mode from it
            val myelinViewModel: MyelinViewModel = viewModel()
            MyelinTheme(darkTheme = myelinViewModel.darkMode) {
                //shows the login screen until you are logged in then the app
                if (myelinViewModel.isLoggedIn) {
                    MainFunction(myelinViewModel)
                } else {
                    AuthScreen(viewModel = myelinViewModel)
                }
            }
        }
    }
}

//each of the screens routes
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Plans : Screen("study_plans")
    object Timer : Screen("timer")
    object Progress : Screen("progress")
    object PlanDetails : Screen("plan_details")
    object CreatePlan : Screen("create_plan")
    object Badges : Screen("badges")
}

//for each button in the bottom bar
data class NavItem(
    val label: String,
    val icon: ImageVector,
    val screen: Screen
)

//topbar is an experimental api so kotlin needs this
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFunction(myelinViewModel: MyelinViewModel) {
    //moves between screens
    val navController = rememberNavController()

    //badges you just unlocked
    val newBadges by myelinViewModel.newBadges.collectAsState()

    //true while the are you sure you want to log out box is showing
    var showLogOutDialog by remember { mutableStateOf(false) }

    //loads all your data when you get into the app
    //this runs again every time someone logs in because the app is shown again
    LaunchedEffect(Unit) {
        myelinViewModel.start()
    }

    val navItemList = listOf(
        NavItem(label = "Home", icon = Icons.Default.Home, screen = Screen.Home),
        NavItem(label = "Plans", icon = Icons.Default.List, screen = Screen.Plans),
        NavItem(label = "Study", icon = Icons.Default.PlayArrow, screen = Screen.Timer),
        NavItem(label = "Progress", icon = Icons.Default.DateRange, screen = Screen.Progress),
        NavItem(label = "Badges", icon = Icons.Default.Star, screen = Screen.Badges)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        //the little neuron logo next to the name
                        Image(
                            painter = painterResource(id = R.drawable.myelin_logo),
                            contentDescription = "Myelin logo",
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = "Myelin", style = MaterialTheme.typography.titleLarge)
                            //shows your current plan on every screen
                            if (myelinViewModel.activePlanTitle != "") {
                                Text(
                                    text = "Current plan: ${myelinViewModel.activePlanTitle}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                },
                actions = {
                    //moon in light mode sun in dark mode tap it to switch
                    IconButton(onClick = { myelinViewModel.toggleDarkMode() }) {
                        Text(text = if (myelinViewModel.darkMode) "☀️" else "🌙", fontSize = 22.sp)
                    }
                    //log out button
                    IconButton(onClick = { showLogOutDialog = true }) {
                        Icon(imageVector = Icons.Default.ExitToApp, contentDescription = "Log out")
                    }
                }
            )
        },
        bottomBar = {
            BottomAppBar {
                NavigationBar {
                    navItemList.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = myelinViewModel.selectedIndex == index,
                            onClick = {
                                myelinViewModel.selectTab(index)
                                //dont reload the screen we are on
                                if (navController.currentDestination?.route != item.screen.route) {
                                    navController.navigate(item.screen.route) {
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                            label = { Text(text = item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        //box so the badge pop up can go on top of any screen
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            //swaps the screen depending on the route
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        viewModel = myelinViewModel,
                        onStartStudyClick = {
                            myelinViewModel.selectTab(2)
                            navController.navigate(Screen.Timer.route)
                        },
                        onPlanClick = { plan ->
                            myelinViewModel.selectPlan(plan.id)
                            navController.navigate(Screen.PlanDetails.route)
                        }
                    )
                }
                composable(Screen.Plans.route) {
                    PlansListingScreen(
                        viewModel = myelinViewModel,
                        onPlanClick = { plan ->
                            myelinViewModel.selectPlan(plan.id)
                            navController.navigate(Screen.PlanDetails.route)
                        },
                        onCreatePlanClick = {
                            navController.navigate(Screen.CreatePlan.route)
                        }
                    )
                }
                composable(Screen.CreatePlan.route) {
                    CreatePlanScreen(
                        viewModel = myelinViewModel,
                        onDone = {
                            myelinViewModel.selectTab(1)
                            navController.navigate(Screen.Plans.route)
                        }
                    )
                }
                composable(Screen.PlanDetails.route) {
                    PlanDetailsScreen(
                        plan = myelinViewModel.getSelectedPlan(),
                        isActive = myelinViewModel.activePlanId == myelinViewModel.selectedPlanId,
                        onStartPlanClick = {
                            myelinViewModel.startPlan(myelinViewModel.selectedPlanId)
                            myelinViewModel.selectTab(2)

                            navController.navigate(Screen.Timer.route)
                        },
                        onBackClick = {
                            myelinViewModel.selectTab(1)
                            navController.navigate(Screen.Plans.route)

                        },
                        onDeleteClick = {
                            //go back to the plans list first then delete the plan
                            val planId = myelinViewModel.selectedPlanId
                            myelinViewModel.selectTab(1)
                            navController.navigate(Screen.Plans.route)
                            myelinViewModel.deletePlan(planId)
                        }
                    )
                }
                composable(Screen.Timer.route) {
                    TimerScreen(viewModel = myelinViewModel)
                }
                composable(Screen.Progress.route) {
                    ProgressScreen(viewModel = myelinViewModel)
                }
                composable(Screen.Badges.route) {
                    BadgesScreen(viewModel = myelinViewModel)
                }
            }

            //badge unlocked pop up shows on top of whatever screen you are on
            if (newBadges.isNotEmpty()) {
                BadgeUnlockedPopup(
                    badges = newBadges,
                    onDismiss = { myelinViewModel.dismissNewBadges() }
                )
            }
        }
    }

    //asks before logging out
    if (showLogOutDialog) {
        AlertDialog(
            onDismissRequest = { showLogOutDialog = false },
            title = { Text(text = "Log out?") },
            text = { Text(text = "You are logged in as ${myelinViewModel.userEmail}") },
            confirmButton = {
                TextButton(onClick = {
                    showLogOutDialog = false
                    myelinViewModel.logOut()
                }) {
                    Text(text = "Log out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogOutDialog = false }) {
                    Text(text = "Cancel")
                }
            }
        )
    }
}