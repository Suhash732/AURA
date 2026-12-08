from sqlalchemy import create_engine
from sqlalchemy.orm import declarative_base, sessionmaker
import os

# SQLite database file path safely inside the backend directory, out of generated code
DATABASE_URL = "sqlite:///./aura_dev.db"

engine = create_engine(
    DATABASE_URL, connect_args={"check_same_thread": False}
)
SessionLocal = sessionmaker(autocommit=False, autoflush=False, bind=engine)

Base = declarative_base()

def get_db():
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()

from app.models.automation import AutomationModel
from app.models.notification import NotificationModel
from app.models.notification import NotificationModel
from app.models.notification import NotificationModel
