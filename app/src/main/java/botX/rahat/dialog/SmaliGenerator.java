package botX.rahat.dialog;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Gera o codigo smali que mostra o dialog dentro de outro APK,
 * no mesmo formato do original: smali/botX/OoOo.smali + OoOo$1.smali,
 * hook.txt (linha para colar no onCreate) e patch.txt (APK Editor).
 */
public class SmaliGenerator {

    public static final String PKG = "botX";
    public static final String CLS = "OoOo";
    public static final String TYPE = "L" + PKG + "/" + CLS + ";";
    public static final String LISTENER = "L" + PKG + "/" + CLS + "$1;";
    public static final String HOOK =
            "invoke-static {p0}, " + TYPE + "->Show(Landroid/content/Context;)V";

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final DialogConfig c;
    private final StringBuilder sb = new StringBuilder();

    public SmaliGenerator(DialogConfig config) {
        this.c = config;
    }

    // ------------------------------------------------------------------ helpers

    private void l(String s) {
        sb.append(s).append('\n');
    }

    private void i(String s) {
        sb.append("    ").append(s).append('\n');
    }

    /** Escapa uma string Java para literal smali. */
    static String esc(String s) {
        StringBuilder o = new StringBuilder();
        for (int k = 0; k < s.length(); k++) {
            char ch = s.charAt(k);
            switch (ch) {
                case '\\': o.append("\\\\"); break;
                case '"':  o.append("\\\""); break;
                case '\n': o.append("\\n"); break;
                case '\r': o.append("\\r"); break;
                case '\t': o.append("\\t"); break;
                default:
                    if (ch < 0x20 || ch > 0x7e) {
                        o.append(String.format("\\u%04x", (int) ch));
                    } else {
                        o.append(ch);
                    }
            }
        }
        return o.toString();
    }

    /** Literal inteiro com sinal, aceito por "const vX, ...". */
    static String intLit(int v) {
        if (v == Integer.MIN_VALUE) return "-0x80000000";
        return v < 0 ? "-0x" + Integer.toHexString(-v) : "0x" + Integer.toHexString(v);
    }

    /** Bits de um float para "const vX, ...". */
    static String floatLit(float f) {
        return "0x" + Integer.toHexString(Float.floatToIntBits(f)) + "    # " + f + "f";
    }

    // Registradores do Show(): p0 = v15 (Context)
    //  v0 dialog | v1 layout raiz | v2 density (float, fixo) | v3 padding px | v7 padding/2
    //  v8 linha de botoes | v9 DisplayMetrics | v4..v6, v10..v14 temporarios

    /** reg = dp * density (float). */
    private void dpFloat(String reg, float dp) {
        i("const " + reg + ", " + floatLit(dp));
        i("mul-float/2addr " + reg + ", v2");
    }

    /** reg = (int) (dp * density). */
    private void dpInt(String reg, float dp) {
        dpFloat(reg, dp);
        i("float-to-int " + reg + ", " + reg);
    }

    // ------------------------------------------------------------------ OoOo.smali

