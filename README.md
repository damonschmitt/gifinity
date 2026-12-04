# Gifinity

Gifinity is a GIF search app for Android, built by Damon Nick Schmitt as a technical task for ChiliLabs. It searches the Giphy API, is written in Kotlin with Jetpack Compose, and follows Clean Architecture across multiple Gradle modules.

## Modules

```
Gifinity/
├── app/            Android application: the entry point that wires everything together
├── presentation/   Android library: the UI layer
├── domain/         Pure Kotlin library: the business layer
├── data/           Android library: the data layer
├── gradle/
│   └── libs.versions.toml   Shared dependency and plugin versions for all modules
├── build.gradle.kts         Root build file (declares plugins, applies none)
└── settings.gradle.kts      Lists the modules that make up the project
```

Each module is its own Gradle project with its own `build.gradle.kts`. A module can only use code from another module if it declares a dependency on it, so the build enforces the boundaries between layers.

```mermaid
flowchart TD
    app --> presentation
    app --> data
    app --> domain
    presentation --> domain
    data --> domain
```

An arrow means "depends on". Every arrow ends at `domain`, and `domain` has no arrows going out.

## What each module is responsible for

### `domain`

`domain` is the heart of the app. It describes *what* the app can do, like "search for GIFs", without caring *how* that happens. It also decides what a GIF looks like to the rest of the app.

It doesn't know about screens, the internet or Android, and it doesn't depend on any other module. That makes it the most stable part of the app and the easiest to test.

### `data`

`data` is the *how*. When the app needs GIFs, this module fetches them from Giphy and translates them into the shape `domain` expects.

It only knows about `domain`, and has no idea there is a UI. If we ever change how GIFs are fetched or want to save them for offline use, this is the only module that changes.

### `presentation`

`presentation` is everything the user sees and touches: the screens, what they show, and how the user moves between them. When the user types a search, this module asks `domain` for results and shows them.

It also only knows about `domain`. It never talks to `data` directly, so the screens don't know or care where the GIFs come from.

### `app`

`app` is the thin shell that turns everything into an app you can install. It's where the app starts.

It's the only module that knows about all the others, because its job is to connect them. `presentation` asks for GIFs, `data` knows how to get them, and `app` introduces the two so they never have to know about each other.

## Unit tests

Automated checks for search behaviour (nine tests).

### Where

- `**data**` — [`data/src/test/java/com/gifinity/data/repository/`](data/src/test/java/com/gifinity/data/repository/)
- `**presentation**` — [`presentation/src/test/java/com/gifinity/presentation/search/`](presentation/src/test/java/com/gifinity/presentation/search/)

### What they cover

**Giphy layer (`data`):** turning API responses into GIFs (and dropping bad entries), no internet vs server errors.

**Search flow (`presentation`):** debounced search, load more / end of list, errors when loading more (existing GIFs stay), offline blocking search and load more.

### How to run

From the project root:

```bash
./gradlew :data:testDebugUnitTest :presentation:testDebugUnitTest
```

In Android Studio: open either test folder above, right-click it, **Run tests**.
