package org.traveler.therawatch;
import org.json.*;
import java.net.URLEncoder;
import java.util.*;

/** Country choices are canonical iNaturalist places, never location-text matches. */
public final class Countries {
 private Countries(){}
 static String query(String text){
  String q=text.trim();
  if(q.isEmpty()||q.length()>150)throw new IllegalArgumentException("Enter a country name of up to 150 characters.");
  if(q.equals("한국")||q.equals("대한민국"))return "South Korea";
  if(q.equals("북한"))return "North Korea";
  if(q.equalsIgnoreCase("UK"))return "United Kingdom";
  if(q.equalsIgnoreCase("USA"))return "United States";
  for(String code:Locale.getISOCountries()){
   Locale country=new Locale("",code);
   if(q.equalsIgnoreCase(code)||q.equals(country.getDisplayCountry(Locale.KOREAN)))return country.getDisplayCountry(Locale.ENGLISH);
  }
  return q;
 }
 static String label(String name,Locale display){
  for(String code:Locale.getISOCountries()){
   Locale country=new Locale("",code);
   if(name.equalsIgnoreCase(country.getDisplayCountry(Locale.ENGLISH))||name.equals(country.getDisplayCountry(Locale.KOREAN)))return country.getDisplayCountry(display);
  }
  return name;
 }
 public static List<JSONObject> search(String text)throws Exception {
  if(text.trim().isEmpty()||text.trim().length()>150)throw new IllegalArgumentException(L.s(R.string.country_query_error));
  JSONArray results=Engine.fetch("https://api.inaturalist.org/v1/places/autocomplete?q="+URLEncoder.encode(query(text),"UTF-8")+"&per_page=30&locale="+L.locale().getLanguage()).getJSONArray("results");
  List<JSONObject> countries=new ArrayList<>();Set<Long> ids=new HashSet<>();
  for(int i=0;i<results.length();i++){
   JSONObject p=results.getJSONObject(i);long id=p.optLong("id");String name=p.optString("name","");
   // optInt alone would turn a missing/null admin level into zero (a false country).
   if(id>0&&!p.isNull("admin_level")&&p.optInt("admin_level",-1)==0&&!name.isEmpty()&&ids.add(id)){
    p.put("label",label(name,L.locale()));countries.add(p);
   }
  }
  String wanted=query(text);countries.sort((a,b)->Boolean.compare(b.optString("name").equalsIgnoreCase(wanted),a.optString("name").equalsIgnoreCase(wanted)));
  return countries;
 }
}
