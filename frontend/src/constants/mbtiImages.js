export const MBTI_PERSONALITY_IMAGE_URLS = Object.freeze({
  ANGEL:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134858963.png',
  AFK:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134927487.png',
  DJ:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134941197.png',
  DORA:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118134955320.png',
  DRAMA:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135013434.png',
  EMO:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135031320.png',
  GOGO:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135046205.png',
  HULK:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135103470.png',
  KING:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135118831.png',
  NINJA:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135132897.png',
  SLEEP:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135210108.png',
  SNAIL:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135231663.png',
  TAIL:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135248205.png',
  TREE:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135302196.png',
  USB:
    'https://ln-fs.oss-cn-shanghai.aliyuncs.com/wxcrm/qas/Cg/Upload/image/20261118/20261118135316875.png',
  YOYO:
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
