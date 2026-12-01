package org.traveler.therawatch;
import android.app.job.*;
import android.net.Network;
import android.os.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
public class WatchJob extends JobService {
 private final ExecutorService executor=Executors.newSingleThreadExecutor();
 private final Map<Integer,Run> runs=new HashMap<>();
 private final Handler main=new Handler(Looper.getMainLooper());
 private static final class Run {final AtomicBoolean stopped=new AtomicBoolean();Future<?> future;}
 @Override public boolean onStartJob(JobParameters params){
  Run run=new Run();runs.put(params.getJobId(),run);
  Network network=Build.VERSION.SDK_INT>=28?params.getNetwork():null;
  run.future=executor.submit(()->{
   try{Engine.check(this,run.stopped,params.getJobId()==Scheduler.RECOVERY,network,true);}
   catch(Exception e){if(!run.stopped.get())try(Store store=new Store(this)){store.error(Engine.message(e));}}
   main.post(()->{
    if(run.stopped.get()||runs.get(params.getJobId())!=run)return;
    runs.remove(params.getJobId());
    boolean wait=false;
    try(Store store=new Store(this)){Store.State s=store.state();wait=params.getJobId()==Scheduler.RECOVERY&&s.enabled&&s.recoveryPending;}
    jobFinished(params,wait);
   });
  });return true;
 }
 @Override public boolean onStopJob(JobParameters params){
  Run run=runs.remove(params.getJobId());if(run!=null){run.stopped.set(true);if(run.future!=null)run.future.cancel(true);}
  try(Store store=new Store(this)){
   if(!NetworkState.available(this,null))store.recovery(true,store.state().scopeRevision);
   Scheduler.recover(this);return store.state().enabled;
  }
 }
 @Override public void onDestroy(){for(Run run:runs.values()){run.stopped.set(true);if(run.future!=null)run.future.cancel(true);}runs.clear();executor.shutdownNow();super.onDestroy();}
}
