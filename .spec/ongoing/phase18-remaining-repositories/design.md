# Phase 18: Design

### All seven repositories in one phase
**Decision:** Members, chapters, topics, jobs, connections, talk submissions and notifications land in this one phase, closing #57. The maintainer chose this over splitting by feature start date.
**Why:** One phase and one PR close #57 and the `core/data` part of epic #55.
**Tradeoff:** It's a long phase and a big review. Call for Speakers (from 23 Nov) waits for the whole phase rather than only the talk repository. Tasks are ordered so talk submissions can be finished early if needed.

### Search pages from the network
**Decision:** `JobRepository.observeJobs(query, filters)` and `MemberRepository.searchMembers(query)` page straight from the API through a `NetworkPagingSource`, with no `RemoteMediator` and no Room list. Each loaded job or member is still written to Room, so its detail screen opens from cache later, and a member from search can be invited to a panel offline.
**Why:** A cache keyed by every query and filter set needs membership rows per query, and stale queries pile up until a sweep. Searching offline isn't an event-day need.
**Tradeoff:** Searching offline shows the Offline state. The KDoc for both functions says "pages come from the local cache". This is a known deviation, like `observeRecentCheckIns` in phase 15; log it in the walkthrough.

### Talk drafts, submit and panel invites queue offline
**Decision:** `saveDraft`, `submit` and `invitePanelist` use `write(WriteStrategy.OfflineFirst, …)`. Each stores its change on the submission's own row with a `synced` flag, the pending operation and its `Idempotency-Key`. `OfflineFirstTalkSubmissionRepository` is a `Resendable`. A pending submit first re-sends an unsynced draft, then submits. `leavePanel` stays Persistent. The maintainer chose this over queueing drafts only.
**Why:** The roadmap lists all three under the outbox. A speaker on a flaky venue network shouldn't lose a proposal.
**Tradeoff:** A queued submit can come back later with `Validation` or `Conflict`. The submission then goes back to Draft with `sync = Failed(error)`, and the Call for Speakers phase must design how that looks.

### A queued write returns `Success` with the stored value
**Decision:** When an OfflineFirst talk write ends `Pending`, the repository returns `DomainResult.Success` with the locally stored submission (or invite), whose `sync` is `Pending`. `Failure` is kept for writes that were never stored (a guest, a missing field before submit, a member not cached) and for permanent server answers. `WriteResult.toDomainResult()` is unchanged for other callers. The maintainer chose this over `Failure(Network)`.
**Why:** The draft is safe and visible, so an error message would contradict the screen.
**Tradeoff:** Callers must read `sync` to tell sent from queued. The three KDocs gain a line saying so.

### `TalkSubmission` carries a sync status
**Decision:** `TalkSubmission` gets `sync: SyncStatus = SyncStatus.Synced`. `SyncStatus` is a sealed interface in `core/domain/src/common/`: `Synced`, `Pending` and `Failed(error: DomainError)`. A failed panel invite shows as `Failed` on its submission. `PanelInvite` doesn't change. The maintainer chose this over no domain change.
**Why:** A speaker must see that a queued submit was rejected, and why.
**Tradeoff:** A domain change in the data phase. The default value keeps fakes, fixtures and previews unchanged.

### `Member.homeChapter` is nullable
**Decision:** `Member.homeChapter: Chapter?`. A member whose `homeChapterId` is null, or names a chapter not in Room, maps with `homeChapter = null`. `observeHomeChapter()` emits `Failure(NotFound)` for it, as its KDoc already says. The maintainer chose this over failing in the mapper.
**Why:** A new member signs in before onboarding's chapter step, and the contract sends `homeChapterId: null` for them, so `observeMe()` must still work.
**Tradeoff:** Every reader of `homeChapter` handles null. Today only fixtures and their tests read it.

### Featured jobs embed their sponsor
**Decision:** The contract's `placement` for `FEATURED` carries `sponsor` (the event `Sponsor` shape) in place of `sponsorId`. `JobPlacementDto.Featured(sponsor: SponsorDto)` changes to match, and the mapper upserts the sponsor into `sponsors`. The contract changelog gets a line for the backend team. The maintainer chose this over falling back to Standard.
**Why:** A job sponsor that sponsors no cached event would have no name or logo, and the Featured label needs both.
**Tradeoff:** A contract change the backend team must accept. Until they do, the network fixtures follow our draft.

### Connect by code stays online
**Decision:** `connectByCode` and `removeConnection` use the Persistent strategy, and connections have no pending state.
**Why:** The reply carries the member to show on "member found". The roadmap's open question is what that screen shows before a queued connect returns, and the Quick connect phase owns it.
**Tradeoff:** It departs from the roadmap's outbox list. Connecting at a booth with no network fails with `Network` until Quick connect adds the queue.

### Profile, chapter and topic writes are online, and store the returned member
**Decision:** `updateProfile`, `setHomeChapter`, `followChapter`, `unfollowChapter` and `setMyTopics` are Persistent writes. Each stores the `Member` the server returns as the viewer, so `observeMe`, `observeHomeChapter` and `observeMyTopics` emit the change. `setMyTopics` also replaces the viewer's topic rows with the returned `topicIds`. `setSaved`, `markRead` and `markAllRead` are Persistent too, and update Room after the server confirms. All of them follow the KDoc's "once saved" wording.
**Why:** The KDoc promises a server-confirmed result, and none of these writes is in the roadmap's outbox list.
**Tradeoff:** These writes fail offline with `Network`.

### Shared helpers for the repeated shapes
**Decision:** `core/data` gains three internal helpers, written once and tested once:
- `cacheThenFetch` for single reads: emit the cached value, fetch on collect, store, and emit a failure only when nothing is cached.
- `NetworkPagingSource` for the two searches.
- `CursorRemoteMediator` for connections, notifications and talk submissions, over one `remote_keys(listKey, nextCursor)` table in `core/local`.

`EventRemoteMediator` is left as it is.
**Why:** Seven repositories repeat the same three shapes, and phase 15 wrote the event versions by hand.
**Tradeoff:** A small generic API to learn. Moving `EventRemoteMediator` onto it is a later cleanup.

### Refresh never overwrites a pending talk write
**Decision:** Storing server talk submissions (refresh, mediator pages, `observeSubmission`'s fetch) skips any row whose `synced` is false. Talk lists order unsynced rows first, then by server position.
**Why:** It follows Now in Android's rule that local changes win until they're pushed. Otherwise a refresh during a queued submit would revert the speaker's edit.
**Tradeoff:** A row that is stuck pending keeps its local values until it's pushed or fails.

### No background sync for the new repositories yet
**Decision:** The seven repositories don't implement `Syncable`, and `SyncWorker`'s list doesn't change. Reads refresh on collect.
**Why:** Background work is off until the repositories go real, and the explicit list is filled one repository at a time as each switches (architecture → Background work). This departs from Now in Android, where every offline repository is `Syncable`.
**Tradeoff:** A cached chapter or topic list is only as fresh as the last screen that read it. Each feature phase adds `Syncable` when it switches to real, if the feature needs it.
