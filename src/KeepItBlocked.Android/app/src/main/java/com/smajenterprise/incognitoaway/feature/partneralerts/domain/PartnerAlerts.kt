package com.smajenterprise.incognitoaway.feature.partneralerts.domain

import android.content.Context
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.health.domain.ProtectionProblem
import com.smajenterprise.incognitoaway.feature.health.service.HealthCheckWorker
import com.smajenterprise.incognitoaway.feature.partneralerts.data.PartnerAlertsApi
import com.smajenterprise.incognitoaway.feature.partneralerts.service.PartnerSyncWorker
import java.util.UUID

/** What the partner has said, as the API last told us. */
enum class PartnerStatus { PENDING, CONFIRMED, STOPPED }

/** Emails to the accountability partner, sent by the API. */
object PartnerAlerts {
    private val NAME = Regex("""[\p{L}\p{M}][\p{L}\p{M} '’-]{0,39}""")

    /** The name in the form the API accepts, or null if it doesn't. Must match NamePattern in the API's SetPartnerRequest.cs. */
    fun normaliseName(input: String): String? = input.trim().takeIf { NAME.matches(it) }

    fun status(prefs: AppPreferences): PartnerStatus? = PartnerStatus.entries.firstOrNull { it.name == prefs.partnerStatus }

    /** [message], and a warning that the partner will be emailed about the change if they get alerts. */
    fun withEmailWarning(prefs: AppPreferences, message: String): String =
        listOfNotNull(message, emailWarning(prefs.alertsPartner, status(prefs))).joinToString("\n\n")

    /** Null if nobody will be emailed. [status] can be out of date, so a partner who hasn't accepted yet is mentioned too. */
    fun emailWarning(partner: String, status: PartnerStatus?): String? = when {
        partner.isEmpty() || status == PartnerStatus.STOPPED -> null
        status == PartnerStatus.CONFIRMED -> "$partner will be emailed about this change."
        else -> "$partner will be emailed about this change if they've accepted email alerts."
    }

    /** Queues [event] and sends it as soon as there's a connection. Does nothing if no partner gets alerts. */
    fun record(context: Context, event: PartnerEvent) {
        val prefs = AppPreferences(context.applicationContext)
        if (prefs.alertsPartner.isEmpty()) return
        val queued = QueuedEvent(UUID.randomUUID().toString(), event.category, event.detail, System.currentTimeMillis())
        editQueue(prefs) { EventQueue.add(it, queued) }
        PartnerSyncWorker.runSoon(context)
    }

    fun queue(prefs: AppPreferences): List<QueuedEvent> = EventQueue.parse(prefs.partnerEventQueue)

    /** Forgets events the API has accepted, keeping any that were added since. */
    fun removeSent(prefs: AppPreferences, sent: List<QueuedEvent>) {
        val ids = sent.map { it.id }.toSet()
        editQueue(prefs) { queue -> queue.filterNot { it.id in ids } }
    }

    @Synchronized
    private fun editQueue(prefs: AppPreferences, change: (List<QueuedEvent>) -> List<QueuedEvent>) {
        prefs.partnerEventQueue = EventQueue.toJson(change(queue(prefs))).toString()
    }

    /**
     * Call after a background check. Waits until the partner has accepted, because the API doesn't email
     * anything earlier, and they should still hear about a problem that lasts.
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

    /**
     * Saves a new partner, or none if [email] is empty. A first partner isn't emailed alerts until [turnOnEmailAlerts]. If
     * alerts are already on, the API tells the old partner, and asks the new one to accept.
     */
    fun setPartner(context: Context, email: String) {
        val prefs = AppPreferences(context.applicationContext)
        if (prefs.accountabilityPartner.isEmpty() || email.isEmpty()) prefs.partnerAlertsEnabled = false
        if (email != prefs.accountabilityPartner) {
            prefs.accountabilityPartner = email
            prefs.partnerStatus = ""
            forgetReports(prefs)
        }
        updateSchedules(context)
    }

