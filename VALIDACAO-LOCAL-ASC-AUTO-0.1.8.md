# Validacao local — ASC Auto 0.1.8

Data: 2026-12-03
Branch: `feature/usb-diagnostic-audit`

## Resumo

A validacao local encontrou e corrigiu dois problemas de interface no build
0.1.8: a tela Historico adicionava cada linha duas vezes, causando
`IllegalStateException: The specified child already has a parent`; e a abertura
do seletor de compartilhamento era registrada como envio concluido, mesmo sem
escolha de destinatario. A tela Historico foi exercitada no POCO com o build
debug corrigido, incluindo reinicio do processo e persistencia do registro.
Novos compartilhamentos ficam como `SELETOR_ABERTO`; registros legados com
`COMPARTILHADO` aparecem como resultado nao confirmado, sem alterar os dados
persistidos.

O monitoramento observado no POCO conectado ao computador funciona conforme as
APIs publicas disponiveis. O telefone reporta MTP e papel UFP/device pelo ADB,
enquanto o ASC Auto observa zero dispositivos Host e Accessories. Isso nao
significa desconexao fisica e nao reproduz a Kinup.

## Repositorio

- Branch: `feature/usb-diagnostic-audit`.
- Commits de correcao: `9f0d5e1` (Historico), `35d51b3` (estado do seletor) e
  `16b6278` (estado legado nao confirmado).
- `main` permaneceu em `a0593c74ce84801f374078ebd8f2a08a493ede8c`.
- Nenhum merge em `main` ou release de producao foi feito.
- CI para `16b6278`: run `47019015404`, sucesso.
- Workflow de candidato assinado para `16b6278`: run `47019028289`, sucesso.

## Dispositivo e instalacoes

- POCO X5 Pro 5G, modelo `22101320G`, Android 14 / API 34, MIUI/HyperOS `V816`.
- ADB autorizado: serial `5a3338e6`.
- Antes de instalar a nova candidata, o pacote principal instalado era
  `com.ascauto.app`, versionName `0.1.8`, versionCode `9`, atualizado em
  `2026-12-02 21:18:06`. Ele nao foi desinstalado; a validacao de interface da
  correcao foi feita primeiro no pacote separado `com.ascauto.app.debug`.
- A candidata 0.1.8 anterior, instalada antes da correcao do Historico, tinha
  SHA-256 esperado e confirmado
  `FDE593C94DF9145FC795A8F6215F5159965278DA77FCB945473B1BEFB3ED5053`.
- APK final: `app/build/outputs/candidate-0.1.8-final-16b6278/app-release.apk`,
  package `com.ascauto.app`, versionName `0.1.8`, versionCode `9`.
- SHA-256 final: `B014B5E01BB0A772CC1997333C9EB4117C427DA93C275086ED6A597588E5F475`.
  O hash difere do esperado para a candidata anterior porque esta e a nova
  compilacao com as correcoes de interface.
- `apksigner verify`: assinatura v2 valida, um signatario; SHA-256 do
  certificado `c0346e6254d3368720a546b8f1041b26259127fa3386fad514f1f5c1172adcf6`,
  igual ao da candidata anterior e do APK 0.1.7.
- `adb install -r`: sucesso. `firstInstallTime` permaneceu
  `2026-12-02 12:56:21`; `lastUpdateTime` passou a `2026-12-02 22:24:35`.
  O APK instalado foi copiado via ADB e seu SHA-256 coincidiu byte a byte com
  o artefato assinado.

## `INSTALL_FAILED_USER_RESTRICTED`

A primeira tentativa instrumentada terminou antes de iniciar testes. O
Package Manager reportou `INSTALL_FAILED_USER_RESTRICTED: Install canceled by
user` ao instalar `com.ascauto.app.debug`. O ADB estava autorizado, as opcoes
de desenvolvedor e a depuracao USB estavam ativas, incluindo
**Depuracao USB (Config. de seguranca)**. O log mostrou o fluxo de instalacao
ADB do MIUI (`com.miui.securitycenter/...AdbInstallActivity`), mas nao preservou
uma causa mais especifica que o cancelamento generico. Portanto, nao se pode
afirmar se a confirmacao foi recusada, expirou ou foi dispensada.

Com o aparelho desbloqueado e o fluxo MIUI de autorizacao presente, a tentativa
seguinte instalou os pacotes de teste e concluiu 8 testes. A instalacao ADB do
APK instrumentado e distinta da permissao `REQUEST_INSTALL_PACKAGES` do ASC
Auto; esta ultima aparece como pendente no diagnostico do aplicativo, mas nao
explica por si so o bloqueio ADB. Nenhuma protecao foi contornada nem
configuracao de seguranca alterada.

## Testes automatizados

### Computador

- `testDebugUnitTest --rerun-tasks`: 32 testes, 32 aprovados, 0 falhas e
  0 erros.
- `lintDebug`: aprovado.
- `assembleDebug`: aprovado.
- `assembleDebugAndroidTest`: aprovado.
- `git diff --check`: aprovado.
- `flutter analyze`: nao aplicavel; o projeto e Android nativo Gradle/Kotlin,
  sem projeto ou ferramenta Flutter.

### Instrumentados no POCO

