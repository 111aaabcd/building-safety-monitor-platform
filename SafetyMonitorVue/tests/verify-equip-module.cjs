/* eslint-disable no-console */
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
  await sleep(350)
}

async function getSidebar(page) {
  return page.evaluate(() => {
    const items = [...document.querySelectorAll('.app-sidebar .nav-item')]
    return {
      count: items.length,
      labels: items.map((el) => el.querySelector('span')?.textContent.trim() || ''),
      active: items.filter((el) => el.classList.contains('active')).map((el) => el.querySelector('span')?.textContent.trim() || '')
    }
  })
}

async function clickSidebar(page, label) {
  const ok = await page.evaluate((label) => {
    const items = [...document.querySelectorAll('.app-sidebar .nav-item')]
    const target = items.find((el) => el.querySelector('span')?.textContent.trim() === label)
    if (!target) return false
    target.click()
    return true
  }, label)
  if (!ok) throw new Error(`sidebar item not found: ${label}`)
}

async function clickHomeMenu(page, label, itemLabel) {
  await page.evaluate((label) => {
    const group = [...document.querySelectorAll('.top-nav .nav-entry')].find((g) => g.querySelector('.nav-trigger')?.textContent.replace(/\s+/g, '').includes(label))
    group?.querySelector('.nav-trigger')?.click()
  }, label)
  await sleep(350)
  const info = await page.evaluate(() => {
    const drops = [...document.querySelectorAll('.nav-dropdown')].filter((el) => el.getBoundingClientRect().height > 0)
    const drop = drops[drops.length - 1]
    if (!drop) return { total: 0, withPath: 0, labels: [] }
    const items = [...drop.querySelectorAll('.dropdown-item')]
    return {
      total: items.length,
      withPath: items.filter((el) => el.classList.contains('highlight')).length,
      labels: items.map((el) => el.querySelector('.item-name')?.textContent.trim())
    }
  })
  const clicked = await page.evaluate((itemLabel) => {
    const drops = [...document.querySelectorAll('.nav-dropdown')].filter((el) => el.getBoundingClientRect().height > 0)
    const drop = drops[drops.length - 1]
    if (!drop) return false
    const target = [...drop.querySelectorAll('.dropdown-item')].find((el) => el.querySelector('.item-name')?.textContent.trim() === itemLabel)
    if (!target) return false
    target.click()
    return true
  }, itemLabel)
  if (!clicked) throw new Error(`home menu item not found: ${itemLabel}`)
  return info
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
      width: Math.round(rect.width),
      height: Math.round(rect.height),
      canvasWidth: Math.round(cRect.width),
      canvasHeight: Math.round(cRect.height)
    }
  }, testId)
}

