export function createCommunityNavigation() {
  function openSearch() {
    uni.$router.navigateTo({
      url: '/packages/community/pages/search/index',
    })
  }

  function openRanking() {
    uni.$router.navigateTo({
      url: '/packages/community/pages/ranking/index',
    })
  }

  function openVoteHistory() {
    uni.$router.navigateTo({
      url: '/packages/profile/pages/votes/index?tab=participated',
    })
  }

  function openDetail(item) {
    if (item.isLocalPublished) {
      uni.$showToast('审核通过后可在社区中查看')
      return
    }

    const path =
      item.cardType === 'vote'
        ? '/packages/community/pages/vote-detail/index'
        : '/packages/community/pages/post-detail/index'
    const query =
      item.cardType === 'vote'
        ? `voteId=${item.id}`
        : `postId=${item.id}`
    uni.$router.navigateTo({ url: `${path}?${query}` })
  }

  function openAuthor(item) {
    if (!item.author?.id) return
    uni.$router.navigateTo({
      url: `/packages/profile/pages/user/index?userId=${item.author.id}`,
    })
  }

  return {
    openSearch,
    openRanking,
    openVoteHistory,
    openDetail,
    openAuthor,
  }
}
