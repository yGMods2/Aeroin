package com.gmods.dialogmaker;

import android.Manifest;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.net.Uri;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Tela principal em Material 3 (estilo Expressive): preview ao vivo no topo,
 * secoes em cards bem arredondados e controles de formato do dialog.
 */
public class DialogMaker extends AppCompatActivity {

    private static final int PREVIEW_BG = 0xFF90A4AE;

    interface StrSetter { void set(String s); }
    interface FloatSetter { void set(float v); }
    interface IntSetter { void set(int v); }

    private final DialogConfig cfg = new DialogConfig();
    private LayoutInflater inflater;
    private LinearLayout sections;
    private float density;

    // preview
    private MaterialCardView previewFrame;
    private FrameLayout previewArea;
    private LinearLayout pvCard, pvButtons;
    private TextView pvTitle, pvMessage, pvPositive, pvNegative;

    // toast / splash / login
    private final ToastConfig tcfg = new ToastConfig();
    private final SplashConfig scfg = new SplashConfig();
    private final LoginConfig lcfg = new LoginConfig();
    private int mode = 0; // 0 dialog, 1 toast, 2 splash, 3 login
    private static final int REQ_SPLASH_IMG = 71;
    private MaterialCardView toastPreviewFrame, splashPreviewFrame, loginPreviewFrame;
    private FrameLayout toastArea, splashArea, loginArea;
    private TextView tvToast;

    // cantos
    private Slider sAll, sTL, sTR, sBR, sBL;
    private View allRow;
    private LinearLayout fourBox;
    private MaterialSwitch linkSwitch;
    private boolean ready;

    private Runnable pendingSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        Prefs.load(this, cfg);
        Prefs.loadToast(this, tcfg);
        Prefs.load(this, "splash_maker_config", scfg);
        Prefs.load(this, "login_maker_config", lcfg);
        setContentView(R.layout.activity_dialog_maker);
        inflater = LayoutInflater.from(this);

        sections = findViewById(R.id.sections);
        previewFrame = findViewById(R.id.previewFrame);
        previewArea = findViewById(R.id.previewArea);
        pvCard = findViewById(R.id.pvCard);
        pvButtons = findViewById(R.id.pvButtons);
        pvTitle = findViewById(R.id.pvTitle);
        pvMessage = findViewById(R.id.pvMessage);
        pvPositive = findViewById(R.id.pvPositive);
        pvNegative = findViewById(R.id.pvNegative);
        toastPreviewFrame = findViewById(R.id.toastPreviewFrame);
        toastArea = findViewById(R.id.toastArea);
        tvToast = findViewById(R.id.tvToast);
        splashPreviewFrame = findViewById(R.id.splashPreviewFrame);
        splashArea = findViewById(R.id.splashArea);
        loginPreviewFrame = findViewById(R.id.loginPreviewFrame);
        loginArea = findViewById(R.id.loginArea);

        setupTabs();
        buildDialogSections();

