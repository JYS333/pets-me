export function createPetDetailEntries(petId) {
  return [
    {
      label: '疫苗驱虫',
      icon: 'vaccine',
      description: '查看健康记录与到期提醒',
      path: `/packages/pet/pages/care/index?petId=${petId}`,
    },
    {
      label: '成长时间轴',
      icon: 'posts',
      description: '按时间回看已记录的日常',
      path: `/packages/pet/pages/timeline/index?petId=${petId}`,
    },
    {
      label: '大事年表',
      icon: 'calendar',
      description: '留下值得记住的重要时刻',
      path: `/packages/pet/pages/milestones/index?petId=${petId}`,
    },
  ]
}
