package dev.orbit.buds;
import java.io.*;
import java.util.Arrays;

final class Wire {
    static int check(byte[] data,int length){
        int sum=65535;
        for(int i=0;i<length;i++){
            sum^=data[i]&255;
            for(int bit=0;bit<8;bit++) sum=(sum>>>1)^((sum&1)*0xa001);
        }
        return sum;
    }
    static byte[] packet(int command,int sequence,int... data){
        int end=8+data.length;
        byte[] b=new byte[end+2];
        b[0]=85;b[1]=96;b[2]=1;
        b[3]=(byte)command;b[4]=(byte)(command>>8);
        b[5]=(byte)data.length;b[6]=(byte)(data.length>>8);b[7]=(byte)sequence;
        for(int i=0;i<data.length;i++) b[i+8]=(byte)data[i];
        int c=check(b,end);
        b[end]=(byte)c;b[end+1]=(byte)(c>>8);
        return b;
    }
    static int word(byte[] b,int at){return (b[at]&255)|((b[at+1]&255)<<8);}
    static byte[] next(DataInputStream in)throws IOException{
        for(;;){
            if(in.readUnsignedByte()!=85)continue;
            byte[] h=new byte[8]; h[0]=85;in.readFully(h,1,7);
            int size=word(h,5);
            if(size>2048)throw new IOException("Unexpected frame");
            byte[] b=Arrays.copyOf(h,8+size);
            in.readFully(b,8,size);
            if((h[1]&32)!=0 && (in.readUnsignedByte()|(in.readUnsignedByte()<<8))!=check(b,b.length))continue;
            return b;
        }
    }
    static int[] battery(byte[] b){
        int[] levels={-1,-1,-1};
        if(b.length>8)for(int n=0;n<(b[8]&255)&&10+n*2<b.length;n++){
            int index=b[9+n*2]-2, raw=b[10+n*2]&255;
            if(index>=0&&index<3&&(raw&127)<=100) levels[index]=raw;
        }
        return levels;
    }
}
