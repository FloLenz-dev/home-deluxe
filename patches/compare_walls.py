"""Lists walls of two Home.xml files (same wall ids) sorted by endpoint shift.
Usage: compare_walls.py old/Home.xml new/Home.xml"""
import re, math, sys
def walls(p):
    d = {}
    for m in re.finditer(r"<wall id='wall-(\w{8})[^>]*?xStart='([-\d.E]+)' yStart='([-\d.E]+)' xEnd='([-\d.E]+)' yEnd='([-\d.E]+)'", open(p, encoding='latin-1').read()):
        d[m.group(1)] = tuple(float(v) for v in m.groups()[1:])
    return d
a, b = walls(sys.argv[1]), walls(sys.argv[2])
rows = []
for k, (x1,y1,x2,y2) in b.items():
    o = a[k]
    s1 = max(math.dist(o[:2],(x1,y1)), math.dist(o[2:],(x2,y2)))
    s2 = max(math.dist(o[:2],(x2,y2)), math.dist(o[2:],(x1,y1)))
    lo, ln = math.dist(o[:2],o[2:]), math.dist((x1,y1),(x2,y2))
    rows.append((min(s1,s2), k, lo, ln, o, (x1,y1,x2,y2)))
for r in sorted(rows, reverse=True):
    print("%-9s shift %6.1f  len %6.1f -> %6.1f   old (%.1f,%.1f)-(%.1f,%.1f) new (%.1f,%.1f)-(%.1f,%.1f)" % ((r[1], r[0], r[2], r[3]) + r[4] + r[5]))
print("deleted:", sorted(set(a) - set(b)))
