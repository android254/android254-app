# Phase 33: Walkthrough

## Current state

- Done: tasks 1 (TicketCard fills the width, one detail line) and 4 (the maintainer chose Figma's 16dp between event-day Home sections; the same run found the offline note can open hidden under the top bar, now task 6 / R6).
- Next: tasks 2 and 3 (PR 1), then 5 to 7 (PR 2). The TicketCard previews (light, dark, 200%) haven't been looked at yet; task 7 covers them. Branch `fix/checkin-review-follow-ups`, not pushed.
- Known environment: the Fold has two displays, so `adb exec-out screencap` needs `-d 4619827677550801153` (the outer screen), or it prints a warning into the PNG. Airplane mode drops wireless adb, so offline shots need USB. Airplane mode leaves Wi-Fi on, so also run `svc wifi disable` (and enable it after). iOS can't be built here. `kotlin.bat test` can hang after its summary: run it with a timeout.

## How to verify

- Task 4: `design.md` "Event-day section gap" and "The offline note must not open out of sight" give the measured gaps and the hidden-note finding.

- Task 1: `./kotlin test -m events-impl -p android` (140 tests) and `./kotlin build -m androidApp -p android`; look at the `TicketCard` previews in light, dark and 200%, including the short-footer one.

## Changes by task

### Task 1: TicketCard fills the width and shows one detail line
- `core/ui/src/components/TicketCard.kt`: the inner Column is `fillMaxWidth().padding(space8)`, and `detail: String` replaces `eventLine`/`dateLine`, shown as one centred `bodyMedium` line. A new `TicketCardShortFooterPreview` ("FREE ENTRY") shows the centring.
- `TicketPresentation.kt`: `ticketDetailLine(title, startsAt)` is used by `TicketContent` and tested in `TicketPresentationTest`. The `QrCode.kt` preview and the `core/ui/README.md` entry were updated.
- NOTE (review): no one has looked at the previews yet, including the long detail line wrapping at 200%. Task 7 checks them on the device.

### Task 4: Section gap: screenshots against Figma
- Figma frames `199:6970`, `199:21833` and `199:21854` were fetched through the REST API. Layout data: the content column has 16dp item spacing, 8dp top padding and 24dp bottom padding.
- Device shots of demo event-day Home on the current install, in light and dark, at font 1.0 and 2.0, online and offline. Visible gaps in the app are about twice Figma's (table in `design.md`). At 200% nothing clips.
- One of the four offline launches had the note scrolled up under the top bar. This was added as R6 and task 6.
- The phone was restored and checked over adb: dark mode, font 1.0, airplane mode off, Wi-Fi on.

## Deviations from spec

- R6 was added after planning, at the maintainer's request (2026-12-17).
