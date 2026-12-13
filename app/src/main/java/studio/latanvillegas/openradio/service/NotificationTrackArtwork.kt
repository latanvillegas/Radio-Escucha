package studio.latanvillegas.openradio.service

/** Main-thread state for one track artwork request. Reference identity rejects stale A-B-A completions. */
internal class NotificationTrackArtwork {
    class Request(val station: Long, val url: String)
    var request: Request? = null
        private set
    var bytes: ByteArray? = null
        private set

    fun select(station: Long, url: String?): Boolean {
        if (url == null && request == null) return false
        if (url != null && request?.station == station && request?.url == url) return false
        request = url?.let { Request(station, it) }
        bytes = null
        return true
    }

    fun complete(expected: Request, image: ByteArray): Boolean {
        if (request !== expected || image.isEmpty()) return false
        bytes = image
        return true
    }
}
