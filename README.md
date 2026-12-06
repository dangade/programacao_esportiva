<p align="center">
  <img src="docs/logo.svg" alt="Logo Esportes na TV" width="520" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-00C164?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Target%20SDK-35-18181B?style=for-the-badge" alt="Target SDK 35" />
</p>

---

## 🎯 Objetivo

Centralizar em um único aplicativo Android a programação esportiva completa exibida no Brasil — abrangendo **futebol, vôlei, basquete, Fórmula 1, automobilismo, lutas, tênis, futsal e diversas outras modalidades** — indicando exatamente **onde assistir** na TV aberta, TV fechada ou em transmissões ao vivo de canais brasileiros no YouTube, mantendo a experiência visual, a agilidade e os lembretes por notificação inspirados no aplicativo **Futebol na TV** (`futebolnatv.com.br`).

---

## 📖 Descrição

**Esportes na TV** é um aplicativo Android nativo construído em **Kotlin + Jetpack Compose** com arquitetura reativa local-first e sem necessidade de backend próprio.

- **Coleta direta de fontes públicas:** consulta a programação diária multi-esporte em `ondeassistir.net.br`, a grade ao vivo do **SporTV 3** em `meuguia.tv`, placares e escudos em `futebolnatv.com.br` e `365scores.com` e os cards da agenda visual publicada por `@esportesnatv.bsky.social` (via API pública do Bluesky `public.api.bsky.app`, com atalho para `threads.com/@esportesnatv`).
- **Classificação inteligente de emissoras brasileiras:** identifica e destaca canais de **TV Aberta** (Globo, Band, SBT, Record, TV Cultura, XSports, etc.), **TV Fechada** (sportv, ESPN, BandSports, Premiere, Combate, SportyNet, etc.), **YouTube Brasil** (CazéTV, Canal GOAT, Ge TV, NBB, BasqueteTV, Vôlei Brasil, NSports, LNF TV, entre outros) e **Streaming**.
- **Modo offline e persistência:** armazena a programação em banco **Room** para consulta sem internet (com dados de exemplo iniciais caso seja aberto pela primeira vez offline), salva preferências em **DataStore** e sincroniza periodicamente em segundo plano via **WorkManager**.
- **Identidade visual fiel:** tema escuro padrão (`#09090B` / `#18181B`) com verde `#00C164` e alternância instantânea para tema claro.

---

## ⚡ Principais Funções

- **Cobertura Multi-Esporte:** Futebol, Vôlei, Basquete, Motor (Fórmula 1, Fórmula 2, Stock Car, Moto1000GP, TCR), Futsal, Vôlei de Praia, Futevôlei, Lutas, Tênis, Futebol Americano, Hóquei, Natação, Tênis de Mesa, Skate, Golfe e Outros Esportes — incluindo identificação automática de modalidades femininas (*Futebol Feminino*, *Vôlei Feminino*, *Basquete Feminino*, etc.).
- **Placares, Escudos, Bandeiras e Fotos de Atletas:** exibição do placar nos jogos concluídos (`FIM`) e ao vivo (`VIVO`) cruzando `futebolnatv.com.br` e `365scores.com`, bandeiras oficiais para seleções, escudos reais em PNG via `football-logos.cc` (futebol) e ESPN/365Scores para clubes brasileiros (Séries A, B, C, D, Copa do Brasil, NBB e Superliga — masculinos e femininos), **NBA (30 times)** e **NHL (32 times)**, retratos de tenistas via **WTA (`wtatennis.com`)** e **365Scores** (ATP/fallback) e fotos de lutadores/outros esportes individuais.
- **Ordenação Cronológica e Foco no Horário Atual:** seletor **`Por Horário` | `Esporte / Liga`** com layout compacto e posicionamento automático no jogo mais próximo ao horário atual ao abrir no modo **Por Horário**.
- **Grade do SporTV 3 e Canais BR:** coleta dedicada da programação ao vivo do **SporTV 3** (`meuguia.tv`) somada à grade multi-esporte de `ondeassistir.net.br`.
- **5 Abas de Navegação:**
  - **Agenda:** seletor rápido `AGORA (ao vivo)`, `ONTEM`, `HOJE`, `AMANHÃ` e próximos dias; busca por time, esporte, campeonato ou canal; ordenação por horário ou por esporte/liga; exibe apenas as modalidades e canais habilitados nos filtros.
  - **Esportes (*Modalidades Esportivas*):** chave **Todos os esportes** e seleção individual por modalidade para escolher exatamente quais esportes aparecem na Agenda.
  - **Ao Vivo:** eventos acontecendo em tempo real, lista dedicada de transmissões ao vivo de canais brasileiros no YouTube e feed **Agenda Visual `@esportesnatv`** com visualização em tela cheia.
  - **Alertas:** gerenciamento das notificações agendadas, antecedência padrão e botão **Testar Notificação Agora**.
  - **Canais (*Filtro de Canais*):** controle granular por categoria e por canal individual para **TV Aberta**, **YouTube BR**, **TV Fechada** e **Streaming** (incluindo `Disney+` padrão separado de `Disney+ Premium`).
