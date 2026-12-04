package ua.cv.westward.blocker.ui.calllog

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ua.cv.westward.blocker.R
import ua.cv.westward.blocker.model.entity.CallLogEntity
import ua.cv.westward.blocker.model.entity.CallLogEntity.TYPE_INCOMING
import ua.cv.westward.blocker.ui.compose.AppTheme

class CallLogContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun menuDeleteSendsDeleteAction() {
        val actions = mutableListOf<CallLogAction>()

        compose.setContent { AppTheme { CallLogContent(SINGLE_CALL_DATA, onAction = { actions += it }) } }

        compose.onNodeWithText("0991234567").performClick()
        compose.onNodeWithText(context.getString(R.string.call_log_delete_number)).performClick()

        assertEquals(listOf(CallLogAction.Delete(listOf(ENTITY))), actions)
    }

    @Test
    fun buttonReloadSendsReloadAction() {
        val actions = mutableListOf<CallLogAction>()

        compose.setContent { AppTheme { CallLogContent(LOAD_FAILED_DATA, onAction = { actions += it }) } }

        compose.onNodeWithText(context.getString(R.string.reload)).performClick()

        assertEquals(listOf(CallLogAction.Reload), actions)
    }

    companion object {
        private val ENTITY = CallLogEntity(1, "0991234567", System.currentTimeMillis(),
            TYPE_INCOMING, false, 90, false, false)

        private val SINGLE_CALL_DATA = CallLogData(listOf(
            CallDisplayItem.Header("Today"),
            CallDisplayItem.Call(listOf(ENTITY), null, 0, 1)
        ))

        private val LOAD_FAILED_DATA = CallLogData(items = listOf(), loadFailed = true)
    }
}
