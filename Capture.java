package dev.orbit.buds;
import java.io.*;
class Capture{
 static byte[] raw(String s){
    byte[] b=new byte[s.length()/2];
    for(int i=0;i<b.length;i++) b[i]=(byte)Integer.parseInt(s.substring(2*i,2*i+2),16);
    return b;
 }
 public static void main(String[] args)throws Exception{
    // B172 reference frames from nada-protocol 0.1.2, frame.rs and command.rs
    assert Test.hex(Wire.packet(0xc007,15)).equals("55600107c000000f2d1b");
    byte[] battery=raw("556001074005000f02026403641cbc");
    byte[] fw=raw("556001424008000e312e302e312e3734d835");
    byte[] bad=battery.clone();bad[10]=0;
    ByteArrayOutputStream o=new ByteArrayOutputStream();
    o.write(bad);o.write(battery);o.write(fw);
    DataInputStream d=new DataInputStream(new ByteArrayInputStream(o.toByteArray()));
    int[] l=Wire.battery(Wire.next(d));
    assert l[0]==100&&l[1]==100&&l[2]==-1;
    assert new String(Wire.next(d),8,8,"US-ASCII").equals("1.0.1.74");
    System.out.println("B172 battery and firmware replies parsed. Damaged reply rejected.");
 }
}
