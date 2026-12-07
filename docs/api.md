# API REST do Nexa CRM

Base local `http://localhost:8080`.

## Sessão e CSRF

| Método | Rota | Entrada | Sucesso |
| --- | --- | --- | --- |
| GET | `/auth/csrf` | — | 200 com `{ "cabecalho": "X-CSRF-TOKEN", "token": "…" }` em `dados` |
| POST | `/auth/login` | `{ "email": "nome@exemplo.com", "senha": "…" }` | 200 com o usuário em `dados` e cookie de sessão |
| GET | `/auth/me` | Sessão | 200 com o usuário em `dados` |
| POST | `/auth/logout` | Sessão e token CSRF | 204 |

Use `credentials: "include"` no `fetch` e `withCredentials: true` no Axios. O front-end deve usar `localhost` tanto na porta 5173 quanto para chamar a API na porta 8080. O navegador gerencia o cookie de sessão `JSESSIONID`, que é `HttpOnly`. A sessão expira após 30 minutos de inatividade.

1. Antes de fazer login, consulte `GET /auth/csrf` com credenciais habilitadas.
2. Envie o token retornado no cabeçalho indicado em `cabecalho` ao chamar `POST /auth/login`.
3. Consulte `GET /auth/csrf` novamente após o login. Use o novo token em `POST`, `PUT`, `PATCH` e `DELETE`, inclusive no logout e nos uploads.
4. Para uma nova sessão após logout ou expiração, repita o fluxo desde a obtenção do token.

## Respostas

Respostas JSON bem-sucedidas contêm `dados`. Criações retornam 201 com `Location`. Exclusões e logout retornam 204 com corpo vazio. A exibição de fotos e o download de anexos retornam conteúdo binário com o tipo detectado pelo servidor.

```json
{
  "dados": {
    "id": 1,
    "nome": "Pessoa Administradora",
    "email": "admin@exemplo.com",
    "perfil": "ADMINISTRADOR"
  }
}
```

Erros retornam `codigo`, `mensagem` e `campos`. `campos` contém mensagens por campo quando há erros de validação.

```json
{
  "codigo": "DADOS_INVALIDOS",
  "mensagem": "Revise os campos informados.",
  "campos": { "telefone": "Informe de 8 a 15 dígitos." }
}
```

| HTTP | Situação |
| --- | --- |
| 400 | Campos, JSON ou parâmetros inválidos |
| 401 | Credenciais inválidas ou sessão ausente ou expirada |
| 403 | Permissão insuficiente ou token CSRF inválido |
| 404 | Recurso inexistente ou oportunidade fora do escopo do vendedor |
| 405 | Método HTTP indisponível na rota |
| 409 | E-mail de usuário duplicado, vínculo que impede a exclusão ou transição de status inválida |
| 413 | Limite de tamanho excedido |
| 415 | Tipo ou conteúdo de arquivo inválido, ou tipo de requisição incompatível |
| 500 | Falha interna |

## Usuários

Somente `ADMINISTRADOR`. As respostas usam `id`, `nome`, `email` e `perfil`. Senhas e hashes são omitidos.

| Método | Rota | Sucesso |
| --- | --- | --- |
| GET | `/usuarios` | 200 com lista |
| POST | `/usuarios` | 201 com usuário cadastrado |
| GET | `/usuarios/{id}` | 200 com usuário |
| PUT | `/usuarios/{id}` | 200 com usuário atualizado |
| DELETE | `/usuarios/{id}` | 204 |

```json
{
  "nome": "Pessoa Vendedora",
  "email": "vendas@exemplo.com",
  "senha": "<senha escolhida para a conta>",
  "perfil": "VENDEDOR"
}
```

Use `ADMINISTRADOR` ou `VENDEDOR`. Nome e e-mail são obrigatórios. O e-mail é único sem distinção de maiúsculas. A senha tem pelo menos 8 caracteres e até 72 bytes UTF-8. Em `PUT`, omita a senha para manter a atual. O último administrador é protegido contra exclusão e alteração de perfil. Transfira as oportunidades de um vendedor antes de excluí-lo ou mudar seu perfil.

## Clientes

Ambos os perfis podem listar, consultar, cadastrar e editar clientes. A exclusão é restrita ao administrador. Clientes com oportunidades vinculadas retornam 409 na tentativa de exclusão. Ao excluir um cliente sem oportunidades, suas fotos e anexos são removidos.

| Método | Rota | Sucesso |
| --- | --- | --- |
| GET | `/clientes?busca=agencia` | 200 com lista. A busca opcional considera nome, e-mail, telefone e classificação e ignora maiúsculas e acentos |
| POST | `/clientes` | 201 com cliente cadastrado |
| GET | `/clientes/{id}` | 200 com cliente |
| PUT | `/clientes/{id}` | 200 com cliente atualizado |
| DELETE | `/clientes/{id}` | 204 |

```json
{
  "nome": "Agência Exemplo",
  "email": "contato@exemplo.com",
  "telefone": "11999990000",
  "classificacao": "QUENTE"
}
```

Os quatro campos são obrigatórios. O telefone tem de 8 a 15 dígitos e a classificação é `FRIO`, `MORNO` ou `QUENTE`. A resposta acrescenta `id`, `criadoEm` (ISO 8601 em UTC) e `foto` (caminho relativo ou `null`).

## Oportunidades e funil

O administrador acessa todas as oportunidades. O vendedor lista, consulta, cria, edita e pode excluir suas próprias oportunidades.

