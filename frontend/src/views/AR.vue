<template>
  <div class="ar-page">
    <section class="content-section">
      <div class="container">
        <a-typography-title :level="1" class="page-title">{{ t('ar.title') }}</a-typography-title>
        <a-typography-text type="secondary" class="page-desc">{{ t('ar.desc') }}</a-typography-text>
        <a-card class="ar-card">
          <a-tag color="orange">{{ t('ar.beta') }}</a-tag>
          <p class="coming">{{ t('ar.coming') }}</p>
          <div class="video-wrap">
            <video :src="videoSrc" controls preload="metadata"></video>
          </div>
        </a-card>

        <div class="models-section">
          <h2 class="section-title">{{ t('ar.modelsTitle') }}</h2>
          <p class="section-desc">{{ t('ar.modelsViewerHint') }}</p>
          <a-spin v-if="modelsLoading" :tip="t('common.loading')" />
          <template v-else>
            <div v-if="modelNames.length === 0" class="models-empty-row">{{ t('ar.noModels') }}</div>
            <template v-else>
              <div v-if="modelOptions.length === 0" class="models-empty-row">{{ t('ar.noSupportedModels') }}</div>
              <template v-else>
                <div class="model-select-row">
                  <a-select
                      v-model:value="selectedModel"
                      :options="modelOptions"
                      :placeholder="t('ar.selectModel')"
                      class="model-select"
                      @change="onModelSelect"
                  />
                  <span class="viewer-format-hint">{{ t('ar.supportedFormats') }}</span>
                </div>
                <div class="viewer-wrap">
                  <div ref="viewerContainerRef" class="viewer-container"></div>
                  <div v-if="modelLoading" class="viewer-loading">
                    <a-spin size="large" :tip="t('ar.modelLoading')" />
                  </div>
                  <div ref="vrButtonRef" class="vr-button-wrap"></div>
                </div>
                <div v-if="loadTime !== null && loadTime > 0" class="load-time-info">
                  <a-tag color="green">{{ t('ar.loadTime') }}: {{ loadTime }}s</a-tag>
                </div>
                <p v-if="modelLoadError" class="viewer-error">{{ modelLoadError }}</p>
              </template>
            </template>
          </template>
        </div>

        <!-- 场景复原暂时隐藏 -->
        <!-- <div class="scene-section">
          <h2 class="section-title">{{ t('ar.sceneTitle') }}</h2>
          <p class="section-desc">{{ t('ar.sceneDesc') }}</p>
          <div class="scene-grid">
            <div
                v-for="scene in scenes"
                :key="scene.id"
                class="scene-card"
                @click="selectedScene = scene"
            >
              <div class="scene-thumb" :style="{ backgroundImage: scene.thumb ? `url(${imageBase}${scene.thumb})` : 'none' }"></div>
              <div class="scene-info">
                <h3>{{ scene.title }}</h3>
                <p>{{ scene.desc }}</p>
              </div>
            </div>
          </div>
        </div> -->
      </div>
    </section>

    <!-- 场景弹窗暂时隐藏 -->
    <!-- <Teleport to="body">
      <Transition name="modal">
        <div v-if="selectedScene" class="scene-modal-overlay" @click.self="closeScene">
          <div class="scene-modal">
            <button class="modal-close" :aria-label="t('ar.close')" @click="closeScene">&times;</button>
            <h3>{{ selectedScene?.title }}</h3>
            <p class="scene-desc">{{ selectedScene?.desc }}</p>
            <div id="panorama" class="panorama-viewer"></div>
            <p class="scene-note">{{ t('ar.sceneNote') }}</p>
          </div>
        </div>
      </Transition>
    </Teleport> -->
  </div>
</template>

<script setup>
import {ref, computed, onMounted, onUnmounted, nextTick, watch} from 'vue'
import {useI18n} from 'vue-i18n'
import {getStaticFileList} from '../api/staticFiles'
import * as THREE from 'three'
import {FBXLoader} from 'three/examples/jsm/loaders/FBXLoader.js'
import {GLTFLoader} from 'three/examples/jsm/loaders/GLTFLoader.js'
import {DRACOLoader} from 'three/examples/jsm/loaders/DRACOLoader.js'
import {OrbitControls} from 'three/examples/jsm/controls/OrbitControls.js'
import {VRButton} from 'three/examples/jsm/webxr/VRButton.js'
import {RoomEnvironment} from 'three/examples/jsm/environments/RoomEnvironment.js'

