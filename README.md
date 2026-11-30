# futzin

Auxiliador de partidas de futebol 5x5. Veja a [especificação](SPEC.md).

## Estrutura

- `backend/`: Java 17 e Spring Boot, em arquitetura hexagonal (`domain`, `application`, `adapter-web`, `adapter-persistence`, `adapter-push`, `bootstrap`).
- `frontend/`: React, TypeScript e Vite (`domain`, `data`, `presentation`).

## Back

Requer o JDK 17 em `JAVA_HOME`. O Maven vem pelo wrapper.

```powershell
cd backend
.\mvnw.cmd verify                                # compila, testa e gera o jar
& "$env:JAVA_HOME\bin\java.exe" -jar bootstrap\target\bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

O servidor sobe em `http://localhost:8080`. Por enquanto ele só inicia com o perfil `local`, que guarda as sessões em memória (elas se perdem ao reiniciar) e identifica o jogador pelo cabeçalho `X-Player-Id`, sem autenticação.

### API

| Método e rota | Corpo | Ação |
|---|---|---|
| `POST /api/sessions` | `{"hostNickname": "Dono", "teamSize": 5}`; ambos opcionais | Cria a sessão; sem apelido, o anfitrião só organiza |
| `POST /api/sessions/{codigo}/participants` | `{"nickname": "Zeca"}` | Entra na sessão e participa do sorteio |
| `GET /api/sessions/{codigo}` | | Mostra os times e a fila |
| `POST /api/sessions/{codigo}/match` | `{"durationMinutes": 10, "goalLimit": 3}`; `goalLimit` opcional (1 a 20) | Anfitrião inicia a partida (ao menos 1 jogador por time) |

| `POST /api/sessions/{codigo}/match/finish` | | Anfitrião encerra a partida; os reservas entram |
| `POST /api/sessions/{codigo}/team-size` | `{"teamSize": 7}` | Anfitrião muda o tamanho dos times, entre partidas |
| `POST /api/sessions/{codigo}/match/goals` | `{"player": 3}` | Marca um gol para o jogador de número 3 |
| `POST /api/sessions/{codigo}/match/assists` | `{"player": 3}` | Marca uma assistência |
| `DELETE /api/sessions/{codigo}/match/goals/{id}` | | Desfaz o gol |
| `DELETE /api/sessions/{codigo}/match/goals/{id}/assist` | | Desfaz a assistência |
| `GET /api/push/public-key` | | Chave pública das notificações (404 se desligadas) |
| `POST /api/sessions/{codigo}/subscriptions` | inscrição do navegador | Ativa os avisos do aparelho |

### Chaves das notificações

Ficam em `backend/config/application-local.properties`, que não é versionado. Rode o jar a partir de `backend/` para que ele seja lido. Em outra máquina, gere as chaves com `npx web-push generate-vapid-keys`:

```properties
futzin.push.public-key=...
futzin.push.private-key=...
```

Sem as chaves, o app funciona com as notificações desligadas.

## Front

```powershell
cd frontend
npm install
npm test
npm run dev        # http://localhost:5173
npm run dev:lan    # acessível por celulares na mesma rede
```

## Notificações no Android

Pelo IP da rede o endereço é HTTP, e o Chrome só libera notificações com uma exceção de teste:

1. No celular, abra `chrome://flags/#unsafely-treat-insecure-origin-as-secure`.
2. Informe o endereço do app (ex.: `http://192.168.0.10:5173`), escolha **Enabled** e reinicie o Chrome.
3. Abra o app, entre na partida, toque em **Ativar avisos** e permita.

Use só em aparelhos de teste e desative depois. Celular e computador precisam de internet. Com HTTPS (publicado), nada disso é necessário.

## Testar com celulares

1. Suba o back (comandos acima) e, em outro terminal, rode `npm run dev:lan` em `frontend/`.
2. O Vite mostra o endereço `Network`, como `http://192.168.0.10:5173`. Abra **esse endereço**, e não `localhost`, no aparelho do anfitrião.
3. Crie a partida e peça para os outros escanearem o QR, todos no mesmo Wi-Fi.

Se o celular não abrir a página, libere o Node.js no firewall do Windows para redes privadas. A porta é a 5173.

Para simular vários jogadores em um só computador, use navegadores ou perfis de navegador diferentes. Abas e janelas anônimas do mesmo navegador compartilham o armazenamento e contam como o mesmo jogador.
