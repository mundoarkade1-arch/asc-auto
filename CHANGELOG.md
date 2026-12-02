# Changelog

## 0.1.0
- Criação do projeto Android ASC Auto.
- Interface paisagem inicial.
- Enumeração USB e solicitação de permissão.
- Diagnóstico local.
- CI, lint e workflows de release.

## 0.1.1
- Sistema OTA com consulta ao GitHub Releases.
- Download privado, verificacao SHA-256 e validacao de pacote.
- Tela de atualizacoes e notificacao de novas versoes.
- Publicacao automatica de latest.json e APK release.

## 0.1.2
- Correcao do crash da tela Diagnostico.
- Relatorio tecnico exportavel.
- Inspecao real de interfaces e endpoints USB.
- Reconhecimento automatico opcional ao conectar USB.

## Captura de homologacao
- Captura persistente SQLite de eventos USB.
- Foreground Service especial com notificacao.
- Pausa, retomada e finalizacao.
- Exportacao ZIP com HTML, JSON e texto.

## 0.1.3
- Sistema completo de captura offline de homologacao USB.

## 0.1.4
- Correcao da duracao durante pausa ativa.
- Evitado registro duplicado entre receptores USB.
- Correcao da subclassificacao persistida de dispositivos.

## 0.1.5
- Correcao definitiva do FileProvider para arquivos em cache.
- Salvamento permanente por ACTION_CREATE_DOCUMENT.
- Compartilhamento direto e historico persistente de relatorios.

## 0.1.6 - branch de auditoria USB
- Monitoramento periodico de dispositivos USB visiveis.
- Snapshot inicial do UsbManager ao iniciar a captura.
- Deteccao deduplicada de anexacao, desconexao e permissao.
- Registro de configuracoes e interfaces USB.
- Consulta Android Auto limitada a packageName especifico e queries.
- Distincao entre pacote visivel, nao encontrado e consulta inconclusiva.
- Resumo de homologacao com estados executado, observado e inconclusivo.

## 0.1.7 - candidata de auditoria USB (nao publicada)
- Corrige a interpretacao de lista Host vazia: nao significa desconexao fisica.
- Distingue objetos USB Host, UsbAccessory e fonte de energia USB sem inferir papel de dados.
- Substitui polling de 1,5 s por eventos publicos e snapshots com deduplicacao de estado.
- Adiciona `usb_state.json` e `diagnosis.json` com status, evidencia, origem, horario, confianca e proxima acao.
- Explicita que papel USB negociado, estado `configured` e sessao interna Android Auto nao estao disponiveis por APIs publicas do app.
- Adiciona testes unitarios e instrumentados para classificacao e relatorios.
- Ainda sem homologacao fisica na Kinup; nao afirma compatibilidade Android Auto.