    /**
     * Invites the partner to get email alerts, and turns them on once the API has accepted that. Blocks: call off the
     * main thread. If it throws, like [PartnerAlertsApi], alerts are still off.
     *
     * @param name the name of the person who uses the phone.
     */
    fun turnOnEmailAlerts(context: Context, name: String) {
        val prefs = AppPreferences(context.applicationContext)
        val email = prefs.accountabilityPartner
        val status = try {
            invite(prefs, email, name)
        } catch (e: Exception) {
            PartnerSyncWorker.runSoon(context) // removes the partner from the API, in case only its answer was lost
            throw e
        }
        prefs.partnerUserName = name
        setEmailAlerts(context, true)
        saveStatus(context, status)
    }

    private fun invite(prefs: AppPreferences, email: String, name: String): PartnerStatus? {
        val token = deviceToken(prefs)
        return try {
            savePartner(prefs, token, email, name)
        } catch (e: PartnerAlertsApi.UnknownDevice) {
            forgetDeviceToken(prefs, token)
            savePartner(prefs, deviceToken(prefs), email, name)
        }
    }

    /**
     * Stops emailing alerts to the partner, who can still be sent unlock codes. The API forgets the partner, and tells
     * them if they had accepted.
     */
    fun turnOffEmailAlerts(context: Context) = setEmailAlerts(context, false)

    private fun setEmailAlerts(context: Context, on: Boolean) {
        val prefs = AppPreferences(context.applicationContext)
        prefs.partnerAlertsEnabled = on
        prefs.partnerStatus = ""
        forgetReports(prefs)
        updateSchedules(context)
    }

    private fun updateSchedules(context: Context) {
        HealthCheckWorker.reschedule(context)
        PartnerSyncWorker.schedule(context)
        PartnerSyncWorker.runSoon(context)
    }

    /** Called with the API's answer. */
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

    /** The token that identifies this phone to the API. Registers the phone if it has none, so it can throw like [PartnerAlertsApi]. */
    fun deviceToken(prefs: AppPreferences): String = synchronized(tokenLock) {
        prefs.partnerDeviceToken.ifEmpty {
            PartnerAlertsApi.register().also {
                prefs.partnerSaved = ""
                prefs.partnerDeviceToken = it
            }
        }
    }

    /** Whether the API has the current partner and name. */
    fun isPartnerSaved(prefs: AppPreferences): Boolean =
        prefs.partnerSaved == savedForm(prefs.alertsPartner, prefs.partnerUserName)

    /** Saves the current partner and name on the API. Sends waiting events first, so a partner being replaced hears about them. */
    fun savePartner(prefs: AppPreferences, token: String): PartnerStatus? =
        savePartner(prefs, token, prefs.alertsPartner, prefs.partnerUserName)

    private fun savePartner(prefs: AppPreferences, token: String, email: String, name: String): PartnerStatus? {
        sendEvents(prefs, token)
        prefs.partnerOnWebsite = true // set first: if the answer is lost, the API may still have the partner
        return PartnerAlertsApi.setPartner(token, email, name).also { prefs.partnerSaved = savedForm(email, name) }
    }

    /** Checks in only if there are events waiting. */
    fun sendEvents(prefs: AppPreferences, token: String) {
        val events = queue(prefs)
        if (events.isEmpty()) return
        PartnerAlertsApi.sync(token, events)
        removeSent(prefs, events)
    }

    /** A name can't contain a line break, so this is never ambiguous. */
    private fun savedForm(email: String, name: String) = "$name\n$email"

    /** Call when the API doesn't know [token]. The next check-in registers again. */
    fun forgetDeviceToken(prefs: AppPreferences, token: String) = synchronized(tokenLock) {
        if (prefs.partnerDeviceToken == token) prefs.partnerDeviceToken = ""
    }

    /**
     * Emails the partner the invitation again. Blocks: call off the main thread. If the API has lost this phone or its
     * partner, a check-in is started instead, which sends a new invitation.
     */
    fun resendInvitation(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        val token = deviceToken(prefs)
        val status = try {
            // A partner the API doesn't have yet is invited when they're saved.
            if (isPartnerSaved(prefs)) PartnerAlertsApi.resendInvitation(token) else savePartner(prefs, token)
        } catch (e: PartnerAlertsApi.UnknownDevice) {
            forgetDeviceToken(prefs, token)
            null
        }
        if (status == null) PartnerSyncWorker.runSoon(context) else saveStatus(context, status)
    }

    /** Separate from the object's own lock, which the main thread uses, because registering waits for the network. */
    private val tokenLock = Any()
}
