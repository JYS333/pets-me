import {
  onShareAppMessage,
  onShareTimeline,
} from '@dcloudio/uni-app'

export function usePageShare(createShareConfig) {
  onShareAppMessage(options => createShareConfig('message', options))
  onShareTimeline(() => createShareConfig('timeline'))
}
