# futzin — Especificação do MVP

Auxiliador de partidas de futebol (5x5 por padrão, de 1x1 a 11x11). Um celular cria a partida e mostra um QR; os outros jogadores escaneiam e são sorteados entre o time **Vermelho** e o time **Azul**.

## 1. Visão geral e papéis

Web app / PWA, sem instalação e sem cadastro.

| Papel | O que faz |
|---|---|
| **Anfitrião** | Cria a partida, mostra o QR, controla cronômetro e placar. Escolhe se também joga. |
| **Jogador** | Escaneia o QR, informa um apelido, é sorteado e acompanha a partida. |
| **Reserva** | Entrou depois de completas as vagas e aguarda para jogar. |

## 2. Fluxo

1. O anfitrião cria a sessão, escolhe quantos jogam de cada lado e define se vai jogar.
2. O lobby mostra o QR e um código curto.
3. Os jogadores entram e são sorteados.
4. O anfitrião escolhe a duração (padrão de 10 minutos, de 1 a 90) e inicia a partida.
5. A partida fica em andamento ou pausada.
6. A partida é encerrada.
7. O anfitrião abre a próxima partida ou encerra a sessão.

Uma **sessão** (a "pelada") mantém o mesmo QR e contém várias partidas.

Estados da partida: `lobby` → `em_andamento` → `encerrada`. Pausa e acréscimo ainda não foram implementados.

## 3. Regras

### Entrada e sorteio
- O sorteio acontece no scan: o jogador entra no time com menos jogadores; em empate, o time é aleatório.
- O anfitrião escolhe o tamanho dos times, de 1 a 11 (padrão 5). Com os dois completos, quem chega vai para a reserva.
- O tamanho pode ser mudado entre partidas: ao aumentar, os reservas ocupam as vagas; ao diminuir, os últimos a chegar em cada time vão para o começo da reserva.
- O sorteio é feito no servidor, de forma atômica, para suportar scans simultâneos.
- Um token anônimo salvo no aparelho recupera a mesma vaga após recarregar ou fechar o navegador. Escanear de novo não duplica o jogador.
- Se o anfitrião escolheu jogar, ocupa uma das 10 vagas e entra no sorteio.

### Posições
- Formação por time: 1 goleiro, 1 fixo, 2 alas, 1 pivô.
- A posição é sorteada entre as vagas livres do time.
- O anfitrião pode trocar posições e times.

### Reserva e troca de times
- A reserva segue a ordem de chegada.
- A troca é automática, assim que a partida termina.
- Os primeiros da reserva, até o tamanho de um time, entram no time que perdeu.
- Com menos reservas que o tamanho do time, os perdedores que continuam são sorteados.
- No empate, o time que sai é sorteado. Havendo reservas para dois times completos, os dois saem: o sorteado recebe os primeiros reservas, e os seguintes entram no outro.
- Quem sai vai para o fim da reserva; quem não coube continua na frente.
- Futuro (ainda não implementado): quando um titular sair da sessão, o primeiro da reserva ocupa a vaga.

### Fim da partida
- A partida termina quando o tempo acaba ou quando o anfitrião a encerra, com confirmação.
- Ao iniciar, o anfitrião escolhe a duração e, se quiser, um limite de 1 a 20 gols. O formulário repete a última escolha.
- Quando um time atinge o limite, o app pede ao anfitrião a confirmação do fim. Até lá não entram novos gols, mas é possível desfazer um gol ou marcar a assistência. O cronômetro continua correndo.

### Cronômetro
- Regressivo, com pausa e acréscimo.
- O servidor guarda o instante de início e o tempo acumulado; cada celular calcula o tempo localmente, e todos veem o mesmo valor.

