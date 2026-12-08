package dev.liquid.messages

import java.io.File
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Purpose: exercise the production data/file owners without a replacement UI or Android build.
 * Invocation: host Kotlin/JUnit with existing installed jars; also Android instrumentation.
 * Contract: every file belongs to this test's temporary directory; no app or phone data is touched.
 * Verification: checks stable identities, original fixture values, ordered forwarding, byte-exact
 * copies, overlapping first imports, false/throwing writers and real coroutine cancellation.
 */
class LocalInternalsTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun pruningRetainsIdentityAndDuplicateBodiesRemainDistinct() {
        var messages = emptyList<LocalMessage>()
        repeat(52) { messages = appendLocalMessage(messages, "same") }
        assertEquals(50, messages.size)
        assertEquals((2L..51L).toList(), messages.map { it.id })
        assertEquals(50, messages.map { it.key }.toSet().size)
        assertEquals("s51", messages.last().key)
    }

    @Test fun reactionsAndDeletionKeysStayWithTheSurvivingMessage() {
        val original = (0L..49L).map { LocalMessage(it, "message $it") }
        val reaction = mapOf("s10" to "♥")
        val hidden = setOf("s20")
        var messages = original
        repeat(2) { messages = appendLocalMessage(messages, "new $it") }
        assertEquals("♥", reaction[messages.single { it.text == "message 10" }.key])
        assertEquals("message 20", messages.single { it.key in hidden }.text)
        assertEquals(0L, original.first().id)
        assertEquals(50, original.size)
    }

    @Test fun forwardUsesChronologyRatherThanSelectionInsertionOrder() {
        val fixtures = threadFixtureMessages("Lucky 7", null, "")
        val messages = listOf(LocalMessage(4, "earlier"), LocalMessage(5, "later"))
        val selected = linkedSetOf("s5", fixtures.first().key, "s4", fixtures.last().key, "s0")
        assertEquals(
            listOf(fixtures.last().key, fixtures.first().key, "s4", "s5"),
            orderedForwardKeys(fixtures, messages, selected),
        )
    }

    @Test fun fixturePresentationValuesRemainTheOriginalSequence() {
        val fixtures = threadFixtureMessages("Lucky 7", null, "")
        assertEquals(6, fixtures.size)
        assertEquals("Let a Type A take the wheel", fixtures.first().text)
        assertTrue(fixtures.first().outgoing)
        assertEquals("Margot Konig", fixtures[3].name)
        assertFalse(fixtures[3].tail)
        assertEquals("👩🏼‍🦰", fixtures.last().avatar)
        val other = threadFixtureMessages("New Person", null, "").single()
        assertEquals("This is the start of your demo conversation.", other.text)
        assertEquals("New Person", other.name)
    }

    @Test fun prunedBoundsStayBoundedWithoutDroppingLiveOrFixtureTargets() {
        var messages = emptyList<LocalMessage>()
        val bounds = mutableMapOf("f:fixture" to 7)
        repeat(200) { index ->
            messages = appendLocalMessage(messages, "message $index")
            bounds[messages.last().key] = index
            pruneMessageBounds(bounds, messages)
            assertEquals(minOf(index + 1, 50) + 1, bounds.size)
            assertEquals(index, bounds[messages.last().key])
            assertEquals(7, bounds["f:fixture"])
        }
        assertFalse(bounds.containsKey("s149"))
        assertEquals(150, bounds["s150"])
    }

    @Test fun acceptedPhotoPreservesExactBytesAndExistingFiles() {
        val directory = temporary.newFolder("photos")
        val existing = File(directory, "existing.img").apply { writeText("keep") }
        val bytes = ByteArray(4096) { (it % 251).toByte() }
        val photo = PhotoImport(directory, ".img")
        val path = photo.write { it.write(bytes); true }
        photo.accept()
        photo.close()
        assertArrayEquals(bytes, File(path).readBytes())
        assertEquals("keep", existing.readText())
    }

    @Test fun falseEncoderDeletesOnlyItsOwnPartialOutput() {
        val directory = temporary.newFolder("photos")
        val existing = File(directory, "existing.jpg").apply { writeText("keep") }
        val photo = PhotoImport(directory, ".jpg")
        try {
            photo.write { it.write(byteArrayOf(1, 2)); false }
            fail("False encoder result must not publish a file")
        } catch (_: IOException) {
            assertFalse(photo.accepted)
        } finally {
            photo.close()
        }
        assertEquals(listOf(existing.name), directory.listFiles()!!.map { it.name })
    }

    @Test fun throwingCopyCleansUpAndClosesItsStream() {
        val directory = temporary.newFolder("photos")
        val photo = PhotoImport(directory, ".img")
        try {
            photo.write { it.write(byteArrayOf(1)); throw IOException("interrupted input") }
            fail("Interrupted copy must fail")
        } catch (_: IOException) {
            assertFalse(photo.accepted)
        } finally {
            photo.close()
        }
        assertEquals(0, directory.listFiles()!!.size)
    }

    @Test fun completedButUnpublishedPhotoIsRemovedOnCancellation() = runBlocking {
        val directory = temporary.newFolder("photos")
        val photo = PhotoImport(directory, ".img")
        val written = CompletableDeferred<Unit>()
        val holdReturn = CompletableDeferred<Unit>()
        val job = launch {
            try {
                withContext(Dispatchers.IO) {
                    photo.write { it.write(byteArrayOf(1, 2, 3)); true }
                    written.complete(Unit)
                    holdReturn.await()
                }
                photo.accept()
            } finally {
                withContext(NonCancellable) {
                    withContext(Dispatchers.IO) { photo.close() }
                }
            }
        }
        written.await()
        job.cancelAndJoin()
        assertFalse(photo.accepted)
        assertEquals(0, directory.listFiles()!!.size)
    }

    @Test fun concurrentFirstImportsReserveDifferentNamesAndContents() {
        val directory = File(temporary.root, "shared/photos")
        val ready = CountDownLatch(8)
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(8)
        try {
            val futures = (0 until 8).map { index ->
                pool.submit(Callable {
                    ready.countDown()
                    check(start.await(5, TimeUnit.SECONDS))
                    val photo = PhotoImport(directory, ".img")
                    try {
                        val path = photo.write { it.write("photo $index".toByteArray()); true }
                        photo.accept()
                        path to index
                    } finally {
                        photo.close()
                    }
                })
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS))
            start.countDown()
            val results = futures.map { it.get(10, TimeUnit.SECONDS) }
            assertEquals(8, results.map { it.first }.toSet().size)
            results.forEach { (path, index) -> assertEquals("photo $index", File(path).readText()) }
        } finally {
            start.countDown()
            pool.shutdownNow()
        }
    }
}
