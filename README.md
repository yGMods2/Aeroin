# Dialog Maker x64

Recriação do **BotX Dialog Maker 1.1** em Java puro. Não usa bibliotecas `.so`, então
roda igual em aparelhos 32 bits e 64 bits (inclusive os que só aceitam 64 bits).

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
Já tem um APK assinado e pronto pra instalar em [`release/DialogMaker64_2.0-x64.apk`](release/DialogMaker64_2.0-x64.apk)
(Java puro, sem libs `.so` — roda em 32 e 64 bits).

## Como compilar

### Opção 1 – GitHub Actions (sem PC)
1. Crie um repositório no GitHub e envie esta pasta inteira (incluindo `.github/`).
2. Abra a aba **Actions** → o workflow "Build APK" roda sozinho.
3. Quando terminar, baixe o artifact **DialogMaker64-apk** e instale o APK.

### Opção 2 – Android Studio
Abra a pasta como projeto e use *Build → Build APK(s)*.

### Opção 3 – Celular (AIDE / Android IDE / Sketchware Pro)
Importe o projeto Gradle. Não há dependências externas (só o framework Android).

## Diferenças em relação ao original
- Removidos: checagem de assinatura anti-modificação, ofuscação Dex2C e a lib `libarm.so` (32 bits).
- Fontes Google Sans (proprietárias) não foram incluídas; o app usa Varela Round (OFL).
- O seletor de cor foi reescrito (o original usava a lib ColorPickerView compilada dentro do .so).

Veja `analysis/ANALISE.md` para os detalhes da engenharia reversa.
