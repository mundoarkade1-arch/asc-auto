# Analise e correcao USB — ASC Auto 0.1.8

Data: 2026-12-02 (hora local; POCO em Android 14)
Branch: `feature/usb-diagnostic-audit`
Commit das correcoes: `927dfe33368aba75fac86709505d1a99d9f95512`

## Conclusao executiva

O POCO estava conectado ao computador por USB com MTP e ADB, mas atuando como
periferico USB (UFP/device). Nesse estado, `UsbManager.getDeviceList()` retorna
zero porque enumera dispositivos conectados quando o telefone atua como Host.
Logo, a lista Host vazia nao significava cabo desconectado. O proprio sistema
reportou `connected=true`, `configured=true`, `current_mode=ufp` e
`data_role=device`.

O Android SDK publico nao oferece ao ASC Auto uma API geral para consultar a
presenca fisica do cabo, o papel USB negociado, o estado `configured` ou a
sessao Android Auto. `UsbManager.getAccessoryList()` nao substitui essas APIs:
ele consulta o modo Android Open Accessory, nao uma sessao Android Auto.
`BatteryManager` reportou fonte AC no teste com o PC, embora o MTP estivesse
configurado. Portanto, nao ha correcao honesta que transforme uma lista Host
vazia em deteccao positiva da Kinup. A correcao adequada e preservar e expor
somente evidencias observaveis, registrar a saude do monitor e manter como
desconhecido o estado que o Android nao publica.

O ASC Auto 0.1.8 foi compilado, assinado, verificado, instalado e aberto no
POCO. A captura USB local funcionou com o telefone conectado ao PC. Isso nao
prova compatibilidade nem funcionamento com a Kinup.

## Diagnosticos localizados

### Pasta solicitada

O caminho `C:\Users\janie\Downloads\browser` nao existe. A pasta Downloads do
Windows foi confirmada como `C:\Users\janie\Downloads`; nela havia apenas
`asc-auto-0.1.1.apk` e `desktop.ini`. Nao foram encontrados nesse caminho
relatorios TXT, ZIP, logs ADB, JSON, arquivos da versao 0.1.7 ou outros
registros de USB/Android Auto/Kinup. Nenhum arquivo original foi alterado.

### Registros existentes no repositorio

- `ANALISE-USB-ASC-AUTO-0.1.7.md`: registro da verificacao anterior do POCO,
  Android 14/API 34 e MTP/device durante conexao com computador; declara
  explicitamente que a Kinup nao foi identificada e que a candidata 0.1.7 nao
  havia sido instalada naquela verificacao.
- `USB_DIAGNOSTIC_EVOLUTION_0.1.6.md`: descreve a evolucao da captura 0.1.6 e
  seus snapshots Host/Accessory; nao e um log bruto da Kinup.
- `USB_DIAGNOSTIC_BRANCH_REPORT.md`: relatorio da candidata 0.1.6,
  versionCode 7, incluindo hash e validacao da epoca; nao e evidencia de uma
  sessao Android Auto.
- `ANDROID_AUTO_AUDIT.md`: auditoria historica da versao 0.1.2. Sua observacao
  de pacote Android Auto ausente e antiga; nao deve ser confundida com o estado
  atual do POCO.

Os tres primeiros arquivos acima descrevem versoes/capturas diferentes. Nenhum
deles contem uma enumeracao VID/PID ou uma sessao USB da Kinup. Os dados atuais
foram obtidos separadamente via ADB e nao foram tratados como logs fornecidos
pela pasta ausente.

## Evidencia ADB no POCO conectado ao PC

- ADB autorizado: serial `5a3338e6`; modelo `22101320G` (POCO X5 Pro).
- Android 14, API 34; `ro.miui.ui.version.name=V816`.
- `dumpsys usb`: `current_functions=MTP`, `connected=true`, `configured=true`,
  `host_connected=false`, `current_mode=ufp`, `data_role=device` e
  `usb_data_status=unknown`.
- `sys.usb.config` e `sys.usb.state`: `mtp,adb`.
- `dumpsys battery`: `AC powered=true`, `USB powered=false`.
- `UsbManager` observado pelo aplicativo: zero `UsbDevice` Host e zero
  `UsbAccessory`. A tela da 0.1.8 exibiu “Nenhum dispositivo Host/Accessory
  visivel”, fonte AC, e explicou que isso nao prova desconexao fisica.
- Android Auto `com.google.android.projection.gearhead` instalado e visivel,
  versao `18.1.664444-release`. Isso comprova apenas a visibilidade do pacote,
  nao um servico ativo nem uma sessao de projecao.
