package ua.cv.westward.blocker.ui.callog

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
import ua.cv.westward.blocker.ui.calllog.CallDisplayItem
import ua.cv.westward.blocker.ui.calllog.CallLogAction
import ua.cv.westward.blocker.ui.calllog.CallLogContent
import ua.cv.westward.blocker.ui.calllog.CallLogData
import ua.cv.westward.blocker.ui.compose.AppTheme

class CallLogContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun menuDeleteSendsDeleteAction() {
        val entity = CallLogEntity(1, "0991234567", System.currentTimeMillis(),
            TYPE_INCOMING, false, 90, false, false)
        val data = CallLogData(listOf(
            CallDisplayItem.Header("Today"),
            CallDisplayItem.Call(entity, null, 0, 1, 1)
        ))
        val actions = mutableListOf<CallLogAction>()

        compose.setContent { AppTheme { CallLogContent(data, onAction = { actions += it }) } }

        compose.onNodeWithText("0991234567").performClick()
        compose.onNodeWithText(context.getString(R.string.call_log_delete_number)).performClick()

        assertEquals(listOf(CallLogAction.Delete(entity)), actions)
    }
}
