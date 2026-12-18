# Agent Visit App

A small Android app for field agents who visit shops all day and log each visit on their phone —
often with no signal. An agent can log a visit, see today's visits, and trust that nothing is lost
when the network drops.

> **Screen recording:** [docs/demo.mp4](docs/demo.mp4) (about 75 s, on a real Android 16 phone). It shows form validation, a visit syncing, the server going down and retrying with backoff, and a visit logged offline that survives an app restart and syncs once signal returns.

## Features

- **Two screens:** today's visits, and a form to log one (shop name, outcome, note).
- **Offline first:** every visit is saved on the phone before anything else happens, and is still
  there after the app (or the phone) restarts.
- **Sync status on every visit:** Waiting to sync · Syncing… · Synced · Sync failed (will retry),
  plus an "x of y synced" summary.
- **Nothing hidden after midnight:** visits from earlier days that haven't synced yet stay on the
  list in an "Earlier · not synced yet" section until they upload. The list also moves on to the
  new day at midnight if the app is left open.
- **Automatic retry:** failed uploads are retried in the background with exponential backoff, and
  start as soon as the network comes back — even if the app was closed.
- **Offline banner** and a **Sync now** action.
- **Demo server controls:** switch the fake backend between _Reliable_, _Flaky_ (40% of requests
  fail) and _Down_ from the ⋮ menu, to watch failures and retries happen.

## Running it

Requirements: Android Studio (recent, with AGP 9 support), JDK 17+, an emulator or device on
Android 7.0 (API 24) or newer.

```powershell
./gradlew :app:installDebug      # build and install on a connected device/emulator
./gradlew :app:testDebugUnitTest # run the unit tests (no device needed)
```

Or open the project in Android Studio and press **Run**.

### Things to try

1. Log a few visits with the server on **Flaky**: some sync at once, others fail and then succeed
   on a later retry.
2. Switch the server to **Down** and log a visit: it fails repeatedly and shows the attempt count.
   Switch back to **Reliable**: it syncs straight away.
3. Turn on **airplane mode**, log visits, swipe the app away. Reopen it: the visits are still there,
   waiting. Turn the network back on: they sync.

## Architecture

```
UI (Compose) ──observes──▶ Room (Flow) ◀──writes── VisitRepository
                                ▲                        │ requestSync()
                                │ SYNCING/SYNCED/FAILED  ▼
                           SyncEngine ◀── SyncWorker (WorkManager) ── VisitApi (fake)
```

**The local database is the source of truth.** The UI only ever reads from Room, so it never waits
on the network. Writes always succeed offline; getting them to the server is a separate background
job.

| Layer | Pieces |
|---|---|
| UI | Jetpack Compose + Material 3, type-safe Navigation Compose, `@HiltViewModel`s exposing `StateFlow` |
| Data | `VisitRepository` → Room (`VisitDao`, `AppDatabase`, exported schema) |
| Sync | `SyncScheduler` (WorkManager), `SyncWorker` (`@HiltWorker`), `SyncEngine` (plain Kotlin) |
| Network | `VisitApi` interface, `FakeVisitApi` implementation |
| DI | Hilt modules in `di/` |

### Project layout

```
app/src/main/java/com/prakash/agentvisitapp/
  model/          Visit, VisitOutcome, SyncStatus
  data/           VisitRepository (offline-first)
  data/local/     VisitEntity, VisitDao, AppDatabase
  data/remote/    VisitApi, VisitDto, FakeVisitApi (+ ServerMode)
  sync/           SyncEngine, SyncWorker, SyncScheduler
  di/             DatabaseModule, DataModule, NetworkModule, SyncModule
  ui/visits/      Today's visits screen + ViewModel
  ui/log/         Log visit screen + ViewModel
  ui/components/  SyncStatusChip, labels
  ui/navigation/  AppNavHost
  util/           TimeProvider, NetworkMonitor
```

## How sync works

Each visit moves through these states:

```
PENDING ──▶ SYNCING ──▶ SYNCED
               │
               └──▶ FAILED ──(next run)──▶ SYNCING ...
```

1. **Log a visit.** The repository inserts it as `PENDING` and calls `SyncScheduler.requestSync()`.
2. **Schedule.** One unique WorkManager job (`visit-sync`) that requires a network connection.
   With no signal it simply waits; WorkManager starts it when the network returns, even if the app
   has been closed or the phone rebooted. A sync is also requested every time the app starts.
3. **Upload.** `SyncEngine` sends every `PENDING`/`FAILED` visit, oldest first:
   - success → `SYNCED`;
   - failure → `FAILED`, with `attemptCount + 1` and the error message, then carries on with the
     rest of the batch.
4. **Retry.** If anything failed, the worker returns `Result.retry()` and WorkManager waits with
   exponential backoff — 10s, 20s, 40s, … capped at 5 hours — then runs again.

### Edge cases handled

