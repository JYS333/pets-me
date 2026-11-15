import petPhoto from './images/mock-dog-golden-square.jpg'

/**
 * Mock 图片由 Vite 统一解析，业务数据不直接拼接构建产物路径。
 * 当前只保留一张演示图，数据中的尺寸仅用于模拟不同照片展示比例。
 */
export const MOCK_IMAGE_URLS = Object.freeze({
  petPhoto,
})
