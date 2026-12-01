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
}
