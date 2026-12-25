# WiFi Finder

A privacy-minded Android Wi-Fi utility. GitHub Actions builds a debug APK on pushes to main.

Package: `com.vukitch.wififinder` · Min Android 10 / API 29 · Target Android 17 / API 37.

## Version 0.3.0

- Real nearby Wi-Fi scan using Android's Wi-Fi APIs.
- Runtime location permission flow required by Android for scan results.
- Displays SSID, BSSID, RSSI, frequency band and detected security type.
- Tap a discovered network to enter its password and request adding it through Android's own Wi-Fi flow.
- Android 11+ uses the system `ACTION_WIFI_ADD_NETWORKS` confirmation screen; Android 10 submits a Wi-Fi suggestion and leaves the final connection decision to the OS.
- Supports open, WPA2-Personal and WPA3-Personal networks; unsupported security modes are reported rather than guessed.
- Handles Android scan throttling and cached results.
- Russian and English interface.

## Planned

- Encrypted local password vault with manual entry and QR import.
- Opt-in community hotspot catalogue.
- Internet, DNS and latency diagnostics.

The app does not crack passwords, extract saved credentials, intercept traffic, or fabricate nearby networks. Wi-Fi credentials are passed to Android's system Wi-Fi APIs; the app does not upload them.
