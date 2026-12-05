package com.ymods.dialogmaker;

/**
 * Tudo o que o usuario configura na aba de Toast personalizado.
 */
public class ToastConfig {

    public static final int GRAV_BOTTOM = 0;
    public static final int GRAV_CENTER = 1;
    public static final int GRAV_TOP = 2;

    // ---- texto
    public String text = "Toast personalizado";

    // ---- cores
    public int textColor = 0xFFFFFFFF;
    public int backgroundColor = 0xFF323232;
    public int strokeColor = 0xFF6742D7;

    // ---- formato (dp)
    public float cornerRadius = 24;
    public float strokeWidth = 0;
    public float paddingH = 18;
    public float paddingV = 12;

    // ---- texto (sp)
    public float textSize = 14;
    public int textAlign = DialogConfig.ALIGN_CENTER;

    // ---- posicao / duracao
    /** 0 = SHORT, 1 = LONG. */
    public int duration = 0;
    public int gravity = GRAV_BOTTOM;
    /** Deslocamento vertical a partir da borda escolhida (dp). */
    public int yOffset = 64;

    // ---- comportamento
    /** Quantas vezes aparece no app alvo. 0 = sempre. */
    public int showTimes = 0;

    /** Gravity do Android para a posicao escolhida. */
    public int androidGravity() {
        switch (gravity) {
            case GRAV_CENTER: return 0x11;        // CENTER
            case GRAV_TOP:    return 0x30 | 0x01; // TOP | CENTER_HORIZONTAL
            default:          return 0x50 | 0x01; // BOTTOM | CENTER_HORIZONTAL
        }
    }
}
