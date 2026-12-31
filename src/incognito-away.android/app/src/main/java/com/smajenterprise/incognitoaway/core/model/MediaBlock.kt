package com.smajenterprise.incognitoaway.core.model

/**
 * Sites whose pictures and videos can be blocked while the rest of the site keeps working, because they're served
 * from their own hosts. Names are saved in preferences, so don't rename them.
 */
enum class MediaBlock(val site: String, val hosts: Set<String>) {
    /** Not all of redd.it, which would break short links, nor redditstatic.com, which serves the site's scripts. */
    REDDIT(
        "Reddit",
        setOf(
            "i.redd.it", "preview.redd.it", "external-preview.redd.it", "v.redd.it", "packaged-media.redd.it",
            "redditmedia.com"
        )
    ),
    /** Not abs.twimg.com, which serves the site's scripts. The ton hosts carry pictures in direct messages. */
    X(
        "X",
        setOf(
            "pbs.twimg.com", "video.twimg.com", "video-s.twimg.com", "video-cf.twimg.com",
            "ton.twimg.com", "ton.x.com", "ton.twitter.com"
        )
    );

    companion object {
        /** "Reddit and X", or null if there are none. */
        fun names(blocks: Set<MediaBlock>): String? =
            entries.filter { it in blocks }.joinToString(" and ") { it.site }.ifEmpty { null }
    }
}
