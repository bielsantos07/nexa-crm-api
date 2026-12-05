# Nexa CRM

API REST para gerenciar clientes e oportunidades comerciais de agências de eventos e marketing. O back-end usa Java 25, Spring Boot, Spring Security, BCrypt e SQLite via JDBC.

## Executar localmente

Instale o JDK 25 e deixe o Java disponível no terminal. O Maven Wrapper baixa o Maven e as dependências na primeira execução. Depois disso, a aplicação usa somente o banco local e pode rodar sem serviços externos.

No PowerShell 7, configure seu administrador inicial e inicie a API.

```powershell
$env:NEXA_ADMIN_NOME = 'Administrador'
$env:NEXA_ADMIN_EMAIL = Read-Host 'E-mail do administrador inicial'
$env:NEXA_ADMIN_SENHA = Read-Host 'Senha do administrador inicial' -MaskInput
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS, exporte as mesmas variáveis no terminal e execute `sh ./mvnw spring-boot:run`. Com Maven instalado, também é possível usar `mvn spring-boot:run`.

A API fica disponível em `http://localhost:8080`. O administrador inicial precisa de um e-mail válido e uma senha com pelo menos 8 caracteres e até 72 bytes em UTF-8. A configuração é opcional para iniciar o servidor. Em um banco novo, ela é necessária para obter a primeira conta. O cadastro é idempotente por e-mail e a senha inicial de uma conta existente é preservada. Depois da primeira execução, as variáveis de administrador podem ser retiradas do ambiente.

Por padrão, a aplicação cria o diretório `data/`, o banco `data/nexa.sqlite` e, ao registrar a primeira atividade, `data/log.txt`. Use `NEXA_DADOS` para escolher outro diretório. Fotos e anexos são armazenados como conteúdo binário dentro do SQLite. Banco, arquivos enviados, logs, arquivos locais de ambiente e resultados de compilação estão ignorados pelo Git. Ao mudar o diretório de dados, use um caminho fora da árvore versionada.

## Testar e empacotar

```powershell
.\mvnw.cmd verify
java --enable-native-access=ALL-UNNAMED -jar target/nexa-crm-0.1.0-SNAPSHOT.jar
```

Use `sh ./mvnw verify` no Linux ou macOS. Os testes de integração usam um SQLite separado em `target/` e credenciais geradas em tempo de execução.

## Integração

O React pode chamar a API a partir de `http://localhost:5173`. Envie credenciais nas requisições e obtenha o token CSRF conforme o [contrato da API](docs/api.md).

O código usa a estrutura Maven em `src/main/`. Os controladores atendem HTTP, os serviços aplicam as regras e permissões, e os repositórios executam SQL parametrizado. As classes de domínio ficam em `models`.