- **Filtro de Transmissões Brasileiras:** alterne entre `TV BR + YouTube` (padrão), `Só TV Aberta`, `Só YouTube` ou `Tudo (+Streaming)`.
- **Atalho Direto para o YouTube:** eventos com link de transmissão no YouTube exibem badge clicável e botão **Abrir YouTube** na tela de detalhes e na própria notificação.
- **Sistema Completo de Notificações:**
  - Agendamento exato via `AlarmManager` com antecedência configurável (`Na hora`, `5`, `15`, `30` ou `60 min` antes).
  - Cada notificação exibe o **nome da atração esportiva**, o **horário (Brasília)**, **onde assistir** (`📺 Onde assistir: ...`) e o botão de ação **Assistir no YouTube** quando disponível.
  - Reagendamento automático após reinicialização ou mudança de fuso horário (`BootCompletedReceiver`).

---

## 📲 Instalação

### Pré-requisitos
- Aparelho ou emulador com **Android 8.0 (API 26)** ou superior.
- Para compilar a partir do código-fonte: **JDK 17** e **Android SDK 35** (`compileSdk = 35`, `targetSdk = 35`).

### Opção 1 — Instalar via APK (Android)

1. **[Baixar APK mais recente diretamente (`Programacao.Esportiva.apk`)](https://github.com/dangade/programacao_esportiva/releases/latest/download/Programacao.Esportiva.apk)** — ou escolha uma revisão em [Releases no GitHub](https://github.com/dangade/programacao_esportiva/releases), ou utilize o arquivo `Programação Esportiva.apk` na raiz do projeto transferindo para o celular ou instalando via `adb`:
   ```bash
   adb install "Programação Esportiva.apk"
   ```
   *(Todas as revisões anteriores do APK ficam preservadas automaticamente na pasta `releases/` com marcação de revisão, ex.: `releases/Programação Esportiva-v1.0.0-r001.apk`.)*
2. Caso instale diretamente no aparelho, habilite a permissão para instalar aplicativos de fontes desconhecidas quando solicitado pelo Android.
3. Ao ativar o primeiro alerta (`🔔`), conceda a permissão de **Notificações** (obrigatória no Android 13+).

### Opção 2 — Compilar a partir do código-fonte

1. Abra a pasta do projeto no **Android Studio** (ou configure `sdk.dir` em `local.properties` apontando para o seu Android SDK).
2. Pelo terminal na raiz do projeto:
   - Executar os testes unitários:
     ```bash
     ./gradlew testDebugUnitTest
     ```
   - Gerar o APK de debug:
     ```bash
     ./gradlew assembleDebug
     ```
   - A cada alteração do `.apk` ao executar `./gradlew assembleDebug` (ou `assembleRelease`), o Gradle cria automaticamente uma nova revisão em `releases/Programação Esportiva-v<versão>-r<NNN>.apk` (mantendo todas as anteriores) e atualiza a cópia mais recente na raiz:
     ```text
     Programação Esportiva.apk
     releases/Programação Esportiva-v1.0.0-r001.apk
     ```

---

## 🗂️ Estrutura do Projeto

```text
├── Programação Esportiva.apk                    # Cópia sempre atualizada do APK mais recente
├── releases/
│   ├── CHANGELOG.md                             # Log de mudanças de cada revisão do APK
│   └── Programação Esportiva-v*.apk             # Histórico de revisões anteriores (r001, r002, ...)
├── docs/
│   └── logo.svg                                 # Logo vetorial do projeto
└── app/src/
    ├── main/java/br/com/esportesnatv/
    │   ├── domain/model/                        # SportCategory, SportEvent, ChannelClassifier
    │   ├── data/
    │   │   ├── remote/                          # OndeAssistirDataSource/Parser, BlueskyAgenda, Seed offline
    │   │   ├── local/                           # Room (AppDatabase, DAOs, Entities) e DataStore
    │   │   └── repository/                      # ScheduleRepository (cache-first e sincronização de alertas)
    │   ├── notifications/                       # NotificationHelper, AlarmScheduler, Receivers e DailySyncWorker
    │   └── ui/
    │       ├── theme/                           # Paleta e tipografia (Dark/Light)
    │       ├── components/                      # EventCard, ChannelBadge, EventDetailSheet
    │       ├── screens/                         # Schedule, SportsDirectory, LiveAndSocial, Alerts, Channels
    │       ├── navigation/                      # MainScreen (5 abas + permissões)
    │       └── viewmodel/                       # MainViewModel
    └── test/java/br/com/esportesnatv/           # Testes unitários dos parsers, classificador e notificações
```

---

## ⚖️ Aviso

Este aplicativo atua exclusivamente como um **guia informativo de programação esportiva**, indicando horários e canais oficiais de transmissão na TV brasileira e no YouTube. O projeto não hospeda, transmite ou retransmite sinais de vídeo.
