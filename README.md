# MirandaTune Drums

Afine caixa, tons, surdo e bumbo por nota ou frequência. Android 8+, offline, sem conta. Apenas a permissão de microfone. Estilo escuro com tela fixa. Toque em Sobre para instruções.

## Desenvolvimento
Projeto independente derivado de [Mirandatune](https://github.com/Marcoferrera/Mirandatune/tree/d89ed7c) sob MIT. A interface Android nativa usa AudioRecord em uma thread dedicada. A análise C++ roda localmente por JNI. Veja [decisões e testes](PLANO.md).

Use JDK 17, Gradle 8.11.1, Android SDK 35, NDK 27.2.12479018 e CMake 3.22.1. Configure ANDROID_HOME. Execute na raiz do projeto.

    g++ -std=c++17 -O3 test.cpp -o test && ./test
    gradle assembleDebug assembleRelease bundleRelease lintDebug

O GitHub Actions também gera esses artefatos. O APK de debug é temporário. Os binários de release do CI precisam de assinatura própria. As chaves privadas ficam fora do projeto.

## Validação
Os testes sintéticos cobrem silêncio, ruído e tons conhecidos. A precisão com instrumentos acústicos, a rejeição de ruído e a latência dependem do aparelho e precisam de validação física. [Privacidade](PRIVACIDADE.md) · [Material de divulgação](LOJA.md).
