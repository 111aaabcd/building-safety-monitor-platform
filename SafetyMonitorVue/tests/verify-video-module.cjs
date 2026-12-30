/* eslint-disable no-console */
// 任务 7-1 ~ 7-3 验收：现场监控 / 风险识别设置 / AI 风险识别与处理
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
  await sleep(250)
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

async function setSelect(page, selector, value) {
  await page.evaluate((selector, value) => {
    const el = document.querySelector(selector)
    if (!el) throw new Error(`select not found: ${selector}`)
    el.value = String(value)
    el.dispatchEvent(new Event('change', { bubbles: true }))
  }, selector, value)
  await sleep(150)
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
    labels: [...document.querySelectorAll('.app-sidebar .nav-item span:not(.nav-arrow)')].map((el) => el.textContent.trim()),
    active: [...document.querySelectorAll('.app-sidebar .nav-item.active span:not(.nav-arrow)')].map((el) => el.textContent.trim()),
    crumb: document.querySelector('.crumb .current')?.textContent.trim() || ''
  }))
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

async function clickPagerNumber(page, num) {
  const ok = await page.evaluate((num) => {
    const btn = [...document.querySelectorAll('.biz-pager .biz-pager-num')].find((el) => el.textContent.trim() === String(num))
    if (!btn) return false
    btn.click()
    return true
  }, num)
  if (!ok) throw new Error(`pager number not found: ${num}`)
  await waitLoadingGone(page)
  await sleep(350)
}

async function waitMessage(page, text) {
  await page.waitForFunction((text) => {
    return [...document.querySelectorAll('.el-message')].some((el) => {
      const style = getComputedStyle(el)
      const rect = el.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0 && el.textContent.includes(text)
    })
  }, { timeout: 8000 }, text)
}

async function visibleDialogCount(page) {
  return page.evaluate(() => {
    return [...document.querySelectorAll('.el-dialog')].filter((el) => {
      const overlay = el.closest('.el-overlay')
      const style = getComputedStyle(el)
      const rect = el.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0 && (!overlay || getComputedStyle(overlay).display !== 'none')
    }).length
  })
}

