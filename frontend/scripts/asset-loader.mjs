const IMAGE_EXTENSION_PATTERN = /\.(?:gif|jpe?g|png|webp)$/i

/**
 * Node 静态检查不经过 Vite，图片模块统一返回文件地址，避免增加 Mock 测试依赖。
 */
export async function resolve(specifier, context, nextResolve) {
  if (IMAGE_EXTENSION_PATTERN.test(specifier) && context.parentURL) {
    const assetUrl = new URL(specifier, context.parentURL).href
    const source = `export default ${JSON.stringify(assetUrl)}`

    return {
      shortCircuit: true,
      url: `data:text/javascript,${encodeURIComponent(source)}`,
    }
  }

  return nextResolve(specifier, context)
}
