package com.example.payreminder

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.payreminder.ui.screens.CreateOrderScreen
import com.example.payreminder.ui.theme.PayreminderTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class CreateOrderScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyForm_showsValidationAndDoesNotCreate() {
        var created = false
        composeRule.setContent {
            PayreminderTheme {
                CreateOrderScreen(
                    isBusy = false,
                    onBack = {},
                    onCreate = { created = true },
                )
            }
        }

        composeRule.onNodeWithTag("create_order").performClick()
        composeRule.onNodeWithText("请填写买家称呼").assertIsDisplayed()
        composeRule.onNodeWithText("请填写商品信息").assertIsDisplayed()
        composeRule.onNodeWithText("请填写定金金额").assertIsDisplayed()
        assertFalse(created)
    }

    @Test
    fun buyerField_acceptsChineseInput() {
        composeRule.setContent {
            PayreminderTheme {
                CreateOrderScreen(
                    isBusy = false,
                    onBack = {},
                    onCreate = {},
                )
            }
        }

        composeRule.onNodeWithTag("order_buyer").performTextInput("王女士")
        composeRule.onNodeWithText("王女士").assertExists()
    }
}