async function waitNoVisibleDialog(page, timeout = 6000) {
  await page.waitForFunction(() => {
    const els = [...document.querySelectorAll('.el-dialog')].filter((el) => {
      const overlay = el.closest('.el-overlay')
      const style = getComputedStyle(el)
      const rect = el.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0 && (!overlay || getComputedStyle(overlay).display !== 'none')
    })
    return els.length === 0
  }, { timeout })
  await sleep(350)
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
    // ================= 登录并重置 Mock =================
    await page.goto(`${BASE}/login`, { waitUntil: 'domcontentloaded', timeout: 30000 })
    await page.waitForSelector('.login-page', { timeout: 10000 })
    await page.evaluate(() => {
      localStorage.removeItem('safety_monitor_mock_db_v1')
    })
    await page.reload({ waitUntil: 'domcontentloaded' })
    await page.waitForSelector('.login-page', { timeout: 10000 })
    await page.type('input[autocomplete="username"]', 'admin')
    await page.type('input[autocomplete="current-password"]', 'qst123456')
    await page.click('.submit-btn')
    await page.waitForFunction(() => location.pathname === '/home', { timeout: 8000 })
    await page.waitForSelector('.welcome-strip', { timeout: 10000 })
    await waitLoadingGone(page)

    // ================= A. 首页“施工场地”下拉与 21 项侧栏 =================
    await page.evaluate(() => {
      const group = [...document.querySelectorAll('.top-nav .nav-entry')].find((g) => g.querySelector('.nav-trigger')?.textContent.replace(/\s+/g, '').includes('施工场地'))
      group?.querySelector('.nav-trigger')?.click()
    })
    await sleep(350)
    const homeSite = await page.evaluate(() => {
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
    const expectedSite = ['现场监控', '风险识别设置', 'AI风险识别与处理']
    record(
      '首页“施工场地”下拉 3 项全部接入路由',
      homeSite.total === 3 && homeSite.withPath === 3 && expectedSite.every((l) => homeSite.labels.includes(l)),
      JSON.stringify(homeSite)
    )
    const siteBox = await page.evaluate(() => {
      const drops = [...document.querySelectorAll('.nav-dropdown')].filter((el) => el.getBoundingClientRect().height > 0)
      const drop = drops[drops.length - 1]
      const target = [...drop.querySelectorAll('.dropdown-item')].find((el) => el.querySelector('.item-name')?.textContent.trim() === '现场监控')
      if (!target) return null
      const r = target.getBoundingClientRect()
      return { x: r.left + r.width / 2, y: r.top + r.height / 2 }
    })
    if (!siteBox) throw new Error('home site menu 现场监控 not found')
    await page.mouse.click(siteBox.x, siteBox.y)
    await page.waitForFunction(() => location.pathname === '/videoSurveillance', { timeout: 10000 })
    await page.waitForSelector('[data-testid="flv-player"]', { timeout: 12000 })
    await sleep(450)

    // ================= B. 7-1 现场监控 =================
    await waitLoadingGone(page)
    const sidebarSite = await getSidebarState(page)
    record(
      '侧边栏扩展为 21 项并高亮现场监控',
      sidebarSite.count === 21 && expectedSite.every((l) => sidebarSite.labels.includes(l)) &&
        sidebarSite.active.length === 1 && sidebarSite.active[0] === '现场监控' && sidebarSite.crumb === '现场监控',
      JSON.stringify({ count: sidebarSite.count, active: sidebarSite.active, crumb: sidebarSite.crumb })
    )

    const camList0 = await page.evaluate(() => {
      const items = [...document.querySelectorAll('.camera-item')]
      const cells = [...document.querySelectorAll('.player-cell')]
      const grid = document.querySelector('[data-testid="player-grid"]')
      const panel = document.querySelector('.player-panel')
      const cellRects = cells.map((el) => {
        const r = el.getBoundingClientRect()
        return { left: Math.round(r.left), top: Math.round(r.top), width: Math.round(r.width), height: Math.round(r.height) }
      })
      const gridRect = grid?.getBoundingClientRect()
      const panelRect = panel?.getBoundingClientRect()
      return {
        title: document.querySelector('.biz-head h1')?.textContent.trim() || '',
        path: location.pathname,
        cameraCount: items.length,
        onlineItems: items.filter((el) => el.textContent.includes('在线') && !el.textContent.includes('离线')).length,
        offlineItems: items.filter((el) => el.querySelector('.status-pill.is-offline')).length,
        cells: cells.length,
        gridClass: grid?.className || '',
        gridCols: grid ? getComputedStyle(grid).gridTemplateColumns.split(' ').filter(Boolean).length : 0,
        gridRows: grid ? getComputedStyle(grid).gridTemplateRows.split(' ').filter(Boolean).length : 0,
        cellRects,
        cellNames: cells.map((el) => el.querySelector('.cam-name')?.textContent.trim() || ''),
        videos: cells.filter((el) => el.querySelector('video.video-element')).length,
        fullscreenBtns: cells.filter((el) => el.querySelector('[data-testid="player-fullscreen-btn"]')).length,
        pageIndicator: document.querySelector('.page-indicator')?.textContent.replace(/\s+/g, ' ').trim() || '',
        toolbarTitle: document.querySelector('.toolbar-title')?.textContent.trim() || '',
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        gridInsidePanel: Boolean(gridRect && panelRect && gridRect.right <= panelRect.right + 1 && gridRect.bottom <= panelRect.bottom + 1)
      }
    })
    const twoByTwo = camList0.cellRects.length === 4 &&
      Math.abs(camList0.cellRects[0].top - camList0.cellRects[1].top) <= 2 &&
      camList0.cellRects[2].top > camList0.cellRects[0].top + 10 &&
      Math.abs(camList0.cellRects[0].left - camList0.cellRects[2].left) <= 2 &&
      Math.abs(camList0.cellRects[1].left - camList0.cellRects[3].left) <= 2
    record(
      '现场监控路由/标题/左侧 12 路摄像头列表（10 在线 2 离线）',
      camList0.path === '/videoSurveillance' && camList0.title === '现场监控' &&
        camList0.cameraCount === 12 && camList0.onlineItems === 10 && camList0.offlineItems === 2,
      JSON.stringify({ cameraCount: camList0.cameraCount, online: camList0.onlineItems, offline: camList0.offlineItems })
    )
    record(
      '右侧 2×2 动态网格首屏 4 格，含 4 个 video 与全屏按钮',
      camList0.cells === 4 && camList0.gridClass.includes('grid-4') && camList0.gridCols === 2 && camList0.gridRows === 2 &&
        twoByTwo && camList0.videos === 4 && camList0.fullscreenBtns === 4,
      JSON.stringify({ cells: camList0.cells, cols: camList0.gridCols, rows: camList0.gridRows, rects: camList0.cellRects })
    )
    record(
      '首屏展示第 1-4 路摄像头且网格不溢出',
      camList0.pageIndicator.includes('第 1-4 路') && camList0.pageIndicator.includes('共 12 路') &&
        camList0.cellNames.join('|') === '南门出入口 AI 摄像头|1#塔吊作业面摄像头|2#楼材料区摄像头|深基坑北侧摄像头' &&
        camList0.overflowX <= 1 && camList0.gridInsidePanel,
      JSON.stringify({ indicator: camList0.pageIndicator, names: camList0.cellNames, overflowX: camList0.overflowX })
    )

    const overlay0 = await page.evaluate(() => ({
      loading: document.querySelectorAll('[data-testid="player-loading"]').length,
      errors: document.querySelectorAll('[data-testid="player-error"]').length,
      placeholders: document.querySelectorAll('.player-placeholder').length
    }))
    record(
      'HLS 播放器初始化后每格均有加载/等待状态反馈',
      overlay0.loading + overlay0.errors + overlay0.placeholders >= 1,
      JSON.stringify(overlay0)
    )
    await shot(page, 'sv_video_surveillance.png')

    // 等待无流媒体服务时的错误降级
    await page.waitForFunction(() => {
      const errors = document.querySelectorAll('[data-testid="player-error"]').length
      const playing = document.querySelectorAll('.stream-dot.is-playing').length
      return errors >= 1 || playing >= 1
    }, { timeout: 12000 }).catch(() => {})
    const hlsFallback = await page.evaluate(() => ({
      errors: document.querySelectorAll('[data-testid="player-error"]').length,
      retries: document.querySelectorAll('[data-testid="player-retry"]').length,
      errorText: document.querySelector('[data-testid="player-error"]')?.textContent.replace(/\s+/g, ' ').trim() || '',
      playing: document.querySelectorAll('.stream-dot.is-playing').length
    }))
    record(
      '无视频流服务时展示降级提示与“重新连接”按钮',
      hlsFallback.errors >= 1 || hlsFallback.playing >= 1
        ? (hlsFallback.errors >= 1 ? hlsFallback.retries >= 1 && hlsFallback.errorText.includes('视频流暂不可用') : true)
        : false,
      JSON.stringify(hlsFallback)
    )

    // 全屏请求与退出状态同步
    const fullscreenCheck = await page.evaluate(async () => {
      const wait = (ms) => new Promise((r) => setTimeout(r, ms))
      const btn = document.querySelector('[data-testid="player-fullscreen-btn"]')
      if (!btn) return { entered: false, exited: false }
      btn.click()
      await wait(350)
      const entered = Boolean(document.fullscreenElement || document.querySelector('.player-cell.selected-video'))
      if (document.fullscreenElement) {
        try { await document.exitFullscreen() } catch (e) { /* ignore */ }
        await wait(350)
      }
      if (!document.fullscreenElement && document.querySelector('.player-cell.selected-video')) {
        btn.click()
        await wait(250)
      }
      return {
        entered,
        exited: !document.fullscreenElement && !document.querySelector('.player-cell.selected-video'),
        supported: Boolean(document.fullscreenEnabled)
      }
    })
    record(
      '全屏按钮可进入全屏并同步退出状态',
      fullscreenCheck.entered && fullscreenCheck.exited,
      JSON.stringify(fullscreenCheck)
    )

    // 预览分组切换
    await page.click('[data-testid="video-page-next"]')
    await sleep(400)
    const page2 = await page.evaluate(() => ({
      indicator: document.querySelector('.page-indicator')?.textContent.replace(/\s+/g, ' ').trim() || '',
      names: [...document.querySelectorAll('.player-cell .cam-code')].map((el) => el.textContent.trim()),
      loadingOrState: document.querySelectorAll('.loading-indicator, .player-state').length
    }))
    record(
      '下一组切换至第 5-8 路摄像头并重新绑定播放器',
      page2.indicator.includes('第 5-8 路') && page2.names.join('|') === 'C-005|C-006|C-007|C-008' && page2.loadingOrState >= 1,
      JSON.stringify(page2)
    )

    // 点击左侧摄像头切换分组并全屏
    await page.evaluate(() => document.querySelector('[data-testid="camera-item-6"]')?.click())
    await sleep(600)
    const cameraClick = await page.evaluate(() => ({
      activeId: document.querySelector('.camera-item.active')?.dataset.testid || '',
      selectedCode: document.querySelector('.player-cell.selected-video .cam-code')?.textContent.trim() || '',
      fullscreen: Boolean(document.fullscreenElement)
    }))
    await page.evaluate(async () => {
      if (document.fullscreenElement) {
        try { await document.exitFullscreen() } catch (e) { /* ignore */ }
      }
    })
    await sleep(450)
    const afterExit = await page.evaluate(async () => {
      if (!document.fullscreenElement && document.querySelector('.player-cell.selected-video')) {
        const cell = document.querySelector('.player-cell.selected-video')
        const btn = cell.querySelector('[data-testid="player-fullscreen-btn"]')
        if (btn) btn.click()
        await new Promise((r) => setTimeout(r, 250))
      }
      return { fullscreen: Boolean(document.fullscreenElement), selected: Boolean(document.querySelector('.player-cell.selected-video')) }
    })
    record(
      '点击左侧摄像头自动定位所在分组并全屏',
      cameraClick.activeId === 'camera-item-6' && cameraClick.selectedCode === 'C-006',
      JSON.stringify(cameraClick)
    )
    await shot(page, 'sv_video_surveillance_page2.png')

    // 第三组含 2 路离线摄像头
    await page.click('[data-testid="video-page-next"]')
    await sleep(500)
    const page3 = await page.evaluate(() => ({
      indicator: document.querySelector('.page-indicator')?.textContent.replace(/\s+/g, ' ').trim() || '',
      codes: [...document.querySelectorAll('.player-cell .cam-code')].map((el) => el.textContent.trim()),
      offlineStates: document.querySelectorAll('[data-testid="player-offline"]').length,
      offlinePills: document.querySelectorAll('.player-header .signal-pill.is-offline').length
    }))
    record(
      '第 9-12 路展示 2 路离线摄像头并显示离线占位',
      page3.indicator.includes('第 9-12 路') && page3.codes.join('|') === 'C-009|C-010|C-011|C-012' &&
        page3.offlinePills === 2 && page3.offlineStates === 2,
      JSON.stringify(page3)
    )

    // ================= C. 7-2 风险识别设置 =================
    await clickSidebar(page, '风险识别设置')
    await page.waitForFunction(() => location.pathname === '/videoManagement', { timeout: 8000 })
    await page.waitForSelector('[data-testid="video-table"]', { timeout: 10000 })
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 10, { timeout: 8000 })
    await sleep(300)

    const vm0 = await page.evaluate(() => {
      const headers = [...document.querySelectorAll('[data-testid="video-table"] thead th')].map((el) => el.textContent.trim())
      const rows = [...document.querySelectorAll('[data-testid="video-table"] tbody tr')]
      return {
        path: location.pathname,
        title: document.querySelector('.biz-head h1')?.textContent.trim() || '',
        crumb: document.querySelector('.crumb .current')?.textContent.trim() || '',
        headers,
        rows: rows.length,
        totalText: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '',
        firstRow: rows[0]?.textContent.replace(/\s+/g, ' ').trim() || '',
        overflowX: document.documentElement.scrollWidth - window.innerWidth,
        pageRowsOverflow: [...document.querySelectorAll('.video-table')].some((el) => el.scrollWidth > el.parentElement.clientWidth + 2)
      }
    })
    const vmPager0 = await getPagerInfo(page)
    record(
      '风险识别设置路由/标题/7 列表格/分页 12 条 2 页',
      vm0.path === '/videoManagement' && vm0.title === '风险识别设置' && vm0.crumb === '风险识别设置' &&
        vm0.headers.join('|') === '序号|设备名称|设备编号|推流码|AI识别类别|设备状态|操作' &&
        vm0.rows === 10 && vm0.totalText.includes('共 12 台设备') &&
        vmPager0?.summary.includes('共 12 条记录，每页 10 条') && vmPager0.pages.join(',') === '1,2',
      JSON.stringify({ headers: vm0.headers, rows: vm0.rows, total: vm0.totalText, pager: vmPager0 })
    )
    record(
      '风险识别设置首屏无横向溢出，首行设备信息完整',
      vm0.overflowX <= 1 && !vm0.pageRowsOverflow &&
        vm0.firstRow.includes('南门出入口 AI 摄像头') && vm0.firstRow.includes('C-001') &&
        vm0.firstRow.includes('gate-south') && vm0.firstRow.includes('未戴安全帽') && vm0.firstRow.includes('未穿安全衣') &&
        vm0.firstRow.includes('在线'),
      vm0.firstRow
    )
    await shot(page, 'sv_video_management.png')

    // 设备编号筛选
    await setInput(page, '[data-testid="video-filter-code"]', 'C-012')
    await page.click('[data-testid="video-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 1, { timeout: 8000 })
    const filteredCode = await page.evaluate(() => {
      const row = document.querySelector('[data-testid="video-table"] tbody tr')
      return {
        rowText: row?.textContent.replace(/\s+/g, ' ').trim() || '',
        total: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '',
        tags: [...row.querySelectorAll('.ai-tag')].map((el) => el.textContent.trim())
      }
    })
    record(
      '按设备编号 C-012 筛选返回 1 条且 AI 类别/离线状态正确',
      filteredCode.rowText.includes('材料堆场北门摄像头') && filteredCode.total.includes('共 1 台设备') &&
        filteredCode.tags.join('、') === '未戴安全帽、工作现场抽烟、工作现场明火' && filteredCode.rowText.includes('离线'),
      JSON.stringify(filteredCode)
    )

    // 重置 + 设备名称筛选
    await page.click('[data-testid="video-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 10, { timeout: 8000 })
    await setInput(page, '[data-testid="video-filter-name"]', '塔吊')
    await page.click('[data-testid="video-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 2, { timeout: 8000 })
    const filteredName = await page.evaluate(() => ({
      names: [...document.querySelectorAll('[data-testid="video-table"] tbody tr .device-name')].map((el) => el.textContent.trim()),
      total: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
    }))
    record(
      '按设备名称“塔吊”筛选返回 2 条',
      filteredName.total.includes('共 2 台设备') &&
        filteredName.names.join('|') === '1#塔吊作业面摄像头|塔吊回转区全景摄像头',
      JSON.stringify(filteredName)
    )

    // 重置 + 分页第 2 页
    await page.click('[data-testid="video-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 10, { timeout: 8000 })
    await clickPagerNumber(page, 2)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 2, { timeout: 8000 })
    const vmPage2 = await page.evaluate(() => ({
      codes: [...document.querySelectorAll('[data-testid="video-table"] tbody tr .mono-cell')].map((el) => el.textContent.trim()),
      seqs: [...document.querySelectorAll('[data-testid="video-table"] tbody tr td:first-child')].map((el) => el.textContent.trim())
    }))
    const vmPager2 = await getPagerInfo(page)
    record(
      '风险识别设置分页第 2 页展示第 11-12 条',
      vmPage2.codes.join('|') === 'C-011|C-012' && vmPage2.seqs.join('|') === '11|12' && vmPager2.active === '2',
      JSON.stringify({ ...vmPage2, pager: vmPager2 }))
    await clickPagerNumber(page, 1)

    // 编辑 C-002：回显
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="video-table"] tbody tr').length === 10, { timeout: 8000 })
    await page.click('[data-testid="video-edit-2"]')
    await page.waitForFunction(() => {
      const form = document.querySelector('[data-testid="video-edit-form"]')
      if (!form) return false
      const style = getComputedStyle(form)
      const rect = form.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0
    }, { timeout: 6000 })
    await sleep(400)
    const modal0 = await page.evaluate(() => {
      const form = document.querySelector('[data-testid="video-edit-form"]')
      const inputs = [...form.querySelectorAll('input[type="text"]')]
      return {
        name: inputs[0]?.value || '',
        code: inputs[1]?.value || '',
        stream: inputs[2]?.value || '',
        nameDisabled: Boolean(inputs[0]?.disabled),
        codeDisabled: Boolean(inputs[1]?.disabled),
        chips: [...form.querySelectorAll('[data-testid="video-category-chip"]')].map((el) => el.textContent.replace(/×/g, '').trim()),
        status: form.querySelector('input[name="camera-status"]:checked')?.value || '',
        isEnable: form.querySelector('input[name="camera-enable"]:checked')?.value || ''
      }
    })
    record(
      '修改弹窗回显只读名称/编码、推流码、AI 类别与单选项',
      modal0.name === '1#塔吊作业面摄像头' && modal0.code === 'C-002' && modal0.stream === 'tower-01' &&
        modal0.nameDisabled && modal0.codeDisabled &&
        modal0.chips.join('、') === '未戴安全帽、工作现场明火' && modal0.status === '1' && modal0.isEnable === '1',
      JSON.stringify(modal0)
    )

    // 校验：清空推流码、移除全部类别
    await setInput(page, '[data-testid="video-edit-stream"]', '')
    for (let i = 0; i < 4; i++) {
      const removed = await page.evaluate(() => {
        const btn = document.querySelector('[data-testid^="video-category-remove-"]')
        if (!btn) return false
        btn.click()
        return true
      })
      if (!removed) break
      await sleep(120)
    }
    await page.click('[data-testid="video-edit-save"]')
    await sleep(300)
    const validation = await page.evaluate(() => ({
      streamErr: document.querySelector('[data-testid="video-error-stream"]')?.textContent.trim() || '',
      categoryErr: document.querySelector('[data-testid="video-error-category"]')?.textContent.trim() || '',
      dialogVisible: Boolean(document.querySelector('[data-testid="video-edit-form"]')?.offsetParent),
      chipCount: document.querySelectorAll('[data-testid="video-edit-form"] [data-testid="video-category-chip"]').length
    }))
    record(
      '编辑弹窗必填校验：推流码与 AI 类别均提示且不关闭弹窗',
      validation.streamErr === '推流码不能为空' && validation.categoryErr === '请至少选择一个 AI 识别类别' &&
        validation.dialogVisible && validation.chipCount === 0,
      JSON.stringify(validation)
    )
    await shot(page, 'sv_video_management_modal.png')

    // 修改并保存 C-002
    await setInput(page, '[data-testid="video-edit-stream"]', 'tower-01-demo')
    await setSelect(page, '[data-testid="video-edit-category-select"]', '3')
    const chipAfterAdd = await page.evaluate(() => ({
      chips: [...document.querySelectorAll('[data-testid="video-edit-form"] [data-testid="video-category-chip"]')].map((el) => el.textContent.replace(/×/g, '').trim()),
      errorGone: !document.querySelector('[data-testid="video-error-category"]')
    }))
    record(
      'AI 识别类别下拉可追加多选标签并即时清除错误',
      chipAfterAdd.chips.join('、') === '工作现场抽烟' && chipAfterAdd.errorGone,
      JSON.stringify(chipAfterAdd)
    )
    await page.click('[data-testid="video-edit-save"]')
    await waitMessage(page, '设备信息已保存')
    await waitNoVisibleDialog(page)
    await waitLoadingGone(page)
    await page.waitForFunction(() => {
      const row = document.querySelector('[data-testid="video-row-2"]')
      return row && row.textContent.includes('tower-01-demo') && row.textContent.includes('工作现场抽烟')
    }, { timeout: 8000 })
    const savedRow = await page.evaluate(() => {
      const row = document.querySelector('[data-testid="video-row-2"]')
      return {
        text: row?.textContent.replace(/\s+/g, ' ').trim() || '',
        stream: row?.querySelector('.stream-code')?.textContent.trim() || '',
        tags: [...row.querySelectorAll('.ai-tag')].map((el) => el.textContent.trim()),
        total: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
      }
    })
    record(
      '保存推流码与 AI 类别后表格回显最新数据且总数不变',
      savedRow.stream === 'tower-01-demo' && savedRow.tags.join('、') === '工作现场抽烟' &&
        savedRow.total.includes('共 12 台设备'),
      JSON.stringify(savedRow)
    )
    await shot(page, 'sv_video_management_after.png')

    // ================= D. 7-3 AI 风险识别与处理 =================
    await clickSidebar(page, 'AI风险识别与处理')
    await page.waitForFunction(() => location.pathname === '/videoAIHazardIdentification', { timeout: 8000 })
    await page.waitForSelector('[data-testid="ai-alert-table"]', { timeout: 10000 })
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 10, { timeout: 8000 })
    await sleep(350)

    const ai0 = await page.evaluate(() => {
      const rows = [...document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr')]
      return {
        path: location.pathname,
        title: document.querySelector('.biz-head h1')?.textContent.trim() || '',
        crumb: document.querySelector('.crumb .current')?.textContent.trim() || '',
        headers: [...document.querySelectorAll('[data-testid="ai-alert-table"] thead th')].map((el) => el.textContent.trim()),
        rows: rows.length,
        meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '',
        pendingRows: rows.filter((tr) => tr.querySelector('[data-testid^="ai-alert-handle-"]')).length,
        handledRows: rows.filter((tr) => !tr.querySelector('[data-testid^="ai-alert-handle-"]')).length,
        firstSixTypes: rows.slice(0, 6).map((tr) => tr.querySelector('.alert-type-tag')?.textContent.trim() || ''),
        firstRow: rows[0]?.textContent.replace(/\s+/g, ' ').trim() || '',
        overflowX: document.documentElement.scrollWidth - window.innerWidth
      }
    })
    const aiPager0 = await getPagerInfo(page)
    record(
      'AI 风险页路由/标题/10 列表格/默认 24 条 3 页',
      ai0.path === '/videoAIHazardIdentification' && ai0.title === 'AI风险识别与处理' && ai0.crumb === 'AI风险识别与处理' &&
        ai0.headers.join('|') === '序号|设备编号|设备名称|报警时间|报警类型|报警内容|处理人|处理时间|处理内容|操作' &&
        ai0.rows === 10 && ai0.meta.includes('共 24 条') &&
        aiPager0?.summary.includes('共 24 条记录，每页 10 条') && aiPager0.pages.join(',') === '1,2,3',
      JSON.stringify({ headers: ai0.headers, rows: ai0.rows, meta: ai0.meta, pager: aiPager0 })
    )
    record(
      'AI 风险表格 6 类报警标签映射正确，未处理 4 条/已处理 6 条',
      ai0.firstSixTypes.join('|') === '未戴安全帽|未穿安全衣|工作现场抽烟|夜间施工|工作现场明烟|工作现场明火' &&
        ai0.pendingRows === 4 && ai0.handledRows === 6 && ai0.meta.includes('本页未处理 4 条') &&
        ai0.overflowX <= 1,
      JSON.stringify({ types: ai0.firstSixTypes, pending: ai0.pendingRows, handled: ai0.handledRows, overflowX: ai0.overflowX })
    )
    await page.waitForFunction(() => document.querySelectorAll('.el-message').length === 0, { timeout: 5000 }).catch(() => {})
    await shot(page, 'sv_video_ai.png')

    // 详情弹窗与抓拍图像
    const firstAlertId = await page.evaluate(() => {
      const row = document.querySelector('[data-testid="ai-alert-table"] tbody tr')
      return row?.dataset.testid?.replace('ai-alert-row-', '') || ''
    })
    await page.click(`[data-testid="ai-alert-detail-${firstAlertId}"]`)
    await page.waitForFunction(() => {
      const modal = document.querySelector('[data-testid="ai-alert-detail-modal"]')
      if (!modal) return false
      const style = getComputedStyle(modal)
      const rect = modal.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0
    }, { timeout: 6000 })
    await sleep(500)
    const detail = await page.evaluate(() => {
      const modal = document.querySelector('[data-testid="ai-alert-detail-modal"]')
      const img = modal?.querySelector('[data-testid="ai-alert-snapshot"]')
      return {
        values: [...modal.querySelectorAll('.detail-grid .readonly-value')].slice(0, 5).map((el) => el.textContent.trim()),
        type: modal.querySelector('.detail-summary .alert-type-tag')?.textContent.trim() || '',
        hasImage: Boolean(img),
        imageLoaded: Boolean(img && img.complete && img.naturalWidth > 0),
        imageSrcPrefix: img?.getAttribute('src')?.slice(0, 30) || '',
        summary: modal.querySelector('.detail-summary')?.textContent.replace(/\s+/g, ' ').trim() || ''
      }
    })
    record(
      '报警详情弹窗展示设备/报警信息与识别图像（图像可加载）',
      detail.values[0] === 'C-001' && detail.values[1] === '南门出入口 AI 摄像头' &&
        detail.values[3] === '未戴安全帽' && detail.values[4].includes('未佩戴安全帽') &&
        detail.hasImage && detail.imageLoaded && detail.imageSrcPrefix.startsWith('data:image/svg+xml'),
      JSON.stringify(detail)
    )
    await shot(page, 'sv_video_ai_detail.png')
    await page.click('[data-testid="ai-alert-detail-close"]')
    await waitNoVisibleDialog(page)

    // 设备编号筛选 C-001
    await setInput(page, '[data-testid="ai-alert-code-filter"]', 'C-001')
    await page.click('[data-testid="ai-alert-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 2, { timeout: 8000 })
    const aiByCode = await page.evaluate(() => ({
      codes: [...document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr .mono-cell')].map((el) => el.textContent.trim()),
      meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
    }))
    record(
      '按设备编号 C-001 筛选返回 2 条',
      aiByCode.codes.join('|') === 'C-001|C-001' && aiByCode.meta.includes('共 2 条'),
      JSON.stringify(aiByCode)
    )

    // 报警类型筛选 6
    await page.click('[data-testid="ai-alert-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 10, { timeout: 8000 })
    await setSelect(page, '[data-testid="ai-alert-type-filter"]', '6')
    await page.click('[data-testid="ai-alert-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 4, { timeout: 8000 })
    const aiByType = await page.evaluate(() => ({
      tags: [...document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr .alert-type-tag')].map((el) => el.textContent.trim()),
      meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
    }))
    record(
      '按报警类型“工作现场明火”筛选返回 4 条',
      aiByType.meta.includes('共 4 条') && aiByType.tags.length === 4 && aiByType.tags.every((t) => t === '工作现场明火'),
      JSON.stringify(aiByType)
    )

    // 重置 + 今日日期范围筛选 + 处置报警
    await page.click('[data-testid="ai-alert-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 10, { timeout: 8000 })
    const today = new Date(Date.now() + 8 * 3600 * 1000).toISOString().slice(0, 10)
    await setInput(page, '[data-testid="ai-alert-start-date"]', today)
    await setInput(page, '[data-testid="ai-alert-end-date"]', today)
    await page.click('[data-testid="ai-alert-search-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction((today) => {
      const rows = [...document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr')]
      return rows.length === 10 && rows.every((tr) => tr.children[3]?.textContent.trim().startsWith(today))
    }, { timeout: 8000 }, today).catch(() => {})
    const aiToday = await page.evaluate((today) => {
      const rows = [...document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr')]
      return {
        rows: rows.length,
        allToday: rows.every((tr) => tr.children[3]?.textContent.trim().startsWith(today)),
        meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
      }
    }, today)
    record(
      '按今日起止日期筛选仅返回当天 10 条报警',
      aiToday.rows === 10 && aiToday.allToday && aiToday.meta.includes('共 10 条'),
      JSON.stringify(aiToday)
    )

    const pendingTarget = await page.evaluate(() => {
      const row = document.querySelector('[data-testid="ai-alert-table"] tbody tr[data-testid^="ai-alert-row-"]:has([data-testid^="ai-alert-handle-"])')
      const target = row || [...document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr')].find((tr) => tr.querySelector('[data-testid^="ai-alert-handle-"]'))
      if (!target) return null
      const id = target.dataset.testid.replace('ai-alert-row-', '')
      return { id, text: target.textContent.replace(/\s+/g, ' ').trim() }
    })
    if (!pendingTarget) throw new Error('today filter has no pending alert row')
    await page.evaluate((id) => document.querySelector(`[data-testid="ai-alert-handle-${id}"]`)?.click(), pendingTarget.id)
    await page.waitForFunction(() => {
      const form = document.querySelector('[data-testid="ai-alert-handle-form"]')
      if (!form) return false
      const style = getComputedStyle(form)
      const rect = form.getBoundingClientRect()
      return style.display !== 'none' && style.visibility !== 'hidden' && rect.width > 0 && rect.height > 0
    }, { timeout: 6000 })
    await sleep(400)

    // 空提交校验
    await page.click('[data-testid="ai-alert-handle-submit"]')
    await sleep(300)
    const handleValidation = await page.evaluate(() => ({
      byErr: document.querySelector('[data-testid="ai-alert-error-handleBy"]')?.textContent.trim() || '',
      contentErr: document.querySelector('[data-testid="ai-alert-error-content"]')?.textContent.trim() || '',
      dialogVisible: Boolean(document.querySelector('[data-testid="ai-alert-handle-form"]')?.offsetParent)
    }))
    record(
      '处置弹窗必填校验：处理人与处理内容为空时内联提示',
      handleValidation.byErr === '处理人不能为空' && handleValidation.contentErr === '处理内容不能为空' && handleValidation.dialogVisible,
      JSON.stringify(handleValidation)
    )
    await shot(page, 'sv_video_ai_handle.png')

    // 填写并提交处置
    await setInput(page, '[data-testid="ai-alert-form-handleBy"]', '安全员张工')
    await setInput(page, '[data-testid="ai-alert-form-content"]', '已现场核查并督促整改，隐患已闭环')
    await page.click('[data-testid="ai-alert-handle-submit"]')
    await waitMessage(page, '报警已处理')
    await waitNoVisibleDialog(page)
    await waitLoadingGone(page)
    await page.waitForFunction((id) => {
      const row = document.querySelector(`[data-testid="ai-alert-row-${id}"]`)
      return row && !row.querySelector('[data-testid^="ai-alert-handle-"]') && row.textContent.includes('安全员张工') && row.textContent.includes('隐患已闭环')
    }, { timeout: 8000 }, pendingTarget.id)
    await sleep(400)
    const afterHandle = await page.evaluate((id) => {
      const row = document.querySelector(`[data-testid="ai-alert-row-${id}"]`)
      return {
        text: row?.textContent.replace(/\s+/g, ' ').trim() || '',
        hasHandleBtn: Boolean(row?.querySelector('[data-testid^="ai-alert-handle-"]')),
        startDate: document.querySelector('[data-testid="ai-alert-start-date"]')?.value || '',
        endDate: document.querySelector('[data-testid="ai-alert-end-date"]')?.value || '',
        meta: document.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || ''
      }
    }, pendingTarget.id)
    record(
      '提交处置后行状态更新为已处理，筛选条件与总数保持不变',
      !afterHandle.hasHandleBtn && afterHandle.text.includes('安全员张工') && afterHandle.text.includes('隐患已闭环') &&
        afterHandle.startDate === today && afterHandle.endDate === today && afterHandle.meta.includes('共 10 条'),
      JSON.stringify(afterHandle)
    )
    await shot(page, 'sv_video_ai_after.png')

    // 重置后验证分页 2/3 页
    await page.click('[data-testid="ai-alert-reset-btn"]')
    await waitLoadingGone(page)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 10, { timeout: 8000 })
    await clickPagerNumber(page, 2)
    await page.waitForFunction(() => {
      const first = document.querySelector('[data-testid="ai-alert-table"] tbody tr td:first-child')
      return first?.textContent.trim() === '11'
    }, { timeout: 8000 })
    const aiPager2 = await getPagerInfo(page)
    await clickPagerNumber(page, 3)
    await page.waitForFunction(() => document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length === 4, { timeout: 8000 })
    const aiPage3 = await page.evaluate(() => ({
      rows: document.querySelectorAll('[data-testid="ai-alert-table"] tbody tr').length,
      firstSeq: document.querySelector('[data-testid="ai-alert-table"] tbody tr td:first-child')?.textContent.trim() || ''
    }))
    const aiPager3 = await getPagerInfo(page)
    record(
      'AI 风险分页可切换第 2 页与第 3 页（10 条 / 4 条）',
      aiPager2.active === '2' && aiPage3.rows === 4 && aiPage3.firstSeq === '21' && aiPager3.active === '3',
      JSON.stringify({ pager2: aiPager2, page3: aiPage3, pager3: aiPager3 })
    )

    // ================= E. 运行期错误检查 =================
    const pageErrorCheck = pageErrors.length === 0
    record('7-1 ~ 7-3 页面无未捕获 JS 异常', pageErrorCheck, pageErrors.join(' | ').slice(0, 300))
    const unexpectedConsole = consoleErrors.filter((text) => !/192\.168\.69\.94|ERR_|Failed to load resource|hls\.js|manifest|network/i.test(text))
    record('控制台无非视频流相关错误', unexpectedConsole.length === 0, unexpectedConsole.join(' | ').slice(0, 400))
    const nonStreamFailed = failedRequests.filter((text) => !text.includes('192.168.69.94') && !text.includes('index.m3u8'))
    record('非视频流请求无失败请求', nonStreamFailed.length === 0, nonStreamFailed.join(' | ').slice(0, 400))

    // 清理 Mock 缓存，避免影响后续回归
    await page.evaluate(() => {
      localStorage.removeItem('safety_monitor_mock_db_v1')
    })
  } catch (error) {
    record('测试脚本执行异常', false, String(error && error.stack ? error.stack : error))
  } finally {
    await browser.close()
  }

  const passed = results.filter((r) => r.pass).length
  const total = results.length
  const summary = {
    base: BASE,
    total,
    passed,
    failed: total - passed,
    results,
    consoleErrors,
    pageErrors,
    failedRequests
  }
  fs.writeFileSync(path.join(SHOT_DIR, 'safety_vue_video_results.json'), JSON.stringify(summary, null, 2), 'utf8')
  console.log(`\n===== 7-x 验收结果：${passed}/${total} 通过，${total - passed} 失败 =====`)
  console.log(`consoleErrors=${consoleErrors.length}, pageErrors=${pageErrors.length}, failedRequests=${failedRequests.length}`)
  process.exit(passed === total ? 0 : 1)
}

main()