package botX.rahat.dialog;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Tela principal: formulario + preview ao vivo do dialog,
 * com os mesmos campos e cores do BotX Dialog Maker original.
 */
public class DialogMaker extends Activity {

    private static final int C_HEADER = 0xFF455A64;
    private static final int C_PREVIEW_BG = 0xFF90A4AE;
    private static final int C_BG = 0xFF303030;
    private static final int C_LABEL = 0xFFA9B7C6;
    private static final int C_INPUT_TEXT = 0xFFBDC1C6;
    private static final int C_INPUT_BG = 0xFF424242;
    private static final int C_GRAD_START = 0xFF3298F2;
    private static final int C_GRAD_END = 0xFF6742D7;

    private final DialogConfig cfg = new DialogConfig();
    private Typeface font;
    private float density;

    // preview
    private LinearLayout pvCard, pvButtons;
    private TextView pvTitle, pvMessage, pvPositive, pvNegative;

    // entradas
    private EditText etTitle, etMessage, etPositive, etNegative, etUrl, etShow;
    private EditText etBg, etTitleColor, etMessageColor, etPositiveColor, etNegativeColor;

    private Runnable pendingSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        try {
            font = Typeface.createFromAsset(getAssets(), "fonts/varela.ttf");
        } catch (RuntimeException e) {
            font = Typeface.DEFAULT;
        }
        setContentView(buildUi());
        refreshPreview();
    }

    // ================================================================== UI

    private int dp(float v) {
        return (int) (v * density + 0.5f);
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);

        // ---- cabecalho com o banner
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER);
        header.setBackgroundColor(C_HEADER);
        ImageView banner = new ImageView(this);
        banner.setImageResource(R.drawable.banner);
        banner.setAdjustViewBounds(true);
        banner.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(banner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        // ---- preview
        LinearLayout pvFrame = new LinearLayout(this);
        pvFrame.setGravity(Gravity.CENTER);
        pvFrame.setBackgroundColor(C_PREVIEW_BG);
        pvFrame.setPadding(dp(30), dp(30), dp(30), dp(30));

        pvCard = new LinearLayout(this);
        pvCard.setOrientation(LinearLayout.VERTICAL);
        pvCard.setPadding(dp(20), dp(20), dp(20), dp(10));

        pvTitle = new TextView(this);
        pvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        pvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        pvTitle.setPadding(0, 0, 0, dp(10));
        pvCard.addView(pvTitle, matchWrap());

        pvMessage = new TextView(this);
        pvMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        pvMessage.setPadding(0, 0, 0, dp(10));
        pvCard.addView(pvMessage, matchWrap());

        pvButtons = new LinearLayout(this);
        pvButtons.setOrientation(LinearLayout.HORIZONTAL);
        pvNegative = previewButton();
        pvPositive = previewButton();
        pvButtons.addView(pvNegative);
        pvButtons.addView(pvPositive);
        pvCard.addView(pvButtons, matchWrap());

        pvFrame.addView(pvCard, matchWrap());
        root.addView(pvFrame, matchWrap());

        // ---- formulario
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(8), dp(10), dp(8), dp(20));
        scroll.addView(form, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        etTitle = textField(form, "Enter Dialog Title", "Enter Text For Title", cfg.title, true);
        etMessage = textField(form, "Enter Dialog Message", "Enter Text For Message", cfg.message, false);
        etPositive = textField(form, "Enter Positive Button Text", "Text for the button that opens the URL",
                cfg.positiveText, true);
        etNegative = textField(form, "Enter Negative Button Text", "Text for the close button",
                cfg.negativeText, true);

        etBg = colorField(form, "Enter Dialog Background Color", cfg.backgroundColor);
        etTitleColor = colorField(form, "Enter Dialog Title Color", cfg.titleColor);
        etMessageColor = colorField(form, "Enter Dialog Message Color", cfg.messageColor);
        etPositiveColor = colorField(form, "Enter Positive Button Color", cfg.positiveColor);
        etNegativeColor = colorField(form, "Enter Negative Button Color", cfg.negativeColor);

        etUrl = textField(form, "Enter Url For Positive Button", "https://t.me/yourchannel", cfg.url, true);
        etUrl.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);

        alignField(form, "Enter Title Alignment", 0);
        alignField(form, "Enter Message Alignment", 1);
        alignField(form, "Enter Buttons Alignment", 2);

        etShow = textField(form, "Enter Number To Show Dialog (0 = always)",
                "Enter Number Amount To Show Dialog", "0", true);
        etShow.setInputType(InputType.TYPE_CLASS_NUMBER);

        Button patch = actionButton("Make Patch File");
        patch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                export(true);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.setMargins(dp(5), dp(10), dp(5), dp(5));
        form.addView(patch, lp);

        Button zip = actionButton("Make Zip File");
        zip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                export(false);
            }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp2.setMargins(dp(5), dp(5), dp(5), dp(20));
        form.addView(zip, lp2);

        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private TextView previewButton() {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        return t;
    }

    private GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable accent() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT,
                new int[]{C_GRAD_START, C_GRAD_END});
        g.setCornerRadius(dp(5));
        return g;
    }

    private LinearLayout section(LinearLayout form, String label) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(5), dp(8), dp(5), dp(8));
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(C_LABEL);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setTypeface(font);
        tv.setPadding(dp(2), dp(8), dp(8), dp(8));
        box.addView(tv);
        form.addView(box, matchWrap());
        return box;
    }

    private EditText input(String hint, String value, boolean single) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(C_INPUT_TEXT);
        e.setHintTextColor(0xFF757575);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        e.setTypeface(font);
        e.setSingleLine(single);
        e.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        e.setPadding(dp(15), dp(8), dp(15), dp(8));
        e.setBackgroundDrawable(round(C_INPUT_BG, 8));
        e.setMinHeight(dp(50));
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { refreshPreview(); }
        });
        return e;
    }

    private EditText textField(LinearLayout form, String label, String hint, String value, boolean single) {
        LinearLayout box = section(form, label);
        EditText e = input(hint, value, single);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(5);
        box.addView(e, lp);
        return e;
    }

    private EditText colorField(LinearLayout form, String label, int color) {
        LinearLayout box = section(form, label);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final EditText e = input("Enter Hex Color Code", toHex(color), true);
        row.addView(e, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final View swatch = new View(this);
        swatch.setTag("swatch");
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(45), dp(45));
        sp.setMargins(dp(10), 0, dp(10), 0);
        row.addView(swatch, sp);
        swatch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showColorPicker(e);
            }
        });
        e.setTag(swatch);

        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(5);
        box.addView(row, lp);
        return e;
    }

    private void alignField(LinearLayout form, String label, final int which) {
        LinearLayout box = section(form, label);
        LinearLayout row = new LinearLayout(this);
        final TextView[] opts = new TextView[3];
        String[] names = {"Left", "Center", "Right"};
        int current = which == 0 ? cfg.titleAlign : which == 1 ? cfg.messageAlign : cfg.buttonAlign;
        for (int k = 0; k < 3; k++) {
            final int align = k;
            TextView t = new TextView(this);
            t.setText(names[k]);
            t.setTextColor(Color.WHITE);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            t.setTypeface(font);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(8), dp(8), dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(50), 1f);
            if (k < 2) lp.rightMargin = dp(10);
            row.addView(t, lp);
            opts[k] = t;
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (which == 0) cfg.titleAlign = align;
                    else if (which == 1) cfg.messageAlign = align;
                    else cfg.buttonAlign = align;
                    paintAlign(opts, align);
                    refreshPreview();
                }
            });
        }
        paintAlign(opts, current);
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(5);
        box.addView(row, lp);
    }

    private void paintAlign(TextView[] opts, int selected) {
        for (int k = 0; k < opts.length; k++) {
            opts[k].setBackgroundDrawable(k == selected ? accent() : round(C_INPUT_BG, 5));
        }
    }

    private Button actionButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setTypeface(font);
        b.setBackgroundDrawable(accent());
        return b;
    }

    // ================================================================== logica

    static String toHex(int color) {
        return String.format("#%08X", color);
    }

    /** Converte "#RGB", "#RRGGBB" ou "#AARRGGBB" (com ou sem #). Retorna null se invalido. */
    static Integer parseColor(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        if (s.length() == 3) {
            s = "" + s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
        }
        try {
            if (s.length() == 6) return (int) (0xFF000000L | Long.parseLong(s, 16));
            if (s.length() == 8) return (int) Long.parseLong(s, 16);
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private int colorOf(EditText e, int fallback) {
        Integer c = parseColor(e.getText().toString());
        int color = c != null ? c : fallback;
        Object sw = e.getTag();
        if (sw instanceof View) {
            GradientDrawable g = round(color, 6);
            g.setStroke(dp(1), 0xFFBDBDBD);
            ((View) sw).setBackgroundDrawable(g);
        }
        return color;
    }

    /** Le o formulario para o cfg e atualiza o preview. */
    private void refreshPreview() {
        if (pvCard == null || etNegativeColor == null) return; // UI ainda sendo montada
        cfg.title = etTitle.getText().toString();
        cfg.message = etMessage.getText().toString();
        cfg.positiveText = etPositive.getText().toString();
        cfg.negativeText = etNegative.getText().toString();
        cfg.url = etUrl == null ? "" : etUrl.getText().toString();
        cfg.backgroundColor = colorOf(etBg, cfg.backgroundColor);
        cfg.titleColor = colorOf(etTitleColor, cfg.titleColor);
        cfg.messageColor = colorOf(etMessageColor, cfg.messageColor);
        cfg.positiveColor = colorOf(etPositiveColor, cfg.positiveColor);
        cfg.negativeColor = colorOf(etNegativeColor, cfg.negativeColor);
        try {
            cfg.showTimes = etShow == null ? 0 : Integer.parseInt(etShow.getText().toString().trim());
        } catch (NumberFormatException ex) {
            cfg.showTimes = 0;
        }

        pvCard.setBackgroundDrawable(round(cfg.backgroundColor, 10));
        pvTitle.setText(cfg.title);
        pvTitle.setTextColor(cfg.titleColor);
        pvTitle.setGravity(DialogConfig.textGravity(cfg.titleAlign));
        pvTitle.setVisibility(cfg.title.length() == 0 ? View.GONE : View.VISIBLE);
        pvMessage.setText(cfg.message);
        pvMessage.setTextColor(cfg.messageColor);
        pvMessage.setGravity(DialogConfig.textGravity(cfg.messageAlign));
        pvMessage.setVisibility(cfg.message.length() == 0 ? View.GONE : View.VISIBLE);
        pvPositive.setText(cfg.positiveText);
        pvPositive.setTextColor(cfg.positiveColor);
        pvPositive.setVisibility(cfg.positiveText.length() == 0 ? View.GONE : View.VISIBLE);
        pvNegative.setText(cfg.negativeText);
        pvNegative.setTextColor(cfg.negativeColor);
        pvNegative.setVisibility(cfg.negativeText.length() == 0 ? View.GONE : View.VISIBLE);
        pvButtons.setGravity(DialogConfig.textGravity(cfg.buttonAlign));
    }

    private void showColorPicker(final EditText target) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), 0);

        final ColorPickerView picker = new ColorPickerView(this);
        Integer start = parseColor(target.getText().toString());
        picker.setColor(start != null ? start : Color.BLACK);
        box.addView(picker, matchWrap());

        final TextView hex = new TextView(this);
        hex.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        hex.setGravity(Gravity.CENTER);
        hex.setPadding(0, dp(8), 0, dp(8));
        hex.setText(toHex(picker.getColor()));
        hex.setTextColor(picker.getColor() | 0xFF000000);
        box.addView(hex, matchWrap());

        picker.setOnColorChangedListener(new ColorPickerView.OnColorChangedListener() {
            @Override
            public void onColorChanged(int color) {
                hex.setText(toHex(color));
                hex.setTextColor(color | 0xFF000000);
            }
        });

        new AlertDialog.Builder(this)
                .setTitle("Color Picker")
                .setView(box)
                .setPositiveButton("Select", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        target.setText(toHex(picker.getColor()));
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String validate() {
        if (cfg.title.trim().length() == 0 && cfg.message.trim().length() == 0) return "Fill title or message";
        if (cfg.positiveText.trim().length() == 0 && cfg.negativeText.trim().length() == 0)
            return "Fill button text";
        if (cfg.positiveText.trim().length() > 0 && cfg.url.trim().length() == 0) return "Fill url";
        for (EditText e : new EditText[]{etBg, etTitleColor, etMessageColor, etPositiveColor, etNegativeColor}) {
            if (parseColor(e.getText().toString()) == null) {
                e.requestFocus();
                return "Invalid color: " + e.getText();
            }
        }
        return null;
    }

    private void export(final boolean patch) {
        refreshPreview();
        String err = validate();
        if (err != null) {
            toast(err);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 28
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = new Runnable() {
                @Override
                public void run() {
                    export(patch);
                }
            };
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
            return;
        }
        try {
            SmaliGenerator gen = new SmaliGenerator(cfg);
            String stamp = Long.toString(System.currentTimeMillis() / 1000L);
            String name = (patch ? "Dialog_Patch_" : "Dialog_Zip_") + stamp + ".zip";
            byte[] data = patch ? gen.buildPatch() : gen.buildZip();
            String where = Exporter.save(this, name, data);
            new AlertDialog.Builder(this)
                    .setTitle("Saved Dialog")
                    .setMessage("Saved to:\n" + where + "\n\n"
                            + (patch ? "Open it with APK Editor (Patch)." : "Read hook.txt inside the zip."))
                    .setPositiveButton("OK", null)
                    .show();
        } catch (Exception ex) {
            toast("Error: " + ex.getMessage());
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            if (pendingSave != null) pendingSave.run();
        } else {
            toast("Please Grant Storage Permission");
        }
        pendingSave = null;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
