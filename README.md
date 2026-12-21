# DeRootify

A small, open-source cleanup tool for Meta Quest headsets that reverses what a root tool
(e.g. [Tiramisu](https://github.com/justbytee/tiramisu)) leaves behind, once you're done
using root and want your headset back to a normal, unrooted state.

## Why this exists

Rooting a Quest headset with a tool like Tiramisu leaves traces behind even after you
uninstall the root manager app from the launcher:

- The exploit binary and its working files are dropped directly into `/data/local/tmp`
  via shell, **outside** of any installed app package — so uninstalling the root manager
  app through the normal Android UI never removes them.
- The root manager app itself (and sometimes the rooting app under an obfuscated package
  name) stays installed until removed explicitly.
- Leftover download files can be left in the shared Downloads folder.

Games/apps with anti-tamper checks (root detection) can keep flagging a device as rooted
even after you think you've "undone" it, specifically because of these leftovers. DeRootify
finds and removes them.

## What it actually does

All of this happens locally on your device. There is no network code in this app at all —
check for yourself, there isn't an `INTERNET` permission in `AndroidManifest.xml` and no
networking API is used anywhere in `MainActivity.java`.

1. **Root check.** Runs `su -c id` to confirm the app currently has a superuser grant
   (through whatever root manager — Magisk, KernelSU, SukiSU Nova, etc. — you're using).
   This is a standard, user-approved root permission grant like any other root app uses;
   DeRootify cannot and does not try to bypass this.
2. **Exploit leftovers.** Removes a known, hardcoded list of files from
   `/data/local/tmp` (see `TMP_LEFTOVERS` in `MainActivity.java`) via `su`.
3. **Root-manager apps.** Checks for a hardcoded list of known root-manager/root-tool
   package names (see `KNOWN_ROOT_PKGS`) across every Android user profile on the device,
   and silently uninstalls any that are found via `su -c pm uninstall` — the same thing
   `adb shell pm uninstall` would do, just run from on-device once you already have root.
4. **Downloads folder.** Deletes a short, hardcoded list of known leftover filenames from
   the shared Downloads folder, if present.

Nothing here is obfuscated, there's no dynamic code loading, and the full list of what it
touches is the two small arrays (`KNOWN_ROOT_PKGS`, `TMP_LEFTOVERS`) and the Downloads
filename list near the top/middle of `MainActivity.java` — read it, it's short.

## Permissions used

- `WRITE_EXTERNAL_STORAGE` / `READ_EXTERNAL_STORAGE` — to delete known leftover files from
  the Downloads folder. Requested at runtime, not silently granted.

That's it. No `INTERNET`, no contacts/camera/location/SMS, nothing that reads personal data.

## Building it yourself

This isn't a Gradle project — it's built directly with the standard Android SDK
command-line tools, so you can reproduce the exact APK yourself without trusting a binary:

```sh
# compile + link resources
aapt2 compile --dir res -o res.zip
aapt2 link -o base.apk -I android.jar --manifest AndroidManifest.xml -R res.zip --java gen --auto-add-overlay

# compile Java
javac --release 11 -cp android.jar -d obj src/com/derootify/app/MainActivity.java gen/com/derootify/app/R.java

# dex
d8 --output obj --min-api 24 obj/com/derootify/app/*.class

# package, align, sign
cp base.apk unsigned.apk && (cd obj && zip -r ../unsigned.apk classes.dex)
zipalign -f -p 4 unsigned.apk aligned.apk
apksigner sign --ks your.jks --out DeRootify.apk aligned.apk
```

`android.jar` is a standard Android SDK platform jar (API 28 here) — grab it from
`platforms/android-28/android.jar` in any Android SDK install, or from Google's SDK
repository.

## Disclaimer

This tool requires an active root grant to do anything beyond the root status check — it
doesn't escalate privileges itself, exploit anything, or run without you first rooting via
your own root manager. It's provided as-is for personal use on your own device.

## License

MIT — see [LICENSE](LICENSE).
