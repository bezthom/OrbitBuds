package dev.orbit.buds;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import java.util.Arrays;

final class Studio extends View {
    static final int PAPER=0xfff6f4ee, ORANGE=0xffde8964, SOFT=0xffacacae, TILE=0xff171819;
    static final int[] ORDER={0,2,1};
    static final String[] NAMES={"Left","Right","Case"};
    final boolean small;
    final Bitmap sheet;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final Typeface face=Typeface.create("sans-serif-medium",0), mono=Typeface.MONOSPACE;
    int[] cells={-1,-1,-1};
    boolean saved;
    Studio(Context ctx,boolean watch){
        super(ctx);small=watch;
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inSampleSize=watch?2:1;
        sheet=BitmapFactory.decodeResource(getResources(),R.drawable.hardware,opts);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription("Left earbud, charging case and right earbud. Waiting for battery levels.");
    }
    void bind(int[] data,boolean cached){
        if(Arrays.equals(cells,data)&&cached==saved)return;
        cells=data.clone();saved=cached;
        StringBuilder text=new StringBuilder();
        for(int i:ORDER)text.append(NAMES[i]).append(i==2&&saved?" last known ":" ").append(data[i]<0?"unknown":(data[i]&127)+" percent").append(data[i]>127?" charging indicator. ":". ");
        setContentDescription(text);invalidate();
    }
    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w);
        setMeasuredDimension(width,small?MeasureSpec.getSize(h):Math.round(width*0.68f));
    }
    void text(Canvas c,String s,float x,float y,float size,int ink,Typeface font){
        p.setColor(ink);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(font);p.setTextSize(size);c.drawText(s,x,y,p);
    }
    @Override protected void onDraw(Canvas c){
        float u=getWidth()/360f;
        c.scale(u,u);
        if(!small){
            p.setShader(new RadialGradient(180,45,223,0xff202123,0xff141516,Shader.TileMode.CLAMP));
            c.drawRoundRect(0,0,360,244,34,34,p);p.setShader(null);
        }
        for(int slot=0;slot<3;slot++){
            int index=ORDER[slot],b=cells[index],v=b&127;
            float x=180+(slot-1)*(small?108:110);
            drawItem(c,slot,x,small?47:78,small?79:99);
            int color=b<0?SOFT:v<=20?0xffff815f:PAPER;
            boolean old=saved&&index==2;
            String name=old?"Saved":NAMES[index];
            text(c,name,x,small?110:153,small?20:14,SOFT,Typeface.DEFAULT);
            String value=b<0?"—":v+"%";
            float y=small?144:188;
            text(c,value,x-(b>127?6:0),y,small?28:24,color,face);
            if(b>127){
                float at=x-6+p.measureText(value)/2+9;
                Path bolt=new Path();bolt.moveTo(at+3,y-17);bolt.lineTo(at-5,y-7);bolt.lineTo(at,y-7);
                bolt.lineTo(at-2,y);bolt.lineTo(at+6,y-11);bolt.lineTo(at+1,y-11);bolt.close();p.setColor(ORANGE);c.drawPath(bolt,p);
            }
            float top=small?157:207,thick=small?5:3,wide=small?68:66;
            p.setColor(0xff363738);
            c.drawRoundRect(x-wide/2,top,x+wide/2,top+thick,3,3,p);
            if(b>=0&&v>0){
                p.setColor(v<=20?ORANGE:old?0xff929291:0xffc7c7c3);
                c.drawRoundRect(x-wide/2,top,x-wide/2+Math.max(thick,wide*v/100f),top+thick,3,3,p);
            }
        }
    }
    void drawItem(Canvas c,int slot,float x,float y,float size){
        int w=sheet.getWidth(),h=sheet.getHeight();
        Rect r=new Rect(slot*w/3,0,(slot+1)*w/3,h);
        float k=Math.min(size/r.width(),size/r.height());
        float dx=r.width()*k/2,dy=r.height()*k/2;
        p.setColor(Color.WHITE);
        c.drawBitmap(sheet,r,new RectF(x-dx,y-dy,x+dx,y+dy),p);
    }
}
