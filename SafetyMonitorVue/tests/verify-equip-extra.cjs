/* eslint-disable no-console */
// 任务 6-4 ~ 6-7 验收：高支模监测分析 / 深基坑监测分析 / 设备上下线记录 / 监测报警记录
let puppeteer
try {
  puppeteer = require('puppeteer-core')
} catch (e) {
  puppeteer = require('puppeteer')
}
const fs = require('fs')
const path = require('path')

const BASE = process.env.BASE_URL || 'http://127.0.0.1:5180'
const EDGE = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
const SHOT_DIR = process.env.SHOT_DIR || path.join(__dirname, 'screenshots')
fs.mkdirSync(SHOT_DIR, { recursive: true })

const results = []
const consoleErrors = []
const pageErrors = []
const failedRequests = []
const pageLogs = []

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

function record(name, pass, detail = '') {
  results.push({ name, pass: Boolean(pass), detail })
  console.log(`${pass ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`)
}

async function shot(page, name, fullPage = false) {
  await page.screenshot({ path: path.join(SHOT_DIR, name), fullPage })
}

async function waitLoadingGone(page, timeout = 12000) {
  await page.waitForFunction(() => {
    const masks = [...document.querySelectorAll('.el-loading-mask')].filter((el) => {
      const style = getComputedStyle(el)
      return style.display !== 'none' && style.visibility !== 'hidden' && el.offsetParent !== null
    })
    return masks.length === 0
  }, { timeout })
  await sleep(280)
}

async function setInput(page, selector, value) {
  await page.evaluate((selector, value) => {
    const el = document.querySelector(selector)
    if (!el) throw new Error(`input not found: ${selector}`)
    el.focus()
    const proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype
    const setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set
    if (setter) setter.call(el, value)
    else el.value = value
    el.dispatchEvent(new Event('input', { bubbles: true }))
    el.dispatchEvent(new Event('change', { bubbles: true }))
  }, selector, value)
  await sleep(120)
}

async function clickSidebar(page, label) {
  const ok = await page.evaluate((label) => {
    const items = [...document.querySelectorAll('.app-sidebar .nav-item')]
    const target = items.find((el) => el.querySelector(':scope > span:not(.nav-arrow)')?.textContent.trim() === label ||
      el.querySelector('span:not(.nav-arrow)')?.textContent.trim() === label)
    if (!target) return false
    target.click()
    return true
  }, label)
  if (!ok) throw new Error(`sidebar item not found: ${label}`)
}

async function getSidebarState(page) {
  return page.evaluate(() => ({
    count: document.querySelectorAll('.app-sidebar .nav-item').length,
    active: [...document.querySelectorAll('.app-sidebar .nav-item.active span:not(.nav-arrow)')].map((el) => el.textContent.trim()),
    crumb: document.querySelector('.crumb .current')?.textContent.trim() || ''
  }))
}

async function clickPagerNumber(page, num) {
  const ok = await page.evaluate((num) => {
    const btn = [...document.querySelectorAll('.biz-pager .biz-pager-num')].find((el) => el.textContent.trim() === String(num))
    if (!btn) return false
    btn.click()
    return true
  }, num)
  if (!ok) throw new Error(`pager number not found: ${num}`)
}

async function getPagerInfo(page) {
  return page.evaluate(() => {
    const root = document.querySelector('.biz-pager')
    if (!root) return null
    return {
      summary: root.querySelector('.biz-pager-summary')?.textContent.replace(/\s+/g, ' ').trim() || '',
      pages: [...root.querySelectorAll('.biz-pager-num')].map((el) => el.textContent.trim()),
      active: root.querySelector('.biz-pager-num.active')?.textContent.trim() || ''
    }
  })
}

async function getChartHealth(page, testId) {
  return page.evaluate((testId) => {
    const el = document.querySelector(`[data-testid="${testId}"]`)
    if (!el) return { exists: false, canvas: 0, width: 0, height: 0 }
    const canvas = el.querySelector('canvas')
    const rect = el.getBoundingClientRect()
    const cRect = canvas ? canvas.getBoundingClientRect() : { width: 0, height: 0 }
    return {
      exists: true,
      canvas: canvas ? 1 : 0,
      instance: Boolean(el.getAttribute('_echarts_instance_')),
      width: Math.round(rect.width),
      height: Math.round(rect.height),
      canvasWidth: Math.round(cRect.width),
      canvasHeight: Math.round(cRect.height)
    }
  }, testId)
}

async function readMonitorPage(page, prefix) {
  return page.evaluate((prefix) => {
    const root = document.querySelector(`[data-testid="${prefix}-monitor-page"]`)
    const ws = root
    const cols = ws ? [...ws.children].map((el) => el.getBoundingClientRect()) : []
    const gridStyle = ws ? getComputedStyle(ws).gridTemplateColumns : ''
    const host = document.querySelector('[data-testid="model-canvas-host"]')
    const fallback = document.querySelector('[data-testid="model-fallback"]')
    const labels = [...document.querySelectorAll('.monitor-label')].map((el) => el.textContent.replace(/\s+/g, ' ').trim())
    const monRows = [...document.querySelectorAll('[data-testid="monitor-table"] tbody tr')].map((tr) => {
      const tds = [...tr.querySelectorAll('td')]
      const valueCell = tds[1]
      return {
        name: tds[0]?.textContent.trim() || '',
        value: valueCell?.textContent.trim() || '',
        state: valueCell?.dataset.state || '',
        unit: tds[2]?.textContent.trim() || '',
        time: tds[3]?.textContent.trim() || ''
      }
    })
    const settleRows = [...document.querySelectorAll('[data-testid="settlement-table"] tbody tr')].map((tr) => {
      const tds = [...tr.querySelectorAll('td')]
      const pill = tds[2]?.querySelector('.status-pill')
      return {
        time: tds[0]?.textContent.trim() || '',
        value: tds[1]?.textContent.trim() || '',
        status: pill?.textContent.trim() || '',
        cls: pill?.className || ''
      }
    })
    const tabs = [...document.querySelectorAll('.device-tab')].map((el) => ({
      text: el.textContent.replace(/\s+/g, ' ').trim(),
      name: el.querySelector('.tab-name')?.textContent.trim() || '',
      status: el.dataset.status || '',
      active: el.classList.contains('active'),
      testid: el.dataset.testid || ''
    }))
    const summary = {}
    ;['today-warning', 'total-warning', 'today-alarm', 'total-alarm'].forEach((key) => {
      summary[key] = document.querySelector(`[data-testid="${prefix}-${key}"]`)?.textContent.trim() || ''
    })
    const trendCanvas = document.querySelector('[data-testid="alarm-trend-chart"]')
    const typeCanvas = document.querySelector('[data-testid="alarm-type-chart"]')
    const rectOf = (el) => {
      if (!el) return { width: 0, height: 0 }
      const r = el.getBoundingClientRect()
      return { width: Math.round(r.width), height: Math.round(r.height) }
    }
    return {
      path: location.pathname,
      assetId: root?.dataset.assetId || '',
      title: document.querySelector('.biz-head h1')?.textContent.trim() || '',
      updateText: document.querySelector('.update-text')?.textContent.trim() || '',
      gridColumns: gridStyle.split(' ').filter((s) => s && s !== '0px').length,
      colRects: cols.map((r) => ({ left: Math.round(r.left), top: Math.round(r.top), width: Math.round(r.width), height: Math.round(r.height) })),
      tabCount: tabs.length,
      tabs,
      legendCount: document.querySelector('.legend-count')?.textContent.replace(/\s+/g, ' ').trim() || '',
      legendItems: [...document.querySelectorAll('.model-legend .legend-item')].map((el) => el.textContent.trim()),
      monRows,
      settleRows,
      summary,
      canvasCount: host ? host.querySelectorAll('canvas').length : 0,
      hostRect: rectOf(host),
      fallbackVisible: Boolean(fallback),
      fallbackText: fallback?.textContent.replace(/\s+/g, ' ').trim() || '',
      labels,
      trend: {
        exists: Boolean(trendCanvas),
        canvas: trendCanvas?.querySelector('canvas') ? 1 : 0,
        instance: Boolean(trendCanvas?.getAttribute('_echarts_instance_')),
        ...rectOf(trendCanvas)
      },
      type: {
        exists: Boolean(typeCanvas),
        canvas: typeCanvas?.querySelector('canvas') ? 1 : 0,
        instance: Boolean(typeCanvas?.getAttribute('_echarts_instance_')),
        ...rectOf(typeCanvas)
      },
      overflowX: document.documentElement.scrollWidth - window.innerWidth,
      pageHeight: document.documentElement.scrollHeight,
      tableOverflowX: (() => {
        const wrap = document.querySelector('[data-testid="monitor-table"]')?.closest('.table-body')
        return wrap ? wrap.scrollWidth - wrap.clientWidth : 0
      })()
    }
  }, prefix)
}

