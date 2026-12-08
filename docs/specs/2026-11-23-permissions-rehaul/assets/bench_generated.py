"""Replays the SPARQL that dsp-api generates with the in-query read check, against the local bench store.

  python3 bench_generated.py extract DUMP.log   # split the dump of the real builders into bench-generated/*.rq
  python3 bench_generated.py gravsearch         # assemble the Gravsearch prequeries into bench-generated/*.rq
  python3 bench_generated.py run [name-filter]  # time every checked query against its SystemAdmin (unchecked) twin

Full-text and label queries are the verbatim output of SearchFulltextQuery.build and SearchQueries.{selectCountByLabel,
constructSearchByLabel} (dumped by a throwaway test, users: anon, known, lhttmember, sysadmin). The Gravsearch
prequeries are assembled in the shape of the goldens under modules/test-it (GravsearchToPrequeryTransformerE2ESpec__*),
with the read check rendered like PermissionSetReadCheck.apply. File names: <kind>-<what>-<graph>-<user>.rq, where
user "sysadmin" is the unchecked baseline.
"""
import base64, glob, os, re, statistics, sys, time, urllib.parse, urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "bench-generated")
EP = "http://localhost:3031/dsp-repo/query"
AUTH = "Basic " + base64.b64encode(b"admin:test").decode()
KB = "http://www.knora.org/ontology/knora-base#"
KA = "http://www.knora.org/ontology/knora-admin#"
SETS = "http://www.knora.org/data/permissionsets"
LHTT = "http://rdfh.ch/projects/uiZ68iQnTKO2iXJwnKMdvg"
LHTT_GROUP = "http://rdfh.ch/groups/0820/OAujQaj6QmqnDLaNSDPCFQ"
LEVELS = ["grantsChangeRights", "grantsDelete", "grantsModify", "grantsView", "grantsViewRestricted"]
USERS = {  # name -> (user iri or None for anonymous, [(project, group)])
    "anon": (None, []),
    "known": ("http://rdfh.ch/users/known", []),
    "lhttmember": ("http://rdfh.ch/users/lhttmember", [(LHTT, KA + "ProjectMember"), (LHTT, LHTT_GROUP)]),
}


def check(obj, project, user):
    """Mirrors PermissionSetReadCheck.apply for a non-admin user."""
    uiri, per_project = USERS[user]
    lv = " ".join(f"<{KB}{l}>" for l in LEVELS)
    rows = [f"(UNDEF <{KA}UnknownUser>)"] + ([] if uiri is None else [f"(UNDEF <{KA}KnownUser>)"])
    rows += [f"(<{p}> <{g}>)" for p, g in per_project]
    rows = "\n".join("        " + r for r in rows)
    branches = f"""    {{
      GRAPH <{SETS}> {{ ?permissionSetReadCheckSet ?permissionSetReadCheckLevel ?permissionSetReadCheckPrincipal }}
      VALUES ?permissionSetReadCheckLevel {{ {lv} }}
      VALUES ({project} ?permissionSetReadCheckPrincipal) {{
{rows}
      }}
    }}"""
    if uiri is not None:
        branches += f"""
    UNION
    {{
      GRAPH <{SETS}> {{ ?permissionSetReadCheckSet ?permissionSetReadCheckLevel <{KA}Creator> }}
      VALUES ?permissionSetReadCheckLevel {{ {lv} }}
      {obj} <{KB}attachedToUser> <{uiri}> .
    }}"""
    return f"""FILTER(BOUND({project}) && EXISTS {{
  {{
    {obj} <{KB}hasPermissionSet> ?permissionSetReadCheckSet .
{branches}
  }}
}})"""


PFX = f"""PREFIX kb: <{KB}>
PREFIX mssl: <http://www.knora.org/ontology/086A/mssl#>
PREFIX lhtt: <http://www.knora.org/ontology/0820/lhtt#>
"""
DEL = lambda v: f'FILTER NOT EXISTS {{\n {v} kb:isDeleted "true"^^<http://www.w3.org/2001/XMLSchema#boolean> .\n}}'


