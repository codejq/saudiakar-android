package com.piisoft.saudiakar;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

/** Remembers the company system the app is connected to, and scans new ones. */
public final class Connection {

    public static final String DEMO_URL = "https://aqary.quantum-billing.com/aqary";
    public static final String PRIVACY_URL = "https://codejq.github.io/saudiakar-android/privacy.html";

    private static final String PREFS = "connection";
    private static final String KEY_URL = "system_url";

    private Connection() {}

    public interface OnUrl { void onUrl(String url); }

    @Nullable
    public static String saved(Context c) {
        return prefs(c).getString(KEY_URL, null);
    }

    public static void save(Context c, String url) {
        prefs(c).edit().putString(KEY_URL, url).apply();
    }

    public static void clear(Context c) {
        prefs(c).edit().remove(KEY_URL).apply();
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Turns scanned or typed text into a system address. Accepts http(s) links,
     * the legacy "saudiakar://" codes and bare host names.
     */
    @Nullable
    public static String normalize(@Nullable String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        if (s.regionMatches(true, 0, "saudiakar://", 0, 12)) {
            s = "http://" + s.substring(12);
        } else if (!s.matches("(?i)^https?://.*")) {
            s = "https://" + s;
        }
        Uri u = Uri.parse(s);
        String host = u.getHost();
        if (host == null || host.isEmpty() || !host.contains(".") && !host.equals("localhost")) {
            return null;
        }
        return s;
    }

    /** Opens Google's code scanner (no camera permission needed). */
    public static void scan(Activity a, OnUrl onUrl) {
        GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .enableAutoZoom()
                .build();
        GmsBarcodeScanner scanner = GmsBarcodeScanning.getClient(a, options);
        scanner.startScan()
                .addOnSuccessListener(barcode -> {
                    String url = normalize(barcode.getRawValue());
                    if (url == null) {
                        Toast.makeText(a, R.string.invalid_code, Toast.LENGTH_LONG).show();
                    } else {
                        onUrl.onUrl(url);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(a, R.string.scanner_unavailable, Toast.LENGTH_LONG).show();
                    askManually(a, onUrl);
                });
    }

    /** Dialog for typing the system address. */
    public static void askManually(Activity a, OnUrl onUrl) {
        EditText input = new EditText(a);
        input.setHint(R.string.manual_hint);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setSingleLine(true);
        String current = saved(a);
        if (current != null) input.setText(current);
        FrameLayout box = new FrameLayout(a);
        int pad = (int) (20 * a.getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input);
        new MaterialAlertDialogBuilder(a)
                .setTitle(R.string.manual_title)
                .setView(box)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.connect, (d, w) -> {
                    String url = normalize(input.getText().toString());
                    if (url == null) {
                        Toast.makeText(a, R.string.invalid_code, Toast.LENGTH_LONG).show();
                    } else {
                        onUrl.onUrl(url);
                    }
                })
                .show();
    }
}
