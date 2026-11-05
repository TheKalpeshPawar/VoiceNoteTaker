package com.thekalpeshpawar.recap.core.data.utils

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Whether an upload that expires at [expiresAt] can still be used at [now], with more than [margin] left;
 * false when there is no upload.
 */
fun isUploadReusable(expiresAt: Instant?, now: Instant, margin: Duration = 1.hours): Boolean =
    expiresAt != null && expiresAt - now > margin
