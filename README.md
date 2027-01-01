# NPP Tracker

An Android app that tracks the daily status of every commercial nuclear power reactor in the United States. It is built with Jetpack Compose and Material 3, and it adapts to phones, foldables and tablets.

<p>
  <img src="docs/screenshots/phone-units.png" width="240" alt="Unit list on a phone">
  <img src="docs/screenshots/phone-detail.png" width="240" alt="Unit details on a phone">
  <img src="docs/screenshots/phone-overview.png" width="240" alt="Fleet overview on a phone">
  <img src="docs/screenshots/phone-restarts.png" width="240" alt="Plant restarts on a phone">
</p>
<p>
  <img src="docs/screenshots/tablet-list-detail.png" width="720" alt="List and details side by side on a tablet">
</p>

## Features

- **All 95 licensed units** with their latest power level (percent of licensed thermal power), grouped as full power, reduced power or offline.
- **Search, filters and sorting**: by name, state, operator or vendor; filter by status or by starred units; sort by name, power, change or state.
- **Unit details**:
  - a 30-day, 90-day or 1-year power chart (tap or drag to read a day's value)
  - outage history and how long the unit has been online or offline
  - why it is offline, where the plant reported an event to the NRC, with a link to the report
  - estimated thermal output, licensing data, vendor and containment type
  - a second unit on the same chart, to compare the two
  - sharing the chart as a picture, or its days as a CSV file
  - other units at the same site, and links to the NRC unit page and a map
- **Fleet overview**:
  - how many units are generating, and fleet output weighted by licensed thermal power
  - the fleet output trend over the year
  - which units are offline or at reduced power, and what changed since the previous report
  - a map by state, which lists the units of the state you tap
  - units offline on each day of the kept history, month by month, with the refueling seasons in it
  - licenses: how many end in each five years, and whose are next
  - rankings: the longest runs, the most days at full power, and the fleets of the operators
  - breakdowns by NRC region and reactor type
- **Plant restarts**: the shut-down reactors being returned to service (currently Palisades, Crane / Three Mile Island Unit 1 and Duane Arnold). For each one:
  - its stage, from announcement through NRC review, fuel loading and startup
  - a dated timeline of milestones, plus the target date, capacity, design, power buyer and federal financing
  - links to the sources and the NRC page
  - for a restart that already appears in the NRC daily report (Palisades), its live status and a link to its unit page; that unit is marked "Restarting" in the lists
- **New reactors**: below the restarts, the reactors under NRC review and those with a construction permit, each with its design, its timeline and a link to the NRC's page
- **Widget**: how many units are generating, and the power of your starred units, on the home screen
- **Alerts**, once switched on in Settings: a notification when a starred unit, or any unit, goes offline, comes back or changes by 20 points or more
- **Settings for the look**, with a search and live previews:
  - light, dark or pure black; colors from the wallpaper (Android 12 and later), or eleven accents and any hue of your own
  - four palettes, three levels of contrast and four corner sizes; the colors for full, reduced and offline stay the same with every accent and palette
  - springs that bounce or glide, their speed, and **Reduce motion**
- **Works offline**: the last report is cached on the device, and pulling down refreshes it. Days that drop out of the NRC's 365-day file are kept, so the charts grow past one year

### Foldables and tablets

- The navigation bar becomes a navigation rail on wider windows.
- From medium width up (an unfolded foldable or a portrait tablet), the unit list and the unit details are shown side by side. The divider between them can be dragged, and the panes stay clear of a foldable's hinge.
- The overview cards flow into as many columns as fit.
- On a foldable half open, the overview, the restarts and the settings split at the hinge.
- The selected unit, filters and scroll position are kept through rotation, resizing and fold/unfold.

<img src="docs/screenshots/foldable-list-detail.png" width="420" alt="List and details side by side on an unfolded foldable">

## Install

Download `npp-tracker-(version).apk` from the [latest release](../../releases/latest) and open it on your device.

Every push to `main` and every pull request also makes a test build. To install one:

1. Open the repository's **Actions** tab and pick the latest successful run.
2. Download the `npp-tracker-apk` artifact and unzip it.
3. Open `app-release.apk` on your device. You will need to allow installs from that source.

Requires Android 8.0 (API 26) or later.

Test builds are signed with the shared key in `app/debug.keystore`, so each new one installs over the previous one without uninstalling. That key is public. Releases have a private key, so uninstall a test build before you install a release.

## Build locally

You need JDK 17 or later and the Android SDK (Android Studio installs both).

```sh
./gradlew testDebugUnitTest   # unit and screen tests; -Proborazzi.test.record=true saves pictures in app/src/test/screenshots
./gradlew assembleDebug       # debug build
./gradlew assembleRelease     # minified release build (app/build/outputs/apk/release/)
```

## Releasing

Raise `versionCode` and `versionName` in `app/build.gradle.kts` and write what is new to
`fastlane/metadata/android/en-US/changelogs/(versionCode).txt`. Once that is merged into `main`, the workflow Release
tests, builds, signs and publishes it. Changes that leave the version alone release nothing. The secret `RELEASE_KEY`
holds the signing key in Base64. Without it, or with another key than the latest release has, nothing is published.


What is planned next is in [ROADMAP.md](ROADMAP.md).

## Data sources

- **Power levels**: the NRC [Power Reactor Status Report](https://www.nrc.gov/documents-reports/document-collections/events-reports-associated-with/power-reactor-status-reports/ps). The app downloads the 365-day text file, which the NRC updates every day. The app refreshes it on launch when the cached copy is more than an hour old, and whenever you pull to refresh.
- **Unit details**: the NRC [list of operating power reactor units](https://www.nrc.gov/facilities-safety/operating-reactors/list-power-reactor-units) and each unit's NRC page. Those pages can be years behind on renewed licenses, so the dates are corrected from the NRC's lists of [initial](https://www.nrc.gov/licensing-applications/status-initial-license-renewal-applications-and-industry-initiatives) and [subsequent](https://www.nrc.gov/licensing-applications/operating-reactor-licensing/reactor-license-renewal/status-subsequent-license-renewal-applications) renewals. These are bundled in `app/src/main/assets/reactors.json`. When the NRC adds or removes a unit, regenerate the file:

  ```sh
  python3 tools/generate_reactors.py
  ```

  A unit that appears in the daily report but is missing from the bundled file still shows up, just without its details.
- **Why a unit is offline**: the NRC's daily [event notification reports](https://www.nrc.gov/documents-reports/document-collections/events-reports-associated-with/event-notification-reports), looked up when you open an offline unit: the day it went to 0% and the four after it. Most outages are planned and have no report.
- **Restart projects**: curated by hand from NRC documents and news reports in `app/src/main/assets/restarts.json`. The app also downloads that file from this repository's `main` branch when it refreshes, so you can update the restart list by editing the file on GitHub, with no new build. If the downloaded copy's `updated` date is older than the copy built into the app, the built-in one is used, so bump that date with each edit. The unit tests check the file, so a malformed edit fails the build. Each project has a `stage` (`announced`, `nrc_review`, `approved`, `fuel_load`, `startup` or `operating`) and a list of milestones. A milestone date can be `yyyy-MM-dd`, `yyyy-MM`, a year, a phrase such as `Early 2029`, or empty.
- **New reactors**: curated by hand from the NRC's project pages in `app/src/main/assets/newreactors.json`, and updated the same way as the restarts. `asks` says what the owner applied for, and `issued` is the day the NRC granted it; leave it out while the review is open.

Power is reported as a percentage of licensed thermal power as of the morning of the report date. Thermal output figures are estimates (licensed MWt × reported power). This project is not affiliated with or endorsed by the NRC.

## Project layout

```
app/src/main/java/io/github/l0gic0l/npptracker/
├── alerts/        the check for a new report while the app is closed, and its notification
├── data/          NRC download and cache, report parser, unit and fleet statistics, restarts, new reactors
├── ui/
│   ├── NppApp.kt        app shell: look, adaptive navigation suite, about dialog
│   ├── NppViewModel.kt  state, filtering, sorting, starred units
│   ├── units/           list/detail pane scaffold, list pane, detail pane
│   ├── overview/        fleet dashboard
│   ├── restarts/        plant restart projects
│   ├── settings/        the settings, their search and previews
│   ├── components/      power ring, chart, cards, formatting
│   ├── adaptive/        the split at a foldable's hinge
│   ├── expressive/      Material 3 Expressive parts: shapes, connected buttons, stacks
│   ├── motion/          animation speed and Reduce motion
│   └── theme/           Material 3 theme: wallpaper or built-in colors, palettes, contrast, corners
tools/generate_reactors.py   regenerates the bundled unit details
```
