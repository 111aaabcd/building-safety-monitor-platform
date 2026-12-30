import * as THREE from 'three'
import { CSS2DObject } from 'three/addons/renderers/CSS2DRenderer.js'

export const MONITOR_MODEL_COLORS = {
  normal: 0x4169e1,
  warning: 0xffd700,
  danger: 0xff4500,
  deck: 0x40e0d0,
  wallNormal: 0x0a3d91,
  wallWarning: 0xffd700,
  wallDanger: 0xff4500,
  support: 0x7b1fa2,
  supportWarning: 0xffd700,
  supportDanger: 0xff4500,
  bottom: 0x696969,
  ground: 0x8fbc8f
}

export function parseLocation(value, fallback = [0, 0, 0]) {
  if (Array.isArray(value)) {
    const arr = value.map((item) => Number(item))
    return arr.length === 3 && arr.every((item) => Number.isFinite(item)) ? arr : [...fallback]
  }
  if (typeof value === 'string' && value.trim()) {
    const arr = value.split(',').map((part) => Number(part.trim()))
    if (arr.length === 3 && arr.every((item) => Number.isFinite(item))) return arr
  }
  return [...fallback]
}

export function disposeObject3D(object) {
  if (!object) return
  object.traverse((child) => {
    if (child.geometry && typeof child.geometry.dispose === 'function') {
      child.geometry.dispose()
    }
    if (child.material) {
      const materials = Array.isArray(child.material) ? child.material : [child.material]
      materials.forEach((material) => {
        if (!material) return
        Object.keys(material).forEach((key) => {
          const value = material[key]
          if (value && value.isTexture && typeof value.dispose === 'function') value.dispose()
        })
        if (typeof material.dispose === 'function') material.dispose()
      })
    }
  })
}

function createMonitorLabel(point) {
  const div = document.createElement('div')
  div.className = 'monitor-label'
  const nameEl = document.createElement('div')
  nameEl.className = 'monitor-label-name'
  nameEl.textContent = point.name || '监测点'
  const valueEl = document.createElement('div')
  valueEl.className = 'monitor-label-value'
  const valueText = point.value === undefined || point.value === null || point.value === '' ? '--' : point.value
  valueEl.textContent = `${valueText} ${point.unit || ''}`.trim()
  div.appendChild(nameEl)
  div.appendChild(valueEl)
  const label = new CSS2DObject(div)
  label.position.set(point.position[0], point.position[1], point.position[2])
  return label
}

/* ============================================================
 * 任务 6-4：高支模支撑体系模型
 * 立柱网格（10×10 / 8×8 可配置）+ 三层纵横横梁 + 顶部半透明模板 + 监测点标签
 * ============================================================ */
