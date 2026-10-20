# Phase 2: core/ui components

## Goal

Build the rest of the MVP component library in `core/ui`, plus the toast motion that phase 1 deferred, so that feature phases can build every MVP screen from shared components. This is the second half of roadmap Phase 1, Track A.

## What This Phase Delivers

- `Android254Icons`: the Figma icon set as vector resources. It replaces phase 1's icon stand-ins.
- **Controls:** Button (Filled, Tonal, Outlined, Text, Inverse; optional Primary Glow), IconButton, Chip (Assist, Filter, Topic), SegmentedButton, TextField (single and multiline), SearchField, Switch.
- **Identity:** Avatar (initials or image) and StatusBadge.
- **Lists:** SectionHeader, ListItem (1–3 lines, icon or avatar leading), SettingsRow (Switch, Chevron, Value, External, Destructive and Action trailing).
- **Cards:** a shared card container, then EventCard (Featured and Compact), PromoCard, TicketCard, JobCard, SponsorRow, StatTile, ShortcutTile.
- **Motion:**
  - a reduce-motion signal for common code (Android and iOS)
  - toast motion: spring drop-in, badge pop, swipe to dismiss, duration per tone
- Previews for every component and state, and unit tests for every style mapper and pure helper.
- **Review 1 revisions:** single-line control labels, our own spring tokens with animated selection, press, focus and enabled states, interactive previews for every token and animated component (including a motion catalog), sponsor logos with a wide tile whose backdrop adapts to the theme, and an interactive toast preview.

## Out of Scope

- Navigation chrome (NavigationBar, NavigationRail, TopAppBar, BottomActionBar, TabRow, NavigationDrawerItem): roadmap Track C.
- Post-MVP components: NotificationItem, CalendarDay and CalendarMonth, OptionCard, RatingRow, PanelSessionCard, SpeakerHistoryCard, the people network map, achievement badges, SponsorMarquee, the poll bar, the step progress bar.
- BottomSheet, SheetContent and dialogs. They come with the first feature that needs them.
- The iOS chrome components, and QR generation and image loading, which belong to `core/platform`. Components take a painter or a slot instead.
- Screenshot tests. There's still no Toolchain command for them.
- Deferred: Task 16 CelebrationMedallion and confetti: moved to a ramble exploring drawBehind and animations.
- Deferred: Task 17 CelebrationSection and the Celebrate toast badge: moved to the same ramble.

## Success Criteria

- `./kotlin build` passes on every target, and `./kotlin test -m ui` passes.
- Every component listed above has previews through the `core/ui` wrappers and grouped annotations, covering its Figma variants and states, and matches its Figma component when compared side by side.
- Issues #15–#21 can be closed, and epic #9 is complete.
- With reduce motion on, Skeleton and toast motion fall back to static or instant transitions.

## Related Docs

- Roadmap, Phase 1 Track A (component table): `docs/roadmap.md`
- Decisions from phase 1 (token source, theme API, overload pattern, toasts): `docs/architecture.md` → Decisions
- Current `core/ui` behaviour: `docs/requirements.md`
- Card recipe and screen rules: `README.md` → Screen-building rules
- Preview and naming rules: `docs/preferences.md`, `.claude/rules/android-ui.md`
- Phase 1 record: `.spec/archive/2026-10-18-phase1-core-ui-foundations/`
