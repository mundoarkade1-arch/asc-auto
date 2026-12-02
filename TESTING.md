# Testes

Comandos locais no Windows:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
.\gradlew.bat connectedDebugAndroidTest
```

O projeto e Android nativo Kotlin/Gradle; `flutter analyze` nao se aplica.

## Niveis
- Unitario: classificacao USB, limites de observacao e avaliacao A-H.
- Instrumentado: snapshots publicos no dispositivo e integridade do ZIP.
- Homologacao fisica: somente com Kinup conectada e evidencias da tentativa Android Auto.

## Evidencia do POCO (Android 14/API 34)
- ADB confirmou o Xiaomi 22101320G autorizado.
- `dumpsys usb`: `current_functions=MTP`, `connected=true`, `configured=true`, `host_connected=false`, `current_mode=ufp`, `data_role=device`, `usb_data_status=unknown`.
- `dumpsys battery`: `AC powered=true`, `USB powered=false`. No POCO, a fonte de energia nao representa o estado de dados MTP.
- O log do sistema proximo de 15:01:30, durante a captura 0.1.6, registrou `USB_STATE=CONNECTED` e `USB_STATE=CONFIGURED`; a captura do app registrou zero UsbDevice Host.
- Esses comandos ADB rodam como shell de sistema/desenvolvimento e nao podem ser tratados como capacidade do aplicativo.
- Android Auto 18.1.664444-release esta instalado; a consulta do ASC Auto o ve, mas nao expoe uma sessao ativa.
- A Kinup nao estava conectada; nenhum teste de cabo, VID/PID, projecao, protocolo, SSL ou autenticacao foi realizado.

## Resultado desta candidata
- `testDebugUnitTest`: aprovado.
- `lintDebug`: aprovado.
- `assembleDebug`: aprovado; APK `com.ascauto.app.debug`, versionName `0.1.7-debug`, versionCode 8.
- `assembleRelease`: compilado localmente; sem assinatura oficial porque os Secrets nao estao disponiveis no ambiente local.
- `connectedDebugAndroidTest`: os APKs de teste compilaram, mas nenhum teste iniciou. A instalacao foi cancelada pelo Android/MIUI com `INSTALL_FAILED_USER_RESTRICTED`. Nenhuma restricao foi contornada.
- Nenhum APK 0.1.7 foi instalado no POCO nesta validacao.
- CI no GitHub para o commit `1b38b1f`: aprovado (run `46953089673`).
- Workflow manual ASC Release Candidate: aprovado (run `46953108506`); artifact assinado `app-release.apk` baixado para `app/build/outputs/candidate-0.1.7/`.
- `apksigner verify`: assinatura v2 valida, um signer, RSA 4096 bits. SHA-256 do certificado coincide com o APK 0.1.6 instalado no POCO.
- Identidade do APK candidato: `com.ascauto.app`, versionCode 8, versionName 0.1.7.
- SHA-256 do APK candidato: `E8F999ED00FAD48E0924F964720F6E6A494F097BC39EE020991CCB246BC98654`.

O variant debug usa `com.ascauto.app.debug` para coexistir com a instalacao assinada de producao no POCO sem desinstalar o pacote nem apagar os dados. O artifact release e assinado somente pelo workflow de candidate com Secrets do GitHub; nenhum segredo e lido, modificado ou exposto localmente.
