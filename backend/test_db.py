import os, tempfile
os.environ["DB_PATH"] = os.path.join(tempfile.mkdtemp(), "t.db")
import db
db.init()
assert db.normalize_phone("0712 345 678") == "+255712345678"
assert db.normalize_phone("+255 713 000 111") == "+255713000111"
for bad in ["123", "+1 555 123 4567"]:
    try: db.normalize_phone(bad); raise SystemExit("should fail")
    except ValueError: pass
a_ph, b_ph = db.normalize_phone("0712345678"), db.normalize_phone("0713000111")
code = db.create_otp(a_ph)
try: db.create_otp(a_ph); raise SystemExit("rate limit missing")
except PermissionError: pass
assert not db.verify_otp(a_ph, "000000" if code != "000000" else "111111")
assert db.verify_otp(a_ph, code) and not db.verify_otp(a_ph, code)   # single use
a, b = db.get_or_create_user(a_ph), db.get_or_create_user(b_ph)
assert db.get_or_create_user(a_ph)["id"] == a["id"]
m1 = db.add_message(a["id"], b["id"], "Hi"); m2 = db.add_message(b["id"], a["id"], "Hello"); db.add_message(a["id"], b["id"], "How are you?")
cl = db.chat_list(b["id"])
assert len(cl) == 1 and cl[0]["unread"] == 2 and cl[0]["last"]["text"] == "How are you?" and cl[0]["user"]["id"] == a["id"]
assert [m["text"] for m in db.messages_between(a["id"], b["id"])] == ["Hi", "Hello", "How are you?"]
db.mark_delivered(b["id"], a["id"])
ids = db.mark_read(b["id"], a["id"]); assert len(ids) == 2 and db.chat_list(b["id"])[0]["unread"] == 0
assert db.mark_read(b["id"], a["id"]) == []
assert db.messages_between(a["id"], b["id"])[0]["status"] == 2
s = db.add_status(a["id"], "Studying"); assert db.list_statuses(b["id"])[0]["viewed"] is False
db.view_status(b["id"], s["id"]); assert db.list_statuses(b["id"])[0]["viewed"] is True
c = db.add_call(a["id"], b["id"], "audio")
assert c["direction"] == "outgoing" and db.list_calls(b["id"])[0]["direction"] == "missed"
assert [u["id"] for u in db.list_users(a["id"], "0713")] == [b["id"]] or [u["id"] for u in db.list_users(a["id"], "713")] == [b["id"]]
db.update_user(a["id"], "Top", "Busy"); assert db.get_user(a["id"])["name"] == "Top"
print("db tests passed")
