<template>
  <div class="login-page">
    <div class="login-shell">
      <!-- 左侧品牌区 -->
      <section class="brand-panel">
        <div class="brand-grid"></div>
        <div class="brand-glow glow-1"></div>
        <div class="brand-glow glow-2"></div>

        <div class="brand-top">
          <img :src="logo" alt="平台 Logo" class="brand-logo" />
          <div>
            <div class="brand-name">建筑安全智能监控平台</div>
            <div class="brand-en">INTELLIGENT CONSTRUCTION SAFETY</div>
          </div>
        </div>

        <div class="brand-main">
          <p class="brand-eyebrow">智慧工地 · 安全可视化管理中枢</p>
          <h1>
            让每一处工地风险<br />
            <span>看得见、管得住</span>
          </h1>
          <p class="brand-desc">
            融合塔吊监测、升降机监测、高支模、深基坑与环境监测等多维数据，为项目安全管理提供实时、直观、可追溯的数字化支撑。
          </p>

          <div class="feature-list">
            <div class="feature-item">
              <div class="feature-icon">
                <svg viewBox="0 0 24 24" fill="none"><path d="M12 3l7 3v5c0 4.6-2.9 8.4-7 10-4.1-1.6-7-5.4-7-10V6l7-3z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M9 12l2 2 4-4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>
              </div>
              <div>
                <h3>全设备实时监测</h3>
                <p>设备运行状态一屏总览，异常预警及时触达</p>
              </div>
            </div>
            <div class="feature-item">
              <div class="feature-icon">
                <svg viewBox="0 0 24 24" fill="none"><path d="M4 19V9m5 10V5m6 14v-7m5 7V8" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/><path d="M3 19h18" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
              </div>
              <div>
                <h3>安全隐患趋势分析</h3>
                <p>多类型隐患分类统计，辅助安全决策</p>
              </div>
            </div>
            <div class="feature-item">
              <div class="feature-icon">
                <svg viewBox="0 0 24 24" fill="none"><rect x="3" y="4" width="18" height="14" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="M8 21h8M12 18v3" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><path d="M7 12l3-3 2.5 2.5L17 7" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"/></svg>
              </div>
              <div>
                <h3>3D 可视化孪生</h3>
                <p>塔吊作业参数与三维模型实时联动</p>
              </div>
            </div>
          </div>
        </div>

        <div class="brand-foot">
          <span>设备接入</span><span>数据采集</span><span>智能预警</span><span>闭环处置</span>
        </div>
      </section>

      <!-- 右侧登录区 -->
      <section class="form-panel">
        <div class="form-wrap">
          <div class="form-head">
            <div class="form-badge">
              <img :src="logo" alt="" />
            </div>
            <h2>欢迎登录</h2>
            <p>请使用您的平台账号进入监控中心</p>
          </div>

          <el-form
            ref="loginForm"
            :model="loginForm"
            :rules="loginRules"
            class="login-form"
            label-position="top"
            size="large"
            @submit.prevent="handleLogin"
          >
            <el-form-item prop="username">
              <template #label><span class="field-label">账号</span></template>
              <el-input
                v-model="loginForm.username"
                placeholder="请输入登录账号"
                clearable
                autocomplete="username"
                @keyup.enter="handleLogin"
              >
                <template #prefix>
                  <svg class="input-icon" viewBox="0 0 24 24" fill="none"><circle cx="12" cy="8" r="4" stroke="currentColor" stroke-width="1.8"/><path d="M4 20c1.2-3.6 4.2-5.5 8-5.5s6.8 1.9 8 5.5" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
                </template>
              </el-input>
            </el-form-item>

            <el-form-item prop="password">
              <template #label><span class="field-label">密码</span></template>
              <el-input
                v-model="loginForm.password"
                :type="showPassword ? 'text' : 'password'"
                placeholder="请输入登录密码"
                autocomplete="current-password"
                @keyup.enter="handleLogin"
              >
                <template #prefix>
                  <svg class="input-icon" viewBox="0 0 24 24" fill="none"><rect x="5" y="10" width="14" height="10" rx="2" stroke="currentColor" stroke-width="1.8"/><path d="M8 10V7a4 4 0 118 0v3" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
                </template>
                <template #suffix>
                  <button type="button" class="pwd-toggle" :aria-label="showPassword ? '隐藏密码' : '显示密码'" @click="showPassword = !showPassword">
                    <svg v-if="!showPassword" viewBox="0 0 24 24" fill="none"><path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z" stroke="currentColor" stroke-width="1.7"/><circle cx="12" cy="12" r="3" stroke="currentColor" stroke-width="1.7"/></svg>
                    <svg v-else viewBox="0 0 24 24" fill="none"><path d="M3 3l18 18M10.6 6.1A10.6 10.6 0 0112 6c6 0 9.5 6 9.5 6a16.4 16.4 0 01-3.2 3.8M6.3 7.8A16.8 16.8 0 002.5 12s3.5 6 9.5 6c1.2 0 2.3-.2 3.3-.6" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><path d="M9.9 9.9a3 3 0 004.2 4.2" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>
                  </button>
                </template>
              </el-input>
            </el-form-item>

            <div class="form-options">
              <label class="remember">
                <input v-model="rememberAccount" type="checkbox" />
                <span>记住账号</span>
              </label>
              <span class="demo-hint" @click="fillDemo">填入演示账号</span>
            </div>

            <button type="button" class="submit-btn" :disabled="loading" @click="handleLogin">
              <span v-if="loading" class="spinner"></span>
              {{ loading ? '登录中...' : '登 录' }}
            </button>
          </el-form>

          <div class="demo-card">
            <div class="demo-title">演示账号</div>
            <div class="demo-row"><span>管理员</span><code>admin / qst123456</code></div>
            <div class="demo-row"><span>安全员</span><code>safety / 123456</code></div>
          </div>

          <p class="form-tip">登录即表示您已阅读并同意平台数据安全使用规范</p>
        </div>
      </section>
    </div>
  </div>
