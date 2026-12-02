# Auditoria tecnica USB — ASC Auto 0.1.7

Data da validacao local: 2026-12-02.

## Conclusao

A causa do diagnostico incorreto foi a interpretacao de uma lista `UsbManager.getDeviceList()` vazia como se provasse que nao havia conexao USB. Essa API enumera dispositivos quando o telefone atua como USB Host; ela nao permite concluir que o telefone esteja fisicamente desconectado nem identificar o papel peripheral/device.

A candidata 0.1.7 separa enumeracao Host, objetos `UsbAccessory`, fonte de energia e estado desconhecido. Tambem documenta explicitamente os limites das APIs publicas. Isso corrige a inferencia excessiva; nao implementa o protocolo Android Auto e nao comprova compatibilidade com a Kinup.

## Aparelho e versoes

- POCO X5 Pro 5G, modelo `22101320G`.
- Android 14, API 34.
- ADB autorizado durante a validacao.
- O aplicativo de producao instalado continuou sendo ASC Auto 0.1.6, versionCode 7. A candidata debug 0.1.7 nao foi instalada.
- Android Auto visivel no aparelho em verificacao anterior: `18.1.664444-release`. Visibilidade do pacote nao demonstra servico ativo nem sessao de projecao.

## Evidencias USB

Durante a verificacao ADB de 2026-12-02, o POCO estava conectado ao computador de desenvolvimento. `dumpsys usb` retornou:

```text
current_functions=MTP
connected=true
configured=true
host_connected=false
current_mode=ufp
data_role=device
usb_data_status=unknown
```

`dumpsys battery` retornou:

```text
AC powered: true
USB powered: false
```

Isso evidencia o telefone no papel peripheral/device para essa conexao com o computador, apesar de MTP e de o enlace estar configurado. A fonte informada pela bateria nao descreve o papel de dados.

Na captura ASC Auto 0.1.6 analisada anteriormente, `usbDeviceCount` foi `0`. O registro do sistema consultado via ADB perto de 15:01:30 indicou `USB_STATE=CONNECTED` e `USB_STATE=CONFIGURED`; os registros USB do sistema daquele intervalo mostraram conexao MTP/device com o computador. Essa evidencia externa explica por que a lista Host vazia nao podia ser usada como prova de desconexao. Ela nao e um dado que um aplicativo comum possa obter por API publica, e nao e evidência de uma conexao com a Kinup.

Nenhum `UsbDevice` da Kinup, VID/PID, fabricante, modelo, interfaces ou endpoints da Kinup foram observados. Nenhum `UsbAccessory` da Kinup foi identificado. Nao ha evidencia de concessao/negacao de permissao USB para a Kinup nem de negociacao Android Auto, SSL ou autenticacao.

## Limites tecnicos

- `UsbManager.getDeviceList()` e `ACTION_USB_DEVICE_ATTACHED/DETACHED` cobrem objetos USB Host.
- `UsbManager.getAccessoryList()` e as actions Accessory sao APIs separadas, especificas para um objeto Android USB Accessory/AOA. A ausencia de objeto nao revela o papel USB atual.
- No SDK publico API 34 usado pelo aplicativo, nao ha API publica para ler papel USB de dados, estado `connected/configured`, modo MTP/PTP ou velocidade do link.
- `BatteryManager.EXTRA_PLUGGED` informa fonte de energia, nao a negociacao de dados.
- A consulta do pacote Android Auto informa apenas disponibilidade/visibilidade; nao informa servico em execucao, sessao, protocolo, TLS ou autenticacao.
- O ASC Auto nao consulta Logcat privado de outros aplicativos, propriedades ocultas, sysfs, reflection ou root.
- O papel observado por ADB pertence a conexao com o computador durante o desenvolvimento. O resultado de uma tentativa na Kinup permanece desconhecido.

## Alteracoes da candidata

- A classificacao USB nao declara desconexao quando a enumeracao Host esta vazia.
- Snapshots publicos registram objetos Host/Accessory, fonte de energia, horario de parede e timestamp monotonicamente crescente; o polling repetitivo foi removido.
- O relatorio inclui estado USB e oito findings A-H com status, evidencia, origem, horario, confianca e recomendacao.
- A consulta Android Auto inclui versao do pacote quando visivel, sem afirmar estado interno.
- A captura registra descritores USB acessiveis sem ler numero de serie; nomes de descritores de string nao sao consultados sem permissao. Falhas de leitura dos descritores sao representadas como eventos de erro.
- A interface e a documentacao diferenciam estado observado, inferencia e dado nao acessivel.
- O variant debug usa `com.ascauto.app.debug`, permitindo coexistencia com o app de producao instalado sem substitui-lo.

## Validacao

| Verificacao | Resultado |
|---|---|
| `git diff --check` | Aprovado antes do commit |
| `testDebugUnitTest` | Aprovado: 25 testes, 0 falhas |
| `lintDebug` | Aprovado |
| `assembleDebug` | Aprovado; gerado `com.ascauto.app.debug`, 0.1.7-debug, versionCode 8 |
| `assembleRelease` local | Compilado como APK unsigned; secrets oficiais nao estao disponiveis localmente |
| `connectedDebugAndroidTest` | APKs instrumentados compilaram, mas 0 testes iniciaram: instalacao recusada pelo Android/MIUI com `INSTALL_FAILED_USER_RESTRICTED` |
| Instalacao da candidata no POCO | Nao realizada; nenhuma restricao de instalacao foi contornada |
| Teste fisico com Kinup | Nao realizado |
| CI GitHub | Aprovado para o commit `1b38b1f` (run `46953089673`) |
| Workflow manual de candidata | Aprovado (run `46953108506`); APK assinado baixado e verificado |
| Certificado do APK candidato | SHA-256 igual ao APK 0.1.6 instalado no POCO |
| Identidade e SHA-256 do APK candidato | `com.ascauto.app`, versionCode 8, 0.1.7; `E8F999ED00FAD48E0924F964720F6E6A494F097BC39EE020991CCB246BC98654` |

APKs locais:

- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release local sem assinatura: `app/build/outputs/apk/release/app-release-unsigned.apk`
- Candidata assinada: `app/build/outputs/candidate-0.1.7/app-release.apk`

## Proxima homologacao fisica

1. Resolver a restricao de instalacao do POCO por um fluxo normal autorizado pelo usuario; nao contornar a restricao nem substituir a referencia 0.1.6 sem autorizacao.
2. Abrir Captura de Homologacao e iniciar a captura antes de conectar o cabo a Kinup.
3. Registrar no local se a conexao e direta, qual porta/cabo/adaptador foi usado e o horario; nao assumir que energia ou lista Host vazia significa desconexao.
4. Exportar o ZIP e verificar `events.json`, `usb_devices.json`, `usb_state.json`, `diagnosis.json` e `errors.txt`.
5. Confirmar no Android Auto visivel ao usuario se houve projecao. Comparar horarios, identificadores e objetos realmente coletados; nao concluir falha SSL sem evidencia.

O resultado Kinup so podera ser classificado apos essa conexao fisica real. A ausencia de dados publicos no ASC Auto deve permanecer inconclusiva.
