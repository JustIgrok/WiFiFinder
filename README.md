# WiFi Finder

A privacy-minded Android Wi-Fi utility. GitHub Actions builds a debug APK on pushes to main.

Package: `com.vukitch.wififinder` · Min Android 10 / API 29 · Target Android 17 / API 37.

## Version 0.2.0

- Real nearby Wi-Fi scan using Android's Wi-Fi APIs.
- Runtime location permission flow required by Android for scan results.
- Displays SSID, BSSID, RSSI, frequency band and detected security type.
- Handles Android scan throttling and cached results honestly.
- Russian and English interface.

## Planned

- Encrypted local password vault with manual entry and QR import.
- Opt-in community hotspot catalogue.
- Internet, DNS and latency diagnostics.

The app does not crack passwords, extract saved credentials, intercept traffic, or fabricate nearby networks.