export function buildFormworkModel(group, config) {
  const {
    columnCount = 10,
    height = 8.4,
    spacing = 2,
    statusData = {}
  } = config || {}
  const warningColumns = Array.isArray(statusData.warningColumns) ? statusData.warningColumns : []
  const dangerColumns = Array.isArray(statusData.dangerColumns) ? statusData.dangerColumns : []
  const monitorPoints = Array.isArray(statusData.monitorPoints) ? statusData.monitorPoints : []

  const columnRadius = 0.15
  const beamThickness = 0.2

  const normalMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.normal,
    metalness: 0.2,
    roughness: 0.8
  })
  const warningMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.warning,
    metalness: 0.2,
    roughness: 0.75
  })
  const dangerMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.danger,
    metalness: 0.2,
    roughness: 0.7
  })
  const deckMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.deck,
    metalness: 0.1,
    roughness: 0.9,
    transparent: true,
    opacity: 0.62,
    side: THREE.DoubleSide,
    depthWrite: false
  })

  // 1. 立柱与顶部托座
  let columnIndex = 0
  for (let i = 0; i < columnCount; i++) {
    for (let j = 0; j < columnCount; j++) {
      const x = (i - (columnCount - 1) / 2) * spacing
      const z = (j - (columnCount - 1) / 2) * spacing
      let material = normalMaterial
      if (dangerColumns.includes(columnIndex)) material = dangerMaterial
      else if (warningColumns.includes(columnIndex)) material = warningMaterial

      const columnGeometry = new THREE.CylinderGeometry(columnRadius, columnRadius, height, 16)
      const column = new THREE.Mesh(columnGeometry, material)
      column.position.set(x, height / 2, z)
      group.add(column)

      const topSupportGeometry = new THREE.CylinderGeometry(columnRadius * 1.5, columnRadius * 1.5, 0.3, 16)
      const topSupport = new THREE.Mesh(topSupportGeometry, material)
      topSupport.position.set(x, height + 0.15, z)
      group.add(topSupport)

      columnIndex++
    }
  }

  // 2. 三层纵横横梁（25% / 50% / 100% 高度）
  const beamLength = (columnCount - 1) * spacing
  const createBeam = (x, y, z, isZAxis = false) => {
    const beamGeometry = new THREE.BoxGeometry(
      isZAxis ? beamThickness : beamLength,
      beamThickness,
      isZAxis ? beamLength : beamThickness
    )
    const beam = new THREE.Mesh(beamGeometry, normalMaterial)
    beam.position.set(x, y, z)
    group.add(beam)
  }

  const beamLevels = [height * 0.25, height * 0.5, height]
  for (let j = 0; j < columnCount; j++) {
    const z = (j - (columnCount - 1) / 2) * spacing
    beamLevels.forEach((level) => createBeam(0, level, z, false))
  }
  for (let i = 0; i < columnCount; i++) {
    const x = (i - (columnCount - 1) / 2) * spacing
    beamLevels.forEach((level) => createBeam(x, level, 0, true))
  }

  // 3. 顶部半透明模板
  const deckSize = beamLength + spacing * 0.5
  const deckGeometry = new THREE.PlaneGeometry(deckSize, deckSize, 10, 10)
  const deck = new THREE.Mesh(deckGeometry, deckMaterial)
  deck.rotation.x = -Math.PI / 2
  deck.position.y = height + beamThickness / 2 + 0.02
  deck.renderOrder = 3
  group.add(deck)

  // 4. 监测点 2D 标签（统一挂在模型组下，重建时可一并清理）
  monitorPoints.forEach((point) => {
    const label = createMonitorLabel(point)
    group.add(label)
  })

  return {
    kind: 'formwork',
    columnCount,
    height,
    spacing,
    warningCount: warningColumns.length,
    dangerCount: dangerColumns.length,
    monitorCount: monitorPoints.length
  }
}

/* ============================================================
 * 任务 6-5：深基坑围护与内支撑模型
 * 四周网格墙 + 底板 + 多层格栅支撑 + 周边地面 + 监测点标签
 * ============================================================ */
