# Relatório de atualização — MotionFrame (baseline)

- Data: 2026-12-16
- Repositório: `londer419/Motionframe`
- Commit de referência do código: `600832e74e1562dec15e508122e71f17e6790464`
- Estado: registro inicial do histórico estruturado de atualizações

## Objetivo
Registrar o estado conhecido do projeto no início da política de backups por atualização.

## Alterações implementadas até este baseline
- Motor de movimento cinematográfico com zoom de 1,5×, enquadramento 9:16, deslocamento horizontal, easing suave e alternância de direção.
- Transformação matricial Media3 que combina recorte e movimento para preservar a largura integral da foto de origem.
- Seleção de múltiplas fotos, duração individual, reordenação e remoção no Android.
- Pré-visualização vertical e carregamento assíncrono de miniaturas.
- Exportação Android para MP4/H.264, com progresso, cancelamento e publicação na galeria via MediaStore.
- Aplicação Web com pré-visualização em canvas e exportação MP4/H.264 via Mediabunny.
- Testes unitários para easing, alternância de direção e translação horizontal.
- Workflows de CI para Android e Web e implantação do GitHub Pages.

## Arquivos e áreas principais
- `android/app/src/main/java/com/motionframe/app/MainActivity.kt`
- `android/app/src/main/java/com/motionframe/app/MotionEngine.kt`
- `android/app/src/test/java/com/motionframe/app/MotionMathTest.kt`
- `android/app/build.gradle.kts`
- `web/src/App.tsx`
- `web/src/style.css`
- `web/package.json`
- `.github/workflows/`
- `README.md` e `CHANGELOG.md`

## Testes e resultados conhecidos
- Web CI: verificação de tipos e build de produção aprovados.
- GitHub Pages: implantação concluída.
- Android CI: testes unitários do commit de referência aprovados.
- Um APK de desenvolvimento de uma compilação anterior foi produzido; não corresponde necessariamente ao último commit deste baseline.

## Validações não executadas
- Teste físico em Moto G42 com Android 13.
- Comparação quadro a quadro entre pré-visualização e MP4 exportado.
- Reprodução e metadados do MP4 em dispositivo real.
- Testes prolongados, pressão de memória, pouco armazenamento e interrupção do ciclo de vida.
- Exportação real em navegador com encoder compatível.

## Riscos e limitações conhecidos
- A compilação e os testes unitários não certificam o comportamento em hardware real.
- A exportação Web depende de suporte do navegador a WebCodecs/encoder H.264 compatível.
- O APK previamente gerado pode estar defasado em relação ao commit de referência.

## Pendências
- Confirmar conclusão da compilação Android para o commit mais recente.
- Executar os testes físicos e de exportação listados acima.
- Atualizar este histórico somente por meio de um novo relatório; não sobrescrever este baseline.

## Recuperação
- Use o commit SHA acima para recuperar exatamente o estado de código de referência.
- Consulte os artefatos das execuções de GitHub Actions para localizar APKs e backups de fonte produzidos pela CI.
