# Phase 2: Review

## Review 1: changes requested (2026-10-20, donald-okara)
- Components that should stay on one line, such as SegmentedButton, should set max lines and a text overflow.
- Components that don't own state still go through state changes, and those changes should be animated, such as changes in colour or in whether parts are visible. Use Material 3 Expressive's bounce where possible. Toast is fine as it is.
- Some sponsors bring their own wide logo, which is what SponsorWideTile is for. Sponsor logos may need a value class with an icon logo and a wide logo. SponsorWideTile may also need an adaptive background: when a wide logo is lighter or darker than the default background, place it on a background that contrasts with it.
- Add an interactive preview for toasts to show how the animation works.
