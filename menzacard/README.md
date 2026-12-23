# menzacard

Reads a Serbian student canteen card (MIFARE DESFire EV3, Novi Sad and Belgrade) over NFC. Read-only, no keys, no UI, no storage.

```kotlin
val reader = MenzaCardReader(context)   // one per process
reader.enable(activity)                 // onResume
reader.disable(activity)                // onPause
reader.scans.collect { scan -> /* CardScan.Reading, Read or Failed */ }
```

## Origin

Everything under `st.misa.menzomat` is copied from [Menzomat](https://github.com/MikMik1011/menzomat) by Miša Stefanović
(AGPL-3.0, like this repository), commit `1a55616cf9f9ac422246c2e9988ed8fd51d6e908`. Packages and file names are kept so
upstream fixes can be diffed in. Changed on 2026-12-23:

- `okio.IOException` is `java.io.IOException`, which is the same class on Android.
- Serialization, storage, settings, widgets and UI are left out.
- `Scan.kt` drops `ScanEvent` and `NotStored`, and adds `NotStudentCard`.

`com.pappt04.menzacard` is ours: the public entry point.

## Privacy

File `0x00` of the card also holds the holder's JMBG (national id). It is read along with the name but never decoded, and the
raw bytes never leave this module. Keep it that way: do not expose, log or store `CardDump`.
