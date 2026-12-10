import assert from "node:assert/strict";
import { createServer } from "node:http";
import {
  copyFile,
  mkdir,
  mkdtemp,
  readFile,
  writeFile,
} from "node:fs/promises";
import { extname, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright-core";

const [webBuild, mobileBuild] = process.argv.slice(2);
if (!webBuild || !mobileBuild)
  throw Error("Informe as pastas frontend/dist e mobile/build/web.");
const output = fileURLToPath(new URL("../public/telas/", import.meta.url));
const targetsFile = new URL("../src/coordenadas.json", import.meta.url);
await mkdir(output, { recursive: true });
await mkdir("out", { recursive: true });
const staging = await mkdtemp(resolve("out", "captura-"));

const organization = {
  organizationId: "org-cena",
  organizationName: "Estúdio Horizonte",
};
const manager = {
  id: "gestor-cena",
  name: "Caio Mendes",
  email: "caio@example.test",
  role: "GESTOR",
};
const employee = {
  id: "colaboradora-cena",
  name: "Marina Costa",
  email: "marina@example.test",
  role: "COLABORADOR",
};
const energy = "ENERGIA_ELETRICA";
const mobility = "DESLOCAMENTO";
const senhaGestor = "cena-gestor-2026";
const senhaColaboradora = "cena-marina-2026";
const members = new Map();
const factor = {
  id: "f2000000-0000-0000-0000-000000000001",
  categoria: energy,
  valor: 0.1,
  fonte: "Dados de teste",
  sintetico: true,
  valido_desde: "2026-01-01",
  valido_ate: null,
  premissas: "Fator sintético para o cenário de teste.",
};
const bounds = (month) => ({
  periodStart: `2026-${month}-01`,
  periodEnd: `2026-${month}-${month === "09" || month === "11" ? "30" : "31"}`,
});
function record(category, month, quantity, result, inputs) {
  return {
    id: `${category}-${month}`,
    category,
    ...bounds(month),
    quantity,
    inputs,
    unit: category === energy ? "kWh" : "passageiro-km",
    state: "VALIDA",
    revision: 1,
    emissionsKgCo2e: result,
    current: true,
    canReprocess: true,
    synthetic: true,
    justification: "Dados de teste.",
  };
}
const records = [];
const baseRecords = [
  ...[82, 96, 77].map((value, i) =>
    record(energy, ["08", "09", "10"][i], value * 10, value, { region: "SIN" }),
  ),
  ...[19, 25, 30].map((value, i) =>
    record(mobility, ["08", "09", "10"][i], value * 20, value, {
      mode: "ONIBUS",
      region: "BR-SP",
      roundTripDistanceKm: value,
      commutingDays: 20,
    }),
  ),
];
const goals = [
  {
    id: "meta-cena",
    category: mobility,
    basePeriodStart: "2026-10-01",
    basePeriodEnd: "2026-10-31",
    baseValueKgCo2e: 30,
    targetPercent: 10,
    dueDate: "2027-03-31",
    state: "ATIVA",
  },
];
const actions = [];
const actionTitle = "Revisar rotas de ônibus";
const targets = {};

function dashboard() {
  const totals = (items) => ({
    activityCount: items.length,
    validCount: items.length,
    pendingCount: 0,
    emissionsKgCo2e: items.length
      ? items.reduce((sum, row) => sum + row.emissionsKgCo2e, 0)
      : null,
  });
  return {
    ...totals(records),
    realEmissionsKgCo2e: null,
    sources: [energy, mobility].map((category) => ({
      category,
      ...totals(records.filter((row) => row.category === category)),
    })),
    periods: ["08", "09", "10", "11"]
      .map((month) => ({
        ...bounds(month),
        ...totals(
          records.filter(
            (row) => row.periodStart === bounds(month).periodStart,
          ),
        ),
      }))
      .filter((item) => item.activityCount),
    coverageNote:
      "Dados de teste. Cobertura parcial de energia elétrica e deslocamento casa–trabalho.",
  };
}

const mime = {
  ".html": "text/html",
  ".js": "text/javascript",
  ".css": "text/css",
  ".json": "application/json",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".woff2": "font/woff2",
  ".ttf": "font/ttf",
  ".wasm": "application/wasm",
  ".bin": "application/octet-stream",
};
async function serve(folder, port = 0) {
  const base = resolve(folder);
  const server = createServer(async (req, res) => {
    const url = new URL(req.url, "http://localhost");
    const file = resolve(
      base,
      "." +
        (url.pathname === "/"
          ? "/index.html"
          : decodeURIComponent(url.pathname)),
    );
    if (!file.startsWith(base + sep)) return res.writeHead(403).end();
    try {
      res.setHeader(
        "Content-Type",
        mime[extname(file)] ?? "application/octet-stream",
      );
      res.end(await readFile(file));
    } catch {
      res.writeHead(404).end();
    }
  });
  await new Promise((done, reject) => {
    server.once("error", reject);
    server.listen(port, "127.0.0.1", done);
  });
  return { server, url: `http://127.0.0.1:${server.address().port}` };
}

async function intercept(context) {
  let person = null;
  await context.route("**/api/**", async (route) => {
    const request = route.request();
    const path = new URL(request.url()).pathname.replace(/^\/api/, "");
    const method = request.method();
    const send = (json, status = 200) => route.fulfill({ status, json });
    const session = (member) => {
      const { id, name, email, role } = member;
      return {
        profile: {
          ...organization,
          name,
          email,
          role,
          userId: id,
          memberId: id,
        },
        expiresAt: new Date(Date.now() + 900000).toISOString(),
      };
    };
    if (path === "/organizations" && method === "POST") {
      assert.equal(members.size, 0);
      assert.deepEqual(request.postDataJSON(), {
        organizationName: organization.organizationName,
        managerName: manager.name,
        email: manager.email,
        password: senhaGestor,
      });
      members.set(manager.email, manager);
      return route.fulfill({ status: 201 });
    }
    if (path.endsWith("/login")) {
      const { email, password } = request.postDataJSON();
      const member = members.get(email);
      if (
        !member ||
        password !==
          (member.role === "GESTOR" ? senhaGestor : senhaColaboradora)
      ) {
        return send({ message: "Credenciais inválidas." }, 401);
      }
      person = member;
      return send({ ...session(person), accessToken: "sessao-local-captura" });
    }
    if (path === "/auth/web/session")
      return person ? send(session(person)) : send({}, 401);
    if (!person) return send({}, 401);
    if (path === "/dashboard") {
      assert.equal(person.role, "GESTOR");
      return send(dashboard());
    }
    if (path === "/carbon/activities")
      return send(
        records
          .toReversed()
          .filter(
            (entry) => person.role === "GESTOR" || entry.category === mobility,
          ),
      );
    if (path === "/carbon/activities/energy" && method === "POST") {
      assert.equal(person.role, "GESTOR");
      const body = request.postDataJSON();
      assert.equal(Number(body.consumptionKwh), 1250);
      assert.equal(body.factorId, factor.id);
      assert.equal(body.periodStart, "2026-11-01");
      assert.equal(body.periodEnd, "2026-11-30");
      const entry = record(energy, "11", 1250, 125, { region: body.region });
      records.push(entry);
      return send(entry, 201);
    }
    if (path === "/carbon/activities/commutes" && method === "POST") {
      assert.equal(person.id, employee.id);
      const body = request.postDataJSON();
      assert.equal(body.mode, "ONIBUS");
      assert.equal(body.periodStart, "2026-11-01");
      assert.equal(body.periodEnd, "2026-11-30");
      assert.equal(
        Number(body.roundTripDistanceKm) * Number(body.commutingDays),
        450,
      );
      const entry = record(mobility, "11", 450, 22.5, body);
      records.push(entry);
      return send(entry, 201);
    }
    if (path === "/goals") return send(goals);
    if (path === "/actions" && method === "POST") {
      assert.equal(person.role, "GESTOR");
      const body = request.postDataJSON();
      assert.equal(body.title, actionTitle);
      assert.equal(body.responsibleMemberId, employee.id);
      assert.equal(body.goalId, goals[0].id);
      assert(members.has(employee.email));
      const action = { ...body, id: "acao-cena", state: "PLANEJADA" };
      actions.push(action);
      return send(action, 201);
    }
    if (path === "/actions/acao-cena/state" && method === "PATCH") {
      assert.equal(person.id, actions[0].responsibleMemberId);
      assert.equal(actions[0].state, "PLANEJADA");
      assert.equal(request.postDataJSON().state, "EM_ANDAMENTO");
      actions[0].state = "EM_ANDAMENTO";
      return send(actions[0]);
    }
    if (path === "/actions")
      return send(
        actions.filter(
          (action) =>
            person.role === "GESTOR" ||
            action.responsibleMemberId === person.id,
        ),
      );
    if (path === `/organizations/${organization.organizationId}/members`) {
      assert.equal(person.role, "GESTOR");
      if (method === "POST") {
        assert(!members.has(employee.email));
        assert.deepEqual(request.postDataJSON(), {
          name: employee.name,
          email: employee.email,
          password: senhaColaboradora,
          role: "COLABORADOR",
        });
        members.set(employee.email, employee);
        return send(employee, 201);
      }
      return send([...members.values()]);
    }
    if (path === "/factors/energy-regions") return send(["SIN"]);
    if (path === "/factors/energy-choices") return send([factor]);
    throw Error(`Rota sem fixture local: ${method} ${path}`);
  });
}

async function capture(page, frame, landmarks = {}) {
  await page.mouse.move(2, 2);
  await page.waitForTimeout(220);
  targets[frame] = {};
  for (const [name, locator] of Object.entries(landmarks)) {
    const bounds = await locator.boundingBox();
    assert(bounds, `${frame} · ${name}`);
    targets[frame][name] = Object.values(bounds).map(
      (value) => Math.round(value * 10) / 10,
    );
  }
  await page.screenshot({
    path: resolve(staging, frame + ".png"),
    animations: "disabled",
    caret: "hide",
  });
  console.log(frame, targets[frame]);
}

const web = await serve(webBuild);
const mobile = await serve(mobileBuild, 4219);
const browser = await chromium.launch({
  headless: true,
  executablePath: process.env.ACORDE_CHROME_PATH || undefined,
  channel: process.env.ACORDE_CHROME_PATH ? undefined : "chrome",
});
const mobileLabel = (page, name) =>
  page.getByText(name, { exact: true }).first();
try {
  const desktopSettings = {
    viewport: { width: 1440, height: 900 },
    deviceScaleFactor: 2,
    locale: "pt-BR",
    reducedMotion: "reduce",
  };
  const desktopContext = await browser.newContext(desktopSettings);
  await intercept(desktopContext);
  const desktop = await desktopContext.newPage();
  const nav = (name) =>
    desktop.getByRole("navigation").getByRole("button", { name, exact: true });
  const button = (name) =>
    desktop.getByRole("button", { name, exact: true }).first();
  await desktop.goto(web.url);
  await desktop.evaluate(() => document.fonts.ready);
  await button("Cadastrar empresa").click();
  const form = desktop.locator(".login-form");
  await capture(desktop, "empresa-vazia", { formulario: form });
  await desktop
    .locator("#register-company")
    .fill(organization.organizationName);
  await desktop.locator("#register-name").fill(manager.name);
  await desktop.locator("#register-email").fill(manager.email);
  await desktop.locator("#register-password").fill(senhaGestor);
  await desktop.locator("#register-confirm").fill(senhaGestor);
  await desktop.locator("#register-confirm").blur();
  await capture(desktop, "empresa", {
    formulario: form,
    salvar: button("Cadastrar empresa"),
    nome: desktop.locator("#register-company"),
  });
  await button("Cadastrar empresa").click();
  await desktop.getByText("Empresa cadastrada.", { exact: false }).waitFor();
  await capture(desktop, "empresa-criada", {
    formulario: form,
    aviso: form.locator(".notice"),
  });
  await desktop.getByLabel("Senha", { exact: true }).fill(senhaGestor);
  await button("Entrar").click();
  await nav("Equipe").click();
  await desktop.locator("[name=name]").fill(employee.name);
  await desktop.locator("[name=email]").fill(employee.email);
  await desktop.locator("#member-password").fill(senhaColaboradora);
  await desktop.locator("#member-password").blur();
  await capture(desktop, "membro", {
    formulario: desktop.locator(".data-form"),
    email: desktop.locator("[name=email]"),
    salvar: button("Cadastrar membro"),
  });
  await button("Cadastrar membro").click();
  await desktop.getByText(employee.email, { exact: true }).waitFor();
  const newMember = desktop
    .getByRole("row")
    .filter({ hasText: employee.email });
  await newMember.scrollIntoViewIfNeeded();
  await capture(desktop, "membro-criado", {
    pessoa: newMember,
    membros: desktop.locator('section[aria-labelledby="members-title"]'),
  });

  const employeeContext = await browser.newContext(desktopSettings);
  await intercept(employeeContext);
  const employeeWeb = await employeeContext.newPage();
  await employeeWeb.goto(web.url);
  await employeeWeb.evaluate(() => document.fonts.ready);
  await employeeWeb.locator("#login-email").fill(employee.email);
  await employeeWeb.locator("#login-password").fill(senhaColaboradora);
  await employeeWeb.locator("#login-password").blur();
  const webEntry = employeeWeb.getByRole("button", {
    name: "Entrar",
    exact: true,
  });
  await capture(employeeWeb, "login-web", {
    formulario: employeeWeb.locator(".login-form"),
    email: employeeWeb.locator("#login-email"),
    entrar: webEntry,
  });
  await webEntry.click();
  await employeeWeb
    .getByRole("heading", {
      name: "Registrar deslocamento",
      exact: true,
      level: 1,
    })
    .waitFor();
  assert.equal(
    await employeeWeb
      .getByRole("navigation")
      .getByRole("button", { name: "Dashboard", exact: true })
      .count(),
    0,
  );
  await capture(employeeWeb, "sessao-web");
  await employeeContext.close();

  // Elipse do filme: agosto a outubro já têm registros quando voltamos ao gestor.
  records.push(...baseRecords);
  await desktop.setViewportSize({ width: 1440, height: 1120 });
  await nav("Dashboard").click();
  await button("Atualizar").click();
  await desktop
    .locator(".metric-card.featured")
    .getByText("329", { exact: false })
    .waitFor();
  await capture(desktop, "dashboard", {
    total: desktop.locator(".metric-card.featured"),
    graficos: desktop.locator(".charts-grid"),
    curva: desktop.locator(".trend-svg"),
  });
  await desktop.setViewportSize({ width: 1440, height: 900 });
  await nav("Energia elétrica").click();
  await desktop.locator("[name=periodStart]").fill("2026-11-01");
  await desktop.locator("[name=periodEnd]").fill("2026-11-30");
  await desktop.locator("[name=periodEnd]").blur();
  await desktop.locator(".form-actions button:not([disabled])").waitFor();
  await capture(desktop, "energia-vazia", {
    consumo: desktop.locator("[name=consumption]"),
  });
  await desktop.locator("[name=consumption]").fill("1250");
  await desktop.locator("[name=consumption]").blur();
  await capture(desktop, "energia", {
    consumo: desktop.locator("[name=consumption]"),
    salvar: button("Salvar registro"),
    formulario: desktop.locator(".data-form").first(),
  });
  await button("Salvar registro").click();
  await desktop
    .getByText("Emissão estimada registrada", { exact: false })
    .waitFor();
  await capture(desktop, "energia-salva", {
    aviso: desktop.locator(".content > .notice"),
  });

  const phoneContext = await browser.newContext({
    viewport: { width: 430, height: 890 },
    deviceScaleFactor: 2,
    locale: "pt-BR",
    reducedMotion: "reduce",
  });
  await intercept(phoneContext);
  const phone = await phoneContext.newPage();
  await phone.goto(mobile.url);
  await phone.locator("flt-semantics-placeholder").evaluate((el) => el.click());
  const fields = phone.getByRole("textbox");
  const type = async (index, value) => {
    await fields.nth(index).click();
    await phone.waitForTimeout(180);
    await phone.keyboard.press("End");
    await phone.keyboard.press("Shift+Home");
    await phone.keyboard.press("Backspace");
    await phone.keyboard.type(value, { delay: 35 });
    await phone.waitForTimeout(130);
  };
  await type(0, employee.email);
  await type(1, senhaColaboradora);
  await phone.mouse.click(33, 128);
  const phoneEntry = mobileLabel(phone, "Entrar");
  await capture(phone, "login-mobile", { entrar: phoneEntry });
  await phoneEntry.click();
  await mobileLabel(phone, "Olá, Marina!").waitFor();
  await capture(phone, "inicio-mobile", {
    deslocamento: mobileLabel(phone, "Registrar deslocamento"),
    acoes: mobileLabel(phone, "Minhas ações"),
  });
  await mobileLabel(phone, "Registrar deslocamento").click();
  await type(0, "2026-11-01");
  await type(1, "2026-11-30");
  await phone.mouse.click(32, 99);
  await capture(phone, "trajeto-vazio");
  await type(2, "22,5");
  await type(3, "20");
  await type(4, "BR-SP");
  await phone.mouse.click(32, 99);
  const register = mobileLabel(phone, "Registrar");
  await register.waitFor();
  await capture(phone, "trajeto", {
    distancia: fields.nth(2),
    dias: fields.nth(3),
    enviar: register,
  });
  await register.click();
  await mobileLabel(phone, "Meus registros").waitFor();
  await capture(phone, "trajeto-salvo");

  await nav("Histórico").click();
  await desktop.getByText("450 passageiro-km", { exact: true }).waitFor();
  await desktop.getByText("125 kg CO₂e", { exact: true }).waitFor();
  assert.equal(dashboard().emissionsKgCo2e, 476.5);
  await capture(desktop, "historico", {
    tabela: desktop.locator(".table-wrap"),
    recentes: desktop.locator("tbody tr").first(),
  });
  await nav("Metas e ações").click();
  await desktop
    .getByRole("heading", { name: "Reduzir emissões de mobilidade" })
    .waitFor();
  await capture(desktop, "meta", {
    meta: desktop.locator(".goal-card"),
    acao: button("Nova ação"),
  });
  await button("Nova ação").click();
  await desktop.locator("#action-member").selectOption(employee.id);
  await desktop.getByLabel("Título").fill(actionTitle);
  await desktop
    .getByRole("dialog")
    .getByLabel("Prazo", { exact: true })
    .fill("2027-02-18");
  await desktop
    .getByLabel("Descrição")
    .fill(
      "Mapear as rotas usadas pela equipe e avaliar alternativas de trajeto.",
    );
  await desktop.getByLabel("Descrição").blur();
  await capture(desktop, "atribuir", {
    dialogo: desktop.locator("dialog"),
    criar: button("Criar ação"),
    responsavel: desktop.locator("#action-member"),
  });
  await button("Criar ação").click();
  await desktop.getByText(actionTitle, { exact: true }).waitFor();
  await capture(desktop, "atribuida", {
    linha: desktop.locator(".action-list").first(),
    aviso: desktop.locator(".content > .notice"),
  });

  // Retoma a sessão da Marina e consulta a ação que acabou de ser atribuída.
  await phone
    .getByText("Emissão estimada:", { exact: false })
    .first()
    .waitFor({ state: "hidden", timeout: 9000 });
  await phone.getByRole("button", { name: "Voltar", exact: true }).click();
  await mobileLabel(phone, "Minhas ações").click();
  const updateActions = phone.getByRole("button", {
    name: "Atualizar ações",
    exact: true,
  });
  await capture(phone, "acoes-vazias", { atualizar: updateActions });
  await updateActions.click();
  const assigned = phone.getByText(actionTitle, { exact: false }).first();
  await assigned.waitFor({ timeout: 5000 });
  await capture(phone, "acoes-mobile", { acao: assigned });
  await assigned.click();
  await mobileLabel(phone, "Iniciar ação").waitFor();
  await capture(phone, "acao-planejada", {
    iniciar: mobileLabel(phone, "Iniciar ação"),
  });
  await mobileLabel(phone, "Iniciar ação").click();
  await mobileLabel(phone, "Concluir ação").waitFor();
  await capture(phone, "acao-andamento");
  await button("Atualizar metas e ações").click();
  await desktop
    .locator(".status-em_andamento")
    .getByText("Em andamento", { exact: true })
    .waitFor();
  for (const frame of Object.keys(targets)) {
    await copyFile(
      resolve(staging, `${frame}.png`),
      resolve(output, `${frame}.png`),
    );
  }
  await writeFile(targetsFile, JSON.stringify(targets, null, 2) + "\n");
} catch (error) {
  const failures = resolve("out", "falhas-captura");
  await mkdir(failures, { recursive: true });
  for (const [index, context] of browser.contexts().entries()) {
    for (const page of context.pages()) {
      await page.screenshot({ path: resolve(failures, `falha-${index}.png`) });
      console.error((await page.locator("body").innerText()).slice(0, 1800));
    }
  }
  throw error;
} finally {
  await browser.close();
  await Promise.all(
    [web.server, mobile.server].map(
      (server) => new Promise((done) => server.close(done)),
    ),
  );
}
