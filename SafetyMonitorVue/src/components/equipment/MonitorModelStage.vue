<template>
  <div ref="wrapper" class="model-stage" :class="[`stage-${kind}`, { 'is-fallback': webglError }]">
    <div ref="container" class="model-canvas-host" data-testid="model-canvas-host"></div>

    <div v-if="webglError" class="model-fallback" data-testid="model-fallback">
      <svg v-if="kind === 'formwork'" viewBox="0 0 360 220" fill="none" aria-hidden="true">
        <rect x="54" y="42" width="252" height="18" rx="4" fill="#40e0d0" fill-opacity="0.55" stroke="#18a99e" />
        <g stroke="#4169e1" stroke-width="3" stroke-linecap="round">
          <path d="M70 146L84 62M112 146L122 62M154 146L158 62M196 146L194 62M238 146L230 62M280 146L266 62" />
          <path d="M72 146L278 146M78 108L274 108M84 68L268 68" stroke-width="2" />
          <path d="M70 146L278 146M112 146L266 62M154 146L262 62M238 146L84 62" stroke-width="1.6" opacity="0.45" />
        </g>
        <g fill="#ffd700">
          <circle cx="158" cy="62" r="5" />
        </g>
      </svg>
      <svg v-else viewBox="0 0 360 220" fill="none" aria-hidden="true">
        <path d="M52 76L180 38L308 76L180 118L52 76Z" fill="#8fbc8f" fill-opacity="0.45" stroke="#5c9a5c" />
        <path d="M92 78L180 54L268 78L180 104L92 78Z" fill="#f5f5f5" stroke="#0a3d91" stroke-width="2" />
        <path d="M100 80L180 58L260 80L180 102L100 80Z" fill="#e9eef5" stroke="#7b1fa2" stroke-width="2" />
        <path d="M72 126L180 96L288 126L180 158L72 126Z" fill="#d8dde4" stroke="#696969" stroke-width="2" />
        <g stroke="#7b1fa2" stroke-width="1.6" opacity="0.8">
          <path d="M104 94L256 94M118 102L242 102M132 110L228 110M146 118L214 118" />
          <path d="M126 88L126 134M156 80L156 144M186 74L186 152M216 80L216 144M246 88L246 134" />
        </g>
      </svg>
      <div class="fallback-text">
        <strong>三维模型暂不可用</strong>
        <span>当前环境未启用 WebGL，左侧实时监测数据与右侧统计图表不受影响</span>
      </div>
    </div>

    <div v-if="!webglError" class="stage-toolbar">
      <span class="stage-hint">拖拽旋转 · 滚轮缩放 · 右键平移</span>
      <button type="button" class="stage-reset" data-testid="model-reset-view" @click="resetView">重置视角</button>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/addons/controls/OrbitControls.js'
import { CSS2DRenderer } from 'three/addons/renderers/CSS2DRenderer.js'
import {
  buildFormworkModel,
  buildFoundationModel,
  disposeObject3D
} from '@/utils/monitorModels'

const props = defineProps({
  kind: {
    type: String,
    default: 'formwork',
    validator: (value) => ['formwork', 'foundation'].includes(value)
  },
  config: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['ready', 'fallback'])

const wrapper = ref(null)
const container = ref(null)
const webglError = ref(false)

let scene = null
let camera = null
let renderer = null
let labelRenderer = null
let controls = null
let modelGroup = null
let rafId = 0
let resizeObserver = null
let resizeHandler = null
let sceneReady = false
let lastFitKey = ''

function getDefaultView() {
  if (props.kind === 'foundation') {
    const depth = Number(props.config?.depth) || 10
    return {
      position: [30, 30, 30],
      target: [0, -depth * 0.32, 0],
      near: 0.1,
      far: 260,
      minDistance: 8,
      maxDistance: 150
    }
  }
  const height = Number(props.config?.height) || 8.4
  return {
    position: [10, 11, -10],
    target: [0, height * 0.46, 0],
    near: 0.1,
    far: 1000,
    minDistance: 5,
    maxDistance: 90
  }
}

function sizeOf() {
  const rect = wrapper.value?.getBoundingClientRect()
  return {
    width: Math.max(1, Math.round(rect?.width || 1)),
    height: Math.max(1, Math.round(rect?.height || 1))
  }
}

function initScene() {
  if (!container.value || !wrapper.value) return
  try {
    scene = new THREE.Scene()
    scene.background = new THREE.Color(0xf5f5f5)

    const view = getDefaultView()
    const { width, height } = sizeOf()
    camera = new THREE.PerspectiveCamera(60, width / height, view.near, view.far)
    camera.position.set(...view.position)

    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: false })
    if (!renderer || !renderer.getContext()) throw new Error('WebGL context unavailable')
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
    renderer.setSize(width, height)
    renderer.domElement.style.position = 'relative'
    renderer.domElement.style.zIndex = '1'
    renderer.domElement.style.display = 'block'
    container.value.appendChild(renderer.domElement)

    labelRenderer = new CSS2DRenderer()
    labelRenderer.setSize(width, height)
    labelRenderer.domElement.style.position = 'absolute'
    labelRenderer.domElement.style.top = '0'
    labelRenderer.domElement.style.left = '0'
    labelRenderer.domElement.style.pointerEvents = 'none'
    labelRenderer.domElement.style.zIndex = '2'
    container.value.appendChild(labelRenderer.domElement)

    controls = new OrbitControls(camera, renderer.domElement)
    controls.enableDamping = true
    controls.dampingFactor = 0.1
    controls.enableRotate = true
    controls.enableZoom = true
    controls.enablePan = true
    controls.minDistance = view.minDistance
    controls.maxDistance = view.maxDistance
    controls.maxPolarAngle = Math.PI * 0.495
    controls.target.set(...view.target)
    controls.update()

    addLights()

    modelGroup = new THREE.Group()
    modelGroup.name = props.kind === 'formwork' ? 'formworkGroup' : 'foundationGroup'
    scene.add(modelGroup)

    sceneReady = true
    if (props.config) rebuild(props.config)

    resizeHandler = handleResize
    window.addEventListener('resize', resizeHandler)
    if (typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver(() => handleResize())
      resizeObserver.observe(wrapper.value)
    }

    animate()
    emit('ready')
  } catch (error) {
    webglError.value = true
    sceneReady = false
    emit('fallback')
  }
}

