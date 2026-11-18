export function createPetDetailEntries(
  petId,
  { isAdmin = false, isCarer = false } = {},
) {
  const entries = [
    {
      label: '健康管理',
      icon: 'guard',
      description: '查看健康与照顾记录',
      path: `/packages/pet/pages/care/index?petId=${petId}`,
      adminOnly: true,
    },
    {
      label: '成长时间线',
      icon: 'card-record',
      description: '按时间回看已记录的日常',
      path: `/packages/pet/pages/timeline/index?petId=${petId}`,
      carerOnly: true,
    },
    {
      label: '共同养护',
      icon: 'member',
      description: isAdmin
        ? '邀请副养护人并查看养护权限'
        : '查看养护人并退出共同养护',
      path: `/packages/pet/pages/co-care/index?petId=${petId}`,
      carerOnly: true,
    },
  ]

  return entries.filter(entry => {
    if (entry.adminOnly) return isAdmin
    if (entry.carerOnly) return isCarer
    return true
  })
}
