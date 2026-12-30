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
    final Readings history=new Readings();
    static volatile boolean savedCase;
    boolean ready;
    final Runnable sample=()->{
        if(socket!=null&&ready)send(Link.encode(0xc007));
    };
    void sampleCase(){
        ui.removeCallbacks(sample);
        ui.postDelayed(sample,1600);
        ui.postDelayed(sample,4200);
    }
    volatile boolean fixed;
    int attempt;
    BluetoothDevice buds;
    String lastError="";
    boolean opening;
    final Runnable timeout=()->{
        if(socket!=null&&!ready)retry(socket,opening?"B1 · Bluetooth connection timed out":"B2 · No battery reply");
    };
    MessageClient client;
    public IBinder onBind(Intent i){return null;}
    void state(String s,String d){status=s;detail=d;}
    public int onStartCommand(Intent intent,int flags,int startId){
        if(checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0){stopSelf();return START_NOT_STICKY;}
        if(running)return START_STICKY;
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("relay","Watch connection",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Phone.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(23,new Notification.Builder(this,"relay").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Orbit Buds").setContentText("Watch relay active · Tap to manage").setContentIntent(open).setOngoing(true).build());
        running=true;
        state("Starting…","Connecting to Google Play services.");
        client=Wearable.getMessageClient(this);
        client.addListener(this).addOnSuccessListener(ok->{
            if(running&&socket==null){
                open();
                if(socket!=null)ui.postDelayed(idle,45000);
            }
        }).addOnFailureListener(e->state("W1 · Watch service failed","Check Google Play services. Stop and restart the relay."));
        return START_STICKY;
    }
    void reply(byte[] b){
        if(node!=null){
            String key=session;
            client.sendMessage(node,Link.REPLY+key,b).addOnFailureListener(e->{
                if(key.equals(session))state("W2 · Reply failed","Open Orbit Buds on your nearby watch and reconnect.");
            });
        }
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
        if(socket==null||!ready)return;
        if(cmd==0xc007&&(levels[2]<0||savedCase))sampleCase();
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
                history.select(d.getAddress());buds=d;attempt=0;lastError="";attemptOpen();
                return;
            }
            error("B0 · Pair CMF Buds Pro 2 with this phone.");
        }catch(SecurityException ex){error("B0 · Allow Nearby devices on phone.");}
        catch(Exception ex){error("B0 · Bluetooth unavailable.");}
    }
    void attemptOpen(){
        try{
            attempt++;ready=false;opening=true;fixed=attempt==2;
            BluetoothSocket s=buds.createRfcommSocketToServiceRecord(CHANNEL);
            socket=s;
            state("Testing buds · "+attempt+"/2",lastError.isEmpty()?"Opening the CMF control connection…":lastError+" · Retrying…");
            ui.postDelayed(timeout,4200);
            queue.execute(()->{
                try{
                    if(socket!=s)return;
                    s.connect();
                    ui.post(()->{
                        if(socket!=s)return;
                        ui.removeCallbacks(timeout);opening=false;
                        state("Reading battery","Control connection open · Waiting for a reading.");
                        new Thread(()->read(s),"CMF reader").start();
                        send(Link.encode(0xc007));
                        ui.postDelayed(()->{
                            if(socket==s&&s!=retired&&!ready){
                                fixed=!fixed;
                                send(Link.encode(0xc007));
                            }
                        },1000);
                        ui.postDelayed(timeout,2450);
                    });
                }catch(Exception ex){failed(s,"B1 · Control connection failed",ex);}
            });
        }catch(SecurityException ex){error("B0 · Allow Nearby devices on phone.");}
        catch(IOException ex){error("B1 · Could not open Bluetooth socket.");}
    }
    void retry(BluetoothSocket s,String why){
        if(socket!=s)return;
        ui.removeCallbacks(timeout);
        if(ready||attempt>=2){error(why);return;}
        lastError=why;retired=s;
        try{s.close();}catch(IOException ignored){}
        // Keep this closed socket as a placeholder so bursts cannot open duplicate connections.
        ui.postDelayed(()->{if(socket==s&&running)attemptOpen();},420);
    }
    void failed(BluetoothSocket s,String why,Exception ex){
        ui.post(()->{
            if(socket!=s||s==retired)return;
            retry(s,why+" ("+ex.getClass().getSimpleName()+")");
        });
    }
    BluetoothSocket retired;
    void read(BluetoothSocket s){
        try{
            DataInputStream in=new DataInputStream(new BufferedInputStream(s.getInputStream()));
            while(socket==s){
                byte[] b=Wire.next(in);
                ui.post(()->{
                    if(socket!=s||s==retired||b.length<9)return;
                    switch(Wire.word(b,3)|0x8000){
                        case 0xc007:case 0xe001:
                            int[] battery=Wire.battery(b);
                            if(battery[0]<0&&battery[1]<0&&battery[2]<0)return;
                            levels=history.merge(battery,SystemClock.elapsedRealtime());
                            savedCase=battery[2]<0&&levels[2]>=0;
                            if(battery[2]>=0)ui.removeCallbacks(sample);
                            else if(!ready)sampleCase();
                            boolean first=!ready;ready=true;ui.removeCallbacks(timeout);
                            if(first&&node!=null){
                                send(Link.encode(0xc01e));send(Link.encode(0xc050));send(Link.encode(0xc042));
                            }
                            state(node==null?"Buds connected":"Connected",node==null?"Battery test passed. Open Orbit Buds on your watch.":"Watch request received · Earbuds responding.");break;
                        case 0xc01e:case 0xe003:case 0xc042:case 0xc050:break;
                        default:return;
                    }
                    int type=Wire.word(b,3)|0x8000;
                    reply(type==0xc007||type==0xe001?Readings.snapshot(b,levels,savedCase):b);
                });
            }
        }catch(Exception e){failed(s,"B3 · Bluetooth read failed",e);}
    }
    void write(BluetoothSocket s,byte[] b)throws IOException{
        int[] args=new int[b.length-2];
        for(int i=0;i<args.length;i++)args[i]=b[i+2]&255;
        seq=seq%255+1;s.getOutputStream().write(Wire.packetFor(fixed,Wire.word(b,0),seq,args));
    }
    void send(byte[] b){
        BluetoothSocket s=socket;
        if(s==null)return;
        queue.execute(()->{
            if(socket!=s||s==retired)return;
            try{write(s,b);Thread.sleep(110);}catch(Exception ex){failed(s,"B4 · Bluetooth write failed",ex);}
        });
    }
    void disconnect(){
        ui.removeCallbacksAndMessages(null);
        BluetoothSocket s=socket;socket=null;ready=false;
        savedCase=false;levels=new int[]{-1,-1,-1};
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
