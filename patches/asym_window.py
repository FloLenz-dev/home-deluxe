"""Deforms the double window model so that the sashes meet at a given fraction of the width.
Usage: asym_window.py in.obj out.obj leftSash rightSash totalWidth"""
import sys

src, dst = sys.argv[1], sys.argv[2]
left, right, total = (float(a) for a in sys.argv[3:6])
margin = (total - left - right) / 2
fraction = (margin + left) / total

XMIN, XMAX = -0.455, 0.865
target = XMIN + fraction * (XMAX - XMIN)
shift = target - (XMIN + XMAX) / 2
# knots: outer frame fixed, glass zones stretched, meeting profiles shifted rigidly
knots = [(XMIN, XMIN), (-0.34, -0.34), (0.14, 0.14 + shift), (0.27, 0.27 + shift),
         (0.75, 0.75), (XMAX, XMAX)]


def remap(x):
    for (a, fa), (b, fb) in zip(knots, knots[1:]):
        if a <= x <= b:
            return fa + (x - a) * (fb - fa) / (b - a)
    return x


out = []
with open(src, encoding="latin-1", newline="") as f:
    for line in f:
        if line.startswith("v "):
            parts = line.split()
            parts[1] = "%.5f" % remap(float(parts[1]))
            line = " ".join(parts) + "\n"
        out.append(line)
with open(dst, "w", encoding="latin-1", newline="") as f:
    f.writelines(out)
print("meeting fraction %.4f, shift %.4f m" % (fraction, shift))
