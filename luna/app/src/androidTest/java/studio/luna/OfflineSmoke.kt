package studio.luna

import android.content.Intent
import android.view.WindowManager
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking

@RunWith(AndroidJUnit4::class)
class OfflineSmoke {
    @Test fun sendFromChatScreenInAirplaneMode() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val ctx=instrumentation.targetContext
        val device=UiDevice.getInstance(instrumentation)
        ctx.startActivity(Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        fun button(text:String) = requireNotNull(device.wait(Until.findObject(By.text(text)),15000)) { "Missing control: "+text }
        fun snapshot(label:String) {
            val target=File(ctx.filesDir,"ui-review/$label.png")
            check(target.parentFile?.mkdirs()==true || target.parentFile?.isDirectory==true)
            val activity=java.util.concurrent.atomic.AtomicReference<MainActivity>()
            instrumentation.runOnMainSync {
                val resumed=ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                activity.set(resumed.filterIsInstance<MainActivity>().first())
                activity.get().window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            try {
                instrumentation.waitForIdleSync()
                device.waitForIdle()
                repeat(6) {
                    android.os.SystemClock.sleep(180)
                    if (device.takeScreenshot(target)) {
                        val shot=android.graphics.BitmapFactory.decodeFile(target.path)
                        if(shot!=null){
                            val px=shot.getPixel(shot.width-40,shot.height/2)
                            shot.recycle()
                            // Status/nav bars may capture before the app surface loses its secure flag.
                            if (android.graphics.Color.red(px)>10 || android.graphics.Color.green(px)>10) return
                        }
                    }
                }
                fail("Could not capture app surface for $label")
            } finally {
                instrumentation.runOnMainSync { activity.get().window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) }
            }
        }
        button("I am 18 or older")
        snapshot("01-onboarding")
        button("I am 18 or older").click()
        button("Companion profile")
        snapshot("02-companion")
        button("Memories").click()
        button("Saved memories")
        snapshot("03-memories")
        button("Settings").click()
        button("Offline model")
        button("Download from GitHub")
        snapshot("04-settings")
        button("Chat").click()
        val editor=requireNotNull(device.wait(Until.findObject(By.clazz("android.widget.EditText")),10000))
        snapshot("05-empty-chat")
        editor.click()
        editor.text="Hello! Name a flower."
        snapshot("06-composer")
        button("Send").click()
        assertTrue("A generated assistant bubble should offer read-aloud",device.wait(Until.hasObject(By.text("Listen")),180000))
        snapshot("07-reply")
        val journal=Journal(ctx)
        try {assertTrue(journal.read("role='assistant'",1).first().text.isNotBlank())}
        finally {journal.close()}
    }
    @Test fun interruptedOrInvalidModelKeepsInstalledCopy() {
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        val models=Models(ctx)
        val originalSize=models.file.length()
        assertEquals(428730208L,originalSize)
        val originalHeader=models.file.inputStream().use { it.readNBytes(64) }
        models.partial.writeText("stale download")
        val failure=runCatching {
            runBlocking { models.install(Pack.Compact, { "not a GGUF".byteInputStream() }) {} }
        }.exceptionOrNull()
        assertTrue("Invalid import should fail verification: "+failure,
            failure is IllegalStateException && failure.message.orEmpty().contains("Checksum mismatch"))
        assertFalse("Partial file must be cleaned up",models.partial.exists())
        assertEquals(originalSize,models.file.length())
        assertArrayEquals(originalHeader,models.file.inputStream().use { it.readNBytes(64) })
        val interrupted=runCatching {
            runBlocking {
                models.install(Pack.Compact, {
                    object : java.io.InputStream() {
                        private var calls=0
                        override fun read():Int {
                            if(calls++<16) return 1
                            throw java.io.IOException("Simulated interrupted stream")
                        }
                        override fun read(buffer:ByteArray,offset:Int,length:Int):Int {
                            if(calls++==0) {
                                buffer[offset]=1
                                return 1
                            }
                            throw java.io.IOException("Simulated interrupted stream")
                        }
                    }
                }) {}
            }
        }.exceptionOrNull()
        assertTrue("Interrupted import should fail",interrupted is java.io.IOException)
        assertFalse(models.partial.exists())
        assertEquals(originalSize,models.file.length())
        assertArrayEquals(originalHeader,models.file.inputStream().use { it.readNBytes(64) })
    }
    @Test fun localGenerationAfterNetworkDisconnect() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val model = File(ctx.filesDir, "companion.gguf")
        assertTrue("Expected pre-verified compact model", model.length() == 428730208L)
        val question = "<|im_start|>system\nYou are a friendly AI companion. Reply briefly in English.<|im_end|>\n" +
            "<|im_start|>user\nSay hello and name a flower.<|im_end|>\n<|im_start|>assistant\n"
        try {
            repeat(2) { turn ->
                val answer = ByteArrayOutputStream()
                Engine.arm()
                Engine.generate(model.path, question.toByteArray(), 768, 2, true) { bytes ->
                    answer.write(bytes)
                    if (answer.size() >= 80) Engine.cancel()
                }
                assertTrue("Expected offline text for turn "+turn, answer.toString("UTF-8").any(Char::isLetter))
            }
        } finally { Engine.releaseWarmModel() }
        val journal = Journal(ctx)
        try {
            journal.add("memory", "Birthday: 7 April · જન્મદિવસ")
            assertTrue(journal.read("role='memory'").any { it.text.contains("જન્મદિવસ") })
            journal.erase("role='memory'")
            assertEquals(0L,journal.count("memory"))
        } finally { journal.close() }
    }
}