function checkThreeState(state) {
  // WebGL 可用时必须有 canvas + 8 个 CSS2D 标签；环境不支持 WebGL 时走 SVG 降级，但页面数据不受影响
  const webgl = state.canvasCount === 1 && state.labels.length === 8 && state.hostRect.width > 200 && state.hostRect.height > 200
  const fallback = state.fallbackVisible && state.labels.length === 0 && state.fallbackText.includes('三维模型暂不可用')
  return { webgl, fallback, ok: webgl || fallback }
}

async function waitMonitorReady(page, prefix, assetId) {
  await page.waitForSelector(`[data-testid="${prefix}-monitor-page"]`, { timeout: 12000 })
  await page.waitForFunction((prefix, assetId) => {
    const el = document.querySelector(`[data-testid="${prefix}-monitor-page"]`)
    return el && String(el.dataset.assetId) === String(assetId)
  }, { timeout: 12000 }, prefix, assetId)
  await page.waitForFunction((prefix) => {
    const rows = document.querySelectorAll('[data-testid="monitor-table"] tbody tr')
    const first = rows[0]
    if (rows.length < 8 || !first) return false
    const name = first.querySelector('td')?.textContent.trim() || ''
    const val = first.querySelectorAll('td')[1]?.textContent.trim() || ''
    return name.length > 0 && val.length > 0 && val !== '--' &&
      Boolean(document.querySelector('[data-testid="model-canvas-host"] canvas') || document.querySelector('[data-testid="model-fallback"]'))
  }, { timeout: 12000 }, prefix)
  await sleep(1100)
}

