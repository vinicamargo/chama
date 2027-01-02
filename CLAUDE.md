# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

CHAMA é um app Android (Kotlin, Compose, Room) para gerenciar uma turma de catequese de crisma: presenças, rifas, financeiro e eventos. Os dados ficam só no aparelho; não há servidor. Código, testes, comentários, KDoc e commits são em português.

## Build e testes

Módulo único `:app`, flavors `dev` e `prod`. No dia a dia, use a variante `devDebug`.

**Prefira a ferramenta `gradle_build` do Android Studio ao `./gradlew`.** Um build pela linha de comando desencontra o estado incremental da IDE, e o próximo Run gera um APK sem `AppDatabase_Impl` (crash ao abrir). Se precisar usar `./gradlew`, termine com `./gradlew :app:clean`.

| Tarefa | Comando |
|---|---|
| Compilar | `:app:assembleDevDebug` |
| Testes unitários | `:app:testDevDebugUnitTest` |
| Uma classe ou um teste | `:app:testDevDebugUnitTest --tests "com.example.chama.ui.EventosViewModelTest.salvarEvento_semValorNaoCriaCaixa"` |
| Testes de tela (fora da execução padrão) | `:app:testDevDebugUnitTest -PtestesDeTela` |
| Testes de DAO (exigem aparelho ou emulador) | `:app:connectedDevDebugAndroidTest` |
| Lint | `:app:lintDevDebug` |
| Cobertura usada pelo CI/Sonar | `:app:createDevDebugUnitTestCoverageReport` |
| Cobertura unificada (exige aparelho) | `:app:jacocoCombinedReport` |

- Os testes de tela (`app/src/test/.../telas`) abrem a `MainActivity` no Robolectric, com banco de verdade. Rodam sozinhos só antes do push, pelo `.githooks/pre-push`, que testa o commit enviado numa cópia em `~/.cache/chama-testes-de-tela` e não mexe no `app/build` da IDE. Ative uma vez por clone: `git config core.hooksPath .githooks`. Para pular: `git push --no-verify`.
- As dependências são travadas em `app/gradle.lockfile`. Ao mudar uma, atualize com `./gradlew :app:dependencies --write-locks`.
- `local.properties` (fora do git) também aceita `MOCK_HOJE_DEV=aaaa-mm-dd`, que simula a data de hoje no flavor `dev`, e as quatro chaves `RELEASE_*` da assinatura de release.
- O flavor `dev` tem `applicationId` com sufixo `.dev` e banco próprio (`chama_dev.db`), então convive com o `prod` no mesmo aparelho.
- A versão do app é definida só em `app/build.gradle.kts`, e a tag `vX.Y.Z` tem que bater com ela. O passo a passo está em "Lançar uma versão", no README.

## Fluxo de branches

Push em branch `tipo/nome` abre sozinho um PR para `develop` (tipos: `feature/`, `feat/`, `fix/`, `bugfix/`, `hotfix/`, `refactor/`, `perf/`, `test/`, `docs/`, `style/`, `build/`, `ci/`, `chore/`, `revert/`; lista em `auto-pr-dev.yml`); push em `develop` abre um para `main`. O SonarCloud roda em pushes e PRs de `develop`. Commits seguem `tipo(área): descrição`, ex.: `feat(eventos): marcar presença na lista`.

## Arquitetura

O fluxo é DAO (`Flow`) → ViewModel (`StateFlow`) → tela Compose. Não há camada de repositório nem framework de injeção: os ViewModels recebem os DAOs por fábricas (`mainViewModelFactory` etc.).

