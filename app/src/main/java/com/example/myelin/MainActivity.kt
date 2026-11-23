package com.example.myelin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
            MyelinTheme {
                MainFunction()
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
fun MainFunction() {
    //moves between screens
    val navController = rememberNavController()
    //shared between screens
    val myelinViewModel: MyelinViewModel = viewModel()

    val navItemList = listOf(
        NavItem(label = "Home", icon = Icons.Default.Home, screen = Screen.Home),
        NavItem(label = "Plans", icon = Icons.Default.List, screen = Screen.Plans),
        NavItem(label = "Study", icon = Icons.Default.PlayArrow, screen = Screen.Timer),
        NavItem(label = "Progress", icon = Icons.Default.DateRange, screen = Screen.Progress)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = "Myelin") }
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
        //swaps the screen depending on the route
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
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
                PlansListingScreen(onPlanClick = { plan ->
                    myelinViewModel.selectPlan(plan.id)
                    navController.navigate(Screen.PlanDetails.route)
                })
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
                    }
                )
            }
            composable(Screen.Timer.route) {
                TimerScreen(viewModel = myelinViewModel)
            }
            composable(Screen.Progress.route) {
                ProgressScreen(viewModel = myelinViewModel)
            }
        }
    }
}