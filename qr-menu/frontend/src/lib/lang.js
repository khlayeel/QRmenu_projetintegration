import { translations } from '../data/i18n';

export const readLang = () => {
  try {
    const saved = localStorage.getItem('qr-menu-language');
    return translations[saved] ? saved : 'fr';
  } catch {
    return 'fr';
  }
};

export const saveLang = (lang) => {
  try {
    localStorage.setItem('qr-menu-language', lang);
  } catch {
    /* stockage indisponible : on ignore */
  }
};