| Método | Rota | Sucesso |
| --- | --- | --- |
| GET | `/oportunidades` | 200 com lista |
| POST | `/oportunidades` | 201 com oportunidade criada em `NOVO` |
| GET | `/oportunidades/{id}` | 200 com oportunidade |
| PUT | `/oportunidades/{id}` | 200 com dados atualizados |
| DELETE | `/oportunidades/{id}` | 204 |
| GET | `/oportunidades/funil` | 200 com um objeto cujas chaves são os sete estágios e os valores são listas de oportunidades |
| PATCH | `/oportunidades/{id}/status` | 200 com oportunidade atualizada |

```json
{
  "titulo": "Campanha de lançamento",
  "descricao": "Planejamento e produção do evento",
  "clienteId": 1,
  "vendedorId": 2,
  "valorEstimado": 15000.5,
  "dataPrevista": "2027-03-15"
}
```

Informe todos os campos no `POST` e no `PUT`, com exceção de `vendedorId` nas situações seguintes. O administrador informa um vendedor existente na criação e pode omitir o campo na edição para manter a atribuição. Para o vendedor, a atribuição padrão é sua própria conta. A descrição pode ser vazia. O valor aceita de 0 até 100.000.000, com até duas casas decimais. A resposta inclui `id`, `status`, `criadoEm` e os objetos `cliente` e `vendedor`, cada um com `id` e `nome`.

Para atualizar o status, envie ao `PATCH` um corpo como `{ "status": "EM_CONTATO" }`.

A progressão é `NOVO → EM_CONTATO → QUALIFICADO → PROPOSTA → NEGOCIACAO → GANHO`. Qualquer estágio aberto pode ir diretamente para `PERDIDO`. Repetições, retrocessos, saltos e mudanças a partir de `GANHO` ou `PERDIDO` retornam 409. Use o `PATCH` de status para transições, pois o `PUT` atualiza os demais campos.

## Meus retornos

Cada conta tem sua agenda no SQLite. O vendedor agenda retornos para suas oportunidades, e o administrador pode vincular os seus a qualquer oportunidade aberta. A edição é permitida enquanto o retorno estiver pendente e a oportunidade estiver aberta. Pedidos de escrita usam o mesmo cabeçalho CSRF das outras rotas.

| Método | Rota | Sucesso |
| --- | --- | --- |
| GET | `/retornos` | 200 com a agenda da conta atual |
| POST | `/retornos` | 201 com retorno agendado |
| PUT | `/retornos/{id}` | 200 com retorno atualizado |
| PATCH | `/retornos/{id}/concluir` | 200 com a data de conclusão registrada pelo servidor |
| POST | `/retornos/importacao` | 200 com o retorno importado ou já existente com o mesmo ID na conta |

Cadastro e edição recebem `oportunidadeId`, `data` em `AAAA-MM-DD` e `acao` de até 160 caracteres. As respostas acrescentam `id` (UUID) e `concluidoEm` (ISO 8601 em UTC ou `null`). Concluir duas vezes preserva a primeira data de conclusão. A importação da agenda antiga recebe `usuarioId`, `id`, `entrada` com os campos de cadastro e `concluidoEm` opcional.

## Fotos e anexos

Ambos os perfis têm acesso aos arquivos dos clientes que podem consultar. Envie uma parte chamada `arquivo` em `multipart/form-data`. Com `FormData`, deixe o navegador definir `Content-Type` com o separador apropriado. Inclua o cabeçalho CSRF nos envios e nas remoções.

| Método | Rota | Sucesso |
| --- | --- | --- |
| POST | `/clientes/{id}/foto` | 200 com `{ "foto": "/clientes/{id}/foto" }` em `dados`. Substitui a foto existente |
| GET | `/clientes/{id}/foto` | 200 com JPG ou PNG para exibição |
| DELETE | `/clientes/{id}/foto` | 204 |
| POST | `/clientes/{id}/anexos` | 201 com metadados |
| GET | `/clientes/{id}/anexos` | 200 com lista de metadados |
| GET | `/anexos/{id}/download` | 200 com bytes e nome de download |
| DELETE | `/anexos/{id}` | 204 |

Os metadados de anexo são `id`, `clienteId`, `nome`, `tipo` (MIME), `tamanho` em bytes e `criadoEm`. Fotos aceitam JPG ou PNG até 5 MB. Anexos aceitam PDF, DOCX, JPG ou PNG até 10 MB. Os limites em bytes são 5.242.880 e 10.485.760. A extensão deve corresponder ao conteúdo. Para exibir uma foto, resolva o caminho de `foto` contra a URL base da API.

## Dashboard

`GET /dashboard` retorna 200 com os campos abaixo em `dados`.

```json
{
  "totalClientes": 3,
  "totalOportunidades": 4,
  "oportunidadesAbertas": 2,
  "oportunidadesGanhas": 1,
  "oportunidadesPerdidas": 1,
  "valorEmNegociacao": 15000.5,
  "valorGanho": 25000,
  "distribuicaoPorEstagio": {
    "NOVO": 1,
    "EM_CONTATO": 0,
    "QUALIFICADO": 0,
    "PROPOSTA": 0,
    "NEGOCIACAO": 1,
    "GANHO": 1,
    "PERDIDO": 1
  }
}
```

O painel conta os clientes compartilhados e somente as oportunidades visíveis ao perfil atual. O valor em negociação soma o estágio `NEGOCIACAO` e o valor ganho soma o estágio `GANHO`.
