package org.traveler.therawatch;
import java.util.*;
/** Show an overlapping observation once, under its most specific watched taxon. */
final class FeedGroups {
 private static final List<String> RANKS=Arrays.asList("form","variety","subspecies","hybrid","species","complex","subsection","section","subgenus","genus","subtribe","tribe","supertribe","subfamily","family","superfamily","parvorder","infraorder","suborder","order","superorder","infraclass","subclass","class","superclass","subphylum","phylum","superphylum","subkingdom","kingdom","domain","stateofmatter");
 static int specificity(String rank){int i=RANKS.indexOf(rank);return i<0?RANKS.size():i;}
 static Store.Watch primary(List<Store.Watch> matches){
  Store.Watch best=null;
  for(Store.Watch w:matches)if(best==null||specificity(w.rank)<specificity(best.rank)
      ||specificity(w.rank)==specificity(best.rank)&&w.key<best.key)best=w;
  return best;
 }
 /** Partition the full saved-record window before applying per-group display limits. */
 static <T> Map<Long,List<T>> group(List<Store.Watch> watches,List<T> records,java.util.function.Function<T,List<Store.Watch>> matching){
  Map<Long,List<T>> groups=new LinkedHashMap<>();for(Store.Watch watch:watches)groups.put(watch.key,new ArrayList<>());
  for(T record:records){Store.Watch primary=primary(matching.apply(record));if(primary!=null&&groups.containsKey(primary.key))groups.get(primary.key).add(record);}
  return groups;
 }
}
