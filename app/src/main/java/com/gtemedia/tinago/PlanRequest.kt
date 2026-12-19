package com.gtemedia.tinago

import java.util.Date

/**
 * A pending yearly plan request shown to authority users for manual activation.
 */
data class PlanRequest(
    val userId: String = "",
    val email: String = "",
    val requestedAt: Date? = null
)
