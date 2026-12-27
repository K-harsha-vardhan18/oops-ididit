# Recordings

The reporter and volunteer pages show a loudspeaker button next to a text if its recording is here. If a
file is missing, the page shows the text only. Nothing plays by itself.

## Files

```
audio/en/<message key>.mp3    English
audio/hi/<message key>.mp3    Hindi
```

- **MP3 only** (`.mp3`, lower case). Mono, 48 to 64 kbit/s is enough. Keep files small for weak networks.
- Read the text exactly as it is in `src/i18n/en.ts` or `src/i18n/hi.ts`. Do not add advice.
- The Hindi text is not checked yet. Record it only after a fluent speaker has checked it.
- If a text changes, record it again or delete the file.

## What to record

Questions. The button plays the title, then the hint. Without a title there is no button.

- `question.reacts.title`, `question.reacts.hint`
- `question.breathing.title`, `question.breathing.hint`
- `question.bleeding.title`, `question.bleeding.hint`
- `question.trapped.title`, `question.trapped.hint`

Instructions. The most important ones first.

- `safety.doNotMove`
- `safety.contactLost`
- `notice.meet` (volunteer who drives)
- `notice.meet.other` (volunteer who does not drive)
- `notice.meet.reporter`
- `notice.volunteerChanged`
- `notice.cancelled`

Reasons, played after the instruction.

- `notice.locationChanged`
- `notice.changed`

Example: `audio/en/question.breathing.title.mp3`
