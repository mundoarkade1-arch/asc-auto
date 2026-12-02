# Relatorio - Captura USB Offline 0.1.4

## Resultado
A versao 0.1.4 foi compilada, assinada, publicada e instalada no POCO X5 Pro sem desinstalacao.

## Implementado
- Captura persistente SQLite.
- Iniciar, pausar, retomar e finalizar.
- Contagem, duracao e ultimo evento.
- Foreground Service com notificacao persistente.
- Registro de attached/detached USB.
- VID/PID, modelo, classe, interfaces e endpoints.
- Permissao concedida ou negada.
- Exportacao ZIP com os sete arquivos exigidos.
- Relatorio separado de observacoes e limitacoes.

## Validado
- Unit tests aprovados.
- Android lint aprovado.
- Debug APK aprovado.
- Release APK aprovado.
- APK instrumentado compilado.
- SHA-256 confirmado.
- Assinatura V2 confirmada.
- Instalacao no POCO concluida.
- Inicializacao da tela principal confirmada.
- Nenhum crash AndroidRuntime observado nesta sessao.

## Bloqueios de ADB
- O POCO possui PIN ativo, impedindo testes visuais automatizados sem conhecimento da credencial.
- O APK de testes instrumentados foi bloqueado pela protecao MIUI.
- A tela de captura e o service nao sao exportados deliberadamente, entao ADB nao pode inicia-los diretamente.
- Acoes reais de inicio, pausa, exportacao e permissao devem ser executadas pela interface apos desbloqueio.

## Nao homologado
- Captura fisica em Kinup.
- Protocolo Android Auto.
- SSL/authentication.
- Transporte de audio/video.
- Reconhecimento pela central.

## Release
- Tag: v0.1.4
- URL: https://github.com/mundoarkade1-arch/asc-auto/releases/tag/v0.1.4
- APK: https://github.com/mundoarkade1-arch/asc-auto/releases/download/v0.1.4/asc-auto-0.1.4.apk
