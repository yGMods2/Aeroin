package botX.rahat.dialog;

/**
 * Tudo o que o usuario configura na tela do Dialog Maker.
 * Os valores padrao sao os mesmos do app original (BotX Dialog 1.1).
 */
public class DialogConfig {

    public static final int ALIGN_LEFT = 0;
    public static final int ALIGN_CENTER = 1;
    public static final int ALIGN_RIGHT = 2;

    public String title = "Title";
    public String message = "This is the message";
    /** Botao positivo: abre a URL (no original: "Telegram"). */
    public String positiveText = "Telegram";
    /** Botao negativo: apenas fecha o dialog (no original: "Ok"). */
    public String negativeText = "Ok";
    public String url = "";

    public int backgroundColor = 0xFF000000;
    public int titleColor = 0xFFA9B7FF;
    public int messageColor = 0xFFA9B7D9;
    public int positiveColor = 0xFFCC7832;
    public int negativeColor = 0xFFCC7832;

    public int titleAlign = ALIGN_LEFT;
    public int messageAlign = ALIGN_LEFT;
    public int buttonAlign = ALIGN_RIGHT;

    /** Quantas vezes o dialog aparece no app alvo. 0 = sempre. */
    public int showTimes = 0;
    public boolean cancelable = true;

    /** Gravity do Android equivalente ao alinhamento (para TextView). */
    public static int textGravity(int align) {
        switch (align) {
            case ALIGN_CENTER: return 0x11;           // CENTER
            case ALIGN_RIGHT:  return 0x800005 | 0x10; // END | CENTER_VERTICAL
            default:           return 0x800003 | 0x10; // START | CENTER_VERTICAL
        }
    }
}
