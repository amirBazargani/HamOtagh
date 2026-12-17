package ir.dormitory.app

import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.graphics.Bitmap
import androidx.test.platform.app.InstrumentationRegistry
import ir.dormitory.app.data.local.demoStudents
import java.io.File
import org.junit.Rule
import org.junit.Test

@org.junit.runner.RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class)
class DormFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    // Optional emulator documentation. Images stay on the test device unless explicitly pulled.
    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("screens") != "true") return
        ui.waitForIdle()
        val instrument = InstrumentationRegistry.getInstrumentation()
        val bitmap = requireNotNull(instrument.uiAutomation.takeScreenshot())
        val target = File(instrument.targetContext.filesDir, "$name.png")
        target.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
    }

    private fun await(text: String): SemanticsNodeInteraction {
        ui.waitUntil(60_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        return ui.onAllNodesWithText(text).onFirst()
    }

    private fun click(text: String) {
        val node = await(text)
        val scrollable = hasText(text) and hasAnyAncestor(hasScrollAction())
        if (ui.onAllNodes(scrollable).fetchSemanticsNodes().isNotEmpty()) node.performScrollTo()
        node.performSemanticsAction(SemanticsActions.OnClick)
    }
    private fun login(id: String) {
        await("ورود")
        ui.onNodeWithTag("login-id").performTextReplacement(id)
        click("ورود")
        await("خروج")
    }
    private fun back() {
        ui.onNodeWithContentDescription("بازگشت").performSemanticsAction(SemanticsActions.OnClick)
        await("خروج")
    }
    private fun switch(id: String) {
        back()
        click("خروج")
        login(id)
    }

    @Test fun saraNimaRaha() {
        await("ورود")
        ui.onNodeWithTag("login-id").assertIsDisplayed().assertTextContains("")
        ui.onNodeWithText("آزمایشی", substring = true).assertDoesNotExist()
        demoStudents.forEach { student ->
            ui.onNodeWithText(student.name, substring = true).assertDoesNotExist()
            ui.onNodeWithText(student.studentId, substring = true).assertDoesNotExist()
        }
        capture("login")
        login("۱۰۰۱")
        await("سلام، سارا")
        capture("home")
        click("درخواست جدید")
        await("بازبینی درخواست")
        ui.onNodeWithTag("guest-0").performTextReplacement("1002")
        click("افزودن هم‌اتاقی")
        ui.waitUntil(20_000) { ui.onAllNodesWithTag("guest-1").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("guest-1").performTextReplacement("۱۰۰۲")
        await("این دانشجو تکراری است.")
        ui.onNodeWithTag("guest-1").performTextReplacement("1003")
        click("بازبینی درخواست")
        click("ثبت نهایی")
        await("۰ پاسخ از ۲ نفر")
        ui.onAllNodesWithText("در انتظار").assertCountEquals(2)
        switch("1002")
        click("دعوت‌های من")
        await("تأیید دعوت")
        capture("inbox")
        click("تأیید دعوت")
        await("دعوت را تأیید کردی.")
        switch("1003")
        click("دعوت‌های من")
        click("رد دعوت")
        await("دعوت را رد کردی.")
        switch("1001")
        click("درخواست‌های من")
        click("جزئیات درخواست")
        await("۲ پاسخ از ۲ نفر")
        await("۱ تأیید از ۲ نفر")
        await("دارای پاسخ منفی")
        await("تأیید کرد")
        await("رد کرد")
        capture("details")
    }

    @Test fun recreateAndClearDraftOnAccountChange() {
        login("1004")
        click("درخواست جدید")
        await("بازبینی درخواست")
        ui.onNodeWithTag("guest-0").performTextReplacement("0106")
        await("آوا")
        ui.activityRule.scenario.recreate()
        await("آوا")
        ui.onNodeWithTag("guest-0").assertTextContains("0106")
        switch("1005")
        click("درخواست جدید")
        await("بازبینی درخواست")
        ui.onNodeWithTag("guest-0").assertTextContains("")
        ui.onNodeWithText("آوا").assertDoesNotExist()
    }
}
