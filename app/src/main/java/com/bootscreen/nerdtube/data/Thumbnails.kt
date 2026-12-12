package com.bootscreen.nerdtube.data

/**
 * YouTube serves several still frames per video. hqdefault is the uploader's
 * thumbnail; hq2 is a frame from the middle of the video.
 */
fun thumbnailUrl(videoId: String, middleFrame: Boolean): String =
    "https://i.ytimg.com/vi/$videoId/" + if (middleFrame) "hq2.jpg" else "hqdefault.jpg"
