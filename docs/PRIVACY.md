# OpenRadio — Privacy and network notice

OpenRadio is an Android internet radio player. It does not intentionally include an advertising or analytics SDK. CI checks for a number of known tracking/proprietary SDK groups in the resolved release dependency graph, but this check is not proof that all dependencies are free software.

- **App startup:** The starting country comes from your device locale. No automatic IP geolocation request is made.
- **Explicit IP country detection:** If you request location by IP, OpenRadio queries ipapi.co or ipwho.is over HTTPS. Those services can see your public IP and network request.
- **Station discovery:** Internet radio directory services such as RadioBrowser, SomaFM, iHeartRadio and FMStream receive network requests.
- **Listening:** The radio station provider sees the connection. Some broadcasts use unencrypted HTTP, especially user-added stations.
- **Cover art and logos:** External image hosts are contacted for explicitly supplied artwork. If an explicit logo is unavailable, with metadata and image downloads enabled the app may query RadioBrowser by public station name; stream URLs and credentials are not sent. Only known public provider identities are eligible. Exact identity is checked locally; otherwise a generic badge is shown. No automatic image proxy or inferred stream-host favicon is used.
- **Song information:** Apple's iTunes metadata endpoint may be queried for song information and cover art. MusicBrainz may receive the artist and song title when iTunes cannot supply a reliable album. Both are subject to the existing external metadata/data-saver policy. No audio, listening history, account data or location is submitted for these lookups.
- **Language packs:** Only when you explicitly open the downloadable catalog or select a download, OpenRadio contacts raw.githubusercontent.com over HTTPS. GitHub can see your public IP and request. Opening the public web catalog uses your browser. Installed language files work offline; there is no automatic polling, account requirement or translation service.
- **Version checks:** Official GitHub builds can check `api.github.com` while the app is visible, at most once per 24 hours automatically. The notice preference can disable automatic checks. Manual checks are available; no installation or background scheduling is performed. GitHub can see the public IP and request.
- **Feedback:** Station suggestions, corrections and playback reports open an editable public GitHub issue draft only after user action. The app does not submit an issue, include device/account/history data automatically, or process payments. Users should include only public station information.
- **Stored data:** Favorites, history, custom stations and theme preferences may be saved locally and included in Android system backups according to device configuration.

OpenRadio does not control third-party service data retention or logging. Internet connectivity is required for most stations.

Source and issue tracking: https://github.com/latanvillegas/Radio-Escucha

- **Station song enrichment:** For a supported public AzuraCast listener URL, the app may contact that same public station host over HTTPS for current song details when metadata lookup is enabled and the stream title lacks artist or album, or while playing without a valid stream title. In the latter case, periodic requests stop on pause, buffering, station change or when stream metadata becomes available; the existing cache and cooldown limit network traffic. It sends no account, credentials, audio, location or listening history; the station host receives the request and public IP. No automatic admin access, redirects or private-network endpoint queries are used.
