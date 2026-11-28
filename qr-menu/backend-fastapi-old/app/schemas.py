from pydantic import BaseModel, Field, field_validator

L10n = dict[str, str]


def _clean(v: dict | None) -> dict | None:
    if v is None:
        return None
    v = {k: s.strip() for k, s in v.items() if k in ("fr", "en", "ar") and isinstance(s, str) and s.strip()}
    return v or None


class CategoryIn(BaseModel):
    name: L10n
    subtitle: L10n | None = None
    position: int | None = None

    @field_validator("name")
    @classmethod
    def name_required(cls, v):
        v = _clean(v)
        if not v:
            raise ValueError("Le nom est obligatoire (au moins une langue)")
        return v

    @field_validator("subtitle")
    @classmethod
    def sub(cls, v):
        return _clean(v)


class ProductIn(BaseModel):
    category_id: int
    name: L10n
    description: L10n | None = None      # facultative
    price: float = Field(ge=0)
    image: str | None = None
    available: bool = True

    @field_validator("name")
    @classmethod
    def name_required(cls, v):
        v = _clean(v)
        if not v:
            raise ValueError("Le nom est obligatoire (au moins une langue)")
        return v

    @field_validator("description")
    @classmethod
    def desc(cls, v):
        return _clean(v)


class ProductPatch(BaseModel):
    category_id: int | None = None
    name: L10n | None = None
    description: L10n | None = None
    price: float | None = Field(default=None, ge=0)
    image: str | None = None
    available: bool | None = None


class CafeIn(BaseModel):
    slug: str = Field(pattern=r"^[a-z0-9-]{2,80}$")
    name: L10n
    description: L10n | None = None
    logo: str | None = None
    opening_hours: str | None = None
    is_active: bool = True


class CafePatch(BaseModel):
    name: L10n | None = None
    description: L10n | None = None
    logo: str | None = None
    opening_hours: str | None = None
    is_active: bool | None = None


class UserIn(BaseModel):
    email: str = Field(pattern=r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
    password: str = Field(min_length=8)
    role: str = Field(pattern=r"^(cafe_admin|waiter)$")


class OrderItemIn(BaseModel):
    product_id: int
    quantity: int = Field(ge=1, le=50)


class OrderIn(BaseModel):
    table_token: str = Field(min_length=8, max_length=64)   # lu dans le QR code de la table
    note: str | None = Field(default=None, max_length=500)
    items: list[OrderItemIn] = Field(min_length=1, max_length=60)


class StatusIn(BaseModel):
    status: str


class TableIn(BaseModel):
    number: str = Field(min_length=1, max_length=20)
    waiter_id: int | None = None


class TablePatch(BaseModel):
    number: str | None = Field(default=None, min_length=1, max_length=20)
    waiter_id: int | None = None


class RegisterIn(BaseModel):
    """Inscription d'un gérant : crée son café et son compte en une seule fois."""
    cafe_name: str = Field(min_length=2, max_length=80)
    email: str = Field(pattern=r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
    password: str = Field(min_length=8, max_length=100)


class StaffIn(BaseModel):
    email: str = Field(pattern=r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
    password: str = Field(min_length=8, max_length=100)


class StaffPut(BaseModel):
    email: str = Field(pattern=r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
    password: str | None = Field(default=None, min_length=8, max_length=100)   # vide = inchangé
    is_active: bool = True
