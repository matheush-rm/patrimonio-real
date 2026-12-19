# Patrimônio Real

App Android (Kotlin + Jetpack Compose, visual com cor escolhida em Ajustes: oito opções, laranja Inter por padrão; ícone roxo Nubank) que lê Nubank e Inter pela **Pluggy (Meu Pluggy, gratuito)** e responde:

- **Quanto dinheiro eu tenho de verdade** — reserva (contas + caixinhas + porquinho) menos tudo que está comprometido no cartão.
- **Quanto a reserva rende no mês** — previsto e acumulado até hoje, usando a taxa de cada aplicação e o **CDI do dia** (Banco Central).
- **Taxa de crescimento mensal da reserva** — média dos últimos meses (fotos diárias salvas no aparelho + reconstrução pelo extrato).
- **Em quanto tempo alcanço cada meta** — juros compostos + aporte líquido médio.
- **Cartão**: gasto do mês, média mensal (6 meses), projeção até o fim do mês e fatura/limite comprometido.
- **Quanto vou guardar no mês**: salário (informado por você) + extras detectados no extrato + rendimento − cartão previsto − saídas da conta previstas.
- **Fim do mês**: reserva e patrimônio real esperados.

## Abas

O app tem duas abas, trocadas pelo **menu flutuante** embaixo (com o botão da IA ao lado):

- **Patrimônio** — tudo acima: reserva, rendimento, cartão comprometido, fim do mês, projeção e metas.
- **Finanças** — gestão do dia a dia, mês a mês (setas no topo):
  - **Sobrou no mês**: entradas − saídas, com a % da renda guardada.
  - **Para onde vai**: rosca e lista por categoria (cada uma com ícone), comparando com a média.
  - **Ritmo de gastos**: gasto acumulado dia a dia × como os meses anteriores costumam acumular.
  - **De onde vem**: salário, Pix recebidos, rendimentos, estornos/cashback…
  - **Entradas x saídas** mês a mês, **maiores gastos** e **assinaturas/recorrentes**.
  - **Extrato** geral de cartão + conta: busca (em todos os meses), filtros e detalhes de cada item.

Pagamento de fatura e transferências entre suas contas/caixinhas não contam como gasto nem entrada (as compras do cartão já entram uma a uma); dá para vê-las no extrato com o filtro "Entre contas".

**IA por aba**: o botão ✨ monta um texto com os números da aba aberta para colar na IA que você quiser. No Patrimônio ela é especialista em reserva, rendimentos e metas; em Finanças, em orçamento e gastos do mês escolhido. Pix e boletos vão só como categoria, nunca com nomes de pessoas.

## Segurança

- **Bloqueio do app**: ao abrir (e ao voltar depois de 30 s em segundo plano) pede a **digital** ou a **senha/PIN/padrão do celular**. Se o celular não tiver bloqueio de tela configurado, o app abre direto.
- Credenciais digitadas **no próprio app**, cifradas com **AES-256-GCM** usando chave do **Android Keystore**.
- Nada de `.env`, nada no Git, nada no backup do Android (`allowBackup=false`, `noBackupFilesDir`, regras de extração vazias).
- Só HTTPS, sem CAs de usuário, sem logs em release. Screenshots liberados (use o olho para ocultar valores antes do print).
- Assinatura do APK: nunca no repositório. Se os GitHub Secrets `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` e `KEY_PASSWORD` existirem, o CI usa essa chave fixa; sem eles, cada build é assinado com uma chave temporária (aí uma versão nova só instala depois de desinstalar a anterior).

## Instalar

1. Vá em **Releases** deste repositório e baixe o `.apk` mais recente.
2. Abra no Android e permita "instalar apps desconhecidos" para o app que abriu o arquivo.

Cada push na `main` compila, testa, assina e publica uma nova release (`v1.0.N`). Atualizações instalam por cima mantendo seus dados.

## Configurar a Pluggy (uma vez)

