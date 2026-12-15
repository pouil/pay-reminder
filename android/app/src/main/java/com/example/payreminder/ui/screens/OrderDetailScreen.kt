package com.example.payreminder.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.payreminder.data.model.Order
import com.example.payreminder.data.model.Reminder
import com.example.payreminder.data.model.ReminderRequest
import com.example.payreminder.domain.FormRules
import com.example.payreminder.domain.ReminderFormErrors
import com.example.payreminder.domain.ServerUrl
import com.example.payreminder.ui.components.DatePickerField
import com.example.payreminder.ui.components.QrCodeGenerator
import com.example.payreminder.ui.theme.Forest700
import com.example.payreminder.ui.theme.Forest900

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    order: Order?,
    serverUrl: String,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAddReminder: (ReminderRequest, onSuccess: () -> Unit) -> Unit,
    onUpdateReminder: (Reminder, ReminderRequest, onSuccess: () -> Unit) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    onDeleteOrder: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var title by rememberSaveable(order?.id) { mutableStateOf("") }
    var amount by rememberSaveable(order?.id) { mutableStateOf("") }
    var due by rememberSaveable(order?.id) { mutableStateOf("") }
    var remindDays by rememberSaveable(order?.id) { mutableStateOf("3") }
    var note by rememberSaveable(order?.id) { mutableStateOf("") }
    var errors by remember(order?.id) { mutableStateOf(ReminderFormErrors()) }
    var editingId by rememberSaveable(order?.id) { mutableStateOf<String?>(null) }
    var deleteReminderTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteOrder by rememberSaveable { mutableStateOf(false) }
    var showQr by rememberSaveable { mutableStateOf(false) }

    fun clearForm() {
        title = ""
        amount = ""
        due = ""
        remindDays = "3"
        note = ""
        errors = ReminderFormErrors()
        editingId = null
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("订单详情", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        if (order == null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
            ) {
                Text("订单不存在或已删除", style = MaterialTheme.typography.titleMedium)
            }
            return@Scaffold
        }

        val buyerUrl = ServerUrl.buyerUrl(serverUrl, order.token)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OrderSummaryCard(order)
            BuyerLinkCard(
                buyerUrl = buyerUrl,
                localOnly = isLocalOnlyServer(serverUrl),
                onCopy = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(ClipData.newPlainText("买家链接", buyerUrl))
                    Toast.makeText(context, "买家链接已复制", Toast.LENGTH_SHORT).show()
                },
                onOpen = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(buyerUrl)))
                    }.onFailure { onMessage("没有可以打开链接的浏览器") }
                },
                onShowQr = { showQr = true },
            )

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                shape = RoundedCornerShape(22.dp),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        if (editingId == null) "添加补款日程" else "编辑补款日程",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "同一订单可以添加多条补款安排。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(18.dp))

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it.take(30)
                            errors = errors.copy(title = null)
                        },
                        label = { Text("事项") },
                        placeholder = { Text("例如：尾款") },
                        supportingText = { Text(errors.title ?: "${title.length}/30") },
                        isError = errors.title != null,
                        singleLine = true,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_title"),
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = {
                            amount = it.filter { char ->
                                char.isDigit() || char == '.'
                            }.take(12)
                            errors = errors.copy(amount = null)
                        },
                        label = { Text("金额（元）") },
                        placeholder = { Text("例如：350") },
                        supportingText = { Text(errors.amount ?: "最多保留两位小数") },
                        isError = errors.amount != null,
                        singleLine = true,
                        enabled = !isBusy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_amount"),
                    )
                    Spacer(Modifier.height(12.dp))

                    DatePickerField(
                        label = "补款到期日",
                        value = due,
                        error = errors.due,
                        enabled = !isBusy,
                        onValueChange = {
                            due = it
                            errors = errors.copy(due = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = remindDays,
                        onValueChange = {
                            remindDays = it.filter(Char::isDigit).take(2)
                            errors = errors.copy(remindDays = null)
                        },
                        label = { Text("提前提醒天数") },
                        supportingText = {
                            Text(errors.remindDays ?: "0 表示仅在到期当天提醒，最多 60 天")
                        },
                        isError = errors.remindDays != null,
                        singleLine = true,
                        enabled = !isBusy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_days"),
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = note,
                        onValueChange = {
                            note = it.take(80)
                            errors = errors.copy(note = null)
                        },
                        label = { Text("备注") },
                        placeholder = { Text("例如：货到后通知") },
                        supportingText = { Text(errors.note ?: "${note.length}/80") },
                        isError = errors.note != null,
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_note"),
                    )
                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val validation = FormRules.validateReminder(
                                title = title,
                                amount = amount,
                                due = due,
                                remindDays = remindDays,
                                note = note,
                            )
                            errors = validation
                            if (!validation.hasErrors) {
                                val request = ReminderRequest(
                                    title = title.trim(),
                                    amount = amount.trim(),
                                    due = due,
                                    remindDays = remindDays.toInt(),
                                    note = note.trim(),
                                )
                                val currentEditing = editingId
                                if (currentEditing == null) {
                                    onAddReminder(request) { clearForm() }
                                } else {
                                    val reminder = order.reminders.find { it.id == currentEditing }
                                    if (reminder != null) {
                                        onUpdateReminder(reminder, request) { clearForm() }
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_reminder"),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (editingId == null) "添加补款日程" else "保存修改",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (editingId != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { clearForm() },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("取消编辑")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "补款日程",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "${order.reminders.size} 条",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (order.reminders.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(
                        "还没有补款日程，请填写上方内容后点击“添加补款日程”。",
                        modifier = Modifier.padding(18.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                order.reminders.forEach { reminder ->
                    ReminderCard(
                        reminder = reminder,
                        isEditing = reminder.id == editingId,
                        enabled = !isBusy,
                        onEdit = {
                            editingId = reminder.id
                            title = reminder.title
                            amount = reminder.amount
                            due = reminder.due
                            remindDays = reminder.remindDays.toString()
                            note = reminder.note
                            errors = ReminderFormErrors()
                        },
                        onDelete = { deleteReminderTarget = reminder.id },
                    )
                }
            }

            TextButton(
                onClick = { showDeleteOrder = true },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.size(8.dp))
                Text("删除整个订单", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    deleteReminderTarget?.let { targetId ->
        AlertDialog(
            onDismissRequest = { deleteReminderTarget = null },
            title = { Text("删除这条补款日程？") },
            text = { Text("删除后，买家日历会在下次刷新时移除对应提醒。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteReminderTarget = null
                        val reminder = order?.reminders?.find { it.id == targetId }
                        if (reminder != null) onDeleteReminder(reminder)
                    },
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteReminderTarget = null }) {
                    Text("返回")
                }
            },
        )
    }

    if (showDeleteOrder && order != null) {
        AlertDialog(
            onDismissRequest = { showDeleteOrder = false },
            title = { Text("删除整个订单？") },
            text = { Text("订单和全部补款日程都会被删除，买家链接也会失效。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteOrder = false
                        onDeleteOrder()
                    },
                ) {
                    Text("确认删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteOrder = false }) {
                    Text("返回")
                }
            },
        )
    }

    if (showQr && order != null) {
        BuyerQrDialog(
            buyerUrl = ServerUrl.buyerUrl(serverUrl, order.token),
            onDismiss = { showQr = false },
        )
    }
}

@Composable
private fun OrderSummaryCard(order: Order) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Forest900),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(Modifier.padding(22.dp)) {
            Text(
                "${order.buyer} * ${order.item}",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "定金：¥${order.depositAmount.ifBlank { "-" }}（${order.depositDate.ifBlank { "-" }} 已收）",
                color = Color(0xFFD6E5D8),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun BuyerLinkCard(
    buyerUrl: String,
    localOnly: Boolean,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onShowQr: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                "买家提醒链接",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                buyerUrl,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            if (localOnly) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "当前是模拟器或本机地址，实体手机无法打开。请将服务器地址改为电脑局域网 IP 或公网 HTTPS 地址。",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("复制")
                }
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("打开")
                }
                OutlinedButton(
                    onClick = onShowQr,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.QrCode2, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("二维码")
                }
            }
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: Reminder,
    isEditing: Boolean,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isEditing) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                "${reminder.title} · ¥${reminder.amount}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Forest900,
            )
            Spacer(Modifier.height(8.dp))
            Text("到期日期：${reminder.due}")
            Text(
                if (reminder.remindDays > 0) {
                    "提前提醒：${reminder.remindDays} 天及到期当天"
                } else {
                    "提前提醒：仅到期当天"
                },
            )
            if (reminder.note.isNotBlank()) {
                Text(
                    "备注：${reminder.note}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, enabled = enabled) {
                    Icon(Icons.Outlined.Edit, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("编辑")
                }
                TextButton(onClick = onDelete, enabled = enabled) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.size(6.dp))
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BuyerQrDialog(
    buyerUrl: String,
    onDismiss: () -> Unit,
) {
    val bitmap = remember(buyerUrl) {
        QrCodeGenerator.generate(buyerUrl)
    }
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "扫描二维码打开买家协会提醒",
                    color = Forest900,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(16.dp))
                if (bitmap != null) {
                    Box(
                        modifier = Modifier
                            .background(Color.White)
                            .padding(8.dp),
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "买家提醒二维码",
                            modifier = Modifier.size(280.dp),
                        )
                    }
                } else {
                    Text("二维码生成失败")
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    buyerUrl,
                    color = Color(0xFF64776B),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onDismiss) {
                    Text("关闭")
                }
            }
        }
    }
}

private fun isLocalOnlyServer(serverUrl: String): Boolean {
    return Regex("""^https?://(10\.0\.2\.2|127\.0\.0\.1|localhost)(?::|/|$)""")
        .containsMatchIn(serverUrl)
}
