package com.gitarsakti.fertune;

import android.os.Handler;
import android.os.Looper;
import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Langganan Google Play (Play Billing Library). Dulu (aplikasi TWA) memakai Digital Goods API + PaymentRequest
 * dari Chrome; di WebView itu tidak ada, jadi native.js membuat tiruan kedua API itu yang memanggil plug-in ini.
 * Kode langganan di index.html tidak perlu diubah.
 */
@CapacitorPlugin(name = "FerBilling")
public class FerBillingPlugin extends Plugin implements PurchasesUpdatedListener {

    private BillingClient client;
    private final List<Runnable> waiting = new ArrayList<>();
    private boolean connecting = false;
    private final Map<String, ProductDetails> details = new HashMap<>();
    private PluginCall buyCall;
    private final Handler main = new Handler(Looper.getMainLooper());
    /** Server (fertune-play-verify) biasanya meng-acknowledge dalam hitungan detik. Bila belum juga setelah sekian lama,
     *  aplikasi meng-acknowledge sendiri supaya Google tidak membatalkan & mengembalikan dana otomatis (3 hari). */
    private static final long ACK_AFTER_MS = 5 * 60 * 1000;

    private interface Err { void fail(String msg); }

    private void ready(final Runnable ok, final Err err) {
        if (client == null) {
            client = BillingClient.newBuilder(getContext())
                .setListener(this)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .build();
        }
        if (client.isReady()) {
            ok.run();
            return;
        }
        synchronized (waiting) {
            waiting.add(() -> {
                if (client.isReady()) ok.run(); else err.fail("Google Play tidak tersambung");
            });
            if (connecting) return;
            connecting = true;
        }
        client.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult r) { flush(); }

