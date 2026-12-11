"""Exercise the production release checker with host preferences and HTTP adapters.
These tests do not emulate Android lifecycle, browser intents or JSON parsing.
"""
from pathlib import Path
import subprocess, tempfile
root = Path(__file__).parents[1]
production = root / 'app/src/main/java/org/traveler/therawatch'
sources = {
'android/content/SharedPreferences.java': '''package android.content;import java.util.*;
public class SharedPreferences {Map<String,Object> values=new HashMap<>();public String getString(String k,String d){return (String)values.getOrDefault(k,d);}public long getLong(String k,long d){return (Long)values.getOrDefault(k,d);}public Editor edit(){return new Editor();}public class Editor {public Editor putString(String k,String v){values.put(k,v);return this;}public Editor putLong(String k,long v){values.put(k,v);return this;}public Editor remove(String k){values.remove(k);return this;}public void apply(){}}}''',
'android/content/Context.java': '''package android.content;public class Context {public static final int MODE_PRIVATE=0;public SharedPreferences preferences=new SharedPreferences();public android.content.pm.PackageManager manager=new android.content.pm.PackageManager();public Context getApplicationContext(){return this;}public SharedPreferences getSharedPreferences(String n,int m){return preferences;}public android.content.pm.PackageManager getPackageManager(){return manager;}public String getPackageName(){return "org.traveler.therawatch";}}''',
'android/content/pm/PackageManager.java': '''package android.content.pm;public class PackageManager {public static class NameNotFoundException extends Exception {}public PackageInfo info=new PackageInfo();public PackageInfo getPackageInfo(String n,int f)throws NameNotFoundException{return info;}}''',
'android/content/pm/PackageInfo.java': 'package android.content.pm;public class PackageInfo {public String versionName="1.7.2";}',
'org/json/JSONArray.java': '''package org.json;import java.util.*;public class JSONArray {List<JSONObject> rows=new ArrayList<>();public JSONArray put(JSONObject j){rows.add(j);return this;}public int length(){return rows.size();}public JSONObject optJSONObject(int i){return rows.get(i);}}''',
'org/json/JSONObject.java': '''package org.json;import java.util.*;public class JSONObject {public static JSONObject wire;Map<String,Object> values=new HashMap<>();public JSONObject(){}public JSONObject(String s){if(!"fixture".equals(s))throw new IllegalArgumentException("bad JSON fixture");values.putAll(wire.values);}public JSONObject put(String k,Object v){values.put(k,v);return this;}public String optString(String k){return (String)values.getOrDefault(k,"");}public JSONArray optJSONArray(String k){return (JSONArray)values.get(k);}public long optLong(String k){return ((Number)values.getOrDefault(k,0L)).longValue();}public boolean optBoolean(String k,boolean d){return (Boolean)values.getOrDefault(k,d);}}''',
'org/traveler/therawatch/UpdateTest.java': r'''package org.traveler.therawatch;
import android.content.Context;import org.json.*;import java.net.*;import java.io.*;
public class UpdateTest {
 static void ok(boolean v,String message){if(!v)throw new AssertionError(message);}
 static JSONObject asset(String name,String state,long size){return new JSONObject().put("name",name).put("state",state).put("size",size);}
 static JSONObject release(){return new JSONObject().put("tag_name","v1.7.3").put("html_url",ReleasePolicy.url("v1.7.3")).put("draft",false).put("prerelease",false).put("assets",new JSONArray().put(asset("TaxonWatch-1.7.3.apk","uploaded",100)));}
 static int status=200,requests;static String body="fixture";static FakeConnection last;
 static class FakeConnection extends HttpURLConnection {
  boolean disconnected;FakeConnection(URL u){super(u);}public void connect(){}public boolean usingProxy(){return false;}public void disconnect(){disconnected=true;}public int getResponseCode()throws IOException {requests++;if(status<0)throw new IOException("offline");return status;}public InputStream getInputStream(){return new ByteArrayInputStream(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
 }
 public static void main(String[] args)throws Exception {
  ok(ReleasePolicy.newer("v1.10.0","1.9.9"),"numeric minor ordering");ok(ReleasePolicy.newer("2.0.0","1.99.99"),"major ordering");ok(ReleasePolicy.newer("v1.7.3","1.7.2"),"patch ordering");
  ok(!ReleasePolicy.newer("v1.7.2","1.7.2")&&!ReleasePolicy.newer("1.7.1","1.7.2"),"same and older rejected");
  for(String bad:new String[]{null,"","v1.7.3-beta","1.7","1.7.3.0","01.7.3","1.7.999999999999","1.7.3/../../other","1.7.3?redirect=x"})ok(!ReleasePolicy.newer(bad,"1.7.2"),"invalid version rejected: "+bad);
  ok(ReleasePolicy.shouldOpen("v1.7.3","1.7.2","v1.7.2"),"new tag opens");ok(!ReleasePolicy.shouldOpen("v1.7.3","1.7.2","v1.7.3"),"same tag does not reopen");ok(!ReleasePolicy.shouldOpen("v1.7.3","1.7.3",""),"installed update does not reopen");
  long then=100000000L;ok(ReleasePolicy.due(then,0),"first check");ok(!ReleasePolicy.due(then+ReleasePolicy.CHECK_INTERVAL-1,then),"daily throttle");ok(ReleasePolicy.due(then+ReleasePolicy.CHECK_INTERVAL,then),"daily boundary");ok(ReleasePolicy.due(then-1,then),"clock rollback recovers");
  ok("v1.7.3".equals(AppUpdates.releaseTag(release())),"published APK accepted");
  ok(AppUpdates.releaseTag(release().put("draft",true))==null,"draft rejected");ok(AppUpdates.releaseTag(release().put("prerelease",true))==null,"prerelease rejected");ok(AppUpdates.releaseTag(new JSONObject())==null,"incomplete metadata rejected");
  ok(AppUpdates.releaseTag(release().put("html_url","https://example.com/releases/tag/v1.7.3"))==null,"foreign link rejected");
  for(JSONObject bad:new JSONObject[]{asset("source.zip","uploaded",100),asset("app.apk","starter",100),asset("app.apk","uploaded",0)})ok(AppUpdates.releaseTag(release().put("assets",new JSONArray().put(bad)))==null,"missing usable APK rejected");
  URL.setURLStreamHandlerFactory(protocol->"https".equals(protocol)?new URLStreamHandler(){protected URLConnection openConnection(URL u){last=new FakeConnection(u);return last;}}:null);
  Context c=new Context();JSONObject.wire=release();
  ok(AppUpdates.begin(c,false),"first auto check starts");ok(!AppUpdates.begin(c,true),"concurrent checks coalesce");AppUpdates.fetchAndCache(c);AppUpdates.finish();
  ok(requests==1&&last.disconnected&&last.getConnectTimeout()==8000&&!last.getInstanceFollowRedirects(),"bounded single metadata request");ok("api.github.com".equals(last.getURL().getHost()),"fixed API host");
  ok("v1.7.3".equals(AppUpdates.pendingAutomatic(c)),"new release pending");AppUpdates.opened(c,"v1.7.3");ok(AppUpdates.pendingAutomatic(c)==null,"browser return does not loop");ok("v1.7.3".equals(AppUpdates.newerCached(c)),"manual check can still revisit release");
  ok(!AppUpdates.begin(c,false),"second automatic check throttled");ok(AppUpdates.begin(c,true),"manual check bypasses throttle");AppUpdates.finish();
  c.manager.info.versionName="1.7.3";ok(AppUpdates.newerCached(c)==null,"updated installation ignores old cache");c.manager.info.versionName="1.7.2";
  for(int failure:new int[]{-1,403,500}){status=failure;try{AppUpdates.fetchAndCache(c);throw new AssertionError("failure accepted");}catch(IOException expected){}ok(last.disconnected&&"v1.7.3".equals(AppUpdates.newerCached(c)),"network failure retains cache and closes connection");}
  status=200;body="bad";try{AppUpdates.fetchAndCache(c);throw new AssertionError("malformed response accepted");}catch(IllegalArgumentException expected){}ok(last.disconnected,"malformed response closes connection");
  body=new String(new char[512*1024+1]);try{AppUpdates.fetchAndCache(c);throw new AssertionError("oversized response accepted");}catch(IOException expected){}ok(last.disconnected,"oversized response closes connection");
  body="fixture";JSONObject.wire=release().put("assets",new JSONArray());AppUpdates.fetchAndCache(c);ok(AppUpdates.newerCached(c)==null,"release without APK clears cache");
  JSONObject.wire=release();AppUpdates.fetchAndCache(c);status=404;AppUpdates.fetchAndCache(c);ok(AppUpdates.newerCached(c)==null&&last.disconnected,"removed release clears cache");
  System.out.println("Passed: numeric stable releases, APK readiness, daily throttling, manual checks, single-request coalescing, once-per-tag navigation, installed versions, cache and HTTP failures.");
 }
}'''
}
with tempfile.TemporaryDirectory(prefix='taxon-updates-') as tmp:
    base=Path(tmp); files=[]
    for name,content in sources.items():
        p=base/name; p.parent.mkdir(parents=True,exist_ok=True); p.write_text(content); files.append(str(p))
    files += [str(production/name) for name in ('ReleasePolicy.java','AppUpdates.java')]
    out=base/'classes'; out.mkdir()
    subprocess.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8','-d',str(out),*files],check=True)
    subprocess.run(['java','-cp',str(out),'org.traveler.therawatch.UpdateTest'],check=True)
