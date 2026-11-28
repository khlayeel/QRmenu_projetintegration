from sqlalchemy import create_engine, event
from sqlalchemy.orm import DeclarativeBase, sessionmaker
from .config import DATABASE_URL

_is_sqlite = DATABASE_URL.startswith("sqlite")
_args = {"check_same_thread": False} if _is_sqlite else {}
engine = create_engine(DATABASE_URL, connect_args=_args, pool_pre_ping=True)
SessionLocal = sessionmaker(bind=engine, autoflush=False)

if _is_sqlite:
    # SQLite ignore les clés étrangères par défaut : sans cette ligne, supprimer un produit ou une table
    # laisse des références cassées (ON DELETE SET NULL / CASCADE ne s'exécutent pas).
    @event.listens_for(engine, "connect")
    def _fk_on(dbapi_conn, _):
        dbapi_conn.execute("PRAGMA foreign_keys=ON")


class Base(DeclarativeBase):
    pass


def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
