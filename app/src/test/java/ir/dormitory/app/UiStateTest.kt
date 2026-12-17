package ir.dormitory.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.*
import androidx.room.Room
import ir.dormitory.app.data.local.DormDatabase
import ir.dormitory.app.data.repository.LocalAccounts
import ir.dormitory.app.domain.*
import ir.dormitory.app.ui.DormTheme
import ir.dormitory.app.ui.screens.*
import ir.dormitory.app.ui.viewmodel.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class UiStateTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var db: DormDatabase
    private lateinit var session: DormRepository

    @Before fun init() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), DormDatabase::class.java).build()
        session = runBlocking { LocalAccounts(db).login("0106")!! }
    }

    @After fun close() {
        session.logout()
        db.close()
    }

    @Test fun t13FormSurvivesFailureAndLocksDuplicateSubmit() {
        val gate = CompletableDeferred<Unit>()
        val keys = mutableListOf<String>()
        val failing = object : DormRepository by session {
            override suspend fun create(ids: List<String>, submissionKey: String): CreateResult {
                keys.add(submissionKey)
                gate.await()
                return if (keys.size == 1) CreateResult.Failed else CreateResult.Saved(9)
            }
        }
        val model = CreateModel(failing)
        model.edit(0, "1003")
        model.review()
        model.submit()
        model.submit()
        assertTrue(model.state.value.busy)
        gate.complete(Unit)
        ui.waitUntil(5000) { !model.state.value.busy }
        assertEquals(listOf("1003"), model.state.value.fields)
        assertTrue(model.state.value.failed)
        assertEquals(1, keys.size)
        model.review()
        model.submit()
        ui.waitUntil(5000) { model.state.value.savedId == 9L }
        assertEquals(keys.first(), keys.last())
    }

    @Test fun t15LargeTextRtlAndEmptyLists() {
        val mine = ReaderModel { flowOf(emptyList<RequestRow>()) }
        val inbox = InboxModel(object : DormRepository by session {
            override fun inbox() = flowOf(emptyList<InviteRow>())
        })
        var opened = false
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, 1.8f)) {
                DormTheme {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) {
                            MineScreen(mine, {}, { opened = true }, {})
                        }
                        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) {
                            InboxScreen(inbox, {})
                        }
                    }
                }
            }
        }
        ui.onNodeWithText("درخواستی ثبت نکرده‌ای.").assertExists()
        ui.onNodeWithText("هنوز دعوتی نداری.").assertExists()
        val action = ui.onNodeWithText("درخواست جدید").performScrollTo().assertIsDisplayed()
        assertEquals(LayoutDirection.Rtl, action.fetchSemanticsNode().layoutInfo.layoutDirection)
        action.performClick()
        assertTrue(opened)
    }
}
