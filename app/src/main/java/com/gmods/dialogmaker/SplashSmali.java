package com.gmods.dialogmaker;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Gera o smali de uma Splash screen (overlay em tela cheia no onCreate do APK
 * alvo, some sozinho apos a duracao). Suporta icone central (emoji, emoji em
 * cartao ou imagem embutida em assets), barra de progresso, rodape, efeito de
 * entrada e degrade. smali/dmx/Spl.smali + Spl$1.smali.
 *
 * Quando ha imagem, ela e embutida no patch em assets/dmx_splash.png e o smali
 * a carrega de assets.
 */
public class SplashSmali {

    public static final String PKG = "dmx";
    public static final String CLS = "Spl";
    public static final String TYPE = "L" + PKG + "/" + CLS + ";";
    public static final String RUNNABLE = "L" + PKG + "/" + CLS + "$1;";
    public static final String ASSET = "dmx_splash.png";
    public static final String ASSET_BG = "dmx_splash_bg.png";
    public static final String ASSET_WAVE = "dmx_wave.png";
    public static final String HOOK =
            "invoke-static {p0}, " + TYPE + "->Show(Landroid/content/Context;)V";

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private final SplashConfig c;
    private final byte[] image; // imagem central (null se nao houver)
    private final byte[] decor; // molde de fundo (null se nao houver)
    private final byte[] wave;  // onda do progresso (null se nao houver)
    private final StringBuilder sb = new StringBuilder();

    public SplashSmali(SplashConfig config, byte[] image, byte[] decor, byte[] wave) {
        this.c = config;
        this.image = image;
        this.decor = decor;
        this.wave = wave;
    }

    private boolean useImage() {
        return c.centerMode == 3 && image != null && image.length > 0;
    }

    private boolean useDecor() {
        return c.bgDecor != 0 && decor != null && decor.length > 0;
    }

    private boolean useWave() {
        return c.progressMode == 3 && wave != null && wave.length > 0;
    }

