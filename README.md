# EFG Smart Launcher — 0.1.0-dev

Central Android experimental, em Kotlin + Jetpack Compose. Não substitui nem modifica o launcher atual. Sem root, acesso à internet, acessibilidade ou permissões de escrita no sistema. Consulta atividades inicializáveis visíveis no perfil Android atual. Aplicativos ocultos, perfis de trabalho e segundo espaço podem não aparecer.

## Implementado
- Motor offline: metadados Android, catálogo de pacotes, regras por nome, revisão de ambiguidades e correção manual prioritária.
- Prévia por categoria, pesquisa, aplicar dentro da central, abrir aplicativos salvos, desfazer última aplicação, preferências privadas persistentes e dois esquemas de cores.
- Atualização das categorias ao abrir/retomar a central se ativada e após primeira aplicação. Não há monitoramento contínuo.

## CI
Android development CI: testes do motor, lint, testes JVM Android e compilação debug. APK DEV com apksigner, SHA256 e identificação da execução. Não é release nem garante continuidade de assinatura entre runners. Gradle 8.9 provisionado pelo Actions, sem wrapper. 

## Limites
Não reorganiza pastas do POCO Launcher, não implementa tela inicial substituta, não move widgets, não oferece favoritos, backup externo, atualização interna ou integração ativa com Dev Center. Sem assinatura de produção. Classificação heurística. Desfazer restaura última aplicação na central e desativa atualização automática. Testes físicos pendentes.
