package com.squareup.dev.daemon.util

import com.squareup.dev.daemon.location.UserHome
import java.io.File

interface WorkingDirectoryExpander {
    fun expand(workingDir: String): File

    companion object {
        fun create(userHome: UserHome): WorkingDirectoryExpander = DefaultWorkingDirectoryExpander(userHome)
    }
}

internal class DefaultWorkingDirectoryExpander(
    private val userHome: UserHome,
) : WorkingDirectoryExpander {
    override fun expand(workingDir: String): File {
        return if (workingDir.startsWith("~")) {
            File(workingDir.replaceFirst("~", userHome.directory.toString())).absoluteFile
        } else {
            File(workingDir).absoluteFile
        }
    }
}
