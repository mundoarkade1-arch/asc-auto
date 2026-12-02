# ASC Auto

ASC Auto é um aplicativo Android nativo em Kotlin voltado à operação em centrais multimídia automotivas.

## Estado atual

Esta entrega contém:
- Projeto Android compilável para API 35, com suporte mínimo Android 26.
- Interface paisagem própria da ASC.
- Estrutura inicial de diagnóstico.
- Enumeração de dispositivos USB via Android Host API.
- Solicitação de permissão USB.
- Eventos de conexão/desconexão.
- Testes unitários iniciais.
- Workflows de validação, debug e release.
- Consulta OTA ao GitHub Releases.
- Download privado com validacao SHA-256.
- Instalador nativo protegido pelas permissoes Android.

Não há afirmação de compatibilidade com Android Auto ou com a central Kinup. A projeção, autenticação e serviços proprietários dependem de investigação física.

## Compilar

No Windows:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

O aplicativo gera o APK em `app/build/outputs/apk/debug/`.

## Repositório

Código oficial: https://github.com/mundoarkade1-arch/asc-auto