const {t} = useI18n()

const SUPPORTED_EXT = ['.fbx', '.glb', '.gltf']

function isSupported(name) {
  const lower = name.toLowerCase()
  return SUPPORTED_EXT.some((ext) => lower.endsWith(ext))
}

const base = '/travel'
const imageBase = base
const videoSrc = base + '/videos/v1.mp4'

// 场景复原暂时隐藏
// const selectedScene = ref(null)
// const panoramaViewer = ref(null)

// 监听场景选择，初始化全景播放器
// watch(selectedScene,  (newScene) => {
//   if (newScene) {
//     nextTick(() => {
//       if (window.pannellum) {
//         panoramaViewer.value = window.pannellum.viewer('panorama', {
//           type: 'equirectangular',
//           panorama: imageBase + newScene.thumb,
//           autoLoad: true,
//           title: newScene.title,
//           author: '疆红数创',
//         })
//       }
//     })
//   }
// })

// function closeScene() {
//   if (panoramaViewer.value) {
//     panoramaViewer.value.destroy()
//     panoramaViewer.value = null
//   }
//   selectedScene.value = null
// }

const modelNames = ref([])
const modelsLoading = ref(true)
const selectedModel = ref(null)
const modelLoadError = ref('')
const modelLoading = ref(false)
const loadTime = ref(null)
const viewerContainerRef = ref(null)
const vrButtonRef = ref(null)

const modelOptions = computed(() =>
    modelNames.value.filter(isSupported).map((n) => ({label: n, value: n}))
)

let scene = null
let camera = null
let renderer = null
let controls = null
let modelGroup = null
let wheelListener = null
/** 已加载模型的缓存（按文件名），切换回来时直接复用，不再请求和解析 */
const modelCache = new Map()

function modelUrl(filename) {
  // 修正路径：如果是开发环境，直接从 /travel/models/ 获取（对应 public/models/）
  // 生产环境下，如果后端 static/models/ 也有，则通用。
  return imageBase + '/models/' + filename
}

function initViewer() {
  const el = viewerContainerRef.value
  if (!el || scene) return
  const width = el.clientWidth
  const height = el.clientHeight || 360
  scene = new THREE.Scene()
  scene.background = new THREE.Color(0xeeeeee)
  camera = new THREE.PerspectiveCamera(50, width / height, 0.01, 1000)
  camera.position.set(1.5, 1.5, 1.5)
  renderer = new THREE.WebGLRenderer({antialias: true, alpha: false})
  renderer.setSize(width, height)
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.outputColorSpace = THREE.SRGBColorSpace
  renderer.shadowMap.enabled = true
  renderer.shadowMap.type = THREE.PCFSoftShadowMap
  renderer.xr.enabled = true

  renderer.toneMapping = THREE.LinearToneMapping
  renderer.toneMappingExposure = 1.2

  el.appendChild(renderer.domElement)
  renderer.domElement.style.touchAction = 'none'
  wheelListener = (e) => e.preventDefault()
  renderer.domElement.addEventListener('wheel', wheelListener, {passive: false})
  controls = new OrbitControls(camera, renderer.domElement)
  controls.enableDamping = true
  controls.dampingFactor = 0.05
  controls.screenSpacePanning = true
  controls.enableZoom = true
  controls.enablePan = true
  controls.zoomToCursor = true

  const hemiLight = new THREE.HemisphereLight(0xffffff, 0x8d8d8d, 1.5)
  hemiLight.position.set(0, 20, 0)
  scene.add(hemiLight)

  const dir1 = new THREE.DirectionalLight(0xffffff, 2.5)
  dir1.position.set(5, 15, 7.5)
  dir1.castShadow = true

  dir1.shadow.bias = -0.0005
  dir1.shadow.normalBias = 0.02

  dir1.shadow.mapSize.width = 2048
  dir1.shadow.mapSize.height = 2048
  dir1.shadow.camera.top = 20
  dir1.shadow.camera.bottom = -20
  dir1.shadow.camera.left = -20
  dir1.shadow.camera.right = 20
  dir1.shadow.camera.near = 0.1
  dir1.shadow.camera.far = 100
  scene.add(dir1)

  try {
    const pmremGenerator = new THREE.PMREMGenerator(renderer)
    pmremGenerator.compileCubemapShader()
    scene.environment = pmremGenerator.fromScene(new RoomEnvironment(), 0.04).texture
    pmremGenerator.dispose()
  } catch (e) {
    console.warn('Failed to init environment map:', e)
  }

  modelGroup = new THREE.Group()
  scene.add(modelGroup)

  function animate() {
    controls.update()
    renderer.render(scene, camera)
  }

  renderer.setAnimationLoop(animate)
  if (vrButtonRef.value) {
    const btn = VRButton.createButton(renderer)
    btn.classList.add('vr-btn')
    vrButtonRef.value.appendChild(btn)
  }
  window.addEventListener('resize', onViewerResize)
}