    private boolean anyAsset() {
        return useImage() || useDecor() || useWave();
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

    /** TextView centralizado adicionado ao box v8. */
    private void text(String txt, int color, float sizeSp, boolean bold, float topDp) {
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + SmaliGenerator.esc(txt) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v5, " + SmaliGenerator.intLit(color));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const v6, " + SmaliGenerator.floatLit(sizeSp));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("const/16 v5, 0x11");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
        if (bold) {
            i("sget-object v5, Landroid/graphics/Typeface;->DEFAULT_BOLD:Landroid/graphics/Typeface;");
            i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTypeface(Landroid/graphics/Typeface;)V");
        }
        i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
        i("const/4 v6, -0x2");
        i("invoke-direct {v5, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        i("const/16 v12, 0x11");
        i("iput v12, v5, Landroid/widget/LinearLayout$LayoutParams;->gravity:I");
        dpInt("v12", topDp);
        i("iput v12, v5, Landroid/view/ViewGroup$MarginLayoutParams;->topMargin:I");
        i("invoke-virtual {v8, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    private void center() {
        if (c.centerMode == 0) return;
        if (useImage()) {
            // ImageView a partir de assets/dmx_splash.png
            i("invoke-virtual {p0}, Landroid/content/Context;->getAssets()Landroid/content/res/AssetManager;");
            i("move-result-object v4");
            i("const-string v5, \"" + ASSET + "\"");
            i("invoke-virtual {v4, v5}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;");
            i("move-result-object v4");
            i("invoke-static {v4}, Landroid/graphics/BitmapFactory;->decodeStream(Ljava/io/InputStream;)Landroid/graphics/Bitmap;");
            i("move-result-object v5");
            i("new-instance v4, Landroid/widget/ImageView;");
            i("invoke-direct {v4, p0}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V");
            i("invoke-virtual {v4, v5}, Landroid/widget/ImageView;->setImageBitmap(Landroid/graphics/Bitmap;)V");
            i("sget-object v5, Landroid/widget/ImageView$ScaleType;->FIT_CENTER:Landroid/widget/ImageView$ScaleType;");
            i("invoke-virtual {v4, v5}, Landroid/widget/ImageView;->setScaleType(Landroid/widget/ImageView$ScaleType;)V");
            i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
            dpInt("v6", c.imageSize);
            i("invoke-direct {v5, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
            i("const/16 v12, 0x11");
            i("iput v12, v5, Landroid/widget/LinearLayout$LayoutParams;->gravity:I");
            i("invoke-virtual {v8, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
            l("");
            return;
        }
        // emoji (com ou sem cartao)
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + SmaliGenerator.esc(c.emoji) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const/4 v5, 0x2");
        i("const v6, " + SmaliGenerator.floatLit(c.emojiSize));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("const/16 v5, 0x11");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
        i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
        if (c.centerMode == 2) {
            // cartao arredondado de tamanho fixo
            i("new-instance v6, Landroid/graphics/drawable/GradientDrawable;");
            i("invoke-direct {v6}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
            i("const v7, " + SmaliGenerator.intLit(c.badgeColor));
            i("invoke-virtual {v6, v7}, Landroid/graphics/drawable/GradientDrawable;->setColor(I)V");
            dpFloat("v12", c.badgeCorner);
            i("invoke-virtual {v6, v12}, Landroid/graphics/drawable/GradientDrawable;->setCornerRadius(F)V");
            i("invoke-virtual {v4, v6}, Landroid/widget/TextView;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
            dpInt("v6", c.badgeSize);
            i("invoke-direct {v5, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        } else {
            i("const/4 v6, -0x2");
            i("invoke-direct {v5, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        }
        i("const/16 v12, 0x11");
        i("iput v12, v5, Landroid/widget/LinearLayout$LayoutParams;->gravity:I");
        i("invoke-virtual {v8, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    /** Camada de molde decorativo (imagem) sobre o fundo, abaixo do conteudo. */
    private void decor() {
        if (!useDecor()) return;
        i("invoke-virtual {p0}, Landroid/content/Context;->getAssets()Landroid/content/res/AssetManager;");
        i("move-result-object v4");
        i("const-string v5, \"" + ASSET_BG + "\"");
        i("invoke-virtual {v4, v5}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;");
        i("move-result-object v4");
        i("invoke-static {v4}, Landroid/graphics/BitmapFactory;->decodeStream(Ljava/io/InputStream;)Landroid/graphics/Bitmap;");
        i("move-result-object v5");
        i("new-instance v4, Landroid/widget/ImageView;");
        i("invoke-direct {v4, p0}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V");
        i("invoke-virtual {v4, v5}, Landroid/widget/ImageView;->setImageBitmap(Landroid/graphics/Bitmap;)V");
        i("sget-object v5, Landroid/widget/ImageView$ScaleType;->CENTER_CROP:Landroid/widget/ImageView$ScaleType;");
        i("invoke-virtual {v4, v5}, Landroid/widget/ImageView;->setScaleType(Landroid/widget/ImageView$ScaleType;)V");
        i("new-instance v5, Landroid/widget/FrameLayout$LayoutParams;");
        i("const/4 v6, -0x1");
        i("invoke-direct {v5, v6, v6}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V");
        i("invoke-virtual {v1, v4, v5}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    /** Progresso ondulado (Material 3 Expressive): onda que rola horizontalmente. */
    private void wavyProgress() {
        // container que recorta (v4)
        i("new-instance v4, Landroid/widget/FrameLayout;");
        i("invoke-direct {v4, p0}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v5, 0x1");
        i("invoke-virtual {v4, v5}, Landroid/view/ViewGroup;->setClipChildren(Z)V");
        // ImageView da onda (v5)
        i("invoke-virtual {p0}, Landroid/content/Context;->getAssets()Landroid/content/res/AssetManager;");
        i("move-result-object v5");
        i("const-string v6, \"" + ASSET_WAVE + "\"");
        i("invoke-virtual {v5, v6}, Landroid/content/res/AssetManager;->open(Ljava/lang/String;)Ljava/io/InputStream;");
        i("move-result-object v5");
        i("invoke-static {v5}, Landroid/graphics/BitmapFactory;->decodeStream(Ljava/io/InputStream;)Landroid/graphics/Bitmap;");
        i("move-result-object v6");
        i("new-instance v5, Landroid/widget/ImageView;");
        i("invoke-direct {v5, p0}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V");
        i("invoke-virtual {v5, v6}, Landroid/widget/ImageView;->setImageBitmap(Landroid/graphics/Bitmap;)V");
        i("sget-object v6, Landroid/widget/ImageView$ScaleType;->FIT_XY:Landroid/widget/ImageView$ScaleType;");
        i("invoke-virtual {v5, v6}, Landroid/widget/ImageView;->setScaleType(Landroid/widget/ImageView$ScaleType;)V");
        // params do ImageView: 2W x H
        i("new-instance v6, Landroid/widget/FrameLayout$LayoutParams;");
        dpInt("v10", 440);
        dpInt("v11", 22);
        i("invoke-direct {v6, v10, v11}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V");
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        // animacao de translacao infinita (0 -> -W)
        i("new-instance v10, Landroid/view/animation/TranslateAnimation;");
        i("const v11, 0x0");
        dpFloat("v12", 220);
        i("neg-float v12, v12");
        i("const v13, 0x0");
        i("invoke-direct {v10, v11, v12, v13, v13}, Landroid/view/animation/TranslateAnimation;-><init>(FFFF)V");
        i("const/4 v11, -0x1");
        i("invoke-virtual {v10, v11}, Landroid/view/animation/Animation;->setRepeatCount(I)V");
        i("const-wide/16 v12, 0x4b0");
        i("invoke-virtual {v10, v12, v13}, Landroid/view/animation/Animation;->setDuration(J)V");
        i("new-instance v11, Landroid/view/animation/LinearInterpolator;");
        i("invoke-direct {v11}, Landroid/view/animation/LinearInterpolator;-><init>()V");
        i("invoke-virtual {v10, v11}, Landroid/view/animation/Animation;->setInterpolator(Landroid/view/animation/Interpolator;)V");
        i("invoke-virtual {v5, v10}, Landroid/view/View;->startAnimation(Landroid/view/animation/Animation;)V");
        // params do container no box (W x H, centralizado, com margem)
        i("new-instance v6, Landroid/widget/LinearLayout$LayoutParams;");
        dpInt("v10", 220);
        dpInt("v11", 22);
        i("invoke-direct {v6, v10, v11}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        i("const/16 v12, 0x11");
        i("iput v12, v6, Landroid/widget/LinearLayout$LayoutParams;->gravity:I");
        dpInt("v12", 22);
        i("iput v12, v6, Landroid/view/ViewGroup$MarginLayoutParams;->topMargin:I");
        i("invoke-virtual {v8, v4, v6}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    private void progress() {
        if (c.progressMode == 0) return;
        if (c.progressMode == 3) {
            if (useWave()) wavyProgress();
            return;
        }
        if (c.progressMode == 2) {
            i("new-instance v4, Landroid/widget/ProgressBar;");
            i("const/4 v5, 0x0");
            i("const v6, 0x1010078"); // android.R.attr.progressBarStyleHorizontal
            i("invoke-direct {v4, p0, v5, v6}, Landroid/widget/ProgressBar;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V");
            i("const/4 v5, 0x1");
            i("invoke-virtual {v4, v5}, Landroid/widget/ProgressBar;->setIndeterminate(Z)V");
        } else {
            i("new-instance v4, Landroid/widget/ProgressBar;");
            i("invoke-direct {v4, p0}, Landroid/widget/ProgressBar;-><init>(Landroid/content/Context;)V");
        }
        i("const v5, " + SmaliGenerator.intLit(c.progressColor));
        i("invoke-static {v5}, Landroid/content/res/ColorStateList;->valueOf(I)Landroid/content/res/ColorStateList;");
        i("move-result-object v5");
        i("invoke-virtual {v4, v5}, Landroid/widget/ProgressBar;->setIndeterminateTintList(Landroid/content/res/ColorStateList;)V");
        i("new-instance v5, Landroid/widget/LinearLayout$LayoutParams;");
        if (c.progressMode == 2) {
            dpInt("v6", 180);
            i("const/4 v10, -0x2");
            i("invoke-direct {v5, v6, v10}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        } else {
            i("const/4 v6, -0x2");
            i("invoke-direct {v5, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V");
        }
        i("const/16 v12, 0x11");
        i("iput v12, v5, Landroid/widget/LinearLayout$LayoutParams;->gravity:I");
        dpInt("v12", 22);
        i("iput v12, v5, Landroid/view/ViewGroup$MarginLayoutParams;->topMargin:I");
        i("invoke-virtual {v8, v4, v5}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    private void footer() {
        if (c.footerText.length() == 0) return;
        i("new-instance v4, Landroid/widget/TextView;");
        i("invoke-direct {v4, p0}, Landroid/widget/TextView;-><init>(Landroid/content/Context;)V");
        i("const-string v5, \"" + SmaliGenerator.esc(c.footerText) + "\"");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V");
        i("const v5, " + SmaliGenerator.intLit(c.footerColor));
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setTextColor(I)V");
        i("const/4 v5, 0x2");
        i("const v6, " + SmaliGenerator.floatLit(c.footerSize));
        i("invoke-virtual {v4, v5, v6}, Landroid/widget/TextView;->setTextSize(IF)V");
        i("const/16 v5, 0x11");
        i("invoke-virtual {v4, v5}, Landroid/widget/TextView;->setGravity(I)V");
        i("new-instance v5, Landroid/widget/FrameLayout$LayoutParams;");
        i("const/4 v6, -0x2");
        i("invoke-direct {v5, v6, v6}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V");
        i("const/16 v12, 0x51"); // BOTTOM | CENTER_HORIZONTAL
        i("iput v12, v5, Landroid/widget/FrameLayout$LayoutParams;->gravity:I");
        dpInt("v12", 30);
        i("iput v12, v5, Landroid/view/ViewGroup$MarginLayoutParams;->bottomMargin:I");
        i("invoke-virtual {v1, v4, v5}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
    }

    private void background() {
        i("new-instance v4, Landroid/graphics/drawable/GradientDrawable;");
        i("invoke-direct {v4}, Landroid/graphics/drawable/GradientDrawable;-><init>()V");
        if (c.gradient) {
            String orient;
            switch (c.gradientOrientation) {
                case 1: orient = "LEFT_RIGHT"; break;
                case 2: orient = "TL_BR"; break;
                default: orient = "TOP_BOTTOM";
            }
            i("sget-object v5, Landroid/graphics/drawable/GradientDrawable$Orientation;->" + orient
                    + ":Landroid/graphics/drawable/GradientDrawable$Orientation;");
            i("invoke-virtual {v4, v5}, Landroid/graphics/drawable/GradientDrawable;->setOrientation(Landroid/graphics/drawable/GradientDrawable$Orientation;)V");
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
        i("invoke-virtual {v1, v4}, Landroid/widget/FrameLayout;->setBackgroundDrawable(Landroid/graphics/drawable/Drawable;)V");
        l("");
    }

    private void effect() {
        if (c.effect == 0) return;
        // estado inicial
        i("const v3, 0x0");
        i("invoke-virtual {v8, v3}, Landroid/view/View;->setAlpha(F)V");
        if (c.effect == 2) {
            i("const v3, " + SmaliGenerator.floatLit(0.7f));
            i("invoke-virtual {v8, v3}, Landroid/view/View;->setScaleX(F)V");
            i("invoke-virtual {v8, v3}, Landroid/view/View;->setScaleY(F)V");
        } else if (c.effect == 3) {
            dpFloat("v3", 40);
            i("invoke-virtual {v8, v3}, Landroid/view/View;->setTranslationY(F)V");
        }
        // anima para o estado final
        i("invoke-virtual {v8}, Landroid/view/View;->animate()Landroid/view/ViewPropertyAnimator;");
        i("move-result-object v10");
        i("const v11, " + SmaliGenerator.floatLit(1.0f));
        i("invoke-virtual {v10, v11}, Landroid/view/ViewPropertyAnimator;->alpha(F)Landroid/view/ViewPropertyAnimator;");
        i("move-result-object v10");
        if (c.effect == 2) {
            i("invoke-virtual {v10, v11}, Landroid/view/ViewPropertyAnimator;->scaleX(F)Landroid/view/ViewPropertyAnimator;");
            i("move-result-object v10");
            i("invoke-virtual {v10, v11}, Landroid/view/ViewPropertyAnimator;->scaleY(F)Landroid/view/ViewPropertyAnimator;");
            i("move-result-object v10");
        } else if (c.effect == 3) {
            i("const v11, 0x0");
            i("invoke-virtual {v10, v11}, Landroid/view/ViewPropertyAnimator;->translationY(F)Landroid/view/ViewPropertyAnimator;");
            i("move-result-object v10");
        }
        i("const-wide/16 v12, 0x1c2"); // 450ms
        i("invoke-virtual {v10, v12, v13}, Landroid/view/ViewPropertyAnimator;->setDuration(J)Landroid/view/ViewPropertyAnimator;");
        i("move-result-object v10");
        if (c.effect == 2) {
            i("new-instance v11, Landroid/view/animation/OvershootInterpolator;");
            i("const v14, " + SmaliGenerator.floatLit(2.0f));
            i("invoke-direct {v11, v14}, Landroid/view/animation/OvershootInterpolator;-><init>(F)V");
            i("invoke-virtual {v10, v11}, Landroid/view/ViewPropertyAnimator;->setInterpolator(Landroid/view/animation/Interpolator;)Landroid/view/ViewPropertyAnimator;");
            i("move-result-object v10");
        }
        i("invoke-virtual {v10}, Landroid/view/ViewPropertyAnimator;->start()V");
        l("");
    }

    public String mainSmali() {
        sb.setLength(0);
        int prefId = (c.title + "|" + c.footerText).hashCode() & 0x7fffffff;

        l(".class public " + TYPE);
        l(".super Ljava/lang/Object;");
        l(".source \"" + CLS + ".java\"");
        l("");
        l("# Gerado por Dialog Maker x64 (Splash)");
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
        i("const-string v0, \"dmx_splash_maker\"");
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
        // Dialog
        i("new-instance v0, Landroid/app/Dialog;");
        i("invoke-direct {v0, p0}, Landroid/app/Dialog;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v0, v4}, Landroid/app/Dialog;->requestWindowFeature(I)Z");
        i("const/4 v4, 0x0");
        i("invoke-virtual {v0, v4}, Landroid/app/Dialog;->setCancelable(Z)V");
        l("");
        // root FrameLayout + fundo
        i("new-instance v1, Landroid/widget/FrameLayout;");
        i("invoke-direct {v1, p0}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V");
        background();
        decor();
        // box central
        i("new-instance v8, Landroid/widget/LinearLayout;");
        i("invoke-direct {v8, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V");
        i("const/4 v4, 0x1");
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->setOrientation(I)V");
        i("const/16 v4, 0x11");
        i("invoke-virtual {v8, v4}, Landroid/widget/LinearLayout;->setGravity(I)V");
        i("new-instance v5, Landroid/widget/FrameLayout$LayoutParams;");
        i("const/4 v6, -0x1");
        i("const/4 v7, -0x2");
        i("invoke-direct {v5, v6, v7}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V");
        i("const/16 v12, 0x11");
        i("iput v12, v5, Landroid/widget/FrameLayout$LayoutParams;->gravity:I");
        i("invoke-virtual {v1, v8, v5}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V");
        l("");
        // conteudo central
        center();
        if (c.title.length() > 0) text(c.title, c.titleColor, c.titleSize, true, c.centerMode == 0 ? 0 : 18);
        if (c.subtitle.length() > 0) text(c.subtitle, c.subtitleColor, c.subtitleSize, false, 8);
        progress();
        // rodape
        footer();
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
        l("");
        // efeito de entrada
        effect();
        // fecha depois de durationMs
        i("new-instance v4, Landroid/os/Handler;");
        i("invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;");
        i("move-result-object v5");
        i("invoke-direct {v4, v5}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V");
        i("new-instance v5, " + RUNNABLE);
        i("invoke-direct {v5, v0}, " + RUNNABLE + "-><init>(Landroid/app/Dialog;)V");
        i("const-wide/16 v6, " + SmaliGenerator.intLit(Math.min(30000, Math.max(300, c.durationMs))));
        i("invoke-virtual {v4, v5, v6, v7}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z");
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

    public String runnableSmali() {
        sb.setLength(0);
        l(".class final " + RUNNABLE);
        l(".super Ljava/lang/Object;");
        l(".source \"" + CLS + ".java\"");
        l("");
        l(".implements Ljava/lang/Runnable;");
        l("");
        l(".field final a:Landroid/app/Dialog;");
        l("");
        l(".method constructor <init>(Landroid/app/Dialog;)V");
        i(".registers 2");
        i("invoke-direct {p0}, Ljava/lang/Object;-><init>()V");
        i("iput-object p1, p0, " + RUNNABLE + "->a:Landroid/app/Dialog;");
        i("return-void");
        l(".end method");
        l("");
        l(".method public run()V");
        i(".registers 2");
        i(":try_start_0");
        i("iget-object v0, p0, " + RUNNABLE + "->a:Landroid/app/Dialog;");
        i("invoke-virtual {v0}, Landroid/app/Dialog;->dismiss()V");
        i(":try_end_0");
        i(".catch Ljava/lang/Throwable; {:try_start_0 .. :try_end_0} :catch_0");
        i(":catch_0");
        i("return-void");
        l(".end method");
        return sb.toString();
    }

    public String hookTxt() {
        String extra = anyAsset()
                ? "   Copie tambem a pasta assets/ deste zip para a pasta assets do APK.\n"
                : "";
        return "Dialog Maker x64 - Splash screen (como aplicar manualmente)\n"
                + "==========================================================\n\n"
                + "1) Descompile o APK alvo (MT Manager, APK Editor, apktool...).\n"
                + "2) Copie a pasta smali/" + PKG + "/ deste zip para a pasta smali do APK.\n"
                + extra
                + "3) Na Activity principal (LAUNCHER), no onCreate, logo depois de:\n"
                + "       invoke-super {p0, p1}, ...->onCreate(Landroid/os/Bundle;)V\n"
                + "   cole:\n\n       " + HOOK + "\n\n"
                + "4) Recompile e assine o APK.\n";
    }

    public String patchTxt() {
        StringBuilder p = new StringBuilder();
        p.append("[MIN_ENGINE_VER]\n1\n\n");
        p.append("[AUTHOR]\nDialog Maker x64\n\n");
        p.append("[PACKAGE]\n*\n\n");
        p.append("# Mostra a splash no onCreate da Activity principal\n");
        p.append("[MATCH_REPLACE]\n");
        p.append("TARGET:\n[LAUNCHER_ACTIVITIES]\n");
        p.append("MATCH:\n");
        p.append("(invoke-super \\{p0, p1\\}, L[^;]+;->onCreate\\(Landroid/os/Bundle;\\)V)\n");
        p.append("REGEX:\ntrue\n");
        p.append("REPLACE:\n${GROUP1}\n\n    ").append(HOOK).append("\n");
        p.append("[/MATCH_REPLACE]\n\n");
        p.append("[ADD_FILES]\n");
        p.append("TARGET:\nsmali\n");
        p.append("EXTRACT:\ntrue\n");
        p.append("SOURCE:\nsmali.zip\n");
        p.append("[/ADD_FILES]\n");
        if (anyAsset()) {
            p.append("\n[ADD_FILES]\n");
            p.append("TARGET:\nassets\n");
            p.append("EXTRACT:\ntrue\n");
            p.append("SOURCE:\nassets.zip\n");
            p.append("[/ADD_FILES]\n");
        }
        return p.toString();
    }

    public byte[] buildZip() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        put(zos, "smali/" + PKG + "/" + CLS + ".smali", mainSmali());
        put(zos, "smali/" + PKG + "/" + CLS + "$1.smali", runnableSmali());
        if (useImage()) putBytes(zos, "assets/" + ASSET, image);
        if (useDecor()) putBytes(zos, "assets/" + ASSET_BG, decor);
        if (useWave()) putBytes(zos, "assets/" + ASSET_WAVE, wave);
        put(zos, "hook.txt", hookTxt());
        zos.close();
        return bos.toByteArray();
    }

    public byte[] buildPatch() throws IOException {
        ByteArrayOutputStream inner = new ByteArrayOutputStream();
        ZipOutputStream iz = new ZipOutputStream(inner);
        put(iz, PKG + "/" + CLS + ".smali", mainSmali());
        put(iz, PKG + "/" + CLS + "$1.smali", runnableSmali());
        iz.close();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zos = new ZipOutputStream(bos);
        put(zos, "patch.txt", patchTxt());
        zos.putNextEntry(new ZipEntry("smali.zip"));
        zos.write(inner.toByteArray());
        zos.closeEntry();
        if (anyAsset()) {
            ByteArrayOutputStream a = new ByteArrayOutputStream();
            ZipOutputStream az = new ZipOutputStream(a);
            if (useImage()) putBytes(az, ASSET, image);
            if (useDecor()) putBytes(az, ASSET_BG, decor);
            if (useWave()) putBytes(az, ASSET_WAVE, wave);
            az.close();
            zos.putNextEntry(new ZipEntry("assets.zip"));
            zos.write(a.toByteArray());
            zos.closeEntry();
        }
        zos.close();
        return bos.toByteArray();
    }

    private static void put(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(UTF8));
        zos.closeEntry();
    }

    private static void putBytes(ZipOutputStream zos, String name, byte[] data) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(data);
        zos.closeEntry();
    }
}
