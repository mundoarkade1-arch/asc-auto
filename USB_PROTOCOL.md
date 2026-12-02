# USB, papel do telefone e limites do Android Auto

## O que `UsbManager` observa

`UsbManager.getDeviceList()` e as actions `USB_DEVICE_ATTACHED/DETACHED` cobrem dispositivos USB conectados enquanto o telefone atua como **USB Host**. A lista vazia significa somente que nenhum `UsbDevice` Host foi enumerado para o aplicativo. Ela nao significa que o conector esteja fisicamente desconectado.

No modo de **USB peripheral/device**, o telefone e o dispositivo no barramento e a central/computador e o Host. A API publica `UsbManager` do Android 14 nao fornece ao aplicativo comum o papel de dados atual, estado `connected/configured`, funcoes MTP/PTP nem informacoes completas do controlador. O SDK publico API 34 foi verificado no `android.jar`: ele nao expoe `UsbPort`/`UsbPortStatus` nem metodos publicos para ler o papel negociado.

`UsbManager.getAccessoryList()` e as actions de UsbAccessory sao APIs publicas distintas. Um `UsbAccessory` retornado e evidencia positiva de um objeto no modo Android Accessory; a feature `android.hardware.usb.accessory` apenas indica suporte do dispositivo e nao prova que esse modo esteja ativo.

Android USB Accessory (AOA) e uma modalidade especifica, diferente do modo USB peripheral generico (como MTP/ADB) e diferente do protocolo Android Auto. A presenca de uma feature Accessory nao significa que o acessorio Kinup foi identificado ou que o Android Auto iniciou.

`BatteryManager.EXTRA_PLUGGED` informa a fonte de energia, nao a funcao de dados. No POCO X5 Pro, conectado ao computador por MTP durante a auditoria, `dumpsys usb` mostrou `current_mode=ufp`, `data_role=device`, `configured=true` e `current_functions=MTP`, enquanto `dumpsys battery` mostrou `AC powered=true` e `USB powered=false`. Portanto, nem uma lista Host vazia nem a fonte de bateria identificam sozinhas o estado do cabo de dados.

## Visibilidade de baixo nivel

O `ACTION_USB_STATE`, as props/sysfs do controlador, `dumpsys usb` e os logs do sistema sao sinais de implementacao/diagnostico do sistema; nao sao uma API publica estavel para um aplicativo comum. O ASC Auto nao os consulta por broadcasts internos, reflection, root, leitura de sysfs, permissao privilegiada ou Logcat de terceiros. ADB autorizado pode consultar `dumpsys usb` durante desenvolvimento, mas esse resultado deve ser identificado como evidencia externa, separada do relatorio coletado pelo app.

No Android 14/MIUI, a role USB e os perfis de energia tambem podem ser mediados pelo fabricante. O ASC Auto registra apenas os objetos e broadcasts publicos que recebe e declara como inconclusivo qualquer estado que esses APIs nao exponham.

A abertura automatica configurada no ASC e limitada a intents de `USB_DEVICE_ATTACHED` em modo Host. Ela nao e um observador universal de cabo conectado ao telefone como peripheral; o ASC nao pode iniciar-se a partir de um evento privado de role USB.

## Interpretacao e diagnostico

O relatorio 0.1.7 produz oito findings (A-H), cada um com status, descricao, evidencia, horario, origem, confianca e proxima acao:

| Categoria | O que pode ser afirmado |
|---|---|
| A — Conexao fisica | Somente sinal publico observado ou ausencia de sinal; ausencia nao prova desconexao. |
| B — Configuracao USB | Estado configurado/negociado nao exposto por API publica de app. |
| C — Telefone como Host | Um ou mais `UsbDevice` enumerados comprovam enumeracao Host naquele instante. |
| D — Telefone como peripheral | `UsbAccessory` e evidencia positiva AOA; sua ausencia nao revela o papel USB atual. |
| E — USB sem Android Auto | A presenca USB nao revela uma sessao Android Auto ativa. |
| F — Pacote Android Auto | PackageManager pode informar visibilidade do pacote; nao informa servico/sessao ativa. |
| G — Falha de comunicacao/autenticacao | Apenas erros do proprio ASC podem ser registrados; falhas internas Android Auto/SSL nao sao acessiveis. |
| H — Resultado Kinup | Inconclusivo ate uma tentativa fisica com a central e evidencias do sistema Android Auto. |

O aplicativo nao solicita permissao USB so para inspecionar, nao abre descritores automaticamente e nao emite comandos para trocar o modo USB.

## Android Auto

O ASC Auto consulta somente a visibilidade do pacote oficial `com.google.android.projection.gearhead`. O protocolo Android Auto, transporte de video/audio, sessao USB, SSL/TLS e autenticacao nao estao implementados. Um pacote instalado/visivel, uma feature Host/Accessory e um objeto USB nao demonstram projecao.

Os registros historicos `AUTH_FAILED_OBSOLETE_SSL(75)` e `SSL_NEGOTIATION_FAILED_OBSOLETE_SSL_USB` nao foram reproduzidos nesta auditoria e nao identificam, isoladamente, uma falha de enumeracao USB. O Android Auto e a central Kinup precisam estabelecer a sessao real; o ASC nao pode substituir ou inspecionar essa negociacao por APIs comuns.

## Referencias Android

- [USB Host](https://developer.android.com/develop/connectivity/usb/host)
- [USB Accessory](https://developer.android.com/develop/connectivity/usb/accessory)
- [UsbManager API](https://developer.android.com/reference/android/hardware/usb/UsbManager)
- [BatteryManager API](https://developer.android.com/reference/android/os/BatteryManager)
