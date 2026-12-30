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

async function shot(page, name) {
  await page.screenshot({ path: path.join(SHOT_DIR, name), fullPage: false })
}

async function setFieldByLabel(page, label, value, scope = '.el-dialog') {
  const ok = await page.evaluate(({ label, value, scope }) => {
    const roots = [...document.querySelectorAll(scope)].filter((el) => el.offsetParent !== null)
    const root = roots[roots.length - 1] || document
    const items = [...root.querySelectorAll('.el-form-item')]
    const item = items.find((el) => {
      const lab = el.querySelector('.el-form-item__label')
      return lab && lab.textContent.trim().startsWith(label)
    })
    if (!item) return false
    const input = item.querySelector('input:not([type="hidden"]), textarea')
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
}

async function getFieldValueByLabel(page, label, scope = '.el-dialog') {
  return page.evaluate(({ label, scope }) => {
    const roots = [...document.querySelectorAll(scope)].filter((el) => el.offsetParent !== null)
    const root = roots[roots.length - 1] || document
    const items = [...root.querySelectorAll('.el-form-item')]
    const item = items.find((el) => {
      const lab = el.querySelector('.el-form-item__label')
      return lab && lab.textContent.trim().startsWith(label)
    })
    if (!item) return null
    const input = item.querySelector('input, textarea')
    return input ? input.value : null
  }, { label, scope })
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

async function clickFormLabelControl(page, label, controlSelector) {
  const ok = await page.evaluate(({ label, controlSelector }) => {
    const roots = [...document.querySelectorAll('.el-dialog')].filter((el) => el.offsetParent !== null)
    const root = roots[roots.length - 1] || document
    const item = [...root.querySelectorAll('.el-form-item')].find((el) => {
      const lab = el.querySelector('.el-form-item__label')
      return lab && lab.textContent.trim().startsWith(label)
    })
    if (!item) return false
    const control = item.querySelector(controlSelector)
    if (!control) return false
    control.click()
    return true
  }, { label, controlSelector })
  if (!ok) throw new Error(`clickFormLabelControl failed: ${label}`)
}

async function clickRowButton(page, rowText, buttonText) {
  const ok = await page.evaluate(({ rowText, buttonText }) => {
    const rows = [...document.querySelectorAll('.el-table__body-wrapper tbody tr')]
    const row = rows.find((tr) => tr.textContent.includes(rowText))
    if (!row) return false
    const btn = [...row.querySelectorAll('button')].find((b) => b.textContent.replace(/\s+/g, '').includes(buttonText))
    if (!btn) return false
    btn.click()
    return true
  }, { rowText, buttonText })
  if (!ok) throw new Error(`clickRowButton failed: ${rowText} / ${buttonText}`)
}

async function getMessageTexts(page) {
  return page.evaluate(() => [...document.querySelectorAll('.el-message')].map((el) => el.textContent.trim()))
}

async function waitForMessage(page, text, timeout = 6000) {
  await page.waitForFunction((t) => [...document.querySelectorAll('.el-message')].some((el) => el.textContent.includes(t)), { timeout }, text)
  return getMessageTexts(page)
}

async function closeMessageBoxConfirm(page) {
  await page.waitForSelector('.el-message-box', { visible: true, timeout: 4000 })
  const clicked = await page.evaluate(() => {
    const btns = [...document.querySelectorAll('.el-message-box__btns button')].filter((b) => b.offsetParent !== null)
    const confirm = btns.find((b) => /确定|确认|退出|删除/.test(b.textContent)) || btns[btns.length - 1]
    if (!confirm) return false
    confirm.click()
    return true
  })
  if (!clicked) throw new Error('message box confirm not found')
  await sleep(350)
}

async function waitLoadingGone(page) {
  await page.waitForFunction(() => !document.querySelector('.el-loading-mask'), { timeout: 6000 }).catch(() => {})
}

async function main() {
  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: 'new',
    args: ['--no-sandbox', '--disable-dev-shm-usage', '--window-size=1440,920', '--font-render-hinting=none'],
    defaultViewport: { width: 1440, height: 900, deviceScaleFactor: 1 }
  })
  const page = await browser.newPage()
  page.on('console', (msg) => {
    if (msg.type() === 'error') consoleErrors.push(msg.text())
  })
  page.on('pageerror', (err) => pageErrors.push(String(err && err.stack ? err.stack : err)))
  page.on('requestfailed', (req) => failedRequests.push(`${req.method()} ${req.url()} ${req.failure()?.errorText || ''}`))

  try {
    // ---------- 1. 登录页 ----------
    await page.goto(`${BASE}/login`, { waitUntil: 'networkidle0', timeout: 30000 })
    await page.waitForSelector('.login-page', { timeout: 10000 })
    await sleep(400)
    await shot(page, 'sv_login.png')
    const brandName = await page.$eval('.brand-name', (el) => el.textContent.trim())
    record('登录页加载与品牌展示', brandName.includes('建筑安全智能监控平台'), brandName)
    const hasInputs = await page.evaluate(() => document.querySelectorAll('.login-form input').length >= 2)
    record('登录表单包含账号与密码输入框', hasInputs)

    // 空提交校验
    await page.click('.submit-btn')
    await sleep(300)
    const errCount = await page.evaluate(() => document.querySelectorAll('.el-form-item__error').length)
    record('登录空提交触发必填校验', errCount >= 2, `校验提示 ${errCount} 条`)

    // 错误密码
    await page.type('input[autocomplete="username"]', 'admin')
    await page.type('input[autocomplete="current-password"]', 'wrong123')
    await page.click('.submit-btn')
    await sleep(500)
    let msgs = await getMessageTexts(page)
    record('错误密码返回业务错误提示', msgs.some((m) => m.includes('用户名或密码错误')), msgs.join(' | '))

    // 正确登录
    await page.click('input[autocomplete="current-password"]', { clickCount: 3 })
    await page.type('input[autocomplete="current-password"]', 'qst123456')
    await page.click('.submit-btn')
    await page.waitForFunction(() => location.pathname === '/home', { timeout: 8000 })
    await page.waitForSelector('.welcome-strip', { timeout: 10000 })
    await waitLoadingGone(page)
    await sleep(900)
    const token = await page.evaluate(() => localStorage.getItem('token'))
    record('正确账号登录并跳转首页', token && token.startsWith('mock-token-admin'), token || '')
    // 清除上一轮登录校验残留的全局提示，避免干扰首页截图
    await page.evaluate(() => document.querySelectorAll('.el-message').forEach((el) => el.remove()))

    // ---------- 2. 首页看板 ----------
    await shot(page, 'sv_home.png')
    const homeStats = await page.evaluate(() => ({
      menus: document.querySelectorAll('.top-nav .nav-trigger').length,
      menuLabels: [...document.querySelectorAll('.top-nav .nav-trigger')].map((btn) => btn.textContent.replace(/\s+/g, '')),
      hasHomeLink: Boolean(document.querySelector('.top-nav .nav-home')),
      env: document.querySelectorAll('.env-card').length,
      devices: document.querySelectorAll('.device-card').length,
      sprays: document.querySelectorAll('.spray-row:not(.spray-head-row)').length,
      alerts: document.querySelectorAll('.alert-item').length,
      chartCanvas: document.querySelectorAll('.chart-box canvas').length,
      mapImg: document.querySelectorAll('.map-wrap img').length,
      kpis: document.querySelectorAll('.quick-stat').length
    }))
    const expectedMenus = ['施工场地', '施工设备', '施工环境', '设备管理', '监测配置']
    record(
      '首页顶部五组下拉菜单与首页入口',
      homeStats.menus === 5 && homeStats.hasHomeLink && JSON.stringify(homeStats.menuLabels) === JSON.stringify(expectedMenus),
      JSON.stringify(homeStats)
    )
    record('环境实时数据 6 项', homeStats.env === 6, `${homeStats.env}`)
    record('设备在线统计 4 类', homeStats.devices === 4, `${homeStats.devices}`)
    record('喷淋记录 5 条', homeStats.sprays === 5, `${homeStats.sprays}`)
    record('实时报警列表 6 条', homeStats.alerts === 6, `${homeStats.alerts}`)
    record('ECharts 安全隐患柱状图已渲染', homeStats.chartCanvas >= 1)
    record('首页现场总览图正常加载', homeStats.mapImg === 1)

    // 下拉菜单展开与点击空白关闭
    const navTriggers = await page.$$('.top-nav .nav-trigger')
    await navTriggers[1].click()
    await sleep(250)
    const dropdownOpen = await page.evaluate(() => {
      const dd = document.querySelector('.nav-dropdown')
      return Boolean(dd) && dd.textContent.includes('塔机监测分析')
    })
    record('点击顶部菜单展开下拉项', dropdownOpen)
    await page.click('.dashboard', { offset: { x: 20, y: 10 } })
    await sleep(200)
    const dropdownClosed = await page.evaluate(() => !document.querySelector('.nav-dropdown'))
    record('点击页面空白处关闭下拉菜单', dropdownClosed)

    // 从设备管理下拉进入设备类型
    const navTriggers2 = await page.$$('.top-nav .nav-trigger')
    await navTriggers2[3].click()
    await sleep(250)
    await clickVisibleByText(page, '.dropdown-item', '设备类型管理')
    await page.waitForFunction(() => location.pathname === '/equipmentType', { timeout: 6000 })
    await page.waitForSelector('.mgr-page .tree-row', { timeout: 10000 })
    await sleep(500)

    // ---------- 3-1 设备类型管理 ----------
    await shot(page, 'sv_category.png')
    const catStats = await page.evaluate(() => ({
      rows: document.querySelectorAll('.tree-row').length,
      active: document.querySelectorAll('.tree-row.active').length,
      title: document.querySelector('.form-title-row h2')?.textContent.trim(),
      code: document.querySelector('.type-form .el-input__inner')?.value,
      formId: document.querySelector('.current-id strong')?.textContent.trim()
    }))
    record('设备类型页树渲染与首项自动选中', catStats.rows >= 7 && catStats.active === 1 && catStats.formId === '100', JSON.stringify(catStats))
    record('设备类型编辑表单回填选中节点数据', catStats.code === 'LARGE' && catStats.title === '编辑设备类型', `${catStats.title} / ${catStats.code}`)

    // 展开/收起
    const beforeCollapse = await page.evaluate(() => document.querySelectorAll('.tree-row').length)
    await page.evaluate(() => {
      const btn = document.querySelector('.tree-row .chevron-btn')
      btn.click()
    })
    await sleep(250)
    const afterCollapse = await page.evaluate(() => document.querySelectorAll('.tree-row').length)
    await page.evaluate(() => document.querySelector('.tree-row .chevron-btn').click())
    await sleep(200)
    record('设备类型树支持展开/收起', afterCollapse < beforeCollapse, `展开 ${beforeCollapse} 行 -> 收起 ${afterCollapse} 行`)

    // 在“施工环境与安防”节点下新增子类型
    const openChildAdd = await page.evaluate(() => {
      const row = [...document.querySelectorAll('.tree-row')].find((el) => el.textContent.includes('施工环境与安防'))
      if (!row) return false
      const btn = [...row.querySelectorAll('.act-btn')].find((b) => b.textContent.includes('新增'))
      if (!btn) return false
      btn.click()
      return true
    })
    if (!openChildAdd) throw new Error('未找到节点新增按钮')
    await sleep(300)
    const addModeTitle = await page.evaluate(() => document.querySelector('.form-title-row h2')?.textContent.trim())
    record('点击节点新增进入新增子类型模式', addModeTitle === '新增设备类型', addModeTitle)
    await setFieldByLabel(page, '类型编号', 'CRANE_DEMO', '.mgr-page')
    await setFieldByLabel(page, '类型名称', '演示新类型', '.mgr-page')
    await shot(page, 'sv_category_add.png')
    await clickVisibleByText(page, '.form-actions button', '保存新增')
    await waitForMessage(page, '新增成功')
    await page.waitForFunction(() => [...document.querySelectorAll('.tree-row')].some((el) => el.textContent.includes('演示新类型')), { timeout: 5000 })
    const addedActive = await page.evaluate(() => document.querySelector('.tree-row.active')?.textContent.includes('演示新类型'))
    record('新增设备类型并自动选中新节点', addedActive)

    // 必填校验：新增空表单
    await clickVisibleByText(page, '.page-head button', '新增顶级类型')
    await sleep(250)
    await clickVisibleByText(page, '.form-actions button', '保存新增')
    await sleep(300)
    const reqErrors = await page.evaluate(() => document.querySelectorAll('.type-form .el-form-item__error').length)
    record('设备类型必填校验生效', reqErrors >= 2, `${reqErrors} 条提示`)
    await clickVisibleByText(page, '.form-actions button', '取消新增')
    await sleep(200)

    // 删除刚新增的类型
    const delDemo = await page.evaluate(() => {
      const row = [...document.querySelectorAll('.tree-row')].find((el) => el.textContent.includes('演示新类型'))
      if (!row) return false
      const btn = [...row.querySelectorAll('.act-btn')].find((b) => b.textContent.includes('删除'))
      if (!btn) return false
      btn.click()
      return true
    })
    if (!delDemo) throw new Error('未找到演示新类型删除按钮')
    await closeMessageBoxConfirm(page)
    await waitForMessage(page, '删除成功')
    await page.waitForFunction(() => ![...document.querySelectorAll('.tree-row')].some((el) => el.textContent.includes('演示新类型')), { timeout: 5000 })
    record('删除设备类型成功并刷新树', true)

    // 子节点保护：顶级节点不展示删除按钮
    const rootDeleteBtns = await page.evaluate(() => {
      const rootRow = [...document.querySelectorAll('.tree-row')].find((el) => el.querySelector('.chevron-btn'))
      return rootRow ? rootRow.querySelectorAll('.act-btn.del').length : -1
    })
    record('含子项的节点隐藏删除按钮（子项保护）', rootDeleteBtns === 0, `root delete buttons = ${rootDeleteBtns}`)

    // ---------- 3-2 设备位置管理（整页刷新验证 History 路由） ----------
    await page.goto(`${BASE}/equipmentLocation`, { waitUntil: 'networkidle0', timeout: 30000 })
    await page.waitForSelector('.mgr-page .tree-row', { timeout: 10000 })
    await sleep(500)
    await shot(page, 'sv_location.png')
    const locStats = await page.evaluate(() => ({
      title: document.querySelector('.page-head h1')?.textContent.trim(),
      rows: document.querySelectorAll('.tree-row').length,
      active: document.querySelectorAll('.tree-row.active').length,
      code: document.querySelector('.location-form .el-input__inner')?.value,
      pathname: location.pathname,
      formId: document.querySelector('.current-id strong')?.textContent.trim()
    }))
    record('刷新后仍保持登录并加载设备位置页', locStats.pathname === '/equipmentLocation' && locStats.title === '设备位置管理', JSON.stringify(locStats))
    record('设备位置树自动选中首项并回填', locStats.active === 1 && locStats.formId === '1' && locStats.code === 'SITE', JSON.stringify(locStats))

    // 删除受设备保护的位置 -> 后端返回错误
    const deleteProtected = await page.evaluate(() => {
      const row = [...document.querySelectorAll('.tree-row')].find((el) => el.textContent.includes('1#楼施工区'))
      if (!row) return false
      const btn = [...row.querySelectorAll('.act-btn')].find((b) => b.textContent.includes('删除'))
      if (!btn) return false
      btn.click()
      return true
    })
    if (!deleteProtected) throw new Error('未找到 1#楼施工区 删除按钮')
    await closeMessageBoxConfirm(page)
    await waitForMessage(page, '存在设备')
    record('删除已绑定设备的位置被拦截并提示', true)

    // 新增位置到根节点下并删除
    await page.evaluate(() => {
      const rootRow = document.querySelector('.tree-row')
      rootRow.dispatchEvent(new MouseEvent('mouseenter', { bubbles: true }))
      const btn = rootRow.querySelector('.act-btn.add')
      btn.click()
    })
    await sleep(300)
    const locAddTitle = await page.evaluate(() => document.querySelector('.form-title-row h2')?.textContent.trim())
    await setFieldByLabel(page, '位置编号', 'DEMO-ZONE', '.mgr-page')
    await setFieldByLabel(page, '位置名称', '演示施工区', '.mgr-page')
    await clickVisibleByText(page, '.form-actions button', '保存新增')
    await waitForMessage(page, '新增成功')
    await page.waitForFunction(() => [...document.querySelectorAll('.tree-row')].some((el) => el.textContent.includes('演示施工区')), { timeout: 5000 })
    record('新增设备位置并出现在位置树', locAddTitle === '新增设备位置')
    const delLoc = await page.evaluate(() => {
      const row = [...document.querySelectorAll('.tree-row')].find((el) => el.textContent.includes('演示施工区'))
      if (!row) return false
      const btn = [...row.querySelectorAll('.act-btn')].find((b) => b.textContent.includes('删除'))
      if (!btn) return false
      btn.click()
      return true
    })
    if (!delLoc) throw new Error('未找到 演示施工区 删除按钮')
    await closeMessageBoxConfirm(page)
    await waitForMessage(page, '删除成功')
    record('删除无子项且无设备的空闲位置成功', true)

    // ---------- 3-3 设备参数管理 ----------
    await page.goto(`${BASE}/equipmentAssets`, { waitUntil: 'networkidle0', timeout: 30000 })
    await page.waitForSelector('.table-panel .el-table__body-wrapper tbody tr', { timeout: 10000 })
    await sleep(500)
    await shot(page, 'sv_assets.png')
    const assetStats = await page.evaluate(() => ({
      rows: document.querySelectorAll('.el-table__body-wrapper tbody tr').length,
      switches: document.querySelectorAll('.el-table__body-wrapper .el-switch').length,
      treeRows: document.querySelectorAll('.type-panel .tree-row').length,
      allCount: document.querySelector('.all-count')?.textContent.trim(),
      title: document.querySelector('.page-head h1')?.textContent.trim()
    }))
    record('设备管理页加载 6 台设备与状态开关', assetStats.rows === 6 && assetStats.switches === 6 && assetStats.allCount === '6', JSON.stringify(assetStats))
    record('设备类型筛选面板渲染', assetStats.treeRows >= 5 && assetStats.title === '设备参数管理', `treeRows=${assetStats.treeRows}`)

    // 类型筛选：塔吊监测
    await clickVisibleByText(page, '.type-panel .tree-row', '塔吊监测')
    await sleep(300)
    const towerRows = await page.evaluate(() => document.querySelectorAll('.el-table__body-wrapper tbody tr').length)
    record('按设备类型筛选（塔吊监测）', towerRows === 2, `${towerRows} 行`)
    // 再次点击取消筛选
    await clickVisibleByText(page, '.type-panel .tree-row', '塔吊监测')
    await sleep(250)
    const allRows = await page.evaluate(() => document.querySelectorAll('.el-table__body-wrapper tbody tr').length)
    record('再次点击类型取消筛选恢复全部设备', allRows === 6, `${allRows} 行`)

    // 关键词搜索
    await page.type('.search-box input', '升降机')
    await sleep(300)
    const searchRows = await page.evaluate(() => document.querySelectorAll('.el-table__body-wrapper tbody tr').length)
    record('关键词搜索设备', searchRows === 1, `${searchRows} 行`)
    await page.click('.search-box .clear-btn')
    await sleep(250)

    // 新增设备弹窗 & 必填校验
    await clickVisibleByText(page, '.head-actions button', '新增设备')
    await page.waitForSelector('.el-dialog', { visible: true, timeout: 4000 })
    await sleep(350)
    const dialogTitle = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find((d) => d.offsetParent !== null)
      return dlg?.querySelector('.el-dialog__title')?.textContent.trim()
    })
    record('打开新增设备弹窗', dialogTitle === '新增设备', dialogTitle)
    await clickVisibleByText(page, '.dialog-footer button', '保存设备')
    await sleep(400)
    const emptyWarn = await getMessageTexts(page)
    const dialogErrCount = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find((d) => d.offsetParent !== null)
      return dlg ? dlg.querySelectorAll('.el-form-item__error').length : 0
    })
    record('新增设备必填校验触发', dialogErrCount >= 5 && emptyWarn.some((m) => m.includes('完善表单')), `${dialogErrCount} 条字段提示`)

    // 填写基础字段
    await setFieldByLabel(page, '设备名称', '测试塔吊')
    await setFieldByLabel(page, '设备编号', 'T-TEST')
    // 设备类型
    await clickFormLabelControl(page, '设备类型', '.el-select__wrapper')
    await sleep(300)
    await clickVisibleByText(page, '.el-select-dropdown__item', '塔吊监测')
    await sleep(300)
    const towerSectionShown = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find((d) => d.offsetParent !== null)
      return Boolean(dlg) && dlg.textContent.includes('塔吊扩展参数') && dlg.querySelectorAll('.el-input-number').length >= 6
    })
    record('选择塔吊类型后动态展示塔吊扩展参数', towerSectionShown)
    // 安装位置（树形下拉）
    await clickFormLabelControl(page, '安装位置', '.el-select__wrapper')
    await sleep(350)
    await clickVisibleByText(page, '.el-tree-node__content', '塔吊作业区')
    await sleep(300)
    await setFieldByLabel(page, '品牌', '测试品牌')
    await setFieldByLabel(page, '规格型号', 'TEST-1')
    await setFieldByLabel(page, '设备型号', 'T1')
    // 修改一个扩展参数
    const extSet = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find((d) => d.offsetParent !== null)
      const item = [...dlg.querySelectorAll('.el-form-item')].find((el) => el.querySelector('.el-form-item__label')?.textContent.includes('前向臂长'))
      const input = item?.querySelector('input')
      if (!input) return false
      const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set
      setter.call(input, '60')
      input.dispatchEvent(new Event('input', { bubbles: true }))
      input.dispatchEvent(new Event('change', { bubbles: true }))
      input.dispatchEvent(new Event('blur', { bubbles: true }))
      return true
    })
    record('塔吊扩展参数可编辑', extSet)
    await shot(page, 'sv_assets_add.png')
    await clickVisibleByText(page, '.dialog-footer button', '保存设备')
    await waitForMessage(page, '设备新增成功')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-table__body-wrapper tbody tr')].some((tr) => tr.textContent.includes('测试塔吊')), { timeout: 6000 })
    await sleep(400)
    const newRowText = await page.evaluate(() => {
      const row = [...document.querySelectorAll('.el-table__body-wrapper tbody tr')].find((tr) => tr.textContent.includes('测试塔吊'))
      return row ? row.textContent.replace(/\s+/g, ' ').trim() : ''
    })
    record('新增设备成功并显示在列表', newRowText.includes('T-TEST') && newRowText.includes('塔吊监测') && newRowText.includes('塔吊作业区'), newRowText)

    // 编辑新增的设备，验证回填扩展参数
    await clickRowButton(page, '测试塔吊', '编辑')
    await page.waitForSelector('.el-dialog', { visible: true, timeout: 4000 })
    await sleep(400)
    const editName = await getFieldValueByLabel(page, '设备名称')
    const editCode = await getFieldValueByLabel(page, '设备编号')
    const editArm = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find((d) => d.offsetParent !== null)
      const item = [...dlg.querySelectorAll('.el-form-item')].find((el) => el.querySelector('.el-form-item__label')?.textContent.includes('前向臂长'))
      return item?.querySelector('input')?.value
    })
    record('编辑设备回填基础字段与扩展参数', editName === '测试塔吊' && editCode === 'T-TEST' && Number(editArm) === 60, `${editName}/${editCode}/${editArm}`)
    await setFieldByLabel(page, '设备名称', '测试塔吊-已编辑')
    await clickVisibleByText(page, '.dialog-footer button', '保存设备')
    await waitForMessage(page, '保存成功')
    await page.waitForFunction(() => [...document.querySelectorAll('.el-table__body-wrapper tbody tr')].some((tr) => tr.textContent.includes('测试塔吊-已编辑')), { timeout: 6000 })
    record('编辑设备保存成功并更新列表', true)

    // 启用开关切换
    await page.evaluate(() => {
      const row = [...document.querySelectorAll('.el-table__body-wrapper tbody tr')].find((tr) => tr.textContent.includes('测试塔吊-已编辑'))
      const sw = row?.querySelector('.el-switch')
      if (sw) sw.click()
    })
    await waitForMessage(page, '已停用')
    await sleep(300)
    const switchedText = await page.evaluate(() => {
      const row = [...document.querySelectorAll('.el-table__body-wrapper tbody tr')].find((tr) => tr.textContent.includes('测试塔吊-已编辑'))
      return row ? row.textContent.replace(/\s+/g, ' ').trim() : ''
    })
    record('列表启用开关可切换停用状态', switchedText.includes('已停用'), switchedText)

    // 对接配置
    await clickRowButton(page, '测试塔吊-已编辑', '对接配置')
    await page.waitForSelector('.el-dialog', { visible: true, timeout: 4000 })
    await sleep(350)
    const connectTitle = await page.evaluate(() => {
      const dlg = [...document.querySelectorAll('.el-dialog')].find((d) => d.offsetParent !== null)
      return dlg?.querySelector('.el-dialog__title')?.textContent.trim()
    })
    await setFieldByLabel(page, '平台设备编码', 'TCP-TEST-001')
    await setFieldByLabel(page, '平面坐标', '-8,12')
    await clickVisibleByText(page, '.dialog-footer button', '保存对接配置')
    await waitForMessage(page, '对接配置保存成功')
    await sleep(300)
    const connectClosed = await page.evaluate(() => [...document.querySelectorAll('.el-dialog')].every((d) => d.offsetParent === null))
    record('设备对接配置保存成功并关闭弹窗', connectTitle === '设备对接配置' && connectClosed, connectTitle || '')

    // 删除测试设备
    await clickRowButton(page, '测试塔吊-已编辑', '删除')
    await closeMessageBoxConfirm(page)
    await waitForMessage(page, '设备删除成功')
    await page.waitForFunction(() => ![...document.querySelectorAll('.el-table__body-wrapper tbody tr')].some((tr) => tr.textContent.includes('测试塔吊-已编辑')), { timeout: 6000 })
    const rowsAfterDelete = await page.evaluate(() => document.querySelectorAll('.el-table__body-wrapper tbody tr').length)
    record('删除测试设备后列表恢复 6 台', rowsAfterDelete === 6, `${rowsAfterDelete} 行`)

    // ---------- 退出登录与路由守卫 ----------
    await page.goto(`${BASE}/home`, { waitUntil: 'networkidle0', timeout: 30000 })
    await page.waitForSelector('.user-trigger', { timeout: 8000 })
    await sleep(500)
    await page.click('.user-trigger')
    await sleep(300)
    await clickVisibleByText(page, '.el-dropdown-menu__item', '退出登录')
    await closeMessageBoxConfirm(page)
    await page.waitForFunction(() => location.pathname === '/login', { timeout: 6000 })
    const afterLogout = await page.evaluate(() => ({ token: localStorage.getItem('token'), path: location.pathname }))
    record('用户菜单退出登录并清除 token', afterLogout.token === null && afterLogout.path === '/login', JSON.stringify(afterLogout))

    await page.goto(`${BASE}/equipmentAssets`, { waitUntil: 'networkidle0', timeout: 30000 })
    await page.waitForFunction(() => location.pathname === '/login', { timeout: 6000 })
    record('未登录访问设备管理被路由守卫重定向登录页', true)
    await shot(page, 'sv_login_final.png')

    // 页面错误汇总
    const realConsoleErrors = consoleErrors.filter((t) => !t.includes('favicon') && !t.includes('Failed to load resource: the server responded with a status of 404'))
    record('浏览器控制台无运行时错误', realConsoleErrors.length === 0 && pageErrors.length === 0, [...realConsoleErrors, ...pageErrors].slice(0, 3).join(' || '))
    record('无失败网络请求', failedRequests.length === 0, failedRequests.slice(0, 3).join(' || '))
  } catch (error) {
    record('测试脚本异常中断', false, error.message)
    console.error(error)
    try { await shot(page, 'sv_error.png') } catch (e) { /* ignore */ }
  } finally {
    await browser.close()
  }

  const passed = results.filter((r) => r.pass).length
  const failed = results.length - passed
  console.log(`\n===== VUE UI RESULT: ${passed}/${results.length} passed, ${failed} failed =====`)
  if (consoleErrors.length) console.log('CONSOLE ERRORS:', JSON.stringify(consoleErrors.slice(0, 10), null, 2))
  if (pageErrors.length) console.log('PAGE ERRORS:', JSON.stringify(pageErrors.slice(0, 10), null, 2))
  if (failedRequests.length) console.log('FAILED REQUESTS:', JSON.stringify(failedRequests.slice(0, 10), null, 2))
  fs.writeFileSync(path.join(SHOT_DIR, 'safety_vue_ui_results.json'), JSON.stringify({ results, consoleErrors, pageErrors, failedRequests }, null, 2), 'utf8')
  process.exit(failed > 0 ? 1 : 0)
}

main()