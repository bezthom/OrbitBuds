package dev.orbit.buds;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;

public class Phone extends Activity {
    static final int MINT=0xffa0f4d0, BLUE=0xffbbc1ff, WHITE=0xfff5f6fd, GREY=0xffb3b6c4;
    static final String PERM="android.permission.BLUETOOTH_CONNECT";
    LinearLayout root;
    TextView status,detail,action;
    TextView[] meters=new TextView[3];
    Handler ui=new Handler(Looper.getMainLooper());
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    GradientDrawable shape(int color){
        GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(28));g.setColor(color);return g;
    }
    TextView add(LinearLayout parent,String text,int size,int tint,int gap){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(tint);
        t.setTypeface(Typeface.create("sans-serif-medium",0));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);
        parent.addView(t,p);return t;
    }
    void button(TextView t,View.OnClickListener tap){
        t.setGravity(Gravity.CENTER);t.setMinHeight(dp(58));t.setOnClickListener(tap);
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(Color.BLACK);
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(68),dp(22),dp(70));
        scroll.addView(root);setContentView(scroll);
        add(root,"ORBIT   /   02",13,MINT,0).setLetterSpacing(.15f);
        add(root,"Orbit Buds",38,WHITE,8);
        add(root,"CMF Buds Pro 2   ·   Wear OS",15,GREY,3);
        LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(20),dp(20),dp(20),dp(22));
        card.setBackground(shape(0xff1a1d23));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(30);root.addView(card,cp);
        status=add(card,"",23,MINT,0);detail=add(card,"",15,GREY,8);
        LinearLayout row=new LinearLayout(this);card.addView(row,-1,-2);
        for(int i=0;i<3;i++){
            meters[i]=add(row,"",17,i==2?BLUE:WHITE,22);
            meters[i].setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)meters[i].getLayoutParams();p.width=0;p.weight=1;
        }
        action=add(root,"",17,0xff12151b,18);
        button(action,v->{
            if(Relay.running)stopService(new Intent(this,Relay.class));
            else if(checkSelfPermission(PERM)!=0)
                requestPermissions(Build.VERSION.SDK_INT>=33?new String[]{PERM,"android.permission.POST_NOTIFICATIONS"}:new String[]{PERM},1);
            else start();
        });
        TextView settings=add(root,"Bluetooth settings",16,WHITE,10);settings.setBackground(shape(0xff242731));
        button(settings,v->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        add(root,"Keep your audio on your phone",19,BLUE,30);
        add(root,"1. Connect the buds to this phone.\n\n2. Start the relay and allow Nearby devices.\n\n3. Open Orbit Buds on your paired watch. You can leave this app in the background.",15,GREY,12);
        add(root,"The relay runs until you stop it or Android closes it. Restart it after rebooting. If controls fail, close Nothing X and retry on your watch.",14,GREY,20);
    }
    void start(){
        try{startForegroundService(new Intent(this,Relay.class));}
        catch(Exception ex){Toast.makeText(this,"Check Nearby devices access and try again.",Toast.LENGTH_LONG).show();}
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] result){
        super.onRequestPermissionsResult(code,names,result);
        if(checkSelfPermission(PERM)==0)start();
        else new AlertDialog.Builder(this).setMessage("Allow Nearby devices in app settings so the phone can talk to your buds.")
            .setPositiveButton("Settings",(d,w)->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))))
            .setNegativeButton("Cancel",null).show();
    }
    final Runnable tick=new Runnable(){
        public void run(){
            status.setText(Relay.status);detail.setText(Relay.detail);
            int[] cells=Relay.levels;
            for(int i=0;i<3;i++)meters[i].setText(new String[]{"Left","Right","Case"}[i]+"\n"+(cells[i]<0?"—":(cells[i]&127)+"%"));
            action.setText(Relay.running?"Stop relay":"Start relay");
            action.setBackground(shape(Relay.running?BLUE:MINT));
            ui.postDelayed(this,800);
        }
    };
    public void onStart(){super.onStart();tick.run();}
    public void onStop(){ui.removeCallbacks(tick);super.onStop();}
}
