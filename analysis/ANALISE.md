# Análise do BotX_Dialog_1.1.apk

| Item | Resultado |
|---|---|
| Pacote | `botX.rahat.dialog`, versão 1.1, minSdk 21, targetSdk 28 |
| Lib nativa | `lib/armeabi-v7a/libarm.so` (ELF 32-bit ARM, stripped, NDK r21) |
| Proteção | **Dex2C** ("Arm_Dex2C"): 498 métodos Java convertidos em C++/JNI |
| Strings | Cifradas por XOR (`.datadiv_decode*`, estilo Armariris/OLLVM) |
| Anti-tamper | Compara a assinatura do APK (`PackageParser`, `pm path`, X509 embutido) e fecha o app |
| ABI 64 bits | Não existe `arm64-v8a` → em aparelhos só-64 bits o app nem abre |

## Por que não dá para só "trocar a lib por uma ARM64"
O `classes2.dex` só tem *stubs* `native`; toda a lógica (UI, listeners, geração do smali,
seletor de cor) está dentro do `.so`. Gerar uma lib ARM64 equivalente exigiria reescrever
manualmente os 498 métodos em C/JNI a partir do assembly ARM ofuscado. É mais simples,
mais seguro e mais fácil de manter recriar o app em Java, que é o que este projeto faz.

## Ferramentas usadas (nesta pasta)
- `decstr.py` – decifra estaticamente as 197 regiões XOR do `.so` (lê o disassembly do llvm-objdump).
- `dexdump.py` – lista classes/métodos do dex e marca os `NATIVE`.
- `axml.py` – decodifica `AndroidManifest.xml` e layouts binários.

Uso:
```
llvm-objdump -d --triple=thumbv7-linux-androideabi libarm.so > dis.txt
python3 decstr.py libarm.so dis.txt libarm_dec.so strings.txt
python3 dexdump.py classes2.dex
python3 axml.py res/layout/dialog_maker.xml
```
