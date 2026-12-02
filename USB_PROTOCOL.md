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

## Auditoria da versao 0.1.2
- USB Host detectado no POCO: feature verdadeira.
- USB Accessory detectado como feature verdadeira pelo Android, mas nao foi iniciado um modo AOA.
- Abrir `UsbDevice`, enumerar interfaces/endpoints e fechar o descritor esta implementado.
- Nao existem implementacoes de AA protocol, framing, session, TLS ou certificate authentication.
- Os erros SSL do registro anterior nao sao reproducidos ou corrigidos por este codigo.
- A central Kinup nao pode ser homologada sem conexao fisica.
