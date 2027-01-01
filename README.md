# Ad Shield Home

Ad Shield Home is a small Android home screen for Ad Shield, Ad-Free Tube Setup, MicroG, and Spotube. It brings their install and setup status together in one place. Each piece has a Download button right inside this app: tap Download and the newest file is downloaded directly, checked, and handed to Android's own installer, which asks you before installing. No web pages or browser are opened, and nothing installs silently. It does not change Ad Shield blocking.

## Three separate engines

Ad Shield handles DNS filtering. Tube Setup patches YouTube and its helper components. Spotube handles music playback. Ad Shield Home is a guide and status view; these tools remain separate.

## Setup order

Use the setup guide in order: install Ad Shield, allow its VPN prompt and enable always-on VPN, set its battery use to Unrestricted, install Tube Setup and its MicroG helper, let Tube Setup patch the exact YouTube version it requests, then install Spotube. Do not install the clean YouTube download yourself. Set Spotube to 96 kbps, turn Smart transitions off, and enable music caching before playback.

## Status and limits

Green means a positive check, yellow means unknown or needs a check, and red means missing or off. Text labels are shown with colors. Spotube settings are marked “confirmed by you”; this app cannot read them. Patch freshness is always shown as unknown unless Tube Setup itself reports it. Ad Shield status needs a compatible status provider; older versions may not provide live status. A known-bad list match is a reason to look, not an accusation.

The update checker runs automatically each time this app opens (at most once a minute, and again right away if an installed version changed) and whenever you tap its button. It checks GitHub release metadata for Ad Shield, Tube Setup, MicroG, Spotube, and Ad Shield Home itself, shows installed versus newest for each, and says plainly when it could not check. There is no background service and no notifications. and every row has a Download button that fetches that piece's newest file directly inside the app, including updates to Ad Shield Home itself. Downloaded files are checked before installing: the size and published fingerprint must match, the file must be the app it claims to be, and Ad Shield and Ad Shield Home downloads must carry the same signing key as the installed app when that can be read. Android may ask once for permission to let this app install the others ("Allow from this source"). No accounts, cloud service, or analytics are used by this app. Network access is used only for release checks and for downloading the app files you tap Download for.

## Build

Requires Java 17 and Android SDK platform 36. Run `./gradlew testDebugUnitTest` and `./gradlew assembleRelease`. Optional local signing can be configured with `../signing.properties` using `storeFile`, `storePassword`, `keyAlias`, and `keyPassword` properties.

Size: 20,224 bytes (0.1.0 release APK)

## License

Ad Shield Home is licensed under the GNU General Public License, version 3 or (at your option) any later version. See [GNU GPL v3](https://www.gnu.org/licenses/gpl-3.0.html). This repository includes a short notice; distributions should include the full license text.
