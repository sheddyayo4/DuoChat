"""DuoChat data layer. PostgreSQL when DATABASE_URL is set (production), SQLite otherwise (local dev)."""
import hashlib, hmac, os, random, re, sqlite3, time
from contextlib import contextmanager
from datetime import datetime, timedelta, timezone

DATABASE_URL = os.environ.get("DATABASE_URL", "").strip()
PG = bool(DATABASE_URL)
DB_PATH = os.environ.get("DB_PATH", "duochat.db")
FMT = "%Y-%m-%dT%H:%M:%SZ"

if PG:
    import psycopg
    from psycopg.rows import dict_row

_PK = "SERIAL PRIMARY KEY" if PG else "INTEGER PRIMARY KEY AUTOINCREMENT"
_REAL = "DOUBLE PRECISION" if PG else "REAL"

_SCHEMA = [
    f"""CREATE TABLE IF NOT EXISTS users(
      id {_PK}, phone TEXT NOT NULL UNIQUE, name TEXT NOT NULL,
      about TEXT NOT NULL DEFAULT 'Hey there! I am using DuoChat', created_at TEXT NOT NULL)""",
    f"""CREATE TABLE IF NOT EXISTS otps(
      phone TEXT PRIMARY KEY, code_hash TEXT NOT NULL,
      expires {_REAL} NOT NULL, attempts INTEGER NOT NULL DEFAULT 0, ts {_REAL} NOT NULL)""",
    f"""CREATE TABLE IF NOT EXISTS messages(
      id {_PK},
      sender_id INTEGER NOT NULL REFERENCES users(id),
      receiver_id INTEGER NOT NULL REFERENCES users(id),
      text TEXT NOT NULL, created_at TEXT NOT NULL,
      status INTEGER NOT NULL DEFAULT 0)""",   # 0 sent, 1 delivered, 2 read
    "CREATE INDEX IF NOT EXISTS idx_msg_pair ON messages(sender_id, receiver_id, id)",
    "CREATE INDEX IF NOT EXISTS idx_msg_recv ON messages(receiver_id, status)",
    f"""CREATE TABLE IF NOT EXISTS statuses(
      id {_PK}, user_id INTEGER NOT NULL REFERENCES users(id),
      text TEXT NOT NULL, created_at TEXT NOT NULL)""",
    """CREATE TABLE IF NOT EXISTS status_views(
      status_id INTEGER NOT NULL REFERENCES statuses(id),
      viewer_id INTEGER NOT NULL REFERENCES users(id),
      PRIMARY KEY(status_id, viewer_id))""",
    f"""CREATE TABLE IF NOT EXISTS calls(
      id {_PK},
      caller_id INTEGER NOT NULL REFERENCES users(id),
      callee_id INTEGER NOT NULL REFERENCES users(id),
      kind TEXT NOT NULL, created_at TEXT NOT NULL)""",
]


def now_iso(): return datetime.now(timezone.utc).strftime(FMT)


class _Conn:
    """Tiny wrapper so the same SQL ('?' placeholders) runs on SQLite and PostgreSQL."""
    def __init__(self, raw): self.raw = raw

    def execute(self, sql, params=()):
        if PG:
            cur = self.raw.cursor()
            cur.execute(sql.replace("?", "%s"), params)
            return cur
        return self.raw.execute(sql, params)

    def insert(self, sql, params=()):
        """INSERT and return the new row id."""
        if PG:
            cur = self.raw.cursor()
            cur.execute(sql.replace("?", "%s") + " RETURNING id", params)
            return cur.fetchone()["id"]
        return self.raw.execute(sql, params).lastrowid


@contextmanager
def conn():
    if PG:
        raw = psycopg.connect(DATABASE_URL, row_factory=dict_row)
    else:
        raw = sqlite3.connect(DB_PATH, timeout=10)
        raw.row_factory = sqlite3.Row
        raw.execute("PRAGMA foreign_keys=ON")
    try:
        yield _Conn(raw)
        raw.commit()
    except Exception:
        raw.rollback()
        raise
    finally:
        raw.close()


