# CHAMA

Aplicativo Android para gerenciar uma turma de catequese de crisma. Funciona sem servidor: os dados ficam no próprio aparelho, com backup em arquivo.

## O que o app faz

- **Presenças**: chamada de crismandos e colaboradores por encontro, com falta justificada e lista em PDF.
- **Painel**: frequência, alerta de faltas, aniversários, faixa etária e situação dos sacramentos.
- **Rifas**: blocos por vendedor, pagamentos, devoluções, cobrança e acerto em PDF.
- **Financeiro**: entradas, saídas e transferências, separadas por conta (onde o dinheiro está) e por caixa (para que ele serve).
- **Eventos**: romarias, retiros e outros encontros, com inscrições, pagamentos, ônibus, presença e listas para compartilhar.
- **Backup**: exportação e importação em `.zip`, além de uma cópia automática nas manhãs de domingo em `Downloads/CHAMA_Backups`.

O app também avisa dos aniversários por notificação.

## Tecnologias

Kotlin, Jetpack Compose (Material 3), Room, Coroutines/Flow, Navigation Compose e WorkManager. Requer Android 10 (API 29) ou mais novo.

## Como rodar

1. Clone o repositório e abra a pasta no Android Studio.
2. Em **Build Variants**, escolha `devDebug`.
3. Rode o app em um aparelho ou emulador.

| Flavor | Nome no aparelho | Uso |
|---|---|---|
| `dev` | CHAMA (DEV) | Desenvolvimento, com banco próprio |
| `prod` | CHAMA | Uso real |

Os dois podem ficar instalados no mesmo aparelho.

### Configuração opcional

No `local.properties`, que não vai para o git:

```properties
# Simula a data de hoje no flavor dev
MOCK_HOJE_DEV=2027-06-14

# Assinatura do build de release (só vale com as quatro preenchidas)
RELEASE_STORE_FILE=
RELEASE_STORE_PASSWORD=
RELEASE_KEY_ALIAS=
RELEASE_KEY_PASSWORD=
```

## Testes

```bash
./gradlew :app:testDevDebugUnitTest           # unitários
./gradlew :app:connectedDevDebugAndroidTest   # banco de dados; exige aparelho ou emulador
```

Se você também roda o app pelo Android Studio, prefira executar os testes por ele. Depois de usar o `./gradlew`, rode `./gradlew :app:clean`: sem isso, o próximo Run pode gerar um app que fecha ao abrir.

## Contribuindo

Depois de clonar, rode `git config core.hooksPath .githooks`: os testes de tela passam a rodar antes de cada push.

Crie uma branch `tipo/nome`, com o tipo da mudança (`feature`, `fix`, `refactor`, `test`, `docs`, `chore`...). O push abre um PR para `develop` e, depois do merge, outro de `develop` para `main`. O SonarCloud analisa os PRs para `develop`.

A arquitetura, as regras do domínio e o passo a passo para mudar o banco estão no [CLAUDE.md](CLAUDE.md).
