# Feature Profile Module - AGENTS.md

Student profile and timetable preview.

## Keep In Mind

- Keep profile screen state and one-off effects in `ProfileState` and `ProfileSideEffect`. Keep timetable display conversion in `ProfileTimetableMapper`; do not change the timetable domain contract for profile-only presentation changes.
