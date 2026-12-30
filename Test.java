package dev.orbit.buds;
import java.io.*;
public class Test {
 public static void main(String[] args)throws Exception{
  assert Wire.check("123456789".getBytes(),9)==0x4b37;
  byte[] a=Wire.packet(0x4007,1,3,2,80,3,188,4,50);
  ByteArrayOutputStream o=new ByteArrayOutputStream();
  o.write(0);o.write(a);a[10]=0;o.write(a);o.write(Wire.packet(0x401e,2,1,7,0));
  DataInputStream d=new DataInputStream(new ByteArrayInputStream(o.toByteArray()));
  int[] l=Wire.battery(Wire.next(d));
  assert l[0]==80&&l[1]==188&&l[2]==50;
  assert Wire.word(Wire.next(d),3)==0x401e;
  assert Wire.battery(Wire.packet(0x4007,1,1,4,255))[2]==-1;
  System.out.println("Protocol checks passed");
 }
}
