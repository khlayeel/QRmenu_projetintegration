"""Tests de COMPATIBILITÉ : les mêmes 13 tests que l'ancienne API FastAPI, mais lancés en HTTP contre un serveur démarré.

Pourquoi : l'application Kotlin et le client React ne connaissent que le contrat (URL, JSON, codes HTTP).
Si ces tests passent sur le nouveau backend Spring Boot comme sur FastAPI, ils ne verront aucune différence.

Mode d'emploi (le serveur doit être lancé sur une base NEUVE : supprimez le dossier backend-springboot/data avant) :
    pip install pytest httpx
    python -m pytest tests/test_contract.py -v
Autre adresse :  set API_URL=http://localhost:8000   (Windows)
"""
import os

import httpx
import pytest

API_URL = os.getenv("API_URL", "http://localhost:8000")


@pytest.fixture(scope="module")
def c():
    with httpx.Client(base_url=API_URL, timeout=30) as client:
        yield client


def login(c, email, pw):
    r = c.post("/auth/login", data={"username": email, "password": pw})
    assert r.status_code == 200, r.text
    return {"Authorization": f"Bearer {r.json()['access_token']}"}


def test_menu_public_shape(c):
    r = c.get("/cafes/bahri/menu"); assert r.status_code == 200
    d = r.json()
    assert d["cafe"]["name"]["fr"] == "Café El Bahri" and len(d["categories"]) == 5
    p = d["products"][0]
    assert {"id", "categoryId", "name", "description", "price", "available", "image"} <= p.keys()
    assert c.get("/cafes/nope/menu").status_code == 404


def test_auth_and_roles(c):
    assert c.post("/auth/login", data={"username": "admin@bahri.local", "password": "bad"}).status_code == 401
    assert c.post("/admin/categories", json={"name": {"fr": "x"}}).status_code == 401
    w = login(c, "serveur@bahri.local", "Serveur1234!")
    assert c.post("/admin/categories", json={"name": {"fr": "x"}}, headers=w).status_code == 403


def test_admin_crud_optional_description(c):
    h = login(c, "admin@bahri.local", "Admin1234!")
    cat = c.post("/admin/categories", json={"name": {"fr": "Salades"}, "subtitle": {"fr": "", "en": "Fresh"}}, headers=h).json()["id"]
    assert c.post("/admin/categories", json={"name": {"fr": " "}}, headers=h).status_code == 422
    pid = c.post("/admin/products", json={"category_id": cat, "name": {"fr": "César"}, "price": 9.5}, headers=h).json()["id"]
    menu = c.get("/cafes/bahri/menu").json()
    prod = next(p for p in menu["products"] if p["id"] == pid)
    assert prod["price"] == 9.5 and prod["description"] == {} and prod["available"] is True
    assert next(x for x in menu["categories"] if x["id"] == cat)["subtitle"] == {"en": "Fresh"}
    # PATCH partiel : un produit rendu indisponible disparaît du menu public (ce test était périmé dans test_api.py)
    assert c.patch(f"/admin/products/{pid}", json={"price": 10, "available": False}, headers=h).status_code == 200
    assert all(p["id"] != pid for p in c.get("/cafes/bahri/menu").json()["products"])
    assert next(p for p in c.get("/admin/products", headers=h).json() if p["id"] == pid)["price"] == 10
    assert c.delete(f"/admin/products/{pid}", headers=h).status_code == 204


def test_tenant_isolation(c):
    s = login(c, "admin@qrmenu.local", "ChangeMe123!")
    cid = c.post("/superadmin/cafes", json={"slug": "autre", "name": {"fr": "Autre"}}, headers=s).json()["id"]
    assert c.post(f"/superadmin/cafes/{cid}/users", json={"email": "a@autre.tn", "password": "Password123", "role": "cafe_admin"}, headers=s).status_code == 201
    other = login(c, "a@autre.tn", "Password123")
    pid = c.get("/cafes/bahri/menu").json()["products"][0]["id"]
    assert c.delete(f"/admin/products/{pid}", headers=other).status_code == 404


def tokens(c):
    h = login(c, "admin@bahri.local", "Admin1234!")
    return {t["number"]: t["token"] for t in c.get("/admin/tables", headers=h).json()}


