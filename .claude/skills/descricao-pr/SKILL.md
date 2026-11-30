---
name: descricao-pr
description: Gera a descrição de um Pull Request do futzin com um diagrama da regra de negócio, um diagrama do que foi alterado e um resumo curto dos testes com seus nomes. Use quando o usuário pedir para criar, escrever ou atualizar a descrição de um PR, ou para abrir um PR.
argument-hint: "[número do PR ou branch base]"
---

# Descrição de PR

Argumento opcional: `$ARGUMENTS` (número de um PR existente ou nome da branch base).

## 1. Levantar as mudanças

- Com número de PR: `gh pr view <n> --json title,body,baseRefName,headRefName` e `gh pr diff <n>`.
- Sem número: a base é a do argumento ou a branch padrão do remoto. Use `git log <base>..HEAD --oneline` e `git diff <base>...HEAD`.
- Se houver alterações sem commit, avise que elas não entram na descrição.
- Se não houver repositório Git ou diferença para a base, diga isso e pare. Não invente conteúdo.

## 2. Entender a regra de negócio

- Leia o código alterado por inteiro, não só as linhas do diff, e siga as chamadas até a regra em `backend/domain` e `backend/application`.
- Compare com as seções correspondentes do `SPEC.md`.
- **O diagrama descreve o que o código faz.** Se o código divergir do `SPEC.md`, registre a divergência em "Atenção".
- Inclua só as regras afetadas pelo PR, não o sistema inteiro.
- Se o PR não tocar em regra de negócio (build, estilo, configuração), escreva "Sem mudança de regra de negócio" e omita o primeiro diagrama.

## 3. Montar os diagramas (Mermaid)

**Regra de negócio:** `flowchart TD` para decisões ou `stateDiagram-v2` para estados. Use a linguagem do jogo (anfitrião, reserva, time perdedor), sem nomes de classes. Mostre condições, limites e casos de erro.

**O que foi alterado:** `flowchart LR` com os componentes tocados, agrupados em `subgraph` por módulo (`domain`, `application`, `adapter-*`, `bootstrap`, front `domain`/`data`/`presentation`) e as ligações reais entre eles. Marque:

```
classDef novo fill:#d4f7d4,stroke:#2e7d32,color:#000
classDef alterado fill:#fff3c4,stroke:#b58900,color:#000
classDef removido fill:#fbd5d5,stroke:#c62828,color:#000
```

Componentes não alterados só entram se forem necessários para entender a ligação, sem classe. Não inclua arquivos de teste.

Para o Mermaid renderizar no GitHub: coloque todo rótulo entre aspas (`A["Time cheio?"]`), use ids simples sem acento e não use `end` como id. Mantenha cada diagrama com no máximo cerca de 15 nós; agrupe se passar disso.

## 4. Testes

- Liste apenas os testes do diff que mudam o comportamento verificado: novos, removidos ou com cenário ou resultado esperado diferente.
- Ignore ajustes mecânicos, como mudança de assinatura, renomeação, imports, formatação, mocks ou dados de apoio que não mudam o que o teste garante. Na dúvida, leia o teste antes e depois.
- Marque os removidos com "(removido)". Se só houver ajustes mecânicos, escreva "Sem mudança de comportamento nos testes".
- Uma linha por classe de teste no JUnit; no Vitest, uma por `describe` principal (ou por arquivo, se não houver).
- Em cada linha, os nomes exatos desses testes (método ou `@DisplayName` no JUnit, `it`/`test` no Vitest), separados por vírgula.
- Uma única frase curta por linha resumindo as regras que o grupo garante.
- Se não houver testes, escreva "Este PR não inclui testes".
- Não afirme que os testes passam sem tê-los executado nesta sessão.

## 5. Formato

Escreva em português:

````markdown
## Resumo
<1 a 3 frases: o que muda e por quê>

## Regra de negócio
```mermaid
...
```

## O que foi alterado
```mermaid
...
```
🟩 novo · 🟨 alterado · 🟥 removido

## Testes
| Classe | Testes | O que garante |
|---|---|---|
| `Classe` | `metodo`, `outroMetodo` | ... |

## Atenção
<divergências com o SPEC.md ou riscos; omita a seção se não houver>
````

## 6. Entregar

1. Mostre a descrição ao usuário e pergunte se pode publicar.
2. Só depois da confirmação, salve o texto em um arquivo temporário UTF-8 fora do projeto e use `gh pr edit <n> --body-file <arquivo>` ou, se o PR não existir, `gh pr create --base <base> --title "<título>" --body-file <arquivo>`.
3. Se o PR já tiver descrição, preserve o que foi escrito à mão (links de tarefas, checklists) e mostre o que será substituído.
4. Não faça commit nem push sem o usuário pedir.
