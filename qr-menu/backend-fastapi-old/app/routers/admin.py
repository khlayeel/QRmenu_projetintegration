import os
import secrets
import uuid
from datetime import timezone
from fastapi import APIRouter, Depends, File, HTTPException, UploadFile
from sqlalchemy import func, select
from sqlalchemy.orm import Session
from .. import config, models, schemas
from ..database import get_db
from ..security import hash_password, require_roles

router = APIRouter(prefix="/admin", tags=["café admin"])
staff = require_roles("cafe_admin", "super_admin")
only_admin = require_roles("cafe_admin")


def own_cafe(user: models.User) -> int:
    if user.cafe_id is None:
        raise HTTPException(400, "Ce compte n'est lié à aucun café")
    return user.cafe_id


def _cat(db, user, cid) -> models.Category:
    c = db.get(models.Category, cid)
    if not c or c.cafe_id != own_cafe(user):
        raise HTTPException(404, "Catégorie introuvable")
    return c


def _prod(db, user, pid) -> models.Product:
    p = db.get(models.Product, pid)
    if not p or p.cafe_id != own_cafe(user):
        raise HTTPException(404, "Produit introuvable")
    return p


def _label(name: dict | None) -> str:
    name = name or {}
    return name.get("fr") or name.get("en") or name.get("ar") or ""


# ---- Mon café
@router.get("/cafe")
def my_cafe(db: Session = Depends(get_db), user=Depends(only_admin)):
    c = db.get(models.Cafe, own_cafe(user))
    return {"id": c.id, "slug": c.slug, "name": _label(c.name), "clientUrl": config.CLIENT_URL}


# ---- Catégories
@router.get("/categories")
def list_categories(db: Session = Depends(get_db), user=Depends(only_admin)):
    cafe_id = own_cafe(user)
    counts = dict(db.execute(select(models.Product.category_id, func.count()).where(models.Product.cafe_id == cafe_id).group_by(models.Product.category_id)).all())
    rows = db.scalars(select(models.Category).where(models.Category.cafe_id == cafe_id).order_by(models.Category.position, models.Category.id))
    return [{"id": c.id, "name": c.name, "subtitle": c.subtitle, "label": _label(c.name), "position": c.position,
             "productCount": counts.get(c.id, 0)} for c in rows]


