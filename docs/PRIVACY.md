# OpenRadio — Privacy and network notice

OpenRadio is an Android internet radio player. It does not intentionally include an advertising or analytics SDK. CI checks for a number of known tracking/proprietary SDK groups in the resolved release dependency graph, but this check is not proof that all dependencies are free software.

- **App startup:** The starting country comes from your device locale. No automatic IP geolocation request is made.
- **Explicit IP country detection:** If you request location by IP, OpenRadio queries ipapi.co or ipwho.is over HTTPS. Those services can see your public IP and network request.
- **Station discovery:** Internet radio directory services such as RadioBrowser, SomaFM, iHeartRadio and FMStream receive network requests.
- **Listening:** The radio station provider sees the connection. Some broadcasts use unencrypted HTTP, especially user-added stations.
- **Cover art and logos:** External image hosts are contacted for explicitly supplied artwork. The app uses a local generic station badge if an image is unavailable; it no longer sends logo URLs to automatic image proxies or infers favicons from server domains.
- **Song information:** Apple's iTunes metadata endpoint may be queried to identify or show cover art.
- **Language packs:** Only when you explicitly open the downloadable catalog or select a download, OpenRadio contacts raw.githubusercontent.com over HTTPS. GitHub can see your public IP and request. Opening the public web catalog uses your browser. Installed language files work offline; there is no automatic polling, account requirement or translation service.
- **Version checks:** Official GitHub builds can check `api.github.com` while the app is visible, at most once per 24 hours automatically. The notice preference can disable automatic checks. Manual checks are available; no installation or background scheduling is performed. GitHub can see the public IP and request.
- **Feedback:** Station suggestions, corrections and playback reports open an editable public GitHub issue draft only after user action. The app does not submit an issue, include device/account/history data automatically, or process payments. Users should include only public station information.
- **Stored data:** Favorites, history, custom stations and theme preferences may be saved locally and included in Android system backups according to device configuration.

OpenRadio does not control third-party service data retention or logging. Internet connectivity is required for most stations.

Source and issue tracking: https://github.com/latanvillegas/Radio-Escucha
