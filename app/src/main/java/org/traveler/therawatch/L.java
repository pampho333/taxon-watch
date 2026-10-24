package org.traveler.therawatch;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import java.util.Locale;
import org.json.JSONObject;

/** Resource-backed app language, independent of monitoring data and appearance. */
final class L {
 private static Context app,localized;
 private static String cachedTag="";
 private L(){}
 static synchronized void init(Context context){app=context.getApplicationContext();localized=null;}
 static int mode(Context c){int m=c.getSharedPreferences("language",Context.MODE_PRIVATE).getInt("mode",0);return m>=0&&m<=2?m:0;}
 static synchronized void save(Context c,int mode){
  if(mode<0||mode>2)throw new IllegalArgumentException("Unknown language mode");
  c.getSharedPreferences("language",Context.MODE_PRIVATE).edit().putInt("mode",mode).apply();localized=null;
 }
 static Locale resolve(int mode,Locale system){
  if(mode==1)return Locale.ENGLISH;
  if(mode==2)return Locale.KOREAN;
  return "ko".equals(system.getLanguage())?Locale.KOREAN:Locale.ENGLISH;
 }
 private static Locale locale(Context c){return resolve(mode(c),Resources.getSystem().getConfiguration().getLocales().get(0));}
 static Locale locale(){return locale(app);}
 static Context wrap(Context base){
  Configuration config=new Configuration(base.getResources().getConfiguration());config.setLocale(locale(base));
  return base.createConfigurationContext(config);
 }
 private static synchronized Context context(){
  String tag=locale().toLanguageTag();
  if(localized==null||!cachedTag.equals(tag)){localized=wrap(app);cachedTag=tag;}
  return localized;
 }
 static String s(int resource,Object... args){return context().getString(resource,args);}
 static String[] languageLabels(){return new String[]{s(R.string.follow_system),"English","한국어"};}
 static String country(Store.State state){return state.countryId==0?s(R.string.worldwide):Countries.label(state.countryName,locale());}
 private static String fallback(String value,String old,int resource){return value.isEmpty()||value.equals(old)?s(resource):value;}
 static String name(JSONObject o){return fallback(o.optString("name"),"미동정",R.string.unidentified);}
 static String place(JSONObject o){return fallback(o.optString("place"),"위치 정보 없음",R.string.no_location);}
 static String observed(JSONObject o){return fallback(o.optString("observed"),"날짜 정보 없음",R.string.no_date);}
 static String common(String common){return common.equals("타란툴라과")?s(R.string.tarantulas):common;}

 // Saved errors from an earlier language/version are translated at display time.
 static String storedError(String error){
  if(error==null||error.isEmpty())return error;
  Configuration ko=new Configuration(app.getResources().getConfiguration());ko.setLocale(Locale.KOREAN);
  Configuration en=new Configuration(ko);en.setLocale(Locale.ENGLISH);
  Resources kr=app.createConfigurationContext(ko).getResources(),english=app.createConfigurationContext(en).getResources();
  int[] ids={R.string.restore_schedule_error,R.string.remaining_taxa,R.string.next_page_error,R.string.scan_continues,R.string.scan_interrupted,R.string.rate_limited,R.string.response_too_large,R.string.no_internet,R.string.connection_timeout,R.string.check_failed,R.string.schedule_error,R.string.check_error};
  for(int id:ids){String value=s(id);error=error.replace(kr.getString(id),value).replace(english.getString(id),value);}
  java.util.regex.Matcher http=java.util.regex.Pattern.compile("iNaturalist (?:연결 오류|connection error) \\((\\d+)\\)").matcher(error);
  StringBuffer translated=new StringBuffer();
  while(http.find())http.appendReplacement(translated,java.util.regex.Matcher.quoteReplacement(s(R.string.http_error,Integer.parseInt(http.group(1)))));
  http.appendTail(translated);return translated.toString();
 }
}
