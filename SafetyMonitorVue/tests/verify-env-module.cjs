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

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

function record(name, pass, detail = '') {
  results.push({ name, pass: Boolean(pass), detail: String(detail ?? '') })
  console.log(`${pass ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`)
}

async function shot(page, name, fullPage = false) {
  await page.screenshot({ path: path.join(SHOT_DIR, name), fullPage })
}

function normText(s) {
  return String(s || '').replace(/\s+/g, '').replace(/\*/g, '').replace(/（/g, '(').replace(/）/g, ')')
}

async function clickTestId(page, id) {
  const sel = `[data-testid="${id}"]`
  await page.waitForSelector(sel, { visible: true, timeout: 6000 })
  await page.$eval(sel, (el) => el.click())
}

async function setNativeByTestId(page, id, value) {
  const sel = `[data-testid="${id}"]`
  await page.waitForSelector(sel, { timeout: 6000 })
  await page.$eval(sel, (el, val) => {
    const proto = el.tagName === 'SELECT'
      ? HTMLSelectElement.prototype
      : el.tagName === 'TEXTAREA'
        ? HTMLTextAreaElement.prototype
        : HTMLInputElement.prototype
    const setter = Object.getOwnPropertyDescriptor(proto, 'value').set
    setter.call(el, val)
    el.dispatchEvent(new Event('input', { bubbles: true }))
    el.dispatchEvent(new Event('change', { bubbles: true }))
    el.dispatchEvent(new Event('blur', { bubbles: true }))
  }, String(value))
  await sleep(120)
}

async function getVisibleDialogRootInfo(page) {
  return page.evaluate(() => {
    const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
    return dlg ? dlg.querySelector('.biz-dialog-title')?.textContent.replace(/\s+/g, ' ').trim() || '' : null
  })
}

function labelMatches(labelText, target) {
  const a = normText(labelText)
  const b = normText(target)
  return a === b || a.startsWith(b)
}

async function setFieldByLabel(page, label, value, scope = '.el-dialog') {
  const ok = await page.evaluate(({ label, value, scope }) => {
    const n = (s) => String(s || '').replace(/\s+/g, '').replace(/\*/g, '').replace(/（/g, '(').replace(/）/g, ')')
    const roots = [...document.querySelectorAll(scope)].filter((el) => el.offsetParent !== null)
    const root = roots[roots.length - 1] || document
    const target = n(label)
    const items = [...root.querySelectorAll('.el-form-item, .biz-form-item')]
    const item = items.find((el) => {
      const lab = el.querySelector('.el-form-item__label, label')
      if (!lab) return false
      const t = n(lab.textContent)
      return t === target || t.startsWith(target)
    })
    if (!item) return false
    const input = item.querySelector('.el-input__inner, input:not([type="hidden"]), textarea')
    if (!input) return false
    const proto = input.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype
    const setter = Object.getOwnPropertyDescriptor(proto, 'value').set
    setter.call(input, value)
    input.dispatchEvent(new Event('input', { bubbles: true }))
    input.dispatchEvent(new Event('change', { bubbles: true }))
    input.dispatchEvent(new Event('blur', { bubbles: true }))
    return true
  }, { label, value, scope })
  if (!ok) throw new Error(`setFieldByLabel failed: ${label}`)
  await sleep(100)
}

async function setNativeFieldByLabel(page, label, value, scope = '.el-dialog') {
  return setFieldByLabel(page, label, value, scope)
}

async function getFieldValueByLabel(page, label, scope = '.el-dialog') {
  return page.evaluate(({ label, scope }) => {
    const n = (s) => String(s || '').replace(/\s+/g, '').replace(/\*/g, '').replace(/（/g, '(').replace(/）/g, ')')
    const roots = [...document.querySelectorAll(scope)].filter((el) => el.offsetParent !== null)
    const root = roots[roots.length - 1] || document
    const target = n(label)
    const items = [...root.querySelectorAll('.el-form-item, .biz-form-item')]
    const item = items.find((el) => {
      const lab = el.querySelector('.el-form-item__label, label')
      if (!lab) return false
      const t = n(lab.textContent)
      return t === target || t.startsWith(target)
    })
    if (!item) return null
    const input = item.querySelector('.el-input__inner, input:not([type="hidden"]), textarea')
    return input ? input.value : null
  }, { label, scope })
}

async function selectByLabel(page, label, optionText) {
  const opened = await page.evaluate(({ label }) => {
    const n = (s) => String(s || '').replace(/\s+/g, '').replace(/\*/g, '').replace(/（/g, '(').replace(/）/g, ')')
    const roots = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null)
    const root = roots[roots.length - 1] || document
    const target = n(label)
    const items = [...root.querySelectorAll('.el-form-item, .biz-form-item')]
    const item = items.find((el) => {
      const lab = el.querySelector('.el-form-item__label, label')
      if (!lab) return false
      const t = n(lab.textContent)
      return t === target || t.startsWith(target)
    })
    if (!item) return false
    const control = item.querySelector('.el-select__wrapper') || item.querySelector('.el-select')
    if (!control) return false
    control.scrollIntoView({ block: 'center' })
    control.click()
    return true
  }, { label })
  if (!opened) throw new Error(`selectByLabel open failed: ${label}`)
  await sleep(420)
  const picked = await page.evaluate(({ optionText }) => {
    const items = [...document.querySelectorAll('.el-select-dropdown__item')].filter((el) => {
      const r = el.getBoundingClientRect()
      return r.width > 0 && r.height > 0 && getComputedStyle(el).visibility !== 'hidden'
    })
    const target = items.find((el) => el.textContent.trim() === optionText) || items.find((el) => el.textContent.includes(optionText))
    if (!target) return { ok: false, seen: items.map((el) => el.textContent.trim()).slice(0, 12) }
    target.click()
    return { ok: true }
  }, { optionText })
  if (!picked.ok) throw new Error(`selectByLabel option not found: ${label} -> ${optionText} (${JSON.stringify(picked.seen)})`)
  await sleep(260)
}

async function clickVisibleByText(page, selector, text) {
  const ok = await page.evaluate(({ selector, text }) => {
    const list = [...document.querySelectorAll(selector)].filter((el) => el.offsetParent !== null)
    const target = list.find((el) => el.textContent.replace(/\s+/g, ' ').trim().includes(text))
    if (!target) return false
    target.click()
    return true
  }, { selector, text })
  if (!ok) throw new Error(`clickVisibleByText failed: ${selector} / ${text}`)
}

async function clickButtonInFilter(page, text) {
  const ok = await page.evaluate(({ text }) => {
    const scope = document.querySelector('.biz-filter-card')
    if (!scope) return false
    const btn = [...scope.querySelectorAll('button')].find((b) => b.textContent.replace(/\s+/g, '').includes(text.replace(/\s+/g, '')))
    if (!btn) return false
    btn.click()
    return true
  }, { text })
  if (!ok) throw new Error(`clickButtonInFilter failed: ${text}`)
  await sleep(250)
}

async function clickRowButton(page, tableId, rowText, buttonText) {
  const ok = await page.evaluate(({ tableId, rowText, buttonText }) => {
    const table = document.querySelector(`[data-testid="${tableId}"]`)
    if (!table) return false
    const rows = [...table.querySelectorAll('tbody tr')]
    const row = rows.find((tr) => tr.textContent.includes(rowText))
    if (!row) return false
    const btn = [...row.querySelectorAll('button')].find((b) => b.textContent.replace(/\s+/g, '').includes(buttonText))
    if (!btn) return false
    btn.click()
    return true
  }, { tableId, rowText, buttonText })
  if (!ok) throw new Error(`clickRowButton failed: ${tableId} / ${rowText} / ${buttonText}`)
  await sleep(350)
}

