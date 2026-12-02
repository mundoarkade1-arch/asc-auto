# Captura de Homologacao USB Offline

## Operacao
1. Abra **Captura de Homologacao** antes de conectar o cabo.
2. Toque em **Iniciar**.
3. Conecte o cabo diretamente na Kinup.
4. Deixe o aplicativo em primeiro plano ou respeite a notificacao persistente.
5. Toque em **Pausar** se for necessario interromper temporariamente o registro.
6. Finalize a captura e exporte o ZIP.

A captura continua em segundo plano por meio do Foreground Service. Os eventos sao recebidos por BroadcastReceiver e snapshots; nao ha polling USB continuo.

Iniciar automaticamente ao conectar o cabo nao e possivel para todos os papeis USB: o fluxo de abertura existente depende do intent publico de dispositivo conectado em modo Host. Android 14/MIUI pode restringir inicios em background; para homologacao, abra ASC Auto e inicie a captura manualmente antes de ligar o cabo.

## Dados observados
O ASC coleta informacoes retornadas por APIs publicas:
- snapshots e eventos de `UsbManager.getDeviceList()` para USB Host;
- objetos de `UsbManager.getAccessoryList()` e descritores publicos do UsbAccessory;
- `Intent.ACTION_BATTERY_CHANGED`/`BatteryManager.EXTRA_PLUGGED` e eventos publicos de energia;
- VID/PID, classe, interfaces, endpoints e permissao quando um `UsbDevice` esta visivel;
- erros de enumeracao/operacao realizados pelo proprio ASC Auto;
- visibilidade do pacote Android Auto consultado explicitamente.

A fonte de energia de `BatteryManager` nao e um detector de dados USB. Um telefone pode estar no papel USB peripheral/device sem qualquer `UsbDevice` aparecer em `getDeviceList()`. A lista vazia nao prova desconexao fisica. A feature `USB Host` ou `USB Accessory` apenas indica suporte, nao o modo negociado no momento.

Aplicativos comuns nao recebem uma API publica estavel para ler papel USB de dados, estado `configured`, funcoes MTP/PTP ou reinicializacoes internas do controlador. O ASC nao usa root, reflection, propriedades privadas, sysfs, Logcat de terceiros ou `ACTION_USB_STATE` como API publica. `adb shell dumpsys usb` e evidencia externa de desenvolvimento, nao e incorporada como se fosse uma observacao do app.

O PackageManager pode informar que o pacote Android Auto esta instalado/visivel, mas nao revela processo ativo, projecao estabelecida, SSL/TLS ou autenticacao. O protocolo Android Auto nao e implementado pelo ASC Auto.

## Relatorio ZIP
- report.html
- events.json
- usb_devices.json
- usb_state.json
- diagnosis.json (findings A-H com status, evidencia, horario, origem, confianca e proxima acao)
- session_info.json
- diagnostics.txt
- errors.txt
- README.txt

Arquivos sao gravados em cache privado e compartilhados por FileProvider. Dados pessoais desnecessarios, serial do UsbAccessory, tokens e chaves nao sao incluidos.
