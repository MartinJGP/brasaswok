const UNSPLASH_TO_LOCAL: Record<string, string> = {
  'photo-1598103442097-8b74394b95c6': '/images/dishes/pollo-entero.jpg',
  'photo-1626082927389-6cd097cdc6ec': '/images/dishes/medio-pollo.jpg',
  'photo-1587593810167-a84920ea0781': '/images/dishes/cuarto-pollo.jpg',
  'photo-1544025162-d76694265947': '/images/dishes/lomo-saltado.jpg',
  'photo-1569718212165-3a8278d5f624': '/images/dishes/tallarin-saltado.jpg',
  'photo-1603133872878-684f208fb84b': '/images/dishes/arroz-chaufa.jpg',
  'photo-1512058564366-18510be2db19': '/images/dishes/aeropuerto.jpg',
  'photo-1496116218417-1a781b1c416c': '/images/dishes/wantan-frito.jpg',
  'photo-1615870216519-2f9fa575fa5c': '/images/dishes/tequenos.jpg',
  'photo-1513558161293-cdaf765ed2fd': '/images/dishes/chicha-morada.jpg',
  'photo-1622483767028-3f66f32aef97': '/images/dishes/inka-kola.jpg'
};

export const DEFAULT_DISH_IMAGE = '/images/dishes/default-dish.jpg';

export function resolveDishImageUrl(url?: string | null): string {
  if (!url || !url.trim()) {
    return DEFAULT_DISH_IMAGE;
  }

  const trimmed = url.trim();
  if (trimmed.includes('images.unsplash.com')) {
    for (const [photoId, localPath] of Object.entries(UNSPLASH_TO_LOCAL)) {
      if (trimmed.includes(photoId)) {
        return localPath;
      }
    }
    return DEFAULT_DISH_IMAGE;
  }

  return trimmed;
}
