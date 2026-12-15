# Registro de testes · MirandaTune Drums

## 15/12/2026 · Versão 1.1.0 em validação

[Código testado](https://github.com/Marcoferrera/MirandaTune-Drums/tree/4d6bd71) · [Compilação, testes e lint](https://github.com/Marcoferrera/MirandaTune-Drums/actions/runs/49536553782) · [Emulador](https://github.com/Marcoferrera/MirandaTune-Drums/actions/runs/49537029877) · [Reproduzir testes](DESENVOLVIMENTO.md)

O APK de distribuição local tem 775.163 bytes. Assinaturas v2 e v3, certificado compatível com a versão publicada, alinhamento de 16 KiB e permissão exclusiva de microfone foram verificados. A verificação da assinatura do AAB passou. O emulador utilizou a variante de debug.

A suíte anterior passou novamente. Os resultados numéricos adicionais abaixo foram obtidos com Clang em Windows x64. O GitHub Actions também executou os testes em Linux.

| Verificação | Método | Resultado |
|---|---|---|
| Detector por peça | 485 frequências inteiras de 40 a 260 Hz, distribuídas pelas cinco faixas com segundo harmônico e decaimento | 485 aceitas. Maior erro de 0,035 Hz |
| Fundamental e rejeição | 48 Hz com segundo harmônico mais forte, sinal válido de 150 Hz e quatro adversos | Aceitou os dois válidos. Rejeitou mistura de 92 e 129 Hz, tom contínuo, tom fora da faixa e saturação |
| Ataque | 180 blocos de 256 amostras com dois ataques de intensidades diferentes | Eventos de início e fim nos quatro blocos esperados |
| Referências | 5 perfis × 7 frequências × 2 taxas de saída | 70 combinações aprovadas quanto à duração, envelope, fundamental e harmônico superior |
| Emulador | Android 15 x86_64, permissão pré-concedida | Abriu, exibiu Sobre e opções, completou a referência de 196 Hz e voltou a aguardar a batida |

### Ensaio complementar com arquivos de percussão

Os cinco OGG do projeto anterior foram convertidos para PCM mono de 16 bits a 22.050 Hz e processados em blocos de 256 amostras pelo HitGate e pelo detector C++. Houve um ataque por arquivo.

| Arquivo | Peça | Resultado |
|---|---|---|
| tom_high.ogg | Tom 1 | 163,53 Hz |
| tom_mid.ogg | Tom 2 | 132,14 Hz |
| tom_low.ogg | Surdo | 101,54 Hz |
| kick.ogg | Bumbo | Inconclusivo. Picos próximos em intensidade a 64,6 e 51,1 Hz |
| snare.ogg | Caixa | Inconclusivo. Picos a 180,3 e 204,6 Hz, entre outros |

Esses arquivos não têm frequência certificada e não fazem parte da suíte pública. As três leituras não comprovam acerto. É preciso medir a frequência de rejeição em caixa e bumbo reais antes de ajustar os limiares. O teste de reprodução no emulador também não garante audibilidade em um alto-falante físico.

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
