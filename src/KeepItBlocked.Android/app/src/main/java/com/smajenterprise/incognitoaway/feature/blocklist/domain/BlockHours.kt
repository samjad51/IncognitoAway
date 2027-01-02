package com.smajenterprise.incognitoaway.feature.blocklist.domain

import com.smajenterprise.incognitoaway.core.model.BlockingSchedule
import com.smajenterprise.incognitoaway.core.preferences.AppPreferences
import com.smajenterprise.incognitoaway.feature.appblocking.domain.BlockableApp

/**
 * The hours when things on the block list are blocked, by key. Anything without hours is blocked all day. A popular
 * service has one key, so its website, app and media are always blocked at the same times.
 */
object BlockHours {
    fun key(item: BlockListItem): String = when (item) {
        is BlockListItem.Service -> key(item.service)
        is BlockListItem.Site -> keyForSite(item.site)
        is BlockListItem.App -> keyForApp(item.packageName)
    }

    fun key(service: BlockableApp): String = "service:${service.name}"

    fun keyForSite(site: String): String = BlockableApp.entries.firstOrNull { it.site == site }?.let(::key) ?: "site:$site"

    fun keyForApp(pkg: String): String = BlockableApp.entries.firstOrNull { pkg in it.packages }?.let(::key) ?: "app:$pkg"

    /** The hours that apply now. None do while the phone's clock is set by hand, so everything is blocked all day. */
    fun inForce(prefs: AppPreferences): Map<String, BlockingSchedule> = inForce(prefs.blockHours, prefs.clockIsAutomatic)

    fun inForce(hours: Map<String, BlockingSchedule>, clockIsAutomatic: Boolean): Map<String, BlockingSchedule> =
        if (clockIsAutomatic) hours else emptyMap()

    fun isBlocked(key: String, hours: Map<String, BlockingSchedule>, minuteOfDay: Int): Boolean =
        hours[key]?.contains(minuteOfDay) != false

    fun isAppBlocked(prefs: AppPreferences, pkg: String): Boolean =
        pkg in prefs.blockedApps && isBlocked(keyForApp(pkg), inForce(prefs), BlockingSchedule.minuteNow())

    /** The apps that are blocked right now. */
    fun appsNow(prefs: AppPreferences): Set<String> {
        val hours = inForce(prefs)
        val now = BlockingSchedule.minuteNow()
        return prefs.blockedApps.filter { isBlocked(keyForApp(it), hours, now) }.toSet()
    }

    /** The websites that are blocked right now. */
    fun sitesNow(prefs: AppPreferences): Set<String> {
        val hours = inForce(prefs)
        val now = BlockingSchedule.minuteNow()
        return prefs.customBlockedSites.filter { isBlocked(keyForSite(it), hours, now) }.toSet()
    }

    /** The domains that the web filter blocks right now: [sitesNow], and the hosts of hidden pictures and videos. */
    fun hostsNow(prefs: AppPreferences): Set<String> {
        val hours = inForce(prefs)
        val now = BlockingSchedule.minuteNow()
        val media = prefs.blockedMedia.filter { media ->
            BlockableApp.entries.none { it.media == media && !isBlocked(key(it), hours, now) }
        }
        return sitesNow(prefs) + media.flatMap { it.hosts }
    }

    /** The next time of day, after [minuteOfDay], when any of [hours] start or end. Null if there are none. */
    fun nextChange(hours: Collection<BlockingSchedule>, minuteOfDay: Int): Int? =
        hours.flatMap { listOf(it.start, it.end) }
            .minByOrNull { (it - minuteOfDay - 1).mod(BlockingSchedule.MINUTES_PER_DAY) }
}
