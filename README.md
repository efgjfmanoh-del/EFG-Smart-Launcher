# EFG Smart Launcher — 0.2.1-dev Esmeralda

Launcher Android experimental Kotlin + Compose. Abra a central e selecione Abrir tela inicial EFG, depois Usar como tela inicial e confirme no Android. Retorne ao POCO em Configurações > Apps padrão > Tela inicial. O layout original não é alterado.

Implementado no código: HOME/DEFAULT e ROLE_HOME; tela inicial compacta com pastas clicáveis, ícones reais e abertura de apps, busca, painel EFG, relógio, cinco temas persistentes, opção de fundo com papel de parede e classificação atualizada ao retornar. A central mantém preferências, correções manuais e desfazer. Apps não classificados ficam em Revisar. Sem root ou acessibilidade.

Limites: build DEV; assinatura de produção, widgets Android, dock/favoritos, páginas horizontais, backup externo, atualização interna, Dev Center, eventos de instalação em tempo real e testes físicos ainda pendentes. Perfil atual e apps visíveis apenas; classificação heurística. Sem publicação oficial.

CI: testes do motor, lint, testes JVM Android, build debug, apksigner e SHA256. A assinatura debug pode variar entre runners.

## Gestos experimentais
Ajustes > Navegação e gestos. Opt-in duplo (preferência e acessibilidade), apenas com EFG como HOME e tela desbloqueada. Áreas verdes pequenas; voltar por laterais, início e recentes por base. Confirmação dupla opcional e pausa em paisagem padrão. Não lê conteúdo das janelas, não envia dados, não modifica configurações protegidas, não oculta barra do sistema. Gestos nativos do POCO continuam dependentes do launcher original. Validação física indispensável, incluindo tela bloqueada, teclado, jogos, retorno ao POCO e recentes. Desative pelo menu ou acessibilidade do sistema.
