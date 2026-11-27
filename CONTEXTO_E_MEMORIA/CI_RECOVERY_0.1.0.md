# Recuperação CI — 27/11/2026

Run 46074936299 / tentativa 1 / SHA 104ad0f44337043bcdfe6d3b796e8bcc46c2359f. Job engine aprovado. Job android falhou na preparação do SDK, antes da compilação. Log: `Warning: Failed to find package 'tools'`; setup-android@v3 chamou sdkmanager para instalar pacote legado. Falha determinística de configuração, não retentar o mesmo SHA.

Correção: fixar runner ubuntu-24.04, usar SDK preinstalado, verificar sdkmanager, android.jar e apksigner, instalar apenas plataformas/build-tools explícitos se ausentes. Novo SHA exige nova execução dos dois jobs. Preservados lint, testes, montagem, verificação de assinatura debug, SHA256 e artefatos. Sem alteração de código do app, assinatura ou escopo. Aprovação pendente até confirmação da nova execução e validação física.

Run original: https://github.com/efgjfmanoh-del/EFG-Smart-Launcher/actions/runs/46074936299
