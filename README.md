# MirandaTune Drums

**[⬇ Baixar APK para Android](https://github.com/Marcoferrera/MirandaTune-Drums/releases/latest/download/MirandaTune-Drums.apk)** · [Versões e hashes SHA-256](https://github.com/Marcoferrera/MirandaTune-Drums/releases)

Afine caixa, tons, surdo e bumbo por nota ou frequência. Funciona offline no Android 8 ou superior e solicita apenas o microfone.

Abra o APK no celular para instalar. Se o Android pedir autorização, permita a instalação pelo navegador usado no download. Para atualizar, instale sobre a versão anterior.

![MirandaTune Drums](docs/banner.png)

## Como afinar

Toque em **Ouvir referência** para escutar a nota selecionada por dois segundos. A reprodução usa o volume de mídia e a saída de áudio ativa do Android. Um novo toque interrompe o som. O microfone volta a captar automaticamente após a referência.

Deslize para escolher a peça e toque em **Ref.** para definir uma nota ou frequência. Bata no centro da pele. Verde indica até 2 Hz de desvio. Toque na frequência para abrir o espectro ou no resultado para consultar o guia.

O detector procura o pico dominante na faixa da peça, independentemente do alvo. Uma janela de 4.608 amostras avança em passos de 1.024. A análise usa até 4.096 amostras com janela de Hann e FFT de 8.192 pontos. O pico pode corresponder a um harmônico. Para conferir, abafe as outras peças e compare dez batidas por peça com uma referência externa.

## Desenvolvimento

A interface nativa usa AudioRecord em uma tarefa dedicada. O detector C++ recebe áudio mono a 22.050 Hz via JNI. A captura é suspensa durante a reprodução da referência.

Use JDK 17, Gradle 8.11.1, Android SDK 35, NDK 27.2.12479018 e CMake 3.22.1. Configure ANDROID_HOME. Execute na raiz do projeto.

    g++ -std=c++17 -O3 test.cpp -o test && ./test
    gradle assembleDebug assembleRelease bundleRelease lintDebug

O GitHub Actions também gera esses artefatos. O APK de debug é temporário. Os binários de release do CI precisam de assinatura própria. As chaves privadas ficam fora do projeto.

Os testes sintéticos cobrem silêncio, ruído e tons conhecidos. A validação física continua pendente. Confira a retomada do microfone após uma pausa e registre o erro e o tempo até a primeira leitura em cada aparelho.

Derivado de [Mirandatune](https://github.com/Marcoferrera/Mirandatune/tree/d89ed7c) · [Licença MIT](LICENSE) · [Privacidade](PRIVACIDADE.md) · [Divulgação](docs/LOJA.md)
