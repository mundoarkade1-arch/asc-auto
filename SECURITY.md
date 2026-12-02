# Segurança

## Regras
- Nenhuma senha ou chave privada é armazenada no código.
- Apenas os quatro Repository Secrets oficiais são usados pelo workflow.
- Arquivos JKS, keystores e propriedades locais são ignorados pelo Git.
- Não há desativação de TLS.
- Nenhuma credencial de terceiros ou certificado privado é produzido.

## Secrets oficiais
- `ASC_UPLOAD_KEYSTORE_BASE64`
- `ASC_UPLOAD_STORE_PASSWORD`
- `ASC_UPLOAD_KEY_PASSWORD`
- `ASC_UPLOAD_KEY_ALIAS`
