package net.ctd.ctdmod.sect;
import java.io.*; import java.util.*;
public class Mesure { public static void main(String[] a) throws Exception {
 int W=1024,N=Grid.N; int[] h=new int[Grid.SIZE]; boolean[] w=new boolean[Grid.SIZE]; short[] H=new short[W*W]; byte[] E=new byte[W*W];
 try(var in=new DataInputStream(new BufferedInputStream(new FileInputStream(a[0])))){ for(int i=0;i<W*W;i++)H[i]=in.readShort(); in.readFully(E);}
 for(int x=0;x<N;x++)for(int z=0;z<N;z++){int j=(x+144)*W+z+144;h[Grid.at(x,z)]=H[j];w[Grid.at(x,z)]=E[j]!=0;}
 int[] wet=Grid.sums(w);
 for(int r:new int[]{8,12,16,24,32,40}){ int[] lo=Grid.extreme(h,r,r,false),hi=Grid.extreme(h,r,r,true); int n=0,dry=0; int[] ok=new int[5]; int[] lim={8,14,20,26,40};
  for(int x=50;x<N-50;x+=2)for(int z=50;z<N-50;z+=2){n++; if(Grid.count(wet,x-r,x+r,z-r,z+r)>.12*(2*r+1)*(2*r+1))continue; dry++; int g=hi[Grid.at(x,z)]-lo[Grid.at(x,z)]; for(int k=0;k<5;k++)if(g<=lim[k])ok[k]++;}
  System.out.printf(Locale.ROOT,"%dx%d sec %.1f%% ; denivele <=8 %.1f <=14 %.1f <=20 %.1f <=26 %.1f <=40 %.1f%n",2*r+1,2*r+1,100.*dry/n,100.*ok[0]/n,100.*ok[1]/n,100.*ok[2]/n,100.*ok[3]/n,100.*ok[4]/n);} }}
