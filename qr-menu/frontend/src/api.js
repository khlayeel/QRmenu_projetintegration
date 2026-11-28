// Appels à l'API FastAPI. L'URL se règle dans .env (VITE_API_URL).
// Sans VITE_API_URL, on vise le même ordinateur que la page, port 8000 : la page marche aussi depuis un téléphone
// qui ouvre http://192.168.x.x:5173 (localhost désignerait le téléphone lui-même).
const guess = `${window.location.protocol}//${window.location.hostname}:8000`;
export const API_URL = (import.meta.env.VITE_API_URL || guess).replace(/\/$/, '');
const LANGS = ['fr', 'en', 'ar'];

// Complète les langues manquantes (ex. description vide en arabe) pour que
// les composants puissent toujours lire value[lang] sans erreur.
export const fillLangs = (value) => {
  const base = value || {};
  const fallback = base.fr || base.en || base.ar || '';
  return Object.fromEntries(LANGS.map((l) => [l, base[l] || fallback]));
};

export const assetUrl = (path) => (!path ? path : /^(https?:|data:)/.test(path) ? path : path.startsWith('/uploads') ? `${API_URL}${path}` : path);

const fail = (code) => Object.assign(new Error(code), { code });

async function request(path, options) {
  try {
    return await fetch(`${API_URL}${path}`, options);
  } catch {
    throw fail('network');
  }
}

export async function fetchMenu(slug) {
  const res = await request(`/cafes/${encodeURIComponent(slug)}/menu`);
  if (res.status === 404) throw fail('not-found');
  if (!res.ok) throw fail('server');
  const data = await res.json();
  return {
    cafe: {
      ...data.cafe,
      name: fillLangs(data.cafe.name),
      description: fillLangs(data.cafe.description),
      logo: assetUrl(data.cafe.logo),
      openingHours: data.cafe.openingHours || '',
    },
    categories: data.categories.map((c) => ({ ...c, name: fillLangs(c.name), subtitle: fillLangs(c.subtitle) })),
    products: data.products.map((p) => ({
      ...p,
      name: fillLangs(p.name),
      description: fillLangs(p.description),
      image: assetUrl(p.image),
    })),
  };
}

// Numéro de la table lu dans le QR code. 404 = jeton inconnu.
export async function fetchTable(slug, token) {
  const res = await request(`/cafes/${encodeURIComponent(slug)}/tables/${encodeURIComponent(token)}`);
  if (res.status === 404) throw fail('bad-table');
  if (!res.ok) throw fail('server');
  return res.json();
}

export async function createOrder(slug, { tableToken, note, items }) {
  const res = await request(`/cafes/${encodeURIComponent(slug)}/orders`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      table_token: tableToken,
      note: note.trim() || null,
      items: items.map(({ productId, quantity }) => ({ product_id: productId, quantity })),
    }),
  });
  if (res.status === 404) throw fail('bad-table');
  if (res.status === 422) throw fail('unavailable');
  if (res.status === 429) throw fail('too-many');
  if (!res.ok) throw fail('server');
  return res.json();
}

export async function fetchOrder(slug, id, tableToken) {
  const res = await request(`/cafes/${encodeURIComponent(slug)}/orders/${id}?table=${encodeURIComponent(tableToken)}`);
  if (res.status === 404) throw fail('not-found');
  if (!res.ok) throw fail('server');
  return res.json();
}
