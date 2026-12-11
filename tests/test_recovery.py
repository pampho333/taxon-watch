"""Run the real Engine/Scheduler with deterministic in-memory Android/network adapters.
These host tests verify orchestration, not Android's actual scheduling or Doze behavior.
"""
from pathlib import Path
import re, subprocess, tempfile
root=Path(__file__).parents[1]
production=root/'app/src/main/java/org/traveler/therawatch'
sources={
'android/content/Context.java': '''package android.content;
public class Context {public android.app.job.JobScheduler jobs=new android.app.job.JobScheduler();public android.net.ConnectivityManager connectivity=new android.net.ConnectivityManager();public Context getApplicationContext(){return this;}public String getPackageName(){return "test";}public void sendBroadcast(Intent i){}public <T>T getSystemService(Class<T> type){return type.cast(type==android.app.job.JobScheduler.class?jobs:connectivity);}}''',
'android/content/ComponentName.java': 'package android.content;public class ComponentName {public ComponentName(Context c,Class<?> k){}}',
'android/content/Intent.java': 'package android.content;public class Intent {public Intent(String s){}public Intent setPackage(String s){return this;}}',
'android/app/job/JobInfo.java': '''package android.app.job;
public class JobInfo {public static final int NETWORK_TYPE_ANY=1,BACKOFF_POLICY_EXPONENTIAL=1;public int id,network;public long period;public boolean persisted;public long getIntervalMillis(){return period;}public static class Builder {JobInfo job=new JobInfo();public Builder(int id,android.content.ComponentName c){job.id=id;}public Builder setRequiredNetworkType(int n){job.network=n;return this;}public Builder setPersisted(boolean b){job.persisted=b;return this;}public Builder setBackoffCriteria(long delay,int policy){return this;}public Builder setPeriodic(long p){job.period=p;return this;}public JobInfo build(){return job;}}}''',
'android/app/job/JobScheduler.java': '''package android.app.job;import java.util.*;
public class JobScheduler {public static final int RESULT_SUCCESS=1;public Map<Integer,JobInfo> jobs=new HashMap<>();public int schedules;public JobInfo getPendingJob(int id){return jobs.get(id);}public int schedule(JobInfo j){schedules++;jobs.put(j.id,j);return RESULT_SUCCESS;}public void cancel(int id){jobs.remove(id);}}''',
'android/net/NetworkCapabilities.java': 'package android.net;public class NetworkCapabilities {public static final int NET_CAPABILITY_INTERNET=1,NET_CAPABILITY_VALIDATED=2;public boolean validated=true;public boolean hasCapability(int n){return n==1||validated;}}',
'android/net/ConnectivityManager.java': 'package android.net;public class ConnectivityManager {public Network active=new Network();public Network getActiveNetwork(){return active;}public NetworkCapabilities getNetworkCapabilities(Network n){return n==null?null:n.caps;}}',
'android/net/Network.java': '''package android.net;import java.net.*;import java.io.*;import java.util.*;
public class Network {public NetworkCapabilities caps=new NetworkCapabilities();public Queue<Integer> responses=new ArrayDeque<>();public int requests;public List<String> urls=new ArrayList<>();public Runnable beforeResponse;
 public URLConnection openConnection(URL url){requests++;urls.add(url.toString());int value=responses.remove();if(beforeResponse!=null){Runnable r=beforeResponse;beforeResponse=null;r.run();}return new HttpURLConnection(url){public void disconnect(){}public boolean usingProxy(){return false;}public void connect(){}public int getResponseCode()throws IOException{if(value==-1){caps.validated=false;throw new SocketException("connection lost");}return value>=400?value:200;}public InputStream getInputStream(){return new ByteArrayInputStream(String.valueOf(value).getBytes());}};}}
''',
'android/os/SystemClock.java': 'package android.os;public class SystemClock {static long now;public static long elapsedRealtime(){return now+=2000;}}',
'android/text/TextUtils.java': 'package android.text;public class TextUtils {public static String join(CharSequence delimiter,Iterable<?> rows){StringBuilder b=new StringBuilder();for(Object row:rows){if(b.length()>0)b.append(delimiter);b.append(row);}return b.toString();}}',
'org/json/JSONArray.java': 'package org.json;public class JSONArray {int size;public JSONArray(int n){size=n;}public int length(){return size;}}',
'org/json/JSONObject.java': 'package org.json;public class JSONObject {int count;public JSONObject(String body){count=Integer.parseInt(body);}public JSONArray getJSONArray(String key){return new JSONArray(count);}}',
'org/traveler/therawatch/WatchJob.java': 'package org.traveler.therawatch;public class WatchJob {}',
'org/traveler/therawatch/L.java': 'package org.traveler.therawatch;public class L {public static String s(int id,Object... args){return "message-"+id;}}',
'org/traveler/therawatch/Alerts.java': 'package org.traveler.therawatch;public class Alerts {public static int delivered;public static void deliver(android.content.Context c,Store s,long revision){if(s.currentScope(revision)&&s.state().enabled){delivered+=Store.pending;Store.pending=0;}}}',
'org/traveler/therawatch/Store.java': '''package org.traveler.therawatch;import java.util.*;
public class Store implements AutoCloseable {
 public static class State {public boolean enabled=true,recoveryPending;public int interval=15;public long scopeRevision,lastCheck=1234;public String error="";}
 public static class Watch {public long key=1,started=1000,lastCheck=1234,scanStart,scanAbove,taxonId=47424,countryId,scopeRevision;public boolean baseline=true;public String name="Theraphosidae",scanSince="",error="";}
 static State saved;static List<Watch> rows;static int inserted,pending;static Runnable afterInsert;static void reset(){saved=new State();rows=new ArrayList<>();rows.add(new Watch());inserted=0;pending=0;afterInsert=null;Alerts.delivered=0;}
 public Store(android.content.Context c){}public void close(){}public State state(){return saved;}public List<Watch>watches(){return new ArrayList<>(rows);}public Watch watch(long id){for(Watch w:rows)if(w.key==id)return w;return null;}
 public static boolean sameWatch(Watch a,Watch b){return a!=null&&a.key==b.key&&a.started==b.started&&a.scopeRevision==b.scopeRevision;}
 public boolean needsBaseline(){for(Watch w:rows)if(!w.baseline)return true;return false;}public boolean currentScope(long revision){return saved.scopeRevision==revision;}public void recovery(boolean pending,long revision){if(currentScope(revision)&&saved.enabled)saved.recoveryPending=pending;}public void error(String s,long revision){if(currentScope(revision))saved.error=s;}
 public void beginScan(Watch w,long now){if(w.scanStart==0){w.scanStart=now;w.scanSince="2026-11-29";w.scanAbove=0;}}
 public int insert(org.json.JSONArray array,boolean baseline,Watch w){inserted+=array.length();w.scanAbove+=array.length();if(!baseline&&saved.enabled)pending+=array.length();if(afterInsert!=null)afterInsert.run();return array.length();}
 public void finishWatch(Watch w,long now){w.lastCheck=w.scanStart>0?w.scanStart:now;w.scanStart=0;w.scanAbove=0;w.scanSince="";w.baseline=true;}
 public void watchError(Watch w,String e){w.error=e;}public void success(long now,long revision){if(currentScope(revision)){saved.lastCheck=now;saved.error="";saved.recoveryPending=false;}}
}''',
'org/traveler/therawatch/RecoveryTest.java': '''package org.traveler.therawatch;
import android.content.Context;import android.net.Network;import java.util.concurrent.atomic.AtomicBoolean;
public class RecoveryTest {
 static void ok(boolean value,String message){if(!value)throw new AssertionError(message);}
 static Context reset(){Store.reset();return new Context();}
 static void check(Context c,boolean recovery)throws Exception{Engine.check(c,new AtomicBoolean(false),recovery,c.connectivity.active,true);}
 public static void main(String[] args)throws Exception{
  Context c=reset();Network net=c.connectivity.active;net.caps.validated=false;Scheduler.ensure(c,false);check(c,false);
  ok(net.requests==0,"offline check must make no HTTP request");ok(Store.saved.recoveryPending,"offline pending durable");ok(Store.saved.lastCheck==1234,"offline must retain successful timestamp");
  int schedules=c.jobs.schedules;for(int i=0;i<20;i++)Scheduler.recover(c);ok(c.jobs.schedules==schedules,"flapping must not enqueue duplicate jobs");
  ok(c.jobs.getPendingJob(Scheduler.RECOVERY).persisted&&c.jobs.getPendingJob(Scheduler.RECOVERY).network==1,"persisted OS network constraint");
  net.caps.validated=true;net.responses.add(3);check(c,true);ok(net.requests==1&&Store.inserted==3,"reconnection catches up once");ok(!Store.saved.recoveryPending,"successful recovery consumed");check(c,true);ok(net.requests==1,"stale queued recovery must not query again");check(c,false);ok(net.requests==1,"normal job following successful recovery must also coalesce");
  c=reset();net=c.connectivity.active;net.responses.add(200);net.responses.add(-1);check(c,false);Store.Watch w=Store.rows.get(0);
  ok(w.scanAbove==200&&w.scanStart>0&&w.lastCheck==1234,"mid-page failure preserves cursor and success point");ok(Store.saved.recoveryPending,"connection failure queued");
  net.caps.validated=true;net.responses.add(2);check(c,true);ok(net.urls.get(2).contains("id_above=200"),"recovery resumes pagination");ok(Store.inserted==202&&!Store.saved.recoveryPending,"no earlier-page refetch");
  c=reset();net=c.connectivity.active;Store.saved.recoveryPending=true;net.responses.add(503);check(c,true);
  ok(!Store.saved.recoveryPending&&Store.saved.lastCheck==1234,"HTTP error waits regular schedule without advancing success");check(c,true);ok(net.requests==1,"no rapid HTTP retry loop");
  c=reset();net=c.connectivity.active;Store.saved.recoveryPending=true;net.responses.add(1);check(c,false);check(c,true);ok(net.requests==1,"normal job completing first coalesces recovery");
  Store.saved.enabled=false;Scheduler.ensure(c,false);check(c,false);ok(c.jobs.jobs.isEmpty()&&net.requests==1,"pause cancels both jobs and prevents background requests");
  c=reset();Store.saved.recoveryPending=true;Scheduler.ensure(c,false);ok(c.jobs.getPendingJob(Scheduler.RECOVERY)!=null,"restart restores saved recovery");
  Store.rows.clear();Scheduler.ensure(c,false);ok(c.jobs.jobs.isEmpty(),"removing last taxon cancels jobs");
  c=reset();net=c.connectivity.active;net.responses.add(3);net.beforeResponse=()->Store.saved.scopeRevision++;check(c,false);ok(Store.inserted==0&&Store.saved.lastCheck==1234,"country change rejects stale response");
  c=reset();Store.saved.recoveryPending=true;try{Engine.check(c,new AtomicBoolean(true),true,c.connectivity.active,true);throw new AssertionError("cancellation ignored");}catch(InterruptedException expected){}ok(Store.saved.recoveryPending&&c.connectivity.active.requests==0,"cancelled recovery preserves pending state");
  c=reset();net=c.connectivity.active;net.responses.add(200);AtomicBoolean stopped=new AtomicBoolean();Store.afterInsert=()->stopped.set(true);
  try{Engine.check(c,stopped,false,net,true);throw new AssertionError("page cancellation ignored");}catch(InterruptedException expected){}
  ok(Alerts.delivered==200&&Store.pending==0&&net.requests==1,"interruption after saving a page still delivers without a second network request");
  ok(Store.rows.get(0).lastCheck==1234&&Store.rows.get(0).scanAbove==200,"delivery must not advance interrupted scan success point");
  c=reset();Store.pending=3;c.connectivity.active.caps.validated=false;check(c,false);ok(Alerts.delivered==3&&c.connectivity.active.requests==0,"offline exit drains already saved alerts without polling");
  c=reset();Store.pending=2;Store.saved.lastCheck=System.currentTimeMillis();check(c,false);ok(Alerts.delivered==2&&c.connectivity.active.requests==0,"coalesced scan must not strand pending alerts");
  c=reset();Store.pending=2;Store.saved.enabled=false;check(c,false);ok(Alerts.delivered==0&&Store.pending==2,"pause prevents final delivery");
  c=reset();net=c.connectivity.active;net.responses.add(1);Store.afterInsert=()->Store.saved.scopeRevision++;check(c,false);ok(Alerts.delivered==0,"scope guard also applies to final delivery");
  System.out.println("Passed: interrupted/offline/coalesced notification delivery; real Engine/Scheduler offline waiting, one-shot recovery, coalescing, cursor resume, HTTP backoff policy, pause/restart, stale scope and cancellation.");
 }
}'''
}
refs=set()
for name in ['Engine.java','Scheduler.java']:
 refs.update(re.findall(r'R\.string\.(\w+)',(production/name).read_text()))
sources['org/traveler/therawatch/R.java']='package org.traveler.therawatch;public class R {public static class string {'+''.join(f'public static final int {name}={i};' for i,name in enumerate(sorted(refs)))+'}}'
with tempfile.TemporaryDirectory(prefix='taxon-recovery-') as tmp:
 base=Path(tmp);files=[]
 for name,content in sources.items():
  p=base/name;p.parent.mkdir(parents=True,exist_ok=True);p.write_text(content);files.append(str(p))
 for name in ['Engine.java','Scheduler.java','NetworkState.java','Policy.java']:files.append(str(production/name))
 out=base/'classes';out.mkdir()
 subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8','-d',str(out),*files],check=True)
 subprocess.run(['java','-cp',str(out),'org.traveler.therawatch.RecoveryTest'],check=True)
