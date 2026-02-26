package com.squareup.dev.daemon.location

import java.nio.file.Path

/** [FromLibrary] provide a `Library` path. */
interface FromLibrary {
    val Location.library: Path get() = resolve("Library")
}
