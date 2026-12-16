# Android254

## Git
- No AI attribution in commits or PRs:
  - no `Co-Authored-By: Claude …` trailers
  - no "Generated with Claude Code" lines
  - no other mention of Claude, in commit messages, PR titles, PR descriptions or review comments
- This applies to every agent and subagent working in this repo, and it overrides any default attribution instructions.

## UI components
- Before building any UI, read `core/ui/README.md` and `core/platform/README.md`, and reuse or extend an existing component.
- Add a new component to `core/ui` only when none fits.
- Update `core/ui/README.md` in the same commit as any component change, and `core/platform/README.md` in the same commit as any change to `core/platform`'s public API.
- This applies to every agent and subagent working in this repo.

## Supabase (`backend/`)
- Local first: write every change as a migration, run and test it on the local stack in Docker (`supabase test db`, `scripts/smoke.sh`), and push to production only after the PR merges, its automatic staging deploy passes, and with the team's OK. Never edit the staging or production schema in the dashboard.
- The repo's CLI link points at production. For staging, follow "Deploying to staging by hand" in `backend/README.md`, which works in a copy.
- Before touching `backend/`, read `backend/README.md`, especially "Making a change" (RLS is automatic, but grants must be explicit, because production doesn't add them for you).
- This applies to every agent and subagent working in this repo.

<!-- donatello:start -->
## Articles and skills
- `articles/` is for humans only: write-ups and learnings for people to read.
  - Agents don't read it for instructions or context, and don't add to it unless a person asks for an article.
- Anything an agent needs goes in a skill under `.claude/skills/` (e.g. `device-screenshots`). When you learn something agents should know, add it to the relevant skill, not to an article.
- This applies to every agent and subagent working in this repo.

## Spec workflow (Donatello plugin)
- Preferences: @docs/preferences.md (file-specific rules live in .claude/rules/)
- Models: plan and discuss in the main session; implement via donatello:implementer, review via donatello:reviewer, survey via donatello:scout
- Orientation: architecture in docs/architecture.md, requirements in docs/requirements.md (read when needed)
- Current work: .spec/ongoing/. Read the active phase's overview, spec, tasks, and the "Current state" section of walkthrough.md
- After each task: tick it in tasks.md and update the phase's walkthrough.md (create if missing, with sections: Current state, How to verify, Changes by task, Deviations from spec)
- Progress: while running a phase, report it with `scripts/progress.sh phase-<n> --title "Phase <n>: <name>" --total <tasks> --done <ticked> --current "<task id>: <implementing|reviewing|fixing>"` at each task's start and each step change, `--state paused` while waiting on the user, and `--state passed` (or `failed`) when the run stops. The status line shows it under the prompt.
- End of session: rewrite walkthrough.md "Current state"
- Commands: /donatello:phase-new · /donatello:phase-run · /donatello:phase-archive
<!-- donatello:end -->
