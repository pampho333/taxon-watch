package org.traveler.therawatch;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
 @Override protected void attachBaseContext(Context base){super.attachBaseContext(L.wrap(base));}
 private Appearance colors;
 private Store store;
 private final ExecutorService work=Executors.newSingleThreadExecutor(), images=Executors.newFixedThreadPool(3), taxaWork=Executors.newSingleThreadExecutor(),updateWork=Executors.newSingleThreadExecutor();
 private final android.util.LruCache<String,Bitmap> cache=new android.util.LruCache<String,Bitmap>(6*1024*1024){@Override protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 private LinearLayout root,content,list,nav;
 private View bottomInset;
 private ScrollView scroll;
 private ImageButton headerAction;
 private TextView feedStatus,feedDetail,scopeText,errorText,permissionText;
 private Button allTab,newTab,latestTab,groupTab;
 private boolean grouped=false;
 private final Set<String> collapsedTaxa=new HashSet<>();
 private int page=0;
 private boolean busy=false,refreshPending=false,onlyNew=false,registered=false,resumed=false;
 private String search="";
 private final int[] scrollPositions=new int[3];
 private volatile int generation=0;
 private final BroadcastReceiver updates=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){reload();}};

 @Override public void onCreate(Bundle saved){
  colors=new Appearance(Appearance.isDark(this));
  setTheme(colors.dark?R.style.AppThemeDark:R.style.AppThemeLight);
  super.onCreate(saved);
  if(saved!=null){
   page=Math.max(0,Math.min(2,saved.getInt("page",0)));
   onlyNew=saved.getBoolean("onlyNew",false);search=saved.getString("search","");
   int[] positions=saved.getIntArray("scrolls");if(positions!=null&&positions.length==3)System.arraycopy(positions,0,scrollPositions,0,3);
  }
  grouped=getPreferences(MODE_PRIVATE).getBoolean("group_taxa",false);
  collapsedTaxa.addAll(getPreferences(MODE_PRIVATE).getStringSet("collapsed_taxa",Collections.emptySet()));
  store=new Store(this);Alerts.channel(this);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(updates,new IntentFilter(Engine.UPDATED),Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(updates,new IntentFilter(Engine.UPDATED));
  registered=true;
  try{Scheduler.ensure(this,false);}catch(Exception e){store.error(e.getMessage());}
  build();
  if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->{if(page!=0)selectPage(0);else finish();});
  if(store.needsBaseline())refresh(false);
 }
 @Override protected void onResume(){super.onResume();resumed=true;if(colors!=null&&colors.dark!=Appearance.isDark(this)){recreate();return;}if(store!=null){reload();checkUpdates(false);}}
 @Override protected void onPause(){resumed=false;super.onPause();}
 @Override protected void onSaveInstanceState(Bundle out){
  if(scroll!=null)scrollPositions[page]=scroll.getScrollY();
  out.putInt("page",page);out.putBoolean("onlyNew",onlyNew);out.putString("search",search);out.putIntArray("scrolls",scrollPositions);
  super.onSaveInstanceState(out);
 }
 @Override protected void onDestroy(){if(registered)unregisterReceiver(updates);work.shutdown();updateWork.shutdown();taxaWork.shutdownNow();images.shutdownNow();if(store!=null)store.close();super.onDestroy();}
 @Override public void onBackPressed(){if(page!=0){selectPage(0);return;}super.onBackPressed();}

 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w,h);}
 private LinearLayout vertical(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
 private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
 private void gap(LinearLayout v,int height){v.addView(new View(this),lp(1,dp(height)));}
 private void weight(LinearLayout parent,View child){LinearLayout.LayoutParams p=lp(0,-2);p.weight=1;parent.addView(child,p);}
 private GradientDrawable shape(int fill,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private Drawable touch(int fill,int border,int radius){return new RippleDrawable(ColorStateList.valueOf(colors.dark?0x33ffffff:0x18000000),shape(fill,border,radius),shape(Color.WHITE,0,radius));}
 private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);t.setLineSpacing(dp(3),1);if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
 private TextView scientific(String name,int size,String rank){TextView t=text(name,size,colors.ink,true);if(Arrays.asList("genus","species","subspecies").contains(rank))t.setTypeface(Typeface.create("serif",Typeface.ITALIC));return t;}
 private Button button(String label,boolean primary){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(primary?colors.onPrimary:colors.ink);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(15),dp(10),dp(15),dp(10));b.setStateListAnimator(null);b.setBackground(touch(primary?colors.primary:colors.surface,primary?0:colors.outline,8));return b;}
 private ImageButton iconButton(int kind,String description){ImageButton b=new ImageButton(this);b.setImageDrawable(new UiIcon(kind,colors.accentText));b.setContentDescription(description);b.setPadding(dp(12),dp(12),dp(12),dp(12));b.setBackground(touch(Color.TRANSPARENT,0,8));return b;}
 private void divider(LinearLayout parent){View line=new View(this);line.setBackgroundColor(colors.divider);parent.addView(line,lp(-1,dp(1)));}
 private TextView section(String label){TextView t=text(label,13,colors.muted,true);t.setPadding(0,dp(26),0,dp(10));content.addView(t);return t;}
 private void heading(String title,String subtitle){content.addView(text(title,28,colors.ink,true));gap(content,8);content.addView(text(subtitle,13,colors.muted,false));gap(content,22);}

 private void build(){
  root=vertical();root.setBackgroundColor(colors.background);setContentView(root);applySystemBars();
  LinearLayout bar=row();bar.setPadding(dp(20),dp(10),dp(12),dp(10));bar.setMinimumHeight(dp(70));
  LinearLayout brand=vertical();brand.addView(text("Taxon Watch",21,colors.ink,true));gap(brand,4);brand.addView(text(L.s(R.string.subtitle),11,colors.muted,false));weight(bar,brand);
  headerAction=iconButton(UiIcon.REFRESH,L.s(R.string.refresh_accessible));bar.addView(headerAction,lp(dp(48),dp(48)));root.addView(bar,lp(-1,-2));divider(root);
  scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
  LinearLayout.LayoutParams sp=lp(-1,0);sp.weight=1;root.addView(scroll,sp);
  content=vertical();content.setPadding(dp(20),dp(25),dp(20),dp(24));scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
  divider(root);nav=row();nav.setBaselineAligned(false);nav.setBackgroundColor(colors.surface);nav.setPadding(dp(6),dp(4),dp(6),dp(4));root.addView(nav,lp(-1,-2));
  bottomInset=new View(this);bottomInset.setBackgroundColor(colors.surface);root.addView(bottomInset,lp(-1,0));
  root.setOnApplyWindowInsetsListener((v,insets)->{
   v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),0);
   int bottom=insets.getSystemWindowInsetBottom();
   if(bottomInset.getLayoutParams().height!=bottom){bottomInset.setLayoutParams(lp(-1,bottom));}
   return insets;
  });
  root.requestApplyInsets();
  renderPage();
 }
 private void selectPage(int target){
  if(page==target)return;
  scrollPositions[page]=scroll.getScrollY();
  ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
  page=target;renderPage();
 }
 private void renderPage(){
  generation++;content.removeAllViews();list=null;scopeText=null;
  headerAction.setVisibility(page==2?View.GONE:View.VISIBLE);
  headerAction.setImageDrawable(new UiIcon(page==1?UiIcon.ADD:UiIcon.REFRESH,colors.accentText));
  headerAction.setContentDescription(page==1?L.s(R.string.add_taxa_accessible):L.s(R.string.refresh_accessible));
  headerAction.setEnabled(page==1||!busy);headerAction.setAlpha(page==0&&busy?.4f:1f);
  headerAction.setOnClickListener(v->{if(page==1)taxonPicker();else refresh(true);});
  if(page==0)buildFeed();else if(page==1)buildTaxa();else buildSettings();
  renderNavigation();
  int current=page,y=scrollPositions[page];scroll.post(()->{if(page==current)scroll.scrollTo(0,y);});
 }
 private void renderNavigation(){
  nav.removeAllViews();String[] labels={L.s(R.string.records),L.s(R.string.taxa),L.s(R.string.settings)};
  for(int i=0;i<3;i++){
   final int target=i;boolean selected=page==i;
   LinearLayout item=vertical();item.setGravity(Gravity.CENTER);item.setMinimumHeight(dp(72));item.setPadding(dp(5),dp(6),dp(5),dp(6));
   item.setBackground(touch(Color.TRANSPARENT,0,8));item.setFocusable(true);item.setClickable(true);item.setSelected(selected);item.setContentDescription(labels[i]+(selected?L.s(R.string.selected_suffix):""));
   FrameLayout iconSlot=new FrameLayout(this);iconSlot.setBackground(shape(selected?colors.primary:Color.TRANSPARENT,0,17));
   ImageView icon=new ImageView(this);icon.setImageDrawable(new UiIcon(i,selected?colors.onPrimary:colors.muted));
   iconSlot.addView(icon,new FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));
   LinearLayout.LayoutParams iconParams=lp(dp(64),dp(34));iconParams.gravity=Gravity.CENTER_HORIZONTAL;item.addView(iconSlot,iconParams);gap(item,5);
   // A vertical LinearLayout gives labels MATCH_PARENT width; center the text itself.
   TextView label=text(labels[i],13,selected?colors.accentText:colors.muted,selected);
   label.setGravity(Gravity.CENTER);label.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);label.setSingleLine();
   item.addView(label,lp(-1,-2));
   item.setOnClickListener(v->selectPage(target));LinearLayout.LayoutParams p=lp(0,-2);p.weight=1;nav.addView(item,p);
  }
 }
 private void buildFeed(){
  heading(L.s(R.string.observations),L.s(R.string.feed_description));
  LinearLayout status=vertical();status.setPadding(dp(14),dp(12),dp(14),dp(12));status.setBackground(touch(colors.secondary,0,8));
  feedStatus=text("",14,colors.ink,true);feedDetail=text("",12,colors.muted,false);status.addView(feedStatus);gap(status,5);status.addView(feedDetail);
  status.setOnClickListener(v->selectPage(2));status.setFocusable(true);content.addView(status,lp(-1,-2));gap(content,10);
  permissionText=text(L.s(R.string.permission_banner),13,colors.ink,false);permissionText.setPadding(dp(12),dp(12),dp(12),dp(12));permissionText.setBackground(touch(colors.secondary,0,8));permissionText.setOnClickListener(v->requestNotification());content.addView(permissionText,lp(-1,-2));
  errorText=text("",13,colors.error,false);errorText.setPadding(dp(12),dp(12),dp(12),dp(12));errorText.setBackground(shape(colors.errorSurface,0,8));LinearLayout.LayoutParams ep=lp(-1,-2);ep.topMargin=dp(8);content.addView(errorText,ep);gap(content,15);
  LinearLayout tabs=row();allTab=button(L.s(R.string.all),true);newTab=button(L.s(R.string.unread),false);LinearLayout.LayoutParams a=lp(0,-2);a.weight=1;tabs.addView(allTab,a);LinearLayout.LayoutParams b=lp(0,-2);b.weight=1;b.leftMargin=dp(8);tabs.addView(newTab,b);content.addView(tabs,lp(-1,-2));
  allTab.setOnClickListener(v->{onlyNew=false;updateFeedHeader();renderList();});newTab.setOnClickListener(v->{onlyNew=true;updateFeedHeader();renderList();});gap(content,14);
  LinearLayout query=row();query.setBackground(shape(colors.surface,colors.outline,8));query.setPadding(dp(12),0,dp(10),0);
  ImageView magnifier=new ImageView(this);magnifier.setImageDrawable(new UiIcon(UiIcon.SEARCH,colors.muted));query.addView(magnifier,lp(dp(20),dp(20)));
  EditText input=new EditText(this);input.setTextSize(14);input.setTextColor(colors.ink);input.setHintTextColor(colors.muted);input.setHint(L.s(R.string.search_records_hint));input.setContentDescription(L.s(R.string.search_records_accessible));input.setSingleLine();input.setBackgroundColor(Color.TRANSPARENT);input.setPadding(dp(9),dp(12),0,dp(12));input.setText(search);weight(query,input);query.setMinimumHeight(dp(50));content.addView(query,lp(-1,-2));
  input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){search=s.toString();renderList();}public void afterTextChanged(Editable e){}});
  gap(content,12);LinearLayout ordering=row();latestTab=button(L.s(R.string.latest_first),!grouped);groupTab=button(L.s(R.string.group_by_taxon),grouped);
  LinearLayout.LayoutParams latest=lp(0,-2);latest.weight=1;ordering.addView(latestTab,latest);LinearLayout.LayoutParams groups=lp(0,-2);groups.weight=1;groups.leftMargin=dp(8);ordering.addView(groupTab,groups);content.addView(ordering,lp(-1,-2));
  latestTab.setOnClickListener(v->setGrouping(false));groupTab.setOnClickListener(v->setGrouping(true));
  gap(content,10);LinearLayout summary=row();scopeText=text("",12,colors.muted,false);weight(summary,scopeText);Button read=button(L.s(R.string.mark_read),false);read.setBackground(touch(Color.TRANSPARENT,0,6));read.setTextSize(12);read.setPadding(dp(10),dp(10),0,dp(10));read.setOnClickListener(v->{store.readAll();reload();});summary.addView(read,lp(-2,-2));content.addView(summary);divider(content);
  list=vertical();content.addView(list,lp(-1,-2));updateFeedHeader();renderList();
 }
 private void updateFeedHeader(){
  if(page!=0||feedStatus==null)return;
  Store.State s=store.state();int count=store.watches().size();
  feedStatus.setText(busy?L.s(R.string.checking):(s.enabled?L.s(R.string.monitor_on):L.s(R.string.monitor_off))+"  ·  "+L.s(R.string.taxa_count,count));
  feedDetail.setText(L.country(s)+"  ·  "+(s.enabled?L.s(R.string.every_minutes,s.interval)+"  ·  ":"")+L.s(R.string.last_checked,date(s.lastCheck)));
  permissionText.setVisibility(Alerts.allowed(this)?View.GONE:View.VISIBLE);
  errorText.setText(s.recoveryPending?L.s(R.string.waiting_connection):L.storedError(s.error));errorText.setVisibility(!s.recoveryPending&&s.error.isEmpty()?View.GONE:View.VISIBLE);
  allTab.setText(L.s(R.string.all));newTab.setText(L.s(R.string.unread_count,store.unread()));
  tabStyle(allTab,!onlyNew);tabStyle(newTab,onlyNew);
  headerAction.setEnabled(!busy);headerAction.setAlpha(busy?.4f:1f);headerAction.setContentDescription(busy?L.s(R.string.checking_accessible):L.s(R.string.refresh_accessible));
 }
 private void tabStyle(Button b,boolean selected){b.setTextColor(selected?colors.onPrimary:colors.ink);b.setBackground(touch(selected?colors.primary:colors.surface,selected?0:colors.outline,8));}
 private void renderList(){
  if(list==null||page!=0||isDestroyed())return;
  generation++;int gen=generation;list.removeAllViews();List<JSONObject> rows=store.list(onlyNew,search);
  scopeText.setText(L.s(R.string.record_count,rows.size()));
  if(rows.isEmpty()){
   LinearLayout empty=vertical();empty.setPadding(0,dp(34),0,dp(30));
   String title=busy?L.s(R.string.loading):!search.isEmpty()?L.s(R.string.no_search_results):onlyNew?L.s(R.string.all_read):L.s(R.string.no_records);
   empty.addView(text(title,19,colors.ink,true));gap(empty,10);
   empty.addView(text(!search.isEmpty()?L.s(R.string.try_another_query):onlyNew?L.s(R.string.new_records_hint):L.s(R.string.empty_hint),14,colors.muted,false));
   gap(empty,18);Button action=button(store.watches().isEmpty()?L.s(R.string.add_taxon):L.s(R.string.check_now),true);action.setEnabled(!busy);action.setOnClickListener(v->{if(store.watches().isEmpty())taxonPicker();else refresh(true);});empty.addView(action,lp(-2,-2));list.addView(empty);return;
  }
  List<Store.Watch> watches=store.watches();
  if(grouped){
   list.addView(text(L.s(R.string.grouping_help),12,colors.muted,false));gap(list,10);
   LinearLayout actions=row();Button collapse=button(L.s(R.string.collapse_all),false),expand=button(L.s(R.string.expand_all),false);
   LinearLayout.LayoutParams cp=lp(0,-2);cp.weight=1;actions.addView(collapse,cp);LinearLayout.LayoutParams ep=lp(0,-2);ep.weight=1;ep.leftMargin=dp(8);actions.addView(expand,ep);list.addView(actions,lp(-1,-2));
   collapse.setOnClickListener(v->collapseAll(true));expand.setOnClickListener(v->collapseAll(false));
   // Group all candidates before limiting each group, so a busy taxon cannot hide the next one.
   Map<Long,List<JSONObject>> groups=FeedGroups.group(watches,rows,record->matches(record,watches));
   for(Store.Watch watch:watches)addTaxonGroup(watch,groups.get(watch.key),watches,gen);
   gap(list,18);list.addView(text(L.s(R.string.photo_source),11,colors.muted,false));
  }else{
   int limit=Math.min(rows.size(),80);for(int i=0;i<limit;i++){JSONObject record=rows.get(i);list.addView(observationRow(record,matches(record,watches),gen),lp(-1,-2));divider(list);}
   gap(list,18);list.addView(text(rows.size()>limit?L.s(R.string.recent_limit):L.s(R.string.photo_source),11,colors.muted,false));
  }
 }
 private View observationRow(JSONObject o,List<Store.Watch> members,int gen){
   boolean fresh=o.optBoolean("unread");
   LinearLayout record=vertical();record.setPadding(0,dp(18),0,dp(16));record.setBackground(touch(Color.TRANSPARENT,0,6));record.setFocusable(true);record.setOnClickListener(v->openObservation(o.optLong("id")));
   for(Store.Watch match:members){record.addView(taxonLabel(match,false));gap(record,7);}
   LinearLayout top=row();top.setGravity(Gravity.TOP);
   FrameLayout photoBox=new FrameLayout(this);photoBox.setBackground(shape(colors.placeholder,0,8));photoBox.setClipToOutline(true);
   ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER);image.setImageDrawable(new UiIcon(UiIcon.PHOTO,colors.muted));image.setPadding(dp(27),dp(27),dp(27),dp(27));image.setContentDescription(L.s(R.string.observation_photo,L.name(o)));
   photoBox.addView(image,new FrameLayout.LayoutParams(-1,-1));top.addView(photoBox,lp(dp(88),dp(100)));
   String photo=o.optString("photo");if(!photo.isEmpty()){image.setImageDrawable(null);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setPadding(0,0,0,0);loadPhoto(photo,image,gen);}
   LinearLayout words=vertical();LinearLayout.LayoutParams wp=lp(0,-2);wp.weight=1;wp.leftMargin=dp(14);top.addView(words,wp);
   if(fresh){TextView badge=text(L.s(R.string.new_record),11,colors.fresh,true);words.addView(badge);gap(words,5);}
   words.addView(scientific(L.name(o),19,o.optString("rank")));gap(words,7);
   TextView place=text(L.place(o),13,colors.muted,false);place.setMaxLines(3);place.setEllipsize(TextUtils.TruncateAt.END);words.addView(place);gap(words,7);
   TextView observer=text("@"+o.optString("observer"),12,colors.muted,false);observer.setMaxLines(1);observer.setEllipsize(TextUtils.TruncateAt.END);words.addView(observer);record.addView(top);gap(record,12);
   record.addView(text(L.s(R.string.record_dates,date(Policy.timestamp(o.optString("created"))),L.observed(o)),11,colors.muted,false));gap(record,5);
   String grade=o.optString("grade");grade="research".equals(grade)?L.s(R.string.research_grade):"needs_id".equals(grade)?L.s(R.string.needs_id):L.s(R.string.casual_grade);
   record.addView(text(grade+(o.optBoolean("captive")?L.s(R.string.captive_suffix):"")+(o.optBoolean("obscured")?L.s(R.string.obscured_suffix):"")+L.s(R.string.view_observation_suffix),11,colors.muted,false));
   if(!o.optString("credit").isEmpty()){gap(record,6);TextView credit=text(o.optString("credit"),11,colors.muted,false);record.addView(credit);}
   return record;
 }
 private void saveCollapsed(){getPreferences(MODE_PRIVATE).edit().putStringSet("collapsed_taxa",new HashSet<>(collapsedTaxa)).apply();}
 private void collapseAll(boolean collapse){
  for(Store.Watch watch:store.watches()){String key=String.valueOf(watch.taxonId);if(collapse)collapsedTaxa.add(key);else collapsedTaxa.remove(key);}
  saveCollapsed();renderList();
 }
 private void addTaxonGroup(Store.Watch watch,List<JSONObject> records,List<Store.Watch> watches,int gen){
  String key=String.valueOf(watch.taxonId);gap(list,16);
  LinearLayout header=row();header.setMinimumHeight(dp(64));header.setPadding(dp(12),dp(12),dp(12),dp(12));header.setBackground(touch(colors.secondary,0,8));header.setFocusable(true);header.setClickable(true);
  LinearLayout names=vertical();names.addView(taxonLabel(watch,true));gap(names,6);int unread=0;for(JSONObject record:records)if(record.optBoolean("unread"))unread++;
  names.addView(text(L.s(R.string.group_count,records.size(),unread),12,colors.muted,false));weight(header,names);
  TextView action=text("",12,colors.muted,false);action.setPadding(dp(10),0,dp(6),0);header.addView(action,lp(-2,-2));
  ImageView arrow=new ImageView(this);arrow.setImageDrawable(new UiIcon(UiIcon.CHEVRON,colors.muted));header.addView(arrow,lp(dp(20),dp(20)));
  // Expose one button with its action, rather than several separate child labels.
  names.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);action.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  header.setAccessibilityDelegate(new View.AccessibilityDelegate(){@Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(Button.class.getName());}});
  list.addView(header,lp(-1,-2));LinearLayout body=vertical();list.addView(body,lp(-1,-2));final boolean[] built={false};
  Runnable update=()->{
   boolean open=!collapsedTaxa.contains(key);action.setText(L.s(open?R.string.collapse_group:R.string.expand_group));arrow.setRotation(open?90:0);
   header.setContentDescription(L.s(open?R.string.collapse_taxon_accessible:R.string.expand_taxon_accessible,watch.name,records.size()));
   if(Build.VERSION.SDK_INT>=30)header.setStateDescription(L.s(open?R.string.group_expanded:R.string.group_collapsed));
   if(open&&!built[0]){
    built[0]=true;int limit=Math.min(records.size(),80);
    if(records.isEmpty()){TextView empty=text(L.s(R.string.group_empty),13,colors.muted,false);empty.setPadding(dp(12),dp(16),dp(12),dp(16));body.addView(empty);}
    LinearLayout recordList=vertical();body.addView(recordList,lp(-1,-2));Button more=button(L.s(R.string.group_more),false);body.addView(more,lp(-1,-2));
    final int[] shown={0};Runnable showMore=()->{int end=Math.min(shown[0]+20,limit);for(int i=shown[0];i<end;i++){JSONObject record=records.get(i);recordList.addView(observationRow(record,matches(record,watches),gen),lp(-1,-2));divider(recordList);}shown[0]=end;more.setVisibility(end<limit?View.VISIBLE:View.GONE);
     if(end==limit&&records.size()>limit){gap(recordList,10);recordList.addView(text(L.s(R.string.group_limit,limit,records.size()),12,colors.muted,false));}
    };more.setOnClickListener(v->showMore.run());showMore.run();
   }
   body.setVisibility(open?View.VISIBLE:View.GONE);
  };
  header.setOnClickListener(v->{if(collapsedTaxa.contains(key))collapsedTaxa.remove(key);else collapsedTaxa.add(key);saveCollapsed();update.run();});update.run();
 }
 private void setGrouping(boolean value){grouped=value;getPreferences(MODE_PRIVATE).edit().putBoolean("group_taxa",value).apply();tabStyle(latestTab,!grouped);tabStyle(groupTab,grouped);scrollPositions[0]=0;renderList();}
 private List<Store.Watch> matches(JSONObject record,List<Store.Watch> watches){
  List<Store.Watch> out=new ArrayList<>();org.json.JSONArray ids=record.optJSONArray("watch_ids");
  if(ids!=null)for(Store.Watch w:watches)for(int i=0;i<ids.length();i++)if(ids.optLong(i)==w.key){out.add(w);break;}
  return out;
 }

 private LinearLayout taxonLabel(Store.Watch watch,boolean heading){
  LinearLayout label=row();View dot=new View(this);dot.setBackground(shape(watch.color,colors.outline,6));label.addView(dot,lp(dp(12),dp(12)));
  TextView name=text(watch.name,heading?17:12,heading?colors.ink:colors.muted,heading);LinearLayout.LayoutParams p=lp(0,-2);p.weight=1;p.leftMargin=dp(8);label.addView(name,p);return label;
 }
 private void colorPicker(Store.Watch watch){ColorPickerDialog.show(this,colors,watch.color,color->{store.color(watch.key,color);reload();});}
 private void buildTaxa(){
  List<Store.Watch> selected=store.watches();heading(L.s(R.string.watched_taxa),L.s(R.string.taxa_limit,selected.size()));
  Button country=button(L.s(R.string.country_button,L.country(store.state())),false);country.setOnClickListener(v->countryPicker());content.addView(country,lp(-1,-2));gap(content,12);
  Button add=button(L.s(R.string.search_add_taxa),true);add.setOnClickListener(v->taxonPicker());content.addView(add,lp(-1,-2));gap(content,22);divider(content);
  if(selected.isEmpty()){gap(content,28);content.addView(text(L.s(R.string.choose_taxa_title),21,colors.ink,true));gap(content,10);content.addView(text(L.s(R.string.choose_taxa_description),14,colors.muted,false));}
  for(Store.Watch w:selected){
   LinearLayout item=vertical();item.setPadding(0,dp(20),0,dp(18));LinearLayout title=row();LinearLayout names=vertical();
   TextView name=scientific(w.name,21,w.rank);name.setOnClickListener(v->open("https://www.inaturalist.org/taxa/"+w.taxonId));names.addView(name);gap(names,6);names.addView(text(Taxa.rank(w.rank)+(w.common.isEmpty()?"":" · "+L.common(w.common)),13,colors.muted,false));weight(title,names);
   Button remove=button(L.s(R.string.remove),false);remove.setTextSize(12);LinearLayout.LayoutParams rp=lp(-2,-2);rp.leftMargin=dp(10);title.addView(remove,rp);remove.setContentDescription(L.s(R.string.remove_taxon_accessible,w.name));remove.setOnClickListener(v->confirmRemove(w));item.addView(title);gap(item,12);
   LinearLayout colorRow=row();weight(colorRow,taxonLabel(w,false));Button choose=button(L.s(R.string.change_color),false);choose.setContentDescription(L.s(R.string.color_for_taxon,w.name));choose.setOnClickListener(v->colorPicker(w));colorRow.addView(choose,lp(-2,-2));item.addView(colorRow);gap(item,12);
   item.addView(text(w.baseline?L.s(R.string.last_checked,date(w.lastCheck)):L.s(R.string.baseline_waiting),12,colors.muted,false));
   if(!w.error.isEmpty()){gap(item,7);item.addView(text(L.storedError(w.error),12,colors.error,false));}content.addView(item);divider(content);
  }
  gap(content,22);content.addView(text(L.s(R.string.baseline_help),13,colors.muted,false));
 }
 private void confirmRemove(Store.Watch watch){new AlertDialog.Builder(this).setTitle(L.s(R.string.remove_taxon_title)).setMessage(L.s(R.string.remove_taxon_message,watch.name)).setNegativeButton(L.s(R.string.cancel),null).setPositiveButton(L.s(R.string.remove),(d,w)->{store.removeWatch(watch.key);try{Scheduler.ensure(this,false);}catch(Exception e){store.error(e.getMessage());}reload();toast(L.s(R.string.taxon_removed,watch.name));}).show();}
 private void buildSettings(){
  Store.State s=store.state();heading(L.s(R.string.settings),L.s(R.string.settings_description));
  LinearLayout monitor=vertical();monitor.setPadding(dp(16),dp(18),dp(16),dp(16));monitor.setBackground(shape(colors.surface,colors.divider,10));
  monitor.addView(text(s.enabled?L.s(R.string.monitor_on):L.s(R.string.monitor_off),20,colors.ink,true));gap(monitor,7);monitor.addView(text(L.s(R.string.last_checked,date(s.lastCheck)),12,colors.muted,false));gap(monitor,18);
  Button toggle=button(s.enabled?L.s(R.string.stop_alerts):L.s(R.string.start_alerts),!s.enabled);toggle.setEnabled(!busy);toggle.setOnClickListener(v->toggle());monitor.addView(toggle,lp(-1,-2));content.addView(monitor);
  section(L.s(R.string.notifications));settingRow(L.s(R.string.country),L.s(R.string.country_all_taxa,L.country(s)),()->countryPicker());settingRow(L.s(R.string.interval),intervalLabel(s.interval),()->chooseInterval());settingRow(L.s(R.string.phone_notifications),Alerts.allowed(this)?L.s(R.string.allowed):L.s(R.string.permission_needed),()->requestNotification());settingRow(L.s(R.string.test_notification),L.s(R.string.test_notification_detail),()->testNotification());settingRow(L.s(R.string.battery),L.s(R.string.battery_detail),()->batteryHelp());
  section(L.s(R.string.appearance));settingRow(L.s(R.string.language),L.languageLabels()[L.mode(this)],()->chooseLanguage());settingRow(L.s(R.string.theme),Appearance.labels()[Appearance.mode(this)],()->chooseAppearance());
  section(L.s(R.string.about));settingRow("Taxon Watch",L.s(R.string.version,AppUpdates.installed(this)),()->about());String update=AppUpdates.newerCached(this);settingRow(L.s(R.string.check_updates),update==null?L.s(R.string.update_check_detail):L.s(R.string.update_available,update),()->checkUpdates(true));
  gap(content,24);content.addView(text(L.s(R.string.monitoring_help),12,colors.muted,false));
 }
 private void settingRow(String title,String value,Runnable action){
  LinearLayout r=row();r.setPadding(0,dp(15),0,dp(15));r.setMinimumHeight(dp(66));r.setBackground(touch(Color.TRANSPARENT,0,6));r.setFocusable(true);r.setOnClickListener(v->action.run());
  LinearLayout labels=vertical();labels.addView(text(title,16,colors.ink,false));gap(labels,5);labels.addView(text(value,12,colors.muted,false));weight(r,labels);ImageView arrow=new ImageView(this);arrow.setImageDrawable(new UiIcon(UiIcon.CHEVRON,colors.muted));r.addView(arrow,lp(dp(18),dp(18)));content.addView(r);divider(content);
 }
 private String intervalLabel(int value){return value==60?L.s(R.string.every_hour):value==180?L.s(R.string.every_three_hours):L.s(R.string.every_minutes,value);}
 private void reload(){
  if(isFinishing()||isDestroyed()||content==null)return;
  if(page==0&&list!=null){updateFeedHeader();renderList();}
  else{scrollPositions[page]=scroll.getScrollY();renderPage();}
 }
 private String date(long timestamp){return timestamp>0?new SimpleDateFormat(L.s(R.string.date_pattern),L.locale()).format(new Date(timestamp)):L.s(R.string.never_checked);}
 private void testNotification(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},12);else if(Alerts.allowed(this)){Alerts.test(this);toast(L.s(R.string.test_sent));}else requestNotification();}
 private void batteryHelp(){new AlertDialog.Builder(this).setTitle(L.s(R.string.battery_title)).setMessage(L.s(R.string.battery_help)).setPositiveButton(L.s(R.string.open_app_info),(a,b)->appSettings()).setNegativeButton(L.s(R.string.close),null).show();}
 private void about(){new AlertDialog.Builder(this).setTitle("Taxon Watch "+AppUpdates.installed(this)).setMessage(L.s(R.string.about_message)).setPositiveButton(L.s(R.string.ok),null).show();}
 private void checkUpdates(boolean manual){
  if(!resumed||isFinishing()||isDestroyed())return;
  if(!manual){String pending=AppUpdates.pendingAutomatic(this);if(pending!=null){openUpdate(pending);return;}}
  if(!AppUpdates.begin(this,manual)){if(manual)toast(L.s(R.string.checking_updates));return;}
  if(manual)toast(L.s(R.string.checking_updates));Context app=getApplicationContext();
  updateWork.execute(()->{
   boolean succeeded=false;try{AppUpdates.fetchAndCache(app);succeeded=true;}catch(Exception ignored){}finally{AppUpdates.finish();}
   final boolean ok=succeeded;runOnUiThread(()->{
    if(isDestroyed()||isFinishing()||!resumed)return;
    if(page==2)reload();
    if(!ok){if(manual)new AlertDialog.Builder(this).setTitle(L.s(R.string.check_updates)).setMessage(L.s(R.string.update_check_failed)).setPositiveButton(L.s(R.string.open_releases),(d,w)->open(ReleasePolicy.RELEASES)).setNegativeButton(L.s(R.string.close),null).show();return;}
    String tag=manual?AppUpdates.newerCached(this):AppUpdates.pendingAutomatic(this);
    if(tag!=null)openUpdate(tag);else if(manual)toast(L.s(R.string.no_app_update,AppUpdates.installed(this)));
   });
  });
 }
 private void openUpdate(String tag){
  if(!resumed||isFinishing()||isDestroyed())return;
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(ReleasePolicy.url(tag))));AppUpdates.opened(this,tag);toast(L.s(R.string.opening_update,tag));}
  catch(Exception e){toast(L.s(R.string.no_browser));}
 }
 private void chooseLanguage(){new AlertDialog.Builder(this).setTitle(L.s(R.string.language)).setSingleChoiceItems(L.languageLabels(),L.mode(this),(dialog,which)->{int previous=L.mode(this);L.save(this,which);dialog.dismiss();if(which!=previous)recreate();}).setNegativeButton(L.s(R.string.close),null).show();}
 private void chooseAppearance(){new AlertDialog.Builder(this).setTitle(L.s(R.string.theme)).setSingleChoiceItems(Appearance.labels(),Appearance.mode(this),(dialog,which)->{int previous=Appearance.mode(this);Appearance.save(this,which);dialog.dismiss();if(which!=previous)recreate();}).setNegativeButton(L.s(R.string.close),null).show();}
 private void applySystemBars(){
  getWindow().setStatusBarColor(colors.background);getWindow().setNavigationBarColor(colors.surface);
  if(Build.VERSION.SDK_INT>=29){getWindow().setNavigationBarContrastEnforced(false);getWindow().setStatusBarContrastEnforced(false);}
  if(Build.VERSION.SDK_INT>=30){WindowInsetsController c=getWindow().getInsetsController();int mask=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;if(c!=null)c.setSystemBarsAppearance(colors.dark?0:mask,mask);}
  else{View decor=getWindow().getDecorView();int mask=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;decor.setSystemUiVisibility((decor.getSystemUiVisibility()&~mask)|(colors.dark?0:mask));}
 }
 private void loadPhoto(String url,ImageView target,int gen){Bitmap cached=cache.get(url);if(cached!=null){target.setImageBitmap(cached);return;}try{images.execute(()->{if(gen!=generation)return;HttpURLConnection con=null;try{con=(HttpURLConnection)new URL(url).openConnection();con.setConnectTimeout(10000);con.setReadTimeout(12000);try(InputStream in=con.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>1500000)return;}byte[] bytes=out.toByteArray();BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);BitmapFactory.Options opt=new BitmapFactory.Options();opt.inSampleSize=Math.max(1,Math.max(bounds.outWidth,bounds.outHeight)/250);Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);if(bitmap!=null){cache.put(url,bitmap);runOnUiThread(()->{if(gen==generation&&!isDestroyed())target.setImageBitmap(bitmap);});}}}catch(Exception ignored){}finally{if(con!=null)con.disconnect();}});}catch(RejectedExecutionException ignored){}}
 private void refresh(boolean manual){if(busy)return;busy=true;reload();Context app=getApplicationContext();work.execute(()->{int count=0;String failure=null;try{count=Engine.check(app,new AtomicBoolean(false));try(Store result=new Store(app)){String message=result.state().error;if(!message.isEmpty())failure=L.storedError(message);}}catch(Exception e){failure=Engine.message(e);}int added=count;String error=failure;runOnUiThread(()->{if(isDestroyed())return;busy=false;reload();if(refreshPending){refreshPending=false;refresh(false);return;}if(manual)toast(error==null?(added>0?L.s(R.string.found_records,added):L.s(R.string.up_to_date)):error);});});}
 private void toggle(){if(store.watches().isEmpty()){toast(L.s(R.string.add_taxon_first));taxonPicker();return;}Store.State s=store.state();if(s.enabled){store.setEnabled(false);Scheduler.stop(this);reload();toast(L.s(R.string.alerts_stopped));return;}if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);return;}if(!Alerts.allowed(this)){requestNotification();return;}start();}
 private void start(){store.setEnabled(true);try{Scheduler.ensure(this,true);reload();refresh(false);toast(L.s(R.string.alerts_started));}catch(Exception e){store.setEnabled(false);store.error(e.getMessage());reload();toast(e.getMessage());}}
 private void requestNotification(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!Alerts.allowed(this)){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},11);return;}try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception e){appSettings();}}
 @Override public void onRequestPermissionsResult(int request,String[] names,int[] grants){super.onRequestPermissionsResult(request,names,grants);if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED){if(request==10)start();else if(request==12)Alerts.test(this);else{toast(L.s(R.string.permission_granted));reload();}}else{new AlertDialog.Builder(this).setTitle(L.s(R.string.notification_permission_title)).setMessage(L.s(R.string.notification_permission_help)).setPositiveButton(L.s(R.string.app_settings),(d,w)->appSettings()).setNegativeButton(L.s(R.string.close),null).show();reload();}}
 private void chooseInterval(){String[] labels={L.s(R.string.minutes_15),L.s(R.string.minutes_30),L.s(R.string.hour_1),L.s(R.string.hours_3)};int[] values={15,30,60,180};int selected=0;for(int i=0;i<values.length;i++)if(values[i]==store.state().interval)selected=i;new AlertDialog.Builder(this).setTitle(L.s(R.string.check_interval)).setSingleChoiceItems(labels,selected,(dialog,which)->{store.interval(values[which]);try{Scheduler.ensure(this,true);}catch(Exception e){store.error(e.getMessage());}dialog.dismiss();reload();}).setNegativeButton(L.s(R.string.close),null).show();}
 private void selectCountry(long id,String name){
  try{
   if(!store.setCountry(this,id,name)){toast(L.s(R.string.country_already_selected));return;}
   scrollPositions[0]=0;reload();
   toast(L.s(R.string.country_changed,L.country(store.state())));
   if(busy)refreshPending=true;else refresh(false);
  }catch(Exception e){toast(Engine.message(e));}
 }
 private ScrollView dialogBody(LinearLayout body){ScrollView container=new ScrollView(this);container.addView(body,new ScrollView.LayoutParams(-1,-2));return container;}
 private void countryPicker(){
  LinearLayout body=vertical();body.setPadding(dp(20),dp(6),dp(20),dp(10));
  body.addView(text(L.s(R.string.current_country,L.country(store.state())),14,colors.ink,true));gap(body,8);
  body.addView(text(L.s(R.string.country_help),12,colors.muted,false));gap(body,12);
  LinearLayout query=row();EditText input=new EditText(this);input.setSingleLine();input.setTextSize(15);input.setTextColor(colors.ink);input.setHintTextColor(colors.muted);input.setHint(L.s(R.string.country_hint));input.setContentDescription(L.s(R.string.country_search_accessible));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);weight(query,input);
  Button searchButton=button(L.s(R.string.search),true);LinearLayout.LayoutParams bp=lp(-2,-2);bp.leftMargin=dp(8);query.addView(searchButton,bp);body.addView(query);gap(body,12);
  TextView status=text(L.s(R.string.country_search_help),12,colors.muted,false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);body.addView(status);gap(body,8);
  ScrollView resultsScroll=new ScrollView(this);LinearLayout results=vertical();resultsScroll.addView(results);body.addView(resultsScroll,lp(-1,Math.min(dp(260),(int)(getResources().getDisplayMetrics().heightPixels*.30f))));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(L.s(R.string.choose_country)).setView(dialogBody(body)).setNeutralButton(L.s(R.string.worldwide),(d,w)->selectCountry(0,L.s(R.string.worldwide))).setNegativeButton(L.s(R.string.close),null).create();dialog.show();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  Runnable findCountries=()->{
   String queryText=input.getText().toString().trim();if(queryText.isEmpty()){status.setText(L.s(R.string.enter_country));return;}
   searchButton.setEnabled(false);searchButton.setAlpha(.5f);status.setText(L.s(R.string.searching_country));results.removeAllViews();
   taxaWork.execute(()->{
    try{
     List<JSONObject> countries=Countries.search(queryText);
     runOnUiThread(()->{
      if(isDestroyed()||!dialog.isShowing())return;searchButton.setEnabled(true);searchButton.setAlpha(1f);
      status.setText(countries.isEmpty()?L.s(R.string.no_country):L.s(R.string.country_result_help));
      for(JSONObject country:countries){
       long id=country.optLong("id");String name=country.optString("name"),label=country.optString("label",name);boolean selected=id==store.state().countryId;
       LinearLayout item=vertical();item.setPadding(dp(12),dp(15),dp(12),dp(15));item.setBackground(touch(selected?colors.secondary:Color.TRANSPARENT,0,8));item.setFocusable(true);item.setClickable(true);item.setContentDescription(label+(selected?L.s(R.string.selected_suffix):L.s(R.string.choose_country_suffix)));
       item.addView(text(label+(selected?L.s(R.string.selected_dot_suffix):""),17,colors.ink,true));gap(item,6);item.addView(text(name+L.s(R.string.country_boundary_suffix),12,colors.muted,false));
       item.setOnClickListener(v->{dialog.dismiss();selectCountry(id,name);});results.addView(item,lp(-1,-2));divider(results);
      }
     });
    }catch(Exception e){runOnUiThread(()->{if(isDestroyed()||!dialog.isShowing())return;searchButton.setEnabled(true);searchButton.setAlpha(1f);status.setText(L.s(R.string.search_failed_prefix)+Engine.message(e));});}
   });
  };
  searchButton.setOnClickListener(v->findCountries.run());input.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){if(searchButton.isEnabled())findCountries.run();return true;}return false;});
 }
 private void taxonPicker(){
  LinearLayout body=vertical();body.setPadding(dp(20),dp(6),dp(20),dp(10));
  body.addView(text(L.s(R.string.taxon_search_help),13,colors.muted,false));gap(body,13);
  LinearLayout query=row();EditText input=new EditText(this);input.setSingleLine();input.setTextSize(15);input.setTextColor(colors.ink);input.setHintTextColor(colors.muted);input.setHint(L.s(R.string.taxon_hint));input.setContentDescription(L.s(R.string.taxon_search_accessible));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);weight(query,input);
  Button searchButton=button(L.s(R.string.search),true);LinearLayout.LayoutParams bp=lp(-2,-2);bp.leftMargin=dp(8);query.addView(searchButton,bp);body.addView(query);gap(body,12);
  TextView status=text(L.s(R.string.taxon_limit_help),12,colors.muted,false);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);body.addView(status);gap(body,12);
  ScrollView resultsScroll=new ScrollView(this);LinearLayout results=vertical();resultsScroll.addView(results);body.addView(resultsScroll,lp(-1,Math.min(dp(300),(int)(getResources().getDisplayMetrics().heightPixels*.34f))));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(L.s(R.string.search_add_taxa)).setView(dialogBody(body)).setNegativeButton(L.s(R.string.close),null).create();dialog.show();dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  Runnable findTaxa=()->{
   String queryText=input.getText().toString().trim();if(queryText.isEmpty()){status.setText(L.s(R.string.enter_taxon));return;}
   searchButton.setEnabled(false);searchButton.setAlpha(.5f);status.setText(L.s(R.string.searching_taxa));results.removeAllViews();
   taxaWork.execute(()->{
    try{
     List<JSONObject> taxa=Taxa.search(queryText);
     runOnUiThread(()->{
      if(isDestroyed()||!dialog.isShowing())return;searchButton.setEnabled(true);searchButton.setAlpha(1f);
      status.setText(taxa.isEmpty()?L.s(R.string.no_taxa):L.s(R.string.taxa_results,taxa.size()));
      for(JSONObject taxon:taxa){
       long id=taxon.optLong("id");String name=taxon.optString("name"),rank=taxon.optString("rank"),common=taxon.optString("preferred_common_name","");
       LinearLayout item=vertical();item.setPadding(0,dp(14),0,dp(14));item.addView(scientific(name,19,rank));gap(item,7);
       item.addView(text(Taxa.rank(rank)+(common.isEmpty()?"":" · "+common),12,colors.muted,false));gap(item,10);
       LinearLayout actions=row();TextView idLabel=text("ID "+id,11,colors.muted,false);weight(actions,idLabel);
       boolean already=false;for(Store.Watch w:store.watches())if(w.taxonId==id)already=true;
       Button add=button(already?L.s(R.string.added):L.s(R.string.add),false);add.setEnabled(!already);add.setAlpha(already?.5f:1f);add.setContentDescription(L.s(R.string.add_taxon_accessible,name));actions.addView(add,lp(-2,-2));item.addView(actions);
       add.setOnClickListener(v->{
        try{
         if(store.addWatch(id,name,rank,common)){add.setText(L.s(R.string.added));add.setEnabled(false);add.setAlpha(.5f);reload();toast(L.s(R.string.taxon_added,name));if(store.state().enabled)Scheduler.ensure(this,false);refresh(false);}
         else{add.setText(L.s(R.string.added));add.setEnabled(false);add.setAlpha(.5f);}
        }catch(Exception e){toast(e.getMessage());}
       });
       results.addView(item,lp(-1,-2));divider(results);
      }
     });
    }catch(Exception e){runOnUiThread(()->{if(isDestroyed()||!dialog.isShowing())return;searchButton.setEnabled(true);searchButton.setAlpha(1f);status.setText(L.s(R.string.search_failed_prefix)+Engine.message(e));});}
   });
  };
  searchButton.setOnClickListener(v->findTaxa.run());input.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){if(searchButton.isEnabled())findTaxa.run();return true;}return false;});
 }
 private void appSettings(){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception e){toast(L.s(R.string.open_app_settings_help));}}
 private void openObservation(long id){
  int result=ObservationLinks.open(this,id);
  if(result==ObservationLinks.WEB)toast(L.s(R.string.web_fallback));
  else if(result==ObservationLinks.UNAVAILABLE)toast(L.s(R.string.no_observation_app));
 }
 private void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast(L.s(R.string.no_browser));}}
 private void toast(String s){Toast.makeText(this,s==null?L.s(R.string.request_failed):s,Toast.LENGTH_LONG).show();}
}
