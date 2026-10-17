package com.thekalpeshpawar.recap.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.google.protobuf.InvalidProtocolBufferException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject


class RecapPreferencesSerializer @Inject constructor(): Serializer<RecapPreferences> {
    override val defaultValue: RecapPreferences
        get() = RecapPreferences.getDefaultInstance()

    override suspend fun readFrom(input: InputStream): RecapPreferences {
        try {
            return RecapPreferences.parseFrom(input)
        } catch (e: InvalidProtocolBufferException) {
            throw CorruptionException("Cannot read proto", e)
        }
    }

    override suspend fun writeTo(
        t: RecapPreferences,
        output: OutputStream
    ) = t.writeTo(output)

}