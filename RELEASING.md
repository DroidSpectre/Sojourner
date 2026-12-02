# Releasing

## Version rules

- `next-version.properties`, `AndroidManifest.xml`, and release tag must agree.
- `versionCode` never repeats for a new release.
- Earlier release directories are immutable. `OVERWRITE_RELEASE=1` exists only
  for development rebuilds of the current version.

## Build

```sh
cd /root/Aetherix-Explorer
bash scripts/build-apk-nogradle.sh
```

The build:

1. compiles resources with aapt2;
2. links resources and generates `R.java`;
3. compiles Java with `javac -source 8 -target 8`;
4. dexes with D8 `--min-api 26`;
5. aligns and signs with the local debug keystore;
6. writes `INSTALL.txt` and `SHA256SUMS`;
7. publishes the APK and exact source snapshot to
   `/sdcard/Download/Aetherix-Explorer/releases/<tag>/`.

The source archive excludes `build/`, `.superpowers/`, `*.apk`, and
`*.keystore`.

## Verify before handoff

```sh
bash tests/audit-port.sh final
bash tests/audit-port.sh java
/opt/android-sdk/build-tools/36.0.0/aapt2 dump badging \
  build/nogradle/Aetherix-Explorer-v1.6.0+11.apk | rg 'package:'
(cd /sdcard/Download/Aetherix-Explorer/releases/v1.6.0+11 && sha256sum -c SHA256SUMS)
(cd /sdcard/Download/Aetherix-Explorer/releases/v1.4.1+8 && sha256sum -c /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1.4/progress-v1.4.1-release.sha256)
(cd /sdcard/Download/Aetherix-Explorer/releases/v1.0.0+1 && sha256sum -c /root/Aetherix-Explorer/.superpowers/sdd/2026-12-01-aetherix-explorer-v1.1/progress-v1-release.sha256)
```

Then run `docs/MANUAL_TEST_CHECKLIST.md` on a device.

## Public release gate

Before public distribution:

- replace the debug keystore with a dedicated release key;
- file the Google Play All-files access declaration;
- complete two-device manual verification;
- publish new release notes and checksums.
