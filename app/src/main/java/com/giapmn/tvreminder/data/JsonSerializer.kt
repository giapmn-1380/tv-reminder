package com.giapmn.tvreminder.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** Ghi một đối tượng thành tệp JSON cho DataStore. */
class JsonSerializer<T>(override val defaultValue: T, private val serializer: KSerializer<T>) : Serializer<T> {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun readFrom(input: InputStream): T = try {
        json.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("Tệp ${serializer.descriptor.serialName} bị hỏng", e)
    }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(json.encodeToString(serializer, t).encodeToByteArray())
    }
}
