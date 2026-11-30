# Releasing

Releases are built by GitHub Actions (`.github/workflows/release.yml`) when a tag like `v1.2.3` is pushed: a signed release APK, attached to a GitHub release with generated release notes.

- **Version:** from the tag. `versionName` = `1.2.3`, `versionCode` = `1 * 10000 + 2 * 100 + 3` = `10203` (minor and patch stay below 100). Local builds keep `0.1.0` / `1`.
- **Signing:** only through GitHub secrets. The keystore never goes into Git (`*.jks`, `*.keystore` are git-ignored); the workflow decodes it into the runner's temp folder, builds without the configuration cache and deletes it again.
- **Release notes:** generated from the merged pull requests since the last tag, dependency updates in their own section (`.github/release.yml`).

## Secrets

| Secret | What |
|---|---|
| `ANILIST_CLIENT_ID` | The numeric AniList client ID (as in `local.properties`). |
| `RELEASE_KEYSTORE_BASE64` | The upload/release keystore (`.jks`), Base64-encoded in one line. |
| `RELEASE_KEYSTORE_PASSWORD` | The keystore password. |
| `RELEASE_KEY_ALIAS` | The key alias, e.g. `tsuzuki`. |
| `RELEASE_KEY_PASSWORD` | The key password (with PKCS12 keystores the same as the keystore password). |

## One-time setup

1. Create the keystore (once, keep it and its passwords safe; every update must be signed with the same key):
   ```bash
   keytool -genkeypair -v -keystore tsuzuki-release.jks -alias tsuzuki -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Encode it in one line: `base64 -w0 tsuzuki-release.jks` (Linux, Git Bash), or in PowerShell `[Convert]::ToBase64String([IO.File]::ReadAllBytes("tsuzuki-release.jks"))`.
3. Add the five secrets under Settings > Secrets and variables > Actions > New repository secret.

## A release

```bash
git checkout main && git pull
git tag v1.0.0
git push origin v1.0.0
```

The run shows up under Actions > Release; the APK appears under Releases as `tsuzuki-v1.0.0.apk`. A failed run can be repeated by deleting the tag (`git push --delete origin v1.0.0`, `git tag -d v1.0.0`) and pushing it again.

Signing locally works the same way: set `TSUZUKI_KEYSTORE_FILE`, `TSUZUKI_KEYSTORE_PASSWORD`, `TSUZUKI_KEY_ALIAS` and `TSUZUKI_KEY_PASSWORD` and run `./gradlew :app:assembleRelease --no-configuration-cache`.

## Preview APKs from pull requests

Every pull request builds an APK to test on a device before merging (`.github/workflows/pr-apk.yml`). It is the release build, shrunk by R8 like a real release (debug builds don't run R8, so they hide keep-rule bugs such as the widget +1 that did nothing in releases), with `-Ptsuzuki.preview=true`:

- Its own app: `com.tobfd.tsuzuki.preview`, named **Tsuzuki Preview**, installed next to the real app, which stays untouched. Logins, lists and widgets of the two are separate.
- At login both apps can open `tsuzuki://auth`, so Android asks which one; pick Tsuzuki Preview.
- No update check (`-Ptsuzuki.updateCheck=false`), version `pr<N>-<commit>`, `versionCode` = the workflow's run number, so each preview installs over the one before.
- The run attaches the `.apk` unzipped (kept 14 days) and links it in a comment on the pull request, updated by every run. The link needs a GitHub login; on the phone open it in a browser signed in to GitHub, or use the GitHub app.

Secrets: `ANILIST_CLIENT_ID` (as for releases) and the preview key below. Pull requests from Dependabot and forks get no repository secrets: their preview builds without the client ID (login fails, guest mode works), with a one-off key and without the comment (the link is in the run summary). A one-off key also means uninstalling the previous preview first.

| Secret | What |
|---|---|
| `PREVIEW_KEYSTORE_BASE64` | A keystore only for previews (never the release keystore), alias `preview`, Base64 in one line. |
| `PREVIEW_KEYSTORE_PASSWORD` | Its password (keystore and key, PKCS12). |

Create it once:

```bash
keytool -genkeypair -keystore tsuzuki-preview.jks -storetype PKCS12 -alias preview -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Tsuzuki Preview"
```

then `base64 -w0 tsuzuki-preview.jks` (PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("tsuzuki-preview.jks"))`) into `PREVIEW_KEYSTORE_BASE64` and the password into `PREVIEW_KEYSTORE_PASSWORD`. Losing it only means uninstalling the preview once.

## Update check in the app

The app asks GitHub for the newest release (`GET https://api.github.com/repos/tobfd/tsuzuki/releases/latest`, unauthenticated) and compares its tag with its own `versionName` (`core/data/update`).

- Automatically at most once a day when the app starts (the last check is stored in DataStore), never in debug builds, and only with "Check for updates automatically" on (Settings > About, on by default). Settings > About also checks by hand and shows "Up to date" or "vX.Y.Z available".
- A newer release shows a small card on Home with "Download", which opens the release page in the browser. The app installs nothing and needs no extra permission. Closing the card or using it hides it for that version.
- Drafts, pre-releases and tags that aren't `vX.Y.Z` are ignored; errors and a 404 (no release yet) stay silent.
- The request uses its own OkHttp client without any interceptor, so the AniList token can never be sent to GitHub (`GitHubClientTest`).
- A build for a store turns it off with `-Ptsuzuki.updateCheck=false` (`BuildConfig.UPDATE_CHECK`): no card, no settings rows, no request.