| Situation | What happens |
|---|---|
| Response lost after the server saved the visit | The visit is re-sent. The visit id is a UUID created on the phone and the server stores by id, so the retry is a no-op — **no duplicates**. |
| Upload cancelled mid-flight (network lost, worker stopped) | The visit goes back to `PENDING` without counting as a failed attempt. |
| App killed mid-upload | The visit is left `SYNCING`; the next run resets it to `PENDING` before starting. |
| Sync requested twice at once | A mutex in `SyncEngine` stops runs overlapping; WorkManager keeps a single job. |
| New visit / "Sync now" while a retry is waiting out its backoff | The job is replaced, so it runs at the next connection instead of after the remaining delay. |
| Unexpected error (e.g. database) | Treated as retryable — the sync job never permanently fails. |
| Repeated failures | Visits are never dropped and there is no attempt limit; the UI shows the attempt count and last error. |
| Visit from yesterday still unsynced | Shown under "Earlier · not synced yet" (with its date) until it uploads, then it leaves the list. |
| App left open past midnight | "Today" re-computes at each local midnight (DST-safe), so the list moves on without a restart. |

## Design decisions

- **Room + WorkManager over a hand-rolled queue.** WorkManager already persists jobs across process
  death and reboots, understands network constraints, and does backoff. Re-building that would add
  risk for no gain.
- **`SyncEngine` separate from `SyncWorker`.** All the retry rules live in a plain Kotlin class
  with no Android framework dependency, so they are unit tested directly. The worker is a thin
  adapter that maps the result to `success`/`retry`.
- **Client-generated ids as idempotency keys.** The simplest reliable way to make retries safe. A
  real backend would honour the same contract (e.g. an upsert on id, or an `Idempotency-Key`
  header).
- **`ExistingWorkPolicy.REPLACE`.** Keeps one sync job and resets the backoff when the agent does
  something new. Cancelling an in-flight upload is safe because of the two rules above.
- **Hilt.** Standard on Android, scales as the app grows, and makes swapping implementations
  trivial — `NetworkModule` is the only place that knows the API is fake.
- **Domain model separate from the Room entity**, and `VisitDto` separate again for the wire
  format, so each can change independently.
- **Form state in `SavedStateHandle`**, so a half-typed visit survives Android killing the app in
  the background.
- **A fake server inside the app instead of a local HTTP stub.** Zero setup for reviewers, and the
  failure modes can be switched live from the UI. Replacing it with Retrofit is a change to one
  binding.

## Testing

57 tests, all run on the JVM with `./gradlew :app:testDebugUnitTest` — no device or emulator
needed. Robolectric provides Room, WorkManager and Compose; the UI tests use native graphics mode
so text is measured as on a real device.

| Area | What is covered |
|---|---|
| `SyncEngineTest` | success, failure + attempt count, mixed batch, retry until success, already-synced not re-sent, recovery after process death, cancellation mid-upload |
| `SyncWorkerTest` | maps results to `success` / `retry`; unexpected errors retry instead of failing |
| `WorkManagerSyncSchedulerTest` | job waits for network; repeated requests keep one job |
| `FakeVisitApiTest` | idempotent storage, Down always fails, Flaky fails some requests |
| `VisitDaoTest`, `VisitPersistenceTest` | queries, state transitions, data survives closing and reopening the database |
| `OfflineFirstVisitRepositoryTest` | saves trimmed `PENDING` visits, requests sync, splits today from earlier unsynced, earlier visits leave once synced |
| `StartOfDayTicksTest` | "today" rolls over at each midnight; day length correct across a DST change |
| ViewModel tests | form validation, double-tap guard, length limits, state restore, offline flag, Sync now |
| `VisitListScreenTest` (Compose UI) | empty and loading states, visit details and sync chips, "x of y synced", failed-attempt detail, Today / Earlier sections, offline banner, Log visit and Sync now buttons (including screen-reader labels), demo server menu, a newly saved visit scrolling into view |
| `LogVisitScreenTest` (Compose UI, real ViewModel) | no errors before first save, both errors on empty save, errors clear when fixed, one outcome at a time, note counter, valid form saves and closes, back closes without saving |

The UI tests caught one real bug: Material 3's extended FAB clears its label's semantics, so
TalkBack announced "Log visit" as just "Button". The FAB now carries its own content description.

Not covered by automated tests: the exact backoff timing (WorkManager doesn't expose it for
assertion), and on-device behaviour such as real connectivity changes.

## What I'd do next

- Photo of the shop front with each visit.
- An end-to-end instrumented test on a device: log a visit offline, restore the network, watch it
  sync.
- A real API via Retrofit, with permanent (4xx) errors marked as needing attention instead of
  retried forever.
- Edit / delete a visit before it syncs.

## Tech

Kotlin 2.2 · AGP 9.4 · Jetpack Compose (BOM 2026.02) · Material 3 · Navigation Compose 2.10 ·
Hilt 2.61 · Room 2.8 · WorkManager 2.12 · Coroutines/Flow · JUnit 4 · Robolectric 4.18