- Os registros `dumpsys usb` incluem transicoes do sistema `USB_STATE=CONNECTED`
  e `USB_STATE=CONFIGURED`. Sao observacoes privilegiadas do sistema, nao
  broadcasts publicos que o ASC Auto possa usar como API.
- O logcat filtrado mostrou atividade de `UsbDeviceManager`/`UsbPortManager`,
  sem evidencia publica de uma sessao Android Auto. A ausencia de logs internos
  nao foi interpretada como ausencia de sessao.

O telefone permaneceu ligado ao computador durante essa observacao. Ela
reproduz USB como periferico/MTP, mas nao reproduz a central Kinup, seu cabo,
seu papel Host ou a negociacao Android Auto.

## Causa tecnica

1. `UsbManager.getDeviceList()` e os broadcasts
   `ACTION_USB_DEVICE_ATTACHED/DETACHED` cobrem dispositivos USB enumerados
   quando o telefone esta no papel Host. Android Auto por cabo normalmente
   exige observar o telefone no papel peripheral/device; portanto, a lista
   Host vazia e esperada e nao diagnostica o cabo.
2. `UsbManager.getAccessoryList()` e os broadcasts Accessory referem-se ao
   modo USB Accessory/AOA. Nao sao um detector generico de dispositivos
   perifericos nem da sessao Android Auto.
3. Na API publica Android 14 usada pelo projeto, `UsbManager` expoe as listas
   de dispositivos Host e Accessories, mas nao `UsbPort`, papel de dados,
   estado negociado/configurado ou link USB. `ACTION_USB_STATE` nao consta
   como contrato publico em `UsbManager`; o estado visto em `dumpsys` e
   acessivel ao ADB autorizado, nao ao aplicativo comum.
4. `BatteryManager.EXTRA_PLUGGED` descreve a fonte de energia, nao a funcao
   USB nem a negociacao de dados. Neste POCO, a ligacao MTP/ADB estava ativa e
   configurada enquanto `dumpsys battery` indicava AC e nao USB.
5. A consulta do pacote Android Auto nao revela estado interno, autenticacao,
   protocolo ou sessao. O ASC Auto tambem nao implementa o protocolo de
   projecao Android Auto.
6. Os registros de diagnostico gerais eram apenas memoria do processo, e a
   captura nao anotava explicitamente se o receiver dinamico de monitoramento
   havia sido registrado. Isso dificultava distinguir “nenhum evento observado”
   de “monitor nao iniciado” e perdia o historico geral ao encerrar o app.

Em resumo: a falha em identificar a Kinup nao pode ser atribuida a um VID/PID
desconhecido com os dados disponiveis. Nao ha evidencia de que o Android tenha
exposto um objeto USB Host/Accessory da central. O dado de Kinup continua
desconhecido; nao foi fabricado nem inferido do teste com PC.

## Correcoes implementadas na 0.1.8

- Versao atualizada para `0.1.8`, versionCode `9`.
- O historico de diagnostico passou a ser carregado no inicio do processo e
  salvo em armazenamento privado persistente, limitado aos 500 registros mais
  recentes. Os registros nao sao mais apagados ao atualizar a tela Diagnostico
  ou iniciar um scan USB; as datas agora incluem data e hora.
- Falhas de leitura ou gravacao do historico sao registradas explicitamente
  no log do Android e, quando possivel, no proprio historico.
- Resultado da permissao USB agora distingue `GRANTED`, `DENIED` e `UNKNOWN`.
  Callback sem o extra de permissao nao vira falsa negacao; o resultado e
  persistido no historico geral e, durante captura, no SQLite da sessao.
- A captura registra `USB_MONITOR_RECEIVER_REGISTERED`,
  `USB_MONITOR_RECEIVER_NOT_INITIALIZED` ou
  `USB_MONITOR_RECEIVER_INITIALIZATION_FAILED`, incluindo o estado no snapshot.
  Falhas de registro por `SecurityException` ou `IllegalArgumentException` nao
  sao convertidas em falso sucesso. Falha ao remover um receiver tambem deixa
  diagnostico.
- Eventos da sessao continuam persistidos no SQLite da captura, com
  deduplicacao e snapshots publicos. A tela/relatorio continuam separando
  enumeracao Host, Accessory, fonte de energia, configuracao USB nao exposta e
  visibilidade do pacote Android Auto.
- Lista vazia Host/Accessory nao e classificada como desconexao fisica. Nao
  foram adicionadas APIs privadas, reflection, leitura de propriedades
  escondidas, root ou acesso a logs privados de outros aplicativos.

## Testes e resultados

### Automatizados no computador

- `testDebugUnitTest`: 31 testes, 0 falhas; inclui classificacao de resultado
  ausente/granted/denied sem tratar ausencia do extra como negacao.
