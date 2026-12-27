# go.sh "etapes à remailler" nom=ETAPE:params...   (refait la secte sauf si R=0)
cd "$(dirname "$0")"; if [ "$R" != 0 ]; then python3 hua.py --etats > build.log 2>&1 || { tail -8 build.log; exit 1; }; tail -4 build.log; fi
rm -f err*; for k in $1; do (python3 maille.py $k 2>err$k >m$k.log || touch errX) & done; wait; cat m?.log | sort -u; if [ -e errX ]; then tail -3 err?; exit 1; fi; shift
curl -s -o /dev/null localhost:8779 || { (setsid python3 -m http.server 8779 >/dev/null 2>&1 &); sleep .7; }
a=(); n=(); for j in "$@"; do v=${j#*=}; a+=("${j%%=*}=d=1&f0=350&f1=1100&o=out${v%%:*}&${v#*:}"); n+=("${j%%=*}"); done
timeout 60 node shot.mjs 1000 600 "${a[@]}" >/dev/null 2>&1
python3 - "${n[@]}" <<'P'
import sys;from PIL import Image
n=sys.argv[1:];o=Image.new('RGB',(2000,(len(n)+1)//2*600))
for i,c in enumerate(n): o.paste(Image.open(c+'.jpg').convert('RGB').resize((1000,600)),(i%2*1000,i//2*600))
o.save('s1.jpg')
P
