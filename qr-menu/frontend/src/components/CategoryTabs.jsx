import { translations } from '../data/i18n';

export default function CategoryTabs({ categories, selectedId, activeId, onSelect, lang }) {
  const t = translations[lang];
  const tabs = [{ id: null, name: { fr: t.all, en: t.all, ar: t.all } }, ...categories];

  return (
    <nav className="category-tabs">
      <div className="tabs" role="tablist" aria-label={t.categories}>
        {tabs.map((c) => (
          <button
            key={String(c.id)}
            type="button"
            role="tab"
            aria-selected={c.id === selectedId}
            className={`tab-button ${c.id === selectedId ? 'active' : ''} ${
              selectedId === null && c.id === activeId ? 'scroll-active' : ''
            }`}
            onClick={() => onSelect(c.id)}
          >
            {c.name[lang]}
          </button>
        ))}
      </div>
    </nav>
  );
}
