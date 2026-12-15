"""Read-only gateway for explicitly approved Rewio venues."""
import os, json, math, logging, threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlencode, urlsplit, parse_qs
from urllib.request import Request, build_opener, HTTPRedirectHandler

BASE = "https://api.rewio.ru/v3"
NAMES = {"yandex_maps":"Яндекс Карты","google":"Google Maps","2gis":"2ГИС",
         "zoon":"Zoon","flamp":"Flamp","yell":"Yell","tbank":"Т-Банк",
         "otzovik":"Отзовик","irecommend":"IRecommend","booking":"Booking.com",
         "tripadvisor":"Tripadvisor","prodoctorov":"ПроДокторов",
         "napopravku":"НаПоправку","ostrovok":"Островок","avito":"Авито"}
SLOTS = threading.BoundedSemaphore(2)

class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

def upstream(path, params, key):
    if path not in ("/sources", "/reviews"):
        raise ValueError("Invalid path")
    req = Request(BASE+path+"?"+urlencode(params),headers={"X-API-Key":key,
                  "Accept":"application/json","User-Agent":"FrontierPass/0.4"})
    with build_opener(NoRedirect()).open(req, timeout=15) as resp:
        body = resp.read(8_000_001)
        if len(body)>8_000_000: raise ValueError("Response too large")
        return json.loads(body)

def normalize(row, names):
    text = row.get("text")
    if not isinstance(text,str) or not text.strip() or row.get("is_deleted"):
        return None
    slug = str(row.get("provider") or row.get("source_slug") or "")
    try:
        rating = float(row.get("rating",0))
        if not math.isfinite(rating) or not 1<=rating<=5: rating=0
    except (TypeError,ValueError): rating=0
    url = str(row.get("review_url") or "")
    if urlsplit(url).scheme!="https": url=""
    return {"source":names.get(slug,NAMES.get(slug,slug or "Не указан")),
            "text":text.strip()[:4000],"rating":rating,"url":url,
            "author":str(row.get("author") or "")[:200],
            "date":str(row.get("review_date") or "")}

def reviews(obj,key,get=upstream):
    names=dict(NAMES)
    try:
        for src in get("/sources",{},key).get("data",[]):
            if src.get("slug") and src.get("name"):
                names[src["slug"]]=src["name"]
    except Exception:
        logging.warning("Source labels unavailable")
    result=[]
    for offset in range(0,200,100):
        page=get("/reviews",{"object_id":obj,"limit":100,"offset":offset,"has_text":"true"},key)
        for row in page.get("data",[]):
            item=normalize(row,names)
            if item: result.append(item)
        if not page.get("has_next"): break
    return result[:200]

def load_catalog(path):
    with open(path,encoding="utf-8") as file: entries=json.load(file)
    if not isinstance(entries,list): raise ValueError("Catalog must be array")
    result=[]
    ids=set()
    for entry in entries:
        obj=int(entry["object_id"])
        if obj<=0 or obj in ids or not str(entry["name"]).strip():
            raise ValueError("Invalid catalog entry")
        ids.add(obj)
        result.append({"object_id":obj,"name":str(entry["name"]),
            "address":str(entry.get("address","")),"category":str(entry.get("category","Заведение"))})
    return result

def search(catalog,query,key,fetch=reviews):
    words=query.casefold().split()
    output=[]
    if not words: return {"places":output}
    for p in catalog:
        hay=" ".join(p[k] for k in ("name","address","category")).casefold()
        if not all(word in hay for word in words): continue
        obj=p["object_id"]
        with SLOTS: items=fetch(obj,key)
        output.append({"id":"rewio-"+str(obj),"name":p["name"],
            "address":p["address"],"category":p["category"],"reviews":items})
        # Keep payload within Android's existing response cap.
        if len(output)>=1: break
    return {"places":output}

class Handler(BaseHTTPRequestHandler):
    def reply(self,status,data):
        body=json.dumps(data,ensure_ascii=False).encode("utf-8")
        if len(body)>1_900_000:
            body=json.dumps({"error":"response_too_large"}).encode()
            status=502
        self.send_response(status)
        self.send_header("Content-Type","application/json; charset=utf-8")
        self.send_header("Content-Length",str(len(body)))
        self.send_header("Cache-Control","no-store")
        self.end_headers()
        self.wfile.write(body)
    def log_message(self,fmt,*args):
        logging.info("request from %s",self.client_address[0])
    def do_GET(self):
        parts=urlsplit(self.path)
        if parts.path=="/health": return self.reply(200,{"status":"ok"})
        if parts.path!="/v1/places": return self.reply(404,{"error":"not_found"})
        query=parse_qs(parts.query).get("q",[""])[0].strip()
        if not 2<=len(query)<=200: return self.reply(400,{"error":"invalid_query"})
        try:
            return self.reply(200,search(self.server.catalog,query,self.server.key))
        except Exception as exc:
            logging.warning("Upstream failed: %s",type(exc).__name__)
            return self.reply(502,{"error":"review_provider_unavailable"})

def main():
    key=os.environ.get("REWIO_API_KEY","").strip()
    if not key: raise SystemExit("Set REWIO_API_KEY")
    catalog=load_catalog(os.environ.get("CATALOG_PATH","catalog.json"))
    server=ThreadingHTTPServer((os.environ.get("HOST","127.0.0.1"),int(os.environ.get("PORT","8080"))),Handler)
    server.key,server.catalog=key,catalog
    logging.basicConfig(level=logging.INFO)
    server.serve_forever()

if __name__=="__main__": main()