def test_order_flow_and_waiter_scope(c):
    tk = tokens(c)
    p = c.get("/cafes/bahri/menu").json()["products"][0]
    assert c.get(f"/cafes/bahri/tables/{tk['1']}").json() == {"number": "1"}
    assert c.get("/cafes/bahri/tables/inconnu123").status_code == 404

    # sans jeton valide : refusé (on ne peut plus commander pour une table au hasard)
    assert c.post("/cafes/bahri/orders", json={"table_token": "faux-jeton-123", "items": [{"product_id": p["id"], "quantity": 1}]}).status_code == 404
    assert c.post("/cafes/bahri/orders", json={"table_token": tk["1"], "items": [{"product_id": 99999, "quantity": 1}]}).status_code == 422

    # deux lignes du même produit sont regroupées
    r = c.post("/cafes/bahri/orders", json={"table_token": tk["1"], "note": " sans sucre ", "items": [
        {"product_id": p["id"], "quantity": 1}, {"product_id": p["id"], "quantity": 1}]})
    assert r.status_code == 201
    o = r.json()
    assert o["total"] == p["price"] * 2 and len(o["items"]) == 1 and o["note"] == "sans sucre" and o["createdAt"].endswith("+00:00")

    # suivi : seule la bonne table peut lire sa commande
    assert c.get(f"/cafes/bahri/orders/{o['id']}", params={"table": tk["1"]}).json()["status"] == "new"
    assert c.get(f"/cafes/bahri/orders/{o['id']}", params={"table": tk["5"]}).status_code == 404

    # table 1 = serveur@ ; table 5 = sana@ : chacun ne voit que ses tables
    w1 = login(c, "serveur@bahri.local", "Serveur1234!")
    w2 = login(c, "sana@bahri.local", "Serveur1234!")
    assert any(x["id"] == o["id"] for x in c.get("/orders", headers=w1).json())
    assert not any(x["id"] == o["id"] for x in c.get("/orders", headers=w2).json())
    assert c.patch(f"/orders/{o['id']}/status", json={"status": "accepted"}, headers=w2).status_code == 404

    # transitions : pas de saut
    assert c.patch(f"/orders/{o['id']}/status", json={"status": "ready"}, headers=w1).status_code == 409
    assert c.patch(f"/orders/{o['id']}/status", json={"status": "zzz"}, headers=w1).status_code == 422
    for st in ("accepted", "preparing", "ready", "done"):
        assert c.patch(f"/orders/{o['id']}/status", json={"status": st}, headers=w1).json()["status"] == st
    assert c.patch(f"/orders/{o['id']}/status", json={"status": "new"}, headers=w1).status_code == 409
    assert c.get(f"/cafes/bahri/orders/{o['id']}", params={"table": tk["1"]}).json()["status"] == "done"


def test_refuse_and_flood_limit(c):
    tk = tokens(c)
    p = c.get("/cafes/bahri/menu").json()["products"][0]
    w2 = login(c, "sana@bahri.local", "Serveur1234!")
    body = {"table_token": tk["6"], "items": [{"product_id": p["id"], "quantity": 1}]}
    first = c.post("/cafes/bahri/orders", json=body).json()["id"]
    assert c.patch(f"/orders/{first}/status", json={"status": "cancelled"}, headers=w2).json()["status"] == "cancelled"
    ids = [c.post("/cafes/bahri/orders", json=body) for _ in range(5)]
    assert [r.status_code for r in ids] == [201] * 5
    assert c.post("/cafes/bahri/orders", json=body).status_code == 429     # 6e commande en cours : refusée


def test_unavailable_product_refused(c):
    h = login(c, "admin@bahri.local", "Admin1234!")
    tk = tokens(c)
    p = c.get("/cafes/bahri/menu").json()["products"][1]
    c.patch(f"/admin/products/{p['id']}", json={"available": False}, headers=h)
    assert c.post("/cafes/bahri/orders", json={"table_token": tk["2"], "items": [{"product_id": p["id"], "quantity": 1}]}).status_code == 422
    c.patch(f"/admin/products/{p['id']}", json={"available": True}, headers=h)


