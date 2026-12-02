# ASC Auto

ASC Auto é um aplicativo Android nativo em Kotlin voltado à operação em centrais multimídia automotivas.

## Estado atual

Esta entrega contém:
- Projeto Android compilável para API 35, com suporte mínimo Android 26.
- Interface paisagem própria da ASC.
- Diagnóstico USB distinguindo enumeração Host, UsbAccessory e fonte de energia.
- Captura offline em serviço foreground com snapshots/eventos suportados por APIs públicas.
- Solicitação de permissão USB.
- Testes unitários iniciais.
- Workflows de validação, debug e release.
- Consulta OTA ao GitHub Releases.
- Download privado com validacao SHA-256.
- Instalador nativo protegido pelas permissoes Android.

Não há afirmação de compatibilidade com Android Auto ou com a central Kinup. `UsbManager.getDeviceList()` enumera dispositivos conectados quando o telefone atua como USB Host; uma lista vazia não prova desconexão quando o telefone atua como dispositivo USB. Aplicativos comuns não têm API pública para ler o papel de dados/estado configurado da porta nem o estado interno de sessão, SSL ou autenticação do Android Auto.

A fonte de energia de `BatteryManager` não é um detector de dados USB. No POCO X5 Pro conectado ao computador, o Android reportou `MTP`, `data_role=device` e `configured=true` em `dumpsys usb`, enquanto `dumpsys battery` reportou `AC powered=true` e `USB powered=false`. Esses dados de sistema foram lidos via ADB e não estão disponíveis ao ASC Auto por uma API pública equivalente.

A versão 0.1.7 é uma candidata na branch `feature/usb-diagnostic-audit`; não foi publicada como release de produção e não foi homologada na Kinup.

## Compilar

No Windows:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

O aplicativo gera o APK em `app/build/outputs/apk/debug/`.

## Repositório

Código oficial: https://github.com/mundoarkade1-arch/asc-auto