function addLights() {
  if (!scene) return
  scene.children = scene.children.filter((child) => !(child instanceof THREE.Light))
  if (props.kind === 'foundation') {
    scene.add(new THREE.AmbientLight(0xffffff, 0.62))
    const mainLight = new THREE.DirectionalLight(0xffffff, 0.9)
    mainLight.position.set(30, 40, 20)
    scene.add(mainLight)
    const fillLight = new THREE.DirectionalLight(0xffffff, 0.5)
    fillLight.position.set(-20, 20, -10)
    scene.add(fillLight)
  } else {
    scene.add(new THREE.AmbientLight(0xffffff, 0.52))
    const mainLight = new THREE.DirectionalLight(0xffffff, 0.82)
    mainLight.position.set(10, 20, 10)
    scene.add(mainLight)
    const fillLight = new THREE.DirectionalLight(0xffffff, 0.42)
    fillLight.position.set(-10, 10, -10)
    scene.add(fillLight)
  }
}

function clearModel() {
  if (!modelGroup) return
  while (modelGroup.children.length > 0) {
    const child = modelGroup.children[0]
    modelGroup.remove(child)
    disposeObject3D(child)
  }
}

function rebuild(config) {
  if (!sceneReady || !modelGroup || !config) return
  clearModel()
  if (props.kind === 'foundation') buildFoundationModel(modelGroup, config)
  else buildFormworkModel(modelGroup, config)

  // 仅在结构规格变化（首次加载 / 设备切换）时自动适配相机，轮询刷新保持用户当前视角
  const fitKey = [
    props.kind,
    config.columnCount,
    config.height,
    config.spacing,
    config.length,
    config.width,
    config.depth,
    config.supportLayers,
    config.supportSpacing
  ].join('|')
  if (fitKey !== lastFitKey) {
    lastFitKey = fitKey
    fitCamera()
  }
}

function fitCamera() {
  if (!camera || !controls || !modelGroup) return
  const view = getDefaultView()
  const box = new THREE.Box3().setFromObject(modelGroup)
  if (box.isEmpty()) {
    resetCameraToDefault()
    return
  }
  const sphere = box.getBoundingSphere(new THREE.Sphere())
  const center = sphere.center
  const vFov = THREE.MathUtils.degToRad(camera.fov)
  const hFov = 2 * Math.atan(Math.tan(vFov / 2) * camera.aspect)
  const fitFov = Math.min(vFov, hFov)
  const fitMargin = props.kind === 'foundation' ? 0.98 : 1.1
  const distance = (sphere.radius / Math.sin(fitFov / 2)) * fitMargin

  const direction = new THREE.Vector3(
    view.position[0] - view.target[0],
    view.position[1] - view.target[1],
    view.position[2] - view.target[2]
  )
  if (direction.lengthSq() < 1e-6) direction.set(1, 1, 1)
  direction.normalize()

  camera.position.copy(center).addScaledVector(direction, distance)
  camera.near = Math.max(0.1, distance / 100)
  camera.far = Math.max(view.far, distance + sphere.radius * 6)
  camera.updateProjectionMatrix()
  controls.target.copy(center)
  controls.minDistance = Math.max(2, sphere.radius * 0.55)
  controls.maxDistance = Math.max(view.maxDistance, distance * 2.5)
  controls.update()
}