def init():
    with conn() as c:
        if not PG: c.raw.execute("PRAGMA journal_mode=WAL")
        for stmt in _SCHEMA: c.execute(stmt)

# ---------- phone + OTP ----------
def normalize_phone(raw):
    d = re.sub(r"\D", "", raw or "")
    if len(d) == 10 and d.startswith("0"): d = "255" + d[1:]
    elif len(d) == 9: d = "255" + d
    if not (len(d) == 12 and d.startswith("255")):
        raise ValueError("Enter a valid Tanzanian phone number")
    return "+" + d

def _h(phone, code): return hashlib.sha256(f"{phone}:{code}".encode()).hexdigest()

def create_otp(phone):
    with conn() as c:
        row = c.execute("SELECT ts FROM otps WHERE phone=?", (phone,)).fetchone()
        if row and time.time() - row["ts"] < 30:
            raise PermissionError("Wait 30 seconds before requesting another code")
        code = f"{random.SystemRandom().randrange(10**6):06d}"
        c.execute("INSERT INTO otps(phone,code_hash,expires,attempts,ts) VALUES(?,?,?,0,?) "
                  "ON CONFLICT(phone) DO UPDATE SET code_hash=EXCLUDED.code_hash, expires=EXCLUDED.expires, attempts=0, ts=EXCLUDED.ts",
                  (phone, _h(phone, code), time.time() + 300, time.time()))
    return code

def verify_otp(phone, code):
    with conn() as c:
        row = c.execute("SELECT * FROM otps WHERE phone=?", (phone,)).fetchone()
        if not row or row["expires"] < time.time() or row["attempts"] >= 5:
            return False
        if not hmac.compare_digest(row["code_hash"], _h(phone, code.strip())):
            c.execute("UPDATE otps SET attempts=attempts+1 WHERE phone=?", (phone,))
            return False
        c.execute("DELETE FROM otps WHERE phone=?", (phone,))
        return True

# ---------- users ----------
def _user(r): return {"id": r["id"], "phone": r["phone"], "name": r["name"], "about": r["about"]}

def get_user(uid):
    with conn() as c:
        r = c.execute("SELECT * FROM users WHERE id=?", (uid,)).fetchone()
        return _user(r) if r else None

def get_or_create_user(phone):
    with conn() as c:
        r = c.execute("SELECT * FROM users WHERE phone=?", (phone,)).fetchone()
        if not r:
            new_id = c.insert("INSERT INTO users(phone,name,created_at) VALUES(?,?,?)", (phone, phone, now_iso()))
            r = c.execute("SELECT * FROM users WHERE id=?", (new_id,)).fetchone()
        return _user(r)

def update_user(uid, name, about):
    with conn() as c:
        c.execute("UPDATE users SET name=?, about=? WHERE id=?", (name, about, uid))
    return get_user(uid)

def list_users(exclude_id, q=None):
    like = f"%{(q or '').strip()}%"
    with conn() as c:
        rows = c.execute("SELECT * FROM users WHERE id!=? AND (LOWER(name) LIKE LOWER(?) OR phone LIKE ?) ORDER BY LOWER(name) LIMIT 100",
                         (exclude_id, like, like)).fetchall()
    return [_user(r) for r in rows]

# ---------- messages ----------
def _msg(r):
    return {k: r[k] for k in ("id", "sender_id", "receiver_id", "text", "created_at", "status")}

def add_message(sender, receiver, text):
    with conn() as c:
        new_id = c.insert("INSERT INTO messages(sender_id,receiver_id,text,created_at) VALUES(?,?,?,?)",
                          (sender, receiver, text, now_iso()))
        return _msg(c.execute("SELECT * FROM messages WHERE id=?", (new_id,)).fetchone())

def set_status(msg_id, status):
    with conn() as c:
        c.execute("UPDATE messages SET status=? WHERE id=? AND status<?", (status, msg_id, status))

def messages_between(a, b, limit=300):
    with conn() as c:
        rows = c.execute("""SELECT * FROM (SELECT * FROM messages
            WHERE (sender_id=? AND receiver_id=?) OR (sender_id=? AND receiver_id=?)
            ORDER BY id DESC LIMIT ?) AS recent ORDER BY id""", (a, b, b, a, limit)).fetchall()
    return [_msg(r) for r in rows]

