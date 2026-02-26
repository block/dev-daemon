package com.squareup.dev.daemon.util

import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class JobIdFactoryTest {
    private val subject: JobIdFactory = JobIdFactory.create()

    @Test
    fun `verify no consecutive job id is the same`() {
        val first = subject.create()
        val second = subject.create()
        val third = subject.create()

        assertNotEquals(first, second, "First and second job IDs should not be the same.")
        assertNotEquals(second, third, "Second and third job IDs should not be the same.")
        assertNotEquals(first, third, "First and third job IDs should not be the same.")
    }
}