def test_tables_admin(c):
    h = login(c, "admin@bahri.local", "Admin1234!")
    w = login(c, "serveur@bahri.local", "Serveur1234!")
    assert c.get("/admin/tables", headers=w).status_code == 403
    staff = c.get("/admin/staff", headers=h).json()
    assert len(staff) == 2
    t = c.post("/admin/tables", json={"number": "9", "waiter_id": staff[0]["id"]}, headers=h)
    assert t.status_code == 201 and len(t.json()["token"]) >= 8
    assert c.post("/admin/tables", json={"number": "9"}, headers=h).status_code == 409
    assert c.patch(f"/admin/tables/{t.json()['id']}", json={"waiter_id": None}, headers=h).json()["waiterId"] is None
    assert c.patch(f"/admin/tables/{t.json()['id']}", json={"waiter_id": 9999}, headers=h).status_code == 422
    assert c.delete(f"/admin/tables/{t.json()['id']}", headers=h).status_code == 204


def test_delete_product_keeps_order_history(c):
    h = login(c, "admin@bahri.local", "Admin1234!")
    tk = tokens(c)
    cat = c.post("/admin/categories", json={"name": {"fr": "Temp"}}, headers=h).json()["id"]
    pid = c.post("/admin/products", json={"category_id": cat, "name": {"fr": "Temp"}, "price": 1}, headers=h).json()["id"]
    oid = c.post("/cafes/bahri/orders", json={"table_token": tk["3"], "items": [{"product_id": pid, "quantity": 1}]}).json()["id"]
    assert c.delete(f"/admin/categories/{cat}", headers=h).status_code == 204      # supprime aussi le produit
    orders = c.get("/orders", headers=h).json()
    assert next(o for o in orders if o["id"] == oid)["items"][0]["name"] == "Temp"  # l'historique reste lisible


# ---------- Interface admin (application mobile) : inscription, CRUD, QR codes ----------
def register(c, name, email, pw="Motdepasse1"):
    r = c.post("/auth/register", json={"cafe_name": name, "email": email, "password": pw})
    return r, ({"Authorization": f"Bearer {r.json()['access_token']}"} if r.status_code == 201 else None)


def test_register_then_login(c):
    r, h = register(c, "Café Les Jasmins", "jasmin@test.tn")
    assert r.status_code == 201 and r.json()["role"] == "cafe_admin"
    assert c.get("/admin/cafe", headers=h).json()["slug"] == "cafe-les-jasmins"
    assert login(c, "jasmin@test.tn", "Motdepasse1")                       # le même compte peut se reconnecter
    assert register(c, "Autre", "jasmin@test.tn")[0].status_code == 409    # email déjà pris
    assert register(c, "Autre", "court@test.tn", "abc")[0].status_code == 422   # mot de passe trop court
    r2, h2 = register(c, "Café Les Jasmins", "jasmin2@test.tn")            # même nom : le slug est rendu unique
    assert c.get("/admin/cafe", headers=h2).json()["slug"] == "cafe-les-jasmins-2"
    r3, h3 = register(c, "مقهى", "ar@test.tn")                              # nom sans lettres latines
    assert c.get("/admin/cafe", headers=h3).json()["slug"] == "cafe"


