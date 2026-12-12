"""DuoChat API: REST + WebSocket.  Run:  uvicorn main:app --host 0.0.0.0 --port 8000 --reload"""
import os
from datetime import datetime, timedelta, timezone

import jwt
from fastapi import Depends, FastAPI, Header, HTTPException, Query, WebSocket, WebSocketDisconnect
from fastapi.security import HTTPBearer
from pydantic import BaseModel, Field

import db

SECRET = os.environ.get("JWT_SECRET", "change-me-in-production")
DEV_MODE = os.environ.get("DEV_MODE", "1") == "1"   # DEV_MODE=0 in production: OTP is never returned to the client

app = FastAPI(title="DuoChat API")
security = HTTPBearer(auto_error=False)
db.init()


# ---------- auth helpers ----------
def make_token(uid: int) -> str:
    return jwt.encode({"sub": str(uid), "exp": datetime.now(timezone.utc) + timedelta(days=30)}, SECRET, algorithm="HS256")

def uid_from_token(token: str) -> int:
    return int(jwt.decode(token, SECRET, algorithms=["HS256"])["sub"])

def current_user(authorization=Depends(security)) -> dict:
    try:
        if not authorization:
            raise ValueError("Missing token")

        user = db.get_user(
            uid_from_token(authorization.credentials)
        )
    except Exception:
        user = None

    if not user:
        raise HTTPException(401, "Please log in again")

    return user

def send_sms(phone: str, code: str):
    """Plug a real SMS provider in here (Africa's Talking, Twilio, Beem...). For now it prints to the console."""
    print(f"[OTP] {phone}: {code}")


# ---------- realtime hub ----------
class Hub:
    def __init__(self): self.sockets: dict[int, set[WebSocket]] = {}
    def online(self, uid: int) -> bool: return bool(self.sockets.get(uid))
    async def connect(self, uid: int, ws: WebSocket):
        await ws.accept()
        self.sockets.setdefault(uid, set()).add(ws)
    def disconnect(self, uid: int, ws: WebSocket):
        s = self.sockets.get(uid)
        if s:
            s.discard(ws)
            if not s: del self.sockets[uid]
    async def push(self, uid: int, event: dict) -> bool:
        sent = False
        for ws in list(self.sockets.get(uid, ())):
            try:
                await ws.send_json(event); sent = True
            except Exception:
                self.disconnect(uid, ws)
        return sent

hub = Hub()

def with_online(u: dict) -> dict: return {**u, "online": hub.online(u["id"])}


# ---------- schemas ----------
class PhoneBody(BaseModel): phone: str
class VerifyBody(BaseModel): phone: str; code: str
class ProfileBody(BaseModel):
    name: str = Field(min_length=1, max_length=40)
    about: str = Field(default="", max_length=140)
class SendBody(BaseModel):
    to: int
    text: str = Field(min_length=1, max_length=4000)
class StatusBody(BaseModel): text: str = Field(min_length=1, max_length=500)
class CallBody(BaseModel):
    to: int
    kind: str = Field(default="audio", pattern="^(audio|video)$")


# ---------- auth ----------
@app.post("/auth/request-otp")
def request_otp(b: PhoneBody):
    try:
        phone = db.normalize_phone(b.phone)
        code = db.create_otp(phone)
    except ValueError as e:
        raise HTTPException(400, str(e))
    except PermissionError as e:
        raise HTTPException(429, str(e))
    send_sms(phone, code)
    return {"ok": True, "dev_code": code if DEV_MODE else None}

@app.post("/auth/verify")
def verify(b: VerifyBody):
    try:
        phone = db.normalize_phone(b.phone)
    except ValueError as e:
        raise HTTPException(400, str(e))
    if not db.verify_otp(phone, b.code):
        raise HTTPException(400, "Invalid or expired code")
    user = db.get_or_create_user(phone)
    return {"token": make_token(user["id"]), "user": with_online(user)}


# ---------- profile + people ----------
@app.get("/me")
def me(user=Depends(current_user)): return with_online(user)

@app.put("/me")
def update_me(b: ProfileBody, user=Depends(current_user)):
    name = b.name.strip()
    if not name: raise HTTPException(400, "Name can't be empty")
    return with_online(db.update_user(user["id"], name, b.about.strip()))

@app.get("/users")
def users(q: str | None = None, user=Depends(current_user)):
    return [with_online(u) for u in db.list_users(user["id"], q)]

@app.get("/users/{uid}")
def one_user(uid: int, user=Depends(current_user)):
    u = db.get_user(uid)
    if not u: raise HTTPException(404, "User not found")
    return with_online(u)


# ---------- chats ----------
@app.get("/chats")
def chats(user=Depends(current_user)):
    return [{**c, "user": with_online(c["user"])} for c in db.chat_list(user["id"])]

@app.get("/messages/{other_id}")
def messages(other_id: int, user=Depends(current_user)):
    db.mark_delivered(user["id"], other_id)
    return db.messages_between(user["id"], other_id)

@app.post("/messages")
async def send_message(b: SendBody, user=Depends(current_user)):
    text = b.text.strip()
    if not text: raise HTTPException(400, "Message is empty")
    if b.to == user["id"] or not db.get_user(b.to): raise HTTPException(404, "Recipient not found")
    msg = db.add_message(user["id"], b.to, text)
    if await hub.push(b.to, {"type": "message", "message": msg}):
        db.set_status(msg["id"], 1)
        msg["status"] = 1
    return msg

@app.post("/chats/{other_id}/read")
async def read_chat(other_id: int, user=Depends(current_user)):
    ids = db.mark_read(user["id"], other_id)
    if ids: await hub.push(other_id, {"type": "read", "by": user["id"], "ids": ids})
    return {"ok": True}


# ---------- status (Updates tab) ----------
@app.get("/status")
def statuses(user=Depends(current_user)): return db.list_statuses(user["id"])

@app.post("/status")
def add_status(b: StatusBody, user=Depends(current_user)):
    text = b.text.strip()
    if not text: raise HTTPException(400, "Status is empty")
    return db.add_status(user["id"], text)

@app.post("/status/{sid}/view")
def view_status(sid: int, user=Depends(current_user)):
    db.view_status(user["id"], sid)
    return {"ok": True}


# ---------- calls (history only; no audio/video yet) ----------
@app.get("/calls")
def calls(user=Depends(current_user)): return db.list_calls(user["id"])

@app.post("/calls")
def add_call(b: CallBody, user=Depends(current_user)):
    if b.to == user["id"] or not db.get_user(b.to): raise HTTPException(404, "User not found")
    return db.add_call(user["id"], b.to, b.kind)


# ---------- websocket ----------
@app.websocket("/ws")
async def ws_endpoint(websocket: WebSocket, token: str = Query("")):
    try:
        uid = uid_from_token(token)
        if not db.get_user(uid): raise ValueError
    except Exception:
        await websocket.close(code=4401)
        return
    await hub.connect(uid, websocket)
    try:
        while True:
            await websocket.receive_text()   # keep-alive; the client only listens
    except WebSocketDisconnect:
        pass
    finally:
        hub.disconnect(uid, websocket)
