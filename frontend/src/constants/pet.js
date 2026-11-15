export const PET_SPECIES_OPTIONS = Object.freeze([
  { label: '猫猫', value: 'cat' },
  { label: '狗狗', value: 'dog' },
  { label: '兔兔', value: 'rabbit' },
  { label: '鸟类', value: 'bird' },
  { label: '鱼类', value: 'fish' },
  { label: '仓鼠', value: 'hamster' },
  { label: '龟类', value: 'turtle' },
  { label: '蜥蜴', value: 'lizard' },
  { label: '豚鼠', value: 'guinea-pig' },
  { label: '其他', value: 'other' },
])

export const PET_RANK_SPECIES_OPTIONS = Object.freeze([
  { label: '全部', value: 'all' },
  ...PET_SPECIES_OPTIONS.filter(option => option.value !== 'other'),
])

export const PET_SPECIES_LABELS = Object.freeze(
  Object.fromEntries(PET_SPECIES_OPTIONS.map(option => [option.value, option.label])),
)

export function getPetSpeciesLabel(species) {
  return PET_SPECIES_LABELS[species] || PET_SPECIES_LABELS.other
}
