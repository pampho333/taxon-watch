package org.traveler.therawatch;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Small, consistent line icons; colors follow the active palette. */
final class UiIcon extends Drawable {
 static final int RECORDS=0,TAXA=1,SETTINGS=2,REFRESH=3,ADD=4,SEARCH=5,PHOTO=6,CHEVRON=7;
 private final int kind,color;
 private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 UiIcon(int kind,int color){this.kind=kind;this.color=color;}
 @Override public void draw(Canvas canvas){
  Rect b=getBounds();canvas.save();canvas.translate(b.left,b.top);canvas.scale(b.width()/24f,b.height()/24f);
  paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.65f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
  switch(kind){
   case RECORDS:
    canvas.drawRoundRect(4,3,20,21,2,2,paint);line(canvas,8,8,16,8);line(canvas,8,12,16,12);line(canvas,8,16,13,16);break;
   case TAXA:
    line(canvas,6,5,6,18);line(canvas,6,12,17,12);line(canvas,6,18,17,18);canvas.drawCircle(6,4,2,paint);canvas.drawCircle(19,12,2,paint);canvas.drawCircle(19,18,2,paint);break;
   case SETTINGS:
    line(canvas,4,6,20,6);line(canvas,4,12,20,12);line(canvas,4,18,20,18);
    knob(canvas,9,6);knob(canvas,15,12);knob(canvas,8,18);break;
   case REFRESH:
    canvas.drawArc(4,4,20,20,40,285,false,paint);line(canvas,20,4,20,10);line(canvas,20,10,14,10);break;
   case ADD:line(canvas,12,5,12,19);line(canvas,5,12,19,12);break;
   case SEARCH:canvas.drawCircle(10,10,6,paint);line(canvas,14.5f,14.5f,20,20);break;
   case PHOTO:
    canvas.drawRoundRect(3,4,21,20,2,2,paint);canvas.drawCircle(9,9,1.5f,paint);path(canvas,new float[]{4,18,11,12,15,16,18,13,21,16});break;
   case CHEVRON:path(canvas,new float[]{9,6,15,12,9,18});break;
  }
  canvas.restore();
 }
 private void line(Canvas c,float x,float y,float x2,float y2){c.drawLine(x,y,x2,y2,paint);}
 private void path(Canvas c,float[] points){Path p=new Path();p.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)p.lineTo(points[i],points[i+1]);c.drawPath(p,paint);}
 private void knob(Canvas c,float x,float y){paint.setStrokeWidth(4.5f);line(c,x,y-1.5f,x,y+1.5f);paint.setStrokeWidth(1.65f);}
 @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
 @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
 @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
