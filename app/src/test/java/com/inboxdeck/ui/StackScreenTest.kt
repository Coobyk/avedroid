package com.inboxdeck.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import com.inboxdeck.model.MailThread
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StackScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun testThreads(): List<MailThread> = listOf(
        MailThread(
            id = "t-alpha",
            subject = "Alpha project update",
            fromName = "Alice Example",
            fromEmail = "alice@example.com",
            to = "Test User",
            dateEpochMs = 2_000_000_000_000L,
            snippet = "Quick status on the alpha project.",
            body = "Hi,\n\nQuick status on the alpha project. Everything is on track.",
        ),
        MailThread(
            id = "t-beta",
            subject = "Beta invoice",
            fromName = "Bob Example",
            fromEmail = "bob@example.com",
            to = "Test User",
            dateEpochMs = 1_990_000_000_000L,
            snippet = "Your beta invoice is attached.",
            body = "Hello,\n\nYour beta invoice is attached.",
        ),
    )

    private fun signedInViewModel(): AppViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        vm.signInForTest(testThreads())
        return vm
    }

    @Test
    fun signedOutShowsTheSignInScreen() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = AppViewModel(app)
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()
        rule.onNodeWithText("Sign in to your Gmail account to start clearing your stack.").assertExists()
        rule.onNodeWithText("App password").assertExists()
    }

    @Test
    fun stackRendersTopEmail_andDoneAdvancesToNextCard() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()

        rule.onNodeWithText("Alpha project update", substring = true).assertExists()

        rule.onAllNodesWithText("Done")[0].performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Beta invoice", substring = true).assertExists()
        rule.onNodeWithText("Done · Undo", substring = true).assertExists()
    }

    @Test
    fun draggingCardRightMarksItDone() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()

        rule.onNodeWithText("Alpha project update", substring = true).performTouchInput { swipeRight() }
        rule.waitForIdle()

        rule.onNodeWithText("Beta invoice", substring = true).assertExists()
        assertTrue(vm.inbox.value.done.contains("t-alpha"))
    }

    @Test
    fun draggingCardLeftMovesItToTodo() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()

        rule.onNodeWithText("Alpha project update", substring = true).performTouchInput { swipeLeft() }
        rule.waitForIdle()

        assertTrue(vm.inbox.value.todo.any { it.threadId == "t-alpha" })
    }

    @Test
    fun settingsShowsGmailSignOutEntry() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Sign out").assertExists()
    }

    @Test
    fun captureStackScreenshot() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()
        captureRule(rule.activity, "/tmp/inboxdeck-stack.png")
    }

    @Test
    fun captureDetailScreenshot() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()
        rule.onNodeWithText("Quick status on the alpha project.", substring = true).performClick()
        rule.waitForIdle()
        captureRule(rule.activity, "/tmp/inboxdeck-detail.png")
    }

    @Test
    fun captureTodosAndSettingsScreenshots() {
        val vm = signedInViewModel()
        rule.setContent { InboxDeckApp(vm) }
        rule.waitForIdle()
        vm.markTodo(vm.inbox.value.stack.first())
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Todos").performClick()
        rule.waitForIdle()
        captureRule(rule.activity, "/tmp/inboxdeck-todos.png")
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        captureRule(rule.activity, "/tmp/inboxdeck-settings.png")
    }
}

private fun captureRule(activity: ComponentActivity, path: String) {
    val view = activity.window.decorView
    val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    FileOutputStream(File(path)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
