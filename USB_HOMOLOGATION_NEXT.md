# Proxima Homologacao USB

1. Instale a APK candidata da branch `feature/usb-diagnostic-audit`.
2. Abra ASC Auto e conceda notificacoes se solicitado.
3. Abra `Captura de Homologacao`.
4. Toque em `Iniciar` antes de conectar o cabo.
5. Conecte o cabo do POCO diretamente na Kinup.
6. Observe o estado USB e aguarde eventos.
7. Desconecte o cabo por alguns segundos e reconecte.
8. Nao force permissao se o Android nao pedir; registre o estado apresentado.
9. Finalize a captura.
10. Exporte o ZIP e confirme os arquivos.

No Android 14, o aplicativo identifica somente dispositivos retornados por `UsbManager`. A captura nao prova que a Kinup nao esta fisicamente conectada se o sistema nao retornar o dispositivo.