        ready = true;
        // a largura do preview depende do tamanho real da area
        previewArea.post(this::refreshPreview);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Prefs.save(this, cfg);
        Prefs.saveToast(this, tcfg);
        Prefs.save(this, "splash_maker_config", scfg);
        Prefs.save(this, "login_maker_config", lcfg);
    }

    private int dp(float v) {
        return Math.round(v * density);
    }

    // ================================================================== blocos de UI

    private LinearLayout section(String title, String subtitle) {
        View card = inflater.inflate(R.layout.item_section, sections, false);
        ((TextView) card.findViewById(R.id.sectionTitle)).setText(title);
        TextView sub = card.findViewById(R.id.sectionSubtitle);
        if (subtitle == null) sub.setVisibility(View.GONE);
        else sub.setText(subtitle);
        sections.addView(card);
        return card.findViewById(R.id.sectionContent);
    }

    private TextInputEditText input(LinearLayout parent, String hint, String value,
                                    boolean multiLine, final StrSetter setter) {
        TextInputLayout til = (TextInputLayout) inflater.inflate(R.layout.item_input, parent, false);
        til.setHint(hint);
        TextInputEditText e = til.findViewById(R.id.input);
        if (multiLine) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setMaxLines(6);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setMaxLines(1);
        }
        e.setText(value);
        e.addTextChangedListener(watcher(setter));
        parent.addView(til);
        return e;
    }

    private TextWatcher watcher(final StrSetter setter) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                setter.set(s.toString());
                refreshPreview();
            }
        };
    }

    private void colorRow(LinearLayout parent, String hint, int value, final IntSetter setter) {
        View row = inflater.inflate(R.layout.item_color, parent, false);
        ((TextInputLayout) row.findViewById(R.id.inputLayout)).setHint(hint);
        final TextInputEditText e = row.findViewById(R.id.input);
        final MaterialCardView swatch = row.findViewById(R.id.swatch);
        e.setText(toHex(value));
        swatch.setCardBackgroundColor(value);
        e.addTextChangedListener(watcher(s -> {
            Integer c = parseColor(s);
            if (c != null) {
                setter.set(c);
                swatch.setCardBackgroundColor(c);
                e.setError(null);
            } else {
                e.setError(s.length() == 0 ? null : "Hex inválido");
            }
        }));
        swatch.setOnClickListener(v -> showColorPicker(e));
        parent.addView(row);
    }

    private Slider slider(LinearLayout parent, String label, float from, float to, float step,
                          float value, final String unit, final FloatSetter setter) {
        View row = inflater.inflate(R.layout.item_slider, parent, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        final TextView val = row.findViewById(R.id.value);
        Slider s = row.findViewById(R.id.slider);
        s.setValueFrom(from);
        s.setValueTo(to);
        s.setStepSize(step);
        s.setValue(snap(value, from, to, step));
        val.setText(fmt(s.getValue()) + unit);
        s.addOnChangeListener((sl, v, fromUser) -> {
            val.setText(fmt(v) + unit);
            setter.set(v);
            refreshPreview();
        });
        parent.addView(row);
        return s;
    }

    private static float snap(float v, float from, float to, float step) {
        v = Math.max(from, Math.min(to, v));
        return from + Math.round((v - from) / step) * step;
    }

    private static String fmt(float v) {
        return v == Math.rint(v) ? Integer.toString((int) v) : String.valueOf(v);
    }

    private MaterialButtonToggleGroup toggle(LinearLayout parent, String label, String[] options,
                                             int selected, final IntSetter setter) {
        View row = inflater.inflate(R.layout.item_toggle, parent, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        final MaterialButtonToggleGroup group = row.findViewById(R.id.group);
        final int[] ids = new int[options.length];
        for (int k = 0; k < options.length; k++) {
            MaterialButton b = (MaterialButton) inflater.inflate(R.layout.item_toggle_button, group, false);
            b.setText(options[k]);
            ids[k] = View.generateViewId();
            b.setId(ids[k]);
            group.addView(b);
        }
        group.check(ids[Math.max(0, Math.min(options.length - 1, selected))]);
        group.addOnButtonCheckedListener((g, id, checked) -> {
            if (!checked) return;
            for (int k = 0; k < ids.length; k++) {
                if (ids[k] == id) setter.set(k);
            }
            refreshPreview();
            bounce();
        });
        parent.addView(row);
        return group;
    }

    private MaterialSwitch switchRow(LinearLayout parent, String text, boolean checked) {
        MaterialSwitch sw = (MaterialSwitch) inflater.inflate(R.layout.item_switch, parent, false);
        sw.setText(text);
        sw.setChecked(checked);
        parent.addView(sw);
        return sw;
    }

    // ================================================================== secoes

    private void buildTextSection() {
        LinearLayout p = section("Texto", "O que aparece no dialog");
        input(p, "Título", cfg.title, false, s -> cfg.title = s);
        input(p, "Mensagem", cfg.message, true, s -> cfg.message = s);
        input(p, "Botão positivo (abre a URL)", cfg.positiveText, false, s -> cfg.positiveText = s);
        input(p, "Botão negativo (fecha)", cfg.negativeText, false, s -> cfg.negativeText = s);
        TextInputEditText url = input(p, "URL do botão positivo", cfg.url, false, s -> cfg.url = s);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
    }

    private void buildColorSection() {
        LinearLayout p = section("Cores", "Toque no quadrado para abrir o seletor");
        colorRow(p, "Fundo do dialog", cfg.backgroundColor, c -> cfg.backgroundColor = c);
        colorRow(p, "Título", cfg.titleColor, c -> cfg.titleColor = c);
        colorRow(p, "Mensagem", cfg.messageColor, c -> cfg.messageColor = c);
        colorRow(p, "Botão positivo", cfg.positiveColor, c -> cfg.positiveColor = c);
        colorRow(p, "Botão negativo", cfg.negativeColor, c -> cfg.negativeColor = c);
        colorRow(p, "Borda", cfg.strokeColor, c -> cfg.strokeColor = c);
    }

    private void buildShapeSection() {
        LinearLayout p = section("Formato", "Cantos, borda, tamanho e fundo");

        // presets
        View chipsRow = inflater.inflate(R.layout.item_chips, p, false);
        ChipGroup chips = chipsRow.findViewById(R.id.chips);
        addPreset(chips, "Quadrado", 0, 0, 0, 0);
        addPreset(chips, "Suave", 12, 12, 12, 12);
        addPreset(chips, "Expressivo", 28, 28, 28, 28);
        addPreset(chips, "Extra", 44, 44, 44, 44);
        addPreset(chips, "Folha", 40, 6, 40, 6);
        addPreset(chips, "Gota", 40, 40, 6, 40);
        addPreset(chips, "Ticket", 6, 28, 6, 28);
        p.addView(chipsRow);

        boolean linked = cfg.cornerTopLeft == cfg.cornerTopRight
                && cfg.cornerTopLeft == cfg.cornerBottomRight
                && cfg.cornerTopLeft == cfg.cornerBottomLeft;
        linkSwitch = switchRow(p, "Mesmo arredondamento nos 4 cantos", linked);

        LinearLayout allBox = new LinearLayout(this);
        allBox.setOrientation(LinearLayout.VERTICAL);
        p.addView(allBox);
        sAll = slider(allBox, "Todos os cantos", 0, 60, 1, cfg.cornerTopLeft, " dp", v -> {
            cfg.cornerTopLeft = cfg.cornerTopRight = cfg.cornerBottomRight = cfg.cornerBottomLeft = v;
            if (sTL != null) {
                sTL.setValue(v);
                sTR.setValue(v);
                sBR.setValue(v);
                sBL.setValue(v);
            }
        });
        allRow = allBox;

        fourBox = new LinearLayout(this);
        fourBox.setOrientation(LinearLayout.VERTICAL);
        p.addView(fourBox);
        sTL = slider(fourBox, "↖ Superior esquerdo", 0, 60, 1, cfg.cornerTopLeft, " dp", v -> cfg.cornerTopLeft = v);
        sTR = slider(fourBox, "↗ Superior direito", 0, 60, 1, cfg.cornerTopRight, " dp", v -> cfg.cornerTopRight = v);
        sBR = slider(fourBox, "↘ Inferior direito", 0, 60, 1, cfg.cornerBottomRight, " dp", v -> cfg.cornerBottomRight = v);
        sBL = slider(fourBox, "↙ Inferior esquerdo", 0, 60, 1, cfg.cornerBottomLeft, " dp", v -> cfg.cornerBottomLeft = v);

        applyLinked(linked);
        linkSwitch.setOnCheckedChangeListener((b, on) -> {
            if (on) sAll.setValue(snap(cfg.cornerTopLeft, 0, 60, 1));
            applyLinked(on);
            bounce();
        });

        slider(p, "Espessura da borda", 0, 8, 0.5f, cfg.strokeWidth, " dp", v -> cfg.strokeWidth = v);
        slider(p, "Espaçamento interno", 8, 40, 1, cfg.padding, " dp", v -> cfg.padding = v);
        slider(p, "Largura do dialog", 50, 100, 1, cfg.widthPercent, " %", v -> cfg.widthPercent = Math.round(v));
        slider(p, "Escurecer o fundo", 0, 100, 5, cfg.dimPercent, " %", v -> cfg.dimPercent = Math.round(v));
    }

    private void applyLinked(boolean linked) {
        allRow.setVisibility(linked ? View.VISIBLE : View.GONE);
        fourBox.setVisibility(linked ? View.GONE : View.VISIBLE);
    }

    private void addPreset(ChipGroup group, String name, final float tl, final float tr,
                           final float br, final float bl) {
        Chip chip = (Chip) inflater.inflate(R.layout.item_chip, group, false);
        chip.setText(name);
        chip.setOnClickListener(v -> {
            boolean same = tl == tr && tl == br && tl == bl;
            linkSwitch.setChecked(same);
            if (same) {
                sAll.setValue(tl);
            }
            sTL.setValue(tl);
            sTR.setValue(tr);
            sBR.setValue(br);
            sBL.setValue(bl);
            cfg.cornerTopLeft = tl;
            cfg.cornerTopRight = tr;
            cfg.cornerBottomRight = br;
            cfg.cornerBottomLeft = bl;
            applyLinked(same);
            refreshPreview();
            bounce();
        });
        group.addView(chip);
    }

    private void buildTypeSection() {
        LinearLayout p = section("Tamanho do texto", null);
        slider(p, "Título", 12, 32, 1, cfg.titleSize, " sp", v -> cfg.titleSize = v);
        slider(p, "Mensagem", 10, 28, 1, cfg.messageSize, " sp", v -> cfg.messageSize = v);
        slider(p, "Botões", 10, 24, 1, cfg.buttonSize, " sp", v -> cfg.buttonSize = v);
    }

    private void buildButtonSection() {
        LinearLayout p = section("Botões", "Estilo, arredondamento e espaço entre eles");
        toggle(p, "Estilo", new String[]{"Texto", "Preenchido", "Contorno"},
                cfg.buttonStyle, v -> cfg.buttonStyle = v);
        slider(p, "Arredondamento do botão", 0, 50, 1, cfg.buttonCorner, " dp", v -> cfg.buttonCorner = v);
        slider(p, "Espaço entre botões", 0, 32, 1, cfg.buttonSpacing, " dp", v -> cfg.buttonSpacing = v);
    }

    private void buildAlignSection() {
        LinearLayout p = section("Alinhamento", null);
        String[] o = {"Esquerda", "Centro", "Direita"};
        toggle(p, "Título", o, cfg.titleAlign, v -> cfg.titleAlign = v);
        toggle(p, "Mensagem", o, cfg.messageAlign, v -> cfg.messageAlign = v);
        toggle(p, "Botões", o, cfg.buttonAlign, v -> cfg.buttonAlign = v);
    }

    private void buildBehaviorSection() {
        LinearLayout p = section("Comportamento", null);
        TextInputEditText n = input(p, "Quantas vezes mostrar (0 = sempre)",
                Integer.toString(cfg.showTimes), false, s -> {
                    try {
                        cfg.showTimes = Integer.parseInt(s.trim());
                    } catch (NumberFormatException e) {
                        cfg.showTimes = 0;
                    }
                });
        n.setInputType(InputType.TYPE_CLASS_NUMBER);
        MaterialSwitch sw = switchRow(p, "Fechar ao tocar fora / botão voltar", cfg.cancelable);
        sw.setOnCheckedChangeListener((b, on) -> cfg.cancelable = on);
    }

    private void buildExport() {
        View v = inflater.inflate(R.layout.item_export, sections, false);
        MaterialButton patch = v.findViewById(R.id.btnPatch);
        MaterialButton zip = v.findViewById(R.id.btnZip);
        morphOnPress(patch);
        morphOnPress(zip);
        patch.setOnClickListener(b -> export(true));
        zip.setOnClickListener(b -> export(false));
        sections.addView(v);
    }

    // ================================================================== abas (Dialog / Toast)

    private void setupTabs() {
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.addTab(tabs.newTab().setText("Diálogo"));
        tabs.addTab(tabs.newTab().setText("Toast"));
        tabs.addTab(tabs.newTab().setText("Splash"));
        tabs.addTab(tabs.newTab().setText("Login"));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { switchMode(tab.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    private void switchMode(int m) {
        mode = m;
        previewFrame.setVisibility(m == 0 ? View.VISIBLE : View.GONE);
        toastPreviewFrame.setVisibility(m == 1 ? View.VISIBLE : View.GONE);
        splashPreviewFrame.setVisibility(m == 2 ? View.VISIBLE : View.GONE);
        loginPreviewFrame.setVisibility(m == 3 ? View.VISIBLE : View.GONE);
        sections.removeAllViews();
        switch (m) {
            case 1: buildToastSections(); break;
            case 2: buildSplashSections(); break;
            case 3: buildLoginSections(); break;
            default: buildDialogSections();
        }
        FrameLayout area = m == 1 ? toastArea : m == 2 ? splashArea : m == 3 ? loginArea : previewArea;
        area.post(this::refreshPreview);
    }

    private void buildDialogSections() {
        buildTextSection();
        buildColorSection();
        buildShapeSection();
        buildTypeSection();
        buildButtonSection();
        buildAlignSection();
        buildBehaviorSection();
        buildExport();
    }

    private void buildToastSections() {
        LinearLayout t = section("Texto do Toast", "A mensagem que aparece");
        input(t, "Texto", tcfg.text, true, s -> tcfg.text = s);

        LinearLayout col = section("Cores", "Toque no quadrado para abrir o seletor");
        colorRow(col, "Texto", tcfg.textColor, c -> tcfg.textColor = c);
        colorRow(col, "Fundo", tcfg.backgroundColor, c -> tcfg.backgroundColor = c);
        colorRow(col, "Borda", tcfg.strokeColor, c -> tcfg.strokeColor = c);

        LinearLayout sh = section("Formato", "Cantos, borda e espaçamento");
        slider(sh, "Arredondamento", 0, 50, 1, tcfg.cornerRadius, " dp", v -> tcfg.cornerRadius = v);
        slider(sh, "Espessura da borda", 0, 6, 0.5f, tcfg.strokeWidth, " dp", v -> tcfg.strokeWidth = v);
        slider(sh, "Espaçamento horizontal", 4, 32, 1, tcfg.paddingH, " dp", v -> tcfg.paddingH = v);
        slider(sh, "Espaçamento vertical", 4, 24, 1, tcfg.paddingV, " dp", v -> tcfg.paddingV = v);
        slider(sh, "Tamanho do texto", 10, 28, 1, tcfg.textSize, " sp", v -> tcfg.textSize = v);
        toggle(sh, "Alinhamento do texto", new String[]{"Esquerda", "Centro", "Direita"},
                tcfg.textAlign, v -> tcfg.textAlign = v);

        LinearLayout pos = section("Posição e duração", null);
        // ordem bate com as constantes GRAV_BOTTOM=0, GRAV_CENTER=1, GRAV_TOP=2
        toggle(pos, "Posição na tela", new String[]{"Base", "Centro", "Topo"},
                tcfg.gravity, v -> tcfg.gravity = v);
        slider(pos, "Distância da borda", 0, 240, 2, tcfg.yOffset, " dp", v -> tcfg.yOffset = Math.round(v));
        toggle(pos, "Duração", new String[]{"Curta", "Longa"}, tcfg.duration, v -> tcfg.duration = v);

        LinearLayout beh = section("Comportamento", null);
        TextInputEditText n = input(beh, "Quantas vezes mostrar (0 = sempre)",
                Integer.toString(tcfg.showTimes), false, s -> {
                    try {
                        tcfg.showTimes = Integer.parseInt(s.trim());
                    } catch (NumberFormatException e) {
                        tcfg.showTimes = 0;
                    }
                });
        n.setInputType(InputType.TYPE_CLASS_NUMBER);

        buildExport();
    }

    private void buildSplashSections() {
        // ---- fundo
        LinearLayout bg = section("Fundo", "Cor ou degradê da tela");
        colorRow(bg, "Cor do fundo", scfg.backgroundColor, c -> scfg.backgroundColor = c);
        MaterialSwitch gsw = switchRow(bg, "Fundo em degradê", scfg.gradient);
        colorRow(bg, "2ª cor do degradê", scfg.backgroundColor2, c -> scfg.backgroundColor2 = c);
        toggle(bg, "Direção do degradê", new String[]{"Vertical", "Horizontal", "Diagonal"},
                scfg.gradientOrientation, v -> scfg.gradientOrientation = v);
        gsw.setOnCheckedChangeListener((b, on) -> { scfg.gradient = on; refreshPreview(); });
        toggle(bg, "Molde decorativo (Expressive)", new String[]{"Nenhum", "Bolhas", "Ondas", "Pontos"},
                scfg.bgDecor, v -> scfg.bgDecor = v);
        colorRow(bg, "Cor do molde", scfg.decorColor, c -> scfg.decorColor = c);

        // ---- icone central
        LinearLayout ic = section("Ícone central", "Emoji, cartão ou imagem da galeria");
        toggle(ic, "Tipo", new String[]{"Nenhum", "Emoji", "Cartão", "Imagem"},
                scfg.centerMode, v -> scfg.centerMode = v);
        final TextInputEditText emo = input(ic, "Emoji", scfg.emoji, false, s -> scfg.emoji = s);
        View chipsRow = inflater.inflate(R.layout.item_chips, ic, false);
        ChipGroup chips = chipsRow.findViewById(R.id.chips);
        for (String e : new String[]{"🚀", "🤖", "⚡", "🎮", "🔥", "⭐", "💎", "🛡️", "❤", "🎯", "🌙", "👑"}) {
            addEmojiChip(chips, e, emo);
        }
        ic.addView(chipsRow);
        slider(ic, "Tamanho do emoji", 24, 72, 1, scfg.emojiSize, " sp", v -> scfg.emojiSize = v);
        colorRow(ic, "Cor do cartão", scfg.badgeColor, c -> scfg.badgeColor = c);
        slider(ic, "Arredondamento do cartão", 0, 50, 1, scfg.badgeCorner, " dp", v -> scfg.badgeCorner = v);
        slider(ic, "Tamanho do cartão", 60, 160, 2, scfg.badgeSize, " dp", v -> scfg.badgeSize = Math.round(v));
        // imagem
        MaterialButton pick = new MaterialButton(this);
        pick.setText("Escolher imagem da galeria");
        pick.setOnClickListener(v -> pickSplashImage());
        ic.addView(pick);
        MaterialButton rem = new MaterialButton(this);
        rem.setText(scfg.hasImage ? "Remover imagem" : "(nenhuma imagem)");
        rem.setEnabled(scfg.hasImage);
        rem.setOnClickListener(v -> {
            splashImageFile().delete();
            scfg.hasImage = false;
            rem.setText("(nenhuma imagem)");
            rem.setEnabled(false);
            refreshPreview();
        });
        ic.addView(rem);
        slider(ic, "Tamanho da imagem", 48, 220, 2, scfg.imageSize, " dp", v -> scfg.imageSize = Math.round(v));

        // ---- textos
        LinearLayout tx = section("Textos", "Título e subtítulo");
        input(tx, "Título", scfg.title, false, s -> scfg.title = s);
        input(tx, "Subtítulo", scfg.subtitle, false, s -> scfg.subtitle = s);
        colorRow(tx, "Cor do título", scfg.titleColor, c -> scfg.titleColor = c);
        colorRow(tx, "Cor do subtítulo", scfg.subtitleColor, c -> scfg.subtitleColor = c);
        slider(tx, "Tamanho do título", 18, 48, 1, scfg.titleSize, " sp", v -> scfg.titleSize = v);
        slider(tx, "Tamanho do subtítulo", 10, 24, 1, scfg.subtitleSize, " sp", v -> scfg.subtitleSize = v);

        // ---- progresso
        LinearLayout pr = section("Progresso", "Indicador de carregamento");
        toggle(pr, "Tipo", new String[]{"Nenhum", "Círculo", "Barra", "Ondulado"},
                scfg.progressMode, v -> scfg.progressMode = v);
        colorRow(pr, "Cor", scfg.progressColor, c -> scfg.progressColor = c);

        // ---- rodape
        LinearLayout ft = section("Rodapé", "Texto fixo na base (vazio = oculto)");
        input(ft, "Texto", scfg.footerText, false, s -> scfg.footerText = s);
        colorRow(ft, "Cor", scfg.footerColor, c -> scfg.footerColor = c);
        slider(ft, "Tamanho", 10, 20, 1, scfg.footerSize, " sp", v -> scfg.footerSize = v);

        // ---- efeito
        LinearLayout ef = section("Efeito de entrada", null);
        toggle(ef, "Animação", new String[]{"Nenhum", "Fade", "Pop", "Deslizar"},
                scfg.effect, v -> scfg.effect = v);

        // ---- duracao
        LinearLayout beh = section("Duração e comportamento", null);
        slider(beh, "Duração", 500, 6000, 100, scfg.durationMs, " ms", v -> scfg.durationMs = Math.round(v));
        TextInputEditText n = input(beh, "Quantas vezes mostrar (0 = sempre)",
                Integer.toString(scfg.showTimes), false, s -> {
                    try {
                        scfg.showTimes = Integer.parseInt(s.trim());
                    } catch (NumberFormatException e) {
                        scfg.showTimes = 0;
                    }
                });
        n.setInputType(InputType.TYPE_CLASS_NUMBER);

        buildExport();
    }

    private void addEmojiChip(ChipGroup group, final String emoji, final TextInputEditText target) {
        Chip chip = (Chip) inflater.inflate(R.layout.item_chip, group, false);
        chip.setText(emoji);
        chip.setOnClickListener(v -> {
            scfg.emoji = emoji;
            if (scfg.centerMode == 0 || scfg.centerMode == 3) scfg.centerMode = 2;
            target.setText(emoji);
            refreshPreview();
            bounce();
        });
        group.addView(chip);
    }

    private File splashImageFile() {
        return new File(getFilesDir(), "splash_image.png");
    }

    // ---------- geradores Material 3 Expressive ----------

    private Bitmap decorBitmap(int mode, int w, int h) {
        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int base = scfg.decorColor;
        int alpha = base >>> 24;
        int a1 = base;
        int a2 = ((Math.min(255, alpha + 36)) << 24) | (base & 0x00FFFFFF);
        if (mode == 2) {
            p.setStyle(Paint.Style.FILL);
            for (int k = 0; k < 3; k++) {
                p.setColor(k % 2 == 0 ? a1 : a2);
                waveBand(cv, p, w, h, h * (0.28f + 0.26f * k), h * 0.05f);
            }
        } else if (mode == 3) {
            java.util.Random r = new java.util.Random(7);
            for (int k = 0; k < 44; k++) {
                p.setColor(k % 2 == 0 ? a1 : a2);
                float rad = w * (0.008f + 0.028f * r.nextFloat());
                cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h, rad, p);
            }
        } else {
            p.setColor(a1); blob(cv, p, w * 0.16f, h * 0.16f, w * 0.34f);
            p.setColor(a2); blob(cv, p, w * 0.90f, h * 0.40f, w * 0.30f);
            p.setColor(a1); blob(cv, p, w * 0.14f, h * 0.84f, w * 0.26f);
            p.setColor(a2); blob(cv, p, w * 0.86f, h * 0.90f, w * 0.34f);
        }
        return bm;
    }

    private void blob(Canvas cv, Paint p, float cx, float cy, float rad) {
        Path path = new Path();
        float[] rr = {1f, 0.84f, 1.12f, 0.9f, 1.05f, 0.8f, 1.14f, 0.92f};
        int n = rr.length;
        double step = Math.PI * 2 / n;
        for (int k = 0; k <= n; k++) {
            double ang = k * step;
            float r2 = rad * rr[k % n];
            float x = cx + (float) Math.cos(ang) * r2;
            float y = cy + (float) Math.sin(ang) * r2 * 0.92f;
            if (k == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        cv.drawPath(path, p);
    }

    private void waveBand(Canvas cv, Paint p, int w, int h, float midY, float amp) {
        Path path = new Path();
        path.moveTo(0, midY);
        int stepX = Math.max(1, w / 40);
        for (int x = 0; x <= w; x += stepX) {
            float y = midY + (float) Math.sin(x / (w / 6.0)) * amp;
            path.lineTo(x, y);
        }
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        cv.drawPath(path, p);
    }

    private Bitmap waveBitmap(int color, int w, int h) {
        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(h * 0.26f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        Path path = new Path();
        float midY = h / 2f, amp = h * 0.30f;
        int periods = 8;
        int stepX = Math.max(1, w / 220);
        for (int x = 0; x <= w; x += stepX) {
            float y = midY + (float) Math.sin(x * (Math.PI * 2 * periods) / w) * amp;
            if (x == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        cv.drawPath(path, p);
        return bm;
    }

    private static byte[] png(Bitmap bm) throws java.io.IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        bm.compress(Bitmap.CompressFormat.PNG, 100, o);
        return o.toByteArray();
    }

    private void pickSplashImage() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        try {
            startActivityForResult(Intent.createChooser(i, "Escolher imagem"), REQ_SPLASH_IMG);
        } catch (Exception e) {
            Toast.makeText(this, "Nenhuma galeria encontrada", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_SPLASH_IMG && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                Uri uri = data.getData();
                InputStream is = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(is);
                if (is != null) is.close();
                if (bmp == null) throw new Exception("imagem inválida");
                // reduz para no maximo 512px mantendo proporcao
                int max = 512;
                int w = bmp.getWidth(), h = bmp.getHeight();
                if (w > max || h > max) {
                    float sc = Math.min(max / (float) w, max / (float) h);
                    bmp = Bitmap.createScaledBitmap(bmp, Math.round(w * sc), Math.round(h * sc), true);
                }
                FileOutputStream fos = new FileOutputStream(splashImageFile());
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.close();
                scfg.hasImage = true;
                scfg.centerMode = 3;
                Prefs.save(this, "splash_maker_config", scfg);
                if (mode == 2) switchMode(2); // reconstroi a aba para refletir
            } catch (Exception e) {
                Toast.makeText(this, "Erro ao carregar imagem: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void buildLoginSections() {
        LinearLayout tx = section("Textos", "Título, campos e botão");
        input(tx, "Título", lcfg.title, false, s -> lcfg.title = s);
        input(tx, "Dica do campo de usuário", lcfg.userHint, false, s -> lcfg.userHint = s);
        input(tx, "Dica do campo de senha", lcfg.passHint, false, s -> lcfg.passHint = s);
        input(tx, "Texto do botão", lcfg.buttonText, false, s -> lcfg.buttonText = s);
        TextInputEditText url = input(tx, "URL ao tocar no botão (opcional)", lcfg.url, false, s -> lcfg.url = s);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);

        LinearLayout col = section("Cores", "Toque no quadrado para abrir o seletor");
        colorRow(col, "Fundo", lcfg.backgroundColor, c -> lcfg.backgroundColor = c);
        MaterialSwitch gsw = switchRow(col, "Fundo em degradê", lcfg.gradient);
        colorRow(col, "Fundo (2ª cor)", lcfg.backgroundColor2, c -> lcfg.backgroundColor2 = c);
        colorRow(col, "Título", lcfg.titleColor, c -> lcfg.titleColor = c);
        colorRow(col, "Fundo dos campos", lcfg.fieldBgColor, c -> lcfg.fieldBgColor = c);
        colorRow(col, "Texto dos campos", lcfg.fieldTextColor, c -> lcfg.fieldTextColor = c);
        colorRow(col, "Dica dos campos", lcfg.hintColor, c -> lcfg.hintColor = c);
        colorRow(col, "Cor do botão", lcfg.buttonColor, c -> lcfg.buttonColor = c);
        colorRow(col, "Texto do botão", lcfg.buttonTextColor, c -> lcfg.buttonTextColor = c);
        gsw.setOnCheckedChangeListener((b, on) -> { lcfg.gradient = on; refreshPreview(); });

        LinearLayout sh = section("Formato", null);
        slider(sh, "Arredondamento dos campos", 0, 28, 1, lcfg.fieldCorner, " dp", v -> lcfg.fieldCorner = v);
        slider(sh, "Arredondamento do botão", 0, 40, 1, lcfg.buttonCorner, " dp", v -> lcfg.buttonCorner = v);
        slider(sh, "Tamanho do título", 16, 40, 1, lcfg.titleSize, " sp", v -> lcfg.titleSize = v);

        LinearLayout beh = section("Comportamento", null);
        MaterialSwitch sw = switchRow(beh, "Pode fechar (voltar / tocar fora)", lcfg.cancelable);
        sw.setOnCheckedChangeListener((b, on) -> lcfg.cancelable = on);
        TextInputEditText n = input(beh, "Quantas vezes mostrar (0 = sempre)",
                Integer.toString(lcfg.showTimes), false, s -> {
                    try {
                        lcfg.showTimes = Integer.parseInt(s.trim());
                    } catch (NumberFormatException e) {
                        lcfg.showTimes = 0;
                    }
                });
        n.setInputType(InputType.TYPE_CLASS_NUMBER);

        buildExport();
    }

    // ================================================================== movimento (Expressive)

    /** Ao pressionar, o botao "achata" os cantos e volta com efeito de mola. */
    private void morphOnPress(final MaterialButton b) {
        final int round = b.getCornerRadius();
        final int squish = dp(14);
        b.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                animateCorner(b, b.getCornerRadius(), squish);
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                animateCorner(b, b.getCornerRadius(), round);
            }
            return false;
        });
    }

    private void animateCorner(final MaterialButton b, int from, int to) {
        ValueAnimator va = ValueAnimator.ofInt(from, to);
        va.setDuration(320);
        va.setInterpolator(new OvershootInterpolator(2f));
        va.addUpdateListener(an -> b.setCornerRadius(Math.max(0, (Integer) an.getAnimatedValue())));
        va.start();
    }

    private void bounce() {
        View v = mode == 1 ? tvToast : mode == 2 ? splashArea : mode == 3 ? loginArea : pvCard;
        v.setScaleX(0.94f);
        v.setScaleY(0.94f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(420)
                .setInterpolator(new OvershootInterpolator(3f)).start();
    }

    // ================================================================== preview

    private GradientDrawable shape(int color, float[] radiiDp, float strokeDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        float[] px = new float[radiiDp.length];
        for (int k = 0; k < px.length; k++) px[k] = radiiDp[k] * density;
        g.setCornerRadii(px);
        if (strokeDp > 0) g.setStroke(Math.round(strokeDp * density), strokeColor);
        return g;
    }

    private static int blend(int a, int b, float t) {
        float s = 1f - t;
        return Color.rgb(
                Math.round(Color.red(a) * s + Color.red(b) * t),
                Math.round(Color.green(a) * s + Color.green(b) * t),
                Math.round(Color.blue(a) * s + Color.blue(b) * t));
    }

    private void refreshPreview() {
        if (!ready) return;
        switch (mode) {
            case 1: refreshToastPreview(); break;
            case 2: refreshSplashPreview(); break;
            case 3: refreshLoginPreview(); break;
            default: refreshDialogPreview();
        }
    }

    private void refreshDialogPreview() {
        // fundo escurecido como no app alvo
        previewFrame.setCardBackgroundColor(blend(PREVIEW_BG, Color.BLACK, cfg.dimPercent / 100f * 0.8f));

        pvCard.setBackground(shape(cfg.backgroundColor, cfg.radiiDp(), cfg.strokeWidth, cfg.strokeColor));
        int pad = dp(cfg.padding);
        int half = pad / 2;
        boolean textButtons = cfg.buttonStyle == DialogConfig.BUTTON_TEXT;
        pvCard.setPadding(pad, pad, pad, textButtons ? half : pad);

        int avail = previewArea.getWidth() - previewArea.getPaddingLeft() - previewArea.getPaddingRight();
        if (avail > 0) {
            ViewGroup.LayoutParams lp = pvCard.getLayoutParams();
            lp.width = Math.round(avail * Math.max(50, Math.min(100, cfg.widthPercent)) / 100f);
            pvCard.setLayoutParams(lp);
        }

        pvTitle.setText(cfg.title);
        pvTitle.setTextColor(cfg.titleColor);
        pvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, cfg.titleSize);
        pvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        pvTitle.setGravity(DialogConfig.textGravity(cfg.titleAlign));
        pvTitle.setPadding(0, 0, 0, half);
        pvTitle.setVisibility(cfg.title.length() == 0 ? View.GONE : View.VISIBLE);

        pvMessage.setText(cfg.message);
        pvMessage.setTextColor(cfg.messageColor);
        pvMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, cfg.messageSize);
        pvMessage.setGravity(DialogConfig.textGravity(cfg.messageAlign));
        pvMessage.setPadding(0, 0, 0, half);
        pvMessage.setVisibility(cfg.message.length() == 0 ? View.GONE : View.VISIBLE);

        pvButtons.setGravity(DialogConfig.textGravity(cfg.buttonAlign));
        styleButton(pvNegative, cfg.negativeText, cfg.negativeColor, false);
        styleButton(pvPositive, cfg.positiveText, cfg.positiveColor,
                cfg.negativeText.length() > 0);
    }

    private void styleButton(TextView b, String text, int color, boolean spaced) {
        b.setText(text);
        b.setVisibility(text.length() == 0 ? View.GONE : View.VISIBLE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, cfg.buttonSize);
        int h = dp(cfg.buttonStyle == DialogConfig.BUTTON_TEXT ? 10 : 20), v = dp(10);
        b.setPadding(h, v, h, v);
        if (cfg.buttonStyle == DialogConfig.BUTTON_TEXT) {
            b.setBackground(null);
            b.setTextColor(color);
        } else {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(cfg.buttonCorner * density);
            if (cfg.buttonStyle == DialogConfig.BUTTON_FILLED) {
                g.setColor(color);
                b.setTextColor(cfg.backgroundColor | 0xFF000000);
            } else {
                g.setColor(Color.TRANSPARENT);
                g.setStroke(Math.round(1.5f * density), color);
                b.setTextColor(color);
            }
            b.setBackground(g);
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
        lp.leftMargin = spaced ? dp(cfg.buttonSpacing) : 0;
        b.setLayoutParams(lp);
    }

    private void refreshToastPreview() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(tcfg.backgroundColor);
        g.setCornerRadius(tcfg.cornerRadius * density);
        if (tcfg.strokeWidth > 0) g.setStroke(Math.round(tcfg.strokeWidth * density), tcfg.strokeColor);
        tvToast.setBackground(g);

        tvToast.setText(tcfg.text);
        tvToast.setTextColor(tcfg.textColor);
        tvToast.setTextSize(TypedValue.COMPLEX_UNIT_SP, tcfg.textSize);
        tvToast.setGravity(DialogConfig.textGravity(tcfg.textAlign));
        int ph = dp(tcfg.paddingH), pv = dp(tcfg.paddingV);
        tvToast.setPadding(ph, pv, ph, pv);

        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) tvToast.getLayoutParams();
        int gy;
        switch (tcfg.gravity) {
            case ToastConfig.GRAV_TOP: gy = Gravity.TOP | Gravity.CENTER_HORIZONTAL; break;
            case ToastConfig.GRAV_CENTER: gy = Gravity.CENTER; break;
            default: gy = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        }
        lp.gravity = gy;
        tvToast.setLayoutParams(lp);
    }

    private void refreshSplashPreview() {
        splashArea.removeAllViews();
        GradientDrawable bg = new GradientDrawable();
        if (scfg.gradient) {
            GradientDrawable.Orientation o = scfg.gradientOrientation == 1 ? GradientDrawable.Orientation.LEFT_RIGHT
                    : scfg.gradientOrientation == 2 ? GradientDrawable.Orientation.TL_BR
                    : GradientDrawable.Orientation.TOP_BOTTOM;
            bg.setOrientation(o);
            bg.setColors(new int[]{scfg.backgroundColor, scfg.backgroundColor2});
        } else {
            bg.setColor(scfg.backgroundColor);
        }
        splashArea.setBackground(bg);

        // molde decorativo (Expressive) atras do conteudo
        if (scfg.bgDecor != 0) {
            ImageView decor = new ImageView(this);
            decor.setImageBitmap(decorBitmap(scfg.bgDecor, 520, 640));
            decor.setScaleType(ImageView.ScaleType.CENTER_CROP);
            splashArea.addView(decor, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);

        // icone central
        if (scfg.centerMode == 3 && scfg.hasImage) {
            Bitmap bmp = BitmapFactory.decodeFile(splashImageFile().getAbsolutePath());
            if (bmp != null) {
                ImageView iv = new ImageView(this);
                iv.setImageBitmap(bmp);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                int sz = dp(scfg.imageSize);
                box.addView(iv, new LinearLayout.LayoutParams(sz, sz));
            }
        } else if (scfg.centerMode == 1 || scfg.centerMode == 2) {
            TextView em = new TextView(this);
            em.setText(scfg.emoji);
            em.setTextSize(TypedValue.COMPLEX_UNIT_SP, scfg.emojiSize);
            em.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams elp;
            if (scfg.centerMode == 2) {
                GradientDrawable badge = new GradientDrawable();
                badge.setColor(scfg.badgeColor);
                badge.setCornerRadius(scfg.badgeCorner * density);
                em.setBackground(badge);
                int b = dp(scfg.badgeSize);
                elp = new LinearLayout.LayoutParams(b, b);
            } else {
                elp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            box.addView(em, elp);
        }

        if (scfg.title.length() > 0) {
            TextView t = new TextView(this);
            t.setText(scfg.title);
            t.setTextColor(scfg.titleColor);
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, scfg.titleSize);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(scfg.centerMode == 0 ? 0 : 16);
            box.addView(t, lp);
        }

        if (scfg.subtitle.length() > 0) {
            TextView s = new TextView(this);
            s.setText(scfg.subtitle);
            s.setTextColor(scfg.subtitleColor);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, scfg.subtitleSize);
            s.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(8);
            box.addView(s, lp);
        }

        if (scfg.progressMode == 3) {
            // ondulado (Expressive): onda rolando
            FrameLayout clip = new FrameLayout(this);
            clip.setClipChildren(true);
            ImageView wv = new ImageView(this);
            wv.setImageBitmap(waveBitmap(scfg.progressColor, 440, 44));
            wv.setScaleType(ImageView.ScaleType.FIT_XY);
            clip.addView(wv, new FrameLayout.LayoutParams(dp(440), dp(22)));
            android.view.animation.TranslateAnimation an = new android.view.animation.TranslateAnimation(
                    0, -dp(220), 0, 0);
            an.setRepeatCount(android.view.animation.Animation.INFINITE);
            an.setDuration(1200);
            an.setInterpolator(new android.view.animation.LinearInterpolator());
            wv.startAnimation(an);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(220), dp(22));
            lp.topMargin = dp(18);
            box.addView(clip, lp);
        } else if (scfg.progressMode != 0) {
            ProgressBar pb = scfg.progressMode == 2
                    ? new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
                    : new ProgressBar(this);
            if (scfg.progressMode == 2) pb.setIndeterminate(true);
            pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(scfg.progressColor));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    scfg.progressMode == 2 ? dp(160) : ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(18);
            box.addView(pb, lp);
        }

        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.CENTER;
        splashArea.addView(box, blp);

        if (scfg.footerText.length() > 0) {
            TextView f = new TextView(this);
            f.setText(scfg.footerText);
            f.setTextColor(scfg.footerColor);
            f.setTextSize(TypedValue.COMPLEX_UNIT_SP, scfg.footerSize);
            f.setGravity(Gravity.CENTER);
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            flp.bottomMargin = dp(16);
            splashArea.addView(f, flp);
        }
    }

    private void refreshLoginPreview() {
        loginArea.removeAllViews();
        GradientDrawable bg = new GradientDrawable();
        if (lcfg.gradient) bg.setColors(new int[]{lcfg.backgroundColor, lcfg.backgroundColor2});
        else bg.setColor(lcfg.backgroundColor);
        loginArea.setBackground(bg);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        int pad = dp(20);
        box.setPadding(pad, pad, pad, pad);

        TextView t = new TextView(this);
        t.setText(lcfg.title);
        t.setTextColor(lcfg.titleColor);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, lcfg.titleSize);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        box.addView(t);

        box.addView(fieldMock(lcfg.userHint));
        box.addView(fieldMock(lcfg.passHint));

        TextView btn = new TextView(this);
        btn.setText(lcfg.buttonText);
        btn.setTextColor(lcfg.buttonTextColor);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bd = new GradientDrawable();
        bd.setColor(lcfg.buttonColor);
        bd.setCornerRadius(lcfg.buttonCorner * density);
        btn.setBackground(bd);
        int bp = dp(12);
        btn.setPadding(bp, bp, bp, bp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(14);
        box.addView(btn, blp);

        loginArea.addView(box, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private View fieldMock(String hint) {
        TextView f = new TextView(this);
        f.setText(hint);
        f.setTextColor(lcfg.hintColor);
        GradientDrawable d = new GradientDrawable();
        d.setColor(lcfg.fieldBgColor);
        d.setCornerRadius(lcfg.fieldCorner * density);
        f.setBackground(d);
        int p = dp(12);
        f.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        f.setLayoutParams(lp);
        return f;
    }

    // ================================================================== cores

    static String toHex(int color) {
        return String.format("#%08X", color);
    }

    /** Aceita "#RGB", "#RRGGBB" ou "#AARRGGBB" (com ou sem #). Retorna null se invalido. */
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

    private void showColorPicker(final TextInputEditText target) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        final ColorPickerView picker = new ColorPickerView(this);
        Integer start = parseColor(String.valueOf(target.getText()));
        picker.setColor(start != null ? start : Color.BLACK);
        box.addView(picker, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView hex = new TextView(this);
        hex.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        hex.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        hex.setGravity(Gravity.CENTER);
        hex.setPadding(dp(16), dp(10), dp(16), dp(10));
        final GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(100));
        hex.setBackground(pill);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = dp(8);
        box.addView(hex, hp);

        ColorPickerView.OnColorChangedListener upd = color -> {
            hex.setText(toHex(color));
            pill.setColor(color | 0xFF000000);
            hex.setTextColor(luminance(color) > 0.5f ? Color.BLACK : Color.WHITE);
        };
        upd.onColorChanged(picker.getColor());
        picker.setOnColorChangedListener(upd);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Escolher cor")
                .setView(box)
                .setPositiveButton("Selecionar", (d, w) -> target.setText(toHex(picker.getColor())))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private static float luminance(int c) {
        return (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f;
    }

    // ================================================================== exportar

    private String validate() {
        if (cfg.title.trim().length() == 0 && cfg.message.trim().length() == 0)
            return "Preencha o título ou a mensagem";
        if (cfg.positiveText.trim().length() == 0 && cfg.negativeText.trim().length() == 0)
            return "Preencha o texto de pelo menos um botão";
        if (cfg.positiveText.trim().length() > 0 && cfg.url.trim().length() == 0)
            return "Preencha a URL do botão positivo";
        return null;
    }

    private String validateToast() {
        if (tcfg.text.trim().length() == 0) return "Preencha o texto do toast";
        return null;
    }

    private String validateSplash() {
        if (scfg.title.trim().length() == 0 && scfg.subtitle.trim().length() == 0)
            return "Preencha o título ou o subtítulo";
        return null;
    }

    private String validateLogin() {
        if (lcfg.buttonText.trim().length() == 0) return "Preencha o texto do botão";
        return null;
    }

    private static String stamp() {
        return Long.toString(System.currentTimeMillis() / 1000L);
    }

    private static byte[] readFile(File f) throws java.io.IOException {
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toByteArray();
    }

    private void export(final boolean patch) {
        String err = mode == 0 ? validate() : mode == 1 ? validateToast()
                : mode == 2 ? validateSplash() : validateLogin();
        if (err != null) {
            Toast.makeText(this, err, Toast.LENGTH_SHORT).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 28
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingSave = () -> export(patch);
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
            return;
        }
        try {
            byte[] data;
            String name;
            if (mode == 0) {
                Prefs.save(this, cfg);
                SmaliGenerator gen = new SmaliGenerator(cfg);
                data = patch ? gen.buildPatch() : gen.buildZip();
                name = (patch ? "Dialog_Patch_" : "Dialog_Zip_") + stamp() + ".zip";
            } else if (mode == 1) {
                Prefs.saveToast(this, tcfg);
                ToastSmali gen = new ToastSmali(tcfg);
                data = patch ? gen.buildPatch() : gen.buildZip();
                name = (patch ? "Toast_Patch_" : "Toast_Zip_") + stamp() + ".zip";
            } else if (mode == 2) {
                Prefs.save(this, "splash_maker_config", scfg);
                byte[] img = (scfg.centerMode == 3 && scfg.hasImage && splashImageFile().exists())
                        ? readFile(splashImageFile()) : null;
                byte[] decorB = scfg.bgDecor != 0 ? png(decorBitmap(scfg.bgDecor, 720, 1280)) : null;
                byte[] waveB = scfg.progressMode == 3 ? png(waveBitmap(scfg.progressColor, 880, 48)) : null;
                SplashSmali gen = new SplashSmali(scfg, img, decorB, waveB);
                data = patch ? gen.buildPatch() : gen.buildZip();
                name = (patch ? "Splash_Patch_" : "Splash_Zip_") + stamp() + ".zip";
            } else {
                Prefs.save(this, "login_maker_config", lcfg);
                LoginSmali gen = new LoginSmali(lcfg);
                data = patch ? gen.buildPatch() : gen.buildZip();
                name = (patch ? "Login_Patch_" : "Login_Zip_") + stamp() + ".zip";
            }
            String where = Exporter.save(this, name, data);
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Arquivo salvo")
                    .setMessage(where + "\n\n" + (patch
                            ? "Abra no APK Editor → Patch."
                            : "Leia o hook.txt dentro do zip."))
                    .setPositiveButton("OK", null)
                    .show();
        } catch (Exception ex) {
            Toast.makeText(this, "Erro: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            if (pendingSave != null) pendingSave.run();
        } else {
            Toast.makeText(this, "Permita o acesso ao armazenamento", Toast.LENGTH_SHORT).show();
        }
        pendingSave = null;
    }
}
