package org.traveler.therawatch;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;
public class Store extends SQLiteOpenHelper {
 // Only short country changes and final notification delivery share this lock; never network I/O.
 public static final Object SCOPE_LOCK=new Object();
 public Store(Context c){super(c.getApplicationContext(),"theraphosidae.db",null,4);}
 @Override public void onConfigure(SQLiteDatabase db){db.setForeignKeyConstraintsEnabled(true);}
 @Override public void onCreate(SQLiteDatabase d){
  d.execSQL("CREATE TABLE state (id INTEGER PRIMARY KEY, enabled INTEGER NOT NULL DEFAULT 0, interval_min INTEGER NOT NULL DEFAULT 15, started INTEGER NOT NULL DEFAULT 0, last_check INTEGER NOT NULL DEFAULT 0, baseline INTEGER NOT NULL DEFAULT 0, error TEXT NOT NULL DEFAULT '')");
  d.execSQL("INSERT INTO state(id) VALUES(1)");
  d.execSQL("CREATE TABLE observations (id INTEGER PRIMARY KEY, data TEXT NOT NULL, created INTEGER NOT NULL, unread INTEGER NOT NULL DEFAULT 0, notified INTEGER NOT NULL DEFAULT 1)");
  d.execSQL("CREATE INDEX obs_created ON observations(created DESC)");d.execSQL("CREATE INDEX obs_unread ON observations(unread)");d.execSQL("CREATE INDEX obs_notified ON observations(notified)");
  createWatches(d);createCountry(d);createRecoveryColors(d);
 }
 private void createWatches(SQLiteDatabase d){
  d.execSQL("ALTER TABLE observations ADD COLUMN alerted INTEGER NOT NULL DEFAULT 0");
  d.execSQL("UPDATE observations SET alerted=1");
  d.execSQL("CREATE TABLE watches (id INTEGER PRIMARY KEY AUTOINCREMENT, taxon_id INTEGER NOT NULL UNIQUE, name TEXT NOT NULL, rank TEXT NOT NULL, common TEXT NOT NULL DEFAULT '', started INTEGER NOT NULL, last_check INTEGER NOT NULL DEFAULT 0, baseline INTEGER NOT NULL DEFAULT 0, scan_since TEXT NOT NULL DEFAULT '', scan_start INTEGER NOT NULL DEFAULT 0, scan_above INTEGER NOT NULL DEFAULT 0, error TEXT NOT NULL DEFAULT '')");
  d.execSQL("CREATE TABLE observation_watches (observation_id INTEGER NOT NULL REFERENCES observations(id) ON DELETE CASCADE, watch_id INTEGER NOT NULL REFERENCES watches(id) ON DELETE CASCADE, PRIMARY KEY(observation_id,watch_id))");
  d.execSQL("CREATE INDEX membership_watch ON observation_watches(watch_id)");
  d.execSQL("INSERT INTO watches(taxon_id,name,rank,common,started,last_check,baseline) SELECT 47424,'Theraphosidae','family','타란툴라과',started,last_check,baseline FROM state WHERE id=1");
  d.execSQL("INSERT INTO observation_watches(observation_id,watch_id) SELECT o.id,w.id FROM observations o JOIN watches w ON w.taxon_id=47424");
 }
 private void createCountry(SQLiteDatabase d){
  d.execSQL("ALTER TABLE state ADD COLUMN country_id INTEGER NOT NULL DEFAULT 0");
  d.execSQL("ALTER TABLE state ADD COLUMN country_name TEXT NOT NULL DEFAULT '전 세계'");
  d.execSQL("ALTER TABLE state ADD COLUMN scope_revision INTEGER NOT NULL DEFAULT 0");
 }
 private void createRecoveryColors(SQLiteDatabase d){
  d.execSQL("ALTER TABLE state ADD COLUMN recovery_pending INTEGER NOT NULL DEFAULT 0");
  d.execSQL("ALTER TABLE watches ADD COLUMN color INTEGER NOT NULL DEFAULT 0");
 }
 @Override public void onUpgrade(SQLiteDatabase d,int old,int current){if(old<2)createWatches(d);if(old<3)createCountry(d);if(old<4)createRecoveryColors(d);}
 public boolean setCountry(Context context,long id,String name){
  if(id<0||name==null||name.trim().isEmpty())throw new IllegalArgumentException(L.s(R.string.choose_country_error));
  synchronized(SCOPE_LOCK){SQLiteDatabase d=getWritableDatabase();d.beginTransaction();
   try{State old=state();if(old.countryId==id)return false;
    // The revision invalidates every response/cursor from the previous country, even within the same millisecond.
    d.execSQL("UPDATE state SET country_id=?,country_name=?,scope_revision=scope_revision+1,recovery_pending=0,last_check=0,baseline=0,error='' WHERE id=1",new Object[]{id,id==0?"전 세계":name});
    d.execSQL("DELETE FROM observation_watches");
    d.execSQL("UPDATE observations SET unread=0,notified=1");
    d.execSQL("UPDATE watches SET started=?,last_check=0,baseline=0,scan_since='',scan_start=0,scan_above=0,error=''",new Object[]{System.currentTimeMillis()});
    d.setTransactionSuccessful();
   }finally{d.endTransaction();}
   Alerts.clearObservations(context);return true;
  }
 }
 public boolean currentScope(long revision){return state().scopeRevision==revision;}

