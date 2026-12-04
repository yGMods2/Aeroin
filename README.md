# Dialog Maker x64

Recriação do **BotX Dialog Maker 1.1** em Java puro. Não usa bibliotecas `.so`, então
roda igual em aparelhos 32 bits e 64 bits (inclusive os que só aceitam 64 bits).

## Visual
Material 3 (biblioteca oficial `com.google.android.material`) no estilo Expressive:
cards de 28 dp, botões pílula que "achatam" ao toque, sliders grossos, grupos de botões
conectados, chips de preset e um preview que "quica" ao mudar o formato.
Paleta feita com as cores do original (#455A64, #90A4AE, #303030, #3298F2, #6742D7, #20CF92).

## Personalização do dialog gerado
- Arredondamento de cada canto separado (ou os 4 juntos) + presets: Quadrado, Suave,
  Expressivo, Extra, Folha, Gota, Ticket
- Borda (espessura e cor), espaçamento interno, largura (% da tela), escurecimento do fundo
- Tamanho do título, mensagem e botões
- Botões: Texto, Preenchido ou Contorno, com arredondamento e espaço entre eles
- Fechar ao tocar fora (sim/não)
- A última configuração fica salva

## O que faz (igual ao original)
- Preview ao vivo do dialog enquanto você digita
- Título, mensagem, botão positivo (abre URL) e botão negativo (fecha)
- Cores de fundo, título, mensagem e botões (hex ou seletor de cor)
- Alinhamento Left / Center / Right do título, mensagem e botões
- "Number To Show Dialog": quantas vezes aparece no app alvo (0 = sempre)
- **Make Patch File** → zip de patch para o APK Editor (`patch.txt` + `smali.zip`)
- **Make Zip File** → `smali/botX/OoOo.smali`, `OoOo$1.smali` e `hook.txt`
- Arquivos salvos em `Download/DialogMaker/`

Linha de hook (já incluída no patch):
```
invoke-static {p0}, LbotX/OoOo;->Show(Landroid/content/Context;)V
```

## APK pronto
Cada push buildado pelo GitHub Actions publica o APK em **[Releases](../../releases)**
(e também como artifact do run). É só baixar a versão mais recente e instalar.

## Como compilar

### Opção 1 – GitHub Actions (sem PC)
1. Envie esta pasta inteira para o repositório (incluindo `.github/`).
2. Abra a aba **Actions** → o workflow "Build APK" roda sozinho.
3. Quando terminar, pegue o APK em **Releases** ou baixe o artifact **DialogMaker64-apk**.

### Opção 2 – Android Studio
Abra a pasta como projeto e use *Build → Build APK(s)*.

### Opção 3 – Celular (AIDE / Android IDE / Sketchware Pro)
Importe o projeto Gradle. Não há dependências externas (só o framework Android).

## Diferenças em relação ao original
- Removidos: checagem de assinatura anti-modificação, ofuscação Dex2C e a lib `libarm.so` (32 bits).
- Fontes Google Sans (proprietárias) não foram incluídas; o app usa Varela Round (OFL).
- O seletor de cor foi reescrito (o original usava a lib ColorPickerView compilada dentro do .so).

Veja `analysis/ANALISE.md` para os detalhes da engenharia reversa.
