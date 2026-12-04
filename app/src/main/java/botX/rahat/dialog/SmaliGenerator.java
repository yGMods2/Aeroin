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
        i(".registers 13");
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
        // ---- metricas: v9 = DisplayMetrics, v3 = 20dp, v7 = 10dp
        i("invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;");
        i("move-result-object v9");
        i("invoke-virtual {v9}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;");
        i("move-result-object v9");
        i("iget v2, v9, Landroid/util/DisplayMetrics;->density:F");
        i("const/high16 v3, 0x41a00000    # 20.0f");
        i("mul-float/2addr v3, v2");
        i("float-to-int v3, v3");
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
        // ---- layout raiz (v1)
        i("new-instance v1, Landroid/widget/LinearLayout;");
        i("invoke-direct {v1, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setOrientation(I)V");
        i("invoke-virtual {v1, v3, v3, v3, v7}, Landroid/widget/LinearLayout;->setPadding(IIII)V");
        i("new-instance v4, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v4}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        i("const v5, " + intLit(c.backgroundColor));
        i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
        i("int-to-float v5, v7");
        i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V");
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        l("");

        if (c.title.length() > 0) {
            textView(c.title, c.titleColor, "0x41a00000    # 20sp", true,
                    DialogConfig.textGravity(c.titleAlign));
        }
        if (c.message.length() > 0) {
            textView(c.message, c.messageColor, "0x41800000    # 16sp", false,
                    DialogConfig.textGravity(c.messageAlign));
        }

        // ---- linha de botoes (v8)
        i("new-instance v8, Landroid/widget/LinearLayout;");
        i("invoke-direct {v8, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x0");
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->setOrientation(I)V");
        i("const v4, " + intLit(DialogConfig.textGravity(c.buttonAlign)));
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->setGravity(I)V");
        i("const/4 v5, -0x1");
        i("const/4 v6, -0x2");
        i("invoke-virtual {v1, v8, v5, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;II)V");
        l("");
        if (c.negativeText.length() > 0) button(c.negativeText, c.negativeColor, "");
        if (c.positiveText.length() > 0) button(c.positiveText, c.positiveColor, c.url.trim());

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
        i("mul-int/lit8 v5, v5, 0x55");
        i("div-int/lit8 v5, v5, 0x64");
        i("const/4 v6, -0x2");
        i("invoke-virtual {v4, v5, v6}, Landroid/view/Window;->setLayout(II)V");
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

    private void textView(String text, int color, String sizeLit, boolean bold, int gravity) {
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + esc(text) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v5, " + intLit(color));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const/high16 v6, " + sizeLit);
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

    private void button(String text, int color, String url) {
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + esc(text) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v5, " + intLit(color));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const/high16 v6, 0x41700000    # 15sp");
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("sget-object v5, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V");
        i("invoke-virtual {v4, v7, v7, v7, v7}, Landroid/widget/TextView;->setPadding(IIII)V");
        i("new-instance v5, " + LISTENER);
        i("const-string v6, \"" + esc(url) + "\"");
        i("invoke-direct {v5, v0, v6, p0}, " + LISTENER
                + "-><init>(Landroid/app/Dialog;Ljava/lang/String;Landroid/content/Context;)V");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setOnClickListener(Landroid/view/View$OnClickListener;)V");
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V");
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
