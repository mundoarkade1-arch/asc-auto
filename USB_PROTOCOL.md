# Comunicação USB

## Implementação atual
A aplicação enumera dispositivos, solicita permissão e registra anexação/desanexação com `UsbManager`.

## Não implementado
- Abertura de dispositivos.
- Negociação AOA.
- Framing.
- TLS.
- Autenticação.
- Transporte de vídeo ou áudio.

## Bloqueio técnico
Os registros antigos indicam sucesso de negociação de versão seguido de falha SSL/autenticação. USB acessível não confirma compatibilidade Android Auto.
