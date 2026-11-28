import { useEffect, useRef, useState } from 'react';
import { LANGUAGES, translations } from '../data/i18n';

export default function Header({ cafe, lang, onLangChange, table }) {
  const t = translations[lang];
  const [open, setOpen] = useState(false);
  const pickerRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (pickerRef.current && !pickerRef.current.contains(e.target)) setOpen(false);
    };
    document.addEventListener('click', close);
    return () => document.removeEventListener('click', close);
  }, []);

  return (
    <header className="menu-header">
      <div className="header-topline">
        <span className="brand-mark">QR MENU</span>
        <div className="language-picker" ref={pickerRef}>
          <button
            className="language-toggle"
            type="button"
            aria-haspopup="listbox"
            aria-expanded={open}
            aria-label={t.chooseLang}
            onClick={() => setOpen((v) => !v)}
          >
            {lang.toUpperCase()}
          </button>
          {open && (
            <div className="language-menu" role="listbox" aria-label={t.chooseLang}>
              {LANGUAGES.map((l) => (
                <button
                  key={l.code}
                  type="button"
                  role="option"
                  aria-selected={l.code === lang}
                  className={`language-option ${l.code === lang ? 'active' : ''}`}
                  onClick={() => {
                    onLangChange(l.code);
                    setOpen(false);
                  }}
                >
                  {l.label} <span>{l.code.toUpperCase()}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="cafe-info">
        <div className="logo-frame">
          <img src={cafe.logo} alt="" className="cafe-logo" />
        </div>
        <h1>{cafe.name[lang]}</h1>
        <p>{cafe.description[lang]}</p>
        <div className="cafe-meta">
          <span>{t.address}</span>
          <span>{cafe.openingHours}</span>
        </div>
        {table?.number && <span className="table-chip">{t.table} {table.number}</span>}
      </div>
    </header>
  );
}
