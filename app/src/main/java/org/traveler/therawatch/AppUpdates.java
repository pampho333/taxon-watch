package org.traveler.therawatch;

import android.content.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.json.*;

/** Foreground-only release metadata checks; never downloads or installs an APK. */
final class AppUpdates {
 private static final String API="https://api.github.com/repos/pampho333/taxon-watch/releases/latest";
 private static boolean running;
 private static SharedPreferences prefs(Context c){return c.getApplicationContext().getSharedPreferences("app_updates",Context.MODE_PRIVATE);}
 static String installed(Context c){try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException e){return "";}}
 static String newerCached(Context c){String tag=prefs(c).getString("latest_tag","");return ReleasePolicy.newer(tag,installed(c))?tag:null;}
 static String pendingAutomatic(Context c){String tag=newerCached(c);return ReleasePolicy.shouldOpen(tag,installed(c),prefs(c).getString("opened_tag",""))?tag:null;}
 static void opened(Context c,String tag){prefs(c).edit().putString("opened_tag",tag).apply();}
 static synchronized boolean begin(Context c,boolean manual){
  if(running)return false;long now=System.currentTimeMillis();
  if(!manual&&!ReleasePolicy.due(now,prefs(c).getLong("attempted_at",0)))return false;
  running=true;prefs(c).edit().putLong("attempted_at",now).apply();return true;
 }
 static synchronized void finish(){running=false;}
 static void fetchAndCache(Context c)throws Exception {
  HttpURLConnection con=(HttpURLConnection)new URL(API).openConnection();
  con.setConnectTimeout(8000);con.setReadTimeout(8000);con.setInstanceFollowRedirects(false);
  con.setRequestProperty("Accept","application/vnd.github+json");con.setRequestProperty("X-GitHub-Api-Version","2022-11-28");
  con.setRequestProperty("User-Agent","TaxonWatch-Android/"+installed(c));
  try{
   int status=con.getResponseCode();if(status==404){prefs(c).edit().remove("latest_tag").apply();return;}
   if(status!=200)throw new IOException("GitHub HTTP "+status);
   String tag;
   try(InputStream in=con.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedException();if(out.size()+n>512*1024)throw new IOException("Release metadata too large");out.write(buffer,0,n);}
    tag=releaseTag(new JSONObject(out.toString(StandardCharsets.UTF_8.name())));
   }
   prefs(c).edit().putString("latest_tag",tag==null?"":tag).apply();
  }finally{con.disconnect();}
 }
 static String releaseTag(JSONObject release){
  String tag=release.optString("tag_name");boolean apk=false;JSONArray assets=release.optJSONArray("assets");
  if(assets!=null)for(int i=0;i<assets.length();i++){
   JSONObject asset=assets.optJSONObject(i);if(asset!=null&&asset.optString("name").toLowerCase(Locale.ROOT).endsWith(".apk")&&"uploaded".equals(asset.optString("state"))&&asset.optLong("size")>0){apk=true;break;}
  }
  return ReleasePolicy.eligible(tag,release.optString("html_url"),release.optBoolean("draft",true),release.optBoolean("prerelease",true),apk)?tag:null;
 }
}
