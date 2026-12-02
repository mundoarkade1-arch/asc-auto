# Checklist de Release

- Build debug aprovado.
- Testes aprovados.
- Lint aprovado.
- Quatro secrets presentes.
- APK release compilado.
- APK verificado com `apksigner verify`.
- Identidade do certificado conferida.
- Arquivo JKS temporário removido.
- Artifact publicado no Actions.
- latest.json gerado com hash do APK efetivamente publicado.
- Versoes com versionCode igual ou inferior bloqueadas.
