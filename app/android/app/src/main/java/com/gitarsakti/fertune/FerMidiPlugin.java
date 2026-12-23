package com.gitarsakti.fertune;

import android.content.Context;
import android.content.pm.PackageManager;
import android.media.midi.MidiDevice;
import android.media.midi.MidiDeviceInfo;
import android.media.midi.MidiManager;
import android.media.midi.MidiOutputPort;
import android.media.midi.MidiReceiver;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keyboard MIDI lewat kabel USB (OTG) / Bluetooth memakai MIDI bawaan Android (android.media.midi).
 * WebView Android tidak punya Web MIDI, jadi native.js membuat navigator.requestMIDIAccess tiruan
 * yang memakai plug-in ini. Pesan MIDI dikirim ke halaman lewat event "midi" {id, d:[byte...]}.
 */
@CapacitorPlugin(name = "FerMidi")
public class FerMidiPlugin extends Plugin {

    private MidiManager mm;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<Integer, Open> open = new HashMap<>();
    private final Set<Integer> opening = new HashSet<>();   // sedang dibuka (jangan dibuka dua kali)
    private boolean started = false;

    private static class Open {
        MidiDeviceInfo info;
        MidiDevice device;
        List<MidiOutputPort> ports = new ArrayList<>();
    }

    private final MidiManager.DeviceCallback cb = new MidiManager.DeviceCallback() {
        @Override
        public void onDeviceAdded(MidiDeviceInfo info) {
            openDevice(info);
        }

        @Override
        public void onDeviceRemoved(MidiDeviceInfo info) {
            closeDevice(info.getId());
            sendDevices();
        }
    };

    private boolean supported() {
        return getContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_MIDI);
    }

    @PluginMethod
    public void start(PluginCall call) {
        if (!supported()) {
            call.reject("unsupported", "NotSupportedError");
            return;
        }
        if (mm == null) mm = (MidiManager) getContext().getSystemService(Context.MIDI_SERVICE);
        if (mm == null) {
            call.reject("unsupported", "NotSupportedError");
            return;
        }
        if (!started) {
            started = true;
            mm.registerDeviceCallback(cb, main);
        }
        // Dipanggil lagi saat "Cari ulang" / aplikasi kembali dibuka: keyboard yang tadi gagal dibuka dicoba lagi
        for (MidiDeviceInfo info : mm.getDevices()) openDevice(info);
        JSObject r = new JSObject();
        r.put("devices", devicesJson());
        call.resolve(r);
    }

    @PluginMethod
    public void list(PluginCall call) {
        JSObject r = new JSObject();
        r.put("devices", devicesJson());
        call.resolve(r);
    }

    private static String nameOf(MidiDeviceInfo info) {
        Bundle p = info.getProperties();
        String n = p.getString(MidiDeviceInfo.PROPERTY_PRODUCT);
        if (n == null || n.isEmpty()) n = p.getString(MidiDeviceInfo.PROPERTY_NAME);
        if (n == null || n.isEmpty()) n = "Perangkat MIDI";
        return n;
    }

    private JSArray devicesJson() {
        JSArray a = new JSArray();
        synchronized (open) {
            for (Open o : open.values()) {
                JSObject d = new JSObject();
                d.put("id", String.valueOf(o.info.getId()));
                d.put("name", nameOf(o.info));
                Bundle p = o.info.getProperties();
                String man = p.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER);
                d.put("manufacturer", man == null ? "" : man);
                a.put(d);
            }
        }
        return a;
    }

    private void sendDevices() {
        JSObject r = new JSObject();
        r.put("devices", devicesJson());
        notifyListeners("devices", r);
    }

    private void openDevice(final MidiDeviceInfo info) {
        openDevice(info, 3);
    }

    /** Android kadang belum siap tepat sesudah kabel dicolok (device/port null): dicoba lagi beberapa kali. */
    private void retry(final MidiDeviceInfo info, final int left) {
        if (left <= 0) return;
        main.postDelayed(() -> {
            for (MidiDeviceInfo d : mm.getDevices()) if (d.getId() == info.getId()) openDevice(d, left - 1);
        }, 700);
    }

    private void openDevice(final MidiDeviceInfo info, final int left) {
        // "Output port" perangkat = data DARI keyboard KE aplikasi
        if (info.getOutputPortCount() < 1) return;
        synchronized (open) {
            if (open.containsKey(info.getId()) || !opening.add(info.getId())) return;
        }
        mm.openDevice(info, device -> {
            synchronized (open) {
                opening.remove(info.getId());
            }
            if (device == null) {
                retry(info, left);
                return;
            }
            Open o = new Open();
            o.info = info;
            o.device = device;
            final String id = String.valueOf(info.getId());
            for (int i = 0; i < info.getOutputPortCount(); i++) {
                MidiOutputPort port = device.openOutputPort(i);
                if (port == null) continue;
                port.connect(new MidiReceiver() {
                    private final int[] run = new int[1];   // "running status" per port

                    @Override
                    public void onSend(byte[] msg, int offset, int count, long timestamp) {
                        deliver(id, run, msg, offset, count);
                    }
                });
                o.ports.add(port);
            }
            if (o.ports.isEmpty()) {
                try { device.close(); } catch (IOException ignored) {}
                retry(info, left);
                return;
            }
            synchronized (open) {
                open.put(info.getId(), o);
            }
            sendDevices();
        }, main);
    }

    /** Satu paket USB bisa berisi beberapa pesan MIDI (juga "running status"): dipecah per pesan. */
    private void deliver(String id, int[] run, byte[] msg, int offset, int count) {
        int running = run[0];
        int i = offset, end = offset + count;
        while (i < end) {
            int b = msg[i] & 0xFF;
            int status;
            if (b >= 0x80) {
                status = b;
                i++;
            } else {
                status = running;
                if (status == 0) { i++; continue; }
            }
            if (status >= 0xF8) { // pesan waktu nyata (clock, active sensing): diabaikan
                continue;
            }
            if (status == 0xF0) { // sysex: lewati sampai F7
                while (i < end && (msg[i] & 0xFF) != 0xF7) i++;
                i++;
                running = 0;
                continue;
            }
            int len = dataLen(status);
            if (status < 0xF0) running = status; else running = 0;
            if (i + len > end) break;
            JSArray d = new JSArray();
            d.put(status);
            for (int k = 0; k < len; k++) d.put(msg[i + k] & 0x7F);
            i += len;
            JSObject ev = new JSObject();
            ev.put("id", id);
            ev.put("d", d);
            notifyListeners("midi", ev);
        }
        run[0] = running;
    }

    private static int dataLen(int status) {
        int hi = status & 0xF0;
        if (hi == 0xC0 || hi == 0xD0) return 1;
        if (hi >= 0x80 && hi <= 0xE0) return 2;
        if (status == 0xF1 || status == 0xF3) return 1;
        if (status == 0xF2) return 2;
        return 0;
    }

    private void closeDevice(int id) {
        Open o;
        synchronized (open) {
            o = open.remove(id);
        }
        if (o == null) return;
        for (MidiOutputPort p : o.ports) {
            try { p.close(); } catch (IOException ignored) {}
        }
        try { o.device.close(); } catch (IOException ignored) {}
    }

    @Override
    protected void handleOnDestroy() {
        if (mm != null && started) mm.unregisterDeviceCallback(cb);
        List<Integer> ids;
        synchronized (open) {
            ids = new ArrayList<>(open.keySet());
        }
        for (Integer id : ids) closeDevice(id);
    }
}
