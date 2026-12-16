# MotionFrame — Política de backups e relatórios

A partir de 2026-12-16, toda atualização feita no repositório deve gerar um registro próprio em `BACKUPS/UPDATE-REPORTS/`.

## Regra obrigatória por atualização
1. Criar um relatório Markdown com a data e um identificador curto da atualização.
2. Registrar objetivo, arquivos alterados, mudanças implementadas, decisões técnicas e possíveis impactos.
3. Registrar testes executados, resultados observados e o que não foi testado.
4. Registrar pendências, riscos conhecidos e instruções de recuperação, quando aplicável.
5. Associar o relatório ao commit SHA correspondente.
6. Quando a atualização gerar uma versão compilável, preservar também o artefato de build (APK ou pacote Web) nos artefatos da execução de CI. Para mudanças que não gerem build, preservar o estado do código pelo commit e pelo relatório.
7. Nunca declarar funcionalidade como validada se apenas compilação ou análise estática tiver sido executada.

## Convenção de nomes
`AAAA-MM-DD-identificador.md`

Exemplo: `2026-12-16-baseline-motion-engine.md`.

## Modelo de relatório
Cada relatório deve conter:
- Data e commit
- Objetivo
- Alterações implementadas
- Arquivos afetados
- Testes e resultados
- Validações não executadas
- Riscos e limitações
- Pendências
- Como recuperar/identificar a versão anterior

## Política de histórico
Os relatórios são cumulativos e não devem ser sobrescritos. Uma nova atualização recebe um novo arquivo. Este documento define o processo; os relatórios individuais ficam nesta mesma pasta.
