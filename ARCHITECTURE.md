# Arquitetura

## Módulos atuais
- `app`: activity principal e identidade visual.
- `usb`: detecção, permissão e estado USB.
- `diagnostics`: registro técnico local.

## Separação planejada
- `protocol`: framing, sessões e multiplexação.
- `security`: TLS e identidade sem credenciais no código.
- `projection`: transportes de vídeo e controle.
- `navigation`, `media`, `telephony`, `voice`, `notifications`: integrações independentes.

O estado atual usa APIs Android oficiais para Host USB e serviços AndroidX.
