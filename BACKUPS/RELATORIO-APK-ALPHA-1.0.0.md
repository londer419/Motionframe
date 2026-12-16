# MotionFrame Android — relatório de atualização alfa

Data: 16/12/2026  
Versão: 1.0.0-alpha

## Objetivo
Preparar uma compilação Android instalável pelo GitHub Actions e tornar o processo de build reproduzível.

## Alterações desta atualização
- Corrigido o provisionamento explícito do Android SDK 35 no workflow.
- Incluída a dependência AndroidX Activity KTX usada pelo seletor de múltiplas imagens.
- O workflow será acionado por alterações em android/** e manualmente por workflow_dispatch.
- O workflow publicará o APK de depuração e um arquivo ZIP de backup dos fontes Android como artefatos separados.

## Limitações conhecidas
Esta alfa seleciona fotos, permite ajustar a duração por foto e exporta uma sequência MP4. Ainda não implementa o movimento panorâmico horizontal alternado/zoom cinematográfico previsto para o MotionFrame. A compilação e a instalação precisam ser verificadas pelo resultado do GitHub Actions; a geração do APK, por si só, não comprova testes em aparelho físico.

## Instalação quando o build concluir
1. Abrir Actions no repositório.
2. Selecionar a execução concluída de “Build MotionFrame Android APK”.
3. Em Artifacts, baixar “MotionFrame-Android-alpha”.
4. Extrair o ZIP e instalar app-debug.apk no Android. Se solicitado, permitir instalação desta origem.

## Backup
O código-fonte Android desta versão é empacotado pelo workflow como “MotionFrame-Android-source-backup”.
