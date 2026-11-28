from datetime import datetime, timezone
from sqlalchemy import JSON, Boolean, DateTime, Float, ForeignKey, Integer, String, UniqueConstraint
from sqlalchemy.orm import Mapped, mapped_column, relationship
from .database import Base

# Cycle de vie d'une commande (RG11) : new -> accepted -> preparing -> ready -> done, ou new -> cancelled.
ORDER_STATUSES = ["new", "accepted", "preparing", "ready", "done", "cancelled"]
ACTIVE_STATUSES = ["new", "accepted", "preparing", "ready"]
NEXT_STATUS = {"new": ["accepted", "cancelled"], "accepted": ["preparing"], "preparing": ["ready"], "ready": ["done"]}


class Cafe(Base):
    __tablename__ = "cafes"
    id: Mapped[int] = mapped_column(primary_key=True)
    slug: Mapped[str] = mapped_column(String(80), unique=True, index=True)
    name: Mapped[dict] = mapped_column(JSON)          # {fr,en,ar}
    description: Mapped[dict | None] = mapped_column(JSON, nullable=True)
    logo: Mapped[str | None] = mapped_column(String(500), nullable=True)
    opening_hours: Mapped[str | None] = mapped_column(String(80), nullable=True)
    is_active: Mapped[bool] = mapped_column(Boolean, default=True)
    categories = relationship("Category", back_populates="cafe", cascade="all, delete-orphan", order_by="Category.position")
    tables = relationship("Table", cascade="all, delete-orphan")


class User(Base):
    __tablename__ = "users"
    id: Mapped[int] = mapped_column(primary_key=True)
    email: Mapped[str] = mapped_column(String(200), unique=True, index=True)
    password_hash: Mapped[str] = mapped_column(String(200))
    role: Mapped[str] = mapped_column(String(20))      # super_admin | cafe_admin | waiter
    cafe_id: Mapped[int | None] = mapped_column(ForeignKey("cafes.id"), nullable=True)
    is_active: Mapped[bool] = mapped_column(Boolean, default=True)


class Category(Base):
    __tablename__ = "categories"
    id: Mapped[int] = mapped_column(primary_key=True)
    cafe_id: Mapped[int] = mapped_column(ForeignKey("cafes.id"), index=True)
    name: Mapped[dict] = mapped_column(JSON)
    subtitle: Mapped[dict | None] = mapped_column(JSON, nullable=True)
    position: Mapped[int] = mapped_column(Integer, default=0)
    cafe = relationship("Cafe", back_populates="categories")
    products = relationship("Product", back_populates="category", cascade="all, delete-orphan", order_by="Product.id")


class Product(Base):
    __tablename__ = "products"
    id: Mapped[int] = mapped_column(primary_key=True)
    cafe_id: Mapped[int] = mapped_column(ForeignKey("cafes.id"), index=True)
    category_id: Mapped[int] = mapped_column(ForeignKey("categories.id"), index=True)
    name: Mapped[dict] = mapped_column(JSON)
    description: Mapped[dict | None] = mapped_column(JSON, nullable=True)
    price: Mapped[float] = mapped_column(Float)
    image: Mapped[str | None] = mapped_column(String(500), nullable=True)
    available: Mapped[bool] = mapped_column(Boolean, default=True)
    category = relationship("Category", back_populates="products")


class Table(Base):
    __tablename__ = "tables"
    __table_args__ = (UniqueConstraint("cafe_id", "number", name="uq_table_number_per_cafe"),)
    id: Mapped[int] = mapped_column(primary_key=True)
    cafe_id: Mapped[int] = mapped_column(ForeignKey("cafes.id"), index=True)
    number: Mapped[str] = mapped_column(String(20))
    # Jeton secret imprimé dans le QR code de la table (impossible à deviner, contrairement au numéro).
    qr_token: Mapped[str] = mapped_column(String(64), unique=True, index=True)
    # Serveur responsable de cette table (RG10) : c'est lui qui reçoit ses commandes.
    waiter_id: Mapped[int | None] = mapped_column(ForeignKey("users.id", ondelete="SET NULL"), nullable=True, index=True)


class Order(Base):
    __tablename__ = "orders"
    id: Mapped[int] = mapped_column(primary_key=True)
    cafe_id: Mapped[int] = mapped_column(ForeignKey("cafes.id"), index=True)
    table_id: Mapped[int | None] = mapped_column(ForeignKey("tables.id", ondelete="SET NULL"), nullable=True, index=True)
    table_number: Mapped[str | None] = mapped_column(String(20), nullable=True)   # copie : reste lisible si la table est supprimée
    status: Mapped[str] = mapped_column(String(20), default="new")
    note: Mapped[str | None] = mapped_column(String(500), nullable=True)
    total: Mapped[float] = mapped_column(Float, default=0)
    created_at: Mapped[datetime] = mapped_column(DateTime, default=lambda: datetime.now(timezone.utc).replace(tzinfo=None))   # UTC, stocké sans fuseau
    items = relationship("OrderItem", cascade="all, delete-orphan")


class OrderItem(Base):
    __tablename__ = "order_items"
    id: Mapped[int] = mapped_column(primary_key=True)
    order_id: Mapped[int] = mapped_column(ForeignKey("orders.id", ondelete="CASCADE"), index=True)
    product_id: Mapped[int | None] = mapped_column(ForeignKey("products.id", ondelete="SET NULL"), nullable=True)
    name: Mapped[dict] = mapped_column(JSON)           # copie du nom au moment de la commande
    unit_price: Mapped[float] = mapped_column(Float)
    quantity: Mapped[int] = mapped_column(Integer)