 public static class State {public boolean enabled,baseline,recoveryPending;public int interval;public long started,lastCheck,countryId,scopeRevision;public String error,countryName;}
 public static class Watch {public int color;public long key,taxonId,started,lastCheck,scanStart,scanAbove,countryId,scopeRevision;public boolean baseline;public String name,rank,common,scanSince,error;}
 public State state(){try(Cursor c=getReadableDatabase().rawQuery("SELECT enabled,interval_min,started,last_check,baseline,error,country_id,country_name,scope_revision,recovery_pending FROM state WHERE id=1",null)){c.moveToFirst();State s=new State();s.enabled=c.getInt(0)==1;s.interval=c.getInt(1);s.started=c.getLong(2);s.lastCheck=c.getLong(3);s.baseline=c.getInt(4)==1;s.error=c.getString(5);s.countryId=c.getLong(6);s.countryName=c.getString(7);s.scopeRevision=c.getLong(8);s.recoveryPending=c.getInt(9)==1;return s;}}
 public List<Watch> watches(){List<Watch> rows=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT w.id,w.taxon_id,w.name,w.rank,w.common,w.started,w.last_check,w.baseline,w.scan_since,w.scan_start,w.scan_above,w.error,s.country_id,s.scope_revision,w.color FROM watches w CROSS JOIN state s WHERE s.id=1 ORDER BY w.id",null)){while(c.moveToNext()){Watch w=new Watch();w.key=c.getLong(0);w.taxonId=c.getLong(1);w.name=c.getString(2);w.rank=c.getString(3);w.common=c.getString(4);w.started=c.getLong(5);w.lastCheck=c.getLong(6);w.baseline=c.getInt(7)==1;w.scanSince=c.getString(8);w.scanStart=c.getLong(9);w.scanAbove=c.getLong(10);w.error=c.getString(11);w.countryId=c.getLong(12);w.scopeRevision=c.getLong(13);w.color=c.getInt(14)==0?TaxonColors.initial(w.key):c.getInt(14);rows.add(w);}}return rows;}
 public Watch watch(long key){for(Watch w:watches())if(w.key==key)return w;return null;}
 static boolean sameWatch(Watch active,Watch requested){return active!=null&&active.key==requested.key&&active.started==requested.started&&active.scopeRevision==requested.scopeRevision;}
 public boolean needsBaseline(){for(Watch w:watches())if(!w.baseline)return true;return false;}
 public boolean addWatch(long taxonId,String name,String rank,String common){if(taxonId<=0||name==null||name.trim().isEmpty())throw new IllegalArgumentException(L.s(R.string.valid_taxon_error));SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{for(Watch w:watches())if(w.taxonId==taxonId)return false;if(watches().size()>=10)throw new IllegalStateException(L.s(R.string.too_many_taxa));ContentValues v=new ContentValues();v.put("color",TaxonColors.unused(watches()));v.put("taxon_id",taxonId);v.put("name",name);v.put("rank",rank);v.put("common",common);v.put("started",System.currentTimeMillis());d.insertOrThrow("watches",null,v);d.setTransactionSuccessful();return true;}finally{d.endTransaction();}}
 public void removeWatch(long key){SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{d.delete("watches","id=?",new String[]{String.valueOf(key)});d.execSQL("UPDATE observations SET unread=0,notified=1 WHERE NOT EXISTS (SELECT 1 FROM observation_watches m WHERE m.observation_id=observations.id)");if(watches().isEmpty()){ContentValues v=new ContentValues();v.put("enabled",0);v.put("recovery_pending",0);d.update("state",v,"id=1",null);}d.setTransactionSuccessful();}finally{d.endTransaction();}}
 public void setEnabled(boolean enabled){SQLiteDatabase d=getWritableDatabase();ContentValues v=new ContentValues();v.put("enabled",enabled?1:0);v.put("recovery_pending",0);long now=System.currentTimeMillis();if(enabled)v.put("started",now);d.beginTransaction();try{d.update("state",v,"id=1",null);if(enabled)d.execSQL("UPDATE watches SET started=?,scan_since='',scan_start=0,scan_above=0",new Object[]{now});else d.execSQL("UPDATE observations SET notified=1 WHERE notified=0");d.setTransactionSuccessful();}finally{d.endTransaction();}}
 public void color(long key,int color){ContentValues v=new ContentValues();v.put("color",color|0xff000000);getWritableDatabase().update("watches",v,"id=?",new String[]{String.valueOf(key)});}
 public void recovery(boolean pending,long revision){getWritableDatabase().execSQL("UPDATE state SET recovery_pending=? WHERE id=1 AND scope_revision=? AND enabled=1",new Object[]{pending?1:0,revision});}
 public void interval(int value){ContentValues v=new ContentValues();v.put("interval_min",Policy.validInterval(value));getWritableDatabase().update("state",v,"id=1",null);}
 public void error(String e){ContentValues v=new ContentValues();v.put("error",e==null?L.s(R.string.check_error):e);getWritableDatabase().update("state",v,"id=1",null);}
 public void error(String e,long revision){ContentValues v=new ContentValues();v.put("error",e==null?L.s(R.string.check_error):e);getWritableDatabase().update("state",v,"id=1 AND scope_revision=?",new String[]{String.valueOf(revision)});}
 public void success(long now,long revision){ContentValues v=new ContentValues();v.put("last_check",now);v.put("baseline",1);v.put("recovery_pending",0);v.put("error","");getWritableDatabase().update("state",v,"id=1 AND scope_revision=?",new String[]{String.valueOf(revision)});}
 public void beginScan(Watch w,long now){if(w.scanStart>0)return;w.scanSince=Policy.sinceDay(w.started>0?w.started:now-172800000,w.lastCheck);w.scanStart=now;w.scanAbove=0;getWritableDatabase().execSQL("UPDATE watches SET scan_since=?,scan_start=?,scan_above=0 WHERE id=? AND started=? AND (SELECT scope_revision FROM state WHERE id=1)=?",new Object[]{w.scanSince,now,w.key,w.started,w.scopeRevision});}
 public void watchError(Watch w,String error){getWritableDatabase().execSQL("UPDATE watches SET error=? WHERE id=? AND started=? AND (SELECT scope_revision FROM state WHERE id=1)=?",new Object[]{error,w.key,w.started,w.scopeRevision});}
 public void finishWatch(Watch w,long now){getWritableDatabase().execSQL("UPDATE watches SET last_check=?,baseline=1,scan_since='',scan_start=0,scan_above=0,error='' WHERE id=? AND started=? AND (SELECT scope_revision FROM state WHERE id=1)=?",new Object[]{w.scanStart>0?w.scanStart:now,w.key,w.started,w.scopeRevision});}
 public int insert(JSONArray records,boolean baseline,Watch requested)throws JSONException {int fresh=0;SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{Watch current=watch(requested.key);if(!sameWatch(current,requested))return 0;State state=state();long max=requested.scanAbove;for(int i=0;i<records.length();i++){JSONObject o=compact(records.getJSONObject(i));long id=o.getLong("id"),created=Policy.timestamp(o.optString("created"));boolean alert=Policy.isNew(baseline,state.enabled,created,current.started);ContentValues v=new ContentValues();v.put("id",id);v.put("data",o.toString());v.put("created",created);v.put("unread",alert?1:0);v.put("notified",alert?0:1);v.put("alerted",alert?1:0);long inserted=d.insertWithOnConflict("observations",null,v,SQLiteDatabase.CONFLICT_IGNORE);if(inserted!=-1&&alert)fresh++;else if(inserted==-1&&alert){ContentValues promote=new ContentValues();promote.put("unread",1);promote.put("notified",0);promote.put("alerted",1);fresh+=d.update("observations",promote,"id=? AND alerted=0",new String[]{String.valueOf(id)});}d.execSQL("INSERT OR IGNORE INTO observation_watches(observation_id,watch_id) VALUES(?,?)",new Object[]{id,requested.key});max=Math.max(max,id);}if(!baseline){d.execSQL("UPDATE watches SET scan_above=? WHERE id=?",new Object[]{max,requested.key});requested.scanAbove=max;}d.setTransactionSuccessful();}finally{d.endTransaction();}return fresh;}
 static JSONObject compact(JSONObject r)throws JSONException {JSONObject o=new JSONObject(),t=r.optJSONObject("taxon"),u=r.optJSONObject("user");long id=r.getLong("id");if(id<=0)throw new JSONException("Invalid observation ID");o.put("id",id);o.put("name",t==null?"":t.optString("name",""));o.put("rank",t==null?"family":t.optString("rank","family"));o.put("place",text(r,"place_guess",""));o.put("created",r.optString("created_at"));o.put("observed",text(r,"observed_on",""));o.put("observer",u==null?"":u.optString("login"));o.put("grade",r.optString("quality_grade"));o.put("captive",r.optBoolean("captive"));o.put("obscured",r.optBoolean("obscured")||"obscured".equals(r.optString("geoprivacy"))||"obscured".equals(r.optString("taxon_geoprivacy")));JSONArray photos=r.optJSONArray("photos");if(photos!=null&&photos.length()>0){JSONObject ph=photos.getJSONObject(0);String url=ph.optString("url","").replace("http://","https://").replace("/square.","/small.");if(url.startsWith("https://"))o.put("photo",url);o.put("credit",ph.optString("attribution",""));}return o;}
 static String text(JSONObject o,String key,String fallback){return o.isNull(key)||o.optString(key).isEmpty()?fallback:o.optString(key);}
 public List<JSONObject> list(boolean onlyNew,String search){String where=(onlyNew?"o.unread=1":"1=1")+" AND EXISTS(SELECT 1 FROM observation_watches m WHERE m.observation_id=o.id)";List<JSONObject> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT o.data,o.unread,(SELECT group_concat(m.watch_id) FROM observation_watches m WHERE m.observation_id=o.id) FROM observations o WHERE "+where+" ORDER BY o.created DESC,o.id DESC LIMIT 500",null)){while(c.moveToNext())try{JSONObject o=new JSONObject(c.getString(0));o.put("unread",c.getInt(1)==1);JSONArray ids=new JSONArray();String members=c.getString(2);if(members!=null)for(String id:members.split(","))ids.put(Long.parseLong(id));o.put("watch_ids",ids);String hay=o.optString("name")+" "+o.optString("place")+" "+o.optString("observer");if(search.isEmpty()||hay.toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))out.add(o);}catch(JSONException ignored){}}return out;}
 public int unread(){try(Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*) FROM observations o WHERE unread=1 AND EXISTS(SELECT 1 FROM observation_watches m WHERE m.observation_id=o.id)",null)){c.moveToFirst();return c.getInt(0);}}
 public void readAll(){getWritableDatabase().execSQL("UPDATE observations SET unread=0 WHERE unread=1");}
 public List<JSONObject> pending(){List<JSONObject> out=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery("SELECT data FROM observations o WHERE notified=0 AND EXISTS(SELECT 1 FROM observation_watches m WHERE m.observation_id=o.id) ORDER BY created DESC LIMIT 500",null)){while(c.moveToNext())try{out.add(new JSONObject(c.getString(0)));}catch(JSONException ignored){}}return out;}
 public void delivered(List<JSONObject> list){SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{for(JSONObject o:list)d.execSQL("UPDATE observations SET notified=1 WHERE id=?",new Object[]{o.optLong("id")});d.setTransactionSuccessful();}finally{d.endTransaction();}}
}
