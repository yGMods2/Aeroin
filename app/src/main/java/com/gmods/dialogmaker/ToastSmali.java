package com.gmods.dialogmaker;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Gera o smali que mostra um Toast personalizado dentro de outro APK:
 * smali/dmx/Tst.smali + hook.txt + patch.txt (APK Editor).
 */
public class ToastSmali {

    public static final String PKG = "dmx";
    public static final String CLS = "Tst";
    public static final String TYPE = "L" + PKG + "/" + CLS + ";";
    public static final String HOOK =
            "invoke-static {p0}, " + TYPE + "->Show(Landroid/content/Context;)V";

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final ToastConfig c;
    private final StringBuilder sb = new StringBuilder();

    public ToastSmali(ToastConfig config) {
        this.c = config;
    }

    private void l(String s) { sb.append(s).append('\n'); }
    private void i(String s) { sb.append("    ").append(s).append('\n'); }

    /** reg = dp * density (float). v2 = density. */
    private void dpFloat(String reg, float dp) {
        i("const " + reg + ", " + SmaliGenerator.floatLit(dp));
        i("mul-float/2addr " + reg + ", v2");
    }

    private void dpInt(String reg, float dp) {
        dpFloat(reg, dp);
        i("float-to-int " + reg + ", " + reg);
    }

    public String mainSmali() {
        sb.setLength(0);
        int prefId = c.text.hashCode() & 0x7fffffff;

        l(".class public " + TYPE);
        l(".super Ljava/lang/Object;");
        l(".source \"" + CLS + ".java\"");
        l("");
        l("# Gerado por Dialog Maker x64 (Toast)");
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
        i("const-string v0, \"dmx_toast_maker\"");
        i("const/4 v1, 0x0");
        i("invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;");
        i("move-result-object v0");
        i("const-string v2, \"show_" + prefId + "\"");
        i("invoke-interface {v0, v2, v1}, Landroid/content/SharedPreferences;->getInt(Ljava/lang/String;I)I");
        i("move-result v3");
        i("const v4, " + SmaliGenerator.intLit(Math.max(0, c.showTimes)));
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
        // ---- densidade
        i("invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;");
        i("move-result-object v9");
        i("invoke-virtual {v9}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;");
        i("move-result-object v9");
        i("iget v2, v9, Landroid/util/DisplayMetrics;->density:F");
        l("");
        // ---- TextView (v1)
        i("new-instance v1, Landroid/widget/TextView;");
        i("invoke-direct {v1, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v4, \"" + SmaliGenerator.esc(c.text) + "\"");
        i("invoke-virtual {v1, v4}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v4, " + SmaliGenerator.intLit(c.textColor));
        i("invoke-virtual {v1, v4}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v4, 0x2");
        i("const v5, " + SmaliGenerator.floatLit(c.textSize));
        i("invoke-virtual {v1, v4, v5}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("const v4, " + SmaliGenerator.intLit(DialogConfig.textGravity(c.textAlign)));
        i("invoke-virtual {v1, v4}, Landroid/widget/TextView;->setGravity(I)V");
        // padding
        dpInt("v3", c.paddingH);
        dpInt("v7", c.paddingV);
        i("invoke-virtual {v1, v3, v7, v3, v7}, Landroid/widget/TextView;->setPadding(IIII)V");
        // fundo arredondado
        i("new-instance v4, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v4}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        i("const v5, " + SmaliGenerator.intLit(c.backgroundColor));
        i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
        dpFloat("v12", c.cornerRadius);
        i("invoke-virtual {v4, v12}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V");
        if (c.strokeWidth > 0) {
            dpInt("v12", c.strokeWidth);
            i("const v13, " + SmaliGenerator.intLit(c.strokeColor));
            i("invoke-virtual {v4, v12, v13}, Landroid/graphics/drawable/GradientDrawable;->setStroke(II)V");
        }
        i("invoke-virtual {v1, v4}, Landroid/widget/TextView;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        l("");
        // ---- Toast (v5)
        i("new-instance v5, Landroid/widget/Toast;");
        i("invoke-direct {v5, p0}, Landroid/widget/Toast;-><init>(Landroid/content/Context;)V");
        i("const/4 v6, " + (c.duration == 1 ? "0x1" : "0x0"));
        i("invoke-virtual {v5, v6}, Landroid/widget/Toast;->setDuration(I)V");
        i("invoke-virtual {v5, v1}, Landroid/widget/Toast;->setView(Landroid/view/View;)V");
        i("const v6, " + SmaliGenerator.intLit(c.androidGravity()));
        i("const/4 v10, 0x0");
        dpInt("v11", c.yOffset);
        i("invoke-virtual {v5, v6, v10, v11}, Landroid/widget/Toast;->setGravity(III)V");
        i("invoke-virtual {v5}, Landroid/widget/Toast;->show()V");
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

    public String hookTxt() {
        return "Dialog Maker x64 - Toast personalizado (como aplicar manualmente)\n"
                + "================================================================\n\n"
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
                + "# Chama o toast no onCreate da Activity principal\n"
                + "[MATCH_REPLACE]\n"
                + "TARGET:\n[LAUNCHER_ACTIVITIES]\n"
                + "MATCH:\n"
                + "(invoke-super \\{p0, p1\\}, L[^;]+;->onCreate\\(Landroid/os/Bundle;\\)V)\n"
                + "REGEX:\ntrue\n"
                + "REPLACE:\n${GROUP1}\n\n    " + HOOK + "\n"
                + "[/MATCH_REPLACE]\n\n"
                + "# Adiciona a classe do toast\n"
                + "[ADD_FILES]\n"
                + "TARGET:\nsmali\n"
                + "EXTRACT:\ntrue\n"
                + "SOURCE:\nsmali.zip\n"
                + "[/ADD_FILES]\n";
    }

    public byte[] buildZip() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        put(zos, "smali/" + PKG + "/" + CLS + ".smali", mainSmali());
        put(zos, "hook.txt", hookTxt());
        zos.close();
        return bos.toByteArray();
    }

    public byte[] buildPatch() throws IOException {
        ByteArrayOutputStream inner = new ByteArrayOutputStream();
        ZipOutputStream iz = new ZipOutputStream(inner);
        put(iz, PKG + "/" + CLS + ".smali", mainSmali());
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