### Placar, gols e assistências
- Cada jogador registra o próprio gol ou assistência tocando em si no campo; o anfitrião registra para qualquer jogador.
- Todo gol tem autor e conta para o time dele. Quem está na fila não pontua.
- A assistência vai para o gol mais recente de um colega que ainda não tenha uma; por isso o gol é marcado antes.
- Cada um desfaz os próprios lances; o anfitrião desfaz qualquer um. Desfazer um gol remove a assistência dele.
- Os lances só podem ser registrados ou desfeitos durante a partida. No fim, o placar trava, pois já decidiu a troca; ele zera quando a próxima começa.

### Notificações (Android)
- Opcionais, ativadas por participante ou pelo anfitrião em "Ativar avisos".
- Avisos de partida iniciada e de fim de partida, com o placar.
- Usam Web Push com chaves VAPID e exigem HTTPS ou `localhost`.
- O servidor só envia para serviços de notificação conhecidos.

### Início
- É permitido iniciar com menos de 10 jogadores, com aviso, desde que haja pelo menos 1 por time.

## 4. Telas

1. **Início:** "Criar partida" e "Entrar com código".
2. **Configuração:** "vou jogar" na criação; duração ao iniciar a partida.
3. **Lobby do anfitrião:** QR, código, campo e fila.
4. **Entrada do jogador:** apelido e revelação do time e da posição.
5. **Partida:** campo vertical com 5 jogadores de cada lado, cronômetro, placar e fila. Controles visíveis só para o anfitrião.
6. **Fim de partida:** resultado e rodízio proposto.
7. **Histórico:** partidas, resultados, gols e vitórias por jogador.

## 5. Histórico

- Persistido no servidor e visível aos participantes da sessão.
- Sem login, o jogador é reconhecido pelo token do aparelho. Trocar de aparelho ou limpar o navegador gera um novo jogador.

## 6. Design técnico

### 6.1 Stack

| Camada | Tecnologia |
|---|---|
| Front | React, TypeScript e Vite, com plugin PWA |
| Back | Java 17 com Spring Boot, build Maven multi-módulo |
| Banco | Supabase (Postgres) |

### 6.2 Princípio: arquitetura hexagonal

As regras de negócio ficam no interior e não conhecem HTTP, banco, Supabase nem Spring. As pontas podem ser trocadas sem alterar o interior. As dependências apontam sempre para dentro:

`adapters → application → domain`

```
React ────HTTP/WebSocket──▶ [ adapters de entrada ]
                                    │ portas de entrada
                            [ application: casos de uso ]
                                    │
                            [ domain: regras ]
                                    │ portas de saída
                            [ adapters de saída ] ──▶ Supabase (Postgres)
```

### 6.3 Módulos do back

| Módulo | Contém | Pode depender de |
|---|---|---|
| `domain` | Entidades, objetos de valor e regras: sorteio, posições, fila, rodízio, cronômetro, placar | Somente o JDK |
| `application` | Casos de uso, portas de entrada e de saída, autorização do anfitrião | `domain` |
| `adapter-web` | REST, WebSocket, DTOs, validação do token | `application` |
| `adapter-persistence` | Repositórios, entidades de banco, mapeadores, migrações (Flyway) | `application` |
| `adapter-push` | Envio de notificações Web Push e agendamento | `application` |
| `bootstrap` | Spring Boot, configuração e ligação das portas aos adapters | Todos |

**Portas de entrada (casos de uso):** criar sessão, entrar na sessão, sair, iniciar, pausar, retomar e encerrar partida, dar acréscimo, marcar e desfazer gol, trocar posição ou time, confirmar rodízio, consultar histórico.

**Portas de saída:** `SessionRepository`, `MatchRepository`, `EventPublisher` (atualização em tempo real), `Clock`, `RandomSource` (sorteio, declarada no `domain`, que é quem a usa) e `CodeGenerator`.

### 6.4 Regras de proteção do interior

- `domain` e `application` não têm anotações nem imports de Spring, JPA ou Supabase.
- Entidades de domínio, entidades de banco e DTOs da API são classes separadas, convertidas nos adapters.
- A direção das dependências é garantida pelos módulos Maven e verificada com ArchUnit.
- Tempo e aleatoriedade entram por portas, para que os testes sejam determinísticos.
- O domínio é testado sem subir Spring nem banco.