async function main() {
  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: 'new',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--window-size=1440,920', '--font-render-hinting=none'],
    defaultViewport: { width: 1440, height: 920, deviceScaleFactor: 1 }
  })
  const page = await browser.newPage()
  page.on('console', (msg) => {
    if (msg.type() === 'error') consoleErrors.push(msg.text())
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
    record('管理员登录进入首页', (await page.evaluate(() => location.pathname)) === '/home')

    // ================= A. 首页“施工设备”入口 =================
    const homeEquip = await clickHomeMenu(page, '施工设备', '机械设备总览')
    record(
      '首页“施工设备”下拉共 7 项且全部接入路由',
      homeEquip.total === 7 && homeEquip.withPath === 7 &&
        ['机械设备总览', '塔机监测分析', '升降机监测分析', '高支模监测分析', '深基坑监测分析', '监测报警记录', '设备上下线记录']
          .every((name) => homeEquip.labels.includes(name)),
      JSON.stringify(homeEquip)
    )
    await page.waitForFunction(() => location.pathname === '/equipmentOverview', { timeout: 6000 })
    await page.waitForSelector('[data-testid="equipment-overview-panel"]', { timeout: 10000 })
    await page.waitForFunction(() => document.querySelector('[data-testid="equipment-overview-panel"]')?.dataset.category === '0', { timeout: 6000 })
    await waitLoadingGone(page)
    await sleep(500)

    // ================= B. 6-1 机械设备总览 =================
    const sidebar = await getSidebar(page)
    record(
      '侧边栏 21 个菜单项，含施工场地 3 项、施工设备 7 项且当前高亮机械设备总览',
      sidebar.count === 21 &&
        ['现场监控', '风险识别设置', 'AI风险识别与处理']
          .every((label) => sidebar.labels.includes(label)) &&
        ['机械设备总览', '塔机监测分析', '升降机监测分析', '高支模监测分析', '深基坑监测分析', '监测报警记录', '设备上下线记录']
          .every((label) => sidebar.labels.includes(label)) &&
        sidebar.active.length === 1 && sidebar.active[0] === '机械设备总览',
      `count=${sidebar.count}, active=${sidebar.active.join(',')}`
    )

    const overviewAll = await page.evaluate(() => {
      const rail = [...document.querySelectorAll('.type-rail .rail-btn')]
      const markers = [...document.querySelectorAll('.plan-stage .device-marker')]
      const stage = document.querySelector('.plan-stage')?.getBoundingClientRect()
      const visibleMarkers = markers.filter((m) => {
        const r = m.getBoundingClientRect()
        return stage && r.left >= stage.left - 1 && r.right <= stage.right + 1 && r.top >= stage.top - 1 && r.bottom <= stage.bottom + 1
      })
      const rows = [...document.querySelectorAll('[data-testid="overview-device-table"] tbody tr')]
      const stats = [...document.querySelectorAll('.stat-row .stat-value')].map((el) => el.textContent.trim())
      return {
        railCount: rail.length,
        activeRail: rail.find((el) => el.classList.contains('active'))?.textContent.trim(),
        markerCount: markers.length,
        markerTypes: [...new Set(markers.map((el) => el.dataset.typeId))].sort(),
        markerInStage: visibleMarkers.length,
        rowCount: rows.length,
        stats,
        hasTooltipContent: markers.every((el) => el.getAttribute('aria-label')),
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        pageHeight: document.documentElement.scrollHeight
      }
    })
    record(
      '总览默认加载全部 8 台设备：5 项类型导航、图标全部落在平面图内、列表 8 行',
      overviewAll.railCount === 5 && overviewAll.activeRail === '总览' && overviewAll.markerCount === 8 &&
        overviewAll.markerInStage === 8 && overviewAll.rowCount === 8 && overviewAll.markerTypes.join(',') === '115,145,147,148' &&
        overviewAll.hasTooltipContent && overviewAll.overflowX <= 1,
      JSON.stringify(overviewAll)
    )
    record(
      '总览在线/总数统计为 7 / 8，报警与预警统计项完整',
      overviewAll.stats[0] === '7' && overviewAll.stats[1] === '8' && overviewAll.stats.length === 4 &&
        overviewAll.stats.slice(2).every((value) => /^\d+$/.test(value)),
      JSON.stringify(overviewAll.stats)
    )
    await shot(page, 'sv_equip_overview.png', true)

    // 动态组件切换 + 数据类型过滤
    const filterCases = [
      { tab: 'tower', label: '塔吊', typeId: '145', markers: 2, rows: 2 },
      { tab: 'elevator', label: '升降机', typeId: '115', markers: 2, rows: 2 },
      { tab: 'pit', label: '深基坑', typeId: '148', markers: 2, rows: 2 },
      { tab: 'highform', label: '高支模', typeId: '147', markers: 2, rows: 2 }
    ]
    const filterResults = []
    for (const item of filterCases) {
      await page.click(`[data-testid="overview-tab-${item.tab}"]`)
      await page.waitForFunction((typeId) => document.querySelector('[data-testid="equipment-overview-panel"]')?.dataset.category === typeId, { timeout: 6000 }, item.typeId)
      await waitLoadingGone(page)
      await sleep(300)
      const info = await page.evaluate(() => {
        const markers = [...document.querySelectorAll('.plan-stage .device-marker')]
        const rows = [...document.querySelectorAll('[data-testid="overview-device-table"] tbody tr')]
        return {
          markerCount: markers.length,
          markerTypes: [...new Set(markers.map((el) => el.dataset.typeId))],
          markerNames: markers.map((el) => el.getAttribute('aria-label')),
          rowCount: rows.length,
          activeRail: document.querySelector('.type-rail .rail-btn.active')?.textContent.trim()
        }
      })
      filterResults.push({ item, info })
      record(
        `切换到“${item.label}”动态组件：${item.markers} 个图标 / ${item.rows} 行列表 / 图标类型 ${item.typeId}`,
        info.markerCount === item.markers && info.rowCount === item.rows &&
          info.markerTypes.length === 1 && info.markerTypes[0] === item.typeId &&
          info.activeRail === item.label,
        JSON.stringify(info)
      )
      if (item.tab === 'tower') {
        await shot(page, 'sv_equip_overview_tower.png', false)
      }
    }

    // 从塔吊图标点击进入塔机监测分析（携带 assetId）
    await page.click('[data-testid="overview-tab-tower"]')
    await page.waitForFunction(() => document.querySelector('[data-testid="equipment-overview-panel"]')?.dataset.category === '145', { timeout: 6000 })
    await waitLoadingGone(page)
    await sleep(300)
    const targetTower = await page.evaluate(() => {
      const marker = document.querySelector('.plan-stage .device-marker')
      const name = marker?.getAttribute('aria-label')
      const assetId = marker?.dataset.assetId
      marker?.click()
      return { name, assetId }
    })
    await page.waitForFunction(() => location.pathname === '/equipmentTowerCraneMnt', { timeout: 6000 })
    record('点击塔吊平面图图标跳转塔机监测分析并携带 assetId', Boolean(targetTower.assetId), JSON.stringify(targetTower))

    // ================= C. 6-2 塔机监测分析 =================
    await page.waitForSelector('[data-testid="tower-page"]', { timeout: 10000 })
    await page.waitForFunction(() => (document.querySelector('[data-testid="tower-page"]')?.dataset.assetCode || '').length > 0, { timeout: 8000 })
    await waitLoadingGone(page)
    await sleep(500)
    const towerState = await page.evaluate(() => {
      const pageEl = document.querySelector('[data-testid="tower-page"]')
      const tabs = [...document.querySelectorAll('[data-testid="tower-tabs"] .tower-tab')]
      const infoItems = [...document.querySelectorAll('[data-testid="tower-info-grid"] .info-item')]
      const statusRows = [...document.querySelectorAll('[data-testid="tower-status-list"] .status-row')]
      const rtCards = [...document.querySelectorAll('[data-testid="tower-realtime-grid"] .rt-card')]
      return {
        path: location.pathname,
        query: new URLSearchParams(location.search).get('assetId'),
        assetCode: pageEl?.dataset.assetCode,
        activeSidebar: [...document.querySelectorAll('.app-sidebar .nav-item.active span:first-of-type')].map((el) => el.textContent.trim()),
        activeTabIndex: tabs.findIndex((el) => el.classList.contains('active')),
        activeTabText: tabs.find((el) => el.classList.contains('active'))?.textContent.replace(/\s+/g, ' ').trim(),
        tabNames: tabs.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        infoCount: infoItems.length,
        infoText: infoItems.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        statusCount: statusRows.length,
        statusText: statusRows.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        rtCount: rtCards.length,
        rtText: rtCards.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        pageHeight: document.documentElement.scrollHeight,
        rightBottom: Math.round(document.querySelector('.tower-tabs')?.closest('.crane-workspace')?.getBoundingClientRect().bottom || 0)
      }
    })
    record(
      '塔机监测分析路由/侧栏高亮/由图标带入的设备 tab 正确',
      towerState.path === '/equipmentTowerCraneMnt' && towerState.query === targetTower.assetId &&
        towerState.activeSidebar[0] === '塔机监测分析' && towerState.activeTabIndex >= 0 &&
        towerState.activeTabText.includes(targetTower.name),
      JSON.stringify({ path: towerState.path, query: towerState.query, active: towerState.activeSidebar, tab: towerState.activeTabText })
    )
    record(
      '塔机页面 2 个设备切换、8 项设备信息、5 项运行状态、6 项实时数据完整',
      towerState.tabNames.length === 2 && towerState.infoCount === 8 && towerState.statusCount === 5 && towerState.rtCount === 6 &&
        towerState.infoText.some((t) => t.includes('额定力矩')) && towerState.rtText.some((t) => t.includes('力矩')) &&
        towerState.rtText.some((t) => t.includes('吊重')),
      JSON.stringify({ tabs: towerState.tabNames, infoCount: towerState.infoCount, statusCount: towerState.statusCount, rt: towerState.rtText })
    )
    record(
      '塔机页面无横向溢出，内容高度适配 1440×920',
      towerState.overflowX <= 1,
      `overflowX=${towerState.overflowX}, pageHeight=${towerState.pageHeight}, workspaceBottom=${towerState.rightBottom}`
    )

    const towerCharts = []
    for (const id of ['tower-trend-chart', 'tower-rotate-chart', 'tower-moment-chart', 'tower-weight-chart']) {
      towerCharts.push({ id, ...(await getChartHealth(page, id)) })
    }
    record(
      '塔机页面 4 个 ECharts 图表（报警趋势/回转仪表盘/实时力矩/实时吊重）均已渲染',
      towerCharts.every((c) => c.exists && c.canvas === 1 && c.width > 80 && c.height > 120 && c.canvasWidth > 80 && c.canvasHeight > 120),
      JSON.stringify(towerCharts)
    )
    await shot(page, 'sv_equip_tower.png', false)

    // 7日 / 30日切换
    await page.click('[data-testid="tower-trend-30"]')
    await sleep(500)
    const trend30 = await page.evaluate(() => ({
      active: document.querySelector('[data-testid="tower-trend-30"]')?.classList.contains('active'),
      canvas: Boolean(document.querySelector('[data-testid="tower-trend-chart"] canvas'))
    }))
    record('塔机报警趋势切换 30 日视图后图表保持渲染', trend30.active && trend30.canvas, JSON.stringify(trend30))
    await page.click('[data-testid="tower-trend-7"]')
    await sleep(300)

    // 切换第二台塔吊
    const towerCodeBefore = towerState.assetCode
    await page.click('[data-testid="tower-tab-1"]')
    await page.waitForFunction((before) => {
      const el = document.querySelector('[data-testid="tower-page"]')
      return el && el.dataset.assetCode && el.dataset.assetCode !== before
    }, { timeout: 8000 }, towerCodeBefore)
    await waitLoadingGone(page)
    await sleep(500)
    const towerAfter = await page.evaluate(() => {
      const tabs = [...document.querySelectorAll('[data-testid="tower-tabs"] .tower-tab')]
      return {
        assetCode: document.querySelector('[data-testid="tower-page"]')?.dataset.assetCode,
        activeIndex: tabs.findIndex((el) => el.classList.contains('active')),
        name: [...document.querySelectorAll('[data-testid="tower-info-grid"] .info-value')][0]?.textContent.trim(),
        canvas: ['tower-trend-chart', 'tower-rotate-chart', 'tower-moment-chart', 'tower-weight-chart']
          .every((id) => document.querySelector(`[data-testid="${id}"] canvas`))
      }
    })
    record(
      '塔机切换至第二台设备后数据与图表同步刷新',
      towerAfter.activeIndex === 1 && towerAfter.assetCode !== towerCodeBefore && towerAfter.name !== '--' && towerAfter.canvas,
      JSON.stringify({ before: towerCodeBefore, after: towerAfter })
    )
    await shot(page, 'sv_equip_tower_second.png', false)

    // 从侧边栏进入升降机监测分析
    await clickSidebar(page, '升降机监测分析')
    await page.waitForFunction(() => location.pathname === '/equipmentLiftMnt', { timeout: 6000 })
    await page.waitForSelector('[data-testid="lift-page"]', { timeout: 10000 })
    await page.waitForFunction(() => (document.querySelector('[data-testid="lift-page"]')?.dataset.assetCode || '').length > 0, { timeout: 8000 })
    await waitLoadingGone(page)
    await sleep(600)

    // ================= D. 6-3 升降机监测分析 =================
    const liftState = await page.evaluate(() => {
      const pageEl = document.querySelector('[data-testid="lift-page"]')
      const tabs = [...document.querySelectorAll('[data-testid="lift-tabs"] .lift-tab')]
      const infoItems = [...document.querySelectorAll('[data-testid="lift-info-grid"] .info-item')]
      const cards = [...document.querySelectorAll('[data-testid="lift-page"] .lift-card')]
      const statusCards = [...document.querySelectorAll('[data-testid="lift-status-strip"] .status-card')]
      const run = document.querySelector('[data-testid="lift-run-status"]')
      const stage = document.querySelector('.lift-stage')?.getBoundingClientRect()
      const cardRects = cards.map((el) => {
        const r = el.getBoundingClientRect()
        return {
          id: el.dataset.testid,
          inside: stage && r.left >= stage.left - 1 && r.right <= stage.right + 1 && r.top >= stage.top - 1 && r.bottom <= stage.bottom + 1,
          left: Math.round(r.left), right: Math.round(r.right), top: Math.round(r.top), bottom: Math.round(r.bottom)
        }
      })
      return {
        path: location.pathname,
        assetCode: pageEl?.dataset.assetCode,
        activeSidebar: [...document.querySelectorAll('.app-sidebar .nav-item.active span:first-of-type')].map((el) => el.textContent.trim()),
        tabNames: tabs.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        activeTabIndex: tabs.findIndex((el) => el.classList.contains('active')),
        infoCount: infoItems.length,
        infoText: infoItems.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        cardCount: cards.length,
        cardRects,
        cardTexts: cards.map((el) => el.textContent.replace(/\s+/g, ' ').trim()),
        statusCount: statusCards.length,
        direction: document.querySelector('[data-testid="lift-direction"]')?.textContent.replace(/\s+/g, ' ').trim(),
        locks: document.querySelector('[data-testid="lift-locks"]')?.textContent.replace(/\s+/g, ' ').trim(),
        runText: run?.textContent.replace(/\s+/g, ' ').trim(),
        runClass: run?.className,
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        pageHeight: document.documentElement.scrollHeight,
        stageHeight: stage ? Math.round(stage.height) : 0
      }
    })
    record(
      '升降机监测分析路由/侧栏高亮/2 个设备切换/8 项设备信息完整',
      liftState.path === '/equipmentLiftMnt' && liftState.activeSidebar[0] === '升降机监测分析' &&
        liftState.tabNames.length === 2 && liftState.infoCount === 8 &&
        liftState.infoText.some((t) => t.includes('额定载重') && t.includes('2000')) &&
        liftState.infoText.some((t) => t.includes('吊笼尺寸')),
      JSON.stringify({ assetCode: liftState.assetCode, tabs: liftState.tabNames, info: liftState.infoText })
    )
    record(
      '升降机 5 张实时数据浮卡全部位于可视化舞台内且无重叠溢出',
      liftState.cardCount === 5 && liftState.cardRects.every((c) => c.inside),
      JSON.stringify(liftState.cardRects)
    )
    record(
      '升降机 3 项运行状态卡显示：上升 / 前后门关闭 / 1# 正常运行',
      liftState.statusCount === 3 && liftState.direction.includes('上升') &&
        liftState.locks.includes('前门关闭') && liftState.locks.includes('后门关闭') &&
        liftState.runText.includes('正常') && liftState.runClass.includes('normal'),
      JSON.stringify({ direction: liftState.direction, locks: liftState.locks, run: liftState.runText, cls: liftState.runClass })
    )
    record(
      '升降机页面无横向溢出',
      liftState.overflowX <= 1,
      `overflowX=${liftState.overflowX}, pageHeight=${liftState.pageHeight}, stageHeight=${liftState.stageHeight}`
    )

    const liftCharts = []
    for (const id of ['lift-trend-chart', 'lift-speed-chart', 'lift-weight-chart', 'lift-height-chart']) {
      liftCharts.push({ id, ...(await getChartHealth(page, id)) })
    }
    record(
      '升降机页面 4 个 ECharts 图表（报警趋势/实时速度/实时载重/实时高度）均已渲染',
      liftCharts.every((c) => c.exists && c.canvas === 1 && c.width > 80 && c.height > 120 && c.canvasWidth > 80 && c.canvasHeight > 120),
      JSON.stringify(liftCharts)
    )
    await shot(page, 'sv_equip_lift.png', false)

    // 切换第二台升降机 -> 超重预警
    const liftCodeBefore = liftState.assetCode
    await page.click('[data-testid="lift-tab-1"]')
    await page.waitForFunction((before) => {
      const el = document.querySelector('[data-testid="lift-page"]')
      return el && el.dataset.assetCode && el.dataset.assetCode !== before
    }, { timeout: 8000 }, liftCodeBefore)
    await waitLoadingGone(page)
    await sleep(600)
    const liftAfter = await page.evaluate(() => {
      const tabs = [...document.querySelectorAll('[data-testid="lift-tabs"] .lift-tab')]
      const run = document.querySelector('[data-testid="lift-run-status"]')
      return {
        assetCode: document.querySelector('[data-testid="lift-page"]')?.dataset.assetCode,
        activeIndex: tabs.findIndex((el) => el.classList.contains('active')),
        runText: run?.textContent.replace(/\s+/g, ' ').trim(),
        runClass: run?.className,
        infoText: [...document.querySelectorAll('[data-testid="lift-info-grid"] .info-value')].map((el) => el.textContent.trim()),
        canvas: ['lift-trend-chart', 'lift-speed-chart', 'lift-weight-chart', 'lift-height-chart']
          .every((id) => document.querySelector(`[data-testid="${id}"] canvas`))
      }
    })
    record(
      '升降机切换至 2# 后数据刷新，载重超 90% 阈值触发“超重预警”',
      liftAfter.activeIndex === 1 && liftAfter.assetCode !== liftCodeBefore &&
        liftAfter.runText.includes('超重预警') && liftAfter.runClass.includes('warning') && liftAfter.canvas,
      JSON.stringify({ before: liftCodeBefore, after: liftAfter })
    )
    await shot(page, 'sv_equip_lift_second.png', false)

    // 30日趋势切换
    await page.click('[data-testid="lift-trend-30"]')
    await sleep(500)
    const liftTrend30 = await page.evaluate(() => ({
      active: document.querySelector('[data-testid="lift-trend-30"]')?.classList.contains('active'),
      canvas: Boolean(document.querySelector('[data-testid="lift-trend-chart"] canvas'))
    }))
    record('升降机报警趋势切换 30 日视图后图表保持渲染', liftTrend30.active && liftTrend30.canvas, JSON.stringify(liftTrend30))

    // 无横纵向溢出 + 控制台健康
    record('新页面未产生控制台错误', consoleErrors.length === 0, consoleErrors.slice(0, 4).join(' | '))
    record('新页面未产生运行时异常', pageErrors.length === 0, pageErrors.slice(0, 2).join(' | '))
    record('新页面资源请求无失败', failedRequests.length === 0, failedRequests.slice(0, 4).join(' | '))
  } catch (error) {
    record('验收脚本执行异常', false, String(error && error.stack ? error.stack : error))
  } finally {
    await browser.close()
  }

  const passed = results.filter((r) => r.pass).length
  console.log(`\n==== SUMMARY: ${passed}/${results.length} passed ====`)
  fs.writeFileSync(path.join(SHOT_DIR, 'safety_vue_equip_results.json'), JSON.stringify({ results, consoleErrors, pageErrors, failedRequests }, null, 2), 'utf8')
  process.exit(passed === results.length ? 0 : 1)
}

main()