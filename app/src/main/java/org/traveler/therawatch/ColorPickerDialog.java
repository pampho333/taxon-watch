package org.traveler.therawatch;

import android.app.*;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

/** A local, native HSV picker. Nothing is persisted until Save is pressed. */
final class ColorPickerDialog {
 interface Listener {void onColor(int color);}
 private final Activity activity;
 private final Appearance theme;
 private final int original;
 private final Listener listener;
 private final float[] hsv=new float[3];
 private int selected;
 private boolean updating;
 private EditText hex;
 private ColorField field;
 private SeekBar hue,saturation,brightness;
 private TextView hueLabel,saturationLabel,brightnessLabel;
 private View preview;
 private final View[] presets=new View[TaxonColors.PALETTE.length];

 static void show(Activity activity,Appearance theme,int color,Listener listener){new ColorPickerDialog(activity,theme,color,listener).show();}
 private ColorPickerDialog(Activity activity,Appearance theme,int color,Listener listener){
  this.activity=activity;this.theme=theme;this.original=color;this.selected=color;this.listener=listener;Color.colorToHSV(color,hsv);
 }
 private int dp(float value){return Math.round(value*activity.getResources().getDisplayMetrics().density);}
 private LinearLayout column(){LinearLayout v=new LinearLayout(activity);v.setOrientation(LinearLayout.VERTICAL);return v;}
 private LinearLayout.LayoutParams params(int w,int h){return new LinearLayout.LayoutParams(w,h);}
 private void gap(LinearLayout layout,int height){layout.addView(new View(activity),params(1,dp(height)));}
 private TextView label(String title){TextView view=new TextView(activity);view.setText(title);view.setTextSize(13);view.setTextColor(theme.ink);return view;}
 private GradientDrawable box(int color,int border,int radius){GradientDrawable drawable=new GradientDrawable();drawable.setColor(color);drawable.setCornerRadius(dp(radius));drawable.setStroke(dp(1),border);return drawable;}
 private void hideKeyboard(){hex.clearFocus();((InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(hex.getWindowToken(),0);}

 private void show(){
  LinearLayout body=column();body.setPadding(dp(20),dp(8),dp(20),dp(16));
  TextView help=label(L.s(R.string.color_help));help.setTextColor(theme.muted);body.addView(help);gap(body,12);
  LinearLayout compare=new LinearLayout(activity);compare.setOrientation(LinearLayout.HORIZONTAL);
  for(int i=0;i<2;i++){
   LinearLayout sample=column();sample.addView(label(L.s(i==0?R.string.color_original:R.string.color_selected)));gap(sample,5);
   View swatch=new View(activity);swatch.setBackground(box(original,theme.outline,6));sample.addView(swatch,params(-1,dp(30)));sample.setMinimumHeight(dp(52));
   LinearLayout.LayoutParams p=params(0,-2);p.weight=1;if(i==1)p.leftMargin=dp(12);compare.addView(sample,p);
   if(i==0){sample.setContentDescription(L.s(R.string.color_restore));sample.setFocusable(true);sample.setClickable(true);sample.setOnClickListener(v->{hideKeyboard();setColor(original);});}
   else preview=swatch;
  }
  body.addView(compare);gap(body,12);
  field=new ColorField(activity);field.onStart=this::hideKeyboard;field.onChange=(sat,value)->{hsv[1]=sat;hsv[2]=value;changed();};
  body.addView(field,params(-1,dp(176)));
  hueLabel=label("");body.addView(hueLabel);hue=slider(360,0);body.addView(hue,params(-1,dp(48)));
  // The visible rainbow track keeps the full hue range clear even at low saturation.
  GradientDrawable rainbow=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED});rainbow.setCornerRadius(dp(6));rainbow.setSize(dp(200),dp(12));
  hue.setProgressTintList(null);hue.setProgressBackgroundTintList(null);hue.setProgressDrawable(rainbow);hue.setSplitTrack(false);
  Button precise=new Button(activity);precise.setAllCaps(false);precise.setText(L.s(R.string.color_precise));precise.setTextColor(theme.ink);precise.setTextSize(13);precise.setMinHeight(dp(48));precise.setBackground(box(theme.surface,theme.outline,8));body.addView(precise,params(-1,-2));
  LinearLayout details=column();details.setVisibility(View.GONE);
  saturationLabel=label("");details.addView(saturationLabel);saturation=slider(100,1);details.addView(saturation,params(-1,dp(48)));
  brightnessLabel=label("");details.addView(brightnessLabel);brightness=slider(100,2);details.addView(brightness,params(-1,dp(48)));
  body.addView(details);precise.setOnClickListener(v->{boolean open=details.getVisibility()!=View.VISIBLE;details.setVisibility(open?View.VISIBLE:View.GONE);precise.setText(L.s(open?R.string.color_precise_hide:R.string.color_precise));});
  gap(body,12);body.addView(label(L.s(R.string.hex_color)));
  hex=new EditText(activity);hex.setSingleLine();hex.setTextSize(16);hex.setTextColor(theme.ink);hex.setHintTextColor(theme.muted);hex.setHint("#74AC00");hex.setContentDescription(L.s(R.string.hex_color));hex.setSelectAllOnFocus(true);
  hex.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);hex.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);body.addView(hex,params(-1,dp(48)));
  hex.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE){hideKeyboard();return true;}return false;});
  hex.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void afterTextChanged(Editable e){}public void onTextChanged(CharSequence value,int start,int before,int count){
   if(updating)return;
   try{acceptColor(TaxonColors.parse(value.toString()));refresh(false);hex.setError(null);}catch(IllegalArgumentException ignored){/* Keep partial input editable; Save validates it. */}
  }});
  gap(body,10);body.addView(label(L.s(R.string.color_presets)));
  for(int rowIndex=0;rowIndex<2;rowIndex++){
   LinearLayout row=new LinearLayout(activity);
   for(int col=0;col<5;col++){
    int index=rowIndex*5+col,color=TaxonColors.PALETTE[index];FrameLayout option=new FrameLayout(activity);option.setFocusable(true);option.setClickable(true);
    View swatch=new View(activity);swatch.setBackground(box(color,theme.outline,16));option.addView(swatch,new FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER));
    LinearLayout.LayoutParams p=params(0,dp(48));p.weight=1;row.addView(option,p);presets[index]=option;option.setOnClickListener(v->{hideKeyboard();setColor(color);});
   }
   body.addView(row,params(-1,-2));
  }
  refresh(true);
  ScrollView scroll=new ScrollView(activity);scroll.setFillViewport(false);scroll.addView(body);
  AlertDialog dialog=new AlertDialog.Builder(activity).setTitle(L.s(R.string.taxon_color)).setView(scroll).setNegativeButton(L.s(R.string.cancel),null).setPositiveButton(L.s(R.string.save_color),null).create();
  dialog.setOnShowListener(d->{dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
   try{int color=TaxonColors.parse(hex.getText().toString());listener.onColor(color);dialog.dismiss();}catch(IllegalArgumentException e){hex.setError(L.s(R.string.invalid_color));hex.requestFocus();scroll.smoothScrollTo(0,hex.getTop());}
  });});
  body.setFocusableInTouchMode(true);body.requestFocus();dialog.show();
 }
 private SeekBar slider(int max,int channel){
  SeekBar slider=new SeekBar(activity);slider.setMax(max);slider.setKeyProgressIncrement(1);slider.setThumbTintList(ColorStateList.valueOf(theme.ink));slider.setProgressTintList(ColorStateList.valueOf(theme.primary));
  slider.setContentDescription(L.s(channel==0?R.string.color_hue:channel==1?R.string.color_saturation:R.string.color_brightness));
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onStartTrackingTouch(SeekBar view){hideKeyboard();view.getParent().requestDisallowInterceptTouchEvent(true);}
   public void onStopTrackingTouch(SeekBar view){view.getParent().requestDisallowInterceptTouchEvent(false);}
   public void onProgressChanged(SeekBar view,int progress,boolean fromUser){if(fromUser&&!updating){hsv[channel]=channel==0?progress:progress/100f;changed();}}
  });return slider;
 }
 private void changed(){selected=Color.HSVToColor(hsv);refresh(true);}
 private void setColor(int color){acceptColor(color);refresh(true);}
 private void acceptColor(int color){
  float[] incoming=new float[3];Color.colorToHSV(color,incoming);
  // Achromatic colors have no defined hue. Retain it so moving back from black/gray is predictable.
  if(incoming[1]>0)hsv[0]=incoming[0];if(incoming[2]>0)hsv[1]=incoming[1];hsv[2]=incoming[2];selected=color;
 }
 private void refresh(boolean writeHex){
  updating=true;
  try{
   preview.setBackground(box(selected,theme.outline,6));preview.setContentDescription(L.s(R.string.color_selected)+" "+TaxonColors.hex(selected));field.setHSV(hsv);
   hue.setProgress(Math.round(hsv[0]));saturation.setProgress(Math.round(hsv[1]*100));brightness.setProgress(Math.round(hsv[2]*100));
   hueLabel.setText(L.s(R.string.color_hue)+"  "+Math.round(hsv[0])+"°");saturationLabel.setText(L.s(R.string.color_saturation)+"  "+Math.round(hsv[1]*100)+"%");brightnessLabel.setText(L.s(R.string.color_brightness)+"  "+Math.round(hsv[2]*100)+"%");
   if(writeHex){hex.setText(TaxonColors.hex(selected));hex.setError(null);}
   for(int i=0;i<presets.length;i++)if(presets[i]!=null){boolean active=selected==TaxonColors.PALETTE[i];presets[i].setSelected(active);presets[i].setBackground(box(theme.surface,active?theme.ink:Color.TRANSPARENT,8));presets[i].setContentDescription(L.s(R.string.select_color,TaxonColors.hex(TaxonColors.PALETTE[i]))+(active?L.s(R.string.selected_suffix):""));}
  }finally{updating=false;}
 }

 private static final class ColorField extends View {
  interface Change {void changed(float saturation,float value);}
  Change onChange;Runnable onStart;
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final RectF area=new RectF();
  private final float density;
  private float hue=-1,saturation,value;
  private Shader horizontal,vertical;
  private int pointer=-1;
  ColorField(Context context){super(context);density=getResources().getDisplayMetrics().density;setClickable(true);
   // Equivalent native sliders in the same dialog expose both axes to accessibility services.
   setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }
  void setHSV(float[] hsv){boolean rebuild=hue!=hsv[0];hue=hsv[0];saturation=hsv[1];value=hsv[2];if(rebuild)shaders();invalidate();}
  @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){float inset=10*density;area.set(inset,inset,Math.max(inset+1,w-inset),Math.max(inset+1,h-inset));shaders();}
  private void shaders(){if(area.width()<=0||area.height()<=0)return;horizontal=new LinearGradient(area.left,area.top,area.right,area.top,Color.WHITE,Color.HSVToColor(new float[]{Math.max(hue,0),1,1}),Shader.TileMode.CLAMP);vertical=new LinearGradient(area.left,area.top,area.left,area.bottom,Color.TRANSPARENT,Color.BLACK,Shader.TileMode.CLAMP);}
  @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);if(horizontal==null)return;paint.setStyle(Paint.Style.FILL);paint.setShader(horizontal);canvas.drawRect(area,paint);paint.setShader(vertical);canvas.drawRect(area,paint);paint.setShader(null);
   float x=area.left+saturation*area.width(),y=area.top+(1-value)*area.height();paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4*density);paint.setColor(Color.BLACK);canvas.drawCircle(x,y,7*density,paint);paint.setStrokeWidth(2*density);paint.setColor(Color.WHITE);canvas.drawCircle(x,y,7*density,paint);paint.setStyle(Paint.Style.FILL);
  }
  private void select(MotionEvent event,int index){if(index<0)return;float x=Math.max(0,Math.min(1,(event.getX(index)-area.left)/area.width()));float y=Math.max(0,Math.min(1,(event.getY(index)-area.top)/area.height()));if(onChange!=null)onChange.changed(x,1-y);}
  @Override public boolean onTouchEvent(MotionEvent event){if(!isEnabled())return false;switch(event.getActionMasked()){
   case MotionEvent.ACTION_DOWN:pointer=event.getPointerId(0);getParent().requestDisallowInterceptTouchEvent(true);if(onStart!=null)onStart.run();select(event,0);return true;
   case MotionEvent.ACTION_MOVE:select(event,event.findPointerIndex(pointer));return true;
   case MotionEvent.ACTION_POINTER_UP:if(event.getPointerId(event.getActionIndex())==pointer){int next=event.getActionIndex()==0?1:0;pointer=event.getPointerId(next);select(event,next);}return true;
   case MotionEvent.ACTION_UP:select(event,event.findPointerIndex(pointer));pointer=-1;getParent().requestDisallowInterceptTouchEvent(false);performClick();return true;
   case MotionEvent.ACTION_CANCEL:pointer=-1;getParent().requestDisallowInterceptTouchEvent(false);return true;
   default:return true;
  }}
  @Override public boolean performClick(){super.performClick();return true;}
 }
}