export function buildFoundationModel(group, config) {
  const {
    length = 25,
    width = 15,
    depth = 10,
    supportLayers = 6,
    supportSpacing = 2,
    gridSize = 1.5,
    gridLineWidth = 2,
    statusData = {}
  } = config || {}
  const warningWalls = Array.isArray(statusData.warningWalls) ? statusData.warningWalls : []
  const dangerWalls = Array.isArray(statusData.dangerWalls) ? statusData.dangerWalls : []
  const warningSupports = Array.isArray(statusData.warningSupports) ? statusData.warningSupports : []
  const dangerSupports = Array.isArray(statusData.dangerSupports) ? statusData.dangerSupports : []
  const monitorPoints = Array.isArray(statusData.monitorPoints) ? statusData.monitorPoints : []
  const wallThickness = 0.1

  // 1. 材质定义
  const normalGridMaterial = new THREE.LineBasicMaterial({
    color: MONITOR_MODEL_COLORS.wallNormal,
    linewidth: gridLineWidth
  })
  const warningGridMaterial = new THREE.LineBasicMaterial({
    color: MONITOR_MODEL_COLORS.wallWarning,
    linewidth: gridLineWidth + 1
  })
  const dangerGridMaterial = new THREE.LineBasicMaterial({
    color: MONITOR_MODEL_COLORS.wallDanger,
    linewidth: gridLineWidth + 2
  })
  const supportMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.support,
    metalness: 0.15,
    roughness: 0.75
  })
  const supportWarningMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.supportWarning,
    metalness: 0.15,
    roughness: 0.7
  })
  const supportDangerMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.supportDanger,
    metalness: 0.15,
    roughness: 0.7
  })
  const bottomMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.bottom,
    roughness: 0.92
  })
  const groundMaterial = new THREE.MeshStandardMaterial({
    color: MONITOR_MODEL_COLORS.ground,
    transparent: true,
    opacity: 0.42,
    side: THREE.DoubleSide,
    depthWrite: false
  })

  // 2. 四周网格墙：0 前墙(+Z) / 1 后墙(-Z) / 2 左墙(-X) / 3 右墙(+X)
  const wallHeight = depth
  const walls = [
    { width: length, height: wallHeight, position: [0, -wallHeight / 2, width / 2], rotation: [0, 0, 0] },
    { width: length, height: wallHeight, position: [0, -wallHeight / 2, -width / 2], rotation: [0, 0, 0] },
    { width: width, height: wallHeight, position: [-length / 2, -wallHeight / 2, 0], rotation: [0, Math.PI / 2, 0] },
    { width: width, height: wallHeight, position: [length / 2, -wallHeight / 2, 0], rotation: [0, Math.PI / 2, 0] }
  ]
  walls.forEach((wall, index) => {
    let material = normalGridMaterial
    if (dangerWalls.includes(index)) material = dangerGridMaterial
    else if (warningWalls.includes(index)) material = warningGridMaterial
    const gridGeometry = createGridGeometry(wall.width, wall.height, gridSize, wallThickness)
    const gridMesh = new THREE.LineSegments(gridGeometry, material)
    gridMesh.position.set(...wall.position)
    gridMesh.rotation.set(...wall.rotation)
    group.add(gridMesh)
  })

  // 3. 基坑底部
  const bottomGeometry = new THREE.BoxGeometry(length - 0.5, 0.3, width - 0.5)
  const bottomMesh = new THREE.Mesh(bottomGeometry, bottomMaterial)
  bottomMesh.position.set(0, -depth, 0)
  group.add(bottomMesh)

  // 4. 多层格栅支撑（横向 + 纵向）
  const layerCount = Math.max(0, Number(supportLayers) || 0)
  const supportSpacingY = depth / (layerCount + 1)
  for (let i = 0; i < layerCount; i++) {
    const supportY = -depth + supportSpacingY * (i + 1)
    let material = supportMaterial
    if (dangerSupports.includes(i)) material = supportDangerMaterial
    else if (warningSupports.includes(i)) material = supportWarningMaterial

    for (let x = -length / 2 + 0.5; x < length / 2; x += supportSpacing) {
      const xSupport = new THREE.Mesh(new THREE.BoxGeometry(0.2, 0.2, width - 1), material)
      xSupport.position.set(x, supportY, 0)
      group.add(xSupport)
    }
    for (let z = -width / 2 + 0.5; z < width / 2; z += supportSpacing) {
      const zSupport = new THREE.Mesh(new THREE.BoxGeometry(length - 1, 0.2, 0.2), material)
      zSupport.position.set(0, supportY, z)
      group.add(zSupport)
    }
  }

  // 5. 周边地面（半透明，不遮挡内部结构）
  const groundMesh = new THREE.Mesh(new THREE.PlaneGeometry(length + 4, width + 4), groundMaterial)
  groundMesh.rotation.x = -Math.PI / 2
  groundMesh.position.set(0, 0.08, 0)
  groundMesh.renderOrder = 2
  group.add(groundMesh)

  // 6. 监测点标签
  monitorPoints.forEach((point) => {
    const label = createMonitorLabel(point)
    group.add(label)
  })

  return {
    kind: 'foundation',
    length,
    width,
    depth,
    supportLayers: layerCount,
    warningWalls: warningWalls.length,
    dangerWalls: dangerWalls.length,
    warningSupports: warningSupports.length,
    dangerSupports: dangerSupports.length,
    monitorCount: monitorPoints.length
  }
}

// 生成基坑四周网格墙的线段顶点：横向水平线 + 纵向垂直线
export function createGridGeometry(width, height, gridSize, thickness) {
  const geometry = new THREE.BufferGeometry()
  const vertices = []
  const step = Math.max(0.2, Number(gridSize) || 1.5)
  for (let y = 0; y <= height + 1e-6; y += step) {
    vertices.push(-width / 2 + thickness, y - height / 2, 0)
    vertices.push(width / 2 - thickness, y - height / 2, 0)
  }
  for (let x = 0; x <= width + 1e-6; x += step) {
    vertices.push(x - width / 2, -height / 2 + thickness, 0)
    vertices.push(x - width / 2, height / 2 - thickness, 0)
  }
  geometry.setAttribute('position', new THREE.Float32BufferAttribute(vertices, 3))
  return geometry
}