# Critters — Virtual Pet App Plan (Classic + Life flavors)

A Tamagotchi-inspired Android app with two **product flavors** built from one codebase:

- **Classic**: the traditional virtual pet. You care for it with buttons and mini-games.
- **Life**: a pet that reflects your real life. Walking, sleeping on time, drinking water, putting the phone down and checking in on your mood are what keep it healthy and help it grow.

Both are native, offline-first and built in Docker. They share the **Kawaii flat** art style.

Design canvas (art styles, creatures, flavor mocks): https://claude.ai/artifact/8RBjLnRKHuMrrSnmqbdTJY

---

## 1. Product overview

### Shared core (both flavors)

- Real-time pet with stats: hunger, happiness, energy, hygiene, health, plus age and weight.
- Life cycle: egg → baby → child → adult, with **branching evolution** decided by how you care for it.
- 8 starter species: Mochi, Puffi, Bunbun, Kero, Kumo, Pip, Drako (rare), Nyu.
- Critter Dex (collection log with silhouettes for undiscovered critters).
- Day/night cycle, sleep schedule, notifications with a do-not-disturb window.
- Home-screen widget.
- JSON backup export/import, multilanguage (EN/ES).

### Classic flavor

- Actions: Feed, Play, Wash, Sleep, Heal (+ discipline).
- Strict decay, care mistakes, poop and sickness, optional death (or "runs away" in a gentle mode).
- Mini-games: Snack Catch, Bubble Pop, Feed Sort, Pet Simon, Hop Along, Mood Match, Peekaboo, Stack the Snacks, Balloon Pump, Number Nibble, memory → coins + happiness.
- Shop, inventory, room decoration.
- Difficulty modes and vacation/pause mode.
- Tabs: **Home · Games · Dex · Shop**.

### Life flavor

- Actions: Drink, Focus, Mood, Breathe.
- Gentle decay, the pet never dies. Sadness or sleepiness is a gentle signal, never a punishment.
- **Phone-free focus mode**: the pet studies or sleeps while the phone is down; unlocking only wakes it up.
- **Bedtime ritual**: the pet yawns at your chosen bedtime, and its sleep quality follows late phone use.
- **Water logging**, **breathing exercise** (with Nyu), **stretch breaks**.
- **Mood check-in** + gratitude note → weekly mood calendar and journal.
- **Steps** (step sensor / Health Connect) → walks, fitness, items found.
- **NFC routines**: tap tags at home (kitchen = breakfast, bathroom = brush teeth, door = walk, plant = water plants).
- Optional **intent bridge** so other apps (habit tracker, Last Time app, money tracker) can send events to the pet.
- Tabs: **Home · Journal · Routines · Dex**.

### Design rules

- No guilt mechanics. The app rewards using the phone **less**, not more.
- Each integration is a separate opt-in toggle, and permissions are requested only when a feature is turned on.
- All data stays on the device.

---

## 2. Art direction: Kawaii flat

- Font: **Fredoka**. Pastel palette: Classic uses pink (`#fff3f6` background, `#ff8fb1` accent), Life uses mint (`#f1fbf7` background, `#4cc597` accent).
- Rounded cards (24–36 px radius), pill meters, big soft buttons (≥44 px touch targets).
- Creatures are **vector**, drawn in Compose `Canvas` from parts: body, ears, eyes, blush, mouth.
- Expressions are swappable eye and mouth sets (happy, sleepy, sad, eating, sick).
- Animation is done with transforms (bob, squash and stretch, blink), so no image files are needed.
- New species can be written directly as Kotlin by Claude Code. The canvas SVGs translate almost 1:1 to `drawOval` / `drawPath`.

### Evolution example (Mochi)

| Stage | Classic trigger | Life trigger |
|---|---|---|
| Egg → Baby | 1 day | 1 day |
| Baby → Child | days 1–3 | days 1–3 |
| Child → **Kero** | lots of play | many steps / walks |
| Child → **Kumo** | lots of rest | steady bedtime, phone down at night |
| Child → **Drako** (rare) | zero care mistakes | a full week of balanced days |

---

## 3. Architecture: sharing code between flavors

Both flavors share the creature, the simulation and the UI kit. Flavors differ only in **where care comes from** (event sources) and **how strict the rules are** (`RuleSet`).

### Tech stack

- Kotlin + Jetpack Compose (Canvas for the pet scene)
- Room (pet, history, Dex, inventory), DataStore (settings)
- WorkManager (notifications), AlarmManager (exact wake and sleep times)
- Glance (widget), Hilt (dependency injection)
- Docker image with Gradle + Android SDK, `adb install` to the phone; the emulator is only needed for notification and widget testing

### Gradle product flavors (`app/build.gradle.kts`)

```kotlin
flavorDimensions += "edition"
productFlavors {
    create("classic") {
        dimension = "edition"
        applicationIdSuffix = ".classic"
        resValue("string", "app_name", "Critters")
    }
    create("life") {
        dimension = "edition"
        applicationIdSuffix = ".life"
        resValue("string", "app_name", "Critters Life")
    }
}
dependencies {
    implementation(project(":core:sim"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:creatures"))
    implementation(project(":feature:home"))
    implementation(project(":feature:dex"))
    implementation(project(":feature:notify"))
    "classicImplementation"(project(":feature:minigames"))
    "lifeImplementation"(project(":feature:signals"))   // steps, focus, bedtime
    "lifeImplementation"(project(":feature:journal"))   // mood, gratitude
    "lifeImplementation"(project(":feature:nfc"))
}
```

