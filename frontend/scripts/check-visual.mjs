// Visual smoke check with synthetic fixtures. No real API or database is used.
// Set ACORDE_PLAYWRIGHT_MODULE to an existing playwright-core index.mjs file.
import assert from 'node:assert/strict'
import { createServer } from 'node:http'
import { readFile, mkdir } from 'node:fs/promises'
import { existsSync } from 'node:fs'
import { dirname, extname, resolve, sep } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { tmpdir } from 'node:os'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../..')
const output = process.env.ACORDE_VISUAL_OUTPUT ?? resolve(tmpdir(), 'acorde-visual-20261208')
const modulePath = process.argv[2] ?? process.env.ACORDE_PLAYWRIGHT_MODULE
if (!modulePath) throw Error('Configure ACORDE_PLAYWRIGHT_MODULE; see docs/testes/evidencias-refinamento-visual.md.')
const { chromium } = await import(pathToFileURL(modulePath).href)
await mkdir(output, { recursive: true })

const profile = {
  userId: 'user-test', memberId: 'member-test', name: 'Marina de Teste',
  email: 'marina@example.test', role: 'GESTOR',
  organizationId: 'org-test', organizationName: 'Organização de teste',
}
const members = [{ id: 'member-test', name: profile.name, email: profile.email, role: 'GESTOR' }]
const activities = [{
  id: 'activity-test', category: 'DESLOCAMENTO', periodStart: '2026-11-01', periodEnd: '2026-11-30',
  quantity: 200, unit: 'passageiro.km', state: 'VALIDA', justification: 'Dados sintéticos para teste visual.',
  revision: 1, emissionsKgCo2e: 16, current: true, canReprocess: true, synthetic: true,
  inputs: { mode: 'ONIBUS', region: 'BR-SP', roundTripDistanceKm: 10, commutingDays: 20, fuel: null, occupancy: null },
}]
const goals = [{ id: 'goal-test', category: 'DESLOCAMENTO', basePeriodStart: '2026-10-01', basePeriodEnd: '2026-10-31', baseValueKgCo2e: 200, targetPercent: 10, dueDate: '2026-12-31', state: 'ATIVA' }]
const actions = [{ id: 'action-test', goalId: 'goal-test', responsibleMemberId: 'member-test', title: 'Avaliar alternativas de deslocamento', description: 'Ação fictícia para revisão visual; não representa redução medida.', dueDate: '2026-12-20', state: 'PLANEJADA' }]
const dashboard = {
  from: null, to: null, activityCount: 12, pendingCount: 2, emissionsKgCo2e: 148.5, realEmissionsKgCo2e: null,
  sources: [{ category: 'ENERGIA_ELETRICA', activityCount: 5, validCount: 4, pendingCount: 1, emissionsKgCo2e: 96.5 }, { category: 'DESLOCAMENTO', activityCount: 7, validCount: 6, pendingCount: 1, emissionsKgCo2e: 52 }],
  periods: [24, 35, 41.5, 48].map((value, i) => ({ periodStart: `2026-${String(i + 8).padStart(2, '0')}-01`, periodEnd: `2026-${String(i + 8).padStart(2, '0')}-28`, activityCount: 3, validCount: 3, pendingCount: 0, emissionsKgCo2e: value })),
  coverageNote: 'Dados sintéticos para teste visual. Cobertura parcial de energia e mobilidade.',
}

function staticServer(folder) {
  const types = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json', '.svg': 'image/svg+xml', '.png': 'image/png', '.woff2': 'font/woff2', '.ttf': 'font/ttf', '.wasm': 'application/wasm' }
  return createServer(async (req, res) => {
    const pathname = decodeURIComponent(new URL(req.url, 'http://localhost').pathname)
    const file = resolve(folder, '.' + (pathname === '/' ? '/index.html' : pathname))
    if (!file.startsWith(folder + sep)) { res.writeHead(403).end(); return }
    try { res.setHeader('Content-Type', types[extname(file)] ?? 'application/octet-stream'); res.end(await readFile(file)) }
    catch { res.writeHead(404).end() }
  })
}

const servers = []
async function serve(folder) {
  const server = staticServer(folder)
  await new Promise((done) => server.listen(0, '127.0.0.1', done))
  servers.push(server)
  return `http://127.0.0.1:${server.address().port}`
}

