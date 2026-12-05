package com.ymods.dialogmaker;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;

/** Tela de abertura (mesmo visual do original), sem a checagem anti-modificacao. */
public class MainActivity extends Activity {

    private final Handler handler = new Handler();
    private final Runnable next = new Runnable() {
        @Override
        public void run() {
            startActivity(new Intent(MainActivity.this, DialogMaker.class));
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0xFF455A64);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        ImageView banner = new ImageView(this);
        banner.setImageResource(R.drawable.banner);
        banner.setAdjustViewBounds(true);
        root.addView(banner, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(root);

        handler.postDelayed(next, 1200);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(next);
        super.onDestroy();
    }
}
