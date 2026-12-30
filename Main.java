package dev.orbit.buds;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.UUID;
import com.google.android.gms.wearable.*;

public class Main extends Activity implements MessageClient.OnMessageReceivedListener {
    static final int ACCENT=Studio.ORANGE, LIGHT=Studio.PAPER, CARD=Studio.TILE, WHITE=Studio.PAPER, GREY=Studio.SOFT, CORAL=0xffff906f;
    static final String[] EQ={"Dirac Opteo","Rock","Electronic","Pop","Vocals","Classical","Custom"};
    final Handler ui=new Handler(Looper.getMainLooper());
    int mode=-1,eq=-1,ring,screen;
    boolean savedCase;
    int[] cells={-1,-1,-1};
    boolean online,demo;
    float scale;
    LinearLayout list;
    ScrollView scroll;
    Studio meter;
    TextView noise,preset;
    String firmware="";
    int px(float n){return Math.round(scale*n);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        scale=Math.min(getResources().getDisplayMetrics().widthPixels,getResources().getDisplayMetrics().heightPixels)/200f;
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        getWindow().setFlags(1024,1024);
        scroll=new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        list=new LinearLayout(this);
        list.setGravity(Gravity.CENTER_HORIZONTAL);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
        setContentView(scroll);
        scroll.setFocusableInTouchMode(true);
        scroll.requestFocus();
    }
    @Override public boolean onGenericMotionEvent(MotionEvent e){
        if(e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)&&e.getAction()==MotionEvent.ACTION_SCROLL){
            scroll.scrollBy(0,px(-e.getAxisValue(MotionEvent.AXIS_SCROLL)*24));return true;
        }
        return super.onGenericMotionEvent(e);
    }
    @Override public void onStart(){super.onStart();retries=0;connect();}
    @Override public void onStop(){close();super.onStop();}
    @Override public void onBackPressed(){
        if(screen!=0)home();else if(demo)connect();else super.onBackPressed();
    }
    void page(int id,int pad){
        screen=id;
        list.removeAllViews();
        list.setPadding(0,px(pad),0,px(49));
        scroll.scrollTo(0,0);
    }
    TextView label(String name,int size,int tint,int width,int height){
        TextView t=new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(0,px(size));
        t.setTextColor(tint);t.setText(name);
        t.setTypeface(Typeface.create("sans-serif-medium",0));
        t.setIncludeFontPadding(false);
        list.addView(t,px(width),px(height));
        return t;
    }
    class Wave extends Drawable{
        public int getIntrinsicWidth(){return px(18);}
        public int getIntrinsicHeight(){return px(18);}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        public void setAlpha(int a){}
        public void setColorFilter(ColorFilter f){}
        public void draw(Canvas c){
            Paint p=new Paint(1);p.setColor(GREY);p.setStrokeWidth(px(2));p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<5;i++){
                float h=new int[]{2,5,7,3,1}[i];
                c.drawLine(px(1+i*4),px(9-h),px(1+i*4),px(9+h),p);
            }
        }
    }
    TextView chip(String title,int color,Runnable tap){
        TextView t=label(title,14,color==CARD?WHITE:0xff130c09,158,43);
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(px(23));
        t.setSingleLine(true);t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55ffffff),bg,null));
        ((LinearLayout.LayoutParams)t.getLayoutParams()).topMargin=px(5);
        t.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);tap.run();});
        return t;
    }
    void help(String text,String button,Runnable tap){
        page(0,25);
        label("Orbit Buds",20,ACCENT,140,30);
        label(text,13,WHITE,154,60);
        chip(button,LIGHT,tap);
        chip("Try demo",CARD,this::preview);
    }
    void preview(){
        close();demo=true;cells=new int[]{86,72,54};mode=4;eq=3;firmware="";home();
    }
    void home(){
        if(ring!=0)stopTone();
        page(0,12);
        TextView brand=label(demo?"Demo":"●",10,ACCENT,86,14);
        brand.setTypeface(Typeface.MONOSPACE);brand.setLetterSpacing(.10f);
        label("Buds Pro 2",17,WHITE,140,21).setLetterSpacing(-.03f);
        if(meter==null)meter=new Studio(this,true);list.addView(meter,px(184),px(86));
        noise=chip("",CARD,this::modes);
        noise.getLayoutParams().width=px(138);
        noise.getLayoutParams().height=px(39);
        noise.setTextSize(0,px(13));
        preset=chip("",CARD,this::presets);
        ((LinearLayout.LayoutParams)preset.getLayoutParams()).topMargin=px(10);
        preset.setCompoundDrawablesWithIntrinsicBounds(new Wave(),null,null,null);
        preset.setPadding(px(15),0,px(13),0);
        chip("Find my buds    ›",CARD,this::finder);
        chip(demo?"Exit demo":"Refresh",demo?LIGHT:CARD,()->{if(demo)connect();else refresh();});
        if(!demo){
            label("FIRMWARE",10,GREY,140,26).setTypeface(Typeface.MONOSPACE);
            label(firmware.isEmpty()?"Unavailable":firmware,12,WHITE,148,34);
        }
        update();
    }
    void update(){
        if(screen!=0||meter==null)return;
        meter.bind(cells,savedCase);
        String n=mode==7?"Transparency":mode==5?"Noise control off":mode==4?"Adaptive ANC":mode>=1?"ANC on":"Noise control";
        noise.setText(n+"   ›");
        preset.setText(eq>=0&&eq<EQ.length?EQ[eq]+"   ›":"Equaliser   ›");
        String desc="";
        for(int i=0;i<3;i++)desc+=new String[]{"Left ","Right ",savedCase?"Last known case ":"Case "}[i]+(cells[i]<0?"unknown":(cells[i]&127)+" percent"+(cells[i]>127?" charging":""))+". ";
        meter.setContentDescription(desc);
    }
    void modes(){
        page(1,26);label("Noise control",17,WHITE,150,33);
        for(int k:new int[]{4,1,7,5}){
            String name=k==4?"Adaptive ANC":k==1?"ANC":k==7?"Transparency":"Off";
            chip(name,(mode==k||k==1&&(mode==2||mode==3))?LIGHT:CARD,()->{
                if(demo)mode=k;else{mode=-1;command(0xf00f,1,k,0);later(0xc01e);}
                home();
            });
        }
        chip("Back",CARD,this::home);
    }
    void presets(){
        page(2,26);label("Equaliser",17,WHITE,150,33);
        for(int k:new int[]{3,1,5,2,4,0}){
            chip(EQ[k],eq==k?LIGHT:CARD,()->{
                if(demo)eq=k;else{eq=-1;command(0xf01d,k,0);later(0xc050);}
                home();
            });
        }
        label("Dirac may require LDAC off.",12,GREY,143,45);
        chip("Back",CARD,this::home);
    }
    void finder(){
        page(3,27);label("Find my buds",17,WHITE,145,28);
        label(demo?"Demo only. No sound.":"Remove both buds first. The tone is loud.",13,CORAL,146,46);
        for(int id:new int[]{2,3})chip(id==2?"Ring left":"Ring right",CARD,()->{
            page(4,30);
            label("Buds removed?",16,WHITE,144,36);
            label("Keep away from ears.",12,CORAL,150,28);
            chip("Cancel",ACCENT,this::home);
            chip(id==2?"Start left tone":"Start right tone",CORAL,()->{
                page(5,44);ring=id;
                if(!demo)command(0xf002,id,1);
                label(demo?"Demo tone":"Tone requested",16,WHITE,155,40);
                chip("Stop",CORAL,this::home);
                ui.postDelayed(timeout,5000);
            });
        });
        chip("Back",CARD,this::home);
    }
    final Runnable timeout=()->{if(ring!=0)home();};
    void stopTone(){
        ui.removeCallbacks(timeout);
        if(!demo&&ring!=0)command(0xf002,ring,0);
        ring=0;
    }
    String phone,session;
    final Runnable lost=()->fail("No reply. Start Orbit Buds on your phone and check the buds.");
    void close(){
        if(ring!=0)stopTone();
        online=false;demo=false;savedCase=false;phone=null;session=null;
        ui.removeCallbacksAndMessages(null);
        Wearable.getMessageClient(this).removeListener(this);
    }
    int retries;
    void fail(String message){
        boolean retry=ring==0&&retries<2&&!message.startsWith("B0");
        close();
        if(retry){
            retries++;
            page(0,30);
            label("Reconnecting "+retries+"/2",15,WHITE,148,34);
            label(message,12,GREY,158,62);
            chip("Cancel",CARD,()->{retries=2;fail(message);});
            ui.postDelayed(this::connect,2000L*retries);
        }else help(message,"Reconnect",()->{retries=0;connect();});
    }
    void connect(){
        close();mode=eq=-1;cells=new int[]{-1,-1,-1};firmware="";
        page(0,40);
        label("Orbit Buds",18,ACCENT,140,35);
        label("Finding your phone…",13,WHITE,153,37);
        chip("Try demo",CARD,this::preview);
        String id=UUID.randomUUID().toString();session=id;
        ui.postDelayed(lost,16000);
        Wearable.getMessageClient(this).addListener(this).addOnSuccessListener(ok->{
            if(!id.equals(session))return;
            Wearable.getNodeClient(this).getConnectedNodes().addOnSuccessListener(nodes->{
                if(!id.equals(session))return;
                for(Node n:nodes)if(n.isNearby()){
                    phone=n.getId();refresh();return;
                }
                fail("Connect your watch to your phone over Bluetooth.");
            }).addOnFailureListener(e->{if(id.equals(session))fail("Check your phone connection.");});
        }).addOnFailureListener(e->{if(id.equals(session))fail("Check Google Play services.");});
    }
    public void onMessageReceived(MessageEvent e){
        if(phone==null||!phone.equals(e.getSourceNodeId())||!(Link.REPLY+session).equals(e.getPath()))return;
        byte[] b=e.getData();
        if(b==null||b.length==0)return;
        if(b[0]!=85){fail(new String(b,java.nio.charset.StandardCharsets.UTF_8));return;}
        if(b.length>=9&&((Wire.word(b,3)|0x8000)==0xc007||(Wire.word(b,3)|0x8000)==0xe001)){
            retries=0;ui.removeCallbacks(lost);
        }
        receive(b);
    }
    void command(int cmd,int... args){
        if(phone==null)return;
        String id=session;
        if(cmd==0xc007){ui.removeCallbacks(lost);ui.postDelayed(lost,16000);}
        Wearable.getMessageClient(this).sendMessage(phone,Link.REQUEST+id,Link.encode(cmd,args))
            .addOnFailureListener(e->{if(id.equals(session))fail("Phone unreachable. Check Bluetooth.");});
    }
    void later(int cmd){ui.postDelayed(()->command(cmd),420);}
    void refresh(){command(0xc007);command(0xc01e);command(0xc050);command(0xc042);}
    final Runnable poll=new Runnable(){
        public void run(){if(online){command(0xc007);ui.postDelayed(this,20000);}}
    };
    void receive(byte[] b){
        if(b.length<9)return;
        switch(Wire.word(b,3)|0x8000){
            case 0xc007:case 0xe001:cells=Wire.battery(b);savedCase=Readings.saved(b);break;
            case 0xc01e:case 0xe003:
                for(int i=8;i+1<b.length;i+=3)if(b[i]==1){
                    int v=b[i+1]&255;mode=v==254?7:v==0?5:v;
                }
                break;
            case 0xc050:eq=b[8]&255;break;
            case 0xc042:
                firmware=new String(b,8,b.length-8,java.nio.charset.StandardCharsets.US_ASCII).replaceAll("[^A-Za-z0-9._-]","");
                if(online&&screen==0)((TextView)list.getChildAt(list.getChildCount()-1)).setText(firmware);
                break;
            default:return;
        }
        if(!online){online=true;home();ui.postDelayed(poll,20000);}
        else update();
    }
}
