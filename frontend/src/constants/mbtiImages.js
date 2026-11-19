export const MBTI_PERSONALITY_IMAGE_URLS = Object.freeze({
  ANGEL:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134858963.png',
  GHOST:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134927487.png',
  SOLO:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134941197.png',
  BOSS:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134955320.png',
  DRAMA:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135013434.png',
  BABY:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135031320.png',
  GOGO:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135046205.png',
  GRUMP:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135103470.png',
  JUDGE:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135118831.png',
  SNEAK:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135132897.png',
  SLEEP:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135210108.png',
  HOME:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135231663.png',
  SHADOW:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135248205.png',
  REST:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135302196.png',
  PILLOW:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135316875.png',
  ZOOM:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135341192.png',
})

/**
 * Resolves the personality illustration from the service type code.
 *
 * @param {string} typeCode Personality code returned by the MBTI service.
 * @returns {string} Matching image URL, or an empty string for unknown codes.
 */
export function getMbtiPersonalityImage(typeCode) {
  const normalizedCode = String(typeCode || '').trim().toUpperCase()
  return MBTI_PERSONALITY_IMAGE_URLS[normalizedCode] || ''
}
