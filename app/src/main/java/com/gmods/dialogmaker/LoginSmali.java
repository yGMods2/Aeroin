package com.gmods.dialogmaker;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Gera o smali de uma tela de login (apenas interface) mostrada em tela cheia
 * no onCreate do APK alvo. smali/dmx/Log.smali + Log$1.smali (clique do botao).
 *
 * O texto digitado nos campos NAO e lido, salvo nem enviado: o botao apenas
 * fecha a tela e, se configurada, abre uma URL. Nao e um coletor de credenciais.
 */
public class LoginSmali {

    public static final String PKG = "dmx";
    public static final String CLS = "Log";
    public static final String TYPE = "L" + PKG + "/" + CLS + ";";
    public static final String LISTENER = "L" + PKG + "/" + CLS + "$1;";
    public static final String HOOK =
            "invoke-static {p0}, " + TYPE + "->Show(Landroid/content/Context;)V";

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final LoginConfig c;
    private final StringBuilder sb = new StringBuilder();

    public LoginSmali(LoginConfig config) {
        this.c = config;
    }

    private void l(String s) { sb.append(s).append('\n'); }
    private void i(String s) { sb.append("    ").append(s).append('\n'); }

    private void dpFloat(String reg, float dp) {
        i("const " + reg + ", " + SmaliGenerator.floatLit(dp));
        i("mul-float/2addr " + reg + ", v2");
    }

    private void dpInt(String reg, float dp) {
        dpFloat(reg, dp);
        i("float-to-int " + reg + ", " + reg);
    }

