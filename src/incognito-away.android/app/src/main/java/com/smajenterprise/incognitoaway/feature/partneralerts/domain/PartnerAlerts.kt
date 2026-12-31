package com.smajenterprise.incognitoaway.feature.partneralerts.domain

import android.content.Context
import android.util.Base64
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import java.security.SecureRandom
import java.util.UUID

/** What the partner has said, as the website last told us. */
enum class PartnerStatus { PENDING, CONFIRMED, STOPPED }

/** Emails to the accountability partner, sent by the website. */
object PartnerAlerts {
    private val NAME = Regex("""[\p{L}\p{M}][\p{L}\p{M} '’-]{0,39}""")

    /** The name in the form the website accepts, or null if it doesn't. Must match NAME in the website's route.ts. */
    fun normaliseName(input: String): String? = input.trim().takeIf { NAME.matches(it) }

    fun status(prefs: AppPreferences): PartnerStatus? = PartnerStatus.entries.firstOrNull { it.name == prefs.partnerStatus }

    /** Queues [event] and sends it as soon as there's a connection. Does nothing without a partner. */
    fun record(context: Context, event: PartnerEvent) {
        val prefs = AppPreferences(context.applicationContext)
        if (prefs.accountabilityPartner.isEmpty()) return
        val queued = QueuedEvent(UUID.randomUUID().toString(), event.type, event.detail, System.currentTimeMillis())
        editQueue(prefs) { EventQueue.add(it, queued) }
        PartnerSyncWorker.runSoon(context)
    }

    fun queue(prefs: AppPreferences): List<QueuedEvent> = EventQueue.parse(prefs.partnerEventQueue)

    /** Forgets events the website has accepted, keeping any that were added since. */
    fun removeSent(prefs: AppPreferences, sent: List<QueuedEvent>) {
        val ids = sent.map { it.id }.toSet()
        editQueue(prefs) { queue -> queue.filterNot { it.id in ids } }
    }

    @Synchronized
    private fun editQueue(prefs: AppPreferences, change: (List<QueuedEvent>) -> List<QueuedEvent>) {
        prefs.partnerEventQueue = EventQueue.toJson(change(queue(prefs))).toString()
    }

    /**
     * Call after a background check. Waits until the partner has accepted, because the website drops anything
     * earlier, and they should still hear about a problem that lasts.
     */
    @Synchronized
    fun reportProblems(context: Context, problems: List<ProtectionProblem>) {
        val prefs = AppPreferences(context.applicationContext)
        if (status(prefs) != PartnerStatus.CONFIRMED) return
        val (due, reports) = ProblemReports(prefs.partnerOpenProblems, prefs.partnerProblemTimes)
            .update(problems.map { it.key }.toSet(), System.currentTimeMillis())
        prefs.partnerOpenProblems = reports.open
        prefs.partnerProblemTimes = reports.reportedAt
        problems.filter { it.key in due }.map { PartnerEvent.stopped(it.kind) }.distinct().forEach { record(context, it) }
    }

    /** Saves a new partner, or none if [email] is empty. The website tells the old one, and asks the new one to accept. */
    fun setPartner(context: Context, email: String) {
        val prefs = AppPreferences(context.applicationContext)
        if (email != prefs.accountabilityPartner) {
            prefs.accountabilityPartner = email
            prefs.partnerStatus = ""
            forgetReports(prefs)
        }
        HealthCheckWorker.reschedule(context)
        PartnerSyncWorker.schedule(context)
        PartnerSyncWorker.runSoon(context)
    }

    /** Called with the website's answer. */
    fun saveStatus(context: Context, status: PartnerStatus?) {
        val prefs = AppPreferences(context.applicationContext)
        if (status(prefs) == status) return
        prefs.partnerStatus = status?.name.orEmpty()
        if (status == PartnerStatus.CONFIRMED) {
            // They haven't heard about anything that's already wrong.
            forgetReports(prefs)
            HealthCheckWorker.runSoon(context)
        }
    }

    private fun forgetReports(prefs: AppPreferences) {
        prefs.partnerOpenProblems = emptySet()
        prefs.partnerProblemTimes = emptyMap()
    }

    /** The secret that identifies this phone to the website, created the first time it's needed. */
    @Synchronized
    fun phoneToken(prefs: AppPreferences): String = prefs.partnerPhoneToken.ifEmpty {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP).also { prefs.partnerPhoneToken = it }
    }
}
