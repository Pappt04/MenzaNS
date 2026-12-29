<img src="app/src/main/ic_launcher-playstore.png" alt="MenzaNS logo" width="96">

# MenzaNS

An Android app for students who eat at the University of Novi Sad canteen. It shows how long the queue is, what is on the menu
and how many meal tokens you have left.

**[Download the APK](https://github.com/Pappt04/MenzaNS/releases/latest/download/MenzaNS.apk)** · [Website](https://apollo4.duckdns.org/menzans/) · [All releases](https://github.com/Pappt04/MenzaNS/releases)

![Home with a short and a long queue, menu, statistics and card screens](design/built.png)

## Features

- **Queue:** the current wait, the expected crowd for the rest of the day and when it gets quieter. You can report your own wait.
- **Canteen card:** hold the card to the phone to read your tokens, balance and last transaction over NFC. Reading never changes the card.
- **Tokens:** use a token with one tap, or let the app count your visits by location; you can undo a wrong one from the notification. It warns you when you are running low.
- **Menu:** breakfast, lunch and dinner for every day the canteen has published.
- **Statistics:** meals and spending by month, compared with the month before, and when, how long and on which day you usually eat.
- Home screen widgets for the menu, tokens and waiting time, light and dark theme, English, Serbian and Hungarian.

The expected crowd is a forecast, not a live count; the app shows the date it was made.

## Install

The app is currently not on Google Play. You need Android 11 or newer.

1. Download [MenzaNS.apk](https://github.com/Pappt04/MenzaNS/releases/latest/download/MenzaNS.apk) on your phone and open it.
2. Allow your browser to install apps when Android asks.

If Android refuses to update an older MenzaNS, that one was signed with a different key. Uninstall it first; this deletes the
data saved in the app. To update later, install the newest APK over the old one.

### Automatic updates

[Obtainium](https://obtainium.imranr.dev) is a free app that tells you about new MenzaNS releases and installs them from GitHub.
Install it, then [add MenzaNS](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Pappt04/MenzaNS),
or paste `https://github.com/Pappt04/MenzaNS` under **Add App**.

## Privacy

The app sends the server a random user ID, the times you enter and leave the canteen, your logged meals, your votes on dishes and the waits you report.
What it reads from the card stays on the phone. The card also holds your JMBG, which the app never decodes, shows or stores.
See the [privacy policy](https://apollo4.duckdns.org/menzaapi/webapi/privacyPolicy) and
[how to delete your data](https://apollo4.duckdns.org/menzaapi/webapi/dataDeletionDisclosure).

## Development

You need JDK 17 and the Android SDK (API 36).

```bash
./gradlew assembleDebug                          # debug APK, installs next to the released app
./gradlew testDebugUnitTest :menzacard:test      # unit tests
./gradlew assembleRelease                        # minified APK
```

The debug build talks to a server on your own network: set its address in
[`app/src/debug/.../AppConfig.kt`](app/src/debug/java/com/pappt04/menzans/data/consts/AppConfig.kt).

Release builds are signed with the key named in `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`),
or with the debug key when that file is missing. The file is ignored by Git; never commit it. Raise both numbers in
[`app/version.properties`](app/version.properties) before a release, and name the uploaded file `MenzaNS.apk` so the download link keeps working.

| Folder | Contents |
|---|---|
| `app/` | The app: Kotlin, Jetpack Compose, Koin, Retrofit, Room, DataStore |
| [`menzacard/`](menzacard/README.md) | Library that reads the canteen card |
| `design/` | Mockups and logo |

More about the tests is in [TESTING.md](TESTING.md).

## Credits

Made by [Pappt04](https://github.com/Pappt04). The card reader is based on [Menzomat](https://github.com/MikMik1011/menzomat) by Miša Stefanović.

Questions and feedback: apollo4.labs@gmail.com

## License

[AGPL-3.0](LICENSE)
