package com.ohadsam.osmusic.core.perm

/** State model for every row of the permissions screen: granted | ask | blocked | unsupported. */
enum class PermState { GRANTED, ASK, BLOCKED, UNSUPPORTED }

object PermMath {
    /** [supported] = this Android version has the permission at all; [askedBefore] = we already showed the system dialog once. */
    fun state(supported: Boolean, granted: Boolean, canAskAgain: Boolean, askedBefore: Boolean): PermState = when {
        !supported -> PermState.UNSUPPORTED
        granted -> PermState.GRANTED
        askedBefore && !canAskAgain -> PermState.BLOCKED
        else -> PermState.ASK
    }
}