function resetCameraToDefault() {
  const view = getDefaultView()
  camera.position.set(...view.position)
  camera.near = view.near
  camera.far = view.far
  camera.updateProjectionMatrix()
  controls.target.set(...view.target)
  controls.minDistance = view.minDistance
  controls.maxDistance = view.maxDistance
  controls.update()
}

function resetView() {
  if (!camera || !controls) return
  fitCamera()
}

function handleResize() {
  if (!renderer || !camera || !wrapper.value || !container.value) return
  const { width, height } = sizeOf()
  camera.aspect = width / height
  camera.updateProjectionMatrix()
  renderer.setSize(width, height)
  if (labelRenderer) labelRenderer.setSize(width, height)
}

function animate() {
  rafId = requestAnimationFrame(animate)
  if (controls) controls.update()
  if (renderer && scene && camera) renderer.render(scene, camera)
  if (labelRenderer && scene && camera) labelRenderer.render(scene, camera)
}

watch(
  () => props.config,
  (config) => {
    if (sceneReady && config) rebuild(config)
  },
  { deep: true }
)

onMounted(async () => {
  await nextTick()
  initScene()
})

onBeforeUnmount(() => {
  if (rafId) cancelAnimationFrame(rafId)
  rafId = 0
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
    resizeHandler = null
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (controls) {
    controls.dispose()
    controls = null
  }
  if (modelGroup) {
    clearModel()
    modelGroup = null
  }
  if (labelRenderer) {
    if (labelRenderer.domElement?.parentNode) labelRenderer.domElement.parentNode.removeChild(labelRenderer.domElement)
    if (typeof labelRenderer.dispose === 'function') labelRenderer.dispose()
    labelRenderer = null
  }
  if (scene) {
    scene.traverse((object) => disposeObject3D(object))
    scene = null
  }
  if (renderer) {
    if (renderer.domElement?.parentNode) renderer.domElement.parentNode.removeChild(renderer.domElement)
    renderer.dispose()
    renderer = null
  }
  camera = null
  sceneReady = false
})

defineExpose({ resetView, rebuild })
</script>

<style scoped>
.model-stage {
  position: relative;
  width: 100%;
  min-height: 420px;
  flex: 1;
  border: 1px solid #e2ecf7;
  border-radius: 12px;
  overflow: hidden;
  background: #f5f5f5;
}

.model-canvas-host {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.model-canvas-host :deep(canvas) {
  outline: none;
}

/* CSS2D 监测点标签：与页面深蓝浅色风格保持一致 */
.model-canvas-host :deep(.monitor-label) {
  padding: 3px 7px;
  border-radius: 6px;
  border: 1px solid rgba(147, 197, 253, 0.45);
  background: rgba(12, 32, 56, 0.88);
  color: #fff;
  font-size: 10.5px;
  line-height: 1.3;
  white-space: nowrap;
  text-align: left;
  box-shadow: 0 6px 16px -8px rgba(8, 28, 52, 0.65);
  transform: translateY(-4px);
}
.model-canvas-host :deep(.monitor-label-name) {
  font-weight: 700;
  color: #e6f2ff;
}
.model-canvas-host :deep(.monitor-label-value) {
  color: #7dd3fc;
  font-variant-numeric: tabular-nums;
  font-weight: 700;
}

.stage-toolbar {
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 10px;
  z-index: 4;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  pointer-events: none;
}
.stage-hint {
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(196, 215, 235, 0.9);
  color: #6c8299;
  font-size: 11px;
  backdrop-filter: blur(6px);
}
.stage-reset {
  pointer-events: auto;
  height: 26px;
  padding: 0 10px;
  border-radius: 7px;
  border: 1px solid #cfe0f2;
  background: rgba(255, 255, 255, 0.92);
  color: #2a5a8c;
  font-size: 11px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.16s;
}
.stage-reset:hover {
  border-color: #7fb4ef;
  color: #1d4ed8;
  background: #fff;
}

.model-fallback {
  position: absolute;
  inset: 0;
  z-index: 3;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 24px;
  background: linear-gradient(160deg, #f7fbff, #eef5fd);
}
.model-fallback svg {
  width: min(68%, 380px);
  height: auto;
}
.fallback-text {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  text-align: center;
}
.fallback-text strong {
  color: #1b3957;
  font-size: 14px;
}
.fallback-text span {
  color: #7c91a7;
  font-size: 12px;
}

.is-fallback {
  min-height: 420px;
}
</style>