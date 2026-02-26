package com.squareup.dev.daemon.model

import kotlinx.serialization.Serializable

@Serializable
enum class Source {
    OnPostCheckoutGitHook,
    OnPostMergeGitHook,
    OnPostRebaseGitHook,
    OnSyncCompleteWithSuccess,
    OnSyncStart,
    OnIdeBuildStart,
    OnCommandLineBuildStart,
    OnCronSchedule,
    OnManual,
}
