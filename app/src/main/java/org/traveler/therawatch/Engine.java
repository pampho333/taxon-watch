package org.traveler.therawatch;
import android.content.*;
import android.net.Network;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.*;
public final class Engine {
 public static final String UPDATED="org.traveler.therawatch.UPDATED";
 private static final Object LOCK=new Object();
 private static final ThreadLocal<Network> NETWORK=new ThreadLocal<>();
 public static int check(Context context,AtomicBoolean cancelled)throws Exception {return check(context,cancelled,false,null,false);}
 static int check(Context context,AtomicBoolean cancelled,boolean recoveryOnly,Network network,boolean background)throws Exception {synchronized(LOCK){
  Context c=context.getApplicationContext();try(Store store=new Store(c)){long now=System.currentTimeMillis(),revision=store.state().scopeRevision;int fresh=0;boolean disconnected=false;java.util.List<String> errors=new java.util.ArrayList<>();long deadline=now+150000;
   try{
    if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedException();
    Store.State state=store.state();
    if(background&&!state.enabled||recoveryOnly&&!state.recoveryPending)return 0;
    long sinceSuccess=now-state.lastCheck;
    if(background&&!state.recoveryPending&&sinceSuccess>=0&&sinceSuccess<30000&&!store.needsBaseline())return 0;
    NETWORK.set(network);
    if(!NetworkState.available(c,network)){store.recovery(true,revision);store.error(L.s(R.string.waiting_connection),revision);return 0;}
    // Keep pending state durable while work runs; consume it only after a completed attempt.
    for(Store.Watch watch:store.watches()){
    if(background&&!store.state().enabled)return 0;
    if(watch.scopeRevision!=revision||!store.currentScope(revision))return 0;
    if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedException();
    if(System.currentTimeMillis()>deadline){errors.add(L.s(R.string.remaining_taxa));break;}
    boolean baseline=!watch.baseline,complete=false;
    try{if(!baseline)store.beginScan(watch,now);
     for(int page=0;page<6;page++){
      if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedException();
      if(background&&!store.state().enabled)return 0;
      Store.Watch active=store.watch(watch.key);if(!Store.sameWatch(active,watch)){complete=true;break;}
      String url=observationsUrl(watch,baseline);
      JSONArray records=fetch(url).getJSONArray("results");if(cancelled.get()||Thread.currentThread().isInterrupted())throw new InterruptedException();
      if(!store.currentScope(revision))return 0;
      long previous=watch.scanAbove;fresh+=store.insert(records,baseline,watch);
      if(baseline||records.length()<200){complete=true;store.finishWatch(watch,now);break;}
      if(watch.scanAbove<=previous)throw new IOException(L.s(R.string.next_page_error));
      if(System.currentTimeMillis()>deadline)break;
     }
     if(!complete){String e=L.s(R.string.scan_continues);store.watchError(watch,e);errors.add(watch.name+": "+e);}
    }catch(InterruptedException e){throw e;}catch(Exception e){String message=message(e);store.watchError(watch,message);errors.add(watch.name+": "+message);if(!NetworkState.available(c,network)){disconnected=true;store.recovery(true,revision);break;}}
   }
   if(cancelled.get())throw new InterruptedException();
   store.recovery(disconnected,revision);
   if(errors.isEmpty())store.success(System.currentTimeMillis(),revision);else store.error(android.text.TextUtils.join("\n",errors),revision);
   return store.currentScope(revision)?fresh:0;
   }catch(InterruptedException e){if(!NetworkState.available(c,network))store.recovery(true,revision);store.error(L.s(R.string.scan_interrupted),revision);throw e;}
   finally{
    NETWORK.remove();
    // A stopped scan may already have saved new observations. Deliver these even when later work was interrupted.
    // This also drains saved notifications on offline/short-circuit exits without another API request.
    try{Alerts.deliver(c,store,revision);}finally{
     try{Scheduler.recover(c);}catch(Exception e){store.error(message(e),revision);}
     c.sendBroadcast(new Intent(UPDATED).setPackage(c.getPackageName()));
    }
   }
  }
 }}
 static String observationsUrl(Store.Watch watch,boolean baseline){
      String url="https://api.inaturalist.org/v1/observations?taxon_id="+watch.taxonId+"&per_page="+(baseline?50:200)+"&order_by=id&order="+(baseline?"desc":"asc");
      if(watch.countryId>0)url+="&place_id="+watch.countryId;
      if(!baseline){url+="&created_d1="+watch.scanSince;if(watch.scanAbove>0)url+="&id_above="+watch.scanAbove;}
  return url;
 }
 private static long lastRequest=0;
 private static synchronized void rateLimit()throws InterruptedException{long delay=1100-(android.os.SystemClock.elapsedRealtime()-lastRequest);if(delay>0)Thread.sleep(delay);lastRequest=android.os.SystemClock.elapsedRealtime();}
 static JSONObject fetch(String address)throws Exception {rateLimit();Network network=NETWORK.get();URL url=new URL(address);HttpURLConnection con=(HttpURLConnection)(network==null?url.openConnection():network.openConnection(url));con.setConnectTimeout(18000);con.setReadTimeout(25000);con.setRequestProperty("Accept","application/json");con.setRequestProperty("User-Agent","TaxonWatch-Android/1.7 (personal observation monitor)");try{int status=con.getResponseCode();if(status!=200)throw new IOException(status==429?L.s(R.string.rate_limited):L.s(R.string.http_error,status));try(InputStream in=con.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] chunk=new byte[8192];int n,total=0;while((n=in.read(chunk))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedException();total+=n;if(total>16000000)throw new IOException(L.s(R.string.response_too_large));out.write(chunk,0,n);}return new JSONObject(out.toString(StandardCharsets.UTF_8.name()));}}finally{con.disconnect();}}
 public static String message(Exception e){if(e instanceof java.net.UnknownHostException)return L.s(R.string.no_internet);if(e instanceof java.net.SocketTimeoutException)return L.s(R.string.connection_timeout);return e.getMessage()==null?L.s(R.string.check_failed):e.getMessage();}
}