### 6.5 Integração

- O front fala **somente com a API Java**, nunca direto com as tabelas do Supabase.
- Tempo real por WebSocket do próprio back, atrás da porta `EventPublisher`.
- Autenticação anônima do Supabase; o adapter web valida o token e entrega ao caso de uso apenas o identificador do jogador.
- Scans simultâneos: cada alteração na sessão é transacional, com controle de versão e nova tentativa em caso de conflito. O sorteio continua no domínio.
- RLS ativado sem políticas de acesso público, para que as tabelas só sejam acessadas pelo back.

### 6.6 Front (React)

Mesma separação, mais enxuta, já que as regras são do back:

- `domain`: modelos e portas (API, canal de tempo real, armazenamento local) em TypeScript puro, sem imports do React.
- `data`: implementações HTTP, WebSocket e armazenamento local.
- `presentation`: telas, componentes, hooks e estado.

O campo é desenhado com SVG e CSS.

O app não decide time, posição, fila ou placar; ele exibe o estado enviado pelo back e calcula apenas a contagem do cronômetro.

**QR:** gerado no front. A câmera nativa do celular lê o código e abre o link `/j/{codigo}`.

### 6.7 Entidades

| Entidade | Conteúdo principal |
|---|---|
| `session` | código, anfitrião, duração padrão |
| `player` | token anônimo, apelido |
| `session_player` | jogador na sessão, status (titular, reserva, saiu), ordem na fila |
| `match` | sessão, estado, início, tempo acumulado, acréscimo |
| `match_player` | partida, jogador, time, posição |
| `goal` | partida, time, autor, assistente (opcional) |
| `push_subscription` | sessão, jogador, endereço de entrega e chaves do aparelho |

### 6.8 Ambiente local

Tudo deve funcionar na máquina de desenvolvimento, sem depender de Netlify, Render ou do Supabase na nuvem.

| Peça | Como roda | Porta padrão |
|---|---|---|
| Banco e autenticação | Supabase CLI (`supabase start`), que usa Docker | 54321 (API), 54322 (Postgres) |
| Back | Spring Boot com o perfil `local` | 8080 |
| Front | Servidor de desenvolvimento do Vite | 5173 |

Pré-requisitos: Docker, Supabase CLI, JDK 17 e Node.js.

O futzin usa somente o Java 17, em desenvolvimento, testes e publicação: o Maven compila com `release` 17 e o Dockerfile do Render usa imagens Java 17.

**Teste com celulares na mesma rede Wi-Fi:**

- O Vite é exposto na rede (`--host`) e o QR usa o IP da máquina, pois `localhost` no celular aponta para o próprio celular.
- O anfitrião abre o app pelo IP, e o QR usa o mesmo endereço.
- O Vite encaminha `/api` para o back, então os celulares acessam um único endereço. As URLs continuam configuráveis por variáveis de ambiente.
- O firewall do computador precisa liberar a porta 5173 e, quando o app passar a usar o Supabase local para autenticação, a 54321.
- Em HTTP pelo IP local, o navegador não habilita a instalação como PWA nem o Wake Lock. O app deve funcionar sem eles; os dois são validados com HTTPS na publicação.

### 6.9 Configuração e publicação

| Peça | Destino |
|---|---|
| Front | Netlify |
| Back | Render, via Dockerfile |
| Banco e autenticação | Projeto no Supabase |

