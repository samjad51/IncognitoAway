package com.smajenterprise.incognitoaway.feature.activityweb.domain

import com.smajenterprise.incognitoaway.core.network.ApiClient
import com.smajenterprise.incognitoaway.core.util.Base64Url
import com.smajenterprise.incognitoaway.feature.activitylog.domain.EventLog
import com.smajenterprise.incognitoaway.feature.activityweb.data.ActivityHistoryApi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivitySyncTest {
    private val state = FakeState()
    private val logs = FakeLogs()
    private val api = FakeApi()
    private val sync = ActivitySync(api, state, logs)

    @Test
    fun uploadsEncryptedEntriesInBatches() {
        logs.add(150)

        sync.run()

        assertEquals(listOf(100, 50), api.syncs)
        assertEquals(150, api.entries.size)
        val (id, ciphertext) = api.entries.entries.first()
        assertFalse(ciphertext.contains("Video"))
        val json = JSONObject(String(ActivityCrypto.decryptEntry(state.encryptionKey("device-1"), "device-1", id, ciphertext)))
        assertEquals(setOf("v", "type", "title", "body", "extras", "at"), json.keys().asSequence().toSet())
        assertEquals("Video 0", json.getString("title"))
        assertEquals("www.youtube.com", json.getString("body"))
        assertEquals(RECORDED_AT, json.getLong("at"))
        assertEquals("MultiMedia", json.getString("type"))
    }

    @Test
    fun emailsTheLinkOnce() {
        sync.run()
        sync.run()

        assertEquals(listOf("partner@example.com"), api.links)
        assertEquals(listOf("save", "sync", "sync"), api.calls)
    }

    @Test
    fun savesAndUploadsNothingIfTheLinkCannotBeSent() {
        logs.add(1)
        api.tooManyLinks = true

        assertThrows(ApiClient.TooManyRequests::class.java) { sync.run() }

        assertEquals("", state.savedToken)
        assertTrue(api.entries.isEmpty())
        api.tooManyLinks = false
        sync.run()
        assertEquals(1, api.entries.size)
        assertEquals(1, api.links.size)
    }

    @Test
    fun emailsANewPartner() {
        sync.run()
        state.partnerEmail = "new@example.com"

        sync.run()

        assertEquals(listOf("partner@example.com", "new@example.com"), api.links)
    }

    @Test
    fun resendsTheLink() {
        sync.run()

        sync.resendLink()

        assertEquals(2, api.links.size)
        assertEquals(1, api.saves)
    }

    @Test
    fun resendsTheLinkOnlyOnceIfTheSettingsHaveToBeSavedFirst() {
        sync.resendLink()

        assertEquals(1, api.links.size)
        assertEquals(1, api.saves)
    }

    @Test
    fun checksInWithoutSavingTheSettingsAgain() {
        sync.run()
        sync.run()

        assertEquals(1, api.saves)
        assertEquals(listOf(0, 0), api.syncs)
    }

    @Test
    fun usesTheNewPasswordForNewActivityAndKeepsTheRest() {
        logs.add(1)
        sync.run()
        val oldKey = state.encryptionKey("device-1")
        state.password = "another long password"
        logs.add(2)

        sync.run()

        ActivityCrypto.decryptEntry(oldKey, "device-1", "entry-0", api.entries.getValue("entry-0"))
        ActivityCrypto.decryptEntry(state.encryptionKey("device-1"), "device-1", "entry-1", api.entries.getValue("entry-1"))
        assertEquals(1, api.saves)
        assertEquals(1, api.links.size)
    }

    @Test
    fun savesThePartnerAgainIfTheyChangeDuringTheRequest() {
        api.onSave = { state.partnerEmail = "new@example.com" }
        sync.run()
        api.onSave = {}

        sync.run()

        assertEquals(2, api.saves)
        assertEquals("new@example.com", api.links.last())
    }

    @Test
    fun uploadsEverythingAgainForANewDevice() {
        logs.add(2)
        sync.run()
        api.unknownTokens += token(1)

        assertThrows(ApiClient.UnknownDevice::class.java) { sync.run() }
        sync.run()

        assertEquals(token(2), state.savedToken)
        api.entries.forEach { (id, ciphertext) -> ActivityCrypto.decryptEntry(state.encryptionKey("device-2"), "device-2", id, ciphertext) }
        assertEquals(2, api.entries.size)
        assertEquals(2, api.links.size)
    }

    @Test
    fun savesTheSettingsAgainIfTheApiHasLostIt() {
        sync.run()
        api.hasHistory = false

        assertThrows(ApiClient.NotFound::class.java) { sync.run() }
        sync.run()

        assertEquals(2, api.saves)
        assertEquals(2, logs.uploadsAgain)
    }

    @Test
    fun sendsDeletions() {
        logs.add(1)
        sync.run()
        logs.deletions += api.entries.keys

        sync.run()

        assertTrue(api.entries.isEmpty())
        assertTrue(logs.deletions.isEmpty())
    }

    @Test
    fun turningOffDeletesTheWebsitesCopy() {
        logs.add(1)
        sync.run()
        state.on = false
        state.deletePending = true

        sync.run()

        assertFalse(api.hasHistory)
        assertFalse(state.deletePending)
        assertEquals(1, api.syncs.size)
    }

    @Test
    fun deletesTheOldCopyBeforeStartingAgain() {
        sync.run()
        state.deletePending = true

        sync.run()

        assertEquals(listOf("save", "sync", "delete", "save", "sync"), api.calls)
    }

    @Test
    fun cutsLongTextToFitTheApisLimit() {
        val log = EventLog(EventLog.Type.MULTIMEDIA, "\u0001密".repeat(5000), "www.youtube.com", RECORDED_AT)
        val ciphertext = ActivityCrypto.encryptEntry(state.encryptionKey("device-1"), "device-1", "entry-1", ActivityEntries.toJson(log))

        assertTrue(ciphertext.length <= 8192)
    }

    @Test
    fun marksClosedIncognitoTabs() {
        fun extras(wasBlocked: Boolean) =
            JSONObject(String(ActivityEntries.toJson(EventLog(EventLog.Type.INCOGNITO_TAB, "", "", RECORDED_AT, wasBlocked)))).getString("extras")

        assertEquals("wasBlocked", extras(true))
        assertEquals("", extras(false))
    }

    private class FakeState : ActivitySync.State {
        private var devices = 1
        private var token = token(1)
        var password = "correct horse battery"
        override var on = true
        override var partnerEmail = "partner@example.com"
        override var savedToken = ""
        override var savedPartner = ""
        override var deletePending = false
        override fun encryptionKey(deviceId: String) = ActivityCrypto.deriveKey(password, deviceId, iterations = 1)
        override fun deviceToken() = token.ifEmpty { token(++devices).also { token = it } }
        override fun existingDeviceToken() = token
        override fun forgetDeviceToken(token: String) { this.token = "" }
    }

    private class FakeLogs : ActivitySync.Logs {
        private val all = LinkedHashMap<String, EventLog>()
        private val uploaded = mutableSetOf<String>()
        val deletions = mutableListOf<String>()
        var uploadsAgain = 0

        fun add(count: Int) = repeat(count) { all["entry-$it"] = EventLog(EventLog.Type.MULTIMEDIA, "Video $it", "www.youtube.com", RECORDED_AT) }
        override fun toUpload(limit: Int) = all.filterKeys { it !in uploaded }.entries.take(limit).associate { it.toPair() }
        override fun deletions(limit: Int) = deletions.take(limit)
        override fun markSynced(uploadedIds: Collection<String>, deletedIds: Collection<String>) {
            uploaded += uploadedIds
            deletions -= deletedIds.toSet()
        }
        override fun uploadAgain() { uploadsAgain++; uploaded.clear() }
    }

    private class FakeApi : ActivityHistoryApi {
        var saves = 0
        val entries = LinkedHashMap<String, String>()
        val syncs = mutableListOf<Int>()
        val calls = mutableListOf<String>()
        val unknownTokens = mutableSetOf<String>()
        var hasHistory = false
        var onSave = {}
        val links = mutableListOf<String>()
        var tooManyLinks = false
        private var partnerEmail = ""

        override fun save(token: String, partnerEmail: String) {
            check(token)
            if (tooManyLinks) throw ApiClient.TooManyRequests()
            calls += "save"
            saves++
            hasHistory = true
            this.partnerEmail = partnerEmail
            links += partnerEmail
            onSave()
        }

        override fun sendLink(token: String) {
            check(token)
            if (!hasHistory) throw ApiClient.NotFound()
            if (tooManyLinks) throw ApiClient.TooManyRequests()
            calls += "link"
            links += partnerEmail
        }

        override fun delete(token: String) {
            check(token)
            calls += "delete"
            hasHistory = false
            entries.clear()
        }

        override fun sync(token: String, entries: Map<String, String>, deletedIds: List<String>) {
            check(token)
            if (!hasHistory) throw ApiClient.NotFound()
            calls += "sync"
            syncs += entries.size
            this.entries += entries
            this.entries -= deletedIds.toSet()
        }

        private fun check(token: String) {
            if (token in unknownTokens) throw ApiClient.UnknownDevice()
        }
    }

    private companion object {
        const val RECORDED_AT = 1_798_848_000_000L

        fun token(device: Int) = "header.${Base64Url.encode("""{"sub":"device-$device"}""".toByteArray())}.signature"
    }
}
