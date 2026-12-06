package ua.cv.westward.blocker.ui.calllog

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.ui.compose.AppTheme

class CallLogContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val actions = mutableListOf<CallLogAction>()

    @Test
    fun menuDeleteSendsDeleteAction() {
        compose.setContent { AppTheme { CallLogContent(SINGLE_CALL_DATA, onAction = { actions += it }) }}

        compose.onNodeWithText(SINGLE_ENTITY.phoneNumber).performClick()
        compose.onNodeWithText(context.getString(R.string.call_log_delete_number)).performClick()

        assertEquals(listOf(CallLogAction.Delete(listOf(SINGLE_ENTITY))), actions)
    }

    @Test
    fun menuDeleteSendsWholeGroup() {
        compose.setContent { AppTheme { CallLogContent(MULTI_CALL_DATA, onAction = { actions += it }) }}

        compose.onNodeWithText(MULTI_ENTITY1.phoneNumber).performClick()
        compose.onNodeWithText(context.getString(R.string.call_log_delete_number)).performClick()

        assertEquals(listOf(CallLogAction.Delete(listOf(MULTI_ENTITY1, MULTI_ENTITY2))), actions)
    }

    @Test
    fun buttonReloadSendsReloadAction() {
        compose.setContent { AppTheme { CallLogContent(LOAD_FAILED_DATA, onAction = { actions += it }) }}

        compose.onNodeWithText(context.getString(R.string.reload)).performClick()

        assertEquals(listOf(CallLogAction.Reload), actions)
    }

    @Test
    fun multiCallsHasItemsCounter() {
        compose.setContent { AppTheme { CallLogContent(MULTI_CALL_DATA, onAction = {}) }}
        compose.onNodeWithText("(2)").assertExists()
    }

    companion object {
        private val SINGLE_ENTITY = callEntityOf(1, "0991234567", duration = 90)
        private val MULTI_ENTITY1 = callEntityOf(2, "0501112233", duration = 60)
        private val MULTI_ENTITY2 = callEntityOf(3, "0501112233", duration = 100)

        private val SINGLE_CALL_DATA = CallLogData(listOf(
            CallDisplayItem.Header("Today"),
            CallDisplayItem.Call(listOf(SINGLE_ENTITY), null, 0, 1)
        ))

        private val MULTI_CALL_DATA = CallLogData(listOf(
            CallDisplayItem.Header("Today"),
            CallDisplayItem.Call(listOf(MULTI_ENTITY1, MULTI_ENTITY2), null, 0, 1),
        ))

        private val LOAD_FAILED_DATA = CallLogData(items = listOf(), loadFailed = true)
    }
}
