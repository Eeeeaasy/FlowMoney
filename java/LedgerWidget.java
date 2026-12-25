package cn.flow.local;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;
import java.util.concurrent.*;

public class LedgerWidget extends AppWidgetProvider {
 static final ExecutorService worker=Executors.newSingleThreadExecutor();
 static void pin(Context c){
  AppWidgetManager wm=AppWidgetManager.getInstance(c);
  if(wm.isRequestPinAppWidgetSupported()&&wm.requestPinAppWidget(new ComponentName(c,LedgerWidget.class),null,null))return;
  Toast.makeText(c,"长按桌面，在小组件中选择流记",Toast.LENGTH_LONG).show();
 }
 public void onUpdate(Context c,AppWidgetManager wm,int[] ids){
  PendingResult p=goAsync();
  worker.execute(()->{try{paint(c);}finally{p.finish();}});
 }
 static void refresh(Context c){worker.execute(()->paint(c.getApplicationContext()));}
 static String cash(long n){return String.format(Locale.CHINA,"¥%,.2f",n/100.0);}
 static void paint(Context c){
  AppWidgetManager wm=AppWidgetManager.getInstance(c);
  ComponentName provider=new ComponentName(c,LedgerWidget.class);
  if(wm.getAppWidgetIds(provider).length==0)return;
  Calendar cal=Calendar.getInstance();
  int ym=cal.get(Calendar.YEAR)*100+cal.get(Calendar.MONTH)+1;
  long month=0,today=0;
  if(c.getDatabasePath("flow.db").exists()){
   try(SQLiteDatabase db=SQLiteDatabase.openDatabase(c.getDatabasePath("flow.db").getPath(),null,SQLiteDatabase.OPEN_READONLY);
       Cursor cur=db.rawQuery("SELECT payload FROM ledger",null)){
    while(cur.moveToNext()){
     JSONObject r=new JSONObject(cur.getString(0));
     long v=r.optLong("v");
     if(v>=0||r.optInt("ym")!=ym)continue;
     month-=v;if(r.optInt("day")==cal.get(Calendar.DAY_OF_MONTH))today-=v;
    }
   }catch(Exception ex){return;}
  }
  RemoteViews view=new RemoteViews(c.getPackageName(),R.layout.ledger_widget);
  view.setTextViewText(R.id.widget_today,cash(today));
  view.setTextViewText(R.id.widget_month,"本月支出   "+cash(month));
  for(int n=0;n<2;n++){
   Intent i=new Intent(c,Main.class).setAction(n==1?"cn.flow.ADD":"cn.flow.OPEN").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
   view.setOnClickPendingIntent(n==1?R.id.widget_add:R.id.widget_open,PendingIntent.getActivity(c,n,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
  }
  wm.updateAppWidget(provider,view);
 }
}
