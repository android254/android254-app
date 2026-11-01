# Phase 13: Review

## Review 1: approved (2026-11-01, donald-okara)
- Add a DI module to core/network so other modules can get the API classes (they're internal with no public factory today). This drops the phase's "no Koin in core/network" rule.
- Profile update: an omitted or null headline/bio clears the field; state this in the contract (PUT replaces the profile).
- Check-in summary capacity stays nullable (null = unlimited, as for Event.capacity); update the contract to match.
- Validate TicketDto.shortCode against [A-Z0-9]{6} in core/data's mapping, not in core/network.
- Make hall and floor nullable in the contract and the DTOs; online and single-room events don't have them.
