package dev.orbit.buds;

// Small allow-listed messages. Never pass arbitrary Bluetooth frames from a watch.
final class Link {
    static final String REQUEST="/orbit/v2/request/", REPLY="/orbit/v2/reply/";
    static byte[] encode(int cmd,int... args){
        byte[] b=new byte[2+args.length];
        b[0]=(byte)cmd;b[1]=(byte)(cmd>>>8);
        for(int i=0;i<args.length;i++)b[i+2]=(byte)args[i];
        return b;
    }
    static boolean allowed(byte[] b){
        if(b==null||b.length<2)return false;
        switch(Wire.word(b,0)){
            case 0xc007: case 0xc01e: case 0xc050: case 0xc042:return b.length==2;
            case 0xf00f:return b.length==5&&b[2]==1&&(b[3]==1||b[3]==4||b[3]==5||b[3]==7)&&b[4]==0;
            case 0xf01d:return b.length==4&&b[2]>=0&&b[2]<=5&&b[3]==0;
            case 0xf002:return b.length==4&&(b[2]==2||b[2]==3)&&(b[3]==0||b[3]==1);
            default:return false;
        }
    }
}