def gravsearch(cls, text, tail, count, user):
    sel = "SELECT DISTINCT (COUNT(DISTINCT ?r) AS ?count)" if count else \
        'SELECT DISTINCT ?r (GROUP_CONCAT(DISTINCT(IF(BOUND(?v), STR(?v), "")); SEPARATOR=\'\') AS ?v__Concat)'
    body = f"?r kb:attachedToProject ?r__readProject .\n?r a {cls} .\n"
    objs = ["?r"]
    if text:
        body += ("?r mssl:hasVerseText ?v .\n?v kb:valueHasString ?v__s .\n"
                 f'FILTER(CONTAINS(LCASE(?v__s), LCASE("{text}")))\n')
        objs.append("?v")
    chk = "" if user == "sysadmin" else "\n".join(check(o, "?r__readProject", user) for o in objs) + "\n"
    dels = "\n".join(DEL(o) for o in objs)
    group = "" if count else "\nGROUP BY ?r\nORDER BY ASC(?r)"
    return f"{PFX}{sel}\nWHERE {{\n{body}{chk}{dels}\n}}{group}\n{tail}\n"


def write_gravsearch():
    os.makedirs(OUT, exist_ok=True)
    cases = {
        "gravsearch-count-verse-mssl": ("mssl:Verse", None, "LIMIT 1", True),
        "gravsearch-count-verse-text-mssl": ("mssl:Verse", "Dios", "LIMIT 1", True),
        "gravsearch-page0-verse-text-mssl": ("mssl:Verse", "Dios", "LIMIT 25", False),
        "gravsearch-page1000-verse-text-mssl": ("mssl:Verse", "Dios", "LIMIT 25\nOFFSET 1000", False),
        "gravsearch-count-find-lhtt": ("lhtt:PhotographyFind", None, "LIMIT 1", True),
    }
    for name, (cls, text, tail, count) in cases.items():
        for user in list(USERS) + ["sysadmin"]:
            open(f"{OUT}/{name}-{user}.rq", "w").write(gravsearch(cls, text, tail, count, user))


def extract(log):
    s = open(log).read()
    os.makedirs(OUT, exist_ok=True)
    n = 0
    for m in re.finditer(r"@@@FILE (\S+)\n(.*?)\n@@@END", s, re.S):
        open(f"{OUT}/{m.group(1)}.rq", "w").write(m.group(2) + "\n")
        n += 1
    print(n, "files")


def run_query(q, construct):
    accept = "text/turtle" if construct else "text/tab-separated-values"
    req = urllib.request.Request(EP, data=urllib.parse.urlencode({"query": q}).encode(),
                                 headers={"Authorization": AUTH, "Accept": accept})
    t = time.time()
    body = urllib.request.urlopen(req, timeout=600).read().decode()
    dt = time.time() - t
    if construct:
        return dt, f"{body.count(chr(10))} lines"
    lines = body.strip().split("\n")
    first = lines[1] if len(lines) > 1 and lines[0] in ("?count", "?n") else None
    return dt, first if first is not None else f"{len(lines) - 1} rows"


def timed(path):
    q = open(path).read()
    construct = q.lstrip().upper().find("CONSTRUCT") != -1 and "CONSTRUCT {" in q
    try:
        run_query(q, construct)  # warm-up
        times, res = [], None
        for _ in range(3):
            dt, res = run_query(q, construct)
            times.append(dt)
        return statistics.median(times), res
    except Exception as e:  # timeout etc.
        return None, f"ERR {type(e).__name__}"


def run(filt):
    base = {}
    for p in sorted(glob.glob(f"{OUT}/*-sysadmin.rq")):
        key = os.path.basename(p)[: -len("-sysadmin.rq")]
        if filt and not any(f in key for f in filt.split(",")):
            continue
        b, bres = timed(p)
        base[key] = b
        print(f"{key:45} {'sysadmin':11} {bres:>14}  median {b if b is None else round(b, 2)}s  (unchecked)", flush=True)
        for user in USERS:
            c, cres = timed(f"{OUT}/{key}-{user}.rq")
            delta = "n/a" if (b is None or c is None or b == 0) else f"{(c - b) / b * 100:+.0f}%"
            print(f"{key:45} {user:11} {cres:>14}  median {c if c is None else round(c, 2)}s  delta {delta}", flush=True)


if __name__ == "__main__":
    cmd = sys.argv[1]
    if cmd == "extract":
        extract(sys.argv[2])
    elif cmd == "gravsearch":
        write_gravsearch()
    elif cmd == "run":
        run(sys.argv[2] if len(sys.argv) > 2 else None)
