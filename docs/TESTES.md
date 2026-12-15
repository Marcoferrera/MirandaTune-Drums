# Registro de testes · MirandaTune Drums

## 15/12/2026 · Antes da revisão 1.1

[APK 1.0.2](https://github.com/Marcoferrera/MirandaTune-Drums/releases/tag/v1.0.2) de 758779 bytes. Referência do código para a comparação local em [`a64236d`](https://github.com/Marcoferrera/MirandaTune-Drums/tree/a64236d). [Compilação e testes](https://github.com/Marcoferrera/MirandaTune-Drums/actions/runs/49438426025) · [Teste histórico de abertura em emulador](https://github.com/Marcoferrera/MirandaTune-Drums/actions/runs/49439397678).

O primeiro relato apontou ausência de som. A versão 1.0.2 passou a verificar o avanço da reprodução no canal de mídia, com segunda taxa de saída, aviso de volume zerado e retomada do microfone. O emulador registrou 96.000 amostras em dois segundos. Falta confirmar a audibilidade no alto-falante e nos fones.

O detector aceitou seis tons com decaimento e ruído leve e rejeitou silêncio e ruído gaussiano. Maior desvio observado de 0,034 Hz. A seleção pelo pico mais forte pode confundir um harmônico com a fundamental.

Reexecução local em Windows x64 com Clang, C++17 e otimização O3. Cada par mostra entrada e saída em Hz.

196 → 196,028 · 146,83 → 146,845 · 110 → 110,021 · 98 → 97,9752 · 65,41 → 65,3765 · 95 → 94,966

O teste de sinal injeta amostras diretamente no detector. Ele não inclui o microfone, a interface ou a latência do aparelho.

## Validação física pendente

Em modo avião, conferir permissão negada, retomada após pausa e reprodução de referência sem leitura do próprio som. Usar outro afinador calibrado, manter distância e volume constantes e repetir dez vezes por peça, incluindo batidas fracas, fortes e próximas. Repetir com ruído. Contabilizar ausências como falhas e medir o tempo até a primeira indicação estável por vídeo. Não anexar áudio ou dados pessoais.

| Data e versão | Aparelho e Android | Instrumento e condição | Referência e leitura | Tentativas e acertos | Falsos verdes | Latência mediana e p95 | Observações |
|---|---|---|---|---|---|---|---|
| Pendente | — | — | — | — | — | — | — |