1. Crie conta em [dashboard.pluggy.ai](https://dashboard.pluggy.ai) → crie uma **Application** → copie **Client ID** e **Client Secret**. (A conta começa com um trial.)
2. Na aplicação, habilite o conector **MeuPluggy**.
3. Em [meu.pluggy.ai](https://meu.pluggy.ai) conecte **Nubank** e **Inter** via Open Finance.
4. No dashboard: aplicação → **Ir para Demo** → conecte sua conta Meu Pluggy (uma vez por banco) → menu ⋮ → **Copiar Item ID**.
5. No app, cole Client ID, Client Secret e os Item IDs (um por linha, ex.: `Nubank | 1234…`).

> ⚠️ As conexões do Meu Pluggy precisam ser feitas **durante o trial**. Depois dele elas continuam funcionando, mas não dá para adicionar novos bancos.

## Sobre "dados mais recentes"

- Ao abrir o app, ele busca tudo na Pluggy e, se o dado do banco tiver mais de 2 h, pede atualização.
- **Puxar para baixo** sempre pede dados novos aos bancos e espera a resposta (até ~1 min).
- O Meu Pluggy atualiza as conexões diariamente; se o banco não aceitar atualização sob demanda, o app usa o último dado disponível e mostra há quanto tempo cada banco foi atualizado no topo.

## Como os números são calculados

| Número | Fórmula |
|---|---|
| Patrimônio real | reserva + outras contas − limite usado nos cartões (maior entre limite usado e fatura atual) |
| Rendimento do mês | Σ saldo × taxa mensal. Taxa: seu ajuste em % do CDI › % do CDI informado › rentabilidade do último mês › taxa anual › 100% CDI para caixinhas |
| Rendido até hoje | rendimento do mês × dia / dias do mês |
| Crescimento médio | média das variações mensais da reserva (fechamento de cada mês) |
| Gasto projetado | gasto + dias restantes × ritmo (mistura ritmo atual e média histórica; o peso do ritmo atual cresce ao longo do mês) |
| Quanto vou guardar | salário (recebido ou a receber) + extras já recebidos + rendimento do mês − cartão previsto − saídas da conta previstas |
| Extras | entradas na conta que não são o salário (±15% do valor, ±6 dias do dia informado) nem transferências entre suas contas/caixinhas. Extras futuros não são previstos |
| Saídas da conta | Pix, boletos e débitos, sem pagamento de fatura e sem movimentações entre suas contas (casadas por valor em até 2 dias) |
| Aporte da reserva (C) | o mesmo na "Reserva em 6 meses" e nas metas: média de aportes = média de (crescimento da reserva no mês − rendimento do mês) nos meses fechados; sem histórico da reserva, salário + média dos extras − média do cartão − média de saídas da conta; sem salário, a média do que sobrou nos meses passados |
| Reserva em 6 meses | R(k+1) = R(k)·(1+r) + C |
| Tempo até a meta | n = ln((G·r + C)/(R·r + C)) / ln(1+r), a mesma conta resolvida para n |

Em **Contas** você escolhe o que entra na reserva e corrige o rendimento de cada caixinha/porquinho (ex.: 100% do CDI).

## Versão web (iPhone)

Além do APK (que continua sendo o app principal), há uma versão web para abrir no Safari do iPhone:
**https://matheush-rm.github.io/patrimonio-real/** (depois de ligar o GitHub Pages, abaixo).

- **Mesmo código**: a pasta `web/` compila para WebAssembly os mesmos arquivos de contas
  (`domain/`, `data/SyncService.kt`, `data/PluggyModels.kt`) e de telas (`ui/`) do app Android, direto de `app/src/main/java`.
  Nada é copiado. O que só existe no Android ganhou uma versão web em `web/core` e `web/src`:
  `java.time`, formatação de moeda, `Context`/preferências, compartilhar (vira a folha de compartilhar do iPhone)
  e o cliente da Pluggy (usa o `fetch` do navegador).
- **Testes**: os mesmos testes de cálculo do Android rodam na versão web (`gradle :web:core:wasmJsNodeTest`).
- **Sem servidor**: o navegador fala direto com a Pluggy e com o Banco Central.
- **Pede iOS 18.2 ou mais novo** (Safari com WebAssembly GC). Dá para usar como app: Compartilhar → **Adicionar à Tela de Início**.

### Diferenças para o Android

- **Entrar com Face ID** (no iPhone; Touch ID no Mac, Windows Hello no PC, a trava do celular no Android): depois de conectar, o app pede para ativar (uma passkey do próprio aparelho, que não vai para servidor nenhum) e passa a pedir ao abrir e ao voltar depois de 1 minuto. Se o aparelho não tiver nenhum desses desbloqueios, o app abre direto. A passkey só confirma que é você; os dados continuam no navegador como abaixo.
- **Credenciais e dados ficam só neste navegador** (localStorage do site), **sem a cifragem do Android Keystore**.
  O site `matheush-rm.github.io` é o mesmo para todos os seus repositórios com GitHub Pages, então qualquer outro
  site seu publicado ali conseguiria ler esses dados. "Apagar tudo" em Ajustes limpa.
  O Safari pode apagar dados de sites não usados por 7 dias; adicionado à Tela de Início isso não acontece.
- Emojis e símbolos vêm de recortes pequenos das fontes Noto em `web/src/wasmJsMain/resources/fonts` (ver o LEIA-ME de lá).

### Publicar

1. No GitHub: **Settings → Pages → Build and deployment → Source: GitHub Actions** (uma vez).
2. Cada push na `main` roda o workflow **Versão web (GitHub Pages)**, que testa, compila e publica. Sem o Pages ligado,
   ele compila e só avisa.

O site é público (qualquer um com o link abre a página), mas não leva nenhum dado seu: Client ID, Client Secret e
Item IDs são digitados no próprio site e ficam no seu navegador. O código, como o resto do repositório, é público.

### Rodar no computador

`gradle :web:wasmJsBrowserDevelopmentRun` abre a versão web no navegador.

## Desenvolvimento

- Kotlin 2.1, Compose BOM 2024.12, AGP 8.7, minSdk 26.
- `gradle :app:testDebugUnitTest` roda os testes dos cálculos.
- `gradle :web:core:wasmJsNodeTest` roda os mesmos testes na versão web; `gradle :web:wasmJsBrowserDistribution` gera o site.
- Push em qualquer branch fora da `main` roda a checagem (testes + build debug + versão web) sem publicar release.
- Build local de debug: abra no Android Studio. Release assinada só acontece no CI.
