package com.thekalpeshpawar.recap.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.google.protobuf.InvalidProtocolBufferException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject

/** Reads and writes [StoredApiKey] as protobuf. */
class StoredApiKeySerializer @Inject constructor() : Serializer<StoredApiKey> {
    override val defaultValue: StoredApiKey
        get() = StoredApiKey.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): StoredApiKey {
        try {
            return StoredApiKey.parseFrom(input)
        } catch (e: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read the stored API key", e)
        }
    }

    override suspend fun writeTo(t: StoredApiKey, output: OutputStream) = t.writeTo(output)
}
