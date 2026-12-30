package dev.orbit.buds;
import java.util.Arrays;
class CaseTest {
    public static void main(String[] args){
        Readings r=new Readings();
        r.select("one");
        byte[] buds=Capture.raw("556001074005000f02026403641cbc");
        int[] pair=Wire.battery(buds);
        assert r.merge(pair,0)[2]==-1;
        int[] box=Wire.battery(Wire.packet(0x6001,2,1,4,0xc0));
        int[] both=r.merge(box,1000);
        assert Arrays.equals(both,new int[]{100,100,192});
        int[] merged=r.merge(pair,2000);
        assert Arrays.equals(merged,new int[]{100,100,64});
        byte[] snapshot=Readings.snapshot(buds,merged,true);
        assert Readings.saved(snapshot);
        assert Arrays.equals(Wire.battery(snapshot),merged);
        assert !Readings.saved(Readings.snapshot(buds,both,false));
        assert r.merge(pair,1000+Readings.CASE_LIMIT)[2]==-1;
        assert r.merge(new int[]{-1,-1,0},30000000)[2]==0;
        r.select("two");
        assert r.merge(pair,30000001)[2]==-1;
        System.out.println("Partial reports, charging, expiry, zero, device switch and watch readback passed");
    }
}