- **`MainActivity.kt`** cria os ViewModels, compartilhados por todas as telas, e contém o `NavHost` e as rotas (`sealed class Tela`).
- **`MainViewModel`** cuida de crismandos, colaboradores e presenças. **`RifasViewModel`**, **`BackupViewModel`**, **`FinanceiroViewModel`** e **`EventosViewModel`** cuidam das suas áreas; o de eventos também grava no financeiro.
- **`ui/screens`** tem as telas e **`ui/components/<área>`** as partes delas. As regras de negócio ficam em **`domain/<área>`**, em funções e classes puras (`FinanceiroCalculos`, `EventosCalculos`, `PainelCalculos`, `FormularioEvento`...), sem Compose e testadas na JVM. Siga esse padrão em regras novas.
- Os métodos de escrita dos DAOs são bloqueantes: chame-os no `ioDispatcher` do ViewModel. Nos testes, injete o dispatcher (e o relógio `agora`, onde existir) e use MockK para os DAOs.
- **`PreferenciasApp`** guarda as configurações em SharedPreferences, fora do banco e do backup.
- **`pdf`** tem os geradores de PDF.
- **`workers`** tem os trabalhos em segundo plano e seus agendadores: aviso de aniversários (trabalho periódico do WorkManager) e backup automático (domingos de manhã, em Downloads/CHAMA_Backups; trabalho único que se reagenda ao terminar).

### Regras do domínio

- **Dinheiro** é sempre `Long` em centavos e positivo; `TipoMovimentacao` dá o sinal. **Datas** são texto ISO (`yyyy-MM-dd`).
- **Conta** é onde o dinheiro está (Nubank, espécie); **caixa** é para que ele serve (retiro, viagem). Cada categoria pertence a um caixa.
- **Movimentação nunca é apagada**: é cancelada com motivo, mesmo que a tela diga "Excluir". Filtre com `validas()` antes de somar.
- **Transferência** são duas movimentações com o mesmo `transferenciaId`; mexe nos saldos, mas não conta como receita nem despesa.
- **Pagamento de evento** é uma movimentação com `inscricaoId`, lançada no caixa do evento. Quem desiste é marcado (`desistiu`), não excluído.
- **Vendedor de rifa** pode ser crismando (`vendedorId` = `crismandoId`), colaborador (`vendedorId` = `-colaboradorId`) ou externo (id aleatório). Cada bloco tem 10 rifas.
- **Data de hoje**: use `DateProvider.dataDeHoje`, não `LocalDate.now()`, para respeitar a data simulada.
- **Foto do crismando** está desligada por `BuildConfig.FEATURE_FOTO_CRISMANDO`.

### Mudanças no banco

O app guarda dados reais sem outra cópia além do backup, então nenhuma migração pode perder dados. Ao mudar uma entidade:

1. Suba `VERSAO_BANCO` em `AppDatabase.kt`.
2. Escreva a migração em `Migracoes.kt` e inclua em `MIGRACOES`. Recriação destrutiva só existe para as versões 1 a 10.
3. Versione o esquema gerado em `app/schemas` e confira o SQL da migração com ele.
4. Cubra em `MigracoesBancoRealTest`, que migra um banco SQLite de verdade com dados (Robolectric, roda na JVM e no CI). Inclua as tabelas e colunas novas nas linhas de teste e um caso partindo da versão anterior. `MigracoesTest` confere só os comandos enviados.
5. Atualize o backup (abaixo).

### Backup

O `.zip` tem um CSV por tabela, com os ids originais, e um `manifest.json`. Tabela ou coluna nova precisa entrar em:

- `BackupNormalizado`: escrita e leitura do CSV. As colunas são lidas pelo nome, e coluna ausente em backup antigo precisa continuar funcionando.
- `DadosBackup`: inclusive `consistente()`, que remove referências quebradas.
- `BackupDao`: `lerTudo()` e `substituirTudo()`, que restaura tudo numa transação, na ordem das chaves estrangeiras.

`financeiro` e `eventos` nulos em `DadosBackup` significam que a origem não tem esses dados, e a restauração mantém os atuais. A ida e volta com banco real está em `BackupBancoRealTest`. Zip sem manifest é o formato antigo (`BackupLegado`, lido por `lerBackupLegado`), ainda aceito na importação.
