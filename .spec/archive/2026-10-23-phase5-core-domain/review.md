# Phase 5: Review

## Review 1: changes requested (2026-10-22, donald-okara)
- Every list flow should be paged, since lists are read from Room, preferably with Paging 3.

## Review 2: changes requested (2026-10-22, donald-okara)
- Much of this data is read from Room, a relational database, so the data classes should hold whole related objects fetched through those relations, not IDs. For example, `Member.topics` should be full `Topic` objects, capped at a limit, with the full count carried as an `Int`.
- The same applies to `Event`: the events page shows at least 5 attendees, so `Event` should carry a capped list of full attendee objects plus the total attendee count.

## Review 3: approved (2026-10-23, donald-okara)
- No comments.
