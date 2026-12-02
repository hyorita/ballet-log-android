package com.hyorita.balletlog.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import java.util.Calendar

/**
 * Switches between the default launcher icon and a seasonal one — Halloween
 * (Oct 25–31) or Christmas (Dec 8–25) — matching CatalogRepository's music
 * boost windows exactly. All activity-aliases ship inside every build once
 * they land — toggling which one is enabled is a local PackageManager call,
 * not a new Play Store submission, so switching back to the default icon
 * needs no further review.
 *
 * Halloween shipped 1.16.2 with a narrower Oct 29–31 window (submitted late
 * in the season), widened to match the music boost from 1.17 on. Christmas
 * uses the unified window from the start — and a longer one than
 * Halloween's: Dec 8th is Immaculate Conception, the traditional day
 * Christmas trees go up, so the icon reads as "it's the Christmas season"
 * for the whole run-up rather than just a final week.
 *
 * Unlike iOS, Android shows no "icon changed" system alert, so there's no
 * need to dedupe the call against the current state the way iOS's
 * applyIfNeeded() does — but we still skip the PackageManager calls when the
 * desired state already matches, since toggling component-enabled state can
 * briefly restart the launcher's icon cache for no reason.
 */
object SeasonalAppIcon {
    private const val DEFAULT_ALIAS = "com.hyorita.balletlog.icon.LauncherDefault"
    private const val HALLOWEEN_ALIAS = "com.hyorita.balletlog.icon.LauncherHalloween"
    private const val CHRISTMAS_ALIAS = "com.hyorita.balletlog.icon.LauncherChristmas"

    private fun isHalloweenWindow(calendar: Calendar): Boolean =
        calendar.get(Calendar.MONTH) + 1 == 10 && calendar.get(Calendar.DAY_OF_MONTH) >= 25

    /** December 8th through the 25th — ending on Christmas Day itself. */
    private fun isChristmasWindow(calendar: Calendar): Boolean {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return month == 12 && day in 8..25
    }

    private fun desiredAlias(calendar: Calendar): String = when {
        isHalloweenWindow(calendar) -> HALLOWEEN_ALIAS
        isChristmasWindow(calendar) -> CHRISTMAS_ALIAS
        else -> DEFAULT_ALIAS
    }

    fun applyIfNeeded(context: Context, calendar: Calendar = Calendar.getInstance()) {
        val pm = context.packageManager
        val desired = desiredAlias(calendar)
        val allAliases = listOf(DEFAULT_ALIAS, HALLOWEEN_ALIAS, CHRISTMAS_ALIAS)

        val currentlyEnabled = allAliases.firstOrNull { alias ->
            pm.getComponentEnabledSetting(ComponentName(context, alias)) ==
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        if (currentlyEnabled == desired) return

        allAliases.forEach { alias ->
            pm.setComponentEnabledSetting(
                ComponentName(context, alias),
                if (alias == desired) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
