export function normalizePetSummary(pet) {
  if (!pet) return pet
  return {
    ...pet,
    ownerId: pet.ownerId || pet.adminUserId || '',
    myRole: pet.myRole || pet.viewerRole || 'visitor',
    isNeuteredVisible: pet.isNeuteredVisible === true,
    wallPublic: pet.wallPublic !== false,
  }
}

export function normalizePetDetail(payload) {
  if (!payload?.pet) return payload
  return {
    ...normalizePetSummary(payload.pet),
    wall: payload.wall,
  }
}

export function toPhotoCommands(photos = []) {
  return photos
    .map(photo => ({
      fileId: photo.fileId || photo.id,
    }))
    .filter(photo => photo.fileId)
}

export function createPetCommand(payload, sortOrder) {
  const photoCommands = toPhotoCommands(payload.photos)
  const avatarFileId =
    payload.avatarFileId ||
    photoCommands[0]?.fileId ||
    ''

  if (!avatarFileId) {
    throw new Error('宠物封面尚未完成上传')
  }

  return {
    name: payload.name,
    categoryId: payload.categoryId,
    gender: payload.gender,
    birthday: payload.birthday,
    homeDate: payload.homeDate,
    neutered: Boolean(payload.neutered),
    isNeuteredVisible: Boolean(payload.isNeuteredVisible),
    wallPublic: payload.wallPublic !== false,
    personality: payload.personality,
    intro: payload.intro,
    avatarFileId,
    photos: photoCommands,
    wall: payload.wall,
    sortOrder,
  }
}

export function updatePetCommand(payload) {
  const command = createPetCommand(payload)
  delete command.sortOrder
  delete command.wall
  return command
}

export function normalizeWallCommand(wall, photos = []) {
  const petPhotoIdByFileId = new Map(
    photos.map(photo => [photo.fileId, photo.id]),
  )
  const mapPhotoId = photoId =>
    petPhotoIdByFileId.get(photoId) || photoId

  return {
    ...wall,
    photoIds: (wall.photoIds || []).map(mapPhotoId),
    singlePhotoId: mapPhotoId(wall.singlePhotoId),
  }
}
