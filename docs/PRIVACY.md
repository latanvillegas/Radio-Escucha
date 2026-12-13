# OpenRadio — Privacy and network notice

OpenRadio is an Android internet radio player. It does not intentionally include an advertising or analytics SDK. CI checks for a number of known tracking/proprietary SDK groups in the resolved release dependency graph, but this check is not proof that all dependencies are free software.

- **App startup:** The starting country comes from your device locale. No automatic IP geolocation request is made.
- **Explicit IP country detection:** If you request location by IP, OpenRadio queries ipapi.co or ipwho.is over HTTPS. Those services can see your public IP and network request.
- **Station discovery:** Internet radio directory services such as RadioBrowser, SomaFM, iHeartRadio and FMStream receive network requests.
- **Listening:** The radio station provider sees the connection. Some broadcasts use unencrypted HTTP, especially user-added stations.
- **Cover art and logos:** External image hosts are contacted for explicitly supplied artwork. If an explicit logo is unavailable, with metadata and image downloads enabled the app may query RadioBrowser by public station name; stream URLs and credentials are not sent. Only known public provider identities are eligible. Exact identity is checked locally; otherwise a generic badge is shown. With image downloads and external lookup enabled, known public catalog image URLs without credentials, query or fragment may be sent to wsrv.nl for format conversion, and explicitly supplied public homepage domains may be sent to Google S2 for favicon recovery. These services receive the image URL or domain and public IP. User-entered station URLs, stream URLs, private or token-bearing image URLs are not forwarded; no favicon is inferred from a stream host.
- **Song information:** Apple's iTunes metadata endpoint may be queried for song information and cover art. MusicBrainz may receive the artist and song title when iTunes cannot supply a reliable album. Both are subject to the existing external metadata/data-saver policy. No audio, listening history, account data or location is submitted for these lookups.
- **Language packs:** Only when you explicitly open the downloadable catalog or select a download, OpenRadio contacts raw.githubusercontent.com over HTTPS. GitHub can see your public IP and request. Opening the public web catalog uses your browser. Installed language files work offline; there is no automatic polling, account requirement or translation service.
- **Version checks:** Eligible official direct-distribution builds query `api.github.com` over HTTPS while visible and through a unique WorkManager job at a nominal six-hour interval when network access and notification permissions allow. Automatic requests share a six-hour throttle and local cached release metadata; Android may defer background work. The notice preference disables automatic checks and cancels the update notification; manual checks remain available. GitHub sees the public IP and request. Version checks do not upload user data, download APKs, install updates or use Firebase/Google Play Services. Store-managed installations delegate to their original source.
- **Feedback:** Station suggestions, corrections and playback reports open an editable public GitHub issue draft only after user action. The app does not submit an issue, include device/account/history data automatically, or process payments. Users should include only public station information.
- **Stored data:** Favorites, history, custom stations and theme preferences may be saved locally and included in Android system backups according to device configuration.

OpenRadio does not control third-party service data retention or logging. Internet connectivity is required for most stations.

Source and issue tracking: https://github.com/latanvillegas/Radio-Escucha

- **Station song enrichment:** For a supported public AzuraCast listener URL, the app may contact that same public station host over HTTPS for current song details when metadata lookup is enabled and the stream title lacks artist or album, or while playing without a valid stream title. In the latter case, periodic requests stop on pause, buffering, station change or when stream metadata becomes available; the existing cache and cooldown limit network traffic. It sends no account, credentials, audio, location or listening history; the station host receives the request and public IP. No automatic admin access, redirects or private-network endpoint queries are used.

Public catalog logo transcoding is not limited to a fixed host list. Explicit catalog image URLs may include ordinary size, format or version parameters. URLs with credentials, unrecognized query parameters or private/local hostnames are not forwarded to the transcoder. The separate directory search still respects external metadata settings; no stream URL is sent to the image proxy.

Discovery uses the public directory's explicit homepage if the station has no supplied favicon. With external lookup and image downloads enabled, its public logo URL can use the existing format converter and the explicit logo domain can supply a fallback favicon, excluding known shared/CDN hosts. Public directory snapshots and SomaFM are eligible for explicit-image conversion; shared channel icons are not inferred. No audio URL or credential is sent to the image service. Other screens keep their existing image policy.

Discovery logo recovery is independent of the music metadata switch. Image download, metered-network and Wi-Fi preferences still control network image loads. Unknown image query parameters do not block domain-only favicon fallback; no such parameters are forwarded to the favicon service. A station-specific image subdomain is no longer rejected merely because of its prefix.

## Store data disclosure and user controls (distribution preparation)

This section summarizes the documented behavior for store questionnaires. It is not a completed store-specific Data Safety declaration; confirm the current release, third-party retention practices and each platform's definitions before submitting.

| Data or event | Purpose and handling |
| --- | --- |
| Public IP and network request metadata | Radio streams, directories and auxiliary services receive connection data; IP-based country lookup is only user-requested. Provider retention is not controlled by OpenRadio. |
| Public station names, homepage domains and eligible image URLs | Station lookup and artwork recovery as described above; no forwarding of private, credential-bearing or stream URLs to image services. |
| Artist and song title | Optional external music metadata and album/cover lookup according to existing settings; no audio or listening history sent for those lookups. |
| Favorites, history, custom stations and settings | Local app data; system backup may apply; import/export uses user-selected data. Review local deletion and backup behavior before promising complete erasure. |
| Version/language catalog requests | GitHub endpoints according to the controls described above, including periodic update metadata checks for eligible builds; no automatic APK installation. |
| Feedback drafts | User-initiated public GitHub issue draft; user decides what to send. |

No advertising or analytics SDK is intentionally included; a known-group scan does not prove that third parties do not log requests. Some radio connections are unencrypted HTTP. Do not declare all data encrypted in transit, no data shared, no collection by any third party, or universal suitability for children without a store-specific assessment. A public privacy contact chosen by the maintainer and any required standalone policy page remain to be confirmed. Users can report privacy concerns using the repository issue tracker without posting private information; a dedicated private contact, retention schedule and store-specific declarations are pending owner review.

See [Licenses and third-party attribution](THIRD_PARTY_ATTRIBUTION.md) and [Distribution readiness](DISTRIBUTION_READINESS.md).

## Package migration

The development identity is `studio.latanvillegas.openradio`; earlier public releases keep their original package. Android isolates application storage and backup eligibility by identity. Installing the new package does not automatically migrate favorites, history, custom stations, preferences or backups. Use supported exports/imports and verify what is transferred before uninstalling the previous app. See [identity migration](IDENTITY_MIGRATION.md).
