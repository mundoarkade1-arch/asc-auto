# Captura de Homologacao USB Offline

## Operacao
1. Abra **Captura de Homologacao** antes de conectar o cabo.
2. Toque em **Iniciar**.
3. Conecte o cabo diretamente na Kinup.
4. Deixe o aplicativo em primeiro plano ou respeite a notificacao persistente.
5. Toque em **Pausar** se for necessario interromper temporariamente o registro.
6. Finalize a captura.
7. Use **Exportar ZIP** e compartilhe o arquivo com o tecnico.

A captura continua em segundo plano por meio de um Foreground Service durante uma sessao ativa. Android 14 exige notificacao persistente.

## Dados observados
O ASC coleta apenas informacoes publicas:
- attached/detached USB;
- VID/PID e nomes publicos;
- interfaces e endpoints;
- permissao concedida ou negada;
- abertura e fechamento do descritor;
- estado publico do Android;
- pacote Android Auto visivel ao aplicativo.

O aplicativo nao acessa Logcat de outros aplicativos, nem a autenticacao interna Android Auto.

## Report ZIP
- report.html
- events.json
- usb_devices.json
- session_info.json
- diagnostics.txt
- errors.txt
- README.txt

Arquivos sao gravados em cache privado e compartilhados por FileProvider.
