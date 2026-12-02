# Atualizacao OTA

## Publicacao
Cada push aprovado na branch `main` executa testes, lint e compilacao. Se todos passarem e os quatro Secrets estiverem disponiveis, o workflow gera o APK release assinado, valida a assinatura, calcula o SHA-256 e cria a tag da versao.

O workflow nao cria uma Release para:
- Tag ou Release ja existente.
- versionCode igual ou inferior ao publicado.
- Falha de testes, lint, compilacao ou assinatura.

A versao candidata usa `versionName=0.1.3` e `versionCode=4`.

## Metadados
A URL usada pelo aplicativo e:

`https://github.com/mundoarkade1-arch/asc-auto/releases/latest/download/latest.json`

O Release publica o APK com o nome `asc-auto-<versionName>.apk` e o `latest.json`.

## Instalacao
O aplicativo consulta ao abrir e no primeiro plano com intervalo minimo de seis horas. A verificacao manual esta em **Atualizacoes ASC AUTO**.

O arquivo e baixado para o cache privado, validado pelo SHA-256 e confirmado como pacote `com.ascauto.app` com versionCode superior ao instalado. O Android recebe o APK pelo FileProvider e exige confirmacao do usuario.