function onViewerResize() {
  const el = viewerContainerRef.value
  if (!el || !camera || !renderer) return
  const width = el.clientWidth
  const height = el.clientHeight || 360
  camera.aspect = width / height
  camera.updateProjectionMatrix()
  renderer.setSize(width, height)
}

function fitCameraToObject(object) {
  if (!camera || !controls) return
  const box = new THREE.Box3().setFromObject(object)
  const center = box.getCenter(new THREE.Vector3())
  const size = box.getSize(new THREE.Vector3())
  const maxDim = Math.max(size.x, size.y, size.z, 0.001)
  const distance = maxDim * 1.8
  camera.position.set(center.x + distance * 0.6, center.y + distance * 0.6, center.z + distance * 0.6)
  controls.target.copy(center)
  controls.minDistance = maxDim * 0.15
  controls.maxDistance = maxDim * 30
  camera.near = maxDim / 1000
  camera.far = Math.max(1000, maxDim * 10)
  camera.updateProjectionMatrix()
  controls.update()
}

function loadModel(filename) {
  if (!modelGroup || !scene) return
  modelLoadError.value = ''
  loadTime.value = null
  while (modelGroup.children.length) modelGroup.remove(modelGroup.children[0])

  const cached = modelCache.get(filename)
  if (cached) {
    console.log(`[Performance] Using cached model for ${filename}`)
    const clone = cached.clone(true)
    modelGroup.add(clone)
    fitCameraToObject(modelGroup)
    loadTime.value = 0
    return
  }

  modelLoading.value = true
  const loadStartTime = performance.now()
  const url = modelUrl(filename)
  const lower = filename.toLowerCase()
  const isGlb = lower.endsWith('.glb') || lower.endsWith('.gltf')

  // 创建 Draco 解码器
  const dracoLoader = new DRACOLoader()
  // 使用 CDN 加载解码器（建议后续部署到本地 public/draco 文件夹）
  dracoLoader.setDecoderPath('https://www.gstatic.com/draco/versioned/decoders/1.5.6/')

  function onLoaded(object) {
    const downloadEndTime = performance.now()
    console.log(`[Performance] Download & Parse time: ${((downloadEndTime - loadStartTime) / 1000).toFixed(2)}s`)
    
    try {
      // 优化：仅在必要时才克隆材质，减少内存开销和处理时间
      object.traverse((child) => {
        if (child.isMesh) {
          child.castShadow = true
          child.receiveShadow = true
          
          if (child.material) {
            // 如果是标准材质且已经配置好，则不重新创建
            if (child.material.isMeshStandardMaterial) {
              child.material.side = THREE.DoubleSide
              if (child.material.map) {
                child.material.map.anisotropy = renderer ? renderer.capabilities.getMaxAnisotropy() : 1
              }
            }
          }
        }
      })

      const box = new THREE.Box3().setFromObject(object)
      const center = box.getCenter(new THREE.Vector3())
      const size = box.getSize(new THREE.Vector3())
      const maxDim = Math.max(size.x, size.y, size.z, 0.001)
      const scale = 1.2 / maxDim
      object.scale.setScalar(scale)
      object.position.sub(center.multiplyScalar(scale))
      object.updateMatrixWorld(true)
      
      modelGroup.add(object)
      // 存入缓存
      modelCache.set(filename, object.clone(true))
      fitCameraToObject(modelGroup)
      
      const totalTime = (performance.now() - loadStartTime) / 1000
      loadTime.value = totalTime.toFixed(2)
      console.log(`[Performance] Total load time: ${totalTime.toFixed(2)}s`)
      modelLoading.value = false
    } catch (e) {
      console.error('Model postprocess failed:', e)
      modelLoading.value = false
      modelLoadError.value = t('ar.modelLoadFailed')
    } finally {
      dracoLoader.dispose() // 释放解码器内存
    }
  }

  function onError(err) {
    modelLoading.value = false
    dracoLoader.dispose()
    console.error('Model load failed for:', url, err)
    modelLoadError.value = t('ar.modelLoadFailed') + ' ' + t('ar.modelPathHint')
  }

  if (isGlb) {
    const loader = new GLTFLoader()
    loader.setDRACOLoader(dracoLoader)
    loader.load(
        url,
        (gltf) => onLoaded(gltf.scene),
        (xhr) => {
          if (xhr.lengthComputable) {
            const percentComplete = (xhr.loaded / xhr.total) * 100
            console.log(`[Download] ${filename}: ${Math.round(percentComplete)}%`)
          }
        },
        (err) => {
          console.error('GLB/GLTF load error:', err)
          onError(err)
        }
    )
  } else {
    const loader = new FBXLoader()
    loader.load(
        url,
        (fbx) => onLoaded(fbx),
        undefined,
        (err) => {
          console.error('FBX load error:', err)
          onError(err)
        }
    )
  }
}

