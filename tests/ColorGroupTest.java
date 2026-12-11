package org.traveler.therawatch;
import java.util.*;
public class ColorGroupTest {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 static Store.Watch watch(long key,String rank,int color){Store.Watch w=new Store.Watch();w.key=key;w.rank=rank;w.color=color;return w;}
 public static void main(String[] args){
  for(int color:TaxonColors.PALETTE)check(TaxonColors.parse(TaxonColors.hex(color))==color,"palette round trip");
  check(TaxonColors.parse("  00ff80 ")==0xff00ff80,"custom color with whitespace");
  for(String invalid:new String[]{"", "#123", "transparent", "#12345678", "#zzzzzz", "-12345"}){try{TaxonColors.parse(invalid);throw new AssertionError("accepted "+invalid);}catch(IllegalArgumentException expected){}}
  List<Store.Watch> all=new ArrayList<>();for(int i=0;i<10;i++){int color=TaxonColors.unused(all);for(Store.Watch w:all)check(w.color!=color,"distinct automatic colors");all.add(watch(i+1,"family",color));}
  Store.Watch family=watch(1,"family",TaxonColors.initial(1)),genus=watch(2,"genus",TaxonColors.initial(2)),species=watch(3,"species",TaxonColors.initial(3));
  check(FeedGroups.primary(Arrays.asList(family,genus,species))==species,"specific group wins");
  check(FeedGroups.primary(Arrays.asList(species,family,genus))==species,"membership order independent");
  check(FeedGroups.primary(Arrays.asList(family,genus))==genus,"removed species falls back to genus");
  check(FeedGroups.primary(Arrays.asList(watch(5,"genus",0),genus))==genus,"equal ranks have a stable key tie break");
  check(FeedGroups.primary(Collections.emptyList())==null,"no matching watch");
  List<Integer> busy=new ArrayList<>();for(int i=0;i<100;i++)busy.add(i);
  Store.Watch empty=watch(4,"order",0);
  Map<Long,List<Integer>> groups=FeedGroups.group(Arrays.asList(family,genus,empty),busy,i->i<95?Arrays.asList(family):Arrays.asList(family,genus));
  check(groups.get(family.key).size()==95&&groups.get(genus.key).equals(Arrays.asList(95,96,97,98,99)),"busy group must not hide a later taxon beyond first 80 candidates");
  check(groups.get(empty.key).isEmpty(),"empty taxa retain a reachable header");
  check(groups.values().stream().mapToInt(List::size).sum()==100,"overlapping groups do not duplicate records");
  check(new ArrayList<>(groups.keySet()).equals(Arrays.asList(1L,2L,4L)),"stable group order");
  Map<Long,List<Integer>> filtered=FeedGroups.group(Arrays.asList(family,genus),Arrays.asList(98,99),i->Arrays.asList(family,genus));
  check(filtered.get(family.key).isEmpty()&&filtered.get(genus.key).equals(Arrays.asList(98,99)),"filtered order and counts remain scoped");
  System.out.println("Passed: palette/custom colors, validation, automatic distinction, specific grouping, removal fallback and stable ties.");
 }
}
