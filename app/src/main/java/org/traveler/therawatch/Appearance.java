package org.traveler.therawatch;

import android.content.Context;
import android.content.res.Configuration;

/** Appearance is saved independently from observation and alert settings. */
final class Appearance {
 static final int SYSTEM=0, LIGHT=1, DARK=2;
 static String[] labels(){return new String[]{L.s(R.string.follow_system),L.s(R.string.light),L.s(R.string.dark)};}
 final boolean dark;
 final int background, surface, ink, muted, primary, onPrimary, secondary,
     outline, divider, placeholder, error, errorSurface, fresh, freshSurface, accentText;

 static int mode(Context context) {
  int value=context.getSharedPreferences("appearance",Context.MODE_PRIVATE).getInt("mode",SYSTEM);
  return value>=SYSTEM&&value<=DARK?value:SYSTEM;
 }
 static void save(Context context,int mode) {
  if(mode<SYSTEM||mode>DARK)throw new IllegalArgumentException("Unknown appearance mode");
  context.getSharedPreferences("appearance",Context.MODE_PRIVATE).edit().putInt("mode",mode).apply();
 }
 static boolean isDark(Context context) {
  int selected=mode(context);
  if(selected!=SYSTEM)return selected==DARK;
  return (context.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
 }
 Appearance(boolean dark) {
  this.dark=dark;
  background=dark?0xff151515:0xffffffff;
  surface=dark?0xff202020:0xffffffff;
  ink=dark?0xfff2f2f2:0xff1b1b1b;
  muted=dark?0xffaaaaaa:0xff606060;
  // iNaturalist's $inat-green. Dark text keeps small labels readable on this green.
  primary=0xff74ac00;
  onPrimary=0xff172100;
  accentText=dark?0xff74ac00:0xff466800;
  secondary=dark?0xff2b2b2b:0xffeeeeee;
  outline=dark?0xff606060:0xff999999;
  divider=dark?0xff383838:0xffdedede;
  placeholder=dark?0xff2b2b2b:0xffeeeeee;
  error=dark?0xffffb4ab:0xff9b2824;
  errorSurface=dark?0xff3b2423:0xffffeae7;
  fresh=accentText;
  freshSurface=dark?0xff283019:0xffedf4df;
 }
}
