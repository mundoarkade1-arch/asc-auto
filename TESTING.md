# Testes

Comandos locais:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
```

## Níveis
- Unitário: estado e regras isoladas.
- Instrumentado: instalação e permissões em hardware.
- Homologação física: apenas com evidências no dispositivo.

Nenhum teste físico foi realizado nesta entrega.

## Validacao no POCO
- Dispositivo identificado: model 22101320G, Android 14/API 34.
- Instalacao signed 0.1.2 por ADB concluida sem desinstalacao.
- Inicializacao do pacote confirmada.
- Testes unitarios, lint, Debug e Release aprovados.
- Diagnostico so pode ser testado pela interface apos desbloqueio por PIN; a Activity nao foi exportada deliberadamente.
- Limites fisicos dependem da Kinup.
