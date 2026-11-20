import { usePageShare } from '@/composables/usePageShare'
import {
  COMMUNITY_HOME_SHARE_DEFAULT,
  SHARE_CONFIG_KEYS,
} from '@/constants/share'
import { createSharePath } from '@/utils/share'

/**
 * 注册社区首页分享：系统菜单走后台固定配置，投票卡分享动作按当前投票生成。
 *
 * @param {import('vue').Ref<object|null>} selectedVoteItem 当前打开更多菜单的投票项
 */
export function useCommunityShare(selectedVoteItem) {
  return usePageShare({
    apiKey: SHARE_CONFIG_KEYS.COMMUNITY_HOME,
    defaultConfig: COMMUNITY_HOME_SHARE_DEFAULT,
    getConfig: ({ mode, from } = {}) => {
      if (mode !== 'message' || from !== 'button' || !selectedVoteItem.value) {
        return {}
      }
      const voteItem = selectedVoteItem.value
      const firstImage = voteItem.vote?.images?.[0]
      return {
        title: voteItem.vote?.question || '来看看 Pets Me 的宠物日常',
        imageUrl: firstImage?.url || firstImage || '',
        link: createSharePath(
          '/packages/community/pages/vote-detail/index',
          { voteId: voteItem.id },
        ),
      }
    },
  })
}
