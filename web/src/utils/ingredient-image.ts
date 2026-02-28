const LEGACY_MAP_KEY = 'cook_ingredient_images'
const ITEM_KEY_PREFIX = 'cook_ingredient_image_'

function itemKey(id: number): string {
  return `${ITEM_KEY_PREFIX}${id}`
}

export async function fileToDataUrl(file: File): Promise<string> {
  return await new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result ?? ''))
    reader.onerror = () => reject(new Error('图片读取失败'))
    reader.readAsDataURL(file)
  })
}

export function setIngredientImage(id: number, dataUrl: string): boolean {
  if (!dataUrl.trim()) {
    return false
  }
  try {
    localStorage.setItem(itemKey(id), dataUrl)
    return true
  } catch {
    return false
  }
}

export function getIngredientImage(id: number): string {
  const current = localStorage.getItem(itemKey(id))
  if (current && current.trim()) {
    return current
  }

  const legacyRaw = localStorage.getItem(LEGACY_MAP_KEY)
  if (!legacyRaw) {
    return ''
  }

  try {
    const legacyMap = JSON.parse(legacyRaw) as Record<string, string>
    const legacyImage = legacyMap[String(id)]
    if (typeof legacyImage !== 'string' || !legacyImage.trim()) {
      return ''
    }
    try {
      localStorage.setItem(itemKey(id), legacyImage)
    } catch {
      // ignore migration write error
    }
    return legacyImage
  } catch {
    return ''
  }
}

export function removeIngredientImage(id: number): void {
  try {
    localStorage.removeItem(itemKey(id))
  } catch {
    // ignore
  }

  const legacyRaw = localStorage.getItem(LEGACY_MAP_KEY)
  if (!legacyRaw) {
    return
  }

  try {
    const legacyMap = JSON.parse(legacyRaw) as Record<string, string>
    if (Object.prototype.hasOwnProperty.call(legacyMap, String(id))) {
      delete legacyMap[String(id)]
      localStorage.setItem(LEGACY_MAP_KEY, JSON.stringify(legacyMap))
    }
  } catch {
    // ignore
  }
}