def test_admin_crud_and_isolation(c):
    _, h = register(c, "Chez Nour", "nour@test.tn")
    other = login(c, "admin@bahri.local", "Admin1234!")

    # catégories : POST, GET (avec nombre de produits), PUT, DELETE
    cid = c.post("/admin/categories", json={"name": {"fr": "Salades"}}, headers=h).json()["id"]
    assert c.put(f"/admin/categories/{cid}", json={"name": {"fr": "Salades fraîches", "en": "Salads"}}, headers=h).status_code == 200
    # produits : POST, GET, PUT (remplace tout), PATCH (un champ)
    pid = c.post("/admin/products", json={"category_id": cid, "name": {"fr": "Niçoise"}, "price": 12.5}, headers=h).json()["id"]
    cats = c.get("/admin/categories", headers=h).json()
    assert cats[0]["label"] == "Salades fraîches" and cats[0]["productCount"] == 1
    prods = c.get("/admin/products", headers=h).json()
    assert prods[0]["price"] == 12.5 and prods[0]["available"] is True
    assert c.put(f"/admin/products/{pid}", json={"category_id": cid, "name": {"fr": "Niçoise XL"}, "price": 15, "available": False}, headers=h).json()["label"] == "Niçoise XL"
    assert c.get("/admin/products", params={"category_id": cid}, headers=h).json()[0]["available"] is False
    assert c.put(f"/admin/products/{pid}", json={"category_id": cid, "name": {"fr": " "}, "price": 15}, headers=h).status_code == 422
    assert c.put(f"/admin/products/{pid}", json={"category_id": cid, "name": {"fr": "X"}, "price": -1}, headers=h).status_code == 422

    # isolation : un autre café ne voit ni ne modifie rien
    assert c.get("/admin/products", headers=other).json() != prods
    assert c.put(f"/admin/products/{pid}", json={"category_id": cid, "name": {"fr": "Pirate"}, "price": 1}, headers=other).status_code == 404
    assert c.delete(f"/admin/categories/{cid}", headers=other).status_code == 404

    # supprimer la catégorie supprime ses produits
    assert c.delete(f"/admin/categories/{cid}", headers=h).status_code == 204
    assert c.get("/admin/products", headers=h).json() == []


def test_staff_and_tables_admin_flow(c):
    _, h = register(c, "Chez Samir", "samir@test.tn")
    # serveurs : POST, GET, PUT, DELETE
    w = c.post("/admin/staff", json={"email": "Waiter1@Test.tn", "password": "Serveur1234"}, headers=h)
    assert w.status_code == 201 and w.json()["email"] == "waiter1@test.tn" and w.json()["tableCount"] == 0
    wid = w.json()["id"]
    assert c.post("/admin/staff", json={"email": "waiter1@test.tn", "password": "Serveur1234"}, headers=h).status_code == 409
    assert login(c, "waiter1@test.tn", "Serveur1234")
    # tables : POST (avec serveur), GET (avec lien du QR), PUT, DELETE
    t = c.post("/admin/tables", json={"number": "1", "waiter_id": wid}, headers=h).json()
    assert t["waiterEmail"] == "waiter1@test.tn" and f"table={t['token']}" in t["qrUrl"] and "cafe=chez-samir" in t["qrUrl"]
    assert c.get("/admin/staff", headers=h).json()[0]["tableCount"] == 1
    t2 = c.put(f"/admin/tables/{t['id']}", json={"number": "7", "waiter_id": None}, headers=h).json()
    assert t2["number"] == "7" and t2["waiterId"] is None and t2["token"] == t["token"]       # le jeton ne change jamais
    c.post("/admin/tables", json={"number": "8"}, headers=h)
    assert c.put(f"/admin/tables/{t['id']}", json={"number": "8"}, headers=h).status_code == 409
    # mot de passe changé / compte désactivé
    assert c.put(f"/admin/staff/{wid}", json={"email": "waiter1@test.tn", "password": "NouveauMdp1", "is_active": True}, headers=h).status_code == 200
    assert login(c, "waiter1@test.tn", "NouveauMdp1")
    assert c.put(f"/admin/staff/{wid}", json={"email": "waiter1@test.tn", "is_active": False}, headers=h).json()["isActive"] is False
    assert c.post("/auth/login", data={"username": "waiter1@test.tn", "password": "NouveauMdp1"}).status_code == 401
    # supprimer un serveur laisse ses tables sans serveur
    c.put(f"/admin/tables/{t['id']}", json={"number": "7", "waiter_id": wid}, headers=h)
    assert c.delete(f"/admin/staff/{wid}", headers=h).status_code == 204
    assert c.get("/admin/tables", headers=h).json()[0]["waiterId"] is None
    assert c.delete(f"/admin/tables/{t['id']}", headers=h).status_code == 204


def test_waiter_cannot_use_admin_routes(c):
    w = login(c, "serveur@bahri.local", "Serveur1234!")
    for method, path in (("get", "/admin/categories"), ("get", "/admin/products"), ("get", "/admin/staff"), ("get", "/admin/cafe")):
        assert getattr(c, method)(path, headers=w).status_code == 403
    assert c.post("/admin/staff", json={"email": "x@y.tn", "password": "Motdepasse1"}, headers=w).status_code == 403
    assert c.get("/admin/staff").status_code == 401
