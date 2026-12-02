# Estado do Projeto

## Candidata 0.1.7
- Branch de trabalho: `feature/usb-diagnostic-audit`; `main` nao recebeu merge.
- Projeto Android nativo Kotlin (nao Flutter), compileSdk 35/targetSdk 35.
- Versao candidata: `0.1.7`, versionCode 8; release de producao nao publicada.
- Diagnostico diferencia UsbDevice visivel em modo Host, UsbAccessory e sinais de energia.
- Captura usa BroadcastReceiver, snapshots e APIs publicas; polling de 1,5 s removido.
- Relatorio inclui diagnostico A-H com evidencia, timestamp, origem, confianca e acao recomendada.
- Papel USB de dados/configuracao, dados de baixo nivel do controlador e sessao interna Android Auto permanecem fora das APIs publicas de aplicativo.
- Perfil debug usa `com.ascauto.app.debug` para permitir testes no POCO sem substituir a instalacao assinada.

## Evidencia e bloqueios
- POCO 22101320G, Android 14/API 34, ADB autorizado.
- Durante a captura 0.1.6, os dados do sistema registrados perto de 15:01:30 mostraram USB conectado/configurado em MTP; estado atual via ADB: `data_role=device`, `current_functions=MTP`, `host_connected=false`.
- `dumpsys battery` reportou AC powered e USB powered=false mesmo com o link MTP; fonte de bateria nao prova nem exclui transporte USB de dados.
- O zero de `UsbManager.getDeviceList()` na captura 0.1.6 e coerente com o telefone em papel periferico perante o computador; nao prova falha com a Kinup.
- A Kinup nao foi conectada durante esta tarefa; VID/PID e compatibilidade permanecem desconhecidos.
- Android Auto 18.1.664444-release esta instalado/visivel, mas nao ha API publica para observar estado de sessao, SSL ou autenticacao.
- Eventos historicos `AUTH_FAILED_OBSOLETE_SSL(75)` e `SSL_NEGOTIATION_FAILED_OBSOLETE_SSL_USB` nao foram reproduzidos nem correlacionados a esta sessao.
- Commit `1b38b1f` enviado somente para `feature/usb-diagnostic-audit`; CI e workflow manual de candidata assinada passaram.
- APK candidata 0.1.7 baixada e validada com `apksigner`; SHA-256 do certificado igual ao APK 0.1.6 instalado. SHA-256 do arquivo consta em `TESTING.md`.
- Os testes instrumentados compilaram, mas a instalacao foi recusada pelo Android/MIUI com `INSTALL_FAILED_USER_RESTRICTED`; a candidata nao foi instalada e nenhuma restricao foi contornada.
- Nenhuma release de producao ou merge para `main` foi criado.

## Proximo passo
- Instalar e validar a candidata no POCO somente por um fluxo autorizado pelo usuario; preservar a instalacao de referencia 0.1.6 enquanto isso nao for permitido.
- Para homologar Kinup, iniciar captura antes de conectar, realizar tentativa Android Auto real e guardar o ZIP.
- Nao publicar/mesclar ate autorizacao explicita e testes de qualidade.