</template>

<script>
import { login } from '@/api/login'
import logo from '@/assets/img/logo.svg'

export default {
  name: 'LoginPage',
  data() {
    const savedUsername = localStorage.getItem('remember_username') || ''
    return {
      logo,
      loading: false,
      showPassword: false,
      rememberAccount: Boolean(savedUsername),
      loginForm: {
        username: savedUsername,
        password: ''
      },
      loginRules: {
        username: [
          { required: true, message: '请输入登录账号', trigger: 'blur' },
          { min: 3, max: 20, message: '账号长度需为 3 到 20 个字符', trigger: 'blur' }
        ],
        password: [
          { required: true, message: '请输入登录密码', trigger: 'blur' },
          { min: 6, max: 20, message: '密码长度需为 6 到 20 个字符', trigger: 'blur' }
        ]
      }
    }
  },
  methods: {
    fillDemo() {
      this.loginForm.username = 'admin'
      this.loginForm.password = 'qst123456'
      this.$nextTick(() => this.$refs.loginForm?.clearValidate())
    },
    handleLogin() {
      if (this.loading) return
      this.$refs.loginForm.validate(async (valid) => {
        if (!valid) return
        this.loading = true
        try {
          const response = await login({
            username: this.loginForm.username.trim(),
            password: this.loginForm.password
          })
          if (response && response.code === 0) {
            const { adminToken, user } = response.data || {}
            this.$store.commit('setToken', adminToken)
            this.$store.commit('setUser', user || null)
            if (this.rememberAccount) {
              localStorage.setItem('remember_username', this.loginForm.username.trim())
            } else {
              localStorage.removeItem('remember_username')
            }
            this.$message.success('登录成功')
            const redirect = this.$route.query.redirect
            this.$router.push(typeof redirect === 'string' && redirect.startsWith('/') ? redirect : '/home')
          } else {
            this.$message.error(response?.msg || '用户名或密码错误')
          }
        } catch (error) {
          // HTTP 层错误已由请求拦截器统一提示
          console.error('登录失败:', error)
        } finally {
          this.loading = false
        }
      })
    }
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at 12% 18%, rgba(56, 189, 248, 0.14), transparent 42%),
    radial-gradient(circle at 88% 82%, rgba(37, 99, 235, 0.12), transparent 46%),
    #eef4fb;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px;
}

