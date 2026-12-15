# Store assets and release checklist

OpenRadio publishes a signed APK from `vMAJOR.MINOR.PATCH` tags or the dedicated `release/vMAJOR.MINOR.PATCH` branch. Do not retag existing published releases.

## Canonical icon

The Fastlane icons for `es-ES` and `en-US` are **generated from the existing** `app/src/main/res/mipmap/ic_launcher.xml` Android vector and saved as `512 × 512` PNG files. Neither manually drawn nor third-party icons are used.

## Screenshots

The original captures uploaded by the developer are kept in the Git history. The Fastlane screenshot files 1.jpg through 5.jpg are in this order:

1. Home / Inicio
2. Discover / Descubrir
3. Player / Reproductor 3D
4. Library / Biblioteca
5. Settings / Ajustes

The original 691 × 1536 captures exceed IzzyOnDroid's recommended 2:1 maximum ratio. `scripts/prepare_store_assets.py` pads each on the left and right, preserving all visible screen content, to **768 × 1536**; it never crops. Existing screenshots with a valid ratio are left unchanged.

`.github/workflows/store-assets.yml` runs only on manual dispatch, uploads assets for review, and never commits or pushes. The December validation regenerated icons on a disposable copy and found pixel differences; preserve the existing originals unless a separate visual review authorizes replacement. The generated artwork must be present in the commit used for an app Release, because F-Droid and IzzyOnDroid use metadata from the same commit/tag as the APK.

## Release v1.0.1 (historical; do not repeat or retag)

Once assets appear in `main`, create a branch `release/v1.0.1` at the verified `main` commit. GitHub Actions tests, builds and signs an APK, verifies it with `apksigner`, and publishes the release tag `v1.0.1` on success. Do not create the release branch before verifying the image assets.

Historical releases retain their original package and signing key. The development candidate changes the package to `studio.latanvillegas.openradio`; it is not yet published. See [identity migration](IDENTITY_MIGRATION.md).

## Release v1.0.3 (pending authorization)

The validated code candidate is `ea44120` (227 automated tests passed and private device testing reported successful by the maintainer). Release notes are maintained in both Fastlane locales for versionCode 1000003. The current production keystore certificate matches the historical certificate, verified by [isolated certificate check](https://github.com/latanvillegas/Radio-Escucha/actions/runs/49504826736) (SUCCESS). Actual production signing and private-key password verification remain pending. Do not create a release ref, trigger production signing or publish without explicit authorization. See [Release Readiness v1.0.3](RELEASE_READINESS_V1.0.3.md).

## Submission after release

- Orion Store: existing issue #3187 approved on 2026-11-22 for the previous package. Do not resubmit; check the catalogue follows official releases.
- IzzyOnDroid: follow https://izzyondroid.org/docs/general/AppInclusionPolicy/ and follow the existing issue #930; do not open a duplicate. Its current response has not been verified. Note that any FOSS/licence review, APK scanners and device testing are performed by maintainers.
- F-Droid: request inclusion separately if all build dependencies and app assets meet its stricter free-software requirements.

No store is guaranteed to accept an application; listing requires a separate review.

For current channel-specific forms and readiness gates see [Distribution Readiness](DISTRIBUTION_READINESS.md).
