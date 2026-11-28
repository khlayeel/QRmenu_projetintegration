from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import select
from sqlalchemy.orm import Session
from .. import models, schemas
from ..database import get_db
from ..security import hash_password, require_roles

router = APIRouter(prefix="/superadmin", tags=["super admin"], dependencies=[Depends(require_roles("super_admin"))])


def _out(c: models.Cafe):
    return {"id": c.id, "slug": c.slug, "name": c.name, "isActive": c.is_active}


@router.get("/cafes")
def list_cafes(db: Session = Depends(get_db)):
    return [_out(c) for c in db.scalars(select(models.Cafe).order_by(models.Cafe.id))]


@router.post("/cafes", status_code=201)
def create_cafe(data: schemas.CafeIn, db: Session = Depends(get_db)):
    if db.scalar(select(models.Cafe).where(models.Cafe.slug == data.slug)):
        raise HTTPException(409, "Ce slug existe déjà")
    c = models.Cafe(**data.model_dump())
    db.add(c); db.commit()
    return _out(c)


@router.patch("/cafes/{cid}")
def update_cafe(cid: int, data: schemas.CafePatch, db: Session = Depends(get_db)):
    c = db.get(models.Cafe, cid)
    if not c:
        raise HTTPException(404, "Café introuvable")
    for k, v in data.model_dump(exclude_unset=True).items():
        setattr(c, k, v)
    db.commit()
    return _out(c)


@router.post("/cafes/{cid}/users", status_code=201)
def create_user(cid: int, data: schemas.UserIn, db: Session = Depends(get_db)):
    if not db.get(models.Cafe, cid):
        raise HTTPException(404, "Café introuvable")
    email = data.email.lower().strip()
    if db.scalar(select(models.User).where(models.User.email == email)):
        raise HTTPException(409, "Cet email existe déjà")
    u = models.User(email=email, password_hash=hash_password(data.password), role=data.role, cafe_id=cid)
    db.add(u); db.commit()
    return {"id": u.id, "email": u.email, "role": u.role}