function onModelSelect() {
  if (selectedModel.value) loadModel(selectedModel.value)
}

onMounted(async () => {
  const fallbackModels = ['工农红军.glb', '毛泽民故居.glb', '博物馆.glb']
  try {
    const list = await getStaticFileList('models')
    const supported = (Array.isArray(list) ? list : []).filter(isSupported)
    modelNames.value = supported.length > 0 ? supported : fallbackModels
  } catch (e) {
    modelNames.value = fallbackModels
  } finally {
    modelsLoading.value = false
  }

  await nextTick()
  initViewer()
  const supported = modelNames.value.filter(isSupported)
  if (supported.length > 0) selectedModel.value = supported[0]
})

watch(selectedModel, (val) => {
  if (val) loadModel(val)
})

onUnmounted(() => {
  window.removeEventListener('resize', onViewerResize)
  if (renderer) {
    renderer.setAnimationLoop(null)
    if (controls) controls.dispose()
    if (wheelListener && renderer.domElement) renderer.domElement.removeEventListener('wheel', wheelListener)
    const el = viewerContainerRef.value
    if (el && renderer.domElement && el.contains(renderer.domElement)) el.removeChild(renderer.domElement)
    renderer.dispose()
  }
})

// 场景复原暂时隐藏
// const scenes = ref([
//   {id: 'ar1', title: '景点全景 1', desc: '红山军博园 360° 全景复原', thumb: '/images/ar1.jpg'},
//   {id: 'ar2', title: '景点全景 2', desc: '三五九旅纪念馆全景', thumb: '/images/ar2.jpg'},
//   {id: 'ar3', title: '景点全景 3', desc: '克拉玛依一号井全景', thumb: '/images/ar3.jpg'},
// ])
</script>

<style scoped>
.content-section {
  background: #fff;
  color: #111;
  padding: 2rem 0;
  min-height: 50vh;
}

.page-title {
  color: #7f1d1d;
  font-size: 1.75rem;
  text-align: center;
  margin-bottom: 0.5rem;
}

.page-desc {
  text-align: center;
  color: #6b7280;
  margin-bottom: 2rem;
}

.ar-card {
  background: #f9fafb;
  border-radius: 1rem;
  padding: 2rem;
  text-align: center;
  border: 1px solid #e5e7eb;
  margin-bottom: 2rem;
}

.badge {
  display: inline-block;
  background: rgba(253, 224, 71, 0.25);
  color: #7f1d1d;
  padding: 0.35rem 0.75rem;
  border-radius: 999px;
  font-size: 0.85rem;
  font-weight: 600;
  margin-bottom: 0.75rem;
}

.coming {
  color: #b45309;
  font-size: 1.1rem;
  margin-bottom: 1rem;
}

.video-wrap {
  max-width: 800px;
  margin: 0 auto;
  border-radius: 0.5rem;
  overflow: hidden;
  border: 2px solid #7f1d1d;
}