    public String mainSmali() {
        sb.setLength(0);
        int prefId = (c.title + "|" + c.message).hashCode() & 0x7fffffff;

        l(".class public " + TYPE);
        l(".super Ljava/lang/Object;");
        l(".source \"" + CLS + ".java\"");
        l("");
        l("# Gerado por Dialog Maker x64");
        l("");
        l(".method public constructor <init>()V");
        i(".registers 1");
        i("invoke-direct {p0}, Ljava/lang/Object;-><init>()V");
        i("return-void");
        l(".end method");
        l("");
        l(".method public static Show(Landroid/content/Context;)V");
        i(".registers 16");
        l("");
        i(":try_start_0");
        // ---- contador de exibicoes
        i("const-string v0, \"botx_dialog_maker\"");
        i("const/4 v1, 0x0");
        i("invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;");
        i("move-result-object v0");
        i("const-string v2, \"show_" + prefId + "\"");
        i("invoke-interface {v0, v2, v1}, Landroid/content/SharedPreferences;->getInt(Ljava/lang/String;I)I");
        i("move-result v3");
        i("const v4, " + intLit(Math.max(0, c.showTimes)));
        i("if-lez v4, :cond_show");
        i("if-ge v3, v4, :cond_end");
        l("");
        i(":cond_show");
        i("add-int/lit8 v3, v3, 0x1");
        i("invoke-interface {v0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;");
        i("move-result-object v0");
        i("invoke-interface {v0, v2, v3}, Landroid/content/SharedPreferences$Editor;->putInt(Ljava/lang/String;I)Landroid/content/SharedPreferences$Editor;");
        i("move-result-object v0");
        i("invoke-interface {v0}, Landroid/content/SharedPreferences$Editor;->apply()V");
        l("");
        // ---- metricas
        i("invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;");
        i("move-result-object v9");
        i("invoke-virtual {v9}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;");
        i("move-result-object v9");
        i("iget v2, v9, Landroid/util/DisplayMetrics;->density:F");
        dpInt("v3", c.padding);
        i("div-int/lit8 v7, v3, 0x2");
        l("");
        // ---- Dialog
        i("new-instance v0, Landroid/app/Dialog;");
        i("invoke-direct {v0, p0}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v0, v4}, Landroid/app/Dialog;->requestWindowFeature(I)Z");
        i("const/4 v4, " + (c.cancelable ? "0x1" : "0x0"));
        i("invoke-virtual {v0, v4}, Landroid/app/Dialog;->setCancelable(Z)V");
        l("");
        // ---- layout raiz
        i("new-instance v1, Landroid/widget/LinearLayout;");
        i("invoke-direct {v1, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setOrientation(I)V");
        String bottom = c.buttonStyle == DialogConfig.BUTTON_TEXT ? "v7" : "v3";
        i("invoke-virtual {v1, v3, v3, v3, " + bottom + "}, Landroid/widget/LinearLayout;->setPadding(IIII)V");
        // fundo com cantos individuais e borda
        i("new-instance v4, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v4}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        i("const v5, " + intLit(c.backgroundColor));
        i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
        i("const/16 v10, 0x8");
        i("new-array v10, v10, [F");
        float[] radii = c.radiiDp();
        for (int k = 0; k < 8; k++) {
            dpFloat("v12", radii[k]);
            i("const/4 v11, 0x" + k);
            i("aput v12, v10, v11");
        }
        i("invoke-virtual {v4, v10}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadii([F)V");
        if (c.strokeWidth > 0) {
            dpInt("v12", c.strokeWidth);
            i("const v13, " + intLit(c.strokeColor));
            i("invoke-virtual {v4, v12, v13}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V");
        }
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        l("");

        if (c.title.length() > 0) {
            textView(c.title, c.titleColor, c.titleSize, true, DialogConfig.textGravity(c.titleAlign));
        }
        if (c.message.length() > 0) {
            textView(c.message, c.messageColor, c.messageSize, false, DialogConfig.textGravity(c.messageAlign));
        }

        // ---- linha de botoes (v8); v13 = padding horizontal, v14 = vertical
        i("new-instance v8, Landroid/widget/LinearLayout;");
        i("invoke-direct {v8, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x0");
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->setOrientation(I)V");
        i("const v4, " + intLit(DialogConfig.textGravity(c.buttonAlign)));
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->setGravity(I)V");
        i("const/4 v5, -0x1");
        i("const/4 v6, -0x2");
        i("invoke-virtual {v1, v8, v5, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;II)V");
        dpInt("v13", c.buttonStyle == DialogConfig.BUTTON_TEXT ? 10 : 20);
        dpInt("v14", 10);
        l("");
        boolean first = true;
        if (c.negativeText.length() > 0) {
            button(c.negativeText, c.negativeColor, "", first);
            first = false;
        }
        if (c.positiveText.length() > 0) button(c.positiveText, c.positiveColor, c.url.trim(), first);

        // ---- mostrar
        i("invoke-virtual {v0, v1}, Landroid/app/Dialog;->setContentView(Landroid/view/View;)V");
        i("invoke-virtual {v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;");
        i("move-result-object v4");
        i("new-instance v5, Landroid/graphics/drawable/ColorDrawable;");
        i("const/4 v6, 0x0");
        i("invoke-direct {v5, v6}, Landroid/graphics/drawable/ColorDrawable;-><init>(I)V");
        i("invoke-virtual {v4, v5}, Landroid/view/Window;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        i("invoke-virtual {v0}, Landroid/app/Dialog;->show()V");
        i("iget v5, v9, Landroid/util/DisplayMetrics;->widthPixels:I");
        i("mul-int/lit8 v5, v5, " + intLit(Math.max(30, Math.min(100, c.widthPercent))));
        i("div-int/lit8 v5, v5, 0x64");
        i("const/4 v6, -0x2");
        i("invoke-virtual {v4, v5, v6}, Landroid/view/Window;->setLayout(II)V");
        i("const v12, " + floatLit(Math.max(0, Math.min(100, c.dimPercent)) / 100f));
        i("invoke-virtual {v4, v12}, Landroid/view/Window;->setDimAmount(F)V");
        i(":try_end_0");
        i(".catch Ljava/lang/Throwable; {:try_start_0 .. :try_end_0} :catch_0");
        l("");
        i(":cond_end");
        i("return-void");
        l("");
        i(":catch_0");
        i("move-exception v0");
        i("return-void");
        l(".end method");
        return sb.toString();
    }

    private void textView(String text, int color, float sizeSp, boolean bold, int gravity) {
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + esc(text) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v5, " + intLit(color));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const v6, " + floatLit(sizeSp));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        if (bold) {
            i("sget-object v5, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;");
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V");
        }
        i("const v5, " + intLit(gravity));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
        i("const/4 v5, 0x0");
        i("invoke-virtual {v4, v5, v5, v5, v7}, Landroid/widget/TextView;->setPadding(IIII)V");
        i("const/4 v5, -0x1");
        i("const/4 v6, -0x2");
        i("invoke-virtual {v1, v4, v5, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;II)V");
        l("");
    }

    private void button(String text, int color, String url, boolean first) {
        int style = c.buttonStyle;
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + esc(text) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        // preenchido: texto na cor do fundo do dialog; demais: texto na cor do botao
        int textColor = style == DialogConfig.BUTTON_FILLED ? (c.backgroundColor | 0xFF000000) : color;
        i("const v5, " + intLit(textColor));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const v6, " + floatLit(c.buttonSize));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("sget-object v5, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V");
        i("const/16 v5, 0x11");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
        i("invoke-virtual {v4, v13, v14, v13, v14}, Landroid/widget/TextView;->setPadding(IIII)V");
        if (style != DialogConfig.BUTTON_TEXT) {
            i("new-instance v5, Landroid/graphics/drawable/GradientDrawable;");
            i("invoke-direct {v5}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
            i("const v6, " + intLit(style == DialogConfig.BUTTON_FILLED ? color : 0));
            i("invoke-virtual {v5, v6}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
            dpFloat("v12", c.buttonCorner);
            i("invoke-virtual {v5, v12}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V");
            if (style == DialogConfig.BUTTON_OUTLINED) {
                dpInt("v12", 1.5f);
                i("const v6, " + intLit(color));
                i("invoke-virtual {v5, v12, v6}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V");
            }
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        }
        i("new-instance v5, " + LISTENER);
        i("const-string v6, \"" + esc(url) + "\"");
        i("invoke-direct {v5, v0, v6, p0}, " + LISTENER
                + "-><init>(Landroid/app/Dialog;Ljava/lang/String;Landroid/content/Context;)V");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setOnClickListener(Landroid/view/View$OnClickListener;)V");
        i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
        i("const/4 v6, -0x2");
        i("invoke-direct {v5, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        if (!first) {
            dpInt("v12", c.buttonSpacing);
            i("iput v12, v5, Landroid/view/ViewGroup$MarginLayoutParams;->leftMargin:I");
        }
        i("invoke-virtual {v8, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    // ------------------------------------------------------------------ OoOo$1.smali

    public String listenerSmali() {
        sb.setLength(0);
        l(".class final " + LISTENER);
        l(".super Ljava/lang/Object;");
        l(".source \"" + CLS + ".java\"");
        l("");
        l(".implements Landroid/view/View$OnClickListener;");
        l("");
        l(".field final a:Landroid/app/Dialog;");
        l(".field final b:Ljava/lang/String;");
        l(".field final c:Landroid/content/Context;");
        l("");
        l(".method constructor <init>(Landroid/app/Dialog;Ljava/lang/String;Landroid/content/Context;)V");
        i(".registers 4");
        i("invoke-direct {p0}, Ljava/lang/Object;-><init>()V");
        i("iput-object p1, p0, " + LISTENER + "->a:Landroid/app/Dialog;");
        i("iput-object p2, p0, " + LISTENER + "->b:Ljava/lang/String;");
        i("iput-object p3, p0, " + LISTENER + "->c:Landroid/content/Context;");
        i("return-void");
        l(".end method");
        l("");
        l(".method public onClick(Landroid/view/View;)V");
        i(".registers 5");
        i(":try_start_0");
        i("iget-object v0, p0, " + LISTENER + "->a:Landroid/app/Dialog;");
        i("invoke-virtual {v0}, Landroid/app/Dialog;->dismiss()V");
        i("iget-object v0, p0, " + LISTENER + "->b:Ljava/lang/String;");
        i("invoke-virtual {v0}, Ljava/lang/String;->length()I");
        i("move-result v1");
        i("if-eqz v1, :cond_end");
        i("new-instance v1, Landroid/content/Intent;");
        i("const-string v2, \"android.intent.action.VIEW\"");
        i("invoke-static {v0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;");
        i("move-result-object v0");
        i("invoke-direct {v1, v2, v0}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V");
        i("const/high16 v0, 0x10000000");
        i("invoke-virtual {v1, v0}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;");
        i("iget-object v0, p0, " + LISTENER + "->c:Landroid/content/Context;");
        i("invoke-virtual {v0, v1}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V");
        i(":try_end_0");
        i(".catch Ljava/lang/Throwable; {:try_start_0 .. :try_end_0} :catch_0");
        l("");
        i(":cond_end");
        i("return-void");
        l("");
        i(":catch_0");
        i("move-exception v0");
        i("return-void");
        l(".end method");
        return sb.toString();
    }

    // ------------------------------------------------------------------ textos

    public String hookTxt() {
        return "Dialog Maker x64 - como aplicar manualmente\n"
                + "==========================================\n\n"
                + "1) Descompile o APK alvo (MT Manager, APK Editor, apktool...).\n"
                + "2) Copie a pasta smali/" + PKG + "/ deste zip para a pasta smali\n"
                + "   do APK (pode ser smali, smali_classes2, ...).\n"
                + "3) Abra a Activity principal (LAUNCHER) e, no metodo onCreate,\n"
                + "   logo depois da linha:\n"
                + "       invoke-super {p0, p1}, ...->onCreate(Landroid/os/Bundle;)V\n"
                + "   cole a linha:\n\n"
                + "       " + HOOK + "\n\n"
                + "4) Recompile e assine o APK.\n";
    }

    public String patchTxt() {
        return "[MIN_ENGINE_VER]\n1\n\n"
                + "[AUTHOR]\nDialog Maker x64\n\n"
                + "[PACKAGE]\n*\n\n"
                + "# Chama o dialog no onCreate da Activity principal\n"
                + "[MATCH_REPLACE]\n"
                + "TARGET:\n[LAUNCHER_ACTIVITIES]\n"
                + "MATCH:\n"
                + "(invoke-super \\{p0, p1\\}, L[^;]+;->onCreate\\(Landroid/os/Bundle;\\)V)\n"
                + "REGEX:\ntrue\n"
                + "REPLACE:\n${GROUP1}\n\n    " + HOOK + "\n"
                + "[/MATCH_REPLACE]\n\n"
                + "# Adiciona as classes do dialog\n"
                + "[ADD_FILES]\n"
                + "TARGET:\nsmali\n"
                + "EXTRACT:\ntrue\n"
                + "SOURCE:\nsmali.zip\n"
                + "[/ADD_FILES]\n";
    }

    // ------------------------------------------------------------------ zips

    /** Zip simples: smali/botX/*.smali + hook.txt (o "Make Zip File" original). */
    public byte[] buildZip() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        put(zos, "smali/" + PKG + "/" + CLS + ".smali", mainSmali());
        put(zos, "smali/" + PKG + "/" + CLS + "$1.smali", listenerSmali());
        put(zos, "hook.txt", hookTxt());
        zos.close();
        return bos.toByteArray();
    }

    /** Patch do APK Editor: patch.txt + smali.zip (o "Make Patch File" original). */
    public byte[] buildPatch() throws IOException {
        ByteArrayOutputStream inner = new ByteArrayOutputStream();
        ZipOutputStream iz = new ZipOutputStream(inner);
        put(iz, PKG + "/" + CLS + ".smali", mainSmali());
        put(iz, PKG + "/" + CLS + "$1.smali", listenerSmali());
        iz.close();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        put(zos, "patch.txt", patchTxt());
        zos.putNextEntry(new ZipEntry("smali.zip"));
        zos.write(inner.toByteArray());
        zos.closeEntry();
        zos.close();
        return bos.toByteArray();
    }

    private static void put(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(UTF8));
        zos.closeEntry();
    }
}