def mark_delivered(me, other):
    with conn() as c:
        c.execute("UPDATE messages SET status=1 WHERE receiver_id=? AND sender_id=? AND status=0", (me, other))

def mark_read(me, other):
    with conn() as c:
        ids = [r["id"] for r in c.execute(
            "SELECT id FROM messages WHERE receiver_id=? AND sender_id=? AND status<2", (me, other))]
        if ids:
            c.execute(f"UPDATE messages SET status=2 WHERE id IN ({','.join('?' * len(ids))})", ids)
    return ids

def chat_list(me):
    out = []
    with conn() as c:
        others = [r["oid"] for r in c.execute(
            "SELECT DISTINCT CASE WHEN sender_id=? THEN receiver_id ELSE sender_id END AS oid "
            "FROM messages WHERE sender_id=? OR receiver_id=?", (me, me, me))]
        for oid in others:
            last = c.execute("""SELECT * FROM messages WHERE (sender_id=? AND receiver_id=?) OR (sender_id=? AND receiver_id=?)
                                ORDER BY id DESC LIMIT 1""", (me, oid, oid, me)).fetchone()
            unread = c.execute("SELECT COUNT(*) n FROM messages WHERE receiver_id=? AND sender_id=? AND status<2",
                               (me, oid)).fetchone()["n"]
            u = c.execute("SELECT * FROM users WHERE id=?", (oid,)).fetchone()
            out.append({"user": _user(u), "last": _msg(last), "unread": unread})
    return sorted(out, key=lambda x: x["last"]["id"], reverse=True)

# ---------- statuses (24h text updates) ----------
def _status(c, r, viewer):
    viewed = r["user_id"] == viewer or c.execute(
        "SELECT 1 FROM status_views WHERE status_id=? AND viewer_id=?", (r["id"], viewer)).fetchone() is not None
    u = c.execute("SELECT * FROM users WHERE id=?", (r["user_id"],)).fetchone()
    return {"id": r["id"], "user": _user(u), "text": r["text"], "created_at": r["created_at"], "viewed": viewed}

def add_status(uid, text):
    with conn() as c:
        new_id = c.insert("INSERT INTO statuses(user_id,text,created_at) VALUES(?,?,?)", (uid, text, now_iso()))
        return _status(c, c.execute("SELECT * FROM statuses WHERE id=?", (new_id,)).fetchone(), uid)

def list_statuses(viewer):
    cutoff = (datetime.now(timezone.utc) - timedelta(hours=24)).strftime(FMT)
    with conn() as c:
        rows = c.execute("SELECT * FROM statuses WHERE created_at>? ORDER BY id DESC", (cutoff,)).fetchall()
        return [_status(c, r, viewer) for r in rows]

def view_status(viewer, status_id):
    with conn() as c:
        c.execute("INSERT INTO status_views(status_id,viewer_id) VALUES(?,?) ON CONFLICT DO NOTHING", (status_id, viewer))

# ---------- call log (no audio/video yet) ----------
def _call(c, r, me):
    oid = r["callee_id"] if r["caller_id"] == me else r["caller_id"]
    u = c.execute("SELECT * FROM users WHERE id=?", (oid,)).fetchone()
    return {"id": r["id"], "other": _user(u), "kind": r["kind"],
            "direction": "outgoing" if r["caller_id"] == me else "missed", "created_at": r["created_at"]}

def add_call(caller, callee, kind):
    with conn() as c:
        new_id = c.insert("INSERT INTO calls(caller_id,callee_id,kind,created_at) VALUES(?,?,?,?)",
                          (caller, callee, kind, now_iso()))
        return _call(c, c.execute("SELECT * FROM calls WHERE id=?", (new_id,)).fetchone(), caller)

def list_calls(me):
    with conn() as c:
        rows = c.execute("SELECT * FROM calls WHERE caller_id=? OR callee_id=? ORDER BY id DESC LIMIT 100", (me, me)).fetchall()
        return [_call(c, r, me) for r in rows]
