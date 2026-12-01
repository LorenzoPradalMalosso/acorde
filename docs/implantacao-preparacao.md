# Preparação de implantação — Acorde 2.0

**Estado:** a equipe informou que a Web está publicada na Vercel, a API no Render e o PostgreSQL no Neon, com deploy automático a partir de `main`. As instruções locais do Compose continuam disponíveis abaixo.

## Arquitetura preparada

`docker-compose.production.yml` empacota PostgreSQL 17, API Java/Spring e frontend React/nginx. API e PostgreSQL ficam somente na rede interna. A Web também participa de uma rede de borda e publica a porta apenas no loopback do host, para ficar atrás de um proxy/ingress TLS administrado pelo ambiente escolhido. O backend não publica sua porta nem o PostgreSQL.

As migrations Flyway executam na inicialização da API. A aplicação roda como usuário sem privilégios no container. Segredos são recebidos por variáveis de ambiente e o arquivo de exemplo não contém valores secretos. Ainda é necessário decidir como o ambiente real injeta segredos, termina TLS, armazena imagens e observa os serviços.

## Preparação local, sem publicar

1. Copie `.env.production.example` para `.env.production` em host controlado e gere senha PostgreSQL e chave JWT aleatórias (mínimo 32 bytes para a chave). Não commite o arquivo preenchido.
2. Revise a configuração sem iniciá-la: `docker compose --env-file .env.production -f docker-compose.production.yml config`.
3. Faça build local: `docker compose --env-file .env.production -f docker-compose.production.yml build`.
4. Teste o stack somente em ambiente descartável e dados sintéticos. A validação de produção depende de uma decisão de ambiente e de aprovação explícita; esta documentação não executa deploy.

Não use dados de produção em ferramentas locais nem reaproveite o volume local de desenvolvimento.

Na validação local de 24/11/2026, um projeto Compose isolado aplicou migrations V1–V4, inicializou API/PostgreSQL saudáveis e serviu a Web no loopback; o proxy `/api/health` respondeu HTTP 200. O projeto de validação usou banco/volume próprio e senha/chave sintéticas. O build da Web exige contexto na raiz do repositório para incluir o token oficial `assets/branding/Acorde_Brand_Kit/tokens/acorde.css`.

O APK Android compilado sem keystore usa assinatura debug e serve apenas para demonstração local. Para distribuição, configure `ACORDE_ANDROID_KEYSTORE_PATH`, `ACORDE_ANDROID_KEYSTORE_PASSWORD`, `ACORDE_ANDROID_KEY_ALIAS` e `ACORDE_ANDROID_KEY_PASSWORD` no ambiente seguro de release. Nenhuma chave foi criada ou versionada.

## Diagnóstico de estimativas pendentes no Neon

Quando o registro é salvo como `PENDENTE`, consulte a justificativa em **Histórico → Ver revisões**. Um deploy anterior à V5 pode ter o catálogo vazio. A V5 cria as duas regras operacionais de propulsão humana e mantém fatores anteriores como `LEGADO`, sujeitos a curadoria para uso futuro. O conteúdo da instância publicada deve ser conferido no Neon.

No SQL Editor do Neon, selecione a branch e o banco configurados para a API no Render. A consulta abaixo lista a situação de cada fator.

```sql
SELECT categoria, escopo, unidade_atividade, unidade_resultado,
       regiao, modalidade, combustivel, valido_desde, valido_ate, fonte, versao, status, sintetico
FROM fatores_emissao
ORDER BY categoria, regiao, valido_desde DESC;
```

- Confira se existe fator `APROVADO` para a rede elétrica ou modalidade, combustível aplicável, unidade e período completo. Consulte a [metodologia do catálogo](metodologia-carbono.md). `RASCUNHO`, `LEGADO` e `RETIRADO` não entram em novos cálculos. As fixtures `TESTE` entram somente no modo de demonstração habilitado.
- Após a aprovação, abra **Histórico → Ver revisões** com a conta que criou o registro e clique em **Recalcular estimativa**. Se a justificativa pedir rede, modalidade, combustível ou ocupação, use **Corrigir dados**. A revisão original permanece no histórico e uma repetição do mesmo recálculo reaproveita o resultado.

## Atualização no Render, Neon e Vercel

Quando a revisão com a V5 chegar a `main`, o fluxo de deploy existente deve iniciar a API e aplicar `V5__managed_emission_factors.sql` via Flyway no banco já configurado. Mantenha o destino do Neon e as variáveis atuais, inclusive a chave JWT. A V5 adiciona colunas e índices, amplia as constraints de zero, preserva as linhas e mantém vínculos entre atividades, resultados e fatores. Aguarde a API saudável antes de usar a nova Web.

| Variável adicional no Render | Valor e uso |
|---|---|
| `ACORDE_FACTOR_OPERATOR_MEMBER_IDS` | Opcional. UUIDs de vínculos de gestores curadores, separados por vírgula. Sem valor, a curadoria fica fechada e as consultas continuam funcionando. Use `memberId` de `GET /api/auth/me`. |
| `ACORDE_ACADEMIC_DEMO_ENABLED` | Opcional, padrão `false`. Defina `true` para habilitar a demonstração. |
| `ACORDE_ACADEMIC_DEMO_ORGANIZATION_IDS` | Obrigatória quando a demonstração estiver habilitada. UUIDs separados por vírgula, somente de organizações dedicadas a testes. Use `organizationId` de `GET /api/auth/me` enquanto autenticado na organização correspondente. |

O uso ambiental com fatores já aprovados dispensa variáveis novas. Para importar ou aprovar pela primeira vez, configure somente a variável de curadoria. Para usar a demonstração, configure as duas variáveis acadêmicas no Render e reinicie pelo fluxo normal de deploy. A partida cadastra o lote `DEMO-ACADEMICA-2` de forma idempotente e preserva os fatores e revisões anteriores. O cálculo de energia aceita qualquer rede válida. Para deslocamento, basta usar uma modalidade suportada. A estimativa sintética por passageiro-km calcula com ou sem combustível e ocupação. No histórico e no dashboard ela aparece como demonstração, fora do total ambiental. A configuração `local-demo` continua reservada ao ambiente local.

No banco alvo, confira a aplicação da V5 no `flyway_schema_history` e valide login, consulta do catálogo e recálculo de um registro autorizado. O deploy cria a estrutura automaticamente. O [procedimento de importação e aprovação](metodologia-carbono.md#carga-controlada) orienta a carga real pelo backend, com o Neon já conectado.

## Backup e recuperação — procedimento a validar no ambiente

Antes de qualquer release, definir retenção, criptografia, destino fora do host e responsáveis. Exemplo de backup manual dentro do host escolhido (sem ser executado aqui):

```powershell
docker compose --env-file .env.production -f docker-compose.production.yml exec -T postgres `
  sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > acorde-backup.dump
```

Restauração deve ocorrer primeiro em uma instância isolada e ser validada por checksums/contagens e smoke tests. Para recuperar um ambiente, interromper a aplicação, preservar evidência do estado anterior, restaurar em banco isolado e só então apontar a versão aprovada; nunca apagar volume como mecanismo de rollback.

## Limitações e gates

- Provedor, região, domínio, TLS, gestão de segredos, retenção de logs e política de backup ainda precisam de aprovação.
- Não foi medida disponibilidade, latência, recuperação, segurança de imagem, acessibilidade de release nem custo do host.
- Migrações são forward-only por padrão; rollback exige migration corretiva ou restauração testada em instância isolada.
- O stack ainda requer verificação em ambiente compatível e revisão operacional antes de uso real.
