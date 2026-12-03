package com.ohadsam.osmusic.update

/** What the Settings screen needs from the updater (an interface so screenshot tests can pass a fake). */
interface UpdateSource {
    suspend fun check(): Updater.Check
    suspend fun downloadAndInstall(a: Updater.Check.Available, onProgress: (Int) -> Unit, onVerifying: () -> Unit): String?
    fun canInstall(): Boolean
}
