import sys, hashlib
KB = "http://www.knora.org/ontology/knora-base#"
KA = "http://www.knora.org/ontology/knora-admin#"
PROP = {"RV":"grantsViewRestricted","V":"grantsView","M":"grantsModify","D":"grantsDelete","CR":"grantsChangeRights"}
PG = "<http://www.knora.org/data/permissions>"
def full(g):
    g = g.strip()
    return KA + g[len("knora-admin:"):] if g.startswith("knora-admin:") else g
sets = {}
out = open(sys.argv[-1], "w")
for path in sys.argv[1:-1]:
    for line in open(path):
        if "#hasPermissions>" not in line: continue
        subj, _, rest = line.partition(" ")
        lit_start = rest.index('"') + 1; lit_end = rest.index('"', lit_start)
        lit = rest[lit_start:lit_end]; graph = rest[lit_end+1:].strip().rstrip(".").strip()
        if lit not in sets:
            grants = sorted({(part.split(" ",1)[0], full(g)) for part in lit.split("|") if part.strip()
                             for g in part.split(" ",1)[1].split(",")})
            canon = "\n".join(f"{l} {p}" for l, p in grants)
            iri = "http://rdfh.ch/permissionsets/v1/" + hashlib.sha256(canon.encode()).hexdigest()[:32]
            sets[lit] = iri
            out.write(f"<{iri}> <http://www.w3.org/1999/02/22-rdf-syntax-ns#type> <{KB}PermissionSet> {PG} .\n")
            for l, p in grants:
                out.write(f"<{iri}> <{KB}{PROP[l]}> <{p}> {PG} .\n")
        out.write(f"{subj} <{KB}hasPermissionSet> <{sets[lit]}> {graph} .\n")
print(len(sets), "literals ->", len(set(sets.values())), "sets")
