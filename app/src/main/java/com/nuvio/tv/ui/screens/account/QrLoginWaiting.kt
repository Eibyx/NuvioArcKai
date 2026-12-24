package com.nuvio.tv.ui.screens.account

/** How long the sign-in screen keeps waiting for the person to accept on the phone. */
internal object QrLoginWaiting {
    /** About half an hour of codes; after that the screen stops asking the server on its own. */
    const val MAX_RENEWALS = 6

    /** Failed checks in a row. One lost answer used to end the wait, with the code already accepted. */
    const val MAX_FAILURES = 5

    /** A code that ran out is replaced by a new one without anybody asking for it. */
    fun renews(status: String, renewals: Int): Boolean = status == "expired" && renewals < MAX_RENEWALS

    fun givesUp(failuresInARow: Int): Boolean = failuresInARow >= MAX_FAILURES
}
