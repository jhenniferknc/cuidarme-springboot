# Cuidar.me — API

[![CI](https://github.com/jhenniferknc/cuidarme-springboot/actions/workflows/ci.yml/badge.svg)](https://github.com/jhenniferknc/cuidarme-springboot/actions/workflows/ci.yml)

Backend do Cuidar.me, sistema de gestão para consultórios de psicologia: cadastro de psicólogos, pacientes, atendimentos, prontuários e pagamentos.

## Tecnologias

- Java 17 e Spring Boot 3.4
- Spring Data JPA com PostgreSQL (Neon)
- Bean Validation
- BCrypt (`spring-security-crypto`) para as senhas
- SpringDoc (Swagger)
- JUnit 5, Mockito e JaCoCo

## Como rodar

1. Copie o arquivo de exemplo e preencha com as credenciais do banco:

   ```bash
   cd spring-boot-cuidarme
   cp .env.example .env
   ```

   O `.env` está no `.gitignore`.

2. Suba o servidor:

   ```bash
   ./mvnw spring-boot:run
   ```

3. Acesse:
   - API: `http://localhost:8082/cuidarme/api/`
   - Swagger: `http://localhost:8082/cuidarme/api/swagger-ui/index.html`

Para testar pelo celular na mesma rede Wi-Fi, use o IP do computador no lugar de `localhost` (ex.: `http://192.168.0.10:8082/cuidarme/api/`).

### Variáveis de ambiente

| Variável | Obrigatória | Para que serve |
|---|---|---|
| `DB_URL` | sim | URL JDBC do PostgreSQL |
| `DB_USERNAME` | sim | Usuário do banco |
| `DB_PASSWORD` | sim | Senha do banco |
| `PORT` | não | Porta do servidor (padrão: `8082`) |
| `MOSTRAR_SQL` | não | Mostra o SQL no console (padrão: `true`; no Docker: `false`) |
| `CORS_ORIGENS` | não | Origens web permitidas, separadas por vírgula |
| `JWT_SEGREDO` | sim, no deploy | Segredo que assina os tokens de login, com pelo menos 32 caracteres. Sem ele, o servidor usa um segredo temporário e todos precisam entrar de novo quando ele reinicia |
| `JWT_VALIDADE_HORAS` | não | Por quantas horas o token vale (padrão: `168`, 7 dias) |

Para gerar um segredo: `openssl rand -base64 48`.

## Testes

```bash
./mvnw test
```

Os testes de controller e de service usam mocks. Só o `TodoApplicationTests` conecta no banco, por isso o `.env` precisa existir.

A cada push na `main` e a cada pull request, o GitHub Actions ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) roda os testes com um PostgreSQL temporário, sem tocar no banco de verdade.

## Login e token

`POST /psicologos/login` e `POST /psicologos/cadastrar` devolvem, além dos dados do psicólogo, um `token` (JWT) e a data em que ele expira (`expiraEm`). Todas as outras rotas exigem esse token no cabeçalho:

```
Authorization: Bearer <token>
```

- Sem token, ou com um token inválido ou vencido, a resposta é **401**.
- Cada psicólogo só acessa os próprios dados: pedir os pacientes, atendimentos, pagamentos ou prontuários de outro psicólogo devolve **403**.
- As rotas `/listar` e `/prontuarios/buscar-paginado` trazem só os registros do psicólogo do token.

No Swagger, clique em **Authorize** e cole o token.

## Principais endpoints

Todos começam com `/cuidarme/api`.

| Método | Caminho | O que faz |
|---|---|---|
| POST | `/psicologos/cadastrar` | Cadastra psicólogo |
| POST | `/psicologos/login` | Login (401 se e-mail ou senha estiverem errados) |
| GET | `/psicologos/pacientes/{psicologoId}` | Pacientes do psicólogo |
| GET | `/psicologos/atendimentos/{psicologoId}` | Atendimentos do psicólogo |
| GET | `/psicologos/pagamentos/{psicologoId}` | Pagamentos dos pacientes do psicólogo |
| POST | `/psicologos/cadastrar-pacientes/{psicologoId}` | Cadastra paciente |
| PATCH | `/pacientes/atualizar/{pacienteId}` | Atualiza paciente |
| DELETE | `/pacientes/remover/{pacienteId}` | Remove paciente (e os atendimentos dele) |
| POST | `/pacientes/cadastrar-atendimentos/{pacienteId}` | Cadastra atendimento |
| PATCH | `/atendimentos/remarcar/{atendimentoId}` | Remarca (nova data e local) |
| PATCH | `/atendimentos/cancelar/{atendimentoId}` | Cancela |
| POST | `/atendimentos/cadastrar-pagamento/{atendimentoId}` | Registra o pagamento da consulta (um por consulta; 409 se já existir). `status` e `data` são opcionais: sem eles, fica PAGO com a data de agora. Não muda o status da consulta |
| PATCH | `/pagamentos/atualizar/{pagamentoId}` | Atualiza valor e método; data e status só mudam se vierem no corpo |

A lista completa com exemplos está no Swagger.

## Regras para o app offline

O app mobile grava tudo primeiro no celular e envia para o servidor quando há internet, em uma fila. Por isso a API segue estas regras:

- **O app escolhe o ID.** O cadastro de paciente e de atendimento aceita `lookupId` (UUID) no corpo. Se não vier, o servidor gera um.
- **Reenviar não duplica.** Um cadastro com um `lookupId` que já existe devolve o registro existente com **200** (um cadastro novo devolve **201**).
- **Remover e cancelar de novo não dá erro.** Remover um paciente que já não existe devolve **204**. Cancelar um atendimento já cancelado devolve **200**.
- **`atualizadoEm`** vem nas respostas de paciente e de atendimento, com a data da última alteração no servidor.
- **Os códigos de erro dizem o que o app deve fazer:**

  | Código | Significado | O app deve |
  |---|---|---|
  | 400 | Dados inválidos ou ação não permitida | parar de reenviar e avisar o usuário |
  | 401 | Login inválido, ou token ausente, inválido ou vencido | pedir login de novo |
  | 403 | O registro é de outro psicólogo | parar de reenviar e avisar o usuário |
  | 404 | Registro não encontrado | parar de reenviar e avisar o usuário |
  | 409 | Conflito (ex.: CPF já cadastrado) | parar de reenviar e avisar o usuário |
  | 500 ou sem resposta | Problema no servidor ou na rede | tentar de novo depois |

Os erros seguem o formato *Problem Details* (RFC 9457): a mensagem para o usuário está no campo `detail`, e os erros de validação ficam no campo `erros`, um por campo.

## Deploy (Render)

O projeto tem um `Dockerfile` em `spring-boot-cuidarme/`.

1. Crie uma conta em [render.com](https://render.com) e clique em **New → Web Service**.
2. Conecte este repositório do GitHub.
3. Configure:
   - **Root Directory:** `spring-boot-cuidarme`
   - **Runtime / Language:** Docker
   - **Instance type:** Free
4. Em **Environment**, adicione `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `JWT_SEGREDO`. Sem `JWT_SEGREDO`, cada vez que o servidor dorme e acorda os usuários precisam entrar de novo.
5. Clique em **Deploy**. A API fica em `https://<nome-do-servico>.onrender.com/cuidarme/api/`.

No plano gratuito, o servidor "dorme" depois de 15 minutos sem uso, e a primeira requisição depois disso demora cerca de 1 minuto. Antes de uma apresentação, abra o Swagger para acordá-lo.

Para testar a imagem localmente:

```bash
cd spring-boot-cuidarme
docker build -t cuidarme-api .
docker run --env-file .env -p 8082:8082 cuidarme-api
```
