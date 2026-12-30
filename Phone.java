package dev.orbit.buds;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import static dev.orbit.buds.Studio.*;

public class Phone extends Activity {
    static final String PERM="android.permission.BLUETOOTH_CONNECT";
    LinearLayout root;
    TextView status,detail,action,tip;
    Studio hero;
    Handler ui=new Handler(Looper.getMainLooper());
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(radius));g.setColor(color);return g;
    }
    void touch(TextView t,int color,int radius,Runnable run){
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(color,radius),null));
        t.setOnClickListener(v->{v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);run.run();});
    }
    TextView add(LinearLayout parent,String text,int size,int tint,int gap){
        TextView t=new TextView(this);t.setText(text);t.setTextSize(size);t.setTextColor(tint);
        t.setTypeface(Typeface.create("sans-serif-medium",0));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);
        parent.addView(t,p);return t;
    }
    void weight(View t){
        LinearLayout.LayoutParams p=(LinearLayout.LayoutParams)t.getLayoutParams();p.width=0;p.weight=1;
    }
    LinearLayout block(LinearLayout parent,boolean horizontal,int gap){
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(horizontal?0:1);row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);parent.addView(row,p);
        return row;
    }
    class Glyph extends View{
        int type;
        Glyph(int i){super(Phone.this);type=i;}
        protected void onDraw(Canvas c){
            c.scale(getWidth()/24f,getHeight()/24f);
            Paint p=new Paint(3);p.setColor(PAPER);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
            if(type==0){
                c.drawArc(3,3,21,21,-4,288,false,p);
                p.setStyle(Paint.Style.FILL);p.setColor(ORANGE);c.drawCircle(19,5,3,p);
            }else if(type==1){
                c.drawRoundRect(5,5,19,19,5,5,p);c.drawLine(9,2,15,2,p);c.drawLine(9,22,15,22,p);
                p.setColor(ORANGE);c.drawLine(12,9,12,12,p);c.drawLine(12,12,15,13,p);
            }else if(type==2){
                Path a=new Path();a.moveTo(5,6);a.lineTo(18,16);a.lineTo(11,22);a.lineTo(11,2);a.lineTo(18,8);a.lineTo(5,18);c.drawPath(a,p);
            }else{
                c.drawCircle(12,12,9,p);c.drawLine(12,11,12,16,p);p.setStrokeWidth(2.4f);c.drawPoint(12,7.6f,p);
            }
        }
    }
    void glyph(LinearLayout parent,int type,int size){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(size),dp(size));p.rightMargin=dp(12);
        parent.addView(new Glyph(type),p);
    }
    TextView option(int icon,String title,String mark){
        LinearLayout row=block(root,true,8);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(Color.TRANSPARENT,20),null));
        row.setPadding(dp(20),dp(15),dp(22),dp(15));row.setMinimumHeight(dp(62));
        glyph(row,icon,20);weight(add(row,title,15,PAPER,0));
        TextView arrow=add(row,mark,22,SOFT,0);arrow.getLayoutParams().width=dp(28);arrow.setGravity(Gravity.END);
        return arrow;
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff080909);scroll.setVerticalScrollBarEnabled(false);
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(19),dp(58),dp(19),dp(52));
        scroll.addView(root);setContentView(scroll);
        LinearLayout header=block(root,true,0);glyph(header,0,20);
        TextView brand=add(header,"Orbit Buds",16,SOFT,0);weight(brand);
        TextView model=add(root,"CMF Buds Pro 2",34,PAPER,31);model.setLetterSpacing(-.04f);
        model.setSingleLine(true);model.setAutoSizeTextTypeUniformWithConfiguration(18,28,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        model.setMinHeight(dp(37));
        status=add(root,"",14,SOFT,6);status.setTypeface(Typeface.DEFAULT);
        hero=new Studio(this,false);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(18);root.addView(hero,hp);
        tip=add(root,"",13,SOFT,9);tip.setGravity(Gravity.CENTER);
        LinearLayout card=block(root,false,16);
        card.setBackground(shape(TILE,24));card.setPadding(dp(20),dp(20),dp(20),dp(18));
        LinearLayout head=block(card,true,0);glyph(head,1,21);weight(add(head,"Watch relay",16,PAPER,0));
        detail=add(card,"",14,SOFT,10);detail.setTypeface(Typeface.DEFAULT);detail.setLineSpacing(dp(2),1);
        action=add(head,"",14,Color.BLACK,0);action.getLayoutParams().width=dp(88);action.setMinHeight(dp(48));action.setGravity(Gravity.CENTER);
        TextView settings=option(2,"Bluetooth settings","›");
        ((View)settings.getParent()).setOnClickListener(v->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        TextView guide=option(3,"Setup and battery help","+");
        TextView content=add(root,"Pair the buds with this phone and allow Nearby devices. Start the relay, then open Orbit Buds on your connected watch. Audio stays on the phone.\n\nTo check the case, put one bud inside, leave the lid open and tap Refresh on the watch. Saved shows the last known reading for up to six hours. A dash means no reading.\n\nRestart the relay after a reboot. If the connection fails, note the code and restart the relay.",15,SOFT,12);
        content.setLineSpacing(dp(3),1);content.setTypeface(Typeface.DEFAULT);content.setPadding(dp(16),0,dp(16),dp(12));
        content.setVisibility(View.GONE);
        ((View)guide.getParent()).setOnClickListener(v->{
            boolean expand=content.getVisibility()==View.GONE;
            content.setVisibility(expand?View.VISIBLE:View.GONE);guide.setText(expand?"−":"+");
            if(expand)scroll.post(()->scroll.smoothScrollTo(0,root.getHeight()));
        });
    }
    void toggle(){
        if(Relay.running)stopService(new Intent(this,Relay.class));
        else if(checkSelfPermission(PERM)!=0)
            requestPermissions(Build.VERSION.SDK_INT>=33?new String[]{PERM,"android.permission.POST_NOTIFICATIONS"}:new String[]{PERM},1);
        else start();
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
    Boolean running;
    final Runnable tick=new Runnable(){
        public void run(){
            boolean on=Relay.running;
            if(running==null||running!=on){
                running=on;action.setText(on?"Stop":"Start");
                action.setContentDescription(on?"Stop relay":"Start relay");action.setTextColor(on?PAPER:0xff161616);
                touch(action,on?0xff2b2c2d:0xffdededc,28,Phone.this::toggle);
            }
            status.setText(Relay.status);
            status.setTextColor(SOFT);
            detail.setText("Connected".equals(Relay.status)?"Connected to your watch":Relay.detail);
            int[] l=Relay.levels;
            hero.bind(l,Relay.savedCase);
            tip.setVisibility(on&&(Relay.savedCase||l[2]<0)&& (l[0]>=0||l[1]>=0)?View.VISIBLE:View.GONE);
            tip.setText(Relay.savedCase?"Saved case level · Last known reading":"Open the case with one earbud inside to check it.");
            ui.postDelayed(this,800);
        }
    };
    public void onStart(){super.onStart();tick.run();}
    public void onStop(){ui.removeCallbacks(tick);super.onStop();}
}
