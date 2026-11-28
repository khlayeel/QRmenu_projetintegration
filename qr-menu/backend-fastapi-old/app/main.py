import os
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.staticfiles import StaticFiles
from sqlalchemy import select
from . import config, models
from .database import Base, SessionLocal, engine
from .routers import admin, auth, public, superadmin
from .security import hash_password


@asynccontextmanager
async def lifespan(app: FastAPI):
    if config.SECRET_KEY == "dev-secret-change-me":
        print("ATTENTION : SECRET_KEY par défaut. Définissez-la dans .env avant toute mise en ligne.")
    Base.metadata.create_all(engine)
    with SessionLocal() as db:
        if not db.scalar(select(models.User).where(models.User.role == "super_admin")):
            db.add(models.User(email=config.SUPER_ADMIN_EMAIL.lower(), password_hash=hash_password(config.SUPER_ADMIN_PASSWORD), role="super_admin"))
            db.commit()
    yield


app = FastAPI(title="QR Menu API", version="1.0.0", lifespan=lifespan)
app.add_middleware(CORSMiddleware, allow_origins=config.CORS_ORIGINS, allow_origin_regex=config.CORS_ORIGIN_REGEX, allow_methods=["*"], allow_headers=["*"])
os.makedirs(config.UPLOAD_DIR, exist_ok=True)
app.mount("/uploads", StaticFiles(directory=config.UPLOAD_DIR), name="uploads")
for r in (auth.router, public.router, admin.router, admin.orders_router, superadmin.router):
    app.include_router(r)


@app.get("/health")
def health():
    return {"ok": True}
