package com.gitarsakti.fertune;

import android.os.CancellationSignal;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

/**
 * Masuk dengan Google secara native (Credential Manager). Di dalam WebView, Google melarang halaman login
 * Google & tombol Google Identity Services, jadi tombolnya memanggil plug-in ini. Hasilnya ID token Google
 * yang ditukar jadi sesi Supabase (signInWithIdToken) oleh halaman, sama seperti versi web.
 * clientId = Client ID WEB (yang juga dipakai Supabase), bukan client Android.
 */
@CapacitorPlugin(name = "FerGoogle")
public class FerGooglePlugin extends Plugin {

    @PluginMethod
    public void signIn(final PluginCall call) {
        String clientId = call.getString("clientId");
        String nonce = call.getString("nonce");
        if (clientId == null || clientId.isEmpty()) {
            call.reject("clientId kosong", "bad");
            return;
        }
        GetSignInWithGoogleOption.Builder ob = new GetSignInWithGoogleOption.Builder(clientId);
        if (nonce != null && !nonce.isEmpty()) ob.setNonce(nonce);
        GetCredentialRequest req = new GetCredentialRequest.Builder().addCredentialOption(ob.build()).build();
        CredentialManager cm = CredentialManager.create(getContext());
        cm.getCredentialAsync(
            getActivity(),
            req,
            new CancellationSignal(),
            ContextCompat.getMainExecutor(getContext()),
            new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                @Override
                public void onResult(GetCredentialResponse res) {
                    Credential c = res.getCredential();
                    if (c instanceof CustomCredential && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())) {
                        try {
                            GoogleIdTokenCredential g = GoogleIdTokenCredential.createFrom(c.getData());
                            JSObject r = new JSObject();
                            r.put("idToken", g.getIdToken());
                            r.put("email", g.getId());
                            r.put("name", g.getDisplayName());
                            call.resolve(r);
                        } catch (Exception e) {
                            call.reject("Token Google tidak terbaca", "bad", e);
                        }
                    } else {
                        call.reject("Jenis akun tidak dikenal", "bad");
                    }
                }

                @Override
                public void onError(GetCredentialException e) {
                    if (e instanceof GetCredentialCancellationException) call.reject("Dibatalkan", "cancel");
                    else if (e instanceof NoCredentialException) call.reject("Tidak ada akun Google di HP ini", "noaccount");
                    else call.reject(e.getMessage() == null ? "Gagal masuk dengan Google" : e.getMessage(), "error");
                }
            }
        );
    }
}
