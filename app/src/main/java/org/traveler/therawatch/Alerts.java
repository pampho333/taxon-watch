package org.traveler.therawatch;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.content.pm.PackageManager;
import java.util.*;
import org.json.JSONObject;
public final class Alerts {
 public static final String CHANNEL="new_observations";
 public static void channel(Context c){NotificationChannel channel=new NotificationChannel(CHANNEL,L.s(R.string.channel_name),NotificationManager.IMPORTANCE_DEFAULT);channel.setDescription(L.s(R.string.channel_description));c.getSystemService(NotificationManager.class).createNotificationChannel(channel);}
 public static boolean allowed(Context c){channel(c);if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)return false;NotificationManager m=c.getSystemService(NotificationManager.class);return m.areNotificationsEnabled()&&m.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;}
 private static PendingIntent open(Context c,int id){Intent i=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);return PendingIntent.getActivity(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 public static void clearObservations(Context c){c.getSystemService(NotificationManager.class).cancel(47424);}
 public static void deliver(Context c,Store store,long revision){synchronized(Store.SCOPE_LOCK){if(!store.currentScope(revision)||!store.state().enabled||!allowed(c))return;List<JSONObject> rows=store.pending();if(rows.isEmpty())return;Notification.InboxStyle style=new Notification.InboxStyle();for(int i=0;i<Math.min(6,rows.size());i++){JSONObject o=rows.get(i);style.addLine(L.name(o)+" · "+L.place(o));}style.setSummaryText(L.s(R.string.notification_hint));String title=L.s(R.string.notification_count,rows.size());Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setColor(0xff74ac00).setContentTitle(title).setContentText(L.name(rows.get(0))+" · "+L.place(rows.get(0))).setStyle(style).setContentIntent(open(c,1)).setAutoCancel(true).setCategory(Notification.CATEGORY_STATUS).setVisibility(Notification.VISIBILITY_PRIVATE).build();try{c.getSystemService(NotificationManager.class).notify(47424,n);store.delivered(rows);}catch(SecurityException ignored){} }}
 public static void test(Context c){if(!allowed(c))return;Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setColor(0xff74ac00).setContentTitle(L.s(R.string.test_title)).setContentText(L.s(R.string.test_body)).setContentIntent(open(c,2)).setAutoCancel(true).build();c.getSystemService(NotificationManager.class).notify(47425,n);}
}
