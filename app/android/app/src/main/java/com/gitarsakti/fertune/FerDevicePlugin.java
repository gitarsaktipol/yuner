package com.gitarsakti.fertune;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.content.ContentValues;
import android.os.Environment;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.UpdateAvailability;
import org.json.JSONException;

/**
 * Fitur HP yang di WebView tidak ada / kurang andal: getar, layar tetap menyala,
 * kunci layar miring (Latihan & Arcade), status izin mikrofon, membuka setelan aplikasi.
 */
@CapacitorPlugin(name = "FerDevice")
public class FerDevicePlugin extends Plugin {

    @PluginMethod
    public void info(PluginCall call) {
        JSObject r = new JSObject();
        try {
            PackageInfo pi = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0);
            r.put("version", pi.versionName);
            r.put("build", Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode);
        } catch (Exception ignored) {}
        r.put("package", getContext().getPackageName());
        r.put("midi", getContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_MIDI));
        call.resolve(r);
    }

    /** Update wajib: tanya Google Play apakah ada versi baru untuk pengguna ini → {available, code}. */
    @PluginMethod
    public void updateInfo(PluginCall call) {
        try {
            AppUpdateManagerFactory.create(getContext()).getAppUpdateInfo()
                .addOnSuccessListener(i -> {
                    int a = i.updateAvailability();
                    JSObject r = new JSObject();
                    r.put("available", a == UpdateAvailability.UPDATE_AVAILABLE || a == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS);
                    r.put("code", i.availableVersionCode());
                    call.resolve(r);
                })
                .addOnFailureListener(e -> call.reject("Play: " + e.getMessage()));
        } catch (Exception e) {
            call.reject("Play: " + e.getMessage());
        }
    }

    /** Membuka halaman FerTune di aplikasi Play Store. */
    @PluginMethod
    public void openStore(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.gitarsakti.fertune"));
        i.setPackage("com.android.vending");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("Play Store tidak ada");
        }
    }

    /** Tutup keyboard layar. Dipanggil halaman sesudah selesai menulis nama karakter Arcade. */
    @PluginMethod
    public void hideKeyboard(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            View v = getBridge().getWebView();
            InputMethodManager im = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null && v != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
            call.resolve();
        });
    }

    @PluginMethod
    public void vibrate(PluginCall call) {
        JSArray arr = call.getArray("pattern");
        long[] pat;
        try {
            if (arr == null || arr.length() == 0) {
                pat = new long[] { 0, 0 };
            } else {
                // Pola Web (getar, diam, getar, …) → pola Android (diam dulu, lalu getar, diam, …)
                pat = new long[arr.length() + 1];
                pat[0] = 0;
                for (int i = 0; i < arr.length(); i++) pat[i + 1] = Math.max(0, Math.min(10000, arr.getLong(i)));
            }
        } catch (JSONException e) {
            call.reject("bad pattern");
            return;
        }
        Vibrator v;
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) getContext().getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            v = vm != null ? vm.getDefaultVibrator() : null;
        } else {
            v = (Vibrator) getContext().getSystemService(Context.VIBRATOR_SERVICE);
        }
        if (v == null || !v.hasVibrator()) {
            call.resolve();
            return;
        }
        long total = 0;
        for (int i = 1; i < pat.length; i++) total += pat[i];
        if (total == 0) {
            v.cancel();
        } else {
            v.vibrate(VibrationEffect.createWaveform(pat, -1));
        }
        call.resolve();
    }

    @PluginMethod
    public void keepAwake(PluginCall call) {
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", true));
        final Activity a = getActivity();
        a.runOnUiThread(() -> {
            if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
        call.resolve();
    }

    @PluginMethod
    public void orientation(PluginCall call) {
        String mode = call.getString("mode", "any");
        final int o;
        switch (mode == null ? "any" : mode) {
            case "landscape":
                o = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
                break;
            case "portrait":
                o = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT;
                break;
            default:
                o = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
        }
        final Activity a = getActivity();
        a.runOnUiThread(() -> a.setRequestedOrientation(o));
        call.resolve();
    }

    /** granted | prompt | denied (denied = pernah ditolak dengan "Jangan tanya lagi") */
    @PluginMethod
    public void micState(PluginCall call) {
        JSObject r = new JSObject();
        if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            r.put("state", "granted");
        } else {
            boolean asked = getContext().getSharedPreferences("fer", Context.MODE_PRIVATE).getBoolean("micAsked", false);
            boolean rationale = getActivity().shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO);
            r.put("state", asked && !rationale ? "denied" : "prompt");
        }
        call.resolve(r);
    }

    @PluginMethod
    public void micAsked(PluginCall call) {
        getContext().getSharedPreferences("fer", Context.MODE_PRIVATE).edit().putBoolean("micAsked", true).apply();
        call.resolve();
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getContext().getPackageName(), null));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        getContext().startActivity(i);
        call.resolve();
    }

    /**
     * Menyimpan file hasil ekspor (PDF, gambar, MIDI). Di WebView tautan unduhan blob: tidak jalan, jadi native.js
     * mengirim isinya ke sini. Android 10+: langsung ke folder Download/FerTune. Android 8–9: lembar Bagikan.
     */
    @PluginMethod
    public void saveFile(PluginCall call) {
        String name = call.getString("name", "fertune");
        String mime = call.getString("mime", "application/octet-stream");
        String data = call.getString("data", "");
        name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
        byte[] bytes;
        try {
            bytes = Base64.decode(data, Base64.DEFAULT);
        } catch (Exception e) {
            call.reject("data");
            return;
        }
        try {
            JSObject r = new JSObject();
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FerTune");
                Uri uri = getContext().getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) throw new Exception("insert");
                try (OutputStream os = getContext().getContentResolver().openOutputStream(uri)) {
                    if (os == null) throw new Exception("open");
                    os.write(bytes);
                }
                r.put("where", "Download/FerTune");
            } else {
                File dir = new File(getContext().getCacheDir(), "ekspor");
                dir.mkdirs();
                File f = new File(dir, name);
                try (FileOutputStream fo = new FileOutputStream(f)) {
                    fo.write(bytes);
                }
                Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType(mime);
                send.putExtra(Intent.EXTRA_STREAM, uri);
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Intent ch = Intent.createChooser(send, name);
                ch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(ch);
                r.put("where", "share");
            }
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Gagal menyimpan file: " + e.getMessage());
        }
    }
}
