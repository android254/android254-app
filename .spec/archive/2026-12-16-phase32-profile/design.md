# Phase 32: Design

### A created topic is a normal topic
**Decision:** It's a row in `topics` with `is_custom` true and no category.
**Why:** Picking, shared-topic matching and `member_topics` all work unchanged, and members who type the same name share one topic.
**Tradeoff:** Every query that should show only our list has to filter. `GET /v1/topics` and `chapter_trending_topics` change for this.

### Topics are created when the member saves
**Decision:** `PUT /v1/me/topics` takes an optional `newTopics` list of names next to `topicIds`. One database function finds or creates them and replaces the member's topics in one transaction.
**Why:** A separate "create topic" call would leave unused topics behind when someone closes the sheet, and could half succeed.

### Members carry their created topics
**Decision:** `Member` gains `customTopics`, the full `Topic` for each created topic in `topicIds`.
**Why:** The app looks topic IDs up in its local copy of the public list, so a created topic on someone's profile would otherwise be missing.
**Note:** Refreshing the public list replaces only rows with `isCustom` false, and only those are offered in pickers.

### Created topics stay out of trending
**Decision:** Trending and the public list show only our topics.
**Why:** Both are visible without signing in, and nobody checks what members type.
**Tradeoff:** A good new topic doesn't surface by itself. A maintainer promotes it with a migration that clears `is_custom` and sets a category.

### One endpoint for the journey and badges
**Decision:** `GET /v1/me/activity` returns the season, attendance numbers, count per topic, mentorship summary and badges. The app caches the whole reply as one row.
**Why:** Profile needs all of it at once, and all of it is worked out from the same records. One call means one loading state and one failure.

### The backend awards badges
**Decision:** `badges` holds the definitions and `member_badges` holds who earned what and when.
**Why:** The rules need data from many members and events, and a stored date keeps a badge earned when a rule changes.
**Note:** No rule can run yet, because nothing records attendance. Each rule arrives with the table it needs.

### The unlock motion is remembered on the phone
**Decision:** `AppPreferences` keeps the badge IDs already seen, per member.
**Tradeoff:** Someone with two phones can see it twice.

### Talks are only the member's own
**Decision:** The talks repository is still a fake. Outside demo mode it now starts with no submissions.
**Why:** Profile lists them as "Your talks", so sample talks would look like the member's own.

### Profile opens debug screens through a binding
**Decision:** `profile-api` has `ProfileDebugLinks`, and `shared` fills it in debug builds.
**Why:** The debug menu's key lives in `shared`, which the feature can't depend on.

## Open questions

1. **Early adopter: on hold.** The row is in `badges`, turned off. `members.joined_on` is already stored, so it can be awarded later.
2. **Reporting a topic.** Members will see text other members typed. Before the store submission, check what Google Play and the App Store ask for with user-written content, such as a way to report it.
3. **The word "tags".** `Member.tags` already means labels we give, such as Mentor. The app and API call what members write "topics".
