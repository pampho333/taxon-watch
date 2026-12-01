package org.traveler.therawatch;

import java.util.*;

final class TaxonColors {
 static final int[] PALETTE={0xff74ac00,0xff2676d9,0xffd25235,0xff9456c9,0xff008b85,
     0xffd18a00,0xffc34f89,0xff6b7d8c,0xff846044,0xff5062c5};
 static int initial(long key){return PALETTE[(int)Math.floorMod(key-1,PALETTE.length)];}
 static int unused(List<Store.Watch> watches){
  for(int color:PALETTE){boolean used=false;for(Store.Watch watch:watches)if(watch.color==color){used=true;break;}if(!used)return color;}
  return initial(watches.size()+1);
 }
 static String hex(int color){return String.format(Locale.ROOT,"#%06X",color&0xffffff);}
 static int parse(String value){
  String raw=value.trim();if(raw.startsWith("#"))raw=raw.substring(1);
  if(!raw.matches("[0-9a-fA-F]{6}"))throw new IllegalArgumentException("Expected six hexadecimal digits");
  return (int)(0xff000000L|Long.parseLong(raw,16));
 }
}