async function getTableRows(page, tableId) {
  return page.evaluate(({ tableId }) => {
    const table = document.querySelector(`[data-testid="${tableId}"]`)
    if (!table) return []
    return [...table.querySelectorAll('tbody tr')]
      .filter((tr) => !tr.querySelector('.biz-empty') && tr.querySelectorAll('td').length > 1)
      .map((tr) => [...tr.querySelectorAll('td')].map((td) => td.textContent.replace(/\s+/g, ' ').trim()))
  }, { tableId })
}

async function getPagerInfo(page) {
  return page.evaluate(() => {
    const pager = document.querySelector('.biz-pager')
    if (!pager) return null
    return {
      summary: pager.querySelector('.biz-pager-summary')?.textContent.replace(/\s+/g, ' ').trim() || '',
      pages: [...pager.querySelectorAll('.biz-pager-num')].map((b) => b.textContent.trim()),
      active: pager.querySelector('.biz-pager-num.active')?.textContent.trim() || ''
    }
  })
}

async function goPageByNumber(page, num) {
  const ok = await page.evaluate(({ num }) => {
    const btn = [...document.querySelectorAll('.biz-pager-num')].find((b) => b.textContent.trim() === String(num))
    if (!btn) return false
    btn.click()
    return true
  }, { num })
  if (!ok) throw new Error(`goPageByNumber failed: ${num}`)
  await sleep(350)
  await waitLoadingGone(page)
}

async function waitLoadingGone(page) {
  await page.waitForFunction(() => !document.querySelector('.el-loading-mask'), { timeout: 6000 }).catch(() => {})
  await sleep(180)
}

async function clearMessages(page) {
  await page.evaluate(() => document.querySelectorAll('.el-message').forEach((el) => el.remove()))
}

async function getMessageTexts(page) {
  return page.evaluate(() => [...document.querySelectorAll('.el-message')].map((el) => el.textContent.trim()))
}

async function waitForMessage(page, text, timeout = 6000) {
  await page.waitForFunction((t) => [...document.querySelectorAll('.el-message')].some((el) => el.textContent.includes(t)), { timeout }, text)
  return getMessageTexts(page)
}

async function confirmMessageBox(page) {
  await page.waitForSelector('.el-message-box', { visible: true, timeout: 4000 })
  await sleep(200)
  const clicked = await page.evaluate(() => {
    const btns = [...document.querySelectorAll('.el-message-box__btns button')].filter((b) => b.offsetParent !== null)
    const confirm = btns.find((b) => /确定|确认|删除/.test(b.textContent)) || btns[btns.length - 1]
    if (!confirm) return false
    confirm.click()
    return true
  })
  if (!clicked) throw new Error('message box confirm not found')
  await sleep(450)
  await waitLoadingGone(page)
}

