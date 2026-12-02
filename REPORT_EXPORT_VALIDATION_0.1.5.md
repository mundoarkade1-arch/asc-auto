# Validacao - Exportacao e Compartilhamento 0.1.5

## Correcao aplicada
A raiz privada em `cacheDir` agora esta declarada em `file_paths.xml`. O mesmo provider cobre arquivos em `cache/` e `files/` usando a authority `com.ascauto.app.fileprovider`.

## Fluxos implementados
- TXT de diagnostico salvo por ACTION_CREATE_DOCUMENT.
- ZIP de homologacao salvo por ACTION_CREATE_DOCUMENT.
- Copia segura via ContentResolver.
- Nome sugerido para Downloads.
- Compartilhamento direto por ACTION_SEND.
- Compartilhamento em lote preparado por ACTION_SEND_MULTIPLE.
- Historico persistente SharedPreferences.
- Reutilizacao de URI salvo.
- Estados cancelado, salvo, compartilhado, erro e arquivo indisponivel.

## Validacao automatizada
- Unitarios aprovados.
- Android lint aprovado.
- Debug aprovado.
- Release aprovado.
- APK instrumentado compilado.
- Teste do FileProvider para cache implementado.
- Teste de persistencia do historico implementado.
- Teste de integridade dos arquivos ZIP implementado.

## Validacao POCO
- Android 14/API 34 identificado.
- 0.1.5 instalada por ADB sem desinstalacao.
- SHA-256 confirmado: aed5efeba09cc6599535dce4dd57ffaea2241ece0cee9cde8e7811fd37ff5146.
- Assinatura APK V2 confirmada.
- Inicializacao real no POCO concluida.
- Nenhuma ocorrencia de `Failed to find configured root`, `IllegalArgumentException` ou `FileProvider` no Logcat desta inicializacao.

## Limitacao real
O APK instrumentado nao foi instalado porque o MIUI bloqueou a instalacao com `INSTALL_FAILED_USER_RESTRICTED`. O PIN ativo impediu abrir a tela nao exportada e executar manualmente o seletor SAF por ADB. Portanto, a abertura visual de Downloads e a escolha fisica de destinatario permanecem pendentes de confirmacao pela interface desbloqueada.

## Release
- Tag: v0.1.5
- Release: https://github.com/mundoarkade1-arch/asc-auto/releases/tag/v0.1.5
- APK: https://github.com/mundoarkade1-arch/asc-auto/releases/download/v0.1.5/asc-auto-0.1.5.apk