    /** EditText de largura total adicionado ao root v1 (password = tipo senha). */
    private void field(String hint, boolean password) {
        i("new-instance v4, Landroid/widget/EditText;");
        i("invoke-direct {v4, p0}, Landroid/widget/EditText;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + SmaliGenerator.esc(hint) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/EditText;->setHint(Ljava/lang/CharSequence;)V");
        i("const v5, " + SmaliGenerator.intLit(c.hintColor));
        i("invoke-virtual {v4, v5}, Landroid/widget/EditText;->setHintTextColor(I)V");
        i("const v5, " + SmaliGenerator.intLit(c.fieldTextColor));
        i("invoke-virtual {v4, v5}, Landroid/widget/EditText;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const v6, " + SmaliGenerator.floatLit(15f));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/EditText;->setTextSize(IF)V");
        if (password) {
            i("const/16 v5, 0x81");
            i("invoke-virtual {v4, v5}, Landroid/widget/EditText;->setInputType(I)V");
        }
        i("new-instance v5, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v5}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        i("const v6, " + SmaliGenerator.intLit(c.fieldBgColor));
        i("invoke-virtual {v5, v6}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
        dpFloat("v12", c.fieldCorner);
        i("invoke-virtual {v5, v12}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V");
        i("invoke-virtual {v4, v5}, Landroid/widget/EditText;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        dpInt("v12", 14);
        dpInt("v13", 12);
        i("invoke-virtual {v4, v12, v13, v12, v13}, Landroid/widget/EditText;->setPadding(IIII)V");
        i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
        i("const/4 v6, -0x1");
        i("const/4 v10, -0x2");
        i("invoke-direct {v5, v6, v10}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        dpInt("v12", 12);
        i("iput v12, v5, Landroid/view/ViewGroup$MarginLayoutParams;->topMargin:I");
        i("invoke-virtual {v1, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    public String mainSmali() {
        sb.setLength(0);
        int prefId = (c.title + "|" + c.buttonText).hashCode() & 0x7fffffff;

        l(".class public " + TYPE);
        l(".super Ljava/lang/Object;");
        l(".source \"" + CLS + ".java\"");
        l("");
        l("# Gerado por Dialog Maker x64 (Login - apenas UI)");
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
        // contador
        i("const-string v0, \"dmx_login_maker\"");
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
        // densidade
        i("invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;");
        i("move-result-object v9");
        i("invoke-virtual {v9}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;");
        i("move-result-object v9");
        i("iget v2, v9, Landroid/util/DisplayMetrics;->density:F");
        l("");
        // Dialog (criado antes para o listener do botao receber a referencia em v0)
        i("new-instance v0, Landroid/app/Dialog;");
        i("invoke-direct {v0, p0}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v0, v4}, Landroid/app/Dialog;->requestWindowFeature(I)Z");
        i("const/4 v4, " + (c.cancelable ? "0x1" : "0x0"));
        i("invoke-virtual {v0, v4}, Landroid/app/Dialog;->setCancelable(Z)V");
        l("");
        // root LinearLayout vertical
        i("new-instance v1, Landroid/widget/LinearLayout;");
        i("invoke-direct {v1, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setOrientation(I)V");
        i("const/16 v4, 0x11");
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setGravity(I)V");
        dpInt("v3", 28);
        i("invoke-virtual {v1, v3, v3, v3, v3}, Landroid/widget/LinearLayout;->setPadding(IIII)V");
        // fundo
        i("new-instance v4, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v4}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        if (c.gradient) {
            i("const/4 v5, 0x2");
            i("new-array v5, v5, [I");
            i("const/4 v6, 0x0");
            i("const v10, " + SmaliGenerator.intLit(c.backgroundColor));
            i("aput v10, v5, v6");
            i("const/4 v6, 0x1");
            i("const v10, " + SmaliGenerator.intLit(c.backgroundColor2));
            i("aput v10, v5, v6");
            i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setColors([I)V");
        } else {
            i("const v5, " + SmaliGenerator.intLit(c.backgroundColor));
            i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
        }
        i("invoke-virtual {v1, v4}, Landroid/widget/LinearLayout;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        l("");
        // titulo
        if (c.title.length() > 0) {
            i("new-instance v4, Landroid/widget/TextView;");
            i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
            i("const-string v5, \"" + SmaliGenerator.esc(c.title) + "\"");
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
            i("const v5, " + SmaliGenerator.intLit(c.titleColor));
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
            i("const/4 v5, 0x2");
            i("const v6, " + SmaliGenerator.floatLit(c.titleSize));
            i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
            i("const/16 v5, 0x11");
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
            i("sget-object v5, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;");
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V");
            i("const/4 v5, -0x2");
            i("invoke-virtual {v1, v4, v5, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;II)V");
            l("");
        }
        // campos (sem leitura do conteudo)
        field(c.userHint, false);
        field(c.passHint, true);

        // botao (pill) com listener que apenas fecha (+ url opcional)
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + SmaliGenerator.esc(c.buttonText) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v5, " + SmaliGenerator.intLit(c.buttonTextColor));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const v6, " + SmaliGenerator.floatLit(16f));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("const/16 v5, 0x11");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
        i("sget-object v5, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V");
        i("new-instance v5, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v5}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        i("const v6, " + SmaliGenerator.intLit(c.buttonColor));
        i("invoke-virtual {v5, v6}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
        dpFloat("v12", c.buttonCorner);
        i("invoke-virtual {v5, v12}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        dpInt("v12", 13);
        i("invoke-virtual {v4, v12, v12, v12, v12}, Landroid/widget/TextView;->setPadding(IIII)V");
        // listener: fecha + url opcional (nao le os campos)
        i("new-instance v5, " + LISTENER);
        i("const-string v6, \"" + SmaliGenerator.esc(c.url.trim()) + "\"");
        i("invoke-direct {v5, v0, v6, p0}, " + LISTENER
                + "-><init>(Landroid/app/Dialog;Ljava/lang/String;Landroid/content/Context;)V");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setOnClickListener(Landroid/view/View$OnClickListener;)V");
        // layout: largura total + margem superior
        i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
        i("const/4 v6, -0x1");
        i("const/4 v10, -0x2");
        i("invoke-direct {v5, v6, v10}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        dpInt("v12", 20);
        i("iput v12, v5, Landroid/view/ViewGroup$MarginLayoutParams;->topMargin:I");
        i("invoke-virtual {v1, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
        // mostrar em tela cheia
        i("invoke-virtual {v0, v1}, Landroid/app/Dialog;->setContentView(Landroid/view/View;)V");
        i("invoke-virtual {v0}, Landroid/app/Dialog;->getWindow()Landroid/view/Window;");
        i("move-result-object v4");
        i("new-instance v5, Landroid/graphics/drawable/ColorDrawable;");
        i("const/4 v6, 0x0");
        i("invoke-direct {v5, v6}, Landroid/graphics/drawable/ColorDrawable;-><init>(I)V");
        i("invoke-virtual {v4, v5}, Landroid/view/Window;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        i("invoke-virtual {v0}, Landroid/app/Dialog;->show()V");
        i("const/4 v5, -0x1");
        i("invoke-virtual {v4, v5, v5}, Landroid/view/Window;->setLayout(II)V");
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

    /** Log$1: fecha a tela e, se houver URL, abre; nunca le os campos. */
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

    public String hookTxt() {
        return "Dialog Maker x64 - Tela de login (como aplicar manualmente)\n"
                + "==========================================================\n\n"
                + "1) Descompile o APK alvo (MT Manager, APK Editor, apktool...).\n"
                + "2) Copie a pasta smali/" + PKG + "/ deste zip para a pasta smali do APK.\n"
                + "3) Na Activity principal (LAUNCHER), no onCreate, logo depois de:\n"
                + "       invoke-super {p0, p1}, ...->onCreate(Landroid/os/Bundle;)V\n"
                + "   cole:\n\n       " + HOOK + "\n\n"
                + "4) Recompile e assine o APK.\n\n"
                + "Observacao: esta tela nao le nem envia o que for digitado.\n";
    }

    public String patchTxt() {
        return "[MIN_ENGINE_VER]\n1\n\n"
                + "[AUTHOR]\nDialog Maker x64\n\n"
                + "[PACKAGE]\n*\n\n"
                + "[MATCH_REPLACE]\n"
                + "TARGET:\n[LAUNCHER_ACTIVITIES]\n"
                + "MATCH:\n"
                + "(invoke-super \\{p0, p1\\}, L[^;]+;->onCreate\\(Landroid/os/Bundle;\\)V)\n"
                + "REGEX:\ntrue\n"
                + "REPLACE:\n${GROUP1}\n\n    " + HOOK + "\n"
                + "[/MATCH_REPLACE]\n\n"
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
        put(zos, "smali/" + PKG + "/" + CLS + "$1.smali", listenerSmali());
        put(zos, "hook.txt", hookTxt());
        zos.close();
        return bos.toByteArray();
    }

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
