package dev.orbit.buds;

import java.util.Arrays;

// Retain each component independently. Use monotonic time only within this service.
final class Readings {
    static final long CASE_LIMIT=6*60*60*1000L;
    final int[] last={-1,-1,-1};
    final long[] seen=new long[3];
    String device;
    void select(String key){
        if(!key.equals(device)){Arrays.fill(last,-1);device=key;}
    }
    int[] merge(int[] input,long now){
        int[] result=input.clone();
        for(int i=0;i<3;i++){
            if(input[i]>=0){last[i]=input[i]&127;seen[i]=now;}
            else if(last[i]>=0&&now>=seen[i]&&now-seen[i]<(i==2?CASE_LIMIT:30000L))result[i]=last[i];
        }
        return result;
    }
    // A watch-only snapshot, never sent to the buds. Older watches ignore
    // the final metadata byte after the three slot pairs.
    static byte[] snapshot(byte[] frame,int[] values,boolean saved){
        byte[] b=Arrays.copyOf(frame,16);
        b[1]=0;b[5]=8;b[6]=0;b[8]=3;
        for(int i=0;i<3;i++){b[9+i*2]=(byte)(i+2);b[10+i*2]=(byte)values[i];}
        b[15]=(byte)(saved?1:0);
        return b;
    }
    static boolean saved(byte[] b){return b.length==16&&b[8]==3&&b[15]==1;}
}