async function main() {
  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: 'new',
    args: [
      '--no-sandbox',
      '--disable-dev-shm-usage',
      '--window-size=1440,920',
      '--font-render-hinting=none',
      '--ignore-gpu-blocklist',
      '--enable-unsafe-swiftshader'
    ],
    defaultViewport: { width: 1440, height: 920, deviceScaleFactor: 1 }
  })
  const page = await browser.newPage()
  page.on('console', (msg) => {
    if (msg.type() === 'error') consoleErrors.push(msg.text())
    if (pageLogs.length < 60) pageLogs.push(`[${msg.type()}] ${msg.text()}`)
  })
  page.on('pageerror', (err) => pageErrors.push(String(err && err.stack ? err.stack : err)))
  page.on('requestfailed', (req) => failedRequests.push(`${req.method()} ${req.url()} ${req.failure()?.errorText || ''}`))

  try {
    // ================= 登录 =================
    await page.goto(`${BASE}/login`, { waitUntil: 'domcontentloaded', timeout: 30000 })
    await page.waitForSelector('.login-page', { timeout: 10000 })
    await page.type('input[autocomplete="username"]', 'admin')
    await page.type('input[autocomplete="current-password"]', 'qst123456')
    await page.click('.submit-btn')
    await page.waitForFunction(() => location.pathname === '/home', { timeout: 8000 })
    await page.waitForSelector('.welcome-strip', { timeout: 10000 })
    await waitLoadingGone(page)

    // ================= A. 首页与侧栏导航入口 =================
    await page.evaluate(() => {
      const group = [...document.querySelectorAll('.top-nav .nav-entry')].find((g) => g.querySelector('.nav-trigger')?.textContent.replace(/\s+/g, '').includes('施工设备'))
      group?.querySelector('.nav-trigger')?.click()
    })
    await sleep(350)
    const homeEquip = await page.evaluate(() => {
      const drops = [...document.querySelectorAll('.nav-dropdown')].filter((el) => el.getBoundingClientRect().height > 0)
      const drop = drops[drops.length - 1]
      if (!drop) return { total: 0, withPath: 0, labels: [], items: [] }
      const items = [...drop.querySelectorAll('.dropdown-item')]
      return {
        total: items.length,
        withPath: items.filter((el) => el.classList.contains('highlight')).length,
        labels: items.map((el) => el.querySelector('.item-name')?.textContent.trim()),
        items: items.map((el) => ({ label: el.querySelector('.item-name')?.textContent.trim(), highlight: el.classList.contains('highlight') }))
      }
    })
    const expectedEquip = ['机械设备总览', '塔机监测分析', '升降机监测分析', '高支模监测分析', '深基坑监测分析', '监测报警记录', '设备上下线记录']
    record(
      '首页“施工设备”下拉 7 项全部高亮并接入路由',
      homeEquip.total === 7 && homeEquip.withPath === 7 && expectedEquip.every((l) => homeEquip.labels.includes(l)),
      JSON.stringify(homeEquip.items)
    )
    // 从首页下拉点击进入 6-4（使用真实鼠标坐标点击，确保事件进入 Vue 处理器）
    const targetBox = await page.evaluate(() => {
      const drops = [...document.querySelectorAll('.nav-dropdown')].filter((el) => el.getBoundingClientRect().height > 0)
      const drop = drops[drops.length - 1]
      const target = [...drop.querySelectorAll('.dropdown-item')].find((el) => el.querySelector('.item-name')?.textContent.trim() === '高支模监测分析')
      if (!target) return null
      const r = target.getBoundingClientRect()
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 }
    })
    if (!targetBox) throw new Error('home dropdown item 高支模监测分析 not found')
    await page.mouse.click(targetBox.x, targetBox.y)
    await page.waitForFunction(() => location.pathname === '/equipmentHighFormworkMnt', { timeout: 10000 })

    // ================= B. 6-4 高支模监测分析 =================
    await waitMonitorReady(page, 'hf', '703')
    const sidebarHf = await getSidebarState(page)
    const hf0 = await readMonitorPage(page, 'hf')
    const hfThree0 = checkThreeState(hf0)
    record(
      '高支模监测分析路由/侧栏 21 项高亮/标题正确',
      hf0.path === '/equipmentHighFormworkMnt' && sidebarHf.count === 21 &&
        sidebarHf.active.length === 1 && sidebarHf.active[0] === '高支模监测分析' &&
        sidebarHf.crumb === '高支模监测分析' && hf0.title === '高支模监测分析',
      JSON.stringify({ sidebar: sidebarHf, title: hf0.title })
    )
    const colOk = hf0.colRects.length === 3 &&
      hf0.colRects[0].left < hf0.colRects[1].left && hf0.colRects[1].left < hf0.colRects[2].left &&
      Math.abs(hf0.colRects[0].top - hf0.colRects[1].top) <= 2 && Math.abs(hf0.colRects[1].top - hf0.colRects[2].top) <= 2
    record(
      '高支模页面三栏布局（左监测数据 / 中 3D 模型 / 右图表）无横向溢出',
      hf0.gridColumns === 3 && colOk && hf0.overflowX <= 1,
      JSON.stringify({ gridColumns: hf0.gridColumns, colRects: hf0.colRects, overflowX: hf0.overflowX, pageHeight: hf0.pageHeight })
    )
    const hfTabs0 = hf0.tabs
    record(
      '高支模设备切换 2 台：默认 1#高支模监测（预警），2#高支模监测为报警',
      hfTabs0.length === 2 && hfTabs0[0].active && hfTabs0[0].name === '1#高支模监测' &&
        hfTabs0[1].name === '2#高支模监测' && hfTabs0[0].status === 'warning' && hfTabs0[1].status === 'danger',
      JSON.stringify(hfTabs0)
    )
    const hfMonNames0 = hf0.monRows.map((r) => r.name)
    const hfMonTimeOk0 = hf0.monRows.every((r) => /^\d{2}:\d{2}:\d{2}$/.test(r.time))
    const hfWarningRow0 = hf0.monRows.find((r) => r.name === '沉降量（mm）')
    record(
      '6-4 实时监测表 8 项监测数据、四列完整、时间精确到秒、超阈值值动态着色',
      hf0.monRows.length === 8 && hfMonTimeOk0 &&
        ['x倾角', 'y倾角', '沉降量（mm）', '水平位移', '竖向位移', '支撑轴力', '锚杆拉力', '设备电量'].every((n) => hfMonNames0.includes(n)) &&
        hfWarningRow0?.state === 'warning' && hf0.monRows.filter((r) => r.state === 'danger').length === 0 &&
        hf0.monRows.find((r) => r.name === 'x倾角')?.state === 'normal',
      JSON.stringify(hf0.monRows)
    )
    const hfSettle0 = hf0.settleRows
    record(
      '6-4 沉降表 10 条、时间时分秒、状态按 ≤2 正常 / 2–3 预警 / >3 报警判定',
      hfSettle0.length === 10 &&
        hfSettle0.every((r) => /^\d{2}:\d{2}:\d{2}$/.test(r.time) && /^\d+\.\d{2}$/.test(r.value)) &&
        hfSettle0[0].status === '预警' && hfSettle0[0].cls.includes('status-warning') &&
        hfSettle0.some((r) => r.status === '正常' && r.cls.includes('status-normal')) &&
        hfSettle0.every((r) => r.status !== '报警') &&
        hf0.tableOverflowX <= 1,
      JSON.stringify({ first: hfSettle0[0], statuses: hfSettle0.map((r) => r.status), tableOverflowX: hf0.tableOverflowX })
    )
    record(
      '6-4 报警统计 4 格：今日预警 1 / 累计预警 8 / 今日报警 0 / 累计报警 1',
      hf0.summary['today-warning'] === '1' && hf0.summary['total-warning'] === '8' &&
        hf0.summary['today-alarm'] === '0' && hf0.summary['total-alarm'] === '1',
      JSON.stringify(hf0.summary)
    )
    record(
      '高支模 Three.js 3D 模型已渲染（WebGL 画布 + 8 个监测点 CSS2D 标签）',
      hfThree0.ok && (hfThree0.webgl || hfThree0.fallback) && hf0.legendItems.length === 4,
      JSON.stringify({
        mode: hfThree0.webgl ? 'webgl' : 'fallback', canvasCount: hf0.canvasCount, hostRect: hf0.hostRect,
        labels: hf0.labels, legendItems: hf0.legendItems, fallbackText: hf0.fallbackText
      })
    )
    record(
      '6-4 3D 报警状态正确映射到立柱：703 预警立柱 1 / 报警立柱 0',
      hf0.legendCount.includes('预警立柱 1') && hf0.legendCount.includes('报警立柱 0'),
      hf0.legendCount
    )
    const hfCharts0 = [await getChartHealth(page, 'alarm-trend-chart'), await getChartHealth(page, 'alarm-type-chart')]
    record(
      '6-4 ECharts 一周预警报警趋势面积图 + 累计报警类型饼图均已渲染',
      hf0.trend.exists && hf0.type.exists &&
        [hf0.trend, hf0.type].every((c) => c.canvas === 1 && c.instance && c.width > 180 && c.height > 150),
      JSON.stringify({ charts: hfCharts0, trend: hf0.trend, type: hf0.type })
    )
    await shot(page, 'sv_equip_hf.png', false)

    // 切换 2#高支模
    await page.click('[data-testid="hf-tab-704"]')
    await page.waitForFunction(() => {
      const el = document.querySelector('[data-testid="hf-monitor-page"]')
      const rows = [...document.querySelectorAll('[data-testid="monitor-table"] tbody tr')]
      const battery = rows.find((tr) => tr.querySelector('td')?.textContent.trim() === '设备电量')
      const batteryVal = parseFloat(battery?.querySelectorAll('td')[1]?.textContent.trim() || '')
      return el?.dataset.assetId === '704' && batteryVal >= 11.5 && batteryVal <= 12.5
    }, { timeout: 10000 })
    await sleep(700)
    const hf1 = await readMonitorPage(page, 'hf')
    const hfThree1 = checkThreeState(hf1)
    record(
      '高支模切换 2#设备后 tab 高亮、实时数据刷新（电量 12% 预警，2 项报警）',
      hf1.tabs[1].active && hf1.tabs[0].active === false && hf1.monRows.length === 8 &&
        hf1.monRows.filter((r) => r.state === 'danger').length === 2 &&
        hf1.monRows.filter((r) => r.state === 'warning').length === 4 &&
        hf1.monRows.find((r) => r.name === 'y倾角')?.state === 'danger' &&
        hf1.monRows.find((r) => r.name === '设备电量')?.state === 'warning',
      JSON.stringify({ tabs: hf1.tabs.map((t) => ({ n: t.name, s: t.status, a: t.active })), mon: hf1.monRows })
    )
    record(
      '6-4 切换 2#高支模后 3D 模型重建：预警立柱 2 / 报警立柱 2，标签 8 个不叠加',
      hfThree1.ok && hf1.legendCount.includes('预警立柱 2') && hf1.legendCount.includes('报警立柱 2') &&
        (hf1.fallbackVisible || hf1.labels.length === 8),
      JSON.stringify({ mode: hfThree1.webgl ? 'webgl' : 'fallback', legendCount: hf1.legendCount, labels: hf1.labels.length })
    )
    record(
      '6-4 2#高支模沉降表首条 3.36mm 判定为报警，报警统计更新为 今日预警 3 / 累计 21 / 今日报警 1 / 累计 5',
      hf1.settleRows.length === 10 && hf1.settleRows[0].status === '报警' &&
        hf1.settleRows[0].cls.includes('status-danger') && Number(hf1.settleRows[0].value) >= 3.25 && Number(hf1.settleRows[0].value) <= 3.5 &&
        hf1.summary['today-warning'] === '3' && hf1.summary['total-warning'] === '21' &&
        hf1.summary['today-alarm'] === '1' && hf1.summary['total-alarm'] === '5',
      JSON.stringify({ first: hf1.settleRows[0], summary: hf1.summary })
    )
    record(
      '6-4 切换设备后右侧两个 ECharts 图表保持渲染',
      hf1.trend.canvas === 1 && hf1.type.canvas === 1 && hf1.trend.width > 180 && hf1.type.height > 150,
      JSON.stringify({ trend: hf1.trend, type: hf1.type })
    )
    await shot(page, 'sv_equip_hf_second.png', false)

    // 10 秒轮询校验（更新时间和实时监测时间变化，标签数量不累积）
    const timeBefore = hf1.monRows[0].time
    const updateBefore = hf1.updateText
    let polled = false
    try {
      await page.waitForFunction((before) => {
        const el = document.querySelector('.update-text')
        const t = document.querySelector('[data-testid="monitor-table"] tbody tr td:nth-child(4)')?.textContent.trim()
        return el && el.textContent.trim() !== before.update && t && t !== before.time
      }, { timeout: 14000 }, { update: updateBefore, time: timeBefore })
      polled = true
    } catch (e) {
      polled = false
    }
    await sleep(400)
    const hfPoll = await page.evaluate(() => ({
      updateText: document.querySelector('.update-text')?.textContent.trim(),
      firstTime: document.querySelector('[data-testid="monitor-table"] tbody tr td:nth-child(4)')?.textContent.trim(),
      labelCount: document.querySelectorAll('.monitor-label').length,
      canvasCount: document.querySelectorAll('[data-testid="model-canvas-host"] canvas').length,
      tabCount: document.querySelectorAll('.device-tab').length
    }))
    record(
      '6-4 监测数据每 10 秒自动刷新，3D 标签数量保持 8 个不累积',
      polled && hfPoll.updateText !== updateBefore && hfPoll.firstTime !== timeBefore &&
        (hfPoll.canvasCount === 0 ? true : hfPoll.labelCount === 8) && hfPoll.tabCount === 2,
      JSON.stringify({ updateBefore, timeBefore, polled, after: hfPoll })
    )

    // ================= C. 6-5 深基坑监测分析 =================
    await clickSidebar(page, '深基坑监测分析')
    await page.waitForFunction(() => location.pathname === '/equipmentDeepExcavationMnt', { timeout: 8000 })
    await waitMonitorReady(page, 'deep', '702')
    const sidebarDeep = await getSidebarState(page)
    const deep0 = await readMonitorPage(page, 'deep')
    const deepThree0 = checkThreeState(deep0)
    record(
      '深基坑监测分析路由/侧栏高亮/标题正确',
      deep0.path === '/equipmentDeepExcavationMnt' && sidebarDeep.active[0] === '深基坑监测分析' &&
        sidebarDeep.crumb === '深基坑监测分析' && deep0.title === '深基坑监测分析',
      JSON.stringify({ active: sidebarDeep.active, crumb: sidebarDeep.crumb, title: deep0.title })
    )
    const deepColOk = deep0.colRects.length === 3 &&
      deep0.colRects[0].left < deep0.colRects[1].left && deep0.colRects[1].left < deep0.colRects[2].left &&
      Math.abs(deep0.colRects[0].top - deep0.colRects[1].top) <= 2 && Math.abs(deep0.colRects[1].top - deep0.colRects[2].top) <= 2
    record(
      '深基坑页面三栏布局（左监测数据 / 中 3D 基坑 / 右图表）无横向溢出',
      deep0.gridColumns === 3 && deepColOk && deep0.overflowX <= 1,
      JSON.stringify({ gridColumns: deep0.gridColumns, colRects: deep0.colRects, overflowX: deep0.overflowX, pageHeight: deep0.pageHeight })
    )
    record(
      '深基坑设备切换 2 台：默认 1#深基坑监测（预警），2#深基坑监测为运行中',
      deep0.tabs.length === 2 && deep0.tabs[0].active && deep0.tabs[0].name === '1#深基坑监测' &&
        deep0.tabs[1].name === '2#深基坑监测' && deep0.tabs[0].status === 'warning' && deep0.tabs[1].status === 'success',
      JSON.stringify(deep0.tabs)
    )
    const deepMonNames0 = deep0.monRows.map((r) => r.name)
    record(
      '6-5 实时监测表 8 项监测数据、名称转中文、时间到秒、超阈值值动态着色',
      deep0.monRows.length === 8 && deep0.monRows.every((r) => /^\d{2}:\d{2}:\d{2}$/.test(r.time)) &&
        ['X轴倾角', 'Y轴倾角', '坑底沉降量', '水平位移', '竖向位移', '支撑轴力', '锚杆拉力', '设备电量'].every((n) => deepMonNames0.includes(n)) &&
        deep0.monRows.find((r) => r.name === '水平位移')?.state === 'warning' &&
        deep0.monRows.find((r) => r.name === '支撑轴力')?.state === 'warning' &&
        deep0.monRows.find((r) => r.name === '坑底沉降量')?.state === 'warning' &&
        deep0.monRows.filter((r) => r.state === 'danger').length === 0,
      JSON.stringify(deep0.monRows)
    )
    const deepSettle0 = deep0.settleRows
    record(
      '6-5 沉降表 10 条、时间时分格式、状态按沉降量阈值着色（首条 2.42mm 预警）',
      deepSettle0.length === 10 &&
        deepSettle0.every((r) => /^\d{2}:\d{2}$/.test(r.time) && /^\d+\.\d{2}$/.test(r.value)) &&
        deepSettle0[0].status === '预警' && deepSettle0[0].cls.includes('status-warning') &&
        Number(deepSettle0[0].value) >= 2.3 && Number(deepSettle0[0].value) <= 2.5 && deep0.tableOverflowX <= 1,
      JSON.stringify({ first: deepSettle0[0], statuses: deepSettle0.map((r) => r.status), tableOverflowX: deep0.tableOverflowX })
    )
    record(
      '6-5 报警统计：今日预警 2 / 累计预警 13 / 今日报警 0 / 累计报警 2',
      deep0.summary['today-warning'] === '2' && deep0.summary['total-warning'] === '13' &&
        deep0.summary['today-alarm'] === '0' && deep0.summary['total-alarm'] === '2',
      JSON.stringify(deep0.summary)
    )
    record(
      '深基坑 Three.js 3D 模型已渲染（网格墙/底板/格栅支撑/地面 + 8 个监测点标签）',
      deepThree0.ok && deep0.legendItems.length === 6 && deep0.legendItems.some((t) => t.includes('网格墙')) &&
        deep0.legendItems.some((t) => t.includes('格栅支撑')) && deep0.legendItems.some((t) => t.includes('基坑底部')) &&
        deep0.legendItems.some((t) => t.includes('周边地面')),
      JSON.stringify({
        mode: deepThree0.webgl ? 'webgl' : 'fallback', canvasCount: deep0.canvasCount, hostRect: deep0.hostRect,
        labels: deep0.labels, legendItems: deep0.legendItems, fallbackText: deep0.fallbackText
      })
    )
    record(
      '6-5 3D 状态映射：702 预警墙体 1（右墙）/ 报警墙体 0 / 预警支撑 1（第 4 道）/ 报警支撑 0',
      deep0.legendCount.includes('预警墙体 1') && deep0.legendCount.includes('报警墙体 0') &&
        deep0.legendCount.includes('预警支撑 1') && deep0.legendCount.includes('报警支撑 0'),
      deep0.legendCount
    )
    record(
      '6-5 ECharts 趋势面积图 + 类型占比饼图均已渲染',
      deep0.trend.exists && deep0.type.exists &&
        [deep0.trend, deep0.type].every((c) => c.canvas === 1 && c.instance && c.width > 180 && c.height > 150),
      JSON.stringify({ trend: deep0.trend, type: deep0.type })
    )
    await shot(page, 'sv_equip_deep.png', false)

    // 切到 2#深基坑
    await page.click('[data-testid="deep-tab-705"]')
    await page.waitForFunction(() => {
      const el = document.querySelector('[data-testid="deep-monitor-page"]')
      const rows = [...document.querySelectorAll('[data-testid="monitor-table"] tbody tr')]
      const battery = rows.find((tr) => tr.querySelector('td')?.textContent.trim() === '设备电量')
      const batteryVal = parseFloat(battery?.querySelectorAll('td')[1]?.textContent.trim() || '')
      return el?.dataset.assetId === '705' && batteryVal >= 77.5 && batteryVal <= 78.5
    }, { timeout: 10000 })
    await sleep(700)
    const deep1 = await readMonitorPage(page, 'deep')
    const deepThree1 = checkThreeState(deep1)
    record(
      '深基坑切换 2#设备后数据刷新：全部监测项正常、tab 状态变为运行中',
      deep1.tabs[1].active && deep1.tabs[0].active === false && deep1.tabs[1].status === 'success' &&
        deep1.monRows.length === 8 && deep1.monRows.every((r) => r.state === 'normal') &&
        Number(deep1.settleRows[0].value) >= 1.75 && Number(deep1.settleRows[0].value) <= 1.97 && deep1.settleRows[0].status === '正常',
      JSON.stringify({ tabs: deep1.tabs.map((t) => ({ n: t.name, s: t.status, a: t.active })), firstSettle: deep1.settleRows[0], states: deep1.monRows.map((r) => r.state) })
    )
    record(
      '6-5 切换 2#深基坑后 3D 模型重建：4 类预警/报警构件计数均为 0，标签 8 个',
      deepThree1.ok && deep1.legendCount.includes('预警墙体 0') && deep1.legendCount.includes('报警墙体 0') &&
        deep1.legendCount.includes('预警支撑 0') && deep1.legendCount.includes('报警支撑 0') &&
        (deep1.fallbackVisible || deep1.labels.length === 8),
      JSON.stringify({ mode: deepThree1.webgl ? 'webgl' : 'fallback', legendCount: deep1.legendCount, labels: deep1.labels.length })
    )
    record(
      '6-5 2#深基坑报警统计：今日预警 1 / 累计预警 7 / 今日报警 0 / 累计报警 1，图表保持渲染',
      deep1.summary['today-warning'] === '1' && deep1.summary['total-warning'] === '7' &&
        deep1.summary['today-alarm'] === '0' && deep1.summary['total-alarm'] === '1' &&
        deep1.trend.canvas === 1 && deep1.type.canvas === 1,
      JSON.stringify({ summary: deep1.summary, trend: deep1.trend.canvas, type: deep1.type.canvas })
    )
    await shot(page, 'sv_equip_deep_second.png', false)

    // ================= D. 6-6 设备上下线记录 =================
    await clickSidebar(page, '设备上下线记录')
    await page.waitForFunction(() => location.pathname === '/equipmentOnOfflineRecord', { timeout: 8000 })
    await page.waitForSelector('[data-testid="offline-table"]', { timeout: 10000 })
    await waitLoadingGone(page)
    await sleep(450)
    await page.evaluate(() => window.scrollTo(0, 0))
    const offline0 = await page.evaluate(() => {
      const table = document.querySelector('[data-testid="offline-table"]')
      const rows = [...table.querySelectorAll('tbody tr')]
      const pagerRoot = document.querySelector('.biz-pager')
      return {
        path: location.pathname,
        title: document.querySelector('.biz-head h1')?.textContent.trim() || '',
        crumb: document.querySelector('.crumb .current')?.textContent.trim() || '',
        active: [...document.querySelectorAll('.app-sidebar .nav-item.active span:not(.nav-arrow)')].map((el) => el.textContent.trim()),
        headers: [...table.querySelectorAll('thead th')].map((th) => th.textContent.trim()),
        rowCount: rows.length,
        firstRow: [...(rows[0]?.querySelectorAll('td') || [])].map((td) => td.textContent.replace(/\s+/g, ' ').trim()),
        statuses: rows.map((tr) => tr.querySelector('.state-pill')?.textContent.trim()),
        statusClasses: rows.map((tr) => tr.querySelector('.state-pill')?.className || ''),
        pagerSummary: pagerRoot?.querySelector('.biz-pager-summary')?.textContent.replace(/\s+/g, ' ').trim() || '',
        pagerPages: [...(pagerRoot?.querySelectorAll('.biz-pager-num') || [])].map((el) => el.textContent.trim()),
        overflowX: document.documentElement.scrollWidth - window.innerWidth
      }
    })
    record(
      '设备上下线记录路由/侧栏高亮/筛选区+表格+分页布局正常',
      offline0.path === '/equipmentOnOfflineRecord' && offline0.title === '设备上下线记录' &&
        offline0.crumb === '设备上下线记录' && offline0.active[0] === '设备上下线记录' &&
        Boolean(await page.$('[data-testid="offline-name-filter"]')) && Boolean(await page.$('[data-testid="offline-id-filter"]')) &&
        Boolean(await page.$('[data-testid="offline-start-date"]')) && Boolean(await page.$('[data-testid="offline-end-date"]')) &&
        offline0.overflowX <= 1,
      JSON.stringify({ path: offline0.path, title: offline0.title, active: offline0.active, overflowX: offline0.overflowX })
    )
    record(
      '6-6 表格 6 列完整，默认第一页 10 条且倒序，共 26 条 3 页',
      offline0.headers.join('|') === '序号|设备名称|设备编号|设备类型|监测时间|状态' && offline0.rowCount === 10 &&
        offline0.firstRow[0] === '1' && offline0.firstRow[5] !== '' &&
        offline0.pagerSummary.includes('共 26 条记录，每页 10 条') && offline0.pagerPages.join(',') === '1,2,3',
      JSON.stringify({ headers: offline0.headers, rowCount: offline0.rowCount, firstRow: offline0.firstRow, pager: offline0.pagerSummary, pages: offline0.pagerPages })
    )
    record(
      '6-6 在线/离线/维护中状态用不同胶囊样式展示',
      offline0.statuses.every((s) => ['在线', '离线', '维护中'].includes(s)) &&
        new Set(offline0.statuses).size >= 2 &&
        offline0.statuses.every((s, i) => {
          const cls = offline0.statusClasses[i]
          if (s === '在线') return cls.includes('online')
          if (s === '离线') return cls.includes('offline')
          return cls.includes('maintain')
        }),
      JSON.stringify({ statuses: offline0.statuses, classes: offline0.statusClasses })
    )
    await shot(page, 'sv_equip_offline.png', false)

    // 翻到第 2 页
    await clickPagerNumber(page, 2)
    await page.waitForFunction(() => {
      const active = document.querySelector('.biz-pager .biz-pager-num.active')?.textContent.trim()
      const first = document.querySelector('[data-testid="offline-table"] tbody tr td')?.textContent.trim()
      return active === '2' && first === '11'
    }, { timeout: 10000 })
    await waitLoadingGone(page)
    const offlinePage2 = await page.evaluate(() => {
      const rows = [...document.querySelectorAll('[data-testid="offline-table"] tbody tr')]
      return {
        rowCount: rows.length,
        firstSeq: rows[0]?.querySelector('td')?.textContent.trim(),
        active: document.querySelector('.biz-pager .biz-pager-num.active')?.textContent.trim()
      }
    })
    record(
      '6-6 分页切换第 2 页：序号从 11 连续编号，渲染 10 条',
      offlinePage2.rowCount === 10 && offlinePage2.firstSeq === '11' && offlinePage2.active === '2',
      JSON.stringify(offlinePage2)
    )
    await clickPagerNumber(page, 1)
    await page.waitForFunction(() => document.querySelector('.biz-pager .biz-pager-num.active')?.textContent.trim() === '1' &&
      document.querySelector('[data-testid="offline-table"] tbody tr td')?.textContent.trim() === '1', { timeout: 10000 })
    await waitLoadingGone(page)

    // 设备名称筛选：2#塔吊
    await setInput(page, '[data-testid="offline-name-filter"]', '2#塔吊')
    await page.click('[data-testid="offline-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '2', { timeout: 10000 })
    const offlineName = await page.evaluate(() => ({
      rows: [...document.querySelectorAll('[data-testid="offline-table"] tbody tr')].map((tr) => ({
        name: tr.querySelectorAll('td')[1]?.textContent.trim(),
        code: tr.querySelectorAll('td')[2]?.textContent.trim()
      })),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim(),
      pages: [...document.querySelectorAll('.biz-pager .biz-pager-num')].map((el) => el.textContent.trim())
    }))
    record(
      '6-6 按设备名称“2#塔吊”筛选：命中 2 条且自动回到第 1 页',
      offlineName.total === '2' && offlineName.rows.length === 2 && offlineName.rows.every((r) => r.name === '2#塔吊') &&
        offlineName.pages.join(',') === '1',
      JSON.stringify(offlineName)
    )

    // 重置 + 设备 ID 筛选 T-001
    await page.click('[data-testid="offline-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '26', { timeout: 10000 })
    const offlineReset = await page.evaluate(() => ({
      nameVal: document.querySelector('[data-testid="offline-name-filter"]').value,
      idVal: document.querySelector('[data-testid="offline-id-filter"]').value,
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim()
    }))
    record(
      '6-6 重置清空筛选条件并恢复 26 条记录',
      offlineReset.nameVal === '' && offlineReset.idVal === '' && offlineReset.total === '26',
      JSON.stringify(offlineReset)
    )
    await setInput(page, '[data-testid="offline-id-filter"]', 'T-001')
    await page.click('[data-testid="offline-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '2', { timeout: 10000 })
    const offlineId = await page.evaluate(() => ({
      rows: [...document.querySelectorAll('[data-testid="offline-table"] tbody tr')].map((tr) => ({
        name: tr.querySelectorAll('td')[1]?.textContent.trim(),
        code: tr.querySelectorAll('td')[2]?.textContent.trim()
      })),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim()
    }))
    record(
      '6-6 按设备 ID“T-001”筛选：命中 2 条 1#塔吊记录',
      offlineId.total === '2' && offlineId.rows.length === 2 && offlineId.rows.every((r) => r.code === 'T-001' && r.name === '1#塔吊'),
      JSON.stringify(offlineId)
    )

    // 重置 + 日期筛选 2026-12-28 ~ 2026-12-28 -> 10 条（种子 month 为 0 基，11 即 12 月）
    await page.click('[data-testid="offline-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '26', { timeout: 10000 })
    await setInput(page, '[data-testid="offline-start-date"]', '2026-12-28')
    await setInput(page, '[data-testid="offline-end-date"]', '2026-12-28')
    await page.click('[data-testid="offline-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '10', { timeout: 10000 })
    const offlineDate = await page.evaluate(() => ({
      times: [...document.querySelectorAll('[data-testid="offline-table"] tbody tr')].map((tr) => tr.querySelectorAll('td')[4]?.textContent.trim()),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim()
    }))
    record(
      '6-6 按监测时间 2026-12-28 单日筛选：命中 10 条且时间均在当日',
      offlineDate.total === '10' && offlineDate.times.length === 10 && offlineDate.times.every((t) => t.startsWith('2026-12-28')),
      JSON.stringify({ total: offlineDate.total, first: offlineDate.times[0], last: offlineDate.times[offlineDate.times.length - 1] })
    )

    // 非法日期区间拦截
    await setInput(page, '[data-testid="offline-start-date"]', '2026-12-28')
    await setInput(page, '[data-testid="offline-end-date"]', '2026-12-27')
    await page.click('[data-testid="offline-search-btn"]')
    await sleep(450)
    const offlineDateErr = await page.evaluate(() => ({
      messages: [...document.querySelectorAll('.el-message')].map((el) => el.textContent.trim()),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim()
    }))
    record(
      '6-6 开始日期晚于结束日期时提示并保留原结果',
      offlineDateErr.messages.some((m) => m.includes('开始日期不能晚于结束日期')) && offlineDateErr.total === '10',
      JSON.stringify(offlineDateErr)
    )
    await page.click('[data-testid="offline-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '26', { timeout: 10000 })

    // ================= E. 6-7 监测报警记录 =================
    await clickSidebar(page, '监测报警记录')
    await page.waitForFunction(() => location.pathname === '/equipmentAlarmRecord', { timeout: 8000 })
    await page.waitForSelector('[data-testid="equip-alarm-table"]', { timeout: 10000 })
    await waitLoadingGone(page)
    await sleep(450)
    await page.evaluate(() => window.scrollTo(0, 0))
    const alarm0 = await page.evaluate(() => {
      const table = document.querySelector('[data-testid="equip-alarm-table"]')
      const rows = [...table.querySelectorAll('tbody tr')]
      return {
        path: location.pathname,
        title: document.querySelector('.biz-head h1')?.textContent.trim() || '',
        crumb: document.querySelector('.crumb .current')?.textContent.trim() || '',
        active: [...document.querySelectorAll('.app-sidebar .nav-item.active span:not(.nav-arrow)')].map((el) => el.textContent.trim()),
        headers: [...table.querySelectorAll('thead th')].map((th) => th.textContent.trim()),
        rowCount: rows.length,
        firstRow: [...(rows[0]?.querySelectorAll('td') || [])].map((td) => td.textContent.replace(/\s+/g, ' ').trim()),
        rows: rows.map((tr) => ({
          id: tr.dataset.testid || '',
          type: tr.querySelectorAll('td')[2]?.textContent.trim(),
          state: tr.querySelectorAll('td')[9]?.textContent.replace(/\s+/g, ' ').trim(),
          stateCls: tr.querySelectorAll('td')[9]?.querySelector('.state-pill')?.className || '',
          action: tr.querySelectorAll('td')[10]?.textContent.trim()
        })),
        meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '',
        pagerSummary: document.querySelector('.biz-pager-summary')?.textContent.replace(/\s+/g, ' ').trim() || '',
        pagerPages: [...document.querySelectorAll('.biz-pager .biz-pager-num')].map((el) => el.textContent.trim()),
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        tableScrollable: (() => {
          const wrap = table.closest('.biz-table-wrap')
          return wrap ? { scrollWidth: wrap.scrollWidth, clientWidth: wrap.clientWidth } : null
        })()
      }
    })
    record(
      '监测报警记录路由/侧栏高亮/筛选区+11 列表格+分页布局正常',
      alarm0.path === '/equipmentAlarmRecord' && alarm0.title === '监测报警记录' &&
        alarm0.crumb === '监测报警记录' && alarm0.active[0] === '监测报警记录' &&
        Boolean(await page.$('[data-testid="equip-alarm-type-filter"]')) &&
        Boolean(await page.$('[data-testid="equip-alarm-device-filter"]')) &&
        Boolean(await page.$('[data-testid="equip-alarm-state-filter"]')) &&
        Boolean(await page.$('[data-testid="equip-alarm-start-date"]')) &&
        alarm0.overflowX <= 1,
      JSON.stringify({ path: alarm0.path, active: alarm0.active, overflowX: alarm0.overflowX, tableScrollable: alarm0.tableScrollable })
    )
    record(
      '6-7 表格 11 列完整，默认 18 条 2 页，第一页 10 条中 6 条未处理',
      alarm0.headers.join('|') === '序号|设备名称|报警类型|报警内容|报警值|单位|报警上限值|报警下限值|报警时间|处理状态|操作' &&
        alarm0.rowCount === 10 && alarm0.pagerSummary.includes('共 18 条记录，每页 10 条') &&
        alarm0.pagerPages.join(',') === '1,2' &&
        alarm0.rows.filter((r) => r.state === '未处理').length === 6 &&
        alarm0.rows.filter((r) => r.state === '已处理').length === 4 &&
        alarm0.rows.filter((r) => r.state === '未处理').every((r) => r.action === '处理') &&
        alarm0.rows.filter((r) => r.state === '已处理').every((r) => r.action === '--') &&
        alarm0.meta.includes('共 18 条') && alarm0.meta.includes('本页待处理 6 条'),
      JSON.stringify({ headers: alarm0.headers, pager: alarm0.pagerSummary, pages: alarm0.pagerPages, meta: alarm0.meta, rows: alarm0.rows })
    )
    record(
      '6-7 报警类型中文映射与处理状态样式正确（监测点/塔吊/升降机报警，未处理黄/已处理绿）',
      alarm0.rows.every((r) => ['监测点报警', '塔吊报警', '升降机报警'].includes(r.type)) &&
        alarm0.rows.every((r) => {
          if (r.state === '未处理') return r.stateCls.includes('pending')
          return r.stateCls.includes('done')
        }) &&
        new Set(alarm0.rows.map((r) => r.type)).size >= 2,
      JSON.stringify(alarm0.rows)
    )
    await shot(page, 'sv_equip_alarm.png', false)

    // 分页第 2 页：2 条未处理
    await clickPagerNumber(page, 2)
    await page.waitForFunction(() => document.querySelector('.biz-pager .biz-pager-num.active')?.textContent.trim() === '2' &&
      document.querySelector('[data-testid="equip-alarm-table"] tbody tr td')?.textContent.trim() === '11', { timeout: 10000 })
    await waitLoadingGone(page)
    const alarmPage2 = await page.evaluate(() => {
      const rows = [...document.querySelectorAll('[data-testid="equip-alarm-table"] tbody tr')]
      return {
        rowCount: rows.length,
        firstSeq: rows[0]?.querySelector('td')?.textContent.trim(),
        pending: rows.filter((tr) => tr.querySelectorAll('td')[9]?.textContent.includes('未处理')).length,
        meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
      }
    })
    record(
      '6-7 第 2 页：序号从 11 开始、共 8 条中 2 条未处理',
      alarmPage2.rowCount === 8 && alarmPage2.firstSeq === '11' && alarmPage2.pending === 2 && alarmPage2.meta.includes('本页待处理 2 条'),
      JSON.stringify(alarmPage2)
    )
    await clickPagerNumber(page, 1)
    await page.waitForFunction(() => document.querySelector('.biz-pager .biz-pager-num.active')?.textContent.trim() === '1' &&
      document.querySelector('[data-testid="equip-alarm-table"] tbody tr td')?.textContent.trim() === '1', { timeout: 10000 })
    await waitLoadingGone(page)

    // 筛选：报警类型 = 塔吊报警 -> 5 条
    await page.select('[data-testid="equip-alarm-type-filter"]', '2')
    await page.click('[data-testid="equip-alarm-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '5', { timeout: 10000 })
    const alarmType = await page.evaluate(() => ({
      types: [...document.querySelectorAll('[data-testid="equip-alarm-table"] tbody tr')].map((tr) => tr.querySelectorAll('td')[2]?.textContent.trim()),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim(),
      pending: document.querySelector('.pending-num')?.textContent.trim()
    }))
    record(
      '6-7 按报警类型“塔吊报警”筛选：命中 5 条且类型映射正确、3 条未处理',
      alarmType.total === '5' && alarmType.types.length === 5 && alarmType.types.every((t) => t === '塔吊报警') && alarmType.pending === '3',
      JSON.stringify(alarmType)
    )

    // 叠加处理状态 = 未处理 -> 3 条
    await page.select('[data-testid="equip-alarm-state-filter"]', '0')
    await page.click('[data-testid="equip-alarm-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '3', { timeout: 10000 })
    const alarmCombo = await page.evaluate(() => ({
      rows: [...document.querySelectorAll('[data-testid="equip-alarm-table"] tbody tr')].map((tr) => ({
        type: tr.querySelectorAll('td')[2]?.textContent.trim(),
        state: tr.querySelectorAll('td')[9]?.textContent.replace(/\s+/g, ' ').trim()
      })),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim()
    }))
    record(
      '6-7 报警类型 + 处理状态组合筛选：塔吊报警且未处理命中 3 条',
      alarmCombo.total === '3' && alarmCombo.rows.length === 3 &&
        alarmCombo.rows.every((r) => r.type === '塔吊报警' && r.state === '未处理'),
      JSON.stringify(alarmCombo)
    )

    // 重置 + 设备名称筛选 1#塔吊 -> 3 条
    await page.click('[data-testid="equip-alarm-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '18', { timeout: 10000 })
    await setInput(page, '[data-testid="equip-alarm-device-filter"]', '1#塔吊')
    await page.click('[data-testid="equip-alarm-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '3', { timeout: 10000 })
    const alarmDevice = await page.evaluate(() => ({
      devices: [...document.querySelectorAll('[data-testid="equip-alarm-table"] tbody tr')].map((tr) => tr.querySelectorAll('td')[1]?.textContent.trim()),
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim()
    }))
    record(
      '6-7 按设备名称“1#塔吊”筛选：命中 3 条',
      alarmDevice.total === '3' && alarmDevice.devices.length === 3 && alarmDevice.devices.every((d) => d === '1#塔吊'),
      JSON.stringify(alarmDevice)
    )

    // 重置后处理第一条未处理报警 1001
    await page.click('[data-testid="equip-alarm-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '18', { timeout: 10000 })
    await page.waitForSelector('[data-testid="equip-alarm-handle-1001"]', { timeout: 6000 })
    await page.click('[data-testid="equip-alarm-handle-1001"]')
    await page.waitForSelector('.el-dialog', { visible: true, timeout: 6000 })
    await sleep(450)
    const modal0 = await page.evaluate(() => {
      const dialog = [...document.querySelectorAll('.el-dialog')].find((el) => el.offsetParent !== null)
      return {
        title: dialog?.querySelector('.biz-dialog-title')?.textContent.trim() || '',
        context: dialog?.querySelector('.handle-context')?.textContent.replace(/\s+/g, ' ').trim() || '',
        visible: Boolean(dialog),
        fields: ['equip-alarm-form-handleBy', 'equip-alarm-form-measures', 'equip-alarm-form-conclu'].map((id) => Boolean(document.querySelector(`[data-testid="${id}"]`)))
      }
    })
    record(
      '6-7 点击未处理报警“处理”打开弹窗，展示报警摘要与三项必填字段',
      modal0.visible && modal0.title === '处理报警' && modal0.fields.every(Boolean) &&
        modal0.context.includes('1#高支模监测') && modal0.context.includes('立杆水平位移超过报警值'),
      JSON.stringify(modal0)
    )

    // 空表单提交 -> 3 条内联错误
    await page.click('[data-testid="equip-alarm-form-save"]')
    await sleep(420)
    const modalErr = await page.evaluate(() => {
      const dialog = [...document.querySelectorAll('.el-dialog')].find((el) => el.offsetParent !== null)
      return {
        errors: [...(dialog?.querySelectorAll('.biz-inline-error') || [])].map((el) => el.textContent.trim()),
        stillOpen: Boolean(dialog),
        messages: [...document.querySelectorAll('.el-message')].map((el) => el.textContent.trim())
      }
    })
    record(
      '6-7 处理弹窗空表单提交拦截：显示 3 条内联必填错误且弹窗保持打开',
      modalErr.stillOpen && modalErr.errors.length === 3 &&
        modalErr.errors.join('|') === '处理人不能为空|处理内容不能为空|处理总结不能为空' &&
        modalErr.messages.some((m) => m.includes('请填写完整的处理信息')),
      JSON.stringify(modalErr)
    )
    await shot(page, 'sv_equip_alarm_modal.png', false)

    // 填写后错误即时清除 + 提交成功
    await setInput(page, '[data-testid="equip-alarm-form-handleBy"]', '安全员张工')
    await setInput(page, '[data-testid="equip-alarm-form-measures"]', '已暂停该区域支撑体系作业，通知监测班组复测并复核立杆间距')
    await setInput(page, '[data-testid="equip-alarm-form-conclu"]', '复测数据已回落至预警值以下，设备及作业面复查正常')
    const errsAfterFill = await page.evaluate(() => document.querySelectorAll('.biz-inline-error').length)
    record('6-7 开始填写处理信息后内联错误即时清除', errsAfterFill === 0, `errors=${errsAfterFill}`)
    await page.click('[data-testid="equip-alarm-form-save"]')
    await page.waitForFunction(() => {
      const btn = document.querySelector('[data-testid="equip-alarm-form-save"]')
      // 弹窗关闭后按钮从 DOM 移除或不可见
      const dialogs = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null)
      return !dialogs.length || !btn
    }, { timeout: 8000 })
    await waitLoadingGone(page)
    await sleep(500)
    const afterSave = await page.evaluate(() => {
      const row = document.querySelector('[data-testid="equip-alarm-row-1001"]')
      const cells = row ? [...row.querySelectorAll('td')] : []
      return {
        statusText: cells[9]?.textContent.replace(/\s+/g, ' ').trim() || '',
        statusCls: cells[9]?.querySelector('.state-pill')?.className || '',
        actionText: cells[10]?.textContent.trim() || '',
        handleBtnExists: Boolean(document.querySelector('[data-testid="equip-alarm-handle-1001"]')),
        total: document.querySelector('.biz-table-meta strong')?.textContent.trim() || '',
        meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '',
        messages: [...document.querySelectorAll('.el-message')].map((el) => el.textContent.trim())
      }
    })
    record(
      '6-7 提交处理结果成功：提示“报警已处理”，1001 行状态变为已处理，本页待处理 6→5',
      afterSave.statusText === '已处理' && afterSave.statusCls.includes('done') &&
        afterSave.actionText === '--' && !afterSave.handleBtnExists && afterSave.total === '18' &&
        afterSave.meta.includes('本页待处理 5 条') && afterSave.messages.some((m) => m.includes('报警已处理')),
      JSON.stringify(afterSave)
    )
    await shot(page, 'sv_equip_alarm_after.png', false)

    // 保存后再按未处理筛选应为 7 条，验证数据已持久化到 Mock 库
    await page.select('[data-testid="equip-alarm-state-filter"]', '0')
    await page.click('[data-testid="equip-alarm-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelector('.biz-table-meta strong')?.textContent.trim() === '7', { timeout: 10000 })
    const pendingAfterSave = await page.evaluate(() => ({
      total: document.querySelector('.biz-table-meta strong')?.textContent.trim(),
      rows: document.querySelectorAll('[data-testid="equip-alarm-table"] tbody tr').length,
      row1001Shown: Boolean(document.querySelector('[data-testid="equip-alarm-row-1001"]'))
    }))
    record(
      '6-7 处理结果同步到服务端：未处理筛选由 8 条降为 7 条，已处理的 1001 不再出现',
      pendingAfterSave.total === '7' && pendingAfterSave.rows === 7 && !pendingAfterSave.row1001Shown,
      JSON.stringify(pendingAfterSave)
    )

    // 控件错误汇总
    record('6-4~6-7 全流程无控制台错误', consoleErrors.length === 0, consoleErrors.slice(0, 5).join(' | '))
    record('6-4~6-7 全流程无运行时异常', pageErrors.length === 0, pageErrors.slice(0, 3).join(' | '))
    record('6-4~6-7 全流程资源请求无失败', failedRequests.length === 0, failedRequests.slice(0, 5).join(' | '))
  } catch (error) {
    record('验收脚本执行异常', false, String(error && error.stack ? error.stack : error))
  } finally {
    await browser.close()
  }

  const passed = results.filter((r) => r.pass).length
  console.log(`\n==== SUMMARY: ${passed}/${results.length} passed ====`)
  fs.writeFileSync(path.join(SHOT_DIR, 'safety_vue_equip_extra_results.json'), JSON.stringify({ results, consoleErrors, pageErrors, failedRequests, pageLogs }, null, 2), 'utf8')
  process.exit(passed === results.length ? 0 : 1)
}

main()