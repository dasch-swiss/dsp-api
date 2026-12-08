import time, urllib.request, urllib.parse, base64, statistics, sys
EP = "http://localhost:3031/dsp-repo/query"
AUTH = "Basic " + base64.b64encode(b"admin:test").decode()
PFX = """PREFIX kb: <http://www.knora.org/ontology/knora-base#>
PREFIX ka: <http://www.knora.org/ontology/knora-admin#>
PREFIX mssl: <http://www.knora.org/ontology/086A/mssl#>
PREFIX lhtt: <http://www.knora.org/ontology/0820/lhtt#>
"""
LHTT = "<http://rdfh.ch/projects/uiZ68iQnTKO2iXJwnKMdvg>"
USERS = {
  "anon":   ("(UNDEF ka:UnknownUser)", "<http://rdfh.ch/users/nobody>"),
  "member": ("(UNDEF ka:UnknownUser) (UNDEF ka:KnownUser) "
             f"({LHTT} ka:ProjectMember) ({LHTT} <http://rdfh.ch/groups/0820/OAujQaj6QmqnDLaNSDPCFQ>)",
             "<http://rdfh.ch/users/someone>"),
  "other":  ("(UNDEF ka:UnknownUser) (UNDEF ka:KnownUser) (<http://rdfh.ch/projects/other> ka:ProjectMember) "
             "(<http://rdfh.ch/projects/other> <http://rdfh.ch/groups/0820/OAujQaj6QmqnDLaNSDPCFQ>)",
             "<http://rdfh.ch/users/someone>"),
}
LVL = "kb:grantsViewRestricted kb:grantsView kb:grantsModify kb:grantsDelete kb:grantsChangeRights"
def perm(o, user, form):
    rows, uiri = USERS[user]
    body = f"""{{ {o} kb:hasPermissionSet ?ps{o[1:]} .
      {{ ?ps{o[1:]} ?l{o[1:]} ?p{o[1:]} . VALUES ?l{o[1:]} {{ {LVL} }}
        VALUES (?proj ?p{o[1:]}) {{ {rows} }} }}
      UNION {{ ?ps{o[1:]} ?l{o[1:]} ka:Creator . VALUES ?l{o[1:]} {{ {LVL} }} {o} kb:attachedToUser {uiri} }} }}"""
    return body if form == "join" else f"FILTER EXISTS {body}"
CASES = {
  "count Verse (139k)": ("SELECT (COUNT(DISTINCT ?r) AS ?n)", "?r a mssl:Verse ; kb:isDeleted false ; kb:attachedToProject ?proj .", ["?r"], ""),
  "count Verse by text": ("SELECT (COUNT(DISTINCT ?r) AS ?n)", "?r a mssl:Verse ; kb:isDeleted false ; kb:attachedToProject ?proj ; mssl:hasVerseText ?v . ?v kb:valueHasString ?s ; kb:isDeleted false . FILTER(CONTAINS(?s, \"Dios\"))", ["?r", "?v"], ""),
  "page Verse by text": ("SELECT DISTINCT ?r", "?r a mssl:Verse ; kb:isDeleted false ; kb:attachedToProject ?proj ; mssl:hasVerseText ?v . ?v kb:valueHasString ?s ; kb:isDeleted false . FILTER(CONTAINS(?s, \"Dios\"))", ["?r", "?v"], "ORDER BY ?r LIMIT 25 OFFSET 1000"),
  "count lhtt find (23k)": ("SELECT (COUNT(DISTINCT ?r) AS ?n)", "?r a lhtt:PhotographyFind ; kb:isDeleted false ; kb:attachedToProject ?proj .", ["?r"], ""),
  "count lhtt w/ text value": ("SELECT (COUNT(DISTINCT ?r) AS ?n)", "?r a lhtt:PhotographyFind ; kb:isDeleted false ; kb:attachedToProject ?proj ; ?prop ?v . ?v a kb:TextValue ; kb:isDeleted false .", ["?r", "?v"], ""),
}
def run(q):
    req = urllib.request.Request(EP, data=urllib.parse.urlencode({"query": PFX + q}).encode(),
        headers={"Authorization": AUTH, "Accept": "text/tab-separated-values"})
    t = time.time(); body = urllib.request.urlopen(req, timeout=600).read().decode(); dt = time.time() - t
    lines = body.strip().split("\n")
    res = lines[1] if lines[0].startswith("?n") and len(lines) > 1 else f"{len(lines)-1} rows"
    return dt, res
variants = [("none", None, None)] + [(f"{u}/{f}", u, f) for u in USERS for f in ("exists", "join")]
for name, (sel, where, objs, tail) in CASES.items():
    for vname, u, f in variants:
        filt = "" if u is None else "\n".join(perm(o, u, f) for o in objs)
        q = f"{sel} WHERE {{ {where}\n{filt} }} {tail}"
        run(q)  # warm-up
        times = []; res = None
        for _ in range(3):
            dt, res = run(q); times.append(dt)
        print(f"{name:24} {vname:15} {res:>8}  median {statistics.median(times):6.2f}s", flush=True)
