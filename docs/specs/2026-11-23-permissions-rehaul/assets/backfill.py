import time, urllib.request, urllib.parse, base64, hashlib, sys
B = "http://localhost:3031/dsp-repo/"
AUTH = "Basic " + base64.b64encode(b"admin:test").decode()
KB = "http://www.knora.org/ontology/knora-base#"; KA = "http://www.knora.org/ontology/knora-admin#"
def call(kind, q, accept="text/tab-separated-values"):
    req = urllib.request.Request(B + kind, data=urllib.parse.urlencode({kind: q}).encode(),
        headers={"Authorization": AUTH, "Accept": accept})
    return urllib.request.urlopen(req, timeout=3600).read().decode()
t = time.time(); call("update", f"DELETE WHERE {{ GRAPH ?g {{ ?o <{KB}hasPermissionSet> ?ps }} }}"); print(f"removed links {time.time()-t:.1f}s")
rows = call("query", f"SELECT DISTINCT ?l WHERE {{ GRAPH ?g {{ ?o <{KB}hasPermissions> ?l }} FILTER(?g != <http://www.knora.org/data/permissions>) }}").strip().split("\n")[1:]
print(len(rows), "distinct literals")
total = time.time()
for lit in rows:
    raw = lit.strip()[1:-1]
    grants = sorted({(p.split(" ",1)[0], (KA+g[12:]) if g.startswith("knora-admin:") else g) for p in raw.split("|") for g in p.split(" ",1)[1].split(",")})
    iri = "http://rdfh.ch/permissionsets/v1/" + hashlib.sha256("\n".join(f"{l} {p}" for l,p in grants).encode()).hexdigest()[:32]
    t = time.time()
    call("update", f"INSERT {{ GRAPH ?g {{ ?o <{KB}hasPermissionSet> <{iri}> }} }} WHERE {{ GRAPH ?g {{ ?o <{KB}hasPermissions> {lit.strip()} }} FILTER(?g != <http://www.knora.org/data/permissions>) FILTER NOT EXISTS {{ ?o <{KB}hasPermissionSet> ?x }} }}")
    print(f"  {time.time()-t:6.1f}s  {raw[:70]}")
print(f"backfill total {time.time()-total:.1f}s")
print(call("query", f"SELECT (COUNT(*) AS ?n) WHERE {{ ?o <{KB}hasPermissionSet> ?ps }}"))
