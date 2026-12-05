package com.gmods.dialogmaker;

/** Configuracao da Splash screen (overlay mostrado no inicio do app alvo). */
public class SplashConfig {

    // ---- fundo
    public int backgroundColor = 0xFF263238;
    public boolean gradient = false;
    public int backgroundColor2 = 0xFF37474F;

    // ---- titulo
    public String title = "Meu App";
    public int titleColor = 0xFFFFFFFF;
    public float titleSize = 34;

    // ---- subtitulo
    public String subtitle = "carregando...";
    public int subtitleColor = 0xFFB0BEC5;
    public float subtitleSize = 14;

    // ---- comportamento
    /** Tempo visivel, em milissegundos. */
    public int durationMs = 1500;
    public int showTimes = 0;
}
