package net.ctd.ctdmod.sect;
import java.io.*; import java.util.*;
public class Essai { public static void main(String[] a) throws Exception {
 int W=1024,N=Grid.N; short[] H=new short[W*W],T=new short[W*W]; byte[] E=new byte[W*W];
 try(var in=new DataInputStream(new BufferedInputStream(new FileInputStream(a[0])))){ for(int i=0;i<W*W;i++)H[i]=in.readShort(); in.readFully(E); for(int i=0;i<W*W;i++)T[i]=in.readShort(); }
 for(int q=1;q<a.length;q++){ String[] p=a[q].split(","); int ox=Integer.parseInt(p[0]),oz=Integer.parseInt(p[1]),mx=(ox-N/2>>4)<<4,mz=(oz-N/2>>4)<<4;
 int[] h=new int[Grid.SIZE],wt=new int[Grid.SIZE]; boolean[] w=new boolean[Grid.SIZE]; int out=0;
 for(int x=0;x<N;x++)for(int z=0;z<N;z++){int X=Math.clamp(x+mx+512,0,W-1),Z=Math.clamp(z+mz+512,0,W-1);if(X!=x+mx+512||Z!=z+mz+512)out++;int i=Grid.at(x,z),j=X*W+Z;h[i]=H[j];w[i]=E[j]!=0;wt[i]=T[j];}
 long t=System.nanoTime(); SectGrowth s=new SectGrowth(SectData.get(),"mont_hua",(long)ox*31+oz,ox-mx,oz-mz,h,w,wt);
 boolean ok=s.found(); int[] c={0};  if(ok) s.live(420,24,(x,y,l)->{c[0]++;return true;});
 Map<String,Integer> k=new TreeMap<>(); for(var pl:s.plots)k.merge(pl.module.name(),1,Integer::sum);
 System.out.printf(Locale.ROOT,"%s fonde %b jour %.0f etapes %d batiments %s%n  alertes %s%n  rejets [derriere,occupe,eau,relief,cote,gardes,ouverts,echec] %s  controle %s %d ms (hors carte %d)%n",a[q],ok,s.day,c[0],k,s.alerts,"",SectCheck.first(s),(System.nanoTime()-t)/1000000,out);
 }}}
