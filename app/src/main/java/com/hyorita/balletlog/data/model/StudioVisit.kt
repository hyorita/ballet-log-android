package com.hyorita.balletlog.data.model

import android.content.Context
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hyorita.balletlog.R
import java.text.DateFormat
import java.util.Date
import java.util.UUID

/**
 * A lightweight "I was here today" check-in, independent of [ClassLog] — a
 * quick visit record for the My Studios list, not a full class entry.
 */
@Entity(tableName = "studio_visits")
data class StudioVisit(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val studioName: String,
    val date: Long = System.currentTimeMillis()
)

/** Shared visit-count/last-visited caption — used by both the map pin's
 *  detail sheet and the My Studios list so the two stay in sync. */
fun studioVisitSummary(context: Context, visits: List<StudioVisit>): String {
    val last = visits.maxByOrNull { it.date } ?: return context.getString(R.string.studio_no_visits_yet)
    val formatted = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(last.date))
    return context.getString(R.string.studio_visits_summary, visits.size, formatted)
}
