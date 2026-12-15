package com.example.payreminder.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.payreminder.ui.screens.CreateOrderScreen
import com.example.payreminder.ui.screens.LoginScreen
import com.example.payreminder.ui.screens.OrderDetailScreen
import com.example.payreminder.ui.screens.OrderListScreen
import com.example.payreminder.ui.viewmodel.MainViewModel
import com.example.payreminder.ui.viewmodel.UiEvent

@Composable
fun PayReminderApp(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                UiEvent.LoginSucceeded -> {
                    navController.navigate("orders") {
                        popUpTo("login") { inclusive = true }
                        launchSingleTop = true
                    }
                }

                UiEvent.LoggedOut,
                UiEvent.SessionExpired,
                -> {
                    navController.navigate("login") {
                        popUpTo("orders") { inclusive = true }
                        launchSingleTop = true
                    }
                    if (event == UiEvent.SessionExpired) {
                        snackbarHostState.showSnackbar("登录已失效，请重新登录")
                    }
                }

                is UiEvent.OrderCreated -> {
                    navController.navigate("detail/${event.orderId}") {
                        popUpTo("orders")
                    }
                }

                UiEvent.OrderDeleted -> {
                    navController.popBackStack()
                    snackbarHostState.showSnackbar("订单已删除")
                }

                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "start",
            modifier = Modifier.fillMaxSize(),
        ) {
            composable("start") {
                LaunchedEffect(state.initialized) {
                    if (state.initialized) {
                        navController.navigate(if (state.hasSession) "orders" else "login") {
                            popUpTo("start") { inclusive = true }
                        }
                    }
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            composable("login") {
                LoginScreen(
                    initialServerUrl = state.serverUrl,
                    isBusy = state.isBusy,
                    onLogin = viewModel::login,
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
            }

            composable("orders") {
                OrderListScreen(
                    orders = state.orders,
                    isBusy = state.isBusy,
                    onRefresh = { viewModel.refreshOrders() },
                    onLogout = viewModel::logout,
                    onCreate = { navController.navigate("create") },
                    onOpen = { navController.navigate("detail/${it.id}") },
                )
            }

            composable("create") {
                CreateOrderScreen(
                    isBusy = state.isBusy,
                    onBack = { navController.popBackStack() },
                    onCreate = viewModel::createOrder,
                )
            }

            composable(
                route = "detail/{orderId}",
                arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
            ) { entry ->
                val orderId = entry.arguments?.getString("orderId")
                val order = orderId?.let { id -> state.orders.find { it.id == id } }
                OrderDetailScreen(
                    order = order,
                    serverUrl = state.serverUrl,
                    isBusy = state.isBusy,
                    onBack = { navController.popBackStack() },
                    onAddReminder = { request, onSuccess ->
                        if (order != null) {
                            viewModel.addReminder(order.id, request, onSuccess)
                        }
                    },
                    onUpdateReminder = { reminder, request, onSuccess ->
                        if (order != null) {
                            viewModel.updateReminder(
                                order.id,
                                reminder.id,
                                request,
                                onSuccess,
                            )
                        }
                    },
                    onDeleteReminder = { reminder ->
                        if (order != null) {
                            viewModel.deleteReminder(order.id, reminder.id)
                        }
                    },
                    onDeleteOrder = {
                        if (order != null) viewModel.deleteOrder(order.id)
                    },
                    onMessage = viewModel::showMessage,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
        )
    }
}
