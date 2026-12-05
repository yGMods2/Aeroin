package com.gmods.dialogmaker;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tela de abertura com o wordmark proprio (sem o banner original). */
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
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0xFF455A64);
        int pad = (int) (24 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView dialog = new TextView(this);
        dialog.setText("Dialog");
        dialog.setTextColor(Color.WHITE);
        dialog.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        dialog.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34);
        dialog.setLetterSpacing(0.04f);

        TextView maker = new TextView(this);
        maker.setText("Maker");
        maker.setTextColor(Color.WHITE);
        maker.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        maker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34);
        maker.setLetterSpacing(0.04f);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xFF6742D7);
        pill.setCornerRadius(14 * d);
        maker.setBackground(pill);
        int ph = (int) (12 * d), pv = (int) (3 * d);
        maker.setPadding(ph, pv, ph, (int) (5 * d));

        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.leftMargin = (int) (10 * d);
        root.addView(dialog);
        root.addView(maker, mlp);

        setContentView(root);
        handler.postDelayed(next, 1200);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(next);
        super.onDestroy();
    }
}
