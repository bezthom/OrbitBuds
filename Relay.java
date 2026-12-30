package dev.orbit.buds;

import android.app.*;
import android.bluetooth.*;
import android.content.Intent;
import android.os.*;
import com.google.android.gms.wearable.*;
import java.util.UUID;
import java.io.*;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

public class Relay extends Service implements MessageClient.OnMessageReceivedListener {
    static final UUID CHANNEL=UUID.fromString("aeac4a03-dff5-498f-843a-34487cf133eb");
    static volatile String status="Relay off", detail="Start the relay, then open Orbit Buds on your watch.";
    static volatile boolean running;
    static volatile int[] levels={-1,-1,-1};
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService queue=Executors.newSingleThreadExecutor();
    volatile BluetoothSocket socket;
    String node,session;
    int seq,ring;
    boolean ready;
    MessageClient client;
    public IBinder onBind(Intent i){return null;}
    void state(String s,String d){status=s;detail=d;}
    public int onStartCommand(Intent intent,int flags,int startId){
        if(running)return START_NOT_STICKY;
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("relay","Watch connection",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Phone.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(23,new Notification.Builder(this,"relay").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Orbit Buds").setContentText("Watch relay active · Tap to manage").setContentIntent(open).setOngoing(true).build());
        running=true;
        state("Starting…","Connecting to Google Play services.");
        client=Wearable.getMessageClient(this);
        client.addListener(this).addOnSuccessListener(ok->{
            if(running&&!ready)state("Ready for watch","Open Orbit Buds on your watch. Leave your earbuds connected to this phone.");
        }).addOnFailureListener(e->{stopSelf();});
        return START_NOT_STICKY;
    }
    void reply(byte[] b){
        if(node!=null)client.sendMessage(node,Link.REPLY+session,b);
    }
    void error(String message){
        state("Check connection",message);
        reply(message.getBytes(StandardCharsets.UTF_8));disconnect();
    }
    final Runnable stopRing=()->{
        if(ring!=0){send(Link.encode(0xf002,ring,0));ring=0;}
    };
    final Runnable idle=()->{
        disconnect();state("Ready for watch","Waiting for your watch. The earbuds can stay connected to your phone.");
    };
    public void onMessageReceived(MessageEvent e){
        if(!running||!e.getPath().startsWith(Link.REQUEST)||!Link.allowed(e.getData()))return;
        String id=e.getPath().substring(Link.REQUEST.length());
        if(id.length()!=36)return;
        byte[] b=e.getData();
        int cmd=Wire.word(b,0);
        if(!id.equals(session)||!e.getSourceNodeId().equals(node)){
            if(cmd>=0xf000)return;
            stopRing.run();node=e.getSourceNodeId();session=id;
        }
        ui.removeCallbacks(idle);ui.postDelayed(idle,45000);
        if(socket==null){
            if(cmd>=0xf000)return;
            open();
        }
        if(socket==null)return;
        if(cmd>=0xf000&&!ready)return;
        if(cmd==0xf002){
            ui.removeCallbacks(stopRing);
            if(b[3]==1){
                stopRing.run();ring=b[2];ui.postDelayed(stopRing,5000);
            }else if(ring==b[2])ring=0;
            else return;
        }
        send(b);
    }
    void open(){
        try{
            BluetoothAdapter adapter=getSystemService(BluetoothManager.class).getAdapter();
            if(adapter==null||!adapter.isEnabled()){error("Turn on Bluetooth on your phone.");return;}
            for(BluetoothDevice d:adapter.getBondedDevices()){
                String name=d.getName();
                if(name==null||!"CMF Buds Pro 2".equalsIgnoreCase(name.trim()))continue;
                BluetoothSocket s=d.createRfcommSocketToServiceRecord(CHANNEL);
                socket=s;state("Watch connected","Opening the earbud controls…");
                ui.postDelayed(()->{if(socket==s&&!ready)error("Close Nothing X, wake your buds and retry.");},11500);
                queue.execute(()->{
                    try{
                        s.connect();
                        new Thread(()->read(s),"CMF reader").start();
                    }catch(Exception ex){failed(s);}
                });
                return;
            }
            error("Pair CMF Buds Pro 2 with your phone using their original name.");
        }catch(Exception ex){error("Check Nearby devices access on your phone.");}
    }
    void failed(BluetoothSocket s){
        ui.post(()->{if(socket==s)error("Close Nothing X, connect buds to phone and retry.");});
    }
    void read(BluetoothSocket s){
        try{
            DataInputStream in=new DataInputStream(new BufferedInputStream(s.getInputStream()));
            while(socket==s){
                byte[] b=Wire.next(in);
                ui.post(()->{
                    if(socket!=s||b.length<9)return;
                    switch(Wire.word(b,3)|0x8000){
                        case 0xc007:case 0xe001:
                            levels=Wire.battery(b);ready=true;
                            state("Connected","Your watch is using this phone to control your earbuds.");break;
                        case 0xc01e:case 0xe003:case 0xc042:case 0xc050:break;
                        default:return;
                    }
                    reply(b);
                });
            }
        }catch(Exception e){failed(s);}
    }
    void write(BluetoothSocket s,byte[] b)throws IOException{
        int[] args=new int[b.length-2];
        for(int i=0;i<args.length;i++)args[i]=b[i+2]&255;
        seq=seq%255+1;s.getOutputStream().write(Wire.packet(Wire.word(b,0),seq,args));
    }
    void send(byte[] b){
        BluetoothSocket s=socket;
        if(s==null)return;
        queue.execute(()->{
            if(socket!=s)return;
            try{write(s,b);Thread.sleep(110);}catch(Exception ex){failed(s);}
        });
    }
    void disconnect(){
        ui.removeCallbacksAndMessages(null);
        BluetoothSocket s=socket;socket=null;ready=false;
        levels=new int[]{-1,-1,-1};
        int tone=ring;ring=0;session=node=null;
        if(s!=null){
            Runnable end=()->{
                try{if(tone!=0)write(s,Link.encode(0xf002,tone,0));}catch(Exception ignored){}
                try{s.close();}catch(Exception ignored){}
            };
            if(tone!=0)queue.execute(end);else end.run();
        }
    }
    public void onDestroy(){
        running=false;
        if(client!=null)client.removeListener(this);
        disconnect();queue.shutdown();
        state("Relay off","Start the relay, then open Orbit Buds on your watch.");
        super.onDestroy();
    }
}
