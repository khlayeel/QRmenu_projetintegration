import os

DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./qrmenu.db")
SECRET_KEY = os.getenv("SECRET_KEY", "dev-secret-change-me")
CORS_ORIGINS = [o.strip() for o in os.getenv("CORS_ORIGINS", "http://localhost:5173").split(",") if o.strip()]
# Pendant le développement, la page client s'ouvre aussi depuis un téléphone (http://192.168.x.x:5173) :
# on accepte donc les adresses du réseau local. En production, mettre CORS_ORIGIN_REGEX= (vide) dans .env.
CORS_ORIGIN_REGEX = os.getenv(
    "CORS_ORIGIN_REGEX",
    r"^https?://(localhost|127\.0\.0\.1|192\.168\.\d+\.\d+|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[01])\.\d+\.\d+)(:\d+)?$",
) or None
TOKEN_HOURS = int(os.getenv("TOKEN_HOURS", "12"))
UPLOAD_DIR = os.getenv("UPLOAD_DIR", "uploads")
SUPER_ADMIN_EMAIL = os.getenv("SUPER_ADMIN_EMAIL", "admin@qrmenu.local")
SUPER_ADMIN_PASSWORD = os.getenv("SUPER_ADMIN_PASSWORD", "ChangeMe123!")
# Nombre maximal de commandes « en cours » par table (évite qu'un QR code soit utilisé pour inonder la salle).
MAX_ACTIVE_ORDERS_PER_TABLE = int(os.getenv("MAX_ACTIVE_ORDERS_PER_TABLE", "5"))
# Adresse publique de la page client : elle est écrite dans les QR codes (http://<adresse>/?cafe=...&table=...).
# Pour un téléphone, mettre l'adresse de l'ordinateur sur le Wi-Fi, ex. CLIENT_URL=http://192.168.1.20:5173
CLIENT_URL = os.getenv("CLIENT_URL", "http://localhost:5173").rstrip("/")
