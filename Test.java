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
  for(int cmd:new int[]{0xc007,0xc01e,0xc050,0xc042}){
   byte[] query=Link.encode(cmd);assert Link.allowed(query);assert Wire.word(query,0)==cmd;
  }
  for(int mode:new int[]{1,4,5,7})assert Link.allowed(Link.encode(0xf00f,1,mode,0));
  for(int eq=0;eq<6;eq++)assert Link.allowed(Link.encode(0xf01d,eq,0));
  for(int ear=2;ear<=3;ear++)for(int on=0;on<=1;on++)assert Link.allowed(Link.encode(0xf002,ear,on));
  assert !Link.allowed(Link.encode(0xf002,4,1));assert !Link.allowed(Link.encode(0xf01d,6,0));
  assert !Link.allowed(Link.encode(0xc007,2));assert !Link.allowed(new byte[]{1});
  assert !Link.allowed(Link.encode(0xf00f,1,9,0));assert !Link.allowed(null);
  int count=0;for(int cmd=0;cmd<65536;cmd++)if(Link.allowed(Link.encode(cmd)))count++;assert count==4;
  System.out.println("Protocol checks passed");
 }
}
