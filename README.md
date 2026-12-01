# Formação Continuada Inteligente — Grupo04_ATDD

Plataforma de educação corporativa que **gamifica** a formação de colaboradores e usa **IA** para
classificar competências (ML), recomendar cursos com base em documentos institucionais (RAG) e
orientar a aprendizagem com um **agente que só age com autorização do usuário**.

**Avaliação Final (AF)** · DevOps e QA / Arquitetura de Software · FACENS · Prof.ª Dra. Andréia Damasio de Leles · 01/12/2026

| Integrante | RA | GitHub | Papel |
| --- | --- | --- | --- |
| Henrique Seiji Kuroiwa | 236060 | [@henriqueSeijiKuroiwa](https://github.com/henriqueSeijiKuroiwa) | Tech lead · RF03, RF04 |
| Luiz Zocca | 235623 | [@luizocca](https://github.com/luizocca) | Desenvolvedor · RF02, RF05, base |

---

## Sumário

1. [Problema](#1-problema)
2. [Requisitos e responsáveis](#2-requisitos-e-responsáveis)
3. [Como rodar](#3-como-rodar)
4. [Arquitetura C4](#4-arquitetura-c4)
5. [Microsserviços e gateway](#5-microsserviços-e-gateway)
6. [Arquitetura hexagonal](#6-arquitetura-hexagonal)
7. [Comunicação síncrona × assíncrona](#7-comunicação-síncrona--assíncrona)
8. [Decisão arquitetural (ADR)](#8-decisão-arquitetural-adr)
9. [Requisitos arquiteturalmente significativos (ASRs)](#9-requisitos-arquiteturalmente-significativos-asrs)
10. [Testes e qualidade](#10-testes-e-qualidade)
11. [Estrutura do repositório](#11-estrutura-do-repositório)
12. [Limitações](#12-limitações)

---

## 1. Problema

Uma empresa de educação corporativa quer uma plataforma para que colaboradores avaliem
competências, recebam recomendações personalizadas de cursos e acompanhem sua evolução. A equipe
é **reduzida** e quer evitar complexidade operacional, mas prevê **crescimento de usuários** e
**evolução independente dos componentes de IA**. A proposta usa Spring Boot no negócio, Python
para ML, RabbitMQ para mensageria, REST entre aplicações, RAG sobre documentos institucionais e
agentes de IA.

O ponto de partida é a plataforma de gamificação da AC1/AC2 (cursos, assinatura, créditos,
pontos e badges — histórico em [docs/ac1/README_AC1.md](docs/ac1/README_AC1.md)). Na AF o
"colaborador" do estudo de caso é o `Aluno` do sistema.

## 2. Requisitos e responsáveis

| ID | Requisito | Responsável | Onde | Tecnologia | Comunicação |
| --- | --- | --- | --- | --- | --- |
| RF01 | Cadastro e consulta de colaboradores e cursos | Base (AC1) + Luiz (ajustes da AF) | `core-service` | Spring Boot 4, JPA, PostgreSQL | REST via gateway |
| **RF02** | Classificar o nível de competência com ML | **Luiz** | `core-service` (módulo `classificacao`) + `ml-service` | Spring Boot + FastAPI + scikit-learn | **REST síncrono**, timeout de 2 s |
| **RF05** | Acompanhar as solicitações de treinamento de modelos | **Luiz** | `core-service` (módulo `treinamento`) + `ml-worker` | Spring AMQP + Python/pika | **RabbitMQ assíncrono** |
| **RF03** | Recomendar cursos por RAG em documentos institucionais | **Henrique** | `ia-service` + `knowledge-service` | Spring AI + FastAPI (TF-IDF) | REST síncrono |
| **RF04** | Agentes de IA coordenam orientação, **com autorização do usuário** | **Henrique** | `ia-service` | Spring AI (tool calling) | REST síncrono + confirmação do usuário |

| RNF | Como a arquitetura atende |
| --- | --- |
| RNF01 — 95% das classificações em até 2 s | Modelo carregado em memória no `ml-service` (nunca treina na requisição); cliente REST do core com conexão 500 ms + leitura 1,5 s; estourou → 503 imediato |
| RNF02 — aceitar treinamentos com o ML fora do ar | O **core** grava o pedido e publica numa fila **durável** com mensagem persistente e *publisher confirm*; se o broker estiver fora, o pedido fica salvo e um agendador reenvia |
| RNF03 — proteger dados pessoais e controlar o acesso dos agentes | Agente só lê dados do próprio colaborador; ações que alteram dados exigem autorização explícita; LLM recebe ID e métricas, nunca nome/e-mail |
| RNF04 — IA evolui sem comprometer cadastro/consulta | IA em serviços separados atrás do gateway; o core sobe e atende sem ML, sem RabbitMQ e sem chave da OpenAI |
| RNF05 — custo compatível com equipe reduzida | Núcleo em **um** deploy; um Postgres e um RabbitMQ compartilhados; tudo num único `docker compose` |

## 3. Como rodar

Pré-requisito: Docker com Compose. Num clone limpo, **um único comando**:

```bash
docker compose up --build
```

Não é preciso rodar Maven/npm antes nem criar `.env`: os Dockerfiles compilam tudo e todas as
variáveis têm valor padrão. O `.env` é **opcional** — copie `.env.example` para `.env` apenas para
ligar a IA generativa (`OPENAI_API_KEY=...`). Qualquer API compatível com a da OpenAI serve —
por exemplo a **Groq**, gratuita: `OPENAI_BASE_URL=https://api.groq.com/openai` e
`OPENAI_MODEL=llama-3.3-70b-versatile` (ver `.env.example`). **Sem a chave o sistema sobe normalmente**: a
recomendação usa só os documentos e o assistente responde com mensagem amigável.

| URL | O quê |
| --- | --- |
| <http://localhost:5173> | Front-end (Vue 3) — entre escolhendo um colaborador |
| <http://localhost:8080> | Gateway (único ponto de entrada da API) |
| <http://localhost:8080/swagger-ui.html> | Swagger do core-service (via gateway) |
| <http://localhost:8080/actuator/gateway/routes> | Rotas do gateway |
| <http://localhost:15672> | Painel do RabbitMQ (usuário/senha `grupo04`) |
| <http://localhost:5050> | pgAdmin (`admin@grupo04.com.br` / `admin`) |

Colaboradores de exemplo: **#1 João Silva** (sem plano), **#2 Maria Souza** (11 cursos, quase
Premium), **#3 Henrique** (Premium com crédito).

Demonstração do RNF02 (fila acumulando com o ML parado):

```bash
docker compose stop ml-worker    # pedidos ficam "Pendente" e acumulam em ml.training.requests
docker compose start ml-worker   # a fila esvazia e o status vira "Concluído"
```

## 4. Arquitetura C4

### Nível 1 — Contexto

```mermaid
C4Context
    title Contexto — Formação Continuada Inteligente
    Person(colaborador, "Colaborador", "Profissional em formação: faz cursos, avalia competências, pede recomendações e conversa com o assistente")
    System(plataforma, "Plataforma de Formação Continuada", "Cadastro, cursos e gamificação; classificação por ML; recomendação por RAG; agente de orientação")
    System_Ext(openai, "OpenAI", "LLM usado pelo Spring AI (opcional: sem chave a plataforma funciona sem IA generativa)")
    Rel(colaborador, plataforma, "Usa pelo navegador", "HTTPS")
    Rel(plataforma, openai, "Gera recomendações e conduz o agente", "HTTPS/REST")
```

### Nível 2 — Contêineres (com limite de implantação)

```mermaid
flowchart TB
    colaborador(["👤 Colaborador<br/>[Pessoa]"])
    openai[["OpenAI<br/>[Sistema externo · LLM]"]]

    subgraph deploy["Limite de implantação — Docker Compose (um host)"]
        direction TB
        frontend["frontend<br/>[Vue 3 + Nginx · :5173]<br/>SPA; repassa /api ao gateway"]
        gateway["gateway<br/>[Spring Cloud Gateway · :8080]<br/>ponto único de entrada da API"]

        subgraph nucleo["Núcleo de negócio — monólito modular"]
            core["core-service<br/>[Spring Boot 4 · Java 17]<br/>colaboradores, cursos, matrículas, gamificação,<br/>classificação (RF02) e treinamento (RF05)"]
        end

        subgraph ia["Serviços de IA — evoluem e escalam de forma independente"]
            ml["ml-service<br/>[FastAPI + scikit-learn]<br/>inferência de competência (RF02)"]
            worker["ml-worker<br/>[Python + pika]<br/>retreina o modelo (RF05)"]
            iasvc["ia-service<br/>[Spring Boot 3 + Spring AI]<br/>RAG (RF03) e agente (RF04)"]
            knowledge["knowledge-service<br/>[FastAPI + TF-IDF]<br/>documentos institucionais"]
        end

        rabbit[("RabbitMQ<br/>[broker]<br/>ml.training.requests<br/>ml.training.results")]
        postgres[("PostgreSQL 16<br/>[banco]<br/>tabelas do core + ia_acao_proposta")]
        modelos[("volume ml_models<br/>[arquivo do modelo]")]
    end

    colaborador -->|"HTTPS"| frontend
    frontend -->|"REST /api/**"| gateway
    gateway -->|"REST /api/** (alunos, cursos,<br/>matrículas, classificação, treinamentos)"| core
    gateway -->|"REST /api/ia/**"| iasvc
    core -->|"REST síncrono · timeout 2 s"| ml
    core -->|"AMQP publica pedido"| rabbit
    rabbit -->|"AMQP consome pedido"| worker
    worker -->|"AMQP publica resultado"| rabbit
    rabbit -->|"AMQP consome resultado"| core
    worker -->|"grava nova versão"| modelos
    ml -->|"carrega / recarrega"| modelos
    core -->|"JDBC / JPA"| postgres
    iasvc -->|"JDBC / JPA"| postgres
    iasvc -->|"REST"| knowledge
    iasvc -->|"REST interno<br/>(catálogo, métricas, matrícula autorizada)"| core
    iasvc -->|"HTTPS"| openai
```

O limite de implantação é o `docker-compose.yml`: tudo roda no mesmo host, numa rede Docker
privada. Só o front (`:5173`), o gateway (`:8080`) e as ferramentas de operação (RabbitMQ
`:15672`, Postgres/pgAdmin) publicam portas; `core-service`, `ml-service`, `knowledge-service` e
`ia-service` **não** são acessíveis de fora — a API pública passa pelo gateway. A OpenAI fica
**fora** do limite.

### Nível 3 — Componentes

**core-service** (monólito modular; os módulos da AF em hexagonal):

```mermaid
flowchart LR
    subgraph core["core-service"]
        direction TB
        subgraph modulos_ac1["Módulos da AC1 (camadas por módulo)"]
            aluno["aluno<br/>AlunoController · AlunoService"]
            curso["curso<br/>CursoController · MatriculaController<br/>CursoService · MatriculaService"]
            gamif["gamificacao<br/>RankingController · GamificacaoService"]
        end
        subgraph classif["classificacao (RF02) — hexagonal"]
            c_in["adapter/in/web<br/>ClassificacaoController"]
            c_app["application<br/>ClassificarCompetenciaUseCase<br/>ClassificacaoService"]
            c_out_ml["adapter/out/ml<br/>FastApiClassificadorAdapter<br/>(RestClient, 2 s)"]
            c_out_db["adapter/out/persistence<br/>ClassificacaoPersistenceAdapter"]
            c_out_col["adapter/out/colaborador<br/>DesempenhoDoColaboradorAdapter"]
        end
        subgraph trein["treinamento (RF05) — hexagonal"]
            t_in["adapter/in/web · TreinamentoController<br/>adapter/in/messaging · ResultadoTreinamentoListener<br/>adapter/in/agendamento · ReenvioDePendentesAgendado"]
            t_app["application<br/>SolicitarTreinamentoUseCase<br/>TreinamentoService"]
            t_out_mq["adapter/out/messaging<br/>RabbitPublicadorDeTreinamento"]
            t_out_db["adapter/out/persistence<br/>TreinamentoPersistenceAdapter"]
        end
        curso -->|"evento CursoConcluido<br/>(após salvar)"| gamif
        c_in --> c_app
        c_app --> c_out_ml
        c_app --> c_out_db
        c_app --> c_out_col
        c_out_col --> aluno
        c_out_col --> curso
        t_in --> t_app
        t_app --> t_out_mq
        t_app --> t_out_db
    end
    c_out_ml -->|REST| ml["ml-service"]
    t_out_mq -->|AMQP| rabbit[("RabbitMQ")]
    rabbit -->|AMQP| t_in
```

**ia-service** (módulo `orientacao`, hexagonal):

```mermaid
flowchart LR
    subgraph ia["ia-service"]
        direction TB
        in_web["adapter/in/web<br/>RecomendacaoController (RF03)<br/>AgenteController (RF04)"]
        app["application<br/>RecomendarCursosUseCase · RecomendacaoService<br/>ConversarComAgenteUseCase · DecidirAcaoUseCase · AgenteService"]
        dom["domain<br/>Recomendacao · TrechoDeDocumento<br/>AcaoProposta (AGUARDANDO_AUTORIZACAO → …)"]
        out_ai["adapter/out/ai<br/>SpringAiGeradorDeRecomendacao<br/>SpringAiAgenteAdapter + FerramentasDoAgente (@Tool)"]
        out_kn["adapter/out/knowledge<br/>KnowledgeHttpAdapter"]
        out_core["adapter/out/core<br/>CoreServiceAdapter · ExecutorDeAcoesAdapter"]
        out_db["adapter/out/persistence<br/>AcaoPersistenceAdapter (@Version)"]
        in_web --> app --> dom
        app --> out_ai
        app --> out_kn
        app --> out_core
        app --> out_db
    end
    out_ai -->|HTTPS| openai["OpenAI"]
    out_kn -->|REST| kn["knowledge-service"]
    out_core -->|REST| core["core-service"]
```

## 5. Microsserviços e gateway

Rotas do **Spring Cloud Gateway** (`gateway/src/main/resources/application.yml`):

| Rota | Destino | Prioridade |
| --- | --- | --- |
| `/api/ia/**` | `ia-service:8082` | 0 (avaliada primeiro) |
| `/api/**`, `/swagger-ui/**`, `/v3/api-docs/**` | `core-service:8081` | 100 |

O front nunca chama um serviço diretamente: o Nginx do container `frontend` repassa `/api/` ao
gateway. `ml-service` e `knowledge-service` são **internos** — só o core e o ia-service os
chamam — e não têm rota pública.

Por que **estes** serviços e não outros: o núcleo (cadastro, cursos, gamificação) continua um
monólito modular, como decidido no ADR-001 — não há métrica que justifique dividi-lo, e a equipe
é pequena (RNF05). Os componentes de IA viraram serviços porque têm outra linguagem (Python),
outro ciclo de vida (modelos retreinados, LLM trocável), outra dependência externa (OpenAI) e
outro perfil de falha e de carga; isolá-los atende o RNF04 e permite escalar só o ML (RNF01).

## 6. Arquitetura hexagonal

Os módulos novos da AF (`classificacao` e `treinamento` no core, `orientacao` no ia-service)
seguem **ports & adapters** (modelo da referência V5.3):

```
classificacao/
├── domain/                     # regras puras: NivelCompetencia, PerfilDeCompetencia, Classificacao
├── application/
│   ├── port/in/                # o que o módulo oferece: ClassificarCompetenciaUseCase
│   ├── port/out/               # o que ele precisa: ClassificadorDeCompetencia, ClassificacaoRepository
│   └── service/                # caso de uso em Java puro: ClassificacaoService
├── adapter/
│   ├── in/web/                 # REST → porta de entrada
│   └── out/{ml,persistence,colaborador}/   # portas de saída → FastAPI, JPA, outros módulos
└── config/                     # único lugar que liga portas a adapters
```

- `domain` e `application` **não importam** Spring, JPA, RestClient, RabbitTemplate nem ChatClient.
  A regra é verificada por teste (`ArquiteturaHexagonalTest` no core e no ia-service) — se alguém
  importar um framework ali, o build quebra.
- Os casos de uso são testados só com Mockito, sem subir Spring; trocar FastAPI por outro
  modelo, ou RabbitMQ por outro broker, muda apenas um adapter.
- Os módulos da AC1 (`aluno`, `curso`, `gamificacao`) seguem em camadas por módulo
  (`api/application/domain/internal`), como no ADR-001.

## 7. Comunicação síncrona × assíncrona

| Interação | Tipo | Por quê |
| --- | --- | --- |
| Front → gateway → core / ia-service | **REST** | O usuário está esperando a resposta na tela |
| core → ml-service (classificar, RF02) | **REST síncrono** | Inferência leva milissegundos e o resultado é a própria resposta; timeout de 2 s (RNF01) e 503 se o ML falhar, sem afetar o resto |
| ia-service → knowledge-service / core (RF03, RF04) | **REST síncrono** | Recuperação e consulta rápidas, necessárias para montar a resposta |
| ia-service → OpenAI | **REST síncrono (HTTPS)** | Resposta do LLM faz parte da resposta ao usuário; sem chave ou com falha, o serviço degrada |
| core → RabbitMQ → ml-worker (pedido de treino, RF05) | **Assíncrono (AMQP)** | Treinar é demorado e não precisa de resposta imediata; desacopla o pedido do treino e mantém o pedido mesmo com o ML fora (RNF02) |
| ml-worker → RabbitMQ → core (resultado, RF05) | **Assíncrono (AMQP)** | O andamento chega quando o treino evolui; o core atualiza o status e o front acompanha por *polling* a cada 5 s |
| curso → gamificação (dentro do core) | Evento interno (Spring) | Mesmo processo e mesma transação; publicado só depois de salvar |

Tratamento de falhas no assíncrono (RF05): fila durável, mensagem persistente (`delivery_mode=2`),
*publisher confirm* no core, **gravar antes de publicar** (teste com `InOrder`), reenvio agendado
do que não chegou ao broker, *prefetch* 1 e **ACK manual** no worker só depois de publicar o
resultado, mensagens repetidas ou fora de ordem que não fazem o status voltar, e mensagem
inválida rejeitada sem reentrega infinita.

```mermaid
sequenceDiagram
    autonumber
    actor U as Colaborador
    participant C as core-service
    participant DB as PostgreSQL
    participant Q as RabbitMQ
    participant W as ml-worker
    participant M as ml-service
    U->>C: POST /api/treinamentos
    C->>DB: grava PENDENTE
    C->>Q: publica em ml.training.requests (persistente + confirm)
    C-->>U: 202 Accepted + Location
    Note over Q,W: worker parado → mensagem fica "Ready" na fila (RNF02)
    Q->>W: entrega o pedido
    W->>Q: EM_ANDAMENTO em ml.training.results
    W->>W: treina e grava versão N+1 no volume
    W->>Q: CONCLUIDO (versão, acurácia)
    W->>Q: ACK do pedido
    Q->>C: resultados (@RabbitListener)
    C->>DB: atualiza status
    U->>C: GET /api/treinamentos (a cada 5 s)
    M->>M: próxima classificação usa a versão N+1
```

## 8. Decisão arquitetural (ADR)

- [ADR-001](docs/adr/ADR-001.md) — evolução do monólito em camadas para **monólito modular** (AC2).
- [ADR-002](docs/adr/ADR-002.md) — **arquitetura híbrida**: núcleo em monólito modular + serviços de IA atrás do gateway (AF).

| Campo | ADR-002 (resumo) |
| --- | --- |
| Contexto | Novos requisitos de ML, RAG e agentes; equipe reduzida (RNF05); IA precisa evoluir sem afetar o cadastro (RNF04); treinamentos aceitos com o ML fora (RNF02). O gatilho de revisão do ADR-001 (deploy independente) foi disparado pela IA |
| Decisão | Núcleo continua monólito modular (`core-service`); ML, RAG e agente viram serviços independentes atrás do Spring Cloud Gateway; REST quando há resposta imediata, RabbitMQ para treinamento |
| Justificativa | Independência só onde os RNFs exigem; um deploy para o resto; módulos novos em hexagonal |
| Consequência / trade-off | Falhas distribuídas (timeouts, 503, reenvio), consistência eventual no RF05, banco e broker compartilhados ainda são ponto único de falha |

## 9. Requisitos arquiteturalmente significativos (ASRs)

| ASR | Decisão que ele influenciou |
| --- | --- |
| **RNF02** — aceitar treinamento com o ML indisponível | **Integração/infraestrutura:** RabbitMQ com fila durável; o **core** (e não a API de ML) é o publicador e grava antes de publicar; agendador de reenvio. Pedido feito com o worker parado continua na fila e é processado quando ele volta |
| **RNF03** — proteger dados pessoais e controlar o acesso dos agentes | **Segurança:** *human-in-the-loop* — ferramentas do agente só leem ou **propõem**; executar exige `POST .../autorizar` do próprio colaborador; ferramentas sem parâmetro de colaborador; LLM recebe só ID e métricas |
| **RNF04** — evoluir a IA sem comprometer cadastro e consulta | **Organização:** fronteira de serviço para a IA + gateway; o core sobe sem ML, sem broker e sem chave; ML lento vira 503 só na classificação |
| RNF01 (complementar) | Modelo em memória, timeout de 2 s no cliente, `ml-service` escalável sozinho |
| RNF05 (complementar) | Não dividir o núcleo; um compose, um banco, um broker |

## 10. Testes e qualidade

| Serviço | Comando | Testes |
| --- | --- | --- |
| core-service | `cd core-service && ./mvnw clean verify` | 154 testes · JaCoCo: regra ≥ 90% de linhas (atual 97,7% linhas, 98% branches) |
| gateway | `cd gateway && ./mvnw clean verify` | 5 testes (rotas com backends falsos) |
| ia-service | `cd ia-service && ./mvnw clean verify` | 73 testes · JaCoCo: regra ≥ 85% de linhas (atual 99% linhas) |
| ml-service (+ worker) | `cd ml-service && pip install -r requirements-dev.txt && pytest` | 24 testes |
| knowledge-service | `cd knowledge-service && pip install -r requirements-dev.txt && pytest` | 12 testes |

Tipos de teste: unitários com **Mockito** (incluindo `InOrder` para "salvar antes de publicar"),
**@WebMvcTest** + MockMvc nos controllers, **@DataJpaTest** nos repositórios, adapters HTTP contra
servidor real/simulado (o teste do RNF01 usa um ML que demora 3 s e exige 503 em menos de 2 s),
ChatModel falso para o Spring AI e testes que garantem a regra hexagonal.

## 11. Estrutura do repositório

```
├── docker-compose.yml      # sobe tudo: docker compose up --build
├── .env.example            # opcional (OPENAI_API_KEY etc.)
├── frontend/               # Vue 3 + Vite, servido por Nginx
├── gateway/                # Spring Cloud Gateway
├── core-service/           # Spring Boot 4: monólito modular (RF01, RF02, RF05)
├── ml-service/             # FastAPI + scikit-learn (RF02) e ml-worker (RF05)
├── ia-service/             # Spring Boot 3 + Spring AI (RF03, RF04)
├── knowledge-service/      # FastAPI + TF-IDF (RF03)
└── docs/
    ├── adr/                # ADR-001, ADR-002
    └── ac1/                # README da AC1 (BDD, TDD, evidências)
```

## 12. Limitações

- **Sem autenticação real:** o colaborador é escolhido no login e enviado no cabeçalho
  `X-Colaborador-Id`. O escopo por colaborador é respeitado no servidor, mas qualquer cliente pode
  se passar por outro ID. Próximo passo: OAuth2/JWT validado no gateway.
- **RNF01 não foi medido sob carga:** há modelo em memória e timeout de 2 s, mas não há teste de
  carga com 300 usuários simultâneos (ex.: k6/Gatling) nem réplicas configuradas.
- **Dados sintéticos:** o modelo de competência é treinado com dados gerados (semente fixa); a
  acurácia exibida não vale para dados reais.
- **RAG simples:** recuperação por TF-IDF sobre 10 documentos em JSON, sem embeddings, sem banco
  vetorial e sem avaliação de qualidade (ex.: RAGAS).
- **IA generativa depende de uma chave de LLM** (OpenAI ou provedor compatível, como a Groq,
  que tem plano gratuito com limite de uso): sem chave, a recomendação usa só os
  documentos e o assistente fica desligado.
- **Mensageria sem DLQ:** mensagens inválidas são descartadas e registradas em log, mas não vão
  para uma *dead-letter queue*; o reenvio do core é *at-least-once* (um treino pode, raramente,
  rodar duas vezes).
- **Ponto único de falha:** um Postgres e um RabbitMQ compartilhados, um host (Docker Compose), sem
  réplicas nem orquestrador.
- **Sem observabilidade distribuída:** há `actuator/health`, mas não há tracing, métricas
  centralizadas nem logs agregados.
- **Lembretes do agente** são registrados como ação executada, sem envio real de notificação.
