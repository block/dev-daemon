package com.squareup.dev.daemon.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.File

class JobBuilderTest {
    private val workingDirectoryExpander: WorkingDirectoryExpander = mock()
    private lateinit var subject: JobBuilder

    @BeforeEach
    fun setup() {
        subject = JobBuilder.create(workingDirectoryExpander)
    }

    @Test
    fun `verify builds full job`() {
        whenever(workingDirectoryExpander.expand(any()))
            .thenReturn(File("/Users/test-user/Development/test-directory"))
        val result = subject.build(jobName = "test-job.sh", jobDirectory = "~/Development/test-directory")

        assertEquals("/Users/test-user/Development/test-directory/test-job.sh", result)
    }
}
