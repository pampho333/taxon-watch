package org.traveler.therawatch;
import android.content.*;
import android.app.job.*;
public final class Scheduler {
 public static final int JOB=47424;
 public static void ensure(Context c,boolean replace){try(Store store=new Store(c)){Store.State s=store.state();JobScheduler scheduler=c.getSystemService(JobScheduler.class);if(!s.enabled||store.watches().isEmpty()){scheduler.cancel(JOB);return;}JobInfo current=scheduler.getPendingJob(JOB);long period=Policy.validInterval(s.interval)*60L*1000;if(!replace&&current!=null&&current.getIntervalMillis()==period)return;JobInfo job=new JobInfo.Builder(JOB,new ComponentName(c,WatchJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(period).setBackoffCriteria(60000,JobInfo.BACKOFF_POLICY_EXPONENTIAL).build();if(scheduler.schedule(job)!=JobScheduler.RESULT_SUCCESS)throw new IllegalStateException(L.s(R.string.schedule_error));}}
 public static void stop(Context c){c.getSystemService(JobScheduler.class).cancel(JOB);}
}
