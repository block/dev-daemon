package com.squareup.dev.daemon.configuration

/** [Status] of an operation */
enum class Status {
    VALID,
    WARN,
    ERROR,
    ;

    inline fun onError(doAction: () -> Unit) {
        if (this == ERROR) {
            doAction()
        }
    }

    operator fun plus(other: Status?): Status {
        return when {
            other == null -> this
            ordinal > other.ordinal -> this
            ordinal < other.ordinal -> other
            else -> this
        }
    }
}
