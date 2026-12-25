package cn.flow.local;
import android.app.*;
import android.content.*;
import android.os.IBinder;
import android.widget.Toast;

/** Optional ongoing shortcut. Only Quick may initiate a scan. */
public final class Standby extends Service {
 static volatile Standby running;
 static final String CHANNEL="quick_entry";
 static final int ID=251;
 static void enable(Activity a){
  try{
   a.startForegroundService(new Intent(a,Standby.class));
  }catch(RuntimeException e){
   Toast.makeText(a,"稳定模式启动失败，请检查后台限制",Toast.LENGTH_LONG).show();
  }
 }
 static void refresh(){
  Standby service=running;
  if(service!=null)service.display();
 }
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int startId){
  if(i!=null&&"stop".equals(i.getAction())){
   stopSelf();return START_NOT_STICKY;
  }
  return display()?START_STICKY:START_NOT_STICKY;
 }
 boolean display(){
  try{
   NotificationManager nm=getSystemService(NotificationManager.class);
   nm.createNotificationChannel(new NotificationChannel(CHANNEL,"快捷记账",NotificationManager.IMPORTANCE_LOW));
   if(!nm.areNotificationsEnabled()||nm.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE)
    throw new IllegalStateException();
   int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
   PendingIntent quick=PendingIntent.getActivity(this,31,new Intent(this,Quick.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),flags);
   PendingIntent stop=PendingIntent.getService(this,32,new Intent(this,Standby.class).setAction("stop"),flags);
   String state=Receipt.status(this);
   Notification n=new Notification.Builder(this,CHANNEL)
    .setSmallIcon(R.drawable.ic_quick).setContentTitle("流记 · 记一笔")
    .setContentText("去开启".equals(state)?"付款页识别未开启":"付款页识别"+state+" · 点此识别当前账单")
    .setContentIntent(quick).setOnlyAlertOnce(true).setOngoing(true).setShowWhen(false)
    .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"关闭稳定模式",stop).build()).build();
   startForeground(ID,n);
   running=this;
   return true;
  }catch(RuntimeException e){
   stopSelf();
   Toast.makeText(this,"无法显示快捷入口，请检查通知权限和后台限制",Toast.LENGTH_LONG).show();
   return false;
  }
 }
 public void onDestroy(){
  if(running==this)running=null;
  stopForeground(STOP_FOREGROUND_REMOVE);
  super.onDestroy();
 }
}
