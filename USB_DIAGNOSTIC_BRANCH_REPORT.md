# Relatorio da Evolucao USB - branch feature/usb-diagnostic-audit

## Branch e commit
- Branch: feature/usb-diagnostic-audit
- Commit: 3bb87b4
- Versao candidata: 0.1.6
- Main nao recebeu merge desta branch.

## APK candidato
- Artefato Actions: 46944520583
- SHA-256: 79210B3D42432EAF0401CFCAFC4E7BBAC35C9BE94FA655929976D6418E909E95
- Assinatura: APK Signature Scheme v2 verificado.
- Certificado: mesmo certificado oficial do projeto.
- Instalacao no POCO: concluida sem desinstalacao.
- Versao instalada: versionName 0.1.6, versionCode 7.

## Validacao POCO
- Inicializacao do MainActivity concluida.
- Nenhum AndroidRuntime, FATAL EXCEPTION ou captura de Failed to find configured root foi encontrado no Logcat nesta inicializacao.
- O PIN ativo impediu iniciar manualmente os componentes nao exportados por ADB.
- Nenhum dispositivo Kinup foi declarado detectado nesta sessao sem cabo fisico.

## Auditoria aplicada
- Snapshot inicial do UsbManager.
- Polling periodico de dispositivos.
- Registro de attached/detached/permissao.
- Dedupe por janela temporal.
- Descritores de configuracao, interfaces e endpoints.
- Pacote Android Auto consultado pelo nome especifico com `<queries>`.
- Relatorio distingue estados instalavel/visivel, nao visivel/nao instalado e inconclusivo.
- Resumo distingue teste executado, observado, inconclusivo e nao realizado.

## Ainda depende de hardware
- Conexao fisica Kinup.
- VID/PID real da central.
- Reconexao fisica e permissão.
- Endpoints e interfaces da central.
- Compatibilidade Android Auto.
- SSL, autenticacao e protocolo de projecao.
