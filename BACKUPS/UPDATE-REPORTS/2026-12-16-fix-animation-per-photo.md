# Relatório de correção — animação em todas as fotografias

- Data: 2026-12-16
- Repositório: `londer419/Motionframe`
- Commit da correção na Activity: `c6ee0c885c6c0f7f8eb8c552b11595137d230ecd`
- Commit do motor: `0851eecc1dec9630045db62b5ed2f116700ef3ce`
- Commit dos testes: `b07ff366298fb72e671e9d526435343a547c4347`

## Problema relatado
Ao exportar um vídeo com várias fotografias, somente a primeira recebia a animação de movimento.

## Causa técnica identificada
O cálculo do progresso da transformação usava o timestamp recebido diretamente como se cada fotografia começasse em zero. Em uma sequência concatenada, isso pode fazer com que os itens seguintes sejam avaliados fora da sua janela local; o progresso fica saturado em 1 e a foto parece estática.

## Correção implementada
- Adicionado cálculo de progresso local por fotografia, subtraindo o início do item na linha do tempo concatenada.
- O exportador agora acumula a duração de cada foto e passa o deslocamento inicial correto para sua transformação.
- Cada foto mantém sua própria duração e direção alternada.
- Adicionados testes unitários cobrindo o reinício do progresso em itens consecutivos e os limites temporais.

## Arquivos alterados
- `android/app/src/main/java/com/motionframe/app/MotionEngine.kt`
- `android/app/src/main/java/com/motionframe/app/MainActivity.kt`
- `android/app/src/test/java/com/motionframe/app/MotionMathTest.kt`

## Testes e validação
- Foram adicionados testes unitários específicos para a linha do tempo por fotografia.
- A compilação e a execução dos testes da nova revisão ainda precisam ser confirmadas pelo GitHub Actions.
- A exportação completa deve ser validada no dispositivo Android real, verificando pelo menos três fotos e durações diferentes.

## Escopo preservado
Não foram intencionalmente alterados seleção, ordenação, duração individual, zoom 1,5×, enquadramento 9:16, movimento horizontal, alternância de direção, 30 FPS, H.264 ou gravação na galeria.

## Limitações e pendências
- Não declarar o defeito resolvido em hardware até concluir uma exportação real no Android.
- Conferir no MP4 que todas as imagens se movem e que cada movimento reinicia suavemente ao trocar de foto.
- Se a CI falhar, corrigir antes de distribuir novo APK.

## Recuperação
Use os commits listados no cabeçalho para identificar os estados exatos do motor, testes e Activity. O relatório é histórico e não deve ser sobrescrito.
