# WiFi Finder

A privacy-minded Android Wi-Fi utility.

## MVP
- Modern dark interface
- Russian / English language switch
- Navigation for nearby networks, password vault, public hotspots and diagnostics
- No fabricated scan results, password cracking or extraction

## Build
GitHub Actions builds a debug APK on every push to `main`.

Package: `com.vukitch.wififinder`  
Minimum Android: 10 (API 29)  
Target / compile SDK: Android 17 (API 37)

This first build contains the app shell. Real Wi-Fi scanning, encrypted local vault, community hotspot data and connection diagnostics are planned for subsequent implementation stages.
