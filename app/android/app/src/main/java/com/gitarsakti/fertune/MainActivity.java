package com.gitarsakti.fertune;

import android.os.Bundle;
import android.webkit.WebView;
import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Plug-in buatan sendiri (lihat file Fer*.java di folder ini)
        registerPlugin(FerMidiPlugin.class);
        registerPlugin(FerDevicePlugin.class);
        registerPlugin(FerBillingPlugin.class);
        registerPlugin(FerGooglePlugin.class);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // Tombol Kembali Android = mundur satu langkah di riwayat halaman (sistem navigasi FerTune memakai
        // history.pushState). Kalau sudah di layar pertama, aplikasi ditutup seperti biasa.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                WebView wv = getBridge() != null ? getBridge().getWebView() : null;
                if (wv != null && wv.canGoBack()) {
                    wv.goBack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });
    }
}
