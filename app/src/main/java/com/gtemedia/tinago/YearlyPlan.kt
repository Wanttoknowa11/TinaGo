package com.gtemedia.tinago

import com.google.firebase.firestore.DocumentSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared definitions for the TinaGo yearly plan.
 * A plan request is stored in Firestore at plan_requests/{userId} and is
 * activated manually (payment taken offline) by an authority user.
 */
object YearlyPlan {
    const val PRICE_USD = 20
    const val TYPE = "yearly"
    const val COLLECTION = "plan_requests"
    const val STATUS_PENDING = "pending"
    const val STATUS_ACTIVE = "active"

    enum class Status { NONE, PENDING, ACTIVE, EXPIRED }

    /**
     * Resolves the plan status from the user's plan document.
     */
    fun statusOf(document: DocumentSnapshot?): Status {
        if (document == null || !document.exists()) return Status.NONE
        val status = document.getString("status")
        val expiresAt = expiryOf(document)
        return when {
            status == STATUS_ACTIVE && expiresAt != null && expiresAt.after(Date()) -> Status.ACTIVE
            status == STATUS_ACTIVE -> Status.EXPIRED
            status == STATUS_PENDING -> Status.PENDING
            else -> Status.NONE
        }
    }

    fun expiryOf(document: DocumentSnapshot?): Date? =
        document?.getTimestamp("expiresAt")?.toDate()

    fun formatDate(date: Date): String =
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date)

    /**
     * Short human-readable plan status, e.g. for the dashboard badge.
     */
    fun label(document: DocumentSnapshot?): String = when (val status = statusOf(document)) {
        Status.ACTIVE -> "Yearly plan active until ${formatDate(expiryOf(document)!!)}"
        Status.PENDING -> "Yearly plan awaiting activation"
        Status.EXPIRED -> "Yearly plan expired on ${formatDate(expiryOf(document)!!)}"
        Status.NONE -> "No yearly plan - US\$$PRICE_USD/year"
    }
}