            @Override
            public void onBillingServiceDisconnected() { flush(); }
        });
    }

    private void flush() {
        List<Runnable> w;
        synchronized (waiting) {
            connecting = false;
            w = new ArrayList<>(waiting);
            waiting.clear();
        }
        for (Runnable r : w) main.post(r);
    }

    /** Sama dengan ItemDetails Digital Goods API: itemId, title, price{currency,value}, subscriptionPeriod, freeTrialPeriod */
    @PluginMethod
    public void getDetails(final PluginCall call) {
        final JSArray ids = call.getArray("ids");
        ready(() -> {
            List<QueryProductDetailsParams.Product> ps = new ArrayList<>();
            try {
                for (int i = 0; i < ids.length(); i++) {
                    ps.add(QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(ids.getString(i))
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build());
                }
            } catch (Exception e) {
                call.reject("ids");
                return;
            }
            if (ps.isEmpty()) {
                JSObject r = new JSObject();
                r.put("items", new JSArray());
                call.resolve(r);
                return;
            }
            client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(ps).build(), (br, res) -> {
                if (br.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                    call.reject("Google Play: " + br.getDebugMessage(), String.valueOf(br.getResponseCode()));
                    return;
                }
                JSArray items = new JSArray();
                for (ProductDetails pd : res.getProductDetailsList()) {
                    details.put(pd.getProductId(), pd);
                    ProductDetails.SubscriptionOfferDetails off = pickOffer(pd);
                    if (off == null) continue;
                    List<ProductDetails.PricingPhase> phases = off.getPricingPhases().getPricingPhaseList();
                    ProductDetails.PricingPhase base = phases.get(phases.size() - 1);
                    String trial = "";
                    for (ProductDetails.PricingPhase ph : phases) {
                        if (ph.getPriceAmountMicros() == 0) { trial = ph.getBillingPeriod(); break; }
                    }
                    JSObject it = new JSObject();
                    it.put("itemId", pd.getProductId());
                    it.put("title", pd.getName());
                    JSObject price = new JSObject();
                    price.put("currency", base.getPriceCurrencyCode());
                    price.put("value", String.valueOf(base.getPriceAmountMicros() / 1000000.0));
                    it.put("price", price);
                    it.put("formattedPrice", base.getFormattedPrice());
                    it.put("subscriptionPeriod", base.getBillingPeriod());
                    it.put("freeTrialPeriod", trial);
                    items.put(it);
                }
                JSObject r = new JSObject();
                r.put("items", items);
                call.resolve(r);
            });
        }, call::reject);
    }

    /** Penawaran yang boleh dipakai pengguna ini: yang ada masa gratisnya dulu, kalau tidak ada = paket dasar. */
    private static ProductDetails.SubscriptionOfferDetails pickOffer(ProductDetails pd) {
        List<ProductDetails.SubscriptionOfferDetails> offs = pd.getSubscriptionOfferDetails();
        if (offs == null || offs.isEmpty()) return null;
        ProductDetails.SubscriptionOfferDetails basePlan = null;
        for (ProductDetails.SubscriptionOfferDetails o : offs) {
            for (ProductDetails.PricingPhase ph : o.getPricingPhases().getPricingPhaseList()) {
                if (ph.getPriceAmountMicros() == 0) return o;
            }
            if (o.getOfferId() == null && basePlan == null) basePlan = o;
        }
        return basePlan != null ? basePlan : offs.get(0);
    }

    @PluginMethod
    public void listPurchases(final PluginCall call) {
        ready(() -> client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
            (br, list) -> {
                if (br.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                    call.reject("Google Play: " + br.getDebugMessage(), String.valueOf(br.getResponseCode()));
                    return;
                }
                JSArray out = new JSArray();
                for (Purchase p : list) {
                    if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
                    for (String id : p.getProducts()) {
                        JSObject o = new JSObject();
                        o.put("itemId", id);
                        o.put("purchaseToken", p.getPurchaseToken());
                        out.put(o);
                    }
                    if (!p.isAcknowledged() && System.currentTimeMillis() - p.getPurchaseTime() > ACK_AFTER_MS) ack(p.getPurchaseToken());
                }
                JSObject r = new JSObject();
                r.put("purchases", out);
                call.resolve(r);
            }), call::reject);
    }

    private void ack(String token) {
        client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build(), br -> {});
    }

    @PluginMethod
    public void buy(final PluginCall call) {
        final String sku = call.getString("sku");
        if (buyCall != null) {
            call.reject("Pembelian lain sedang berjalan", "InvalidStateError");
            return;
        }
        ready(() -> {
            ProductDetails pd = details.get(sku);
            ProductDetails.SubscriptionOfferDetails off = pd == null ? null : pickOffer(pd);
            if (off == null) {
                call.reject("Produk tidak ditemukan", "NotFoundError");
                return;
            }
            BillingFlowParams fp = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(Collections.singletonList(
                    BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(pd).setOfferToken(off.getOfferToken()).build()))
                .build();
            buyCall = call;
            BillingResult br = client.launchBillingFlow(getActivity(), fp);
            if (br.getResponseCode() != BillingClient.BillingResponseCode.OK) {
                buyCall = null;
                if (br.getResponseCode() == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
                    call.resolve(new JSObject());   // halaman memeriksa ulang daftar langganan
                } else {
                    call.reject("Google Play: " + br.getDebugMessage(), String.valueOf(br.getResponseCode()));
                }
            }
        }, call::reject);
    }

    @Override
    public void onPurchasesUpdated(BillingResult br, List<Purchase> purchases) {
        final PluginCall call = buyCall;
        buyCall = null;
        if (call == null) return;
        int code = br.getResponseCode();
        if (code == BillingClient.BillingResponseCode.USER_CANCELED) {
            call.reject("Dibatalkan", "AbortError");
            return;
        }
        if (code == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            call.resolve(new JSObject());
            return;
        }
        if (code != BillingClient.BillingResponseCode.OK || purchases == null) {
            call.reject("Google Play: " + br.getDebugMessage(), String.valueOf(code));
            return;
        }
        JSObject r = new JSObject();
        for (final Purchase p : purchases) {
            if (p.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                r.put("purchaseToken", p.getPurchaseToken());
                if (!p.getProducts().isEmpty()) r.put("itemId", p.getProducts().get(0));
                if (!p.isAcknowledged()) main.postDelayed(() -> recheckAck(p.getPurchaseToken()), ACK_AFTER_MS);
            } else if (p.getPurchaseState() == Purchase.PurchaseState.PENDING) {
                r.put("pending", true);   // mis. bayar tunai di minimarket: Premium baru aktif setelah lunas
            }
        }
        call.resolve(r);
    }

    private void recheckAck(final String token) {
        ready(() -> client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
            (br, list) -> {
                for (Purchase p : list) {
                    if (token.equals(p.getPurchaseToken()) && p.getPurchaseState() == Purchase.PurchaseState.PURCHASED && !p.isAcknowledged()) ack(token);
                }
            }), m -> {});
    }

    @Override
    protected void handleOnDestroy() {
        if (client != null) client.endConnection();
    }
}
