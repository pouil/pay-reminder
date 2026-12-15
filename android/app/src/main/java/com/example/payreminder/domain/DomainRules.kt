package com.example.payreminder.domain

import java.math.BigDecimal
import java.net.URI
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException

object ServerUrl {
    fun normalize(input: String): String? {
        val value = input.trim().trimEnd('/')
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            return null
        }

        return runCatching {
            val uri = URI(value)
            val hasValidScheme = uri.scheme == "http" || uri.scheme == "https"
            val hasNoExtraPath = uri.path.isNullOrBlank() || uri.path == "/"
            val hasNoQuery = uri.query == null && uri.fragment == null
            if (hasValidScheme && !uri.host.isNullOrBlank() && hasNoExtraPath && hasNoQuery) {
                value
            } else {
                null
            }
        }.getOrNull()
    }

    fun buyerUrl(serverUrl: String, token: String): String {
        return serverUrl.trimEnd('/') + "/t/" + token
    }
}

data class OrderFormErrors(
    val buyer: String? = null,
    val item: String? = null,
    val depositAmount: String? = null,
    val depositDate: String? = null,
) {
    val hasErrors: Boolean
        get() = listOf(buyer, item, depositAmount, depositDate).any { it != null }
}

data class ReminderFormErrors(
    val title: String? = null,
    val amount: String? = null,
    val due: String? = null,
    val remindDays: String? = null,
    val note: String? = null,
) {
    val hasErrors: Boolean
        get() = listOf(title, amount, due, remindDays, note).any { it != null }
}

object FormRules {
    private val beijingZone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val moneyPattern = Regex("""^\d{1,10}(\.\d{1,2})?$""")

    fun todayInBeijing(): LocalDate = LocalDate.now(beijingZone)

    fun parseDate(value: String): LocalDate? {
        return try {
            LocalDate.parse(value)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun validateOrder(
        buyer: String,
        item: String,
        depositAmount: String,
        depositDate: String,
        today: LocalDate = todayInBeijing(),
    ): OrderFormErrors {
        val trimmedBuyer = buyer.trim()
        val trimmedItem = item.trim()
        val parsedDate = parseDate(depositDate)

        return OrderFormErrors(
            buyer = when {
                trimmedBuyer.isBlank() -> "请填写买家称呼"
                trimmedBuyer.length > 40 -> "买家称呼最多 40 个字符"
                else -> null
            },
            item = when {
                trimmedItem.isBlank() -> "请填写商品信息"
                trimmedItem.length > 60 -> "商品信息最多 60 个字符"
                else -> null
            },
            depositAmount = validateMoney(depositAmount, "请填写定金金额"),
            depositDate = when {
                parsedDate == null -> "请选择定金日期"
                parsedDate.isAfter(today) -> "定金日期不能晚于今天"
                else -> null
            },
        )
    }

    fun validateReminder(
        title: String,
        amount: String,
        due: String,
        remindDays: String,
        note: String,
    ): ReminderFormErrors {
        val trimmedTitle = title.trim()
        val days = remindDays.toIntOrNull()

        return ReminderFormErrors(
            title = when {
                trimmedTitle.isBlank() -> "请填写补款事项"
                trimmedTitle.length > 30 -> "事项最多 30 个字符"
                else -> null
            },
            amount = validateMoney(amount, "请填写补款金额"),
            due = if (parseDate(due) == null) "请选择补款到期日" else null,
            remindDays = if (days == null || days !in 0..60) {
                "提前提醒须为 0 至 60 天"
            } else {
                null
            },
            note = if (note.length > 80) "备注最多 80 个字符" else null,
        )
    }

    private fun validateMoney(value: String, emptyMessage: String): String? {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return emptyMessage
        if (!moneyPattern.matches(trimmed) || trimmed.length > 12) {
            return "请输入正确的金额，最多保留两位小数"
        }
        return if (BigDecimal(trimmed) < BigDecimal.ZERO) "金额不能为负数" else null
    }
}
