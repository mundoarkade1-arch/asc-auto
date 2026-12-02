# Checklist de Release

- Build debug aprovado.
- Testes unitarios aprovados.
- Android lint aprovado.
- APK release compilado e verificado com `apksigner verify`.
- SHA-256 do artifact registrado.
- Identidade do certificado conferida com o certificado oficial.
- Keystore temporario removido pelo workflow.
- Secrets de assinatura presentes apenas no GitHub Actions; nao copiar nem imprimir.
- Workflow de release candidate nao cria tag nem release de producao.
- Versao 0.1.7 permanece na branch `feature/usb-diagnostic-audit`; nao executar workflow oficial, criar tag ou publicar sem autorizacao.
- `USB Host` vazio nao pode ser usado como criterio de desconexao; nenhuma compatibilidade Kinup/Android Auto pode ser declarada sem teste fisico real.
- Para testes no POCO, usar o variant debug `com.ascauto.app.debug` e nao remover a instalacao assinada existente.
