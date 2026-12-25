<p align="center">
  <img src="docs/banner.svg" alt="A car display with tabs, a grid of artwork and a playback bar" width="100%">
</p>

<p align="center">
  <a href="https://github.com/halilozel1903/car-media-templates/actions/workflows/ci.yml"><img src="https://github.com/halilozel1903/car-media-templates/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://jitpack.io/#halilozel1903/car-media-templates"><img src="https://jitpack.io/v/halilozel1903/car-media-templates.svg" alt="JitPack"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.5">
  <img src="https://img.shields.io/badge/minSdk-24-3DDC84?logo=android&logoColor=white" alt="minSdk 24">
  <img src="https://img.shields.io/badge/Car%20App%20Library-1.8-34A853?logo=androidauto&logoColor=white" alt="Car App Library 1.8">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT License"></a>
</p>

**car-media-templates** builds the browse screens of a media app for Android Auto with the templated media support of the Car App Library. Describe your catalog as tabs, grids and rows, and hand over your media session. The library makes the tab, list, detail and loading screens, trims lists to what the car allows, and opens the car's own playback screen when a song starts.

```kotlin
class CarService : CarMediaService() {
    override fun catalog() = library.changes.map { music ->
        catalog {
            tab("Home", icon(R.drawable.ic_home)) {
                grid("Recently played", size = GridSize.Large) {
                    music.recent.forEach { item(it.id, it.title, it.artist, artwork = it.cover) }
                }
            }
            tab("Library", icon(R.drawable.ic_library)) {
                rows("Playlists") { music.playlists.forEach { item(it.id, it.name) } }
            }
        }
    }

    override suspend fun sessionToken() = player.platformSessionToken()

    override fun onPlay(item: CatalogItem) = player.play(item.id)
}
```

## Screenshots

> **These are not screenshots of a car.** Android Auto draws templates itself and can't run on CI, so the sample has a phone preview that lays out the same catalog. CI captures that preview on an emulator. In a car, the fonts, spacing and colors are the car's. The music and podcasts are made up for the sample.

<img src="docs/screenshots/preview-home.png" alt="Phone preview of the Home tab: a grid of album artwork with progress and new badges" width="700">

| Library | Podcasts |
| :---: | :---: |
| <img src="docs/screenshots/preview-library.png" alt="Phone preview of the Library tab with rows of playlists" width="400"> | <img src="docs/screenshots/preview-podcasts.png" alt="Phone preview of the Podcasts tab" width="400"> |

## Features

- **A small DSL.** Tabs, grids in four sizes, rows, round artwork, progress bars, "new" badges and nested pages.
- **Live updates.** `catalog()` is a `Flow`. A new value redraws the open screen and keeps the selected tab.
- **Limits handled.** The car decides how many items a list may have. Sections are trimmed to fit, first items first.
- **Playback hand-over.** The library registers your media session and opens the car's playback screen after `onPlay`.
- **Loading and errors.** Both have a screen, with text you can replace.

## Installation

Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Then add the dependency:

```kotlin
dependencies {
    implementation("com.github.halilozel1903.car-media-templates:car-media-templates:1.0.0")
}
```

## Set up the manifest

The library adds the `MEDIA_TEMPLATES` permission. Your app declares the service and the Car API level, which must be 8 or higher:

```xml
<application>
    <meta-data
        android:name="androidx.car.app.minCarApiLevel"
        android:value="8" />
    <meta-data
        android:name="com.google.android.gms.car.application"
        android:resource="@xml/automotive_app_desc" />

    <service
        android:name=".CarService"
        android:exported="true">
        <intent-filter>
            <action android:name="androidx.car.app.CarAppService" />
            <category android:name="androidx.car.app.category.MEDIA" />
        </intent-filter>
    </service>
</application>
```

`res/xml/automotive_app_desc.xml`:

```xml
<automotiveApp>
    <uses name="media" />
    <uses name="template" />
</automotiveApp>
```

Older cars don't know media templates. Keep your `MediaBrowserService` or `MediaLibraryService` for them.

## Usage

**Open a page instead of playing**

```kotlin
item(
    id = album.id,
    title = album.title,
    artwork = album.cover,
    page = catalogPage(album.title) {
        rows { album.songs.forEach { item(it.id, it.title, it.length) } }
    },
)
```

**Show progress and what's new**

```kotlin
item(episode.id, episode.title, episode.show, artwork = episode.cover, progress = 0.4f, badge = CatalogBadge.New)
```

**The session token with Media3**

`sessionToken()` returns the platform token, `android.media.session.MediaSession.Token`. The sample gets it from a Media3 session in [`Playback.kt`](sample/src/main/kotlin/io/github/halilozel1903/carmedia/sample/Playback.kt).

## API

| API | What it does |
| --- | --- |
| `CarMediaService` | The car app. Override `catalog()`, `sessionToken()` and `onPlay(item)` |
| `nowPlayingTitle`, `loadingMessage`, `errorMessage(error)` | Text you can replace or translate |
| `catalog { tab { grid { } rows { } } }` | Builds a `Catalog`, up to four tabs |
| `catalogPage(title) { }` | A page that opens from an item |
| `CatalogTemplates(carContext, onItemClick)` | Only the templates, for apps with their own `Screen`s |
| `List<CatalogSection>.trimToLimit(limit)` | Cuts sections to an item limit |

## Sample app

The sample plays short tones it generates itself, so it needs no network. To see it in a car layout, install it on a phone, turn on unknown sources in the Android Auto developer settings and connect the [Desktop Head Unit](https://developer.android.com/training/cars/testing/dhu).

So far the templates are covered by unit tests with the Car App Library's test hosts. They have not been tried in a real car.

## License

MIT, see [LICENSE](LICENSE).
