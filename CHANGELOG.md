# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/). Add every user-visible change under `Unreleased`; the release
workflow publishes the matching section as the GitHub Release notes.

## [Unreleased]

### Added
- Life: the journal's weekly mood calendar can be browsed back week by week, with the date range shown.
- Life: focus has a Pomodoro mode (25 min focus, 5 min breaks, a long break every 4 rounds) with a countdown, a reward for each finished round and a notification when each phase ends. The focus, break and round counts are configurable (defaults 25 / 5 / 15 min, 4 rounds).
- Debug builds made with `make debug` are copied to `dist/` named after the app, edition and build date, e.g. `critters-classic-20261120-1432.apk`.
- Life: routines are now configurable. Turn the suggested routines on or off (three new ones: stretch, read, tidy up), add your own with a name and any emoji typed with your keyboard, and delete them again. Onboarding lets you pick which to start with.
- Life: see when each routine was done: "Last done" on every routine, a history per routine and a combined history of all routines.
- Both editions: first-run onboarding that explains the game and lets you choose reminders, sounds, season hemisphere and (Classic) difficulty and neglect mode.
- Both editions: language selector in Settings (System, English, Español). System follows the phone language and falls back to English.
- Both editions: optional ambient background music with a volume slider in Settings (off by default).
- Classic: six more mini-games: Hop Along, Mood Match, Peekaboo, Stack the Snacks, Balloon Pump and Number Nibble.
- Classic: three new mini-games: Bubble Pop, Feed Sort and Pet Simon.

### Changed
- The app ids are now `io.github.desvelao.critters.classic` and `.life`, so this version installs as a new app. To keep your critter, export a backup from the old app and import it in the new one.
- Life: water logs earn a reward only once every 30 minutes and mood check-ins once every 2 hours, so tapping repeatedly can no longer fake a balanced day. Extra taps are simply ignored; the journal still saves every mood.
- Classic: shop prices are higher (40–100 coins), so decorating the room takes several rounds of mini-games per item.
- Settings: hemisphere (and Classic difficulty and neglect mode) now use selectable chips instead of a switch or radio buttons.
- Classic: removed the Left or Right mini-game.

### Fixed
- Life: mood choices in the check-in now show their names and wrap onto more lines, so the selected one is no longer squeezed into one letter per line.
- Life: the gratitude jar now says "1 note" instead of "1 notes".
- Classic: Stack the Snacks now ends with a result and Play again / Back buttons.
- Both editions: no more black flash when changing the language.
- Memory game: cards now flip face up when tapped.
- Life: tapping a routine tag now says whether it counted, and no longer opens a second copy of the app when it is already open.
- Life: routines sent by other apps through the bridge now respect the same 20-minute cooldown as tags and the Done button.
- Life: turning the step counter back on no longer credits all the steps walked while it was off.
- `make check` (and CI) now runs the unit tests of every module, not only `core:sim`, `core:creatures` and the app.
- The visit code in the Dex updates when your critter hatches or grows, and the invite box clears after a successful invite.
- The home-screen widget shows the critter's translated name, describes its stats to screen readers and shows a message when it cannot load.
- Restoring a backup is now all-or-nothing, and the restored critter resumes from the moment of restoring instead of catching up on the time since the export.
- Reminders are rescheduled when a prediction turns out to be early, instead of being dropped.
- Screen readers now announce how much mess the critter has made.
- Vacation mode no longer schedules "needs attention" reminders.
- Meters are read once by screen readers, with a translatable description.
- Meter labels and values no longer clip with large text sizes or longer translations.
- Life: the rare branch (Drako) can now actually be reached. It asked for seven balanced days, but a critter only
  has five days to earn them before growing up, so it now asks for four.

### Added
- A "Southern hemisphere" setting flips the seasons shown in the room.
- Your critter hops for joy when you care for it, and a burst of stars celebrates hatching and growing up.
- Seasonal scenes: petals in spring, butterflies in summer, leaves in autumn and snow in winter.
- Optional soft sound effects (off until you turn them on in Settings).
- Pet visits: share your critter's code with a friend, or paste theirs to have their critter stay in your room for
  a day. Visitors are added to your Dex.
- Animations stay still when you have turned animations off in the phone's settings.
- Classic: two more mini-games, Left or Right and Memory, that earn coins.
- Classic: a shop where coins buy wallpapers and decorations for your critter's room, which shows on the home
  screen.
- Classic: difficulty (easy, normal, hard) and a vacation mode that pauses your critter completely.
- Life: an optional step counter, read from the phone's step sensor when you open the app. Permission is asked only
  when you turn it on.
- Life: routines. Tap Done after breakfast, brushing teeth, a walk or watering plants, or write an NFC tag and tap it
  to count the routine.
- Life: Nyu now breathes with you in the breathing exercise, and your gratitude notes collect in a jar you can pull
  a note from.
- Life: an optional way for other apps on your phone to send events to your critter. Off until you turn it on.
- Spanish translation (the app follows the phone language).
- Backup: export your critter to a file and import it again. A backup from the other edition adds its discovered
  critters to your Dex.
- A home-screen widget showing how your critter is doing.
- Every critter has a favorite food it loves and one it does not like; Classic lets you choose what to feed.
- All eight critters can now be met: new eggs hatch as one of four starters, and each starter grows into a
  different adult depending on how you care for it.
- Two editions from one codebase that install side by side: Classic (the traditional virtual pet) and Life
  (a pet that reflects your real day, and never dies).
- A pet that lives in real time, even while the app is closed: stats, ageing, and an egg that hatches and grows up
  with a branching evolution decided by how you care for it.
- Kawaii flat look with a vector creature drawn in the app, expressions, and a day/night scene.
- Critter Dex with silhouettes for critters you have not met yet.
- Optional reminders when your critter needs attention, with quiet hours. Permission is asked only when you turn
  them on.
- Classic: Feed, Play, Wash, Sleep and Heal, mess and sickness, the Snack Catch mini-game that earns coins, and a
  choice of what happens to a neglected critter.
- Life: Drink, phone-free Focus sessions, a Mood check-in with a gratitude note and a weekly mood journal, a
  Breathe exercise, and an optional bedtime ritual.

## [0.1.0] - 2026-11-19

First release.

### Added
- Project scaffolded from the `android-compose` template.
