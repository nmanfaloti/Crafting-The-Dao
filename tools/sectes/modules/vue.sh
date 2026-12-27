# vue.sh nom=dossier:params ...  -> s1.jpg
cd /tmp/modules; curl -s -o /dev/null localhost:8781 || { (setsid python3 -m http.server 8781 >/dev/null 2>&1 &); sleep .7; }
a=(); n=(); for j in "$@"; do v=${j#*=}; a+=("${j%%=*}=d=1&ng=1&f0=420&f1=1100&o=out_${v%%:*}&${v#*:}"); n+=("${j%%=*}"); done
timeout 60 node shot.mjs 1000 600 "${a[@]}" >/dev/null 2>&1
python3 - "${n[@]}" <<'P'
import sys;from PIL import Image
n=sys.argv[1:];o=Image.new('RGB',(2000,(len(n)+1)//2*600))
for i,c in enumerate(n): o.paste(Image.open(c+'.jpg').convert('RGB').resize((1000,600)),(i%2*1000,i//2*600))
o.save('s1.jpg')
P
