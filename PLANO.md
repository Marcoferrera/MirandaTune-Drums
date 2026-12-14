# MirandaTune · Plano de separação e registro de decisões

Base preservada em [Marcoferrera/Mirandatune, revisão d89ed7c](https://github.com/Marcoferrera/Mirandatune/tree/d89ed7c). Aprovação do estilo A em 14 de dezembro de 2026.

## Diagnóstico
O app Flutter combinava uma entrada comum, menus, uma ponte FFI e uma biblioteca C++ com dois detectores. A equalização de parafusos seguia outro caminho em Dart. A seleção atual prioriza o afinador por nota, sem incluir o equalizador de parafusos. A implementação original de Cordas usava 4.096 amostras a 22.050 Hz, processamento via compute e uma média de três resultados. A tolerância podia continuar verde até 15 cents. Bateria acumulava 6.144 ou 8.192 amostras, bloqueava batidas por 600 ms e calculava no fluxo da tela. Esses pontos podem explicar atrasos. Não há diagnóstico confirmado de travamento em aparelho.

## Etapas e decisões
1. Manter o original intacto e publicar repositórios independentes sob MIT, conservando os créditos. Identificadores io.github.marcoferrera.strings e io.github.marcoferrera.drums.
2. Recriar as telas em Java nativo para Android 8 ou posterior, com C++ por JNI e sem runtime Flutter. Manter apenas o detector necessário. Usar fundo azul muito escuro, contraste alto, texto junto das cores, Sobre no topo e recursos secundários em diálogos. O conteúdo principal é fixo, as listas de escolha podem rolar.
3. Capturar PCM mono a 22.050 Hz em uma tarefa dedicada. Liberar o microfone em pausa, descartar resultados antigos e suspender a captação ao tocar uma referência. Sem login, internet, telemetria ou exportação de logs. Preferências locais.
4. Strings usa YIN com confiança mínima de 0,75 e tolerância fixa de ±5 cents. Janela de 104,5 ms com passo de 29 ms. Afinação automática por proximidade ou manual. O cromático permite medir fora dos presets. Uma afinação personalizada é mantida localmente. Referências sintetizadas.
5. Drums usa janela de entrada de 209 ms, passo de 46 ms e análise espectral com janela Hann de até 4.096 amostras e FFT de 8.192 pontos. O alvo não entra na escolha do pico. A leitura representa o pico dominante na faixa da peça, que pode ser um harmônico. Tolerância inicial de ±2 Hz. Seleção de nota, Hz, sugestões por diâmetro e estilo, guia e espectro sob demanda. As sugestões são pontos de partida. A posição antes reservada à calibração controla a duração do resultado. Não há compensação automática de latência.
6. Compilar APK e AAB independentes. Assinar localmente com chaves separadas mantidas fora do Git. Preservar cópia segura de cada chave e senha antes da distribuição. Não há conta Play Console vinculada.
7. Validar primeiro com sinais conhecidos e depois em aparelho. As janelas calculadas não são medidas de latência de ponta a ponta.

## Aceite em aparelho
- Instalar ambos lado a lado, ativar modo avião, testar permissão negada, retomada, alternância de apps e referência sonora. Nenhuma nota deve surgir da reprodução do próprio app.
- Tocar dez vezes cada corda isolada incluindo o Si grave do baixo. Comparar com referência externa e anotar acerto, erros de oitava, leituras ausentes e tempo até a primeira leitura. Conferir se verde corresponde ao limite e se o indicador volta para espera após silêncio.
- Em cada peça fazer dez batidas espaçadas, depois rápidas. Medir com referência independente, mudar o alvo mantendo o som e verificar se a leitura permanece estável. Testar ruído de sala e ressonância próxima.
- Registrar modelo, versão Android, erro absoluto, mediana e percentil 95 dos tempos. Priorizar correções para falsos verdes, áudio preso e leituras com origem duvidosa. Não prometer 100% de acerto a partir de sinais sintéticos.

## Versão 1.0.1
Proposta B aprovada para a marca. Ícone adaptativo, arte de abertura e banner em azul e verde-menta. Sem alterações no algoritmo de áudio ou no layout da tela de afinação.