.video-wrap video {
  width: 100%;
  display: block;
}

.models-section {
  margin-bottom: 2rem;
}

.models-section .section-desc {
  margin-bottom: 1rem;
}

.model-select-row {
  margin-bottom: 0.75rem;
  display: flex;
  align-items: center;
  gap: 0.75rem;
  flex-wrap: wrap;
}

.model-select {
  min-width: 220px;
}

.viewer-format-hint {
  color: #6b7280;
  font-size: 0.85rem;
}

.viewer-wrap {
  position: relative;
  margin-bottom: 0.5rem;
}

.viewer-container {
  width: 100%;
  height: 400px;
  min-height: 320px;
  background: #2a2a2a;
  border-radius: 0.5rem;
  overflow: hidden;
  border: 1px solid #d1d5db;
}

.viewer-container canvas {
  display: block;
  width: 100% !important;
  height: 100% !important;
}

.viewer-loading {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(42, 42, 42, 0.85);
  border-radius: 0.5rem;
  z-index: 1;
}

.viewer-loading :deep(.ant-spin) {
  color: #fff;
}

.viewer-loading :deep(.ant-spin-dot-item) {
  background: #fff;
}

.vr-button-wrap {
  position: absolute;
  bottom: 12px;
  right: 12px;
  z-index: 2;
}

.vr-button-wrap :deep(.vr-btn) {
  padding: 8px 16px;
  border-radius: 6px;
  background: #7f1d1d;
  color: #fff;
  border: none;
  cursor: pointer;
  font-size: 0.9rem;
}

.vr-button-wrap :deep(.vr-btn:hover) {
  background: #991b1b;
}

.viewer-error {
  color: #dc2626;
  font-size: 0.9rem;
  margin-top: 0.5rem;
}

.load-time-info {
  margin-top: 0.5rem;
  text-align: center;
}

.load-time-info :deep(.ant-tag) {
  font-size: 0.85rem;
}

.models-empty-row {
  color: #6b7280;
  padding: 1rem;
}

.scene-section {
  margin-top: 2rem;
}

.section-title {
  color: #7f1d1d;
  font-size: 1.35rem;
  margin-bottom: 0.5rem;
}

.section-desc {
  color: #6b7280;
  font-size: 0.95rem;
  margin-bottom: 1.5rem;
}

.scene-grid {
  display: grid;
  gap: 1.25rem;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
}

.scene-card {
  background: #f9fafb;
  border-radius: 0.75rem;
  overflow: hidden;
  border: 1px solid #e5e7eb;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.scene-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.1);
}

.scene-thumb {
  height: 160px;
  background-size: cover;
  background-position: center;
}

.scene-info {
  padding: 1rem;
}

.scene-info h3 {
  color: #111;
  font-size: 1.05rem;
  margin-bottom: 0.35rem;
}

.scene-info p {
  color: #6b7280;
  font-size: 0.875rem;
  margin: 0;
  line-height: 1.4;
}

.scene-modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
  padding: 1rem;
}

.scene-modal {
  background: #fff;
  color: #111;
  border-radius: 0.75rem;
  max-width: 560px;
  width: 100%;
  padding: 1.5rem;
  position: relative;
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.3);
}

.scene-modal .modal-close {
  position: absolute;
  top: 0.75rem;
  right: 1rem;
  background: none;
  border: none;
  font-size: 1.5rem;
  color: #6b7280;
  cursor: pointer;
}

.scene-modal h3 {
  margin-bottom: 0.5rem;
  color: #7f1d1d;
}

.scene-desc {
  color: #6b7280;
  font-size: 0.95rem;
  margin-bottom: 1rem;
}

.scene-media {
  height: 200px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #000;
  margin-bottom: 1rem;
}

.scene-media img {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
}

.scene-media video {
  width: 100%;
  height: 100%;
}

.panorama-viewer {
  width: 100%;
  height: 400px;
  background: #000;
  margin-bottom: 1rem;
  border-radius: 4px;
}

.scene-note {
  font-size: 0.85rem;
  color: #9ca3af;
  margin: 0;
}

.modal-enter-active, .modal-leave-active {
  transition: opacity 0.2s ease;
}

.modal-enter-from, .modal-leave-to {
  opacity: 0;
}
</style>
