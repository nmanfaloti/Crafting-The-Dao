import java.nio.file.*; import java.util.*;
public class Volume { static final int W=400,H=320; static byte[] v;
 static List<int[]> comps(byte[] v,boolean[] seen){ int n=v.length; int[] q=new int[n]; List<int[]> out=new ArrayList<>(); 
  for(int pass=0;pass<2;pass++) for(int s=pass==0?W*W*20:0;s<(pass==0?W*W*20+1:n);s++){ int g=v[s]&15; if(seen[s]||g==0||g==5||g==6)continue; int a=0,b=0; int[] c=new int[8]; q[b++]=s; seen[s]=true; long sx=0,sy=0,sz=0;
   while(a<b){int i=q[a++],x=i%W,z=i/W%W,y=i/W/W; c[v[i]&15]++; sx+=x;sy+=y;sz+=z; for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){int X=x+dx,Y=y+dy,Z=z+dz; if(X<0||Y<0||Z<0||X>=W||Z>=W||Y>=H)continue; int j=(Y*W+Z)*W+X,k=v[j]&15; if(seen[j]||k==0||k==5||k==6)continue; seen[j]=true;q[b++]=j;}}
   if(pass==1) out.add(new int[]{b,c[1]+c[2],c[3],c[4]+c[7],(int)(sx/b)-144,(int)(sy/b)-64,(int)(sz/b)-320}); } return out; }
 public static void main(String[] a)throws Exception{ byte[] A=Files.readAllBytes(Path.of(a[0])),B=Files.readAllBytes(Path.of(a[1])); 
  for(byte[] V:new byte[][]{A,B}){ var l=comps(V,new boolean[V.length]); l.removeIf(c->c[5]<60); int t=0,te=0,o=0,nt=0,nte=0; for(var c:l){ if(c[1]>=c[2]&&c[1]>=c[3]){t++;nt+=c[0];} else if(c[2]>=c[3]){te++;nte+=c[0];} else o++; } System.out.printf("%s flottants arbres %d (%d blocs) terrain %d (%d) construit %d%n",V==A?"AVANT":"APRES",t,nt,te,nte,o);
   if(V==B){ l.sort((x,y)->y[0]-x[0]); for(var c:l.subList(0,Math.min(14,l.size()))) System.out.println("   taille "+c[0]+" arbre "+c[1]+" terrain "+c[2]+" construit "+c[3]+" en "+c[4]+","+c[5]+","+c[6]); } }
  // cases ou un monstre peut naitre : sol construit neuf, 2 cases vides, lumiere 0, sous un toit ou dehors
  int in=0,ind=0,out=0,outd=0; for(int y=124;y<H-3;y++)for(int z=0;z<W;z++)for(int x=0;x<W;x++){int i=(y*W+z)*W+x,p=W*W; if((B[i]&15)!=4||(A[i]&15)==4||(B[i+p]&15)!=0||(B[i+2*p]&15)!=0)continue; boolean roof=false; for(int k=3;k<30&&y+k<H;k++){int g=B[i+k*p]&15; if(g==4||g==7){roof=true;break;}} int L=B[i+p]>>4&15; if(roof){in++; if(L==0)ind++;}else{out++; if(L==0)outd++;}}
  System.out.printf("sols construits : couverts %d dont lumiere 0 : %d ; decouverts %d dont lumiere 0 : %d%n",in,ind,out,outd);
 }}