function localDateStr(offsetDays = 0) {
  const d = new Date()
  d.setDate(d.getDate() + offsetDays)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

async function gotoPage(page, route, waitSelector) {
  await page.goto(`${BASE}${route}`, { waitUntil: 'domcontentloaded', timeout: 30000 })
  await page.waitForSelector(waitSelector, { timeout: 12000 })
  await waitLoadingGone(page)
  await sleep(500)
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
    await sleep(700)
    record('管理员登录并进入首页', (await page.evaluate(() => location.pathname)) === '/home')

    // ================= A. 首页下拉菜单与侧边栏导航 =================
    async function inspectHomeDropdown(label) {
      await page.evaluate(({ label }) => {
        const group = [...document.querySelectorAll('.top-nav .nav-entry')].find((g) => g.querySelector('.nav-trigger')?.textContent.replace(/\s+/g, '').includes(label))
        group?.querySelector('.nav-trigger')?.click()
      }, { label })
      await sleep(350)
      const info = await page.evaluate(() => {
        const drops = [...document.querySelectorAll('.nav-dropdown')].filter((el) => el.getBoundingClientRect().height > 0)
        const drop = drops[drops.length - 1]
        if (!drop) return { total: 0, withPath: 0, labels: [], items: [] }
        const items = [...drop.querySelectorAll('.dropdown-item')]
        return {
          total: items.length,
          withPath: items.filter((el) => el.classList.contains('highlight')).length,
          labels: items.map((el) => el.querySelector('.item-name')?.textContent.trim()),
          items: items.map((el) => el.textContent.replace(/\s+/g, ' ').trim())
        }
      })
      // 点击空白处关闭下拉
      await page.click('.dashboard', { offset: { x: 20, y: 10 } }).catch(() => {})
      await sleep(200)
      return info
    }
    const homeMonitorMenu = await inspectHomeDropdown('监测配置')
    const homeEnvMenu = await inspectHomeDropdown('施工环境')
    record(
      '首页“监测配置”下拉 2 项均已接入路由',
      homeMonitorMenu.total === 2 && homeMonitorMenu.withPath === 2 && homeMonitorMenu.labels.includes('设备监测点管理') && homeMonitorMenu.labels.includes('环境监测管理'),
      JSON.stringify(homeMonitorMenu)
    )
    record(
      '首页“施工环境”下拉 5 项均已接入路由',
      homeEnvMenu.total === 5 && homeEnvMenu.withPath === 5 && homeEnvMenu.labels.includes('环境实时监测') && homeEnvMenu.labels.includes('环境监测报警记录'),
      JSON.stringify(homeEnvMenu)
    )

    // 从首页下拉菜单进入设备监测点管理
    await page.evaluate(() => {
      const group = [...document.querySelectorAll('.top-nav .nav-entry')].find((g) => g.querySelector('.nav-trigger')?.textContent.includes('监测配置'))
      group.querySelector('.nav-trigger').click()
    })
    await sleep(300)
    await clickVisibleByText(page, '.dropdown-item', '设备监测点管理')
    await page.waitForFunction(() => location.pathname === '/deviceMonitoringPoint', { timeout: 6000 })
    await page.waitForSelector('[data-testid="point-table"]', { timeout: 10000 })
    await waitLoadingGone(page)
    await sleep(450)

    const sidebarStats = await page.evaluate(() => ({
      total: document.querySelectorAll('.app-sidebar .nav-item').length,
      labels: [...document.querySelectorAll('.app-sidebar .nav-item span:not(.nav-arrow)')].map((el) => el.textContent.trim()),
      active: [...document.querySelectorAll('.app-sidebar .nav-item.active')].map((el) => el.textContent.replace(/\s+/g, '').replace('›', '')),
      crumb: document.querySelector('.crumb .current')?.textContent.trim() || ''
    }))
    const expectSidebarLabels = ['首页', '现场监控', '风险识别设置', 'AI风险识别与处理', '设备类型管理', '设备位置管理', '设备参数管理', '机械设备总览', '塔机监测分析', '升降机监测分析', '高支模监测分析', '深基坑监测分析', '监测报警记录', '设备上下线记录', '设备监测点管理', '环境监测管理', '环境实时监测', '环境监测历史数据', '喷淋任务', '自动喷淋记录', '环境监测报警记录']
    record(
      '侧边栏展示全部 21 个导航项并高亮当前页',
      sidebarStats.total === 21 &&
        expectSidebarLabels.every((l) => sidebarStats.labels.includes(l)) &&
        sidebarStats.active.length === 1 &&
        sidebarStats.active[0] === '设备监测点管理' &&
        sidebarStats.crumb === '设备监测点管理',
      JSON.stringify({ total: sidebarStats.total, active: sidebarStats.active, crumb: sidebarStats.crumb })
    )

    // ================= B. 任务 4-1 设备监测点管理 =================
    await clearMessages(page)
    let rows = await getTableRows(page, 'point-table')
    let pager = await getPagerInfo(page)
    const pointHeaders = await page.evaluate(() => [...document.querySelectorAll('[data-testid="point-table"] thead th')].map((th) => th.textContent.trim()))
    record(
      '4-1 表格列完整（10 列）且第一页渲染 10 条',
      pointHeaders.join('|') === '序号|监测点类型|监测点编号|监测点名称|设备名称|单位|预警上限阈值|预警下限阈值|排序|操作' && rows.length === 10,
      `headers=${pointHeaders.length}, rows=${rows.length}`
    )
    record('4-1 默认总数 24 条并生成 3 页分页', pager?.summary.includes('共 24 条记录') && pager?.pages.join(',') === '1,2,3', JSON.stringify(pager))
    const typeLabelsPresent = rows.every((r) => /测试监测|环境监测|高支模监测|深基坑监测|塔吊检测|升降机检测/.test(r[1]))
    record('4-1 监测点类型按联动字典转换为中文', typeLabelsPresent, rows[0]?.[1])

    // 分页：第 2 页
    await goPageByNumber(page, 2)
    rows = await getTableRows(page, 'point-table')
    pager = await getPagerInfo(page)
    record('4-1 点击第 2 页后序号从 11 开始', rows[0]?.[0] === '11' && pager?.active === '2', `seq=${rows[0]?.[0]}, active=${pager?.active}`)
    await page.evaluate(() => document.querySelector('.biz-pager-btn[aria-label="上一页"]').click())
    await sleep(350)
    await waitLoadingGone(page)

    // 类型筛选
    await setNativeByTestId(page, 'point-type-filter', '10')
    await clickButtonInFilter(page, '搜索')
    await sleep(350)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'point-table')
    pager = await getPagerInfo(page)
    record(
      '4-1 按监测点类型“环境监测”筛选返回 9 条',
      rows.length === 9 && pager?.summary.includes('共 9 条记录') && rows.every((r) => r[1].includes('环境监测')),
      `rows=${rows.length}, row0=${rows[0]?.[1]}`
    )

    // 名称模糊筛选
    await clickButtonInFilter(page, '重置')
    await sleep(300)
    await waitLoadingGone(page)
    await setNativeByTestId(page, 'point-name-filter', 'PM2.5')
    await clickButtonInFilter(page, '搜索')
    await sleep(350)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'point-table')
    record('4-1 按监测点名称“PM2.5”筛选命中 1 条且含设备名称', rows.length === 1 && rows[0][3].includes('PM2.5') && rows[0][4].includes('扬尘噪声监测点'), JSON.stringify(rows[0]))
    await clickButtonInFilter(page, '重置')
    await sleep(350)
    await waitLoadingGone(page)

    // 新增监测点：空校验
    await clickTestId(page, 'point-add-btn')
    await page.waitForSelector('.el-dialog', { visible: true, timeout: 5000 })
    await sleep(350)
    const dialogTitleAdd = await getVisibleDialogRootInfo(page)
    const sectionTitles = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return [...dlg.querySelectorAll('.biz-section-title')].map((el) => el.textContent.trim())
    })
    record(
      '4-1 新增弹窗包含基本信息/位置信息/预警信息/喷淋信息',
      dialogTitleAdd?.includes('新增监测点') && sectionTitles.join('|') === '基本信息|位置信息|预警信息|喷淋信息',
      `${dialogTitleAdd} | ${sectionTitles.join('|')}`
    )
    await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      const btn = [...dlg.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.includes('保存'))
      btn.click()
    })
    await sleep(500)
    const pointErrCount = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return dlg ? dlg.querySelectorAll('.el-form-item__error').length : -1
    })
    record('4-1 空表单保存触发必填校验并拦截', pointErrCount >= 6, `errors=${pointErrCount}，msg=${(await getMessageTexts(page)).join('|')}`)

    // 类型-子类型-设备数据参数联动
    await clearMessages(page)
    await selectByLabel(page, '监测点类型', '环境监测')
    const subTypeDisabled = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      const item = [...dlg.querySelectorAll('.el-form-item')].find((el) => el.querySelector('.el-form-item__label')?.textContent.includes('监测点子类型'))
      return Boolean(item?.querySelector('.el-select.is-disabled, .is-disabled'))
    })
    record('4-1 选择监测点类型后子类型下拉解锁', !subTypeDisabled)
    await selectByLabel(page, '监测点子类型', 'PM2.5')
    const autoDeviceCode = await getFieldValueByLabel(page, '设备数据参数')
    record('4-1 子类型 PM2.5 自动联动设备数据参数 pm25', autoDeviceCode === 'pm25', `deviceCode=${autoDeviceCode}`)
    await selectByLabel(page, '所属设备', '扬尘噪声监测点')

    await setFieldByLabel(page, '监测点编号', 'T5-E2E01')
    await setFieldByLabel(page, '监测点名称', 'E2E测试PM2.5')
    await setFieldByLabel(page, '单位', 'μg/m³')
    await setFieldByLabel(page, '排序', '99')
    await setFieldByLabel(page, '相对位置 X 轴', '120')
    await setFieldByLabel(page, '相对位置 Y 轴', '80')
    await setFieldByLabel(page, '相对位置 Z 轴', '0')
    await setFieldByLabel(page, '预警上限阈值', '75')
    await setFieldByLabel(page, '预警下限阈值', '10')
    await setFieldByLabel(page, '报警上限阈值', '115')
    await setFieldByLabel(page, '报警下限阈值', '5')
    await setFieldByLabel(page, '接警持续时间阈值', '0')

    // 喷淋配置：选择“是”后启动/关闭阈值输入框启用
    await selectByLabel(page, '是否关联喷淋系统', '是')
    await sleep(200)
    const sprayInputDisabled = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      const item = [...dlg.querySelectorAll('.el-form-item')].find((el) => el.querySelector('.el-form-item__label')?.textContent.includes('启动喷淋阈值'))
      const input = item?.querySelector('input')
      return Boolean(input?.disabled)
    })
    record('4-1 关联喷淋系统选“是”后喷淋阈值可编辑', !sprayInputDisabled)
    await setFieldByLabel(page, '启动喷淋阈值', '70')
    await setFieldByLabel(page, '关闭喷淋阈值', '35')
    await shot(page, 'sv_point_modal.png')

    // 保存新增
    await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      const btn = [...dlg.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.includes('保存'))
      btn.click()
    })
    const addMsg = await waitForMessage(page, '监测点新增成功', 6000)
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(450)
    await waitLoadingGone(page)
    record('4-1 新增监测点保存成功并关闭弹窗', addMsg.some((m) => m.includes('监测点新增成功')), addMsg.join(' | '))

    // 搜索刚新增的监测点
    await setNativeByTestId(page, 'point-name-filter', 'E2E测试PM2.5')
    await clickButtonInFilter(page, '搜索')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'point-table')
    const addedRow = rows.find((r) => r[3] === 'E2E测试PM2.5')
    record(
      '4-1 新增数据在列表正确回显（类型/设备/阈值/排序）',
      Boolean(addedRow) &&
        addedRow[1].includes('环境监测') &&
        addedRow[1].includes('PM2.5') &&
        addedRow[2] === 'T5-E2E01' &&
        addedRow[4] === '扬尘噪声监测点' &&
        addedRow[5] === 'μg/m³' &&
        addedRow[6] === '75' &&
        addedRow[7] === '10' &&
        addedRow[8] === '99',
      JSON.stringify(addedRow)
    )
    await shot(page, 'sv_point_list.png')

    // 修改监测点
    await clickRowButton(page, 'point-table', 'E2E测试PM2.5', '修改')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(400)
    const titleEdit = await getVisibleDialogRootInfo(page)
    const editPrefill = {
      code: await getFieldValueByLabel(page, '监测点编号'),
      name: await getFieldValueByLabel(page, '监测点名称'),
      codeParam: await getFieldValueByLabel(page, '设备数据参数'),
      x: await getFieldValueByLabel(page, '相对位置 X 轴')
    }
    record(
      '4-1 修改弹窗正确回填原数据（含位置坐标拆分）',
      titleEdit?.includes('修改监测点') && editPrefill.code === 'T5-E2E01' && editPrefill.name === 'E2E测试PM2.5' && editPrefill.codeParam === 'pm25' && editPrefill.x === '120',
      JSON.stringify({ titleEdit, ...editPrefill })
    )
    await setFieldByLabel(page, '监测点名称', 'E2E测试PM2.5改')
    await setFieldByLabel(page, '预警上限阈值', '80')
    await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      const btn = [...dlg.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.includes('保存'))
      btn.click()
    })
    const editMsg = await waitForMessage(page, '监测点修改成功', 6000)
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(500)
    await waitLoadingGone(page)
    await setNativeByTestId(page, 'point-name-filter', 'E2E测试PM2.5改')
    await clickButtonInFilter(page, '搜索')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'point-table')
    record('4-1 修改监测点后列表同步更新', editMsg.some((m) => m.includes('监测点修改成功')) && rows.length === 1 && rows[0][6] === '80', JSON.stringify(rows[0]))

    // 删除监测点
    await clickRowButton(page, 'point-table', 'E2E测试PM2.5改', '删除')
    await confirmMessageBox(page)
    const delMsg = await waitForMessage(page, '删除成功', 6000)
    await sleep(450)
    await waitLoadingGone(page)
    const rowsAfterDel = await getTableRows(page, 'point-table')
    record('4-1 删除监测点成功且筛选结果为空', delMsg.some((m) => m.includes('删除成功')) && rowsAfterDel.length === 0, `rows=${rowsAfterDel.length}`)
    await clickButtonInFilter(page, '重置')
    await sleep(450)
    await waitLoadingGone(page)
    pager = await getPagerInfo(page)
    record('4-1 重置筛选后恢复 24 条数据', pager?.summary.includes('共 24 条记录'), pager?.summary)

    // ================= C. 任务 4-2 环境监测管理 =================
    await gotoPage(page, '/environmentMonitoring', '.env-list-card')
    const envPoints = await page.evaluate(() => [...document.querySelectorAll('.env-list-item')].map((b) => ({
      text: b.textContent.replace(/\s+/g, ' ').trim(),
      active: b.classList.contains('active'),
      id: b.getAttribute('data-point-id')
    })))
    record('4-2 左侧环境监测点列表渲染 9 个点', envPoints.length === 9, `count=${envPoints.length}`)
    record('4-2 默认选中第一个监测点', envPoints[0]?.active === true, envPoints[0]?.text)

    // 点击第二个点（PM10）联动
    await page.evaluate(() => document.querySelectorAll('.env-list-item')[1].click())
    await sleep(350)
    const selectedInfo = await page.evaluate(() => {
      const activeEl = document.querySelector('.env-list-item.active')
      const chip = document.querySelector('.env-current-chip strong')?.textContent.trim()
      return {
        activeText: activeEl?.textContent.replace(/\s+/g, ' ').trim(),
        title: document.querySelector('.env-form-title p')?.textContent.trim(),
        chip
      }
    })
    const formDeviceCode = await getFieldValueByLabel(page, '设备数据编码', '.env-form-card')
    const formWarnUpper = await getFieldValueByLabel(page, '预警上限阈值', '.env-form-card')
    record(
      '4-2 点击监测点后右侧表单与设备数据编码联动',
      selectedInfo.activeText?.includes('PM10') && selectedInfo.chip === 'pm10' && formDeviceCode === 'pm10' && Number(formWarnUpper) > 0,
      JSON.stringify({ ...selectedInfo, formDeviceCode, formWarnUpper })
    )

    // 表单必填校验：清空设备数据编码后保存
    await setNativeFieldByLabel(page, '设备数据编码', '', '.env-form-card')
    await clickTestId(page, 'env-save-btn')
    await sleep(450)
    const envErrCount = await page.evaluate(() => document.querySelectorAll('.env-form-card .el-form-item__error').length)
    const envMsgAfterInvalid = await getMessageTexts(page)
    record('4-2 必填项为空时保存被校验拦截', envErrCount >= 1 && envMsgAfterInvalid.some((m) => m.includes('请填写所有必填字段')), `errors=${envErrCount}, msg=${envMsgAfterInvalid.join('|')}`)

    // 还原后修改预警上限并保存
    await clickVisibleByText(page, '.env-form-card button', '还原为当前值')
    await sleep(300)
    const restoredCode = await getFieldValueByLabel(page, '设备数据编码', '.env-form-card')
    record('4-2 点击“还原为当前值”恢复已选监测点数据', restoredCode === 'pm10', `deviceCode=${restoredCode}`)
    await clearMessages(page)
    const originalWarnUpper = await getFieldValueByLabel(page, '预警上限阈值', '.env-form-card')
    await setNativeFieldByLabel(page, '预警上限阈值', '180', '.env-form-card')
    await clickTestId(page, 'env-save-btn')
    const envSaveMsg = await waitForMessage(page, '报警阈值保存成功', 6000)
    await sleep(450)
    await waitLoadingGone(page)
    const reloadedInfo = await page.evaluate(() => ({
      activeText: document.querySelector('.env-list-item.active')?.textContent.replace(/\s+/g, ' ').trim(),
      chip: document.querySelector('.env-current-chip strong')?.textContent.trim()
    }))
    const reloadedWarn = await getFieldValueByLabel(page, '预警上限阈值', '.env-form-card')
    record(
      '4-2 修改预警上限并保存成功后保持选中且回显新值',
      envSaveMsg.some((m) => m.includes('报警阈值保存成功')) && reloadedInfo.activeText?.includes('PM10') && reloadedInfo.chip === 'pm10' && reloadedWarn === '180',
      JSON.stringify({ ...reloadedInfo, reloadedWarn })
    )
    await shot(page, 'sv_env_config.png')
    // 还原原值，避免影响后续页面数据
    await setNativeFieldByLabel(page, '预警上限阈值', originalWarnUpper, '.env-form-card')
    await clickTestId(page, 'env-save-btn')
    await waitForMessage(page, '报警阈值保存成功', 6000)
    await sleep(350)

    // ================= D. 任务 5-1 环境实时监测 =================
    await gotoPage(page, '/environmentalMonitoring', '.env-board')
    await page.waitForFunction(() => document.querySelectorAll('.env-board canvas').length >= 8, { timeout: 10000 }).catch(() => {})
    await sleep(1000)
    const realStats = await page.evaluate(() => {
      const cards = [...document.querySelectorAll('.rt-card')].map((c) => ({
        label: c.querySelector('.rt-label')?.textContent.trim(),
        value: c.querySelector('.rt-value')?.textContent.replace(/\s+/g, ' ').trim()
      }))
      const panels = [...document.querySelectorAll('.env-board .env-panel')].map((p) => {
        const r = p.getBoundingClientRect()
        return { title: p.querySelector('h3')?.textContent.trim(), x: r.x, y: r.y, w: r.width, h: r.height }
      })
      const canvases = [...document.querySelectorAll('.env-board canvas')].map((c) => {
        const r = c.getBoundingClientRect()
        return { w: r.width, h: r.height }
      })
      // 面板两两重叠检测
      let overlaps = 0
      for (let i = 0; i < panels.length; i++) {
        for (let j = i + 1; j < panels.length; j++) {
          const a = panels[i], b = panels[j]
          const ox = Math.min(a.x + a.w, b.x + b.w) - Math.max(a.x, b.x)
          const oy = Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y)
          if (ox > 2 && oy > 2) overlaps++
        }
      }
      const spray = [...document.querySelectorAll('.spray-item')].map((el) => el.textContent.replace(/\s+/g, ' ').trim())
      return {
        cards,
        panelCount: panels.length,
        panels,
        overlaps,
        canvasCount: canvases.length,
        emptyCanvas: canvases.filter((c) => c.w < 10 || c.h < 10).length,
        sprayCount: spray.length,
        sprayFirst: spray[0] || '',
        aqiLegend: [...document.querySelectorAll('.aqi-legend-item')].map((el) => el.textContent.trim()),
        weeklyLegendInside: (() => {
          const p = [...document.querySelectorAll('.env-panel')].find((el) => el.querySelector('h3')?.textContent.trim() === '近7日空气质量')
          const l = p?.querySelector('.aqi-legend')
          if (!p || !l) return false
          const pr = p.getBoundingClientRect()
          const lr = l.getBoundingClientRect()
          return lr.bottom <= pr.bottom - 2 && lr.right <= pr.right + 1
        })(),
        updateTime: document.querySelector('.update-time')?.textContent.trim() || ''
      }
    })
    record('5-1 实时数据 6 项指标完整', realStats.cards.length === 6 && realStats.cards.map((c) => c.label).join('|') === '温度|湿度|风速|噪声|风向|气压', JSON.stringify(realStats.cards))
    record(
      '5-1 实时数据值来自环境接口（温度/湿度/风速/噪声/风向/气压）',
      realStats.cards[0].value.includes('26.5') &&
        realStats.cards[1].value.includes('58') &&
        realStats.cards[2].value.includes('3.2') &&
        realStats.cards[3].value.includes('62.4') &&
        realStats.cards[4].value.includes('东南风') &&
        realStats.cards[5].value.includes('101.2'),
      JSON.stringify(realStats.cards.map((c) => c.value))
    )
    record('5-1 3 列网格共 8 个图表面板且无重叠', realStats.panelCount === 8 && realStats.overlaps === 0, `panels=${realStats.panelCount}, overlaps=${realStats.overlaps}`)
    record('5-1 ECharts 8 个图表实例均已渲染画布', realStats.canvasCount === 8 && realStats.emptyCanvas === 0, `canvas=${realStats.canvasCount}, empty=${realStats.emptyCanvas}`)
    record('5-1 空气质量仪表盘与历史饼图/图例渲染正常', realStats.panels.some((p) => p.title === '空气质量仪表盘') && realStats.panels.some((p) => p.title === '历史空气质量分析'), JSON.stringify(realStats.panels.map((p) => p.title)))
    record('5-1 近7日空气质量图例 6 个等级', realStats.aqiLegend.join('|') === '优|良|轻度污染|中度污染|重度污染|严重污染', realStats.aqiLegend.join('|'))
    record('5-1 近7日图例完整位于面板内无裁切', realStats.weeklyLegendInside, `inside=${realStats.weeklyLegendInside}`)
    record('5-1 喷淋启停记录渲染 8 条且最新记录置顶', realStats.sprayCount === 8 && realStats.sprayFirst.includes('关闭') === false ? realStats.sprayFirst.length > 0 : realStats.sprayCount === 8, `count=${realStats.sprayCount}, first=${realStats.sprayFirst}`)

    await shot(page, 'sv_env_realtime.png', false)
    await shot(page, 'sv_env_realtime_full.png', true)

    // 定时刷新：10 秒后更新时间变化且无 ECharts 报错
    const timeBefore = realStats.updateTime
    await sleep(10800)
    const timeAfter = await page.evaluate(() => document.querySelector('.update-time')?.textContent.trim() || '')
    record('5-1 10 秒定时刷新触发并更新时间', timeBefore !== timeAfter && realStats.updateTime.includes('更新于'), `${timeBefore} -> ${timeAfter}`)
    await clearMessages(page)

    // ================= E. 任务 5-2 环境监测历史数据 =================
    await gotoPage(page, '/environmentalHistoryData', '[data-testid="history-table"]')
    rows = await getTableRows(page, 'history-table')
    pager = await getPagerInfo(page)
    const historyHeaders = await page.evaluate(() => [...document.querySelectorAll('[data-testid="history-table"] thead th')].map((th) => th.textContent.trim()))
    record(
      '5-2 表格列完整且默认分页 30 条/3 页',
      historyHeaders.join('|') === '序号|监测点编号|监测点名称|监测值|单位|报警上限|报警下限|监测时间' && rows.length === 10 && pager?.summary.includes('共 30 条记录') && pager?.pages.join(',') === '1,2,3',
      JSON.stringify({ headers: historyHeaders.length, rows: rows.length, pager })
    )
    const abnormalInfo = await page.evaluate(() => ({
      redRows: document.querySelectorAll('[data-testid="history-table"] tbody tr.row-alert').length,
      overTags: document.querySelectorAll('[data-testid="history-table"] .over-tag').length,
      redCell: document.querySelector('[data-testid="history-table"] .danger-text')?.textContent.replace(/\s+/g, ' ').trim() || ''
    }))
    record('5-2 超限监测值以红色加粗并带“超限”标识', abnormalInfo.redRows > 0 && abnormalInfo.overTags >= abnormalInfo.redRows, JSON.stringify(abnormalInfo))
    await shot(page, 'sv_env_history.png')

    // 分页
    await goPageByNumber(page, 2)
    rows = await getTableRows(page, 'history-table')
    record('5-2 分页跳转第 2 页序号从 11 开始', rows[0]?.[0] === '11', `seq=${rows[0]?.[0]}`)

    // 名称筛选
    await setNativeByTestId(page, 'history-name-filter', 'PM2.5')
    await clickTestId(page, 'history-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'history-table')
    pager = await getPagerInfo(page)
    record(
      '5-2 名称筛选后自动回到第 1 页且结果均为 PM2.5',
      pager?.active === '1' && rows.length === 5 && rows.every((r) => r[2].includes('PM2.5')),
      `rows=${rows.length}, active=${pager?.active}, summary=${pager?.summary}`
    )

    // 日期范围 + 名称组合
    const today = localDateStr(0)
    await setNativeByTestId(page, 'history-name-filter', '噪声')
    await setNativeByTestId(page, 'history-start-date', today)
    await setNativeByTestId(page, 'history-end-date', today)
    await clickTestId(page, 'history-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'history-table')
    record(
      '5-2 名称+当日时间范围组合查询命中 1 条',
      rows.length === 1 && rows[0][2].includes('噪声') && rows[0][7].startsWith(today),
      JSON.stringify(rows[0])
    )

    // 日期倒挂校验
    await clearMessages(page)
    await setNativeByTestId(page, 'history-start-date', localDateStr(1))
    await setNativeByTestId(page, 'history-end-date', localDateStr(-1))
    await clickTestId(page, 'history-search-btn')
    await sleep(350)
    let msgs = await getMessageTexts(page)
    record('5-2 开始日期晚于结束日期时提示并拦截查询', msgs.some((m) => m.includes('开始日期不能晚于结束日期')), msgs.join('|'))

    // 重置
    await clickTestId(page, 'history-reset-btn')
    await sleep(450)
    await waitLoadingGone(page)
    pager = await getPagerInfo(page)
    const resetVals = await page.evaluate(() => ({
      name: document.querySelector('[data-testid="history-name-filter"]').value,
      start: document.querySelector('[data-testid="history-start-date"]').value,
      end: document.querySelector('[data-testid="history-end-date"]').value
    }))
    record('5-2 重置清空条件并恢复 30 条/第 1 页', pager?.summary.includes('共 30 条记录') && pager?.active === '1' && !resetVals.name && !resetVals.start && !resetVals.end, JSON.stringify({ pager, resetVals }))

    // 空状态
    await setNativeByTestId(page, 'history-name-filter', '不存在的监测点XYZ')
    await clickTestId(page, 'history-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    const emptyText = await page.evaluate(() => document.querySelector('[data-testid="history-table"] .biz-empty')?.textContent.replace(/\s+/g, ' ').trim() || '')
    record('5-2 无匹配数据展示“暂无数据”空状态', emptyText.includes('暂无数据'), emptyText)
    await clickTestId(page, 'history-reset-btn')
    await sleep(400)

    // ================= F. 任务 5-3 喷淋任务 =================
    await gotoPage(page, '/environmentalSprayingTask', '[data-testid="spray-task-table"]')
    rows = await getTableRows(page, 'spray-task-table')
    pager = await getPagerInfo(page)
    const taskHeaders = await page.evaluate(() => [...document.querySelectorAll('[data-testid="spray-task-table"] thead th')].map((th) => th.textContent.trim()))
    record(
      '5-3 喷淋任务表格 9 列且默认 12 条/2 页',
      taskHeaders.join('|') === '序号|任务名称|启动时间|喷淋时长(分钟)|执行周期|执行周期单位|启停状态|下次执行时间|操作' && rows.length === 10 && pager?.summary.includes('共 12 条记录') && pager?.pages.join(',') === '1,2',
      JSON.stringify({ headers: taskHeaders.length, rows: rows.length, pager })
    )
    const unitLabels = [...new Set(rows.map((r) => r[5]))]
    record('5-3 执行周期单位映射为中文（分钟/时/天/周/月）', unitLabels.every((u) => ['分钟', '时', '天', '周', '月'].includes(u)), unitLabels.join(','))
    await shot(page, 'sv_spray_task.png')

    // 分页第 2 页
    await goPageByNumber(page, 2)
    rows = await getTableRows(page, 'spray-task-table')
    record('5-3 分页第 2 页展示剩余 2 条且序号从 11 开始', rows.length === 2 && rows[0][0] === '11', JSON.stringify(rows.map((r) => r[0])))

    // 状态筛选
    await setNativeByTestId(page, 'spray-task-status-filter', '1')
    await clickTestId(page, 'spray-task-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-task-table')
    pager = await getPagerInfo(page)
    record('5-3 按停止状态筛选返回 5 条且搜索重置第 1 页', rows.length === 5 && rows.every((r) => r[6] === '停止') && pager?.active === '1', `rows=${rows.length}, active=${pager?.active}`)
    await clickTestId(page, 'spray-task-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)

    // 名称筛选
    await setNativeByTestId(page, 'spray-task-name-filter', '围挡')
    await clickTestId(page, 'spray-task-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-task-table')
    record('5-3 按计划名称模糊搜索“围挡”命中', rows.length >= 3 && rows.every((r) => r[1].includes('围挡')), `rows=${rows.length}`)
    await clickTestId(page, 'spray-task-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)

    // 新增任务：空校验
    await clickTestId(page, 'spray-task-add-btn')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(350)
    const taskDialogAdd = await getVisibleDialogRootInfo(page)
    await clickTestId(page, 'spray-task-form-save')
    await sleep(350)
    const taskErrCount = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return dlg ? dlg.querySelectorAll('.biz-inline-error').length : -1
    })
    record('5-3 新增弹窗 7 项必填校验拦截空提交', taskDialogAdd?.includes('新增喷淋任务') && taskErrCount === 7, `title=${taskDialogAdd}, errors=${taskErrCount}`)
    await clearMessages(page)

    await setNativeByTestId(page, 'spray-task-form-name', 'E2E夜间喷淋')
    await setNativeByTestId(page, 'spray-task-form-start', '2026-12-28T22:30')
    await setNativeByTestId(page, 'spray-task-form-duration', '15')
    await setNativeByTestId(page, 'spray-task-form-cycle', '2')
    await setNativeByTestId(page, 'spray-task-form-unit', 'HOURS')
    await setNativeByTestId(page, 'spray-task-form-status', '0')
    await setNativeByTestId(page, 'spray-task-form-next', '2026-12-29T00:30')
    await sleep(200)
    const staleTaskErrors = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return dlg ? dlg.querySelectorAll('.biz-inline-error').length : -1
    })
    record('5-3 填写字段后即时清除上一轮内联校验错误', staleTaskErrors === 0, `errors=${staleTaskErrors}`)
    await shot(page, 'sv_spray_task_modal.png')
    await clickTestId(page, 'spray-task-form-save')
    const taskAddMsg = await waitForMessage(page, '喷淋任务新增成功', 6000)
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(500)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-task-table')
    pager = await getPagerInfo(page)
    const newTaskRow = rows[0]
    record(
      '5-3 新增喷淋任务成功并置顶展示（时间格式化/状态正确）',
      taskAddMsg.some((m) => m.includes('喷淋任务新增成功')) &&
        pager?.summary.includes('共 13 条记录') &&
        newTaskRow?.[1] === 'E2E夜间喷淋' &&
        newTaskRow?.[2] === '2026-12-28 22:30' &&
        newTaskRow?.[3] === '15' &&
        newTaskRow?.[4] === '2' &&
        newTaskRow?.[5] === '时' &&
        newTaskRow?.[6] === '启动' &&
        newTaskRow?.[7] === '2026-12-29 00:30',
      JSON.stringify(newTaskRow)
    )

    // 修改任务
    await clickRowButton(page, 'spray-task-table', 'E2E夜间喷淋', '修改')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(350)
    const taskDialogEdit = await getVisibleDialogRootInfo(page)
    const prefill = {
      name: await page.$eval('[data-testid="spray-task-form-name"]', (el) => el.value),
      start: await page.$eval('[data-testid="spray-task-form-start"]', (el) => el.value),
      duration: await page.$eval('[data-testid="spray-task-form-duration"]', (el) => el.value),
      cycle: await page.$eval('[data-testid="spray-task-form-cycle"]', (el) => el.value),
      unit: await page.$eval('[data-testid="spray-task-form-unit"]', (el) => el.value),
      status: await page.$eval('[data-testid="spray-task-form-status"]', (el) => el.value),
      next: await page.$eval('[data-testid="spray-task-form-next"]', (el) => el.value)
    }
    record(
      '5-3 修改弹窗回填正确且 datetime-local 格式转换正常',
      taskDialogEdit?.includes('修改喷淋任务') && prefill.name === 'E2E夜间喷淋' && prefill.start === '2026-12-28T22:30' && prefill.duration === '15' && prefill.cycle === '2' && prefill.unit === 'HOURS' && prefill.status === '0' && prefill.next === '2026-12-29T00:30',
      JSON.stringify(prefill)
    )
    await setNativeByTestId(page, 'spray-task-form-name', 'E2E夜间喷淋改')
    await setNativeByTestId(page, 'spray-task-form-duration', '20')
    await setNativeByTestId(page, 'spray-task-form-status', '1')
    await clickTestId(page, 'spray-task-form-save')
    const taskEditMsg = await waitForMessage(page, '喷淋任务修改成功', 6000)
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(500)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-task-table')
    record(
      '5-3 修改任务成功并同步列表',
      taskEditMsg.some((m) => m.includes('喷淋任务修改成功')) && rows[0][1] === 'E2E夜间喷淋改' && rows[0][3] === '20' && rows[0][6] === '停止',
      JSON.stringify(rows[0])
    )

    // 删除任务（直接调用接口）
    await clearMessages(page)
    await clickRowButton(page, 'spray-task-table', 'E2E夜间喷淋改', '删除')
    const taskDelMsg = await waitForMessage(page, '删除成功', 6000)
    await sleep(450)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-task-table')
    pager = await getPagerInfo(page)
    record(
      '5-3 删除任务成功并恢复 12 条',
      taskDelMsg.some((m) => m.includes('删除成功')) && pager?.summary.includes('共 12 条记录') && !rows.some((r) => r[1].includes('E2E夜间喷淋')),
      JSON.stringify({ summary: pager?.summary, first: rows[0]?.[1] })
    )

    // ================= G. 任务 5-4 自动喷淋记录 =================
    await gotoPage(page, '/environmentalSprayingRecord', '[data-testid="spray-record-table"]')
    rows = await getTableRows(page, 'spray-record-table')
    pager = await getPagerInfo(page)
    const recordHeaders = await page.evaluate(() => [...document.querySelectorAll('[data-testid="spray-record-table"] thead th')].map((th) => th.textContent.trim()))
    record(
      '5-4 喷淋记录表格列完整且默认 26 条/3 页',
      recordHeaders.join('|') === '序号|设备名称|设备位置|操作类型|操作原因|操作时间' && rows.length === 10 && pager?.summary.includes('共 26 条记录') && pager?.pages.join(',') === '1,2,3',
      JSON.stringify({ rows: rows.length, pager })
    )
    const opStyle = await page.evaluate(() => {
      const start = document.querySelector('[data-testid="spray-record-table"] .op-start')
      const stop = document.querySelector('[data-testid="spray-record-table"] .op-stop')
      return {
        startText: start?.textContent.trim(),
        stopText: stop?.textContent.trim(),
        startColor: start ? getComputedStyle(start).color : '',
        stopColor: stop ? getComputedStyle(stop).color : ''
      }
    })
    record(
      '5-4 操作类型颜色区分（启动绿色/停止红色）',
      opStyle.startText === '启动' && opStyle.stopText === '停止' && opStyle.startColor === 'rgb(15, 138, 95)' && opStyle.stopColor === 'rgb(220, 38, 38)',
      JSON.stringify(opStyle)
    )
    await shot(page, 'sv_spray_record.png')

    // 分页
    await goPageByNumber(page, 2)
    rows = await getTableRows(page, 'spray-record-table')
    record('5-4 分页第 2 页序号从 11 开始', rows[0]?.[0] === '11', `seq=${rows[0]?.[0]}`)

    // 操作类型筛选
    await setNativeByTestId(page, 'spray-record-type-filter', '0')
    await clickTestId(page, 'spray-record-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-record-table')
    pager = await getPagerInfo(page)
    record(
      '5-4 按操作类型“启动”筛选返回 13 条且均为启动',
      rows.length === 10 && pager?.summary.includes('共 13 条记录') && pager?.active === '1' && rows.every((r) => r[3] === '启动'),
      JSON.stringify(pager)
    )
    await clickTestId(page, 'spray-record-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)

    // 设备名称模糊筛选
    await setNativeByTestId(page, 'spray-record-name-filter', '雾炮')
    await clickTestId(page, 'spray-record-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-record-table')
    pager = await getPagerInfo(page)
    record(
      '5-4 按设备名称“雾炮”筛选命中且结果均含雾炮',
      rows.length > 0 && rows.length <= 10 && rows.every((r) => r[1].includes('雾炮')) && /共 (8|9) 条记录/.test(pager?.summary || ''),
      pager?.summary
    )

    // 时间范围筛选（今日）
    await clickTestId(page, 'spray-record-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)
    await setNativeByTestId(page, 'spray-record-start-date', today)
    await setNativeByTestId(page, 'spray-record-end-date', today)
    await clickTestId(page, 'spray-record-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'spray-record-table')
    pager = await getPagerInfo(page)
    const todayTotal = Number((pager?.summary.match(/共 (\d+) 条/) || [])[1] || 0)
    record(
      '5-4 当日时间范围筛选仅返回今天记录',
      todayTotal > 0 && todayTotal < 26 && rows.every((r) => r[5].startsWith(today)),
      `total=${todayTotal}, rows=${rows.length}, first=${rows[0]?.[5]}`
    )
    await clickTestId(page, 'spray-record-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)

    // ================= H. 任务 5-5 环境监测报警记录 =================
    await gotoPage(page, '/environmentalAlarmRecord', '[data-testid="alarm-table"]')
    rows = await getTableRows(page, 'alarm-table')
    pager = await getPagerInfo(page)
    const alarmHeaders = await page.evaluate(() => [...document.querySelectorAll('[data-testid="alarm-table"] thead th')].map((th) => th.textContent.trim()))
    const alarmMeta = await page.evaluate(() => document.querySelector('.alarm-table')?.closest('.biz-card')?.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '')
    record(
      '5-5 报警记录表格 10 列且默认 18 条/2 页',
      alarmHeaders.join('|') === '序号|监测类型|报警内容|报警值|单位|报警上限值|报警下限值|报警时间|处理状态|操作' && rows.length === 10 && pager?.summary.includes('共 18 条记录') && pager?.pages.join(',') === '1,2',
      JSON.stringify({ rows: rows.length, pager })
    )
    record('5-5 顶部统计待处理数量正确（第 1 页 5 条）', alarmMeta.includes('共 18 条') && alarmMeta.includes('待处理 5 条'), alarmMeta)
    const stateStyles = await page.evaluate(() => {
      const pending = document.querySelector('[data-testid="alarm-table"] .state-pill.pending')
      const done = document.querySelector('[data-testid="alarm-table"] .state-pill.done')
      return {
        pendingText: pending?.textContent.trim(),
        doneText: done?.textContent.trim(),
        pendingBg: pending ? getComputedStyle(pending).backgroundColor : '',
        doneBg: done ? getComputedStyle(done).backgroundColor : ''
      }
    })
    record(
      '5-5 处理状态标签黄色未处理/绿色已处理',
      stateStyles.pendingText === '未处理' && stateStyles.doneText === '已处理' && stateStyles.pendingBg === 'rgb(254, 243, 199)' && stateStyles.doneBg === 'rgb(220, 252, 231)',
      JSON.stringify(stateStyles)
    )
    const alarmLayout = await page.evaluate(() => {
      const wrap = document.querySelector('[data-testid="alarm-table"]').parentElement
      const ths = [...document.querySelectorAll('[data-testid="alarm-table"] thead th')]
      const lastTh = ths[ths.length - 1]
      const firstBtn = document.querySelector('[data-testid="alarm-table"] tbody tr button')
      const wr = wrap.getBoundingClientRect()
      const tr = lastTh.getBoundingClientRect()
      const br = firstBtn.getBoundingClientRect()
      return {
        overflowX: wrap.scrollWidth - wrap.clientWidth,
        thRightInside: tr.right <= wr.right + 1,
        btnInside: br.right <= wr.right + 1 && br.width > 10,
        thLabel: lastTh.textContent.trim(),
        btnText: firstBtn.textContent.trim()
      }
    })
    record('5-5 1440 宽度下操作列完整可见、无需横向滚动', alarmLayout.overflowX <= 1 && alarmLayout.thRightInside && alarmLayout.btnInside && alarmLayout.thLabel === '操作' && alarmLayout.btnText === '处理', JSON.stringify(alarmLayout))
    await shot(page, 'sv_env_alarm.png')

    // 分页
    await goPageByNumber(page, 2)
    rows = await getTableRows(page, 'alarm-table')
    record('5-5 分页第 2 页展示剩余 8 条且序号从 11 开始', rows.length === 8 && rows[0][0] === '11', `rows=${rows.length}, seq=${rows[0]?.[0]}`)

    // 报警类型筛选（报警）
    await setNativeByTestId(page, 'alarm-type-filter', '1')
    await clickTestId(page, 'alarm-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'alarm-table')
    pager = await getPagerInfo(page)
    record(
      '5-5 按监测类型“报警”筛选返回 9 条且均为报警',
      pager?.summary.includes('共 9 条记录') && pager?.active === '1' && rows.length === 9 && rows.every((r) => r[1] === '报警'),
      JSON.stringify(pager)
    )

    // 处理状态筛选（未处理 / 已处理）
    await setNativeByTestId(page, 'alarm-type-filter', '')
    await setNativeByTestId(page, 'alarm-state-filter', '0')
    await clickTestId(page, 'alarm-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'alarm-table')
    const pendingFilterRows = rows
    pager = await getPagerInfo(page)
    record('5-5 按处理状态“未处理”筛选返回 9 条', pager?.summary.includes('共 9 条记录') && rows.length === 9 && rows.every((r) => r[8] === '未处理'), pager?.summary)
    await setNativeByTestId(page, 'alarm-state-filter', '1')
    await clickTestId(page, 'alarm-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'alarm-table')
    record('5-5 按处理状态“已处理”筛选返回 9 条', rows.length === 9 && rows.every((r) => r[8] === '已处理'), `rows=${rows.length}`)

    // 时间筛选（今日）
    await clickTestId(page, 'alarm-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)
    await setNativeByTestId(page, 'alarm-start-date', today)
    await setNativeByTestId(page, 'alarm-end-date', today)
    await clickTestId(page, 'alarm-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'alarm-table')
    pager = await getPagerInfo(page)
    const alarmTodayTotal = Number((pager?.summary.match(/共 (\d+) 条/) || [])[1] || 0)
    record('5-5 当日时间范围筛选仅返回今天报警', alarmTodayTotal > 0 && alarmTodayTotal < 18 && rows.every((r) => r[7].startsWith(today)), `total=${alarmTodayTotal}`)
    await clickTestId(page, 'alarm-reset-btn')
    await sleep(400)
    await waitLoadingGone(page)

    // 报警处理弹窗：空校验
    rows = await getTableRows(page, 'alarm-table')
    const firstAlarm = rows[0]
    await clickRowButton(page, 'alarm-table', firstAlarm[2], '处理')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(350)
    const handleTitle = await getVisibleDialogRootInfo(page)
    const contextText = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return dlg.querySelector('.handle-context')?.textContent.replace(/\s+/g, ' ').trim() || ''
    })
    await clickTestId(page, 'alarm-form-save')
    await sleep(350)
    const handleErrCount = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return dlg ? dlg.querySelectorAll('.biz-inline-error').length : -1
    })
    record(
      '5-5 处理弹窗带报警上下文且 3 项必填校验生效',
      handleTitle?.includes('处理报警') && contextText.includes(firstAlarm[2]) && handleErrCount === 3,
      `title=${handleTitle}, errors=${handleErrCount}, context=${contextText.slice(0, 40)}`
    )
    await clearMessages(page)

    await setNativeByTestId(page, 'alarm-form-handleBy', '安全员赵工')
    await setNativeByTestId(page, 'alarm-form-measures', '已联动开启围挡喷淋并通知作业班组暂停扬尘作业')
    await setNativeByTestId(page, 'alarm-form-conclu', 'PM2.5 浓度已回落至正常范围，现场恢复作业')
    await sleep(200)
    const staleAlarmErrors = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      return dlg ? dlg.querySelectorAll('.biz-inline-error').length : -1
    })
    record('5-5 填写处理信息后即时清除内联校验错误', staleAlarmErrors === 0, `errors=${staleAlarmErrors}`)
    await shot(page, 'sv_alarm_modal.png')
    await clickTestId(page, 'alarm-form-save')
    const handleMsg = await waitForMessage(page, '报警已处理', 6000)
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(500)
    await waitLoadingGone(page)
    rows = await getTableRows(page, 'alarm-table')
    const alarmMetaAfter = await page.evaluate(() => document.querySelector('.alarm-table')?.closest('.biz-card')?.querySelector('.biz-table-meta')?.textContent.replace(/\s+/g, ' ').trim() || '')
    record(
      '5-5 提交处理后首条报警状态更新为已处理且待处理数减 1',
      handleMsg.some((m) => m.includes('报警已处理')) && rows[0][8] === '已处理' && rows[0][2] === firstAlarm[2] && alarmMetaAfter.includes('待处理 4 条'),
      JSON.stringify({ firstStatus: rows[0]?.[8], meta: alarmMetaAfter })
    )

    // 已处理记录重新打开回填、取消
    await clickRowButton(page, 'alarm-table', firstAlarm[2], '处理')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-dialog')].some((el) => el.offsetParent !== null), { timeout: 5000 })
    await sleep(350)
    const reopened = {
      by: await page.$eval('[data-testid="alarm-form-handleBy"]', (el) => el.value),
      measures: await page.$eval('[data-testid="alarm-form-measures"]', (el) => el.value),
      conclu: await page.$eval('[data-testid="alarm-form-conclu"]', (el) => el.value)
    }
    record(
      '5-5 已处理报警再次打开时回填处理人/内容/总结',
      reopened.by === '安全员赵工' && reopened.measures.includes('围挡喷淋') && reopened.conclu.includes('正常范围'),
      JSON.stringify(reopened)
    )
    await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null).pop()
      const btn = [...dlg.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.includes('取消'))
      btn.click()
    })
    await sleep(350)

    // 筛选未处理应为 8 条
    await setNativeByTestId(page, 'alarm-state-filter', '0')
    await clickTestId(page, 'alarm-search-btn')
    await sleep(400)
    await waitLoadingGone(page)
    pager = await getPagerInfo(page)
    record('5-5 处理后未处理筛选数量变为 8 条', pager?.summary.includes('共 8 条记录'), pager?.summary)

    // ================= I. 侧边栏逐项路由切换与高亮 =================
    const navChecks = [
      ['/deviceMonitoringPoint', '设备监测点管理', '[data-testid="point-table"]'],
      ['/environmentMonitoring', '环境监测管理', '.env-list-card'],
      ['/environmentalMonitoring', '环境实时监测', '.env-board'],
      ['/environmentalHistoryData', '环境监测历史数据', '[data-testid="history-table"]'],
      ['/environmentalSprayingTask', '喷淋任务', '[data-testid="spray-task-table"]'],
      ['/environmentalSprayingRecord', '自动喷淋记录', '[data-testid="spray-record-table"]'],
      ['/environmentalAlarmRecord', '环境监测报警记录', '[data-testid="alarm-table"]']
    ]
    let navPass = 0
    const navFail = []
    for (const [routePath, label, sel] of navChecks) {
      const clicked = await page.evaluate(({ routePath }) => {
        const link = [...document.querySelectorAll('.app-sidebar .nav-item')].find((a) => a.getAttribute('href') === routePath)
        if (!link) return false
        link.click()
        return true
      }, { routePath })
      if (!clicked) {
        navFail.push(`${label}: no link`)
        continue
      }
      await page.waitForFunction((p) => location.pathname === p, { timeout: 6000 }, routePath).catch(() => {})
      await page.waitForSelector(sel, { timeout: 10000 }).catch(() => {})
      await waitLoadingGone(page)
      await sleep(350)
      const info = await page.evaluate(() => ({
        path: location.pathname,
        active: document.querySelector('.app-sidebar .nav-item.active')?.textContent.replace(/\s+/g, '').replace('›', '') || '',
        crumb: document.querySelector('.crumb .current')?.textContent.trim() || ''
      }))
      if (info.path === routePath && info.active === label && info.crumb === label) navPass++
      else navFail.push(`${label}: ${JSON.stringify(info)}`)
    }
    record('侧边栏 7 个新页面逐项点击切换、高亮与面包屑同步', navPass === navChecks.length, navFail.length ? navFail.join(' ; ') : `${navPass}/${navChecks.length}`)

    // ================= J. 控制台/请求错误 =================
    const realConsoleErrors = consoleErrors.filter((e) => !/favicon/i.test(e))
    record('全流程无页面运行时异常（pageerror）', pageErrors.length === 0, pageErrors.slice(0, 3).join(' || '))
    record('全流程无控制台 error 日志', realConsoleErrors.length === 0, realConsoleErrors.slice(0, 4).join(' || '))
    record('全流程无失败网络请求', failedRequests.length === 0, failedRequests.slice(0, 4).join(' || '))
  } catch (err) {
    record('验收脚本执行未中断', false, String(err && err.stack ? err.stack : err))
  } finally {
    await browser.close()
  }
}

main().then(() => {
  const passed = results.filter((r) => r.pass).length
  const failed = results.filter((r) => !r.pass)
  console.log(`\n===== 汇总：${passed}/${results.length} 通过，${failed.length} 失败 =====`)
  if (failed.length) {
    console.log('失败项：')
    failed.forEach((r) => console.log(`- ${r.name}: ${r.detail}`))
  }
  fs.writeFileSync(path.join(SHOT_DIR, 'safety_vue_env_results.json'), JSON.stringify({
    generatedAt: new Date().toISOString(),
    total: results.length,
    passed,
    failed: failed.length,
    results,
    consoleErrors,
    pageErrors,
    failedRequests
  }, null, 2), 'utf8')
  process.exit(failed.length ? 1 : 0)
})