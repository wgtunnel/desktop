package com.zaneschepke.wireguardautotunnel.core.ipc

import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IpcKeyTest {
    private val dir = Files.createTempDirectory("ipckey").toFile()

    @BeforeTest fun resetFailures() = run { IPC.failedKeys = 0 }

    @AfterTest
    fun cleanup() {
        dir.deleteRecursively()
        IPC.failedKeys = 0
    }

    private fun leftovers(parent: File) =
        parent.listFiles().orEmpty().filter { it.name.endsWith(".tmp") }

    @Test
    fun concurrentFirstRunAgreesOnOneKey() {
        repeat(50) { round ->
            val key = File(dir, "r$round/${IPC.KEY_FILE}")
            val threads = 16
            val start = CountDownLatch(1)
            val pool = Executors.newFixedThreadPool(threads)
            val results =
                (1..threads).map {
                    pool.submit<String> {
                        start.await()
                        IPC.readOrCreateKey(key) { true }
                    }
                }
            start.countDown()
            val keys = results.map { it.get(10, TimeUnit.SECONDS) }.toSet()
            pool.shutdown()
            assertEquals(1, keys.size, "round $round: callers saw different keys")
            assertEquals(key.readText(), keys.single())
            assertTrue(leftovers(key.parentFile).isEmpty())
        }
    }

    @Test
    fun keyWrittenByAnotherProcessFirstWins() {
        val key = File(dir, IPC.KEY_FILE)
        // The other process finishes while this one is still protecting its temp file.
        val result =
            IPC.readOrCreateKey(key) {
                key.writeText("other-process-key")
                true
            }
        assertEquals("other-process-key", result)
        assertEquals("other-process-key", key.readText())
        assertTrue(leftovers(dir).isEmpty())
    }

    @Test
    fun existingKeyIsKept() {
        val key = File(dir, IPC.KEY_FILE).apply { writeText("existing") }
        assertEquals("existing", IPC.readOrCreateKey(key) { error("must not create") })
    }

    @Test
    fun newKeyIsProtectedBeforeItHasItsName() {
        val key = File(dir, "sub/${IPC.KEY_FILE}")
        var protectedPath: String? = null
        val result =
            IPC.readOrCreateKey(key) {
                assertTrue(!key.exists(), "key visible before protect ran")
                protectedPath = it.fileName.toString()
                true
            }
        assertTrue(protectedPath!!.startsWith("${IPC.KEY_FILE}."))
        assertEquals(44, result.length) // 32 random bytes, base64
        assertEquals(result, key.readText())
    }

    @Test
    fun keyThatIsNotPrivateIsNeverPublished() {
        val key = File(dir, IPC.KEY_FILE)
        val e = assertFailsWith<IllegalStateException> { IPC.readOrCreateKey(key) { false } }
        assertTrue(e.message!!.contains(dir.path), "message names the folder: ${e.message}")
        assertFalse(key.exists())
        assertTrue(leftovers(dir).isEmpty())
    }

    @Test
    fun givesUpAfterRepeatedFailures() {
        val key = File(dir, IPC.KEY_FILE)
        repeat(3) { assertFailsWith<IllegalStateException> { IPC.readOrCreateKey(key) { false } } }
        var tried = false
        assertFailsWith<IllegalStateException> {
            IPC.readOrCreateKey(key) {
                tried = true
                true
            }
        }
        assertFalse(tried, "kept trying after giving up")
        assertFalse(key.exists())
    }
}