let browser
const results = []
try {
  browser = await chromium.launch({ headless: true, executablePath: process.env.ACORDE_CHROME_PATH ?? 'C:/Program Files/Google/Chrome/Application/chrome.exe' })
  const webUrl = await serve(resolve(root, 'frontend/dist'))
  async function setup(viewport, role = 'GESTOR') {
    const context = await browser.newContext({ viewport, reducedMotion: 'reduce' })
    let authenticated = false
    let empty = false
    let fail = false
    await context.route('**/api/**', async (route) => {
      const path = new URL(route.request().url()).pathname.replace('/api', '')
      const headers = { 'access-control-allow-origin': '*', 'access-control-allow-headers': '*', 'access-control-allow-methods': '*' }
      const send = (body, status = 200) => route.fulfill({ status, headers, contentType: 'application/json', body: JSON.stringify(body) })
      if (route.request().method() === 'OPTIONS') return route.fulfill({ status: 204, headers })
      if (path.endsWith('/login')) { authenticated = true; return send({ accessToken: 'token-sintetico', expiresAt: new Date(Date.now() + 900000).toISOString(), profile: { ...profile, role } }) }
      if (path === '/auth/web/session') return authenticated ? send({ expiresAt: new Date(Date.now() + 900000).toISOString(), profile: { ...profile, role } }) : send({}, 401)
      if (path === '/dashboard') return fail ? send({ message: 'Falha simulada para teste visual.' }, 503) : send(empty ? { ...dashboard, activityCount: 0, pendingCount: 0, emissionsKgCo2e: null, sources: [], periods: [] } : dashboard)
      if (path === '/carbon/activities') return send(activities)
      if (path === '/goals') return send(goals)
      if (path === '/actions') return send(actions)
      if (path.endsWith('/members')) return send(members)
      if (path === '/factors/energy-regions') return send(['REDE-SINTETICA-TESTE'])
      if (path === '/factors/manage') return send({ factors: [], total: 0, page: 0, size: 20 })
      if (path === '/factors/catalog' || path === '/factors' || path === '/factors/energy-choices') return send([])
      throw Error(`Unexpected fixture request: ${path}`)
    })
    const page = await context.newPage()
    page.on('pageerror', (error) => results.push({ error: error.message }))
    return { context, page, setEmpty: () => { empty = true }, setFailure: () => { fail = true } }
  }
  async function capture(page, name, checkOverflow = true) {
    await page.mouse.move(0, 0)
    await page.waitForTimeout(250)
    if (checkOverflow) assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), `Horizontal overflow: ${name}`)
    await page.screenshot({ path: resolve(output, `${name}.png`), fullPage: true })
    results.push({ screen: name, horizontalOverflow: false })
    console.log(`Checked ${name}`)
  }
  async function contrast(page, textSelector, backgroundSelector) {
    const [fg, bg] = await page.evaluate(([textSelector, backgroundSelector]) => [
      getComputedStyle(document.querySelector(textSelector)).color,
      getComputedStyle(document.querySelector(backgroundSelector)).backgroundColor,
    ], [textSelector, backgroundSelector])
    const rgba = (value) => value.match(/[\d.]+/g).map(Number)
    const background = rgba(bg)
    const foreground = rgba(fg)
    const alpha = foreground[3] ?? 1
    const composed = foreground.slice(0, 3).map((value, i) => value * alpha + background[i] * (1 - alpha))
    const luminance = (color) => color.slice(0, 3).map((v) => v / 255).map((v) => v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4).reduce((sum, value, i) => sum + value * [.2126, .7152, .0722][i], 0)
    const values = [luminance(composed), luminance(background)].sort((a, b) => b - a)
    const ratio = (values[0] + .05) / (values[1] + .05)
    assert(ratio >= 4.5, `Insufficient contrast for ${textSelector}: ${ratio.toFixed(2)}`)
  }
  for (const width of (process.argv.includes('--mobile-only') ? [] : [1440, 768, 390, 320])) {
    const { context, page, setEmpty, setFailure } = await setup({ width, height: 1000 })
    await page.goto(webUrl)
    await page.getByRole('heading', { name: 'Acesse sua conta' }).waitFor()
    await page.evaluate(() => document.fonts.ready)
    await capture(page, `web-login-${width}`)
    await page.keyboard.press('Tab')
    assert(await page.evaluate(() => document.activeElement?.matches(':focus-visible')), 'Missing keyboard focus')
    await page.getByRole('button', { name: 'Ativar modo escuro' }).click()
    await capture(page, `web-login-escuro-${width}`)
    if (width > 720) await contrast(page, '.login-brand > p', '.login-visual')
    await page.getByRole('button', { name: 'Ativar modo claro' }).click()
    await page.getByLabel('E-mail', { exact: true }).fill(profile.email)
    await page.getByLabel('Senha', { exact: true }).fill('senha-sintetica-12')
    await page.getByRole('button', { name: 'Entrar', exact: true }).click()
    await page.getByText('Dados sintéticos para teste visual.', { exact: false }).waitFor()
    await capture(page, `web-dashboard-${width}`)
    for (const [label, name] of [['Histórico', 'historico'], ['Energia elétrica', 'energia'], ['Metas e ações', 'metas'], ['Equipe', 'equipe'], ['Fatores de emissão', 'fatores']]) {
      await page.getByRole('navigation').getByRole('button', { name: label, exact: true }).click()
      await page.getByRole('heading', { level: 1, name: label, exact: true }).waitFor()
      await capture(page, `web-${name}-${width}`)
    }
    await page.getByRole('navigation').getByRole('button', { name: 'Dashboard', exact: true }).click()
    await page.getByRole('button', { name: 'Ativar modo escuro' }).click()
    await capture(page, `web-dashboard-escuro-${width}`)
    await contrast(page, '.metric-card.featured h2', '.metric-card.featured')
    await contrast(page, '.nav-item[aria-current]', '.nav-item[aria-current]')
    setEmpty()
    await page.getByRole('button', { name: 'Atualizar', exact: true }).click()
    await page.getByText('A evolução aparece quando há registros calculados.').waitFor()
    await capture(page, `web-dashboard-vazio-${width}`)
    setFailure()
    await page.getByRole('button', { name: 'Atualizar', exact: true }).click()
    await page.getByRole('alert').filter({ hasText: 'Falha simulada' }).waitFor()
    await capture(page, `web-dashboard-erro-${width}`)
    await context.close()
  }

  if (existsSync(resolve(root, 'mobile/build/web/index.html'))) {
    const mobileUrl = await serve(resolve(root, 'mobile/build/web'))
    for (const width of [390, 320]) {
      const { context, page } = await setup({ width, height: 844 }, 'COLABORADOR')
      await page.goto(mobileUrl)
      await page.locator('flt-semantics-placeholder').evaluate((el) => el.click())
      await page.getByRole('textbox').first().waitFor()
      await capture(page, `mobile-login-${width}`)
      await page.getByRole('textbox').nth(0).pressSequentially(profile.email, { delay: 15 })
      await page.getByRole('textbox').nth(1).pressSequentially('senha-sintetica-12', { delay: 15 })
      await page.getByRole('button', { name: 'Entrar', exact: true }).click()
      await page.getByText('Olá, Marina!', { exact: true }).waitFor()
      await capture(page, `mobile-inicio-${width}`)
      await page.getByRole('button', { name: 'Ativar tema escuro' }).click()
      await capture(page, `mobile-inicio-escuro-${width}`)
      await page.getByText('Registrar deslocamento', { exact: true }).click()
      await page.getByText('Modalidade', { exact: false }).first().waitFor()
      await capture(page, `mobile-deslocamento-${width}`)
      await context.close()
    }
  }
  assert(!results.some((item) => item.error), JSON.stringify(results.filter((item) => item.error)))
  console.log(JSON.stringify({ output, checks: results }, null, 2))
} catch (error) {
  for (const context of browser?.contexts() ?? []) {
    for (const page of context.pages()) {
      await page.screenshot({ path: resolve(output, 'failure.png') })
      console.error((await page.locator('body').innerText()).slice(0, 1500))
    }
  }
  console.error(results.filter((item) => item.error))
  throw error
} finally {
  await browser?.close()
  for (const server of servers) await new Promise((done) => server.close(done))
}
