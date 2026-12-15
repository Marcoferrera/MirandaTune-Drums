# Desenvolvimento · MirandaTune Drums

## Ambiente

Use JDK 17, Gradle 8.11.1 instalado no PATH, SDK Android 35, NDK 27.2.12479018 e CMake 3.22.1. Defina `ANDROID_HOME` ou indique o SDK em `local.properties`. O teste nativo de mesa precisa de um compilador C++17.

Execute na raiz do repositório, em Bash.

```bash
mkdir -p build/tests
g++ -O3 -std=c++17 tests/detector.cpp -o build/tests/detector
./build/tests/detector
javac -encoding UTF-8 -d build/tests src/main/java/io/github/marcoferrera/drums/HitGate.java src/main/java/io/github/marcoferrera/drums/ReferenceTone.java tests/*.java
java -cp build/tests io.github.marcoferrera.drums.HitGateTest
java -cp build/tests io.github.marcoferrera.drums.ToneTest
gradle assembleDebug assembleRelease bundleRelease lintDebug
```

O [fluxo Android](../.github/workflows/android.yml) compila as arquiteturas arm64-v8a, armeabi-v7a e x86_64. Os arquivos ficam em `build/outputs/apk` e `build/outputs/bundle`. O APK de debug serve para desenvolvimento. O APK e o AAB de distribuição saem sem assinatura da integração contínua. Mantenha chaves e senhas fora do Git.

Para testar a abertura no emulador, execute [Teste de abertura](../.github/workflows/device.yml) em Actions, informando o identificador numérico de uma execução Android bem-sucedida deste repositório com artefatos ainda disponíveis. Confira as capturas anexadas à execução.

## Caminho do áudio

A atividade em `src/main/java/io/github/marcoferrera/drums` coordena a tela, preferências e captura mono PCM de 16 bits a 22.050 Hz. O trabalho de áudio ocorre fora da interface. A ponte JNI chama [engine.cpp](../src/main/cpp/engine.cpp). A pausa da atividade invalida resultados anteriores.

O detector de ataques em `HitGate.java` acompanha o ruído local em blocos de 256 amostras. Cada ataque abre uma janela de 4.608 amostras (209 ms). Durante uma medição, outra subida forte pode substituir a janela após sua metade. A FFT contínua só é solicitada quando o espectro está aberto.

O motor descarta as 256 primeiras amostras, aplica Hann a 4.096 amostras e completa a FFT até 8.192 pontos. Compara a energia do início e do fim, procura picos locais na faixa da peça e verifica evidência de uma fundamental uma oitava abaixo. Picos concorrentes sem relação harmônica, saturação e sustentação sem queda suficiente podem motivar uma nova tentativa. A referência escolhida só participa da avaliação de ±2 Hz.

`ReferenceTone.java` combina um ataque específico da peça e uma nota sustentada com harmônicos. O canal de mídia tenta 48 kHz e depois 44,1 kHz. A captura fica suspensa durante a reprodução e por 250 ms ao fim, para reduzir a leitura de ecos.

## Revisão antes de publicar

- Execute os testes em [tests](../tests) e registre limitações e resultados em [TESTES.md](TESTES.md).
- Confira número de versão, assinatura compatível, permissão exclusiva de microfone e instalação sobre a versão anterior.
- Use o nome `MirandaTune-Drums.apk` na publicação para preservar o download direto. Inclua o SHA-256 e mantenha o histórico atualizado.
- Ao abrir uma issue, informe versão, modelo, Android, condição de teste e resultado esperado e observado. Evite dados pessoais.
