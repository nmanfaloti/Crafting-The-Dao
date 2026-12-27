import re, sys, zipfile
N = "data/catalogue/function/attendre.mcfunction"
with zipfile.ZipFile(sys.argv[1]) as a, zipfile.ZipFile(sys.argv[2], "w", zipfile.ZIP_DEFLATED) as b:
    for n in a.namelist():
        d = a.read(n)
        if n == N:
            c = re.findall(r"if loaded (-?\d+ -60 -?\d+)", d.decode())
            d = ("schedule function catalogue:attendre 20t\n" + "".join(f"execute unless loaded {q} run return 0\n" for q in c) + "function catalogue:suite\n").encode()
            print(len(c), "cases")
        b.writestr(n, d)
