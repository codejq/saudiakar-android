package com.piisoft.saudiakar;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** First screen: connect by scanning the system's QR code, or try the demo. */
public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Already connected: open the saved system straight away.
        String saved = Connection.saved(this);
        if (saved != null && !getIntent().getBooleanExtra(WebActivity.EXTRA_STAY, false)) {
            openSystem(saved, false);
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_welcome);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return insets;
        });

        findViewById(R.id.btn_scan).setOnClickListener(v -> Connection.scan(this, this::connect));
        findViewById(R.id.btn_manual).setOnClickListener(v -> Connection.askManually(this, this::connect));
        findViewById(R.id.btn_demo).setOnClickListener(v -> openSystem(Connection.DEMO_URL, true));
        findViewById(R.id.privacy).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Connection.PRIVACY_URL))));
    }

    private void connect(String url) {
        Connection.save(this, url);
        openSystem(url, false);
    }

    private void openSystem(String url, boolean demo) {
        Intent i = new Intent(this, WebActivity.class)
                .putExtra(WebActivity.EXTRA_URL, url)
                .putExtra(WebActivity.EXTRA_DEMO, demo);
        startActivity(i);
        if (!demo) finish();
    }
}
