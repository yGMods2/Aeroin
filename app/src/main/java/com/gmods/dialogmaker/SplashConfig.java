package com.gmods.dialogmaker;

/** Configuracao da Splash screen (overlay mostrado no inicio do app alvo). */
public class SplashConfig {

    // ---- fundo
    public int backgroundColor = 0xFF1B1B2F;
    public boolean gradient = true;
    public int backgroundColor2 = 0xFF2D2B55;
    /** 0 vertical, 1 horizontal, 2 diagonal. */
    public int gradientOrientation = 0;

    // ---- icone central
    /** 0 nenhum, 1 so emoji, 2 emoji dentro de um cartao, 3 imagem (da galeria, em assets). */
    public int centerMode = 2;
    public String emoji = "🚀";
    public float emojiSize = 44;
    public int badgeColor = 0x33FFFFFF;
    public float badgeCorner = 22;
    public int badgeSize = 104;
    /** true quando ha uma imagem escolhida salva em files/splash_image.png. */
    public boolean hasImage = false;
    public int imageSize = 120;

    // ---- titulo
    public String title = "Meu App";
    public int titleColor = 0xFFFFFFFF;
    public float titleSize = 30;

    // ---- subtitulo
    public String subtitle = "";
    public int subtitleColor = 0xFFB9B6E5;
    public float subtitleSize = 14;

    // ---- progresso
    /** 0 nenhum, 1 circulo, 2 barra, 3 ondulado (Material 3 Expressive). */
    public int progressMode = 1;
    public int progressColor = 0xFF8A7CFF;

    // ---- moldes de fundo (Material 3 Expressive)
    /** 0 nenhum, 1 bolhas, 2 ondas, 3 pontos. */
    public int bgDecor = 1;
    public int decorColor = 0x2EFFFFFF;

    // ---- rodape
    public String footerText = "Powered by GMods";
    public int footerColor = 0x99FFFFFF;
    public float footerSize = 13;

    // ---- animacao de entrada: 0 nenhuma, 1 fade, 2 pop, 3 deslizar
    public int effect = 2;

    // ---- comportamento
    public int durationMs = 2000;
    public int showTimes = 0;
}
