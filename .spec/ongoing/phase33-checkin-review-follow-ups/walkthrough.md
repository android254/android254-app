# Phase 33: Walkthrough

## Current state

- Task 4 is done: the maintainer chose Figma's 16dp between event-day Home sections, after a side-by-side on the Pixel Fold's outer screen. The same run found that the offline note can open hidden under the top bar, which became task 6 (R6).
- Next: tasks 1 to 3 (PR 1), then 5 to 7 (PR 2). Branch `fix/checkin-review-follow-ups`, not pushed.
- Known environment: the Fold has two displays, so `adb exec-out screencap` needs `-d 4619827677550801153` (the outer screen), or it prints a warning into the PNG. Airplane mode drops wireless adb, so offline shots need USB. Airplane mode leaves Wi-Fi on, so also run `svc wifi disable` (and enable it after). iOS can't be built here. `kotlin.bat test` can hang after its summary: run it with a timeout.

## How to verify

- Task 4: `design.md` "Event-day section gap" and "The offline note must not open out of sight" give the measured gaps and the hidden-note finding.

## Changes by task

### Task 4: Section gap: screenshots against Figma
- Figma frames `199:6970`, `199:21833` and `199:21854` were fetched through the REST API. Layout data: the content column has 16dp item spacing, 8dp top padding and 24dp bottom padding.
- Device shots of demo event-day Home on the current install, in light and dark, at font 1.0 and 2.0, online and offline. Visible gaps in the app are about twice Figma's (table in `design.md`). At 200% nothing clips.
- One of the four offline launches had the note scrolled up under the top bar. This was added as R6 and task 6.
- The phone was restored and checked over adb: dark mode, font 1.0, airplane mode off, Wi-Fi on.

## Deviations from spec

- R6 was added after planning, at the maintainer's request (2026-12-17).
