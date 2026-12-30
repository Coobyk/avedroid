<img src="assets/icon.svg" width="64" height="64" alt="">

# InboxDeck

An independent Android email triage app in Kotlin + Jetpack Compose: a card
stack for your Gmail inbox, swipe right for Done, left for Later, down for
Trash, with voice-drafted replies and a cleanup wizard.

**Sign-in required.** The app starts on a sign-in screen and shows your real
Gmail inbox — there is no demo or bundled email data.

## What's implemented

**Triage**

- Swipe card stack with live hint badges: right = **Done**, left = **Later/Todo**,
  down = **Trash**; one-level **Undo** after every swipe.
- Stack ordered by pinned → importance → date; pin / star / mark important /
  mark low priority from the detail screen.
- **Todo** list with buckets (Due today, Upcoming, No specific due date),
  due-date picker, plus two routines: *bring dated todos back to the stack* and
  *weekly catch-up for undated todos*.
- **Low priority** group card: per-sender checkboxes, Unsubscribe,
  show individually, Done.
- **Done** and **Trash** lists with restore; list view; full-text search.
- **Backlog** clean-up wizard (`N older emails` → steps → clearing progress).

**AI**

- **Ask** sheet: Q&A about a single email.
- **Reply** sheet: hold-to-talk voice input (Android `SpeechRecognizer`),
  *Draft with AI* from a few spoken points, optional signature.
- Works with any OpenAI-compatible chat-completions endpoint (base URL, model,
  API key in Settings → AI). With no model configured it falls back to an
  offline extractive/heuristic implementation, so the app is usable out of the box.

**Mail**

- **Sign in** with your Gmail address and a Google **app password**
  (IMAP/SMTP, `imap.gmail.com` / `smtp.gmail.com`). Create one at
  [myaccount.google.com/apppasswords](https://myaccount.google.com/apppasswords)
  — no Google Cloud project needed. Reading the inbox and sending replies work.
  An optional OAuth 2.0 PKCE path (AppAuth + Gmail REST) is also included for
  those who want to supply their own Google Cloud OAuth client ID.

**Settings**

Accounts, Themes, Appearance (System/Light/Dark), Swipe direction, Notifications,
Left-handed layout, Zen mode, Add signature, Default reply action,
Todo routines, AI provider, and Gmail connection.

**Themes**

Two built-in themes (InboxDeck, Classic) plus custom themes imported from a
`.zip` file in Settings → Themes:

    theme.json   colours (primary, background, surface, onSurface, outline, done, later, trash, ...),
                 optional `strings` overrides (appName, holdToDictate, lowPriority, ...),
                 optional `launcher` preset ("default" or "avec") for the app icon + name
    logo.png     optional image shown on the sign-in screen

Imported themes are stored in the app's files directory and can be deleted
again from the same screen.

## Build & test

```bash
# Requires JDK 17+ and an Android SDK with platform 35 + build-tools 35.0.0
./gradlew assembleDebug        # → app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # triage engine, due-date parser, Compose UI smoke tests
```

Unit tests cover the pure triage state machine (`InboxEngine`), the deadline
parser (`DueDateParser`), plus Robolectric Compose tests that render the app and
drive the stack → Done flow.

## Architecture

```
app/src/main/java/com/inboxdeck/
  model/          MailThread / MailMessage (serializable)
  triage/         InboxEngine — pure, tested state machine (swipe, todo, undo, groups)
  data/           SettingsStore (DataStore)
  mail/           ImapMailClient — Gmail IMAP/SMTP sign-in (app password)
  ai/             AiService, OpenAI-compatible client, heuristic fallback, prompt builder
  auth/           GmailAuth — AppAuth PKCE flow + token refresh
  gmail/          GmailApi — threads list/get, modify, send
  ui/             Compose screens (sign-in, stack, detail + Ask/Reply sheets,
                  todos, done, backlog, search, settings) and shared components
```

- `InboxEngine` is side-effect free: every action returns a new `InboxState`
  (with an undo snapshot), which makes the triage rules easy to test.
- `AppViewModel` holds the inbox as a `StateFlow`, applies the daily Todo
  routines, and wires the AI and Gmail clients.
- The UI is only shown after sign-in; without an account the sign-in screen is
  the entire app.

## Notes / limitations

- Sign-in uses a Google app password (IMAP/SMTP). The optional OAuth flow needs
  your own Google Cloud OAuth client ID (Credentials → OAuth client ID →
  Android, package `com.inboxdeck`, SHA-1 of your debug keystore).
- Voice input uses the system `SpeechRecognizer`; availability depends on the
  device's speech service.
- Notification delivery, forwarding and calendar event creation are represented
  in the UI but not wired to background services in this build.

## License

MIT — see [LICENSE](LICENSE).

This is an independent implementation. It is not affiliated with or endorsed by
any other email product or company.

Created in [T3 Code](https://t3.codes).
