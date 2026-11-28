from datetime import timezone
from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy import func, select
from sqlalchemy.orm import Session, selectinload
from .. import config, models, schemas
from ..database import get_db

router = APIRouter(prefix="/cafes", tags=["public"])


def get_cafe(db: Session, slug: str) -> models.Cafe:
    cafe = db.scalar(select(models.Cafe).where(models.Cafe.slug == slug, models.Cafe.is_active.is_(True)))
    if not cafe:
        raise HTTPException(404, "Café introuvable")
    return cafe


@router.get("/{slug}/menu")
def menu(slug: str, db: Session = Depends(get_db)):
    cafe = db.scalar(
        select(models.Cafe)
        .where(models.Cafe.slug == slug, models.Cafe.is_active.is_(True))
        .options(selectinload(models.Cafe.categories).selectinload(models.Category.products))
    )
    if not cafe:
        raise HTTPException(404, "Café introuvable")
    return {
        "cafe": {
            "id": cafe.id, "slug": cafe.slug, "name": cafe.name, "description": cafe.description or {},
            "logo": cafe.logo, "openingHours": cafe.opening_hours,
        },
        "categories": [{"id": c.id, "name": c.name, "subtitle": c.subtitle} for c in cafe.categories],
        "products": [
            {"id": p.id, "categoryId": c.id, "name": p.name, "description": p.description or {},
             "price": p.price, "available": p.available, "image": p.image}
            for c in cafe.categories for p in c.products if p.available
        ],
    }


def get_table(db: Session, cafe: models.Cafe, token: str | None) -> models.Table:
    """Retrouve la table à partir du jeton du QR code. Un jeton inconnu ou d'un autre café = 404."""
    t = db.scalar(select(models.Table).where(models.Table.qr_token == (token or ""), models.Table.cafe_id == cafe.id))
    if not t:
        raise HTTPException(404, "Table introuvable : scannez à nouveau le QR code de votre table.")
    return t


def _status_out(o: models.Order):
    return {
        "id": o.id, "status": o.status, "total": o.total, "table": o.table_number, "note": o.note,
        "createdAt": o.created_at.replace(tzinfo=timezone.utc).isoformat(),
        "items": [{"name": i.name, "quantity": i.quantity, "unitPrice": i.unit_price} for i in o.items],
    }


@router.get("/{slug}/tables/{token}")
def table_info(slug: str, token: str, db: Session = Depends(get_db)):
    t = get_table(db, get_cafe(db, slug), token)
    return {"number": t.number}


@router.post("/{slug}/orders", status_code=201)
def create_order(slug: str, data: schemas.OrderIn, db: Session = Depends(get_db)):
    cafe = get_cafe(db, slug)
    table = get_table(db, cafe, data.table_token)
    active = db.scalar(
        select(func.count()).select_from(models.Order)
        .where(models.Order.table_id == table.id, models.Order.status.in_(models.ACTIVE_STATUSES))
    )
    if active >= config.MAX_ACTIVE_ORDERS_PER_TABLE:
        raise HTTPException(429, "Trop de commandes en cours pour cette table : appelez un serveur.")
    order = models.Order(cafe_id=cafe.id, table_id=table.id, table_number=table.number, note=(data.note or "").strip() or None)
    # Une même ligne envoyée deux fois (ou plus) est regroupée : une seule ligne de commande par produit.
    wanted: dict[int, int] = {}
    for it in data.items:
        wanted[it.product_id] = wanted.get(it.product_id, 0) + it.quantity
    total = 0.0
    for pid, qty in wanted.items():
        p = db.get(models.Product, pid)
        if not p or p.cafe_id != cafe.id or not p.available:
            raise HTTPException(422, f"Produit indisponible : {pid}")
        if qty > 50:
            raise HTTPException(422, "Quantité maximale : 50 par produit")
        total += p.price * qty
        order.items.append(models.OrderItem(product_id=p.id, name=p.name, unit_price=p.price, quantity=qty))
    order.total = round(total, 2)
    db.add(order)
    db.commit()
    return _status_out(order)


@router.get("/{slug}/orders/{order_id}")
def order_status(slug: str, order_id: int, table: str, db: Session = Depends(get_db)):
    """Suivi côté client. Il faut le jeton de la table : on ne peut pas lire la commande d'une autre table."""
    cafe = get_cafe(db, slug)
    t = get_table(db, cafe, table)
    o = db.get(models.Order, order_id)
    if not o or o.cafe_id != cafe.id or o.table_id != t.id:
        raise HTTPException(404, "Commande introuvable")
    return _status_out(o)
