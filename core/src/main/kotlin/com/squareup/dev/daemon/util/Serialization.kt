package com.squareup.dev.daemon.util

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

object Serialization {
    val json =
        Json {
            coerceInputValues = true
            ignoreUnknownKeys = true
        }

    inline fun <reified T> String.fromJson(): T = json.decodeFromString(this)

    inline fun <reified T> T.toJson(): String = json.encodeToString(this)

    inline fun <reified T> Path.fromJson(): T? {
        if (!Files.exists(this)) return null

        return runCatching {
            readText().fromJson<T>()
        }.getOrNull()
    }

    inline fun <reified T> T.writeTo(path: Path) {
        path.writeText(toJson())
    }
}
