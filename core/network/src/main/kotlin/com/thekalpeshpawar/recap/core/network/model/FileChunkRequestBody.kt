package com.thekalpeshpawar.recap.core.network.model

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.File
import java.io.FileInputStream

internal class FileChunkRequestBody(
    private val file: File,
    private val offset: Long,
    private val byteCount: Long,
): RequestBody() {

    init {
        require(offset >= 0) { "offset must not be negative: $offset" }
        require(byteCount >= 0) { "byteCount must not be negative: $byteCount" }
    }

    override fun contentType(): MediaType? = null

    override fun contentLength(): Long = byteCount

    override fun writeTo(sink: BufferedSink) {
        FileInputStream(file).use { inputStream ->
            inputStream.channel.position(offset)
            sink.write(inputStream.source(), byteCount)
        }
    }
}