# Phase 32: Profile, own topics and badges

**Issues:** #79, #80, #81 (epic #78). Settings (#82 to #85) is the next phase.

## Goal

A member sees and edits their profile, writes topics that aren't on our list, and sees which badges they have earned.

## Scope decision (maintainer, 2026-12-15)

Build the Profile screens as Figma has them. The one change is that members can create their own topics. The Early adopter badge is on hold.

## In scope

- `feature/profile`, replacing the Profile placeholder: header, links, community journey, topics with counts, badges, talks, mentorships row, settings row and sign out.
- The "Update your topics" sheet, where a member can also create a topic.
- Badges worked out by the backend, with Figma's unlock motion.
- Edit profile: name, role, location, LinkedIn, X and the three Visibility choices.
- The contract, migrations and endpoints behind them.

## Out of scope

- The Settings and Mentorships screens. Their rows open a "coming soon" screen.
- The public profile, Open to work and the "Talk accepted" sheet.
- The drawer. Figma's menu icon is left out, as on Home (scope note T2).

## What the numbers can show at first

The backend has no tables yet for check-ins, talks, connections or mentorship. Until it does, a real account sees zeros and locked badges, which is Figma's new member state. Demo mode shows Figma-like numbers.

| Badge | Earned by | Can be earned |
|---|---|---|
| First meetup | Checking in at one meetup | Once check-in has a backend |
| Compose Champion | 10 Compose sessions | Same |
| 5-meetup streak | Five meetups in a row | Same |
| First talk | Giving an accepted talk | Once talk submissions have a backend (#108) |
| Mentor | Mentoring a first-time speaker | Once mentorship has a backend |
| Connector | Making 10 connections | Once connections have a backend |
| Early adopter | Joining before a cutoff | On hold |
