package org.traveler.therawatch;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

/** Use public HTTPS deep links, with a web fallback and no installed-app scanning. */
final class ObservationLinks {
 static final int APP=1, WEB=2, UNAVAILABLE=0;
 private static final String[] PACKAGES={
  "org.inaturalist.android",
  "org.inaturalist.iNaturalistMobile"
 };

 static int open(Activity activity,long observationId){
  if(observationId<=0)return UNAVAILABLE;
  Uri uri=Uri.parse("https://www.inaturalist.org/observations/"+observationId);
  for(String packageName:PACKAGES){
   Intent intent=new Intent(Intent.ACTION_VIEW,uri)
       .addCategory(Intent.CATEGORY_BROWSABLE).setPackage(packageName);
   try{activity.startActivity(intent);return APP;}
   catch(ActivityNotFoundException|SecurityException ignored){
    // An installed version may not support observation URLs. Try the next route.
   }
  }
  try{
   activity.startActivity(new Intent(Intent.ACTION_VIEW,uri).addCategory(Intent.CATEGORY_BROWSABLE));
   return WEB;
  }catch(ActivityNotFoundException|SecurityException ignored){return UNAVAILABLE;}
 }
}