@router.post("/categories", status_code=201)
def create_category(data: schemas.CategoryIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    cafe_id = own_cafe(user)
    pos = data.position
    if pos is None:
        pos = len(db.scalars(select(models.Category).where(models.Category.cafe_id == cafe_id)).all())
    c = models.Category(cafe_id=cafe_id, name=data.name, subtitle=data.subtitle, position=pos)
    db.add(c); db.commit()
    return {"id": c.id}


@router.put("/categories/{cid}")
def update_category(cid: int, data: schemas.CategoryIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    c = _cat(db, user, cid)
    c.name, c.subtitle = data.name, data.subtitle
    if data.position is not None:
        c.position = data.position
    db.commit()
    return {"id": c.id}


@router.delete("/categories/{cid}", status_code=204)
def delete_category(cid: int, db: Session = Depends(get_db), user=Depends(only_admin)):
    db.delete(_cat(db, user, cid)); db.commit()


# ---- Produits
def _product_out(p: models.Product):
    return {"id": p.id, "categoryId": p.category_id, "name": p.name, "label": _label(p.name), "description": p.description,
            "price": p.price, "image": p.image, "available": p.available}


@router.get("/products")
def list_products(category_id: int | None = None, db: Session = Depends(get_db), user=Depends(only_admin)):
    q = select(models.Product).where(models.Product.cafe_id == own_cafe(user)).order_by(models.Product.id)
    if category_id is not None:
        q = q.where(models.Product.category_id == category_id)
    return [_product_out(p) for p in db.scalars(q)]


@router.put("/products/{pid}")
def replace_product(pid: int, data: schemas.ProductIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    """Remplace tous les champs du produit (PUT). Pour ne changer qu'un champ, utiliser PATCH."""
    p = _prod(db, user, pid)
    _cat(db, user, data.category_id)
    for k, v in data.model_dump().items():
        setattr(p, k, v)
    db.commit()
    return _product_out(p)


@router.post("/products", status_code=201)
def create_product(data: schemas.ProductIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    _cat(db, user, data.category_id)
    p = models.Product(cafe_id=own_cafe(user), **data.model_dump())
    db.add(p); db.commit()
    return {"id": p.id}


@router.patch("/products/{pid}")
def update_product(pid: int, data: schemas.ProductPatch, db: Session = Depends(get_db), user=Depends(only_admin)):
    p = _prod(db, user, pid)
    changes = data.model_dump(exclude_unset=True)
    if "category_id" in changes:
        _cat(db, user, changes["category_id"])
    if "name" in changes and not schemas._clean(changes["name"]):
        raise HTTPException(422, "Le nom est obligatoire")
    if "description" in changes:
        changes["description"] = schemas._clean(changes["description"])
    for k, v in changes.items():
        setattr(p, k, v)
    db.commit()
    return {"id": p.id}


@router.delete("/products/{pid}", status_code=204)
def delete_product(pid: int, db: Session = Depends(get_db), user=Depends(only_admin)):
    db.delete(_prod(db, user, pid)); db.commit()


# ---- Image
@router.post("/upload")
async def upload(file: UploadFile = File(...), user=Depends(only_admin)):
    ext = {"image/jpeg": ".jpg", "image/png": ".png", "image/webp": ".webp"}.get(file.content_type)
    if not ext:
        raise HTTPException(415, "Formats acceptés : JPG, PNG, WEBP")
    data = await file.read()
    if len(data) > 5 * 1024 * 1024:
        raise HTTPException(413, "Image trop lourde (5 Mo max)")
    os.makedirs(config.UPLOAD_DIR, exist_ok=True)
    name = f"{uuid.uuid4().hex}{ext}"
    with open(os.path.join(config.UPLOAD_DIR, name), "wb") as f:
        f.write(data)
    return {"url": f"/uploads/{name}"}


# ---- Tables et QR codes
def _table_out(db, t: models.Table):
    cafe = db.get(models.Cafe, t.cafe_id)
    waiter = db.get(models.User, t.waiter_id) if t.waiter_id else None
    return {"id": t.id, "number": t.number, "token": t.qr_token, "waiterId": t.waiter_id,
            "waiterEmail": waiter.email if waiter else None,
            "qrUrl": f"{config.CLIENT_URL}/?cafe={cafe.slug}&table={t.qr_token}"}


@router.get("/tables")
def list_tables(db: Session = Depends(get_db), user=Depends(only_admin)):
    rows = db.scalars(select(models.Table).where(models.Table.cafe_id == own_cafe(user)).order_by(models.Table.id))
    return [_table_out(db, t) for t in rows]


def _waiter_ok(db, user, waiter_id):
    if waiter_id is None:
        return
    w = db.get(models.User, waiter_id)
    if not w or w.cafe_id != own_cafe(user) or w.role != "waiter":
        raise HTTPException(422, "Serveur introuvable dans ce café")


@router.post("/tables", status_code=201)
def create_table(data: schemas.TableIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    cafe_id = own_cafe(user)
    _waiter_ok(db, user, data.waiter_id)
    if db.scalar(select(models.Table).where(models.Table.cafe_id == cafe_id, models.Table.number == data.number)):
        raise HTTPException(409, "Ce numéro de table existe déjà")
    t = models.Table(cafe_id=cafe_id, number=data.number, waiter_id=data.waiter_id, qr_token=secrets.token_urlsafe(9))
    db.add(t); db.commit()
    return _table_out(db, t)


@router.patch("/tables/{tid}")
def update_table(tid: int, data: schemas.TablePatch, db: Session = Depends(get_db), user=Depends(only_admin)):
    t = db.get(models.Table, tid)
    if not t or t.cafe_id != own_cafe(user):
        raise HTTPException(404, "Table introuvable")
    changes = data.model_dump(exclude_unset=True)
    if "waiter_id" in changes:
        _waiter_ok(db, user, changes["waiter_id"])
        t.waiter_id = changes["waiter_id"]
    if changes.get("number"):
        t.number = changes["number"]
    db.commit()
    return _table_out(db, t)


@router.put("/tables/{tid}")
def replace_table(tid: int, data: schemas.TableIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    """Remplace le numéro et le serveur de la table (PUT). Le jeton du QR code ne change jamais."""
    t = db.get(models.Table, tid)
    if not t or t.cafe_id != own_cafe(user):
        raise HTTPException(404, "Table introuvable")
    _waiter_ok(db, user, data.waiter_id)
    clash = db.scalar(select(models.Table).where(models.Table.cafe_id == t.cafe_id, models.Table.number == data.number, models.Table.id != t.id))
    if clash:
        raise HTTPException(409, "Ce numéro de table existe déjà")
    t.number, t.waiter_id = data.number, data.waiter_id
    db.commit()
    return _table_out(db, t)


@router.delete("/tables/{tid}", status_code=204)
def delete_table(tid: int, db: Session = Depends(get_db), user=Depends(only_admin)):
    t = db.get(models.Table, tid)
    if not t or t.cafe_id != own_cafe(user):
        raise HTTPException(404, "Table introuvable")
    db.delete(t); db.commit()


# ---- Serveurs
def _staff_out(db, u: models.User):
    tables = db.scalar(select(func.count()).select_from(models.Table).where(models.Table.waiter_id == u.id))
    return {"id": u.id, "email": u.email, "isActive": u.is_active, "tableCount": tables}


def _waiter(db, user, wid) -> models.User:
    w = db.get(models.User, wid)
    if not w or w.cafe_id != own_cafe(user) or w.role != "waiter":
        raise HTTPException(404, "Serveur introuvable")
    return w


@router.get("/staff")
def list_staff(db: Session = Depends(get_db), user=Depends(only_admin)):
    rows = db.scalars(select(models.User).where(models.User.cafe_id == own_cafe(user), models.User.role == "waiter").order_by(models.User.id))
    return [_staff_out(db, u) for u in rows]


@router.post("/staff", status_code=201)
def create_staff(data: schemas.StaffIn, db: Session = Depends(get_db), user=Depends(only_admin)):
    email = data.email.lower().strip()
    if db.scalar(select(models.User).where(models.User.email == email)):
        raise HTTPException(409, "Un compte existe déjà avec cet email")
    u = models.User(email=email, password_hash=hash_password(data.password), role="waiter", cafe_id=own_cafe(user))
    db.add(u); db.commit()
    return _staff_out(db, u)


@router.put("/staff/{wid}")
def replace_staff(wid: int, data: schemas.StaffPut, db: Session = Depends(get_db), user=Depends(only_admin)):
    w = _waiter(db, user, wid)
    email = data.email.lower().strip()
    clash = db.scalar(select(models.User).where(models.User.email == email, models.User.id != w.id))
    if clash:
        raise HTTPException(409, "Un compte existe déjà avec cet email")
    w.email, w.is_active = email, data.is_active
    if data.password:
        w.password_hash = hash_password(data.password)
    db.commit()
    return _staff_out(db, w)


@router.delete("/staff/{wid}", status_code=204)
def delete_staff(wid: int, db: Session = Depends(get_db), user=Depends(only_admin)):
    w = _waiter(db, user, wid)
    db.delete(w); db.commit()          # ses tables restent, sans serveur (ON DELETE SET NULL)


# ---- Commandes (admin + serveur)
orders_router = APIRouter(prefix="/orders", tags=["commandes"])
waiter_or_admin = require_roles("cafe_admin", "waiter")


def _order_out(o: models.Order):
    return {"id": o.id, "table": o.table_number, "status": o.status, "note": o.note, "total": o.total,
            "createdAt": o.created_at.replace(tzinfo=timezone.utc).isoformat(),   # UTC explicite : le téléphone convertit en heure locale
            "items": [{"name": _label(i.name) or "Article", "quantity": i.quantity, "unitPrice": i.unit_price} for i in o.items]}


def _visible_orders(user: models.User):
    """RG10 : un serveur ne voit que les commandes des tables qui lui sont attribuées ; le gérant voit tout le café."""
    q = select(models.Order).where(models.Order.cafe_id == own_cafe(user))
    if user.role == "waiter":
        q = q.where(models.Order.table_id.in_(select(models.Table.id).where(models.Table.waiter_id == user.id)))
    return q


@orders_router.get("")
def list_orders(status: str | None = None, db: Session = Depends(get_db), user=Depends(waiter_or_admin)):
    q = _visible_orders(user).order_by(models.Order.id.desc()).limit(200)
    if status:
        q = q.where(models.Order.status == status)
    return [_order_out(o) for o in db.scalars(q)]


@orders_router.patch("/{oid}/status")
def set_status(oid: int, data: schemas.StatusIn, db: Session = Depends(get_db), user=Depends(waiter_or_admin)):
    if data.status not in models.ORDER_STATUSES:
        raise HTTPException(422, "Statut invalide")
    o = db.scalar(_visible_orders(user).where(models.Order.id == oid))
    if not o:
        raise HTTPException(404, "Commande introuvable")
    allowed = list(models.NEXT_STATUS.get(o.status, []))
    if user.role == "cafe_admin" and o.status in models.ACTIVE_STATUSES and "cancelled" not in allowed:
        allowed.append("cancelled")          # le gérant peut annuler une commande tant qu'elle n'est pas terminée
    if data.status not in allowed:
        raise HTTPException(409, f"Passage impossible : {o.status} -> {data.status}")
    o.status = data.status
    db.commit()
    return _order_out(o)
