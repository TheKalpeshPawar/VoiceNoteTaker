# Recap

Recap is an offline-first Android voice notes app. You record a voice note, and Recap turns it into a verbatim
transcript, a title and a short summary with Google's Gemini API. On request it also pulls out action items, with
owners and real due dates, and collects them in a To-do tab with a daily reminder.

Recording, playback, notes and tasks all work without a network. Gemini requests wait in WorkManager until the phone
is online and a key is set, and they survive the app being closed or the phone restarting.

<p align="center">
  <img src="docs/images/demo.gif" width="260" alt="Opening a note, ticking an action item and finding it ticked in the To-do tab" />
</p>

| Voice notes | Note | Action items | To-do |
|---|---|---|---|
| ![Voice notes](docs/images/voice_notes.png) | ![Note](docs/images/note.png) | ![Action items](docs/images/action_items.png) | ![To-do](docs/images/todo.png) |

| Dark theme | Dark note | Settings | First launch |
|---|---|---|---|
| ![Voice notes in the dark theme](docs/images/voice_notes_dark.png) | ![Action items in the dark theme](docs/images/action_items_dark.png) | ![Settings](docs/images/settings.png) | ![Onboarding](docs/images/onboarding.png) |

## Features

* **Recording** in a microphone foreground service that keeps going with the screen off, with Pause, Resume and Stop
  in the app and in the notification. Recap records its own audio (there is no import) as AAC in an MPEG-4 file in the
  app's private storage, and recordings are capped at ten minutes.
* **One Gemini request per recording** returns the transcript, a title and a two to three sentence summary as
  schema-constrained JSON. The transcript is in the language spoken.
* **Action items on demand**: tasks with their owner ("Me" for the speaker) and an ISO due date worked out from the
  recording's date, so "by Friday" becomes a real date.
* **To-do tab** across all notes, grouped by due date; tick, edit and delete with Undo.
* **Daily reminder** around 09:00 for tasks due today, opening the To-do tab.
* **Playback** with a waveform drawn from the recording's volume levels; seek on the note by tapping or dragging the
  waveform, or with TalkBack.
* **Waiting states** that explain themselves: no API key, waiting for the network, waiting for Gemini quota, and
  failures with Try again.
* **Your own key and models**: the Gemini API key is encrypted with the Android Keystore and never leaves the phone
  except in requests to Gemini. Models are chosen in settings, or once for a single request.
* **Theme**: System, Light or Dark, applied before the first frame.

## How it works

```mermaid
flowchart LR
    UI["Compose UI (MVI)"] -->|intents| VM[ViewModels]
    VM -->|reads Flows| Room[(Room)]
    Service[Recording service] -->|recording row| Room
    Service -->|audio file| Files[(App storage)]
    Files -->|audio| Workers
    Service -->|enqueue| WM[WorkManager]
    WM --> Workers[Processing, summary and action item workers]
    Workers -->|"Files API upload, Interactions API"| Gemini[(Gemini API)]
    Workers -->|results| Room
    Settings[(Proto DataStore)] --> Workers
    Key[(Keystore-encrypted key)] --> Workers
```

Room is the single source of truth: the screens only read Flows from the database, and the recording service and the
workers write to it. A finished recording is queued as unique work per note with a network constraint. The worker
uploads the audio to the Gemini Files API, sends one Interactions API request with `store: false`, saves the result
in one transaction and deletes the upload. Network and server errors are retried with the strategy chosen in
settings (Off, Fixed, Linear or Exponential, five attempts at most); a rate limit waits for the delay Gemini asks
for, without counting as a failure.

## Building

Requirements: the Android SDK with platform 37. The Gradle daemon runs on JDK 25, which Gradle downloads by itself
when it is missing (`gradle/gradle-daemon-jvm.properties`).

```
./gradlew assembleDebug
```

For development, a debug build can store a key on its first start: add `GEMINI_API_KEY=<your key>` to
`local.properties`. Release builds never read it.

A signed release build reads a `keystore.properties` file in the project root, which git ignores:

```
storeFile=/absolute/path/to/your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```
./gradlew assembleRelease
```

## Testing

```
./gradlew test                        # JVM unit tests
./gradlew verifyRoborazziDebug        # screenshot tests
./gradlew connectedDebugAndroidTest   # instrumented tests on a device or emulator
```

The instrumented tests cover the Room DAOs and the database migration, the Keystore cipher, WorkManager scheduling with
the test driver, the screens with Compose UI tests (with accessibility checks switched on) and a first-launch test
through the real activity.

## Licence

Recap is licensed under the [Apache License 2.0](LICENSE). The Gradle convention plugins in `build-logic` are adapted
from [Now in Android](https://github.com/android/nowinandroid), also under the Apache License 2.0.
