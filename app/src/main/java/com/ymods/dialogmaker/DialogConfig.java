package com.ymods.dialogmaker;

/**
 * Tudo o que o usuario configura no Dialog Maker.
 * Cores padrao = as do BotX Dialog 1.1 original.
 */
public class DialogConfig {

    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    public static final int BUTTON_TEXT = 0;   // so texto (como o original)
    public static final int BUTTON_FILLED = 1; // pilula preenchida
    public static final int BUTTON_OUTLINED = 2; // pilula com contorno

    // ---- textos
    public String title = "Title";
    public String message = "This is the message";
    /** Botao positivo: abre a URL (no original: "Telegram"). */
    public String positiveText = "Telegram";
    /** Botao negativo: apenas fecha o dialog (no original: "Ok"). */
    public String negativeText = "Ok";
    public String url = "";

    // ---- cores
    public int backgroundColor = 0xFF000000;
    public int titleColor = 0xFFA9B7FF;
    public int messageColor = 0xFFA9B7D9;
    public int positiveColor = 0xFFCC7832;
    public int negativeColor = 0xFFCC7832;
    public int strokeColor = 0xFF6742D7;

    // ---- alinhamento
    public int titleAlign = ALIGN_LEFT;
    public int messageAlign = ALIGN_LEFT;
    public int buttonAlign = ALIGN_RIGHT;

    // ---- formato (dp)
    public float cornerTopLeft = 10;
    public float cornerTopRight = 10;
    public float cornerBottomRight = 10;
    public float cornerBottomLeft = 10;
    public float strokeWidth = 0;
    public float padding = 20;
    /** Largura do dialog em % da tela. */
    public int widthPercent = 85;
    /** Escurecimento do fundo atras do dialog, 0-100 %. */
    public int dimPercent = 60;

    // ---- tamanhos de texto (sp)
    public float titleSize = 20;
    public float messageSize = 16;
    public float buttonSize = 15;

    // ---- botoes
    public int buttonStyle = BUTTON_TEXT;
    public float buttonCorner = 50; // pilula
    public float buttonSpacing = 8;

    // ---- comportamento
    /** Quantas vezes o dialog aparece no app alvo. 0 = sempre. */
    public int showTimes = 0;
    public boolean cancelable = true;

    /** Gravity do Android equivalente ao alinhamento. */
    public static int textGravity(int align) {
        switch (align) {
            case ALIGN_CENTER: return 0x11;            // CENTER
            case ALIGN_RIGHT:  return 0x800005 | 0x10; // END | CENTER_VERTICAL
            default:           return 0x800003 | 0x10; // START | CENTER_VERTICAL
        }
    }

    /** Raios na ordem do GradientDrawable.setCornerRadii: TL, TR, BR, BL (x,y). */
    public float[] radiiDp() {
        return new float[]{cornerTopLeft, cornerTopLeft, cornerTopRight, cornerTopRight,
                cornerBottomRight, cornerBottomRight, cornerBottomLeft, cornerBottomLeft};
    }
}
