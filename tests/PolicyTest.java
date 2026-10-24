import org.traveler.therawatch.Policy;
public class PolicyTest {
 public static void main(String[] args) {
  long start=Policy.timestamp("2026-10-06T09:00:00Z"),local=Policy.timestamp("2026-10-06T18:00:00+09:00");
  check(start==local,"timezone-equivalent uploads");
  check(!Policy.isNew(true,true,start+1,start),"baseline is silent");
  check(!Policy.isNew(false,false,start+1,start),"paused is silent");
  check(!Policy.isNew(false,true,start-1,start),"historical upload excluded");
  check(Policy.isNew(false,true,start,start),"new upload included");
  check(!Policy.isNew(false,true,Policy.timestamp("invalid"),start),"invalid date is not new");
  check(Policy.sinceDay(start,start+3600000).equals("2026-10-06"),"initial overlap bounded by start");
  check(Policy.sinceDay(start,start+7*86400000L).equals("2026-10-11"),"48 hour overlap after established watch");
  check(Policy.validInterval(1)==15&&Policy.validInterval(180)==180,"supported background periods");
  System.out.println("Passed: timezones, initial baseline, pause, historical records, new records, invalid dates, overlap, schedule bounds.");
 }
 static void check(boolean passed,String description){if(!passed)throw new AssertionError(description);}
}