- `lintDebug`: aprovado.
- `assembleDebug`: aprovado.
- `assembleRelease`: aprovado como release local sem assinatura; as credenciais
  de assinatura nao estavam configuradas no ambiente local.
- `flutter analyze`: nao aplicavel; este repositorio e um projeto Android
  nativo Gradle/Kotlin, sem Flutter CLI/projeto Flutter.
- `git diff --check`: aprovado.

### Android instrumentado no POCO conectado ao PC

- Uma execucao anterior de `connectedDebugAndroidTest`, antes da ultima
  extensao de permissao, aprovou 7/7 testes no `22101320G - Android 14`.
  Cobriu lista Host vazia, papel/configuracao nao expostos, historico
  persistente, eventos duplicados, reinicializacao do repositorio, exportacao
  bem-sucedida e falha de exportacao explicitamente retornada.
- Na repeticao com a extensao final, Gradle compilou o APK de testes, mas a
  instalacao do APK de teste foi recusada pelo Android/MIUI:
  `INSTALL_FAILED_USER_RESTRICTED`; zero testes foram iniciados nessa
  repeticao. Nenhuma restricao foi contornada. O teste instrumentado novo de
  detalhes de permissao foi compilado, mas nao executado no aparelho; a
  classificacao pura GRANTED/DENIED/UNKNOWN foi coberta pelos testes JVM.
- O APK 0.1.8 final foi instalado como atualizacao do 0.1.8 anterior, mantendo
  a instalacao/dados, e `am start` abriu a tela principal. Nao foram
  encontrados `FATAL EXCEPTION` ou crash do ASC Auto no intervalo.
- Com MTP/ADB ativos no PC, a interface mostrou zero Host/Accessory e fonte
  AC, junto da advertencia correta de que isso nao prova desconexao.
- Na versao final instalada, uma captura iniciada na interface criou a sessao
  e registrou `USB_MONITOR_RECEIVER_REGISTERED`, `SESSION_START_REQUESTED` e
  `USB_STATE_SNAPSHOT`. A captura foi finalizada normalmente. Apos
  `force-stop` e reabertura, os seis eventos permaneceram visiveis, incluindo
  a inicializacao do receiver e `SESSION_FINISHED`.

Esses resultados sao testes automatizados e observacao do POCO ligado ao PC.
Nao sao um teste da Kinup. Nenhum teste simulado foi usado para declarar a
central funcional.

## APK candidato, assinatura e integridade

- Artefato: `app/build/outputs/candidate-0.1.8-verified/asc-auto-0.1.8-candidate/app-release.apk`
- Package: `com.ascauto.app`; versionName `0.1.8`; versionCode `9`.
- SHA-256 do APK: `FDE593C94DF9145FC795A8F6215F5159965278DA77FCB945473B1BEFB3ED5053`.
- `apksigner verify`: assinatura APK Signature Scheme v2 valida; um signatario.
- SHA-256 do certificado: `c0346e6254d3368720a546b8f1041b26259127fa3386fad514f1f5c1172adcf6`.
  O fingerprint coincide com o APK candidato 0.1.7 ja existente localmente.
- Instalacao e inicializacao da 0.1.8 no POCO: aprovadas.
- Nenhum release de producao foi criado.

## Commit e CI

- Branch: `feature/usb-diagnostic-audit`; `main` nao foi alterada.
- Commit das correcoes: `927dfe33368aba75fac86709505d1a99d9f95512`.
- CI do push: run `47010048601`, sucesso (testes unitarios, lint e APK debug).
- Workflow manual ASC Release Candidate: run `47010071904`, sucesso (testes,
  lint, assinatura/verificacao e artefato 0.1.8).
- O CI emitiu apenas um aviso nao bloqueante sobre a migracao do runtime
  Node.js 20/24 em `actions/upload-artifact@v4`.

## Limites e homologacao Kinup

Nao foi feita nova ida ao carro nem teste fisico na Kinup. Para provar a
compatibilidade real ainda seria necessario observar uma conexao fisica da
Kinup e uma projecao Android Auto visivel ao usuario. Isso pode confirmar o
comportamento da central, mas nao habilita o ASC Auto a ler papel/configuracao
USB privados por API publica. O ASC Auto 0.1.8 e um monitor diagnostico; nao
estabelece uma sessao Android Auto.

Se uma homologacao fisica for feita futuramente, a captura deve iniciar antes
da conexao. O relatorio deve registrar apenas objetos, fonte de energia e
eventos que o Android realmente entregar; estado USB sem API publica e sessao
Android Auto permanecem “nao observados/desconhecidos”, nunca “desconectado”
por inferencia da lista Host vazia.
