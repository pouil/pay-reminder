package com.example.payreminder.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.payreminder.data.model.OrderRequest
import com.example.payreminder.domain.FormRules
import com.example.payreminder.domain.OrderFormErrors
import com.example.payreminder.ui.components.DatePickerField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateOrderScreen(
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreate: (OrderRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    var buyer by rememberSaveable { mutableStateOf("") }
    var item by rememberSaveable { mutableStateOf("") }
    var depositAmount by rememberSaveable { mutableStateOf("") }
    var depositDate by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableStateOf(OrderFormErrors()) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("新建订单", fontWeight = FontWeight.SemiBold)
                        Text(
                            "收到定金后创建",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isBusy) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                "填写定金信息",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "创建后进入订单页，再逐条添加补款日程。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = buyer,
                onValueChange = {
                    buyer = it.take(40)
                    errors = errors.copy(buyer = null)
                },
                label = { Text("买家称呼") },
                placeholder = { Text("例如：王女士") },
                supportingText = {
                    Text(errors.buyer ?: "${buyer.length}/40")
                },
                isError = errors.buyer != null,
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_buyer"),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = item,
                onValueChange = {
                    item = it.take(60)
                    errors = errors.copy(item = null)
                },
                label = { Text("商品") },
                placeholder = { Text("例如：手工咖啡礼盒") },
                supportingText = {
                    Text(errors.item ?: "${item.length}/60")
                },
                isError = errors.item != null,
                singleLine = true,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_item"),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = depositAmount,
                onValueChange = {
                    depositAmount = it.filter { char ->
                        char.isDigit() || char == '.'
                    }.take(12)
                    errors = errors.copy(depositAmount = null)
                },
                label = { Text("已收定金金额（元）") },
                placeholder = { Text("例如：150") },
                supportingText = {
                    Text(errors.depositAmount ?: "最多保留两位小数")
                },
                isError = errors.depositAmount != null,
                singleLine = true,
                enabled = !isBusy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_amount"),
            )
            Spacer(Modifier.height(14.dp))

            DatePickerField(
                label = "定金日期",
                value = depositDate,
                error = errors.depositDate,
                enabled = !isBusy,
                onValueChange = {
                    depositDate = it
                    errors = errors.copy(depositDate = null)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deposit_date"),
            )
            Spacer(Modifier.height(26.dp))

            Button(
                onClick = {
                    val validation = FormRules.validateOrder(
                        buyer = buyer,
                        item = item,
                        depositAmount = depositAmount,
                        depositDate = depositDate,
                    )
                    errors = validation
                    if (!validation.hasErrors) {
                        onCreate(
                            OrderRequest(
                                buyer = buyer.trim(),
                                item = item.trim(),
                                depositAmount = depositAmount.trim(),
                                depositDate = depositDate,
                            ),
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_order"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("创建订单", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBack,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("取消")
            }
        }
    }
}
