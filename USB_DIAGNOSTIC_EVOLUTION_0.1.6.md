# Evolucao do Diagnostico USB - 0.1.6

## Problemas encontrados
- A captura registrava dispositivos somente por eventos, sem snapshot inicial.
- Uma consulta Android Auto usando um unico booleano misturava pacote ausente e pacote nao visivel.
- O receiver estatico e o receiver dinamico podiam duplicar registros.
- Configuracoes USB nao eram registradas.
- Relatorios nao distinguiam observacao, inconclusividade e teste nao realizado.

## Correcoes
- Snapshot inicial com UsbManager ao iniciar.
- Polling continuo de dispositivos e autorizacao.
- Eventos deduplicados por componente, tipo, detalhes e janela temporal.
- Registro de nome, VID/PID, classes, configuracoes, interfaces e endpoints.
- packageName Android Auto registrado em `<queries>` sem QUERY_ALL_PACKAGES.
- Estados Android Auto: INSTALLED_AND_VISIBLE, NOT_INSTALLED_OR_NOT_VISIBLE e QUERY_INCONCLUSIVE.
- Relatorio com homologationSummary e limitacoes explicitas.
- Receiver estatico pode retomar uma captura persistente e iniciar o Foreground Service.

## Validado
- Unit tests aprovados.
- Android lint aprovado.
- Debug APK aprovado.
- Release APK aprovado.
- APK instrumentado compilado.
- Sessao sem dispositivos coberta por teste.
- Dedupe de eventos coberto por teste.
- No hardware fisico durante esta etapa: Kinup nao conectada.

## Identificacao de dispositivos no Android 14
O aplicativo pode identificar corretamente dispositivos que o UsbManager retorna no Host USB e seus descritores publicos. Nao pode afirmar que nenhum dispositivo fisico existiu se UsbManager nao o retornou. Nenhum dispositivo da Kinup foi declarado detectado nesta auditoria sem hardware.
