# Phase 30: Check-in scanner

## Goal

Organisers can check attendees in at the door: they scan a ticket's QR code, or type its six-character code, and see one of three results straight away. This is the Check-in epic (#102), the riskiest flow on the meetup track, due in the week of 21 December with the week of 28 December as buffer. The app ships on `FakeCheckInRepository`. The check-in endpoints stay Pending until the backend serves them.

## What This Phase Delivers

- The Check-in section of `docs/api/contract.md` confirmed, with each endpoint marked Live or Pending, and `Member.isOrganiser` added (#103).
- An organiser role on the member profile: `Member.isOrganiser`, carried from the payload through Room to the domain.
- A new `feature/checkin` (`checkin-api`, `checkin-impl`) with the scanner screen: camera viewfinder with a hint, camera permission states, and the three result sheets (Checked in, Already checked in, Not on the list) (#104).
- "Check people in" on an in-person event's detail screen, shown only to organisers (#104).
- Manual entry of the six-character code, enabled at six characters, giving the same three results (#105).
- Reliability work from #106: a clear error with retry, no double check-ins from repeated scans or retries, an offline state, and scan-to-result time in analytics so it can be measured on a phone.

## Out of Scope

- The backend: check-in tables, the organiser role in Supabase, and the `/check-ins` routes. They get their own issue. The contract lists them as Pending.
- Undo last check-in and the live count (`undoLastCheckIn`, `observeSummary`, `observeRecentCheckIns`): no issue asks for them yet.
- Offline check-in (the contract's Planned area: guest list and sync).
- Tabletop (foldable) check-in mode and tablet layouts: post-MVP.
- A check-in entry point on event-day Home.
- Real scanning on iOS: `QrScanner` stays a stub there, so iOS organisers use the manual code.
- Maestro flows (screenshots are taken by hand, see `tasks.md`).

## Success Criteria

- An organiser in demo mode opens the meetup, taps "Check people in", scans a demo ticket and sees "Checked in"; scanning it again shows "Already checked in"; an unknown QR shows "Not on the list".
- Typing the demo ticket's code checks it in; the button stays disabled until six characters are typed.
- A member who isn't an organiser never sees "Check people in".
- With the network failing, the scanner shows an error with Retry, and a retry after a lost reply still shows "Checked in", not "Already checked in".
- `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.
- Every state has a preview in light, dark and 200% font, and real-device screenshots match Figma.

## Related Docs

- `docs/api/contract.md` → Attendance (check-in endpoints) and People (`Member`).
- `docs/architecture.md` → check-in is online-only; persistent writes and `Idempotency-Key`; QR scanning with CameraX and ML Kit.
- `docs/requirements.md` → Platform services (`QrScanner`, camera permission), Data (`NetworkCheckInRepository`), Test fakes (check-in).
- `core/ui/README.md` → `BottomSheet`, `StateMessage`; `core/platform/README.md` → QR, Camera permission.
- `.claude/rules/android-ui.md`, `.claude/rules/code-structure.md`, `docs/preferences.md`.
