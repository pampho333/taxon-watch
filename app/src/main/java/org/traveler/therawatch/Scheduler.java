package org.traveler.therawatch;
import android.content.*;
import android.app.job.*;
public final class Scheduler {
 public static final int JOB=47424,RECOVERY=47425;
 private static JobInfo.Builder builder(Context c,int id){
  // Android waits for connectivity without waking this app to poll the network.
  return new JobInfo.Builder(id,new ComponentName(c,WatchJob.class))
      .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true)
      .setBackoffCriteria(30000,JobInfo.BACKOFF_POLICY_EXPONENTIAL);
 }
 public static synchronized void ensure(Context c,boolean replace){
  try(Store store=new Store(c)){
   Store.State s=store.state();JobScheduler scheduler=c.getSystemService(JobScheduler.class);
   if(!s.enabled||store.watches().isEmpty()){stop(c);return;}
   JobInfo current=scheduler.getPendingJob(JOB);long period=Policy.validInterval(s.interval)*60000L;
   if(replace||current==null||current.getIntervalMillis()!=period)schedule(scheduler,builder(c,JOB).setPeriodic(period).build());
   recover(c);
  }
 }
 public static synchronized void recover(Context c){
  try(Store store=new Store(c)){
   Store.State s=store.state();JobScheduler scheduler=c.getSystemService(JobScheduler.class);
   if(s.enabled&&s.recoveryPending&&!store.watches().isEmpty()&&scheduler.getPendingJob(RECOVERY)==null)
    schedule(scheduler,builder(c,RECOVERY).build());
  }
 }
 private static void schedule(JobScheduler scheduler,JobInfo job){if(scheduler.schedule(job)!=JobScheduler.RESULT_SUCCESS)throw new IllegalStateException(L.s(R.string.schedule_error));}
 public static synchronized void stop(Context c){JobScheduler scheduler=c.getSystemService(JobScheduler.class);scheduler.cancel(JOB);scheduler.cancel(RECOVERY);}
}
