package org.traveler.therawatch;
import android.app.job.*;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
public class WatchJob extends JobService {
 private final ExecutorService executor=Executors.newSingleThreadExecutor();private final AtomicBoolean stopped=new AtomicBoolean(false);private Future<?> future;
 @Override public boolean onStartJob(JobParameters params){stopped.set(false);future=executor.submit(()->{boolean retry=false;try(Store store=new Store(this)){if(store.state().enabled)Engine.check(this,stopped);}catch(Exception e){retry=true;}final boolean again=retry;new Handler(Looper.getMainLooper()).post(()->{if(!stopped.get())jobFinished(params,again);});});return true;}
 @Override public boolean onStopJob(JobParameters p){stopped.set(true);if(future!=null)future.cancel(true);return true;}
 @Override public void onDestroy(){stopped.set(true);executor.shutdownNow();super.onDestroy();}
}
