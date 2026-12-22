package com.derootify.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final int REQ_STORAGE = 1001;
    private static final int STEP_DELAY_MS = 650;

    private TextView rootStatus, statusLine, log, footer, toggleDetails, updateBanner, buildInfo, selectionSummary;
    private ProgressBar progress;
    private Button btnClean, btnRecheck, btnOpenManager, btnOpenTiramisu, btnRemoveSelf, btnTryWithoutRoot;
    private Button btnQuest2, btnQuest3, btnQuest3s;
    private LinearLayout setupGroup, progressGroup, headsetGroup, toolGroup;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    private StringBuilder logBuf = new StringBuilder();
    private boolean isRooted = false;
    private boolean running = false;
    private boolean detailsShown = false;
    private boolean forcedNoRoot = false;
    private String selectedHeadset = null;
    private String selectedTool = null;
    private int accentTapCount = 0;
    private boolean updateCheckedOnce = false;

    // Root managers that have their own "grant superuser to this app" screen.
    // Tiramisu itself is NOT one of these - it's the exploit app, not the su granter.
    private static final String[] ROOT_MANAGER_APPS = {
        "com.sukisu.nova",
        "com.topjohnwu.magisk",
        "com.singularity.magisk",
        "eu.chainfire.supersu",
        "com.noshufou.android.su",
        "com.koushikdutta.superuser",
        "com.kingouser.com",
        "me.weishu.kernelsu"
    };

    // Known root-exploit apps (not managers) - each gets a package to uninstall and,
    // where known, an "open" shortcut on the setup row. Label is what the shortcut shows.
    private static final String[] EXPLOIT_PKGS = { "tir.am.isu", "com.raspsu.app", "com.lumi.singularity" };
    private static final String[] EXPLOIT_LABELS = { "Tiramisu", "RASPSU", "Singularity" };

    // Everything deroot should offer to uninstall, including the exploit apps themselves.
    private static final String[] KNOWN_ROOT_PKGS;
    static {
        KNOWN_ROOT_PKGS = new String[ROOT_MANAGER_APPS.length + EXPLOIT_PKGS.length];
        System.arraycopy(ROOT_MANAGER_APPS, 0, KNOWN_ROOT_PKGS, 0, ROOT_MANAGER_APPS.length);
        System.arraycopy(EXPLOIT_PKGS, 0, KNOWN_ROOT_PKGS, ROOT_MANAGER_APPS.length, EXPLOIT_PKGS.length);
    }

    private static final String[] TMP_LEFTOVERS = {
        "/data/local/tmp/tiramisu",
        "/data/local/tmp/.tiramisu",
        "/data/local/tmp/.tcmd",
        "/data/local/tmp/run-out.txt",
        "/data/local/tmp/tiramisu-q2",
        "/data/local/tmp/mochi",
        "/data/local/tmp/mochi.log",
        "/data/local/tmp/q2.log",
        "/data/local/tmp/q2root.log",
        "/data/local/tmp/frida-server",
        "/data/local/tmp/.raspsu",
        "/data/local/tmp/.rh",
        "/data/local/tmp/fugu",
        "/data/local/tmp/dfpoison",
        "/data/local/tmp/e2e.dex",
        "/data/local/tmp/magisk.apk",
        "/data/local/tmp/singularity_magisk.sh",
        "/data/local/tmp/singularity_usb_switches",
        "/data/local/tmp/singularity_usb_pause",
        "/data/local/tmp/kugel_q2",
        "/data/local/tmp/kugel.log",
        "/data/local/tmp/payload_chain.sh",
        "/data/local/tmp/payload_chain.log",
        "/data/local/tmp/stager.log",
        "/data/local/tmp/stager.err",
        "/data/local/tmp/rdbg_cred.ko",
        "/data/local/tmp/uv.ko",
        "/data/local/tmp/flip.ko",
        "/data/local/tmp/cfg_patched.bin",
        "/data/local/tmp/out_inject.spec",
        "/data/local/tmp/out_libas.spec",
        "/data/local/tmp/out_cfg.spec",
        "/data/local/tmp/out_cfg_pe.spec",
        "/data/local/tmp/hide_mc2.pid",
        "/data/local/tmp/hide_mc2.log",
        "/data/local/tmp/empty_mc2.so",
        "/data/local/tmp/meta-horizonos.glb",
        "/data/local/tmp/StartupSoundOverlay.apk",
        "/data/local/tmp/gamepad_toggle.sh",
        "/data/local/tmp/gamepad-cache-patched.txt",
        "/data/local/tmp/persistent_port.sh",
        "/data/local/tmp/remove_modules.sh",
        "/data/local/tmp/soft_reboot.sh",
        "/data/local/tmp/disable_ota.sh",
        "/data/local/tmp/bootanimation.sh",
        "/data/adb/sound_overlay"
    };

    // Fallback su binary locations, tried if the bare "su" command isn't resolvable
    // via this app process's PATH (some root managers don't put it on PATH for apps).
    private static final String[] SU_PATHS = {
        "su",
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/vendor/bin/su",
        "/data/adb/ksu/bin/su",
        "/debug_ramdisk/su"
    };

    private static final String GITHUB_REPO = "RandomShitTest/DeRootify";
    // Bump these when cutting a build from a different branch/release, so screenshots
    // self-identify and the update check only compares against that same branch's releases.
    private static final String BUILD_BRANCH = "combined/raspsu-and-picker";
    private static final String BUILD_TAG = "v1.0.3-beta1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rootStatus = (TextView) findViewById(R.id.rootStatus);
        statusLine = (TextView) findViewById(R.id.statusLine);
        log = (TextView) findViewById(R.id.log);
        footer = (TextView) findViewById(R.id.footer);
        progress = (ProgressBar) findViewById(R.id.progress);
        btnClean = (Button) findViewById(R.id.btnClean);
        btnRecheck = (Button) findViewById(R.id.btnRecheck);
        btnOpenManager = (Button) findViewById(R.id.btnOpenManager);
        btnOpenTiramisu = (Button) findViewById(R.id.btnOpenTiramisu);
        btnRemoveSelf = (Button) findViewById(R.id.btnRemoveSelf);
        btnTryWithoutRoot = (Button) findViewById(R.id.btnTryWithoutRoot);
        btnQuest2 = (Button) findViewById(R.id.btnQuest2);
        btnQuest3 = (Button) findViewById(R.id.btnQuest3);
        btnQuest3s = (Button) findViewById(R.id.btnQuest3s);
        setupGroup = (LinearLayout) findViewById(R.id.setupGroup);
        progressGroup = (LinearLayout) findViewById(R.id.progressGroup);
        headsetGroup = (LinearLayout) findViewById(R.id.headsetGroup);
        toolGroup = (LinearLayout) findViewById(R.id.toolGroup);
        toggleDetails = (TextView) findViewById(R.id.toggleDetails);
        updateBanner = (TextView) findViewById(R.id.updateBanner);
        buildInfo = (TextView) findViewById(R.id.buildInfo);
        buildInfo.setText(BUILD_BRANCH + "  \u00b7  " + BUILD_TAG);
        selectionSummary = (TextView) findViewById(R.id.selectionSummary);
        selectionSummary.setOnClickListener(v -> {
            if (!running) showToolPicker();
        });

        btnClean.setOnClickListener(v -> ensurePermissionThenClean());
        btnRecheck.setOnClickListener(v -> checkRoot());
        btnRemoveSelf.setOnClickListener(v -> new Thread(() -> {
            deleteDownloadedApk();
            tryRunAsRoot("pm uninstall " + getPackageName());
        }).start());
        btnTryWithoutRoot.setOnClickListener(v -> {
            forcedNoRoot = true;
            ensurePermissionThenClean();
        });
        btnQuest2.setOnClickListener(v -> onHeadsetSelected("Quest 2"));
        btnQuest3.setOnClickListener(v -> onHeadsetSelected("Quest 3"));
        btnQuest3s.setOnClickListener(v -> onHeadsetSelected("Quest 3S"));
        findViewById(R.id.accentBar).setOnClickListener(v -> {
            accentTapCount++;
            if (accentTapCount >= 7) {
                accentTapCount = 0;
                Toast.makeText(this, "DeRootify - by RandomShitTest", Toast.LENGTH_LONG).show();
            }
        });
        toggleDetails.setOnClickListener(v -> {
            detailsShown = !detailsShown;
            log.setVisibility(detailsShown ? View.VISIBLE : View.GONE);
            toggleDetails.setText(detailsShown ? "HIDE DETAILS \u25B4" : "SHOW DETAILS \u25BE");
        });

        startOnboarding();
    }

    /** Tries to auto-detect the headset model; falls back to asking the user. */
    private String detectHeadset() {
        String device = Build.DEVICE;
        if (device == null) return null;
        switch (device.toLowerCase()) {
            case "hollywood": return "Quest 2";
            case "eureka": return "Quest 3";
            case "panther": return "Quest 3S";
            case "seacliff": return "Quest Pro";
            default: return null;
        }
    }

    private void startOnboarding() {
        String detected = detectHeadset();
        headsetGroup.setVisibility(View.VISIBLE);
        if (detected != null) {
            rootStatus.setText("Looks like " + detected + "  \u2014  tap to confirm, or pick the right one");
            highlightDetectedHeadset(detected);
        } else {
            rootStatus.setText("Couldn't detect your headset  \u2014  select your model to continue");
        }
    }

    /** Outlines whichever headset button matches the auto-detected guess, if any. */
    private void highlightDetectedHeadset(String label) {
        Button match;
        switch (label) {
            case "Quest 2": match = btnQuest2; break;
            case "Quest 3": match = btnQuest3; break;
            case "Quest 3S": match = btnQuest3s; break;
            default: match = null;
        }
        if (match != null) {
            match.setBackgroundTintList(null);
            match.setBackgroundResource(R.drawable.btn_detected_outline);
            match.setTextColor(0xFFD9720A);
        }
    }

    private void onHeadsetSelected(String label) {
        selectedHeadset = label;
        headsetGroup.setVisibility(View.GONE);
        showToolPicker();
    }

    private void showToolPicker() {
        if (toolGroup.getChildCount() == 0) buildToolButtons();
        rootStatus.setText("Which root tool are you using?");
        toolGroup.setVisibility(View.VISIBLE);
    }

    /** Builds one button per known root tool so adding more later is just a data change. */
    private void buildToolButtons() {
        toolGroup.removeAllViews();
        int dp48 = dpToPx(48);
        int dp4 = dpToPx(4);
        for (int i = 0; i < EXPLOIT_LABELS.length; i++) {
            final String label = EXPLOIT_LABELS[i];
            Button b = new Button(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp48, 1f);
            if (i > 0) lp.setMarginStart(dp4);
            if (i < EXPLOIT_LABELS.length - 1) lp.setMarginEnd(dp4);
            b.setLayoutParams(lp);
            b.setBackgroundResource(R.drawable.btn_secondary);
            b.setTextColor(0xFFD9720A);
            b.setTextSize(13);
            b.setAllCaps(true);
            b.setText(label);
            b.setOnClickListener(v -> onToolSelected(label));
            toolGroup.addView(b);
        }
    }

    private void onToolSelected(String label) {
        selectedTool = label;
        toolGroup.setVisibility(View.GONE);
        selectionSummary.setText((selectedHeadset != null ? selectedHeadset + "  \u00b7  " : "")
                + selectedTool + "   (change tool)");
        selectionSummary.setVisibility(View.VISIBLE);
        setUpExploitShortcut();
        checkRoot();
        if (!updateCheckedOnce) {
            updateCheckedOnce = true;
            checkForUpdate();
        }
        if ("RASPSU".equals(label)) {
            checkSukiSuInstalled();
        }
    }

    /** RASPSU is supposed to install SukiSU Nova as its manager - sanity-check that it did. */
    private void checkSukiSuInstalled() {
        try {
            getPackageManager().getApplicationInfo("com.sukisu.nova", 0);
        } catch (PackageManager.NameNotFoundException e) {
            Toast.makeText(this,
                    "SukiSU Nova not found yet - give RASPSU a moment to finish installing it, then recheck root",
                    Toast.LENGTH_LONG).show();
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    /**
     * Looks up GitHub releases and shows a banner if a newer one exists for this exact build's
     * branch. A "main" build only ever compares against the latest stable release; a branch
     * build (beta/test) only compares against releases tagged against that same branch, so
     * beta testers aren't told to "update" to a differently-scoped stable release or vice versa.
     */
    private void checkForUpdate() {
        new Thread(() -> {
            try {
                String json = "main".equals(BUILD_BRANCH)
                        ? httpGet("https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest")
                        : null;
                String latestTag;
                String releaseUrl;
                if (json != null) {
                    JSONObject obj = new JSONObject(json);
                    latestTag = obj.optString("tag_name", "");
                    releaseUrl = obj.optString("html_url", "https://github.com/" + GITHUB_REPO + "/releases/latest");
                } else if (!"main".equals(BUILD_BRANCH)) {
                    String listJson = httpGet("https://api.github.com/repos/" + GITHUB_REPO + "/releases");
                    JSONArray releases = new JSONArray(listJson);
                    latestTag = "";
                    releaseUrl = "";
                    for (int i = 0; i < releases.length(); i++) {
                        JSONObject r = releases.getJSONObject(i);
                        if (BUILD_BRANCH.equals(r.optString("target_commitish", ""))) {
                            latestTag = r.optString("tag_name", "");
                            releaseUrl = r.optString("html_url", "");
                            break; // releases are returned newest-first
                        }
                    }
                } else {
                    return;
                }

                final String finalUrl = releaseUrl;
                final String finalTag = latestTag;
                if (!latestTag.isEmpty() && !latestTag.equals(BUILD_TAG)) {
                    mainHandler.post(() -> {
                        updateBanner.setText("Update available: " + finalTag + " (you have " + BUILD_TAG + ") - tap to download");
                        updateBanner.setVisibility(View.VISIBLE);
                        updateBanner.setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))));
                    });
                }
            } catch (Exception e) {
                // No internet, rate-limited, or malformed response - fail silently, no banner.
            }
        }).start();
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestProperty("User-Agent", "DeRootify-App");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        if (conn.getResponseCode() != 200) return null;
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        conn.disconnect();
        return sb.toString();
    }

    /** Shows a shortcut to launch whichever known exploit app (Tiramisu, RASPSU, ...) is installed. */
    private void setUpExploitShortcut() {
        for (int i = 0; i < EXPLOIT_PKGS.length; i++) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(EXPLOIT_PKGS[i]);
            if (launch != null) {
                btnOpenTiramisu.setText(EXPLOIT_LABELS[i].toUpperCase());
                btnOpenTiramisu.setVisibility(android.view.View.VISIBLE);
                btnOpenTiramisu.setOnClickListener(v -> startActivity(launch));
                return;
            }
        }
        btnOpenTiramisu.setVisibility(android.view.View.GONE);
    }

    private void checkRoot() {
        if (running) return;
        rootStatus.setText("Checking root status...");
        btnOpenManager.setVisibility(android.view.View.GONE);
        btnTryWithoutRoot.setVisibility(android.view.View.GONE);
        new Thread(() -> {
            boolean rooted = tryRunAsRoot("id");
            // If not rooted yet, see whether a root manager is installed but just hasn't
            // granted this app superuser access - if so, offer a direct shortcut to it.
            String managerPkg = null;
            String managerLabel = null;
            if (!rooted) {
                PackageManager pm = getPackageManager();
                for (String pkg : ROOT_MANAGER_APPS) {
                    try {
                        ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                        managerPkg = pkg;
                        managerLabel = pm.getApplicationLabel(info).toString();
                        break;
                    } catch (PackageManager.NameNotFoundException e) {
                        // not installed, keep looking
                    }
                }
            }
            final String foundPkg = managerPkg;
            final String foundLabel = managerLabel;
            mainHandler.post(() -> {
                isRooted = rooted;
                if (isRooted) {
                    rootStatus.setText("ROOTED  \u2014  ready to deroot");
                    rootStatus.setBackgroundColor(0xFF1F3D24);
                    rootStatus.setTextColor(0xFF66BB6A);
                    btnClean.setEnabled(true);
                    btnOpenManager.setVisibility(android.view.View.GONE);
                    setupGroup.setVisibility(View.GONE);
                } else if (foundPkg != null) {
                    rootStatus.setText(foundLabel + " found, but hasn't granted access yet");
                    rootStatus.setBackgroundColor(0xFF3D211F);
                    rootStatus.setTextColor(0xFFE57373);
                    btnClean.setEnabled(false);
                    setupGroup.setVisibility(View.VISIBLE);
                    btnOpenManager.setText(foundLabel.toUpperCase());
                    btnOpenManager.setVisibility(android.view.View.VISIBLE);
                    btnOpenManager.setOnClickListener(v -> {
                        Intent launch = getPackageManager().getLaunchIntentForPackage(foundPkg);
                        if (launch != null) startActivity(launch);
                    });
                    btnTryWithoutRoot.setVisibility(android.view.View.VISIBLE);
                } else {
                    rootStatus.setText("NOT ROOTED  \u2014  root with Tiramisu or RASPSU first, then recheck");
                    rootStatus.setBackgroundColor(0xFF3D211F);
                    rootStatus.setTextColor(0xFFE57373);
                    btnClean.setEnabled(false);
                    setupGroup.setVisibility(View.VISIBLE);
                }
            });
        }).start();
    }

    private void ensurePermissionThenClean() {
        if (!isRooted && !forcedNoRoot) return;
        boolean haveWrite = checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
        boolean haveRead = checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
        if (haveWrite && haveRead) {
            runCleanup();
        } else {
            requestPermissions(new String[]{
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    android.Manifest.permission.READ_EXTERNAL_STORAGE
            }, REQ_STORAGE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_STORAGE) {
            runCleanup();
        }
    }

    private void setStatus(String text) {
        mainHandler.post(() -> statusLine.setText(text));
    }

    private void logLine(String s) {
        mainHandler.post(() -> {
            logBuf.append(s).append("\n");
            log.setText(logBuf.toString().trim());
        });
    }

    private void updateProgress(int pct) {
        mainHandler.post(() -> progress.setProgress(pct));
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    private void runCleanup() {
        if (running) return;
        running = true;
        logBuf = new StringBuilder();
        mainHandler.post(() -> {
            btnClean.setEnabled(false);
            btnRecheck.setEnabled(false);
            btnRemoveSelf.setVisibility(View.GONE);
            progressGroup.setVisibility(View.VISIBLE);
            footer.setText("");
            log.setText("");
        });

        new Thread(() -> {
            updateProgress(5);
            setStatus("Starting...");
            if (selectedHeadset != null || selectedTool != null) {
                logLine("Target: " + (selectedHeadset != null ? selectedHeadset : "unknown headset")
                        + " + " + (selectedTool != null ? selectedTool : "unknown tool"));
            }
            if (forcedNoRoot) {
                logLine("Running without confirmed root access, at your request");
            }
            sleep(STEP_DELAY_MS);

            // Step 1: /data/local/tmp leftovers
            setStatus("Scanning exploit leftovers...");
            updateProgress(15);
            sleep(STEP_DELAY_MS);
            if (forcedNoRoot) {
                logLine("Skipped exploit-leftover cleanup - no root access");
            } else {
                // Some tools (Singularity) bind-mount files over system paths - deleting the
                // source alone doesn't undo an active mount, so unmount those first.
                tryRunAsRoot("umount -l /product/overlay; umount -l /system_ext/etc/bootanim/meta-horizonos.glb");
                boolean suOk = tryRunAsRoot("rm -rf " + String.join(" ", TMP_LEFTOVERS));
                sleep(400);
                if (suOk) {
                    logLine("Exploit leftovers removed (" + TMP_LEFTOVERS.length + " known paths)");
                } else {
                    logLine("Root access lost mid-run - exploit-leftover cleanup skipped");
                }
            }
            updateProgress(40);
            setStatus("Exploit leftovers handled");
            sleep(STEP_DELAY_MS);

            // Step 2: root manager apps, silently uninstalled via su
            setStatus("Scanning installed packages...");
            updateProgress(50);
            sleep(STEP_DELAY_MS);

            if (forcedNoRoot) {
                logLine("Skipped root-manager app removal - no root access");
            } else {
                ArrayList<Integer> userIds = listUserIds();
                ArrayList<String> removed = new ArrayList<>();
                for (String pkg : KNOWN_ROOT_PKGS) {
                    boolean foundAny = false;
                    for (int uid : userIds) {
                        if (packageExistsForUser(pkg, uid)) {
                            foundAny = true;
                            setStatus("Removing " + pkg + "...");
                            tryRunAsRoot("pm uninstall --user " + uid + " " + pkg);
                            sleep(350);
                        }
                    }
                    if (foundAny) removed.add(pkg);
                }
                sleep(300);
                if (!removed.isEmpty()) {
                    logLine("Root-manager apps removed: " + String.join(", ", removed));
                } else {
                    logLine("No root-manager apps found installed");
                }
            }
            updateProgress(75);
            setStatus("Root-manager apps handled");
            sleep(STEP_DELAY_MS);

            // Step 3: Downloads folder leftovers
            setStatus("Scanning Downloads folder...");
            updateProgress(85);
            sleep(STEP_DELAY_MS);
            boolean haveWrite = checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
            if (!haveWrite) {
                logLine("Storage permission not granted - Downloads cleanup skipped");
            } else {
                File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                String[] knownNames = { "tiramisu.apk", "gilla_content_hook_embedded.js", "gilla_content_hook_embedded.txt", "test.txt" };
                ArrayList<String> deleted = new ArrayList<>();
                for (String name : knownNames) {
                    File f = new File(downloads, name);
                    if (f.exists() && f.delete()) deleted.add(name);
                }
                sleep(300);
                if (!deleted.isEmpty()) {
                    logLine("Downloads cleaned: " + String.join(", ", deleted));
                } else {
                    logLine("Downloads folder was already clean");
                }
            }
            updateProgress(100);
            setStatus("Done");
            sleep(300);

            mainHandler.post(() -> {
                footer.setText("Launching Gilla should work, but you may have to reboot your headset.");
                btnRecheck.setEnabled(true);
                btnRemoveSelf.setVisibility(android.view.View.VISIBLE);
                running = false;
                forcedNoRoot = false;
                checkRoot();
            });
        }).start();
    }

    private ArrayList<Integer> listUserIds() {
        ArrayList<Integer> ids = new ArrayList<>();
        String out = runAsRootCaptureOutput("pm list users");
        if (out != null) {
            Matcher m = Pattern.compile("UserInfo\\{(\\d+):").matcher(out);
            while (m.find()) {
                ids.add(Integer.parseInt(m.group(1)));
            }
        }
        if (ids.isEmpty()) ids.add(0);
        return ids;
    }

    private boolean packageExistsForUser(String pkg, int userId) {
        String out = runAsRootCaptureOutput("pm list packages --user " + userId + " " + pkg);
        return out != null && out.contains(pkg);
    }

    /** Deletes any downloaded DeRootify APK from Downloads before self-uninstalling, since the
     *  installed filename varies by version/source (DeRootify.apk, DeRootify-v1.0.2.apk, etc). */
    private void deleteDownloadedApk() {
        try {
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File[] files = downloads.listFiles();
            if (files == null) return;
            for (File f : files) {
                String name = f.getName().toLowerCase();
                if (name.endsWith(".apk") && name.contains("derootify")) {
                    f.delete();
                }
            }
        } catch (Exception e) {
            // Best effort - the app uninstalls itself regardless of this outcome.
        }
    }

    private boolean tryRunAsRoot(String cmd) {
        for (String suPath : SU_PATHS) {
            try {
                Process p = Runtime.getRuntime().exec(new String[]{suPath, "-c", cmd});
                int code = p.waitFor();
                if (code == 0) return true;
            } catch (Exception e) {
                // this su path didn't resolve - try the next one
            }
        }
        return false;
    }

    private String runAsRootCaptureOutput(String cmd) {
        for (String suPath : SU_PATHS) {
            try {
                Process p = Runtime.getRuntime().exec(new String[]{suPath, "-c", cmd});
                BufferedReader out = new BufferedReader(new InputStreamReader(p.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String l;
                while ((l = out.readLine()) != null) sb.append(l).append("\n");
                int code = p.waitFor();
                if (code == 0) return sb.toString();
            } catch (Exception e) {
                // this su path didn't resolve - try the next one
            }
        }
        return null;
    }
}
