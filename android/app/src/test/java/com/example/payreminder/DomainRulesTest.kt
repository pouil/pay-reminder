package com.example.payreminder

import com.example.payreminder.domain.FormRules
import com.example.payreminder.domain.ServerUrl
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainRulesTest {
    @Test
    fun serverUrl_normalizesAndBuildsBuyerLink() {
        assertEquals("http://10.0.2.2:3000", ServerUrl.normalize(" http://10.0.2.2:3000/ "))
        assertEquals(
            "https://example.com/t/order-token",
            ServerUrl.buyerUrl("https://example.com/", "order-token"),
        )
        assertNull(ServerUrl.normalize("10.0.2.2:3000"))
        assertNull(ServerUrl.normalize("https://example.com/api"))
    }

    @Test
    fun orderValidation_acceptsChineseAndDecimalMoney() {
        val errors = FormRules.validateOrder(
            buyer = "王女士",
            item = "手工咖啡礼盒",
            depositAmount = "150.50",
            depositDate = "2026-12-14",
            today = LocalDate.of(2026, 12, 15),
        )

        assertFalse(errors.hasErrors)
    }

    @Test
    fun orderValidation_rejectsMissingAndInvalidFields() {
        val errors = FormRules.validateOrder(
            buyer = "",
            item = "",
            depositAmount = "abc",
            depositDate = "",
            today = LocalDate.of(2026, 12, 15),
        )

        assertEquals("请填写买家称呼", errors.buyer)
        assertEquals("请填写商品信息", errors.item)
        assertEquals("请输入正确的金额，最多保留两位小数", errors.depositAmount)
        assertEquals("请选择定金日期", errors.depositDate)
    }

    @Test
    fun reminderValidation_acceptsChineseAndBoundaries() {
        val errors = FormRules.validateReminder(
            title = "尾款",
            amount = "350",
            due = "2026-12-20",
            remindDays = "60",
            note = "货到后通知",
        )

        assertFalse(errors.hasErrors)
    }

    @Test
    fun reminderValidation_rejectsInvalidValues() {
        val errors = FormRules.validateReminder(
            title = " ",
            amount = "350.123",
            due = "2026-02-30",
            remindDays = "61",
            note = "x".repeat(81),
        )

        assertTrue(errors.hasErrors)
        assertEquals("请填写补款事项", errors.title)
        assertEquals("请输入正确的金额，最多保留两位小数", errors.amount)
        assertEquals("请选择补款到期日", errors.due)
        assertEquals("提前提醒须为 0 至 60 天", errors.remindDays)
        assertEquals("备注最多 80 个字符", errors.note)
    }
}