`connectedDebugAndroidTest` executado apos as correcoes USB e do estado do
seletor, no dispositivo `22101320G - Android 14`: 8 testes, 8 aprovados,
0 falhas, 0 erros e 0 ignorados; tempo agregado reportado pelo XML: 1.269 s.
Essa execucao ocorreu no commit `35d51b3`, antes apenas da mudanca de rotulo
visual para dados legados. Os testes cobrem enumeracao Host sem inferir papel,
lista publica Host/Accessory, deduplicacao, permissoes
concedidas/negadas/desconhecidas, persistencia, exportacao ZIP e falha de
exportacao.

Uma tentativa anterior de teste de interface com `ActivityScenario` nao
concluiu (ficou em 8/9); ela nao foi contabilizada como aprovada. A verificacao
da tela foi feita manualmente no POCO com o build debug atualizado: Historico
abriu sem crash, exibiu o ZIP gerado e manteve o registro apos `force-stop` e
reabertura do aplicativo.

Na tentativa posterior, depois de adicionar o rotulo para registros legados,
nenhum teste iniciou: a instalacao do APK de teste terminou novamente com
`INSTALL_FAILED_USER_RESTRICTED` e 0 testes. O log confirma o fluxo
`com.miui.securitycenter/...AdbInstallActivity` e a mensagem do Package Manager
`Install canceled by user`; nao identifica se houve toque de cancelamento,
expiracao ou outra decisao MIUI. O build e os 32 testes JVM que cobrem o
rotulo legado passaram; a tentativa instrumentada bloqueada nao e contada
como aprovacao. Se for repetida, mantenha o POCO desbloqueado e confirme no
proprio aparelho a solicitacao do Centro de Seguranca Xiaomi para a instalacao
via ADB do APK de teste; nao desative protecoes para contornar o aviso.

## Sessao local USB e interface

Com o POCO conectado ao PC, `dumpsys usb` reportou:

- `current_functions=MTP`
- `connected=true`, `configured=true`, `host_connected=false`
- `current_mode=ufp`, `data_role=device`
- `usb_data_status=unknown`

A tela do ASC Auto mostrou zero `UsbDevice` Host e zero `UsbAccessory`, fonte
de energia AC, e explicou que a ausencia desses objetos nao prova desconexao.
O estado de papel/configuracao foi consultado apenas por ADB autorizado; o app
nao usa APIs privadas.

No build debug corrigido, uma captura local de aproximadamente quatro segundos
registrou `USB_MONITOR_RECEIVER_REGISTERED`, snapshots USB e
`SESSION_FINISHED`. No APK final assinado instalado no POCO, uma nova captura
gerou `asc-homologation-8-20261202-222528.zip` (10.149 bytes) e abriu o seletor
de compartilhamento; nenhum destinatario foi selecionado. O historico marcou
`SELETOR_ABERTO`, preservou o registro apos `force-stop` e reabertura, e
apresentou registros antigos como
`COMPARTILHAMENTO NAO CONFIRMADO (registro legado)`. Isso confirma a abertura
do seletor e a persistencia local, nao o recebimento do arquivo por terceiros.

Em validacao anterior da candidata 0.1.8 no pacote principal, um ZIP de
10.180 bytes foi exportado para
`/sdcard/Download/ASC-Auto-Homologacao-2026-12-02.zip`; o SHA-256 foi
`feb449f4f89d728532062d02396f2d90754513d13bdb3d806a600217aceef661`. O ZIP
abriu com 9 entradas; `events.json` continha 6 eventos e `errors.txt` dizia
que nao havia erros/avisos. Esse resultado antecede as correcoes de interface.

Nao foi feito ciclo controlado de desconectar e reconectar fisicamente o cabo.
O dispositivo permaneceu ligado ao PC; isso valida apenas o monitor USB como
periferico MTP/ADB, nao a Kinup.

## Comparacao com 0.1.7

- O APK 0.1.7 disponivel tinha versionCode `8`, SHA-256
  `E8F999ED00FAD48E0924F964720F6E6A494F097BC39EE020991CCB246BC98654` e
  certificado correspondente ao da candidata 0.1.8.
- O diagnostico anterior registra que o 0.1.7 nao foi instalado naquela
  verificacao; portanto, nao houve ensaio A/B simultaneo no POCO.
- A correcao USB da 0.1.8 diferencia observacoes publicas de Host/Accessory de
  papel/periferia e estado que Android nao publica. O teste atual demonstra a
  mensagem correta para MTP/UFP no PC, mas nao permite concluir funcionamento
  da Kinup.
- A correcao local desta validacao elimina o crash de Historico e deixa de
  chamar uma abertura do seletor de envio concluido. Registros existentes com
  o antigo estado `COMPARTILHADO` agora aparecem como nao confirmados; o valor
  historico armazenado nao foi alterado.

## Limitacoes e homologacao

O Android publico nao expoe ao aplicativo comum uma API geral para ler a
presenca fisica do cabo, papel de dados, estado USB `configured` ou uma sessao
Android Auto. `UsbManager.getDeviceList()` enumera dispositivos conectados
quando o telefone atua como Host; `getAccessoryList()` e especifico ao modo
AOA. Nenhum desses resultados, isoladamente, confirma ou nega uma ligacao como
periferico.

Nao houve nova ida ao carro nem teste fisico na Kinup. Uma homologacao futura
deve confirmar separadamente que a central reconhece o POCO e que a projecao
Android Auto funciona visivelmente. O teste com o PC nao substitui essa
verificacao. Nao foi criado release de producao.