.login-shell {
  width: min(1180px, 100%);
  min-height: 660px;
  display: grid;
  grid-template-columns: 1.08fr 1fr;
  background: #fff;
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 30px 70px -24px rgba(15, 45, 74, 0.35), 0 6px 20px rgba(15, 45, 74, 0.06);
}

/* ---------- 品牌区 ---------- */
.brand-panel {
  position: relative;
  overflow: hidden;
  padding: 40px 44px 34px;
  background: linear-gradient(155deg, #071c31 0%, #0d2f4f 48%, #124170 100%);
  color: #fff;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.brand-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(148, 197, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 197, 255, 0.08) 1px, transparent 1px);
  background-size: 44px 44px;
  mask-image: linear-gradient(to bottom, rgba(0, 0, 0, 0.9), transparent 82%);
}

.brand-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(10px);
  pointer-events: none;
}
.glow-1 {
  width: 360px;
  height: 360px;
  right: -120px;
  top: -110px;
  background: radial-gradient(circle, rgba(56, 189, 248, 0.3), transparent 68%);
}
.glow-2 {
  width: 320px;
  height: 320px;
  left: -100px;
  bottom: -120px;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.28), transparent 68%);
}

.brand-top {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}
.brand-logo {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  box-shadow: 0 8px 20px rgba(2, 12, 24, 0.35);
}
.brand-name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 1px;
}
.brand-en {
  margin-top: 2px;
  font-size: 9px;
  letter-spacing: 2.2px;
  color: #8fbfe6;
}

.brand-main {
  position: relative;
  z-index: 1;
  padding: 28px 0 18px;
}
.brand-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 18px;
  padding: 6px 14px;
  border: 1px solid rgba(125, 211, 252, 0.35);
  border-radius: 999px;
  background: rgba(14, 116, 184, 0.18);
  color: #bae6fd;
  font-size: 12px;
  letter-spacing: 1px;
}
.brand-eyebrow::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #38bdf8;
  box-shadow: 0 0 0 4px rgba(56, 189, 248, 0.18);
}
.brand-main h1 {
  margin: 0;
  font-size: 38px;
  line-height: 1.34;
  font-weight: 800;
  letter-spacing: 1px;
}
.brand-main h1 span {
  background: linear-gradient(90deg, #7dd3fc, #bfdbfe 55%, #fff);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.brand-desc {
  margin: 18px 0 26px;
  max-width: 430px;
  color: #a9c6df;
  font-size: 13.5px;
  line-height: 1.9;
}

.feature-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.feature-item {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 11px 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.055);
  border: 1px solid rgba(148, 197, 255, 0.13);
  backdrop-filter: blur(4px);
}
.feature-icon {
  flex: none;
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  color: #7dd3fc;
  background: rgba(56, 189, 248, 0.13);
  border: 1px solid rgba(56, 189, 248, 0.22);
}
.feature-icon svg {
  width: 20px;
  height: 20px;
}
.feature-item h3 {
  margin: 0 0 2px;
  font-size: 14px;
  font-weight: 600;
  color: #f0f9ff;
}
.feature-item p {
  margin: 0;
  font-size: 12px;
  color: #8fb2cf;
}

.brand-foot {
  position: relative;
  z-index: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 22px;
  border-top: 1px solid rgba(148, 197, 255, 0.14);
}
.brand-foot span {
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 11.5px;
  color: #9fc8ea;
  background: rgba(255, 255, 255, 0.06);
}

