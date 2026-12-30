package com.inboxdeck.data

/** Copy that a theme can override via the `strings` map in theme.json. */
data class ThemeStrings(
    val appName: String = "InboxDeck",
    val signInTagline: String = "Sign in to your Gmail account to start clearing your stack.",
    val replyPlaceholder: String = "Say a few points — InboxDeck writes the email",
    val holdToDictate: String = "Hold to dictate",
    val addSignature: String = "Add signature",
    val signatureSuffix: String = "Sent from InboxDeck",
    val lowPriority: String = "Low priority",
    val lowPriorityGroup: String = "Low priority",
    val showIndividually: String = "Show individually",
    val backlogTitle: String = "Clear the backlog in a minute",
    val backlogStep1: String = "InboxDeck will surface anything that might still need your attention",
    val backlogClearing: String = "Clearing your backlog",
    val backlogDone: String = "All caught up!",
    val bringDatedTodos: String = "Bring dated todos back to the stack",
    val weeklyCatchUp: String = "Weekly catch-up for undated todos",
)

fun ThemeStrings.withOverrides(overrides: Map<String, String>): ThemeStrings = ThemeStrings(
    appName = overrides["appName"] ?: appName,
    signInTagline = overrides["signInTagline"] ?: signInTagline,
    replyPlaceholder = overrides["replyPlaceholder"] ?: replyPlaceholder,
    holdToDictate = overrides["holdToDictate"] ?: holdToDictate,
    addSignature = overrides["addSignature"] ?: addSignature,
    signatureSuffix = overrides["signatureSuffix"] ?: signatureSuffix,
    lowPriority = overrides["lowPriority"] ?: lowPriority,
    lowPriorityGroup = overrides["lowPriorityGroup"] ?: lowPriorityGroup,
    showIndividually = overrides["showIndividually"] ?: showIndividually,
    backlogTitle = overrides["backlogTitle"] ?: backlogTitle,
    backlogStep1 = overrides["backlogStep1"] ?: backlogStep1,
    backlogClearing = overrides["backlogClearing"] ?: backlogClearing,
    backlogDone = overrides["backlogDone"] ?: backlogDone,
    bringDatedTodos = overrides["bringDatedTodos"] ?: bringDatedTodos,
    weeklyCatchUp = overrides["weeklyCatchUp"] ?: weeklyCatchUp,
)