The application ID suffixes let both flavors be installed side by side.

Build commands:

```sh
./gradlew assembleClassicDebug
./gradlew assembleLifeDebug
```

### Modules

| Module | Used by | Contents |
|---|---|---|
| `:core:sim` | both | Pure Kotlin, no Android: stats, `simulate(state, elapsed)`, evolution graph, `RuleSet` interface. Fully unit-tested |
| `:core:data` | both | Room, DataStore, JSON backup export/import |
| `:core:ui` | both | Kawaii Compose theme (Fredoka, palette, cards, meters, buttons) + creature renderer |
| `:core:creatures` | both | Species definitions (parts, colors, expressions) |
| `:feature:home` | both | Home scaffold driven by a flavor-provided `HomeConfig` |
| `:feature:dex` | both | Critter Dex |
| `:feature:notify` | both | Notification scheduling, widget |
| `:feature:minigames` | Classic | Snack Catch, Bubble Pop, Feed Sort, Pet Simon, Hop Along, Mood Match, Peekaboo, Stack the Snacks, Balloon Pump, Number Nibble, memory |
| `:feature:signals` | Life | Step sensor, phone-free focus timer, screen-off detection, bedtime |
| `:feature:journal` | Life | Mood check-in, gratitude jar, weekly mood calendar |
| `:feature:nfc` | Life | Tag pairing, routines, NFC intent handling |

### Shared contract: events + rules

Everything is an event, and each flavor's `RuleSet` decides what an event does.

```kotlin
sealed interface PetEvent {
    val at: Instant
    // shared
    data class Fed(val food: FoodId, override val at: Instant) : PetEvent
    data class Cleaned(override val at: Instant) : PetEvent
    data class Slept(override val at: Instant) : PetEvent
    // classic
    data class MiniGameWon(val score: Int, override val at: Instant) : PetEvent
    // life
    data class StepsWalked(val count: Int, override val at: Instant) : PetEvent
    data class FocusCompleted(val minutes: Int, override val at: Instant) : PetEvent
    data class WaterLogged(override val at: Instant) : PetEvent
    data class MoodLogged(val mood: Mood, override val at: Instant) : PetEvent
    data class TagTapped(val routine: RoutineId, override val at: Instant) : PetEvent
}

interface RuleSet {
    fun decayPerMinute(stage: Stage): StatDelta      // Classic: strict, Life: gentle
    fun apply(state: PetState, event: PetEvent): PetState
    fun evolve(state: PetState): Species?            // picks the adult branch
    val canDie: Boolean                              // Classic: optional, Life: never
}

interface EventSource {
    val events: Flow<PetEvent>
}
```

### Flavor wiring (Hilt, per source set)

- `app/src/classic/.../FlavorModule.kt`: binds `ClassicRules`, Classic `HomeConfig` (actions Feed/Play/Wash/Sleep/Heal; tabs Home/Games/Dex/Shop), mini-game event source.
- `app/src/life/.../FlavorModule.kt`: binds `LifeRules`, Life `HomeConfig` (actions Drink/Focus/Mood/Breathe; today cards; tabs Home/Journal/Routines/Dex), and the step, focus, bedtime, mood and NFC event sources.

Shared screens depend only on `HomeConfig`, `RuleSet` and `EventSource`, never on which flavor is running.

### Simulating time

The app never runs in the background. It stores `lastUpdated`, and on resume runs:

```kotlin
val newState = simulate(oldState, elapsed = now - lastUpdated, rules, pendingEvents)
```

The simulation runs in fixed steps (for example, 1 minute) so it can play back what happened while the app was closed. Notifications are scheduled ahead of time from predicted thresholds. This is battery friendly, works offline and is easy to unit test.

---

## 4. Phases

| Phase | Track | Contents |
|---|---|---|
| **0. Setup** | shared | Docker build image, multi-module Gradle with both flavors, script that builds both APKs, Kawaii theme |
| **1. Core** | shared | `:core:sim` + tests, creature renderer + 3 species, Room persistence, shared home scaffold, notifications. *Done when:* a pet lives in both flavors with basic actions |
| **2b. Life MVP** | Life | Gentle `LifeRules`, water logging, phone-free focus mode, bedtime ritual, mood check-in, Life Home with today cards |
| **2a. Classic MVP** | Classic | Strict `ClassicRules`, care mistakes, poop and sickness, evolution with 3 branches, Snack Catch, coins, Dex |
| **3. Depth** | shared | All 8 species, full evolution graph, personalities and food preferences, journal, widget, backup export/import, EN/ES |
| **4a. Classic extras** | Classic | 2 more mini-games, shop and room decoration, difficulty and vacation modes |
| **4b. Life extras** | Life | Step counter, NFC routines, breathing with Nyu, gratitude jar, intent bridge for other apps |
| **5. Polish** | shared | Animations, sounds, seasons, Bluetooth/QR pet visits, Wear OS (optional) |

Suggested order: Phase 1, then **2b before 2a**. Life is the new part, and once the event pipeline works for real-life signals, Classic reuses the same plumbing with buttons and mini-games as its event sources.

After each MVP, use it on your phone for 1–2 weeks to tune decay rates before moving on.

---

## 5. Open decisions

1. **Shared Dex?** The two apps can't see each other's data. Options: sync via export/import, or keep them independent.
2. **Life flavor sickness:** can the pet get sick at all, or only sleepy and low-energy?
3. **Mini-games in Life:** include one or two as an optional extra?
4. **Check-in frequency (Classic):** every 1–2 hours like the original, or 3–4 times a day?
5. **One pet or several at once?**
