package org.traveler.therawatch;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
public final class Policy {
 public static long timestamp(String value) { try {return OffsetDateTime.parse(value).toInstant().toEpochMilli();} catch(Exception e) {try{return Instant.parse(value).toEpochMilli();}catch(Exception ignored){return 0;}} }
 public static boolean isNew(boolean baseline, boolean enabled, long created, long started) { return !baseline && enabled && created>0 && created>=started; }
 public static String sinceDay(long started,long lastCheck) { return Instant.ofEpochMilli(Math.max(started,lastCheck-48L*3600*1000)).atZone(ZoneOffset.UTC).toLocalDate().toString(); }
 public static int validInterval(int value) {return value==15||value==30||value==60||value==180?value:15;}
}
