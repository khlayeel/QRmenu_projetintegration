import re
import unicodedata
from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import OAuth2PasswordRequestForm
from sqlalchemy import select
from sqlalchemy.orm import Session
from .. import models, schemas, security
from ..database import get_db

router = APIRouter(prefix="/auth", tags=["auth"])


@router.post("/login")
def login(form: OAuth2PasswordRequestForm = Depends(), db: Session = Depends(get_db)):
    user = db.scalar(select(models.User).where(models.User.email == form.username.lower().strip()))
    if not user or not user.is_active or not security.verify_password(form.password, user.password_hash):
        raise HTTPException(401, "Email ou mot de passe incorrect")
    return {"access_token": security.create_token(user), "token_type": "bearer", "role": user.role, "cafe_id": user.cafe_id, "email": user.email}


def _slugify(name: str) -> str:
    ascii_name = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode()
    slug = re.sub(r"[^a-z0-9]+", "-", ascii_name.lower()).strip("-")[:60]
    return slug if len(slug) >= 2 else "cafe"          # nom en arabe : pas de lettres latines -> "cafe"


@router.post("/register", status_code=201)
def register(data: schemas.RegisterIn, db: Session = Depends(get_db)):
    """Inscription : crée un café vide et son gérant, et connecte directement la personne."""
    email = data.email.lower().strip()
    if db.scalar(select(models.User).where(models.User.email == email)):
        raise HTTPException(409, "Un compte existe déjà avec cet email")
    base = _slugify(data.cafe_name)
    slug, n = base, 1
    while db.scalar(select(models.Cafe).where(models.Cafe.slug == slug)):
        n += 1
        slug = f"{base}-{n}"
    cafe = models.Cafe(slug=slug, name={"fr": data.cafe_name.strip()})
    db.add(cafe)
    db.flush()
    user = models.User(email=email, password_hash=security.hash_password(data.password), role="cafe_admin", cafe_id=cafe.id)
    db.add(user)
    db.commit()
    return {"access_token": security.create_token(user), "token_type": "bearer", "role": user.role, "cafe_id": user.cafe_id, "email": user.email}


@router.get("/me")
def me(user: models.User = Depends(security.current_user)):
    return {"id": user.id, "email": user.email, "role": user.role, "cafe_id": user.cafe_id}
