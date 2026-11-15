// 草稿键保持不变，迁移代码目录时不丢失用户已有草稿。
import storage from '@/utils/storage'

const DRAFT_STORAGE_KEY = 'compose-vote-draft'
const DRAFT_TTL = 7 * 24 * 60 * 60 * 1000

export function loadVoteDraft() {
  return storage.get(DRAFT_STORAGE_KEY, null)
}

export function saveVoteDraft(draft) {
  storage.set(DRAFT_STORAGE_KEY, draft, DRAFT_TTL)
}

export function clearVoteDraft() {
  storage.remove(DRAFT_STORAGE_KEY)
}
