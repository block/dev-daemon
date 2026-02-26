package com.squareup.dev.daemon.lock

import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.nio.file.Path

class LockFileFactoryTest {
    private val directory: Path = mock()
    private val subject: LockFileFactory =
        LockFileFactory.create(directory = directory)

    @Test
    fun `verify factory returns correct lock file for a job`() {
        whenever(directory.resolve("test-job.lock")).thenReturn(mock())
        val result = subject.find("test-job")
        assert(result is GenericLockFile)
    }

    @Test
    fun `verify factory returns correct set of lock file for internal testing`() {
        whenever(directory.resolve("dev-daemon-test" + ".lock")).thenReturn(mock())
        val result = subject.find("dev-daemon-test")
        assert(result is GenericLockFile)
    }
}