- Nenhuma URL ou chave fica fixa no código: tudo vem de variáveis de ambiente.
- O repositório traz arquivos `.env.example`; os arquivos com valores reais não são versionados.
- Front: `VITE_API_URL`, `VITE_WS_URL`, `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY` e `VITE_PUBLIC_URL` (base do link no QR).
- Back: credenciais do banco, dados para validar o token do Supabase, origens permitidas no CORS, porta (`PORT`) e chaves VAPID (`FUTZIN_PUSH_PUBLICKEY`, `FUTZIN_PUSH_PRIVATEKEY`, `FUTZIN_PUSH_SUBJECT`).
- O Netlify precisa redirecionar todas as rotas para `index.html`, para que `/j/{codigo}` abra direto.
- As mesmas migrações do Flyway criam o banco local e o da nuvem.
- No plano gratuito do Render, o serviço hiberna sem uso e a primeira requisição demora. O front mostra um estado de carregamento; vale acordar o serviço antes da pelada ou usar um plano pago.

### 6.10 Testes

**Regra:** toda funcionalidade tem testes unitários, entregues junto com o código. Uma funcionalidade só está pronta quando os testes dela passam.

| Camada | Ferramentas | O que testar |
|---|---|---|
| `domain` (back) | JUnit 5, AssertJ | Cada regra, incluindo limites e erros |
| `application` (back) | JUnit 5, portas substituídas por implementações em memória | Cada caso de uso e a autorização do anfitrião |
| Adapters (back) | JUnit 5, Mockito | Conversões, validações e respostas de erro |
| Front | Vitest, React Testing Library | Domínio, implementações de `data`, hooks e telas |

Testes unitários não usam banco, rede nem relógio real. `Clock` e `RandomSource` têm versões controladas pelo teste.

**Cenários mínimos por funcionalidade:**

| Funcionalidade | Cenários |
|---|---|
| Criar sessão | Anfitrião jogando e só organizando; código gerado |
| Entrada e sorteio | Time com menos jogadores; empate; 5 por time; 11º na fila; mesmo token sem duplicar |
| Posições | Formação respeitada; vaga livre; troca pelo anfitrião |
| Saída e fila | Primeiro da fila herda time e posição; fila vazia |
| Reserva | Perdedor recebe os primeiros; poucos reservas; empate com sorteio; reserva maior que um time |
| Tamanho dos times | De 1 a 11; aumentar e diminuir entre partidas |
| Cronômetro | Iniciar, pausar, retomar, acréscimo e encerrar; transições inválidas |
| Placar | Gol e assistência; permissões; desfazer; placar zerado em nova partida |
| Notificações | Inscrição; início e fim da partida; inscrição expirada; endereço não permitido |
| Início da partida | Menos de 10 com aviso; time sem jogadores |
| Autorização | Quem não é anfitrião não controla a partida |
| Histórico | Resultados, gols e vitórias por jogador |

Além dos unitários, poucos testes de integração cobrem o que eles não alcançam: persistência no Postgres, migrações e entradas simultâneas.

## 7. Requisitos não funcionais

- Mobile-first e legível sob sol.
- Mudanças aparecem em todos os celulares em até 2 s.
- Requer internet.
- Tela do anfitrião sempre ligada (Wake Lock, quando suportado).
- Times identificados por texto além da cor.

## 8. Fases e critérios de aceite

| Fase | Entrega | Aceite |
|---|---|---|
| 1 | Sessão, QR, entrada e sorteio no campo | 10 aparelhos resultam em 5x5; o 11º vai para a fila. |
| 2 | Cronômetro e placar | Mesmo tempo e placar em todos, inclusive após recarregar. |
| 3 | Posições, fila e rodízio | Saídas e fim de partida movem os jogadores conforme as regras. |
| 4 | Histórico | Resultados e estatísticas continuam disponíveis depois. |

Cada fase é aceita primeiro no ambiente local, com celulares na mesma rede. A publicação não bloqueia o desenvolvimento.

Em todas as fases: cada funcionalidade entregue tem seus testes unitários (seção 6.10), todos os testes passam, os de domínio rodam sem Spring e sem banco, e as verificações do ArchUnit passam.

## 9. Fora do MVP

Contas de usuário, sorteio por nível, app nativo, modo offline e transferência de anfitrião.
