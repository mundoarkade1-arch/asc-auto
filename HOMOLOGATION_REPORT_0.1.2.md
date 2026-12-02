# Relatorio de Homologacao - Candidato 0.1.2

## Implementado
- Correcao do registro da DiagnosticsActivity no AndroidManifest.
- Diagnostico com resultados USB, Android Auto, notificacoes, instalacao e pacote.
- Exportacao de relatorio tecnico.
- Preferencia de inicializacao automatica ao detectar USB.
- Inspecao real de dispositivo aberto, interfaces e endpoints.
- Preservacao do OTA, assinatura, latest.json e GitHub Actions.

## Problemas encontrados
- O APK debug nao pode atualizar uma instalacao release devido a assinatura diferente.
- O PIN do POCO impede testes UI automatizados pelo ADB.
- No estado atual, o USB do telefone aparece em MTP e host_connected=false.
- A central Kinup nao estava disponivel.

## Problemas corrigidos
- Causa principal do crash do Diagnostico: Activity nao declarada no manifest.
- APK candidate instalado por atualizacao normal usando a assinatura oficial.
- Documentacao USB atualizada para diferenciar abertura USB de protocolo de projecao.

## Testes
- Testes unitarios aprovados.
- Android lint aprovado.
- Build Debug aprovado.
- Build Release aprovado.
- CI aprovado no GitHub Actions.
- Release assinada aprovada.
- SHA-256 confirmado no arquivo publicado.
- APK V2 confirmado.
- OTA latest.json confirmado.

## Versao candidata
- versionName: 0.1.2
- versionCode: 3
- Tag: v0.1.2
- Release: https://github.com/mundoarkade1-arch/asc-auto/releases/tag/v0.1.2
- APK: https://github.com/mundoarkade1-arch/asc-auto/releases/download/v0.1.2/asc-auto-0.1.2.apk
- Metadados: https://github.com/mundoarkade1-arch/asc-auto/releases/latest/download/latest.json

## Pendencias fisicas
- Conexao USB com Kinup.
- Negociacao de protocolo.
- SSL e autenticacao.
- Projecao de audio/video.
- Android Auto e reconhecimento pela central.

## Auditoria Android Auto
- Implementacao protocolar Android Auto: nao existe nesta versao.
- Implementacao USB basica: comprovada no codigo e parcialmente no POCO.
- Pronto para homologacao como cliente Android Auto: nao.
