package org.traveler.therawatch;

import java.util.regex.*;

/** Version and navigation rules shared by automatic and manual update checks. */
final class ReleasePolicy {
 static final String RELEASES="https://github.com/pampho333/taxon-watch/releases";
 static final long CHECK_INTERVAL=24*60*60*1000L;
 private static final Pattern STABLE=Pattern.compile("v?(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})");
 static int[] parts(String version){
  if(version==null)return null;Matcher match=STABLE.matcher(version);if(!match.matches())return null;
  return new int[]{Integer.parseInt(match.group(1)),Integer.parseInt(match.group(2)),Integer.parseInt(match.group(3))};
 }
 static boolean newer(String candidate,String installed){
  int[] a=parts(candidate),b=parts(installed);if(a==null||b==null)return false;
  for(int i=0;i<3;i++)if(a[i]!=b[i])return a[i]>b[i];return false;
 }
 static boolean due(long now,long attempted){return attempted<=0||now<attempted||now-attempted>=CHECK_INTERVAL;}
 static boolean shouldOpen(String candidate,String installed,String opened){return newer(candidate,installed)&&!candidate.equals(opened);}
 static String url(String tag){if(parts(tag)==null)throw new IllegalArgumentException("Invalid stable version");return RELEASES+"/tag/"+tag;}
 static boolean eligible(String tag,String url,boolean draft,boolean prerelease,boolean apkReady){
  return !draft&&!prerelease&&apkReady&&parts(tag)!=null&&url(tag).equals(url);
 }
}
