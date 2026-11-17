export function createPetDetailEntries(petId) {
  return [
    {
      label: '健康管理',
      icon: 'vaccine',
      description: '查看健康与照顾记录',
      path: `/packages/pet/pages/care/index?petId=${petId}`,
    },
    {
      label: '成长时间线',
      icon: 'posts',
      description: '按时间回看已记录的日常',
      path: `/packages/pet/pages/timeline/index?petId=${petId}`,
    },
  ]
}
