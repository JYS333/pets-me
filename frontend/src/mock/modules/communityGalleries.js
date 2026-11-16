import { MOCK_IMAGE_URLS } from '../imageAssets.js'

const createGalleryImage = (imageWidth, imageHeight) => ({
  coverUrl: MOCK_IMAGE_URLS.petPhoto,
  imageWidth,
  imageHeight,
})

export const petGalleries = {
  cat: [
    createGalleryImage(418, 627),
    createGalleryImage(418, 627),
    createGalleryImage(418, 418),
  ],
  dog: [
    createGalleryImage(418, 418),
    createGalleryImage(418, 300),
    createGalleryImage(512, 384),
  ],
  other: [
    createGalleryImage(418, 300),
    createGalleryImage(418, 418),
    createGalleryImage(418, 627),
  ],
}
