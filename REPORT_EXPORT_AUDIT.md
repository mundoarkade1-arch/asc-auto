# Auditoria de Exportacao de Relatorios

## Causa raiz
Os arquivos de diagnostico eram escritos em `cacheDir/asc-diagnostics-*.txt`, mas `file_paths.xml` somente declarava `cache/updates/`. O FileProvider rejeitava o caminho ao gerar o content URI.

## Correcao
- Declarada raiz `cache-path="."`.
- Declarada raiz `files-path="."`.
- Mantido o authority `${applicationId}.fileprovider`.
- TXT e ZIP continuam em cache privado temporario, mas podem ser compartilhados por FileProvider ou copiados permanentemente por ACTION_CREATE_DOCUMENT.
- A gravacao permanente usa ContentResolver e o URI selecionado pelo usuario.
- Cancelamento e falha sao tratados sem informar sucesso.

## Funcionalidades
- Salvar diagnostico TXT.
- Salvar ZIP de homologacao.
- Compartilhar TXT ou ZIP.
- Compartilhar multiplos arquivos quando necessario.
- Historico persistente de nome, tipo, data, tamanho e estado.
- Abrir ou compartilhar novamente arquivos ainda presentes no cache.