/* ---------- 表单区 ---------- */
.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 46px;
  background: #fff;
}
.form-wrap {
  width: 100%;
  max-width: 380px;
}
.form-head {
  margin-bottom: 26px;
}
.form-badge {
  display: none;
  width: 46px;
  height: 46px;
  margin-bottom: 14px;
}
.form-badge img {
  width: 100%;
  height: 100%;
}
.form-head h2 {
  margin: 0;
  font-size: 28px;
  font-weight: 800;
  color: #0f2d4a;
  letter-spacing: 2px;
}
.form-head p {
  margin: 8px 0 0;
  font-size: 13px;
  color: #7b8da3;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 20px;
}
.login-form :deep(.el-form-item__label) {
  display: inline-flex;
  align-items: center;
  padding-bottom: 6px;
  line-height: 1.2;
  font-weight: 600;
}
.login-form :deep(.el-form-item.is-required:not(.is-no-asterisk) > .el-form-item__label::before) {
  display: none;
}
.field-label {
  font-size: 13px;
  color: #2e4364;
}
.field-label::before {
  content: '*';
  margin-right: 4px;
  color: #f56c6c;
  font-weight: 700;
}
.login-form :deep(.el-input__wrapper) {
  min-height: 46px;
  padding: 0 14px;
  border-radius: 10px;
  background: #f6f9fc;
  box-shadow: 0 0 0 1px #d9e4ef inset;
  transition: all 0.2s ease;
}
.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #a8c4df inset;
}
.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px #2563eb inset, 0 0 0 4px rgba(37, 99, 235, 0.1);
}
.login-form :deep(.el-input__inner) {
  color: #132c47;
  font-size: 14px;
}
.input-icon {
  width: 18px;
  height: 18px;
  color: #8ea4bb;
}
.pwd-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 4px;
  border: none;
  background: transparent;
  color: #8ea4bb;
  cursor: pointer;
  border-radius: 6px;
  transition: color 0.2s;
}
.pwd-toggle:hover {
  color: #2563eb;
}
.pwd-toggle svg {
  width: 18px;
  height: 18px;
}

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
  font-size: 13px;
}
.remember {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: #5b7189;
  cursor: pointer;
  user-select: none;
}
.remember input {
  width: 15px;
  height: 15px;
  accent-color: #2563eb;
  cursor: pointer;
}
.demo-hint {
  color: #2563eb;
  cursor: pointer;
  font-weight: 500;
}
.demo-hint:hover {
  text-decoration: underline;
}

.submit-btn {
  width: 100%;
  height: 48px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: none;
  border-radius: 10px;
  background: linear-gradient(90deg, #1d4ed8, #2563eb 55%, #0ea5e9);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 2px;
  cursor: pointer;
  box-shadow: 0 12px 24px -10px rgba(37, 99, 235, 0.65);
  transition: transform 0.18s ease, box-shadow 0.18s ease, filter 0.18s ease;
}
.submit-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  filter: brightness(1.05);
  box-shadow: 0 16px 28px -10px rgba(37, 99, 235, 0.7);
}
.submit-btn:active:not(:disabled) {
  transform: translateY(0);
}
.submit-btn:disabled {
  opacity: 0.72;
  cursor: not-allowed;
}
.spinner {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255, 255, 255, 0.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}

.demo-card {
  margin-top: 22px;
  padding: 13px 15px;
  border-radius: 12px;
  background: #f4f8fd;
  border: 1px dashed #c6d9ed;
}
.demo-title {
  font-size: 12px;
  font-weight: 700;
  color: #46617d;
  margin-bottom: 8px;
  letter-spacing: 0.5px;
}
.demo-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 12.5px;
  line-height: 2;
  color: #647b93;
}
.demo-row code {
  padding: 2px 8px;
  border-radius: 6px;
  background: #e7f0fa;
  color: #1e3a5f;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
}
.form-tip {
  margin: 18px 0 0;
  text-align: center;
  font-size: 11.5px;
  color: #9aaabc;
}

@media (max-width: 960px) {
  .login-shell {
    grid-template-columns: 1fr;
    max-width: 520px;
    min-height: auto;
  }
  .brand-panel {
    display: none;
  }
  .form-badge {
    display: block;
  }
  .form-panel {
    padding: 36px 30px;
  }
}
@media (max-width: 480px) {
  .login-page {
    padding: 14px;
  }
  .form-panel {
    padding: 28px 20px;
  }
}
</style>