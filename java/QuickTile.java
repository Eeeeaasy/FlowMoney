package cn.flow.local;
import android.app.*;
import android.content.*;
import android.os.Build;
import android.service.quicksettings.TileService;
import android.widget.Toast;

public class QuickTile extends TileService {
 public void onClick(){
  super.onClick();
  long click=android.os.SystemClock.elapsedRealtime();
  if(isLocked())unlockAndRun(()->open(click));else open(click);
 }
 private void open(long click){
  Intent i=new Intent(this,Quick.class).putExtra("tileClick",click).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  if(Build.VERSION.SDK_INT>=34)
   startActivityAndCollapse(PendingIntent.getActivity(this,15,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  else startActivityAndCollapse(i);
 }
 static void add(Activity a){
  String help="下拉控制中心 → 编辑 → 找到「记一笔」并添加";
  if(Build.VERSION.SDK_INT>=33){
   try{
    int icon=a.getResources().getIdentifier("ic_quick","drawable",a.getPackageName());
    a.getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(a,QuickTile.class),
     "记一笔",android.graphics.drawable.Icon.createWithResource(a,icon),a.getMainExecutor(),
     result->Toast.makeText(a,result==2||result==1?"「记一笔」已添加到控制中心":help,Toast.LENGTH_LONG).show());
    return;
   }catch(RuntimeException ignored){}
  }
  Toast.makeText(a,help,Toast.LENGTH_LONG).show();
 }
}
