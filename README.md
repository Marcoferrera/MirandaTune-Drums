# MirandaTune Drums

Afine caixa, dois tons, surdo e bumbo por frequência ou nota. Android 8 ou superior. Funciona offline e usa apenas a permissão de microfone.

**[⬇ Baixar APK assinado para Android](https://github.com/Marcoferrera/MirandaTune-Drums/releases/latest/download/MirandaTune-Drums.apk)** · [Versões e SHA-256](https://github.com/Marcoferrera/MirandaTune-Drums/releases) · [Privacidade](PRIVACIDADE.md)

![MirandaTune Drums](docs/banner.png)

Abra o APK no celular. Se o Android pedir, autorize a instalação pelo navegador usado no download. Para atualizar, instale sobre a versão assinada anterior. Os arquivos de código-fonte da seção Releases são destinados ao desenvolvimento.

## Como afinar

<details>
<summary>Ver a tela da versão em teste</summary>

<img src="docs/tela.png" alt="Tela do afinador no Android" width="280">

</details>

1. Deslize até a peça e toque em **Ref.** para escolher uma nota ou definir os Hz. As sugestões por estilo e diâmetro são pontos de partida.
2. Use **Ouvir referência** para escutar o alvo por dois segundos. Verifique o volume de mídia e a saída Bluetooth se não ouvir a nota.
3. Abafe as outras peças e bata no centro da pele. A indicação verde admite até 2 Hz de diferença. Ajuste aos poucos e repita a batida.

Toque na frequência para abrir o espectro e no resultado para consultar o guia. **Ajustar resposta** altera o tempo de exibição da leitura. A frequência estimada pode divergir da fundamental quando várias peças ressoam juntas.

## Desenvolvimento da versão 1.1.0

A versão em teste distingue ataque e sustentação, rejeita sinais ambíguos e usa um timbre de referência por peça. Se aparecer **Bata novamente**, reduza a ressonância das outras peças e repita.

O link no topo aponta para a última versão publicada. A branch `main` pode conter mudanças em avaliação. Veja o [registro de testes](docs/TESTES.md) para distinguir resultados de laboratório e medições em instrumentos reais.

[Compilar e contribuir](docs/DESENVOLVIMENTO.md) · [Histórico](CHANGELOG.md) · [Relatar problema](https://github.com/Marcoferrera/MirandaTune-Drums/issues) · [Material de divulgação](docs/LOJA.md) · [Licença MIT](LICENSE)
