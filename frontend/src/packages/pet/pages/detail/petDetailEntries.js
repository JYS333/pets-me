export function createPetDetailEntries(petId) {
  return [
    {
      label: '疫苗驱虫',
      icon: 'vaccine',
      description: '查看疫苗与驱虫记录',
      path: `/packages/pet/pages/care/index?petId=${petId}`,
    },
    {
      label: '成长时间轴',
      icon: 'posts',
      description: '按时间回看已记录的日常',
      path: `/packages/pet/pages/timeline/index?petId=${petId}`,
    },
  ]
}
