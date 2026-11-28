"""Données de départ : reprend le menu de démonstration de « Café El Bahri ».
Usage : python seed.py   (crée le café, un admin, deux serveurs et 8 tables avec leur QR code)
        python seed.py   à nouveau : n'ajoute rien, réaffiche seulement les liens des tables."""
import json, os, secrets
from sqlalchemy import select
from app import models
from app.database import Base, SessionLocal, engine
from app.security import hash_password

DATA = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "seed_data.json"), encoding="utf-8"))
CLIENT_URL = os.getenv("CLIENT_URL", "http://localhost:5173")


def print_links(db, cafe):
    print("\nLiens à mettre dans les QR codes (un par table) :")
    for t in db.scalars(select(models.Table).where(models.Table.cafe_id == cafe.id).order_by(models.Table.id)):
        waiter = db.get(models.User, t.waiter_id).email if t.waiter_id else "aucun serveur"
        print(f"  Table {t.number:>2}  ({waiter})  {CLIENT_URL}/?cafe={cafe.slug}&table={t.qr_token}")


def run():
    Base.metadata.create_all(engine)
    with SessionLocal() as db:
        existing = db.scalar(select(models.Cafe).where(models.Cafe.slug == "bahri"))
        if existing:
            print("Déjà initialisé.")
            print_links(db, existing)
            return
        c = DATA["cafe"]
        cafe = models.Cafe(slug="bahri", name=c["name"], description=c["description"], logo=c["logo"], opening_hours=c["openingHours"])
        db.add(cafe); db.flush()
        ids = {}
        for pos, k in enumerate(DATA["categories"]):
            cat = models.Category(cafe_id=cafe.id, name=k["name"], position=pos); db.add(cat); db.flush()
            ids[k["id"]] = cat.id
        for p in DATA["products"]:
            db.add(models.Product(cafe_id=cafe.id, category_id=ids[p["categoryId"]], name=p["name"], description=p["description"],
                                  price=p["price"], image=p["image"], available=p["available"]))
        db.add(models.User(email="admin@bahri.local", password_hash=hash_password("Admin1234!"), role="cafe_admin", cafe_id=cafe.id))
        w1 = models.User(email="serveur@bahri.local", password_hash=hash_password("Serveur1234!"), role="waiter", cafe_id=cafe.id)
        w2 = models.User(email="sana@bahri.local", password_hash=hash_password("Serveur1234!"), role="waiter", cafe_id=cafe.id)
        db.add_all([w1, w2]); db.flush()
        for n in range(1, 9):
            db.add(models.Table(cafe_id=cafe.id, number=str(n), qr_token=secrets.token_urlsafe(9), waiter_id=(w1 if n <= 4 else w2).id))
        db.commit()
        print("OK : café 'bahri'")
        print("  admin café : admin@bahri.local / Admin1234!")
        print("  serveurs   : serveur@bahri.local (tables 1-4) et sana@bahri.local (tables 5-8) / Serveur1234!")
        print_links(db, cafe)


if __name__ == "__main__":
    run()
