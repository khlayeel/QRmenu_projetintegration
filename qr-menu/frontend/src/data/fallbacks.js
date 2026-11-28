// Image de secours (SVG) si la photo d'un produit manque ou ne charge pas.
const demoImage = (label, background, foreground) => {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 240">
    <rect width="400" height="240" fill="${background}"/>
    <circle cx="200" cy="100" r="58" fill="${foreground}" opacity=".9"/>
    <text x="200" y="185" text-anchor="middle" fill="white" font-family="sans-serif" font-size="28" font-weight="700">${label}</text>
  </svg>`;
  return `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(svg)}`;
};

const palette = [
  ['Café', '#4b2e20', '#c58b5a'],
  ['Jus', '#b85c38', '#f4a460'],
  ['Frais', '#8a5a44', '#e7bd8f'],
  ['Doux', '#704c3b', '#e8ad88'],
  ['Snack', '#48644e', '#d8ad68'],
];

export const fallbackFor = (index) => demoImage(...palette[index % palette.length]);
