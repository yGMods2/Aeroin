package com.gmods.dialogmaker;

/**
 * Configuracao da tela de login (apenas UI).
 * IMPORTANTE: o que o usuario digita NAO e lido, salvo nem enviado para lugar
 * algum. O botao apenas fecha a tela (e, opcionalmente, abre uma URL). E um
 * gerador de interface, nao um coletor de credenciais.
 */
public class LoginConfig {

    // ---- fundo
    public int backgroundColor = 0xFF1E1E2E;
    public boolean gradient = false;
    public int backgroundColor2 = 0xFF2A2A40;

    // ---- titulo
    public String title = "Entrar";
    public int titleColor = 0xFFFFFFFF;
    public float titleSize = 26;

    // ---- campos
    public String userHint = "Usuário";
    public String passHint = "Senha";
    public int fieldBgColor = 0xFF2A2A3C;
    public int fieldTextColor = 0xFFFFFFFF;
    public int hintColor = 0xFF8A8AA6;
    public float fieldCorner = 12;

    // ---- botao
    public String buttonText = "Entrar";
    public int buttonColor = 0xFF6742D7;
    public int buttonTextColor = 0xFFFFFFFF;
    public float buttonCorner = 24;
    /** URL opcional aberta ao tocar no botao (vazio = so fecha). */
    public String url = "";

    // ---- comportamento
    public boolean cancelable = false;
    public int showTimes = 0;
}
