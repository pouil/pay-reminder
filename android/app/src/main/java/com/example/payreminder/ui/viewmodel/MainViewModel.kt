package com.example.payreminder.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.payreminder.data.local.SettingsStore
import com.example.payreminder.data.model.Order
import com.example.payreminder.data.model.OrderRequest
import com.example.payreminder.data.model.Reminder
import com.example.payreminder.data.model.ReminderRequest
import com.example.payreminder.data.network.AppException
import com.example.payreminder.data.repository.PayReminderRepository
import com.example.payreminder.domain.ServerUrl
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val DEFAULT_SERVER_URL = "http://127.0.0.1:3000"

data class MainUiState(
    val initialized: Boolean = false,
    val serverUrl: String = DEFAULT_SERVER_URL,
    val hasSession: Boolean = false,
    val orders: List<Order> = emptyList(),
    val isBusy: Boolean = false,
)

sealed interface UiEvent {
    data object LoginSucceeded : UiEvent
    data object LoggedOut : UiEvent
    data object SessionExpired : UiEvent
    data class OrderCreated(val orderId: String) : UiEvent
    data object OrderDeleted : UiEvent
    data class Message(val text: String) : UiEvent
}

class MainViewModel(
    private val repository: PayReminderRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var sessionCookie: String? = null

    init {
        viewModelScope.launch {
            val settings = settingsStore.read()
            sessionCookie = settings.sessionCookie
            _state.update {
                it.copy(
                    initialized = true,
                    serverUrl = when (settings.serverUrl) {
                        null, "http://10.0.2.2:3000" -> DEFAULT_SERVER_URL
                        else -> settings.serverUrl
                    },
                    hasSession = settings.sessionCookie != null,
                )
            }
            if (settings.sessionCookie != null) {
                refreshOrders(showLoading = true)
            }
        }
    }

    fun login(serverUrl: String, pin: String) {
        if (_state.value.isBusy) return
        val normalized = ServerUrl.normalize(serverUrl)
        if (normalized == null) {
            _events.tryEmit(UiEvent.Message("请输入完整的 http:// 或 https:// 服务地址"))
            return
        }
        if (pin.isBlank()) {
            _events.tryEmit(UiEvent.Message("请输入管理口令"))
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                val cookie = repository.login(normalized, pin)
                settingsStore.saveLogin(normalized, cookie)
                sessionCookie = cookie
                _state.update {
                    it.copy(
                        serverUrl = normalized,
                        hasSession = true,
                        isBusy = false,
                    )
                }
                _events.emit(UiEvent.LoginSucceeded)
                refreshOrders(showLoading = true)
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun refreshOrders(showLoading: Boolean = true) {
        val cookie = sessionCookie ?: return
        viewModelScope.launch {
            if (showLoading) _state.update { it.copy(isBusy = true) }
            try {
                val orders = repository.getOrders(_state.value.serverUrl, cookie)
                _state.update { it.copy(orders = orders, isBusy = false) }
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun createOrder(request: OrderRequest) {
        if (_state.value.isBusy) return
        val cookie = sessionCookie ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                val order = repository.createOrder(_state.value.serverUrl, cookie, request)
                _state.update {
                    it.copy(
                        orders = listOf(order) + it.orders,
                        isBusy = false,
                    )
                }
                _events.emit(UiEvent.OrderCreated(order.id))
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun deleteOrder(orderId: String) {
        if (_state.value.isBusy) return
        val cookie = sessionCookie ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                repository.deleteOrder(_state.value.serverUrl, cookie, orderId)
                _state.update {
                    it.copy(
                        orders = it.orders.filterNot { order -> order.id == orderId },
                        isBusy = false,
                    )
                }
                _events.emit(UiEvent.OrderDeleted)
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun addReminder(
        orderId: String,
        request: ReminderRequest,
        onSuccess: () -> Unit,
    ) {
        if (_state.value.isBusy) return
        val cookie = sessionCookie ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                repository.addReminder(_state.value.serverUrl, cookie, orderId, request)
                val orders = repository.getOrders(_state.value.serverUrl, cookie)
                _state.update { it.copy(orders = orders, isBusy = false) }
                onSuccess()
                _events.emit(UiEvent.Message("补款日程已添加"))
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun updateReminder(
        orderId: String,
        reminderId: String,
        request: ReminderRequest,
        onSuccess: () -> Unit,
    ) {
        if (_state.value.isBusy) return
        val cookie = sessionCookie ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                val updated = repository.updateReminder(
                    _state.value.serverUrl,
                    cookie,
                    orderId,
                    reminderId,
                    request,
                )
                updateLocalReminder(orderId, updated)
                _state.update { it.copy(isBusy = false) }
                onSuccess()
                _events.emit(UiEvent.Message("补款日程已更新"))
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun deleteReminder(orderId: String, reminderId: String) {
        if (_state.value.isBusy) return
        val cookie = sessionCookie ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true) }
            try {
                repository.deleteReminder(
                    _state.value.serverUrl,
                    cookie,
                    orderId,
                    reminderId,
                )
                _state.update {
                    it.copy(
                        orders = it.orders.map { order ->
                            if (order.id == orderId) {
                                order.copy(
                                    reminders = order.reminders.filterNot { reminder ->
                                        reminder.id == reminderId
                                    },
                                )
                            } else {
                                order
                            }
                        },
                        isBusy = false,
                    )
                }
                _events.emit(UiEvent.Message("补款日程已删除"))
            } catch (error: Exception) {
                _state.update { it.copy(isBusy = false) }
                handleError(error)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            settingsStore.clearSession()
            sessionCookie = null
            _state.update {
                it.copy(
                    hasSession = false,
                    orders = emptyList(),
                )
            }
            _events.emit(UiEvent.LoggedOut)
        }
    }

    fun showMessage(message: String) {
        _events.tryEmit(UiEvent.Message(message))
    }

    private fun updateLocalReminder(orderId: String, updated: Reminder) {
        _state.update {
            it.copy(
                orders = it.orders.map { order ->
                    if (order.id == orderId) {
                        order.copy(
                            reminders = order.reminders.map { reminder ->
                                if (reminder.id == updated.id) updated else reminder
                            },
                        )
                    } else {
                        order
                    }
                },
            )
        }
    }

    private suspend fun handleError(error: Exception) {
        val appError = error as? AppException
        if (appError?.statusCode == 401) {
            settingsStore.clearSession()
            sessionCookie = null
            _state.update {
                it.copy(
                    hasSession = false,
                    orders = emptyList(),
                    isBusy = false,
                )
            }
            _events.emit(UiEvent.SessionExpired)
        } else {
            _events.emit(UiEvent.Message(appError?.message ?: error.message ?: "操作失败"))
        }
    }
}

class MainViewModelFactory(
    private val repository: PayReminderRepository,
    private val settingsStore: SettingsStore,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository, settingsStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
