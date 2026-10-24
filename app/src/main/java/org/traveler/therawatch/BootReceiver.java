package org.traveler.therawatch;
import android.content.*;
public class BootReceiver extends BroadcastReceiver { @Override public void onReceive(Context c,Intent i){String a=i.getAction();if(Intent.ACTION_BOOT_COMPLETED.equals(a)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)){try{Scheduler.ensure(c,false);}catch(Exception e){try(Store s=new Store(c)){s.error(L.s(R.string.restore_schedule_error));}}}}}
