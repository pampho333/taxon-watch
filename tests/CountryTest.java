package org.traveler.therawatch;
public class CountryTest {
 public static void main(String[] args){
  check(Countries.query(" 태국 ").equals("Thailand"),"Korean country name");
  check(Countries.query("한국").equals("South Korea"),"Korean alias");
  check(Countries.query("대한민국").equals("South Korea"),"Korean official name");
  check(Countries.query("JP").equals("Japan"),"ISO country code");
  check(Countries.query("USA").equals("United States"),"US alias");
  check(Countries.query("United States").equals("United States"),"English preserved");
  try{Countries.query("  ");throw new AssertionError("empty query accepted");}catch(IllegalArgumentException expected){}
  check(Countries.label("태국",java.util.Locale.ENGLISH).equals("Thailand"),"legacy Korean country displays in English");
  check(Countries.label("Thailand",java.util.Locale.KOREAN).equals("태국"),"English country displays in Korean");
  check(Countries.label("South Korea",java.util.Locale.ENGLISH).equals("South Korea"),"English country retained");
  check(L.resolve(0,java.util.Locale.KOREA).equals(java.util.Locale.KOREAN),"system Korean");
  check(L.resolve(0,java.util.Locale.JAPAN).equals(java.util.Locale.ENGLISH),"unsupported system locale falls back to English");
  check(L.resolve(1,java.util.Locale.KOREA).equals(java.util.Locale.ENGLISH),"explicit English overrides Korean system");
  check(L.resolve(2,java.util.Locale.US).equals(java.util.Locale.KOREAN),"explicit Korean overrides English system");
  Store.Watch old=new Store.Watch(),current=new Store.Watch();old.key=current.key=7;old.started=current.started=10000;
  old.taxonId=47424;old.countryId=6967;old.scanSince="2026-10-09";old.scanAbove=123;
  check(Store.sameWatch(current,old),"same scope accepted");
  current.scopeRevision=1;
  check(!Store.sameWatch(current,old),"same timestamp country switch rejects stale insert");
  current.scopeRevision=0;current.key=8;
  check(!Store.sameWatch(current,old),"removed/re-added watcher rejects stale insert");
  check(!Store.sameWatch(null,old),"removed watcher rejected");
  String baseline=Engine.observationsUrl(old,true),next=Engine.observationsUrl(old,false);
  check(baseline.contains("taxon_id=47424")&&baseline.contains("place_id=6967"),"baseline taxon and country");
  check(!baseline.contains("created_d1")&&!baseline.contains("id_above"),"baseline ignores stale cursor");
  check(next.contains("place_id=6967")&&next.contains("id_above=123")&&next.contains("created_d1=2026-10-09"),"incremental country and pagination");
  old.countryId=0;
  check(!Engine.observationsUrl(old,true).contains("place_id")&&!Engine.observationsUrl(old,false).contains("place_id"),"world removes country constraint");
  System.out.println("Passed: country names, stale response isolation, country-filtered baseline/pagination, world reset.");
 }
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
