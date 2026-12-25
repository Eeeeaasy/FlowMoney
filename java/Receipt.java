package cn.flow.local;
import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.os.*;
import android.view.accessibility.*;
import java.util.*;

public class Receipt extends AccessibilityService {
 static volatile Receipt active;
 static String status(Context context){
  if(active!=null)return "已连接";
  try{
   String enabled=android.provider.Settings.Secure.getString(context.getContentResolver(),
    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
   if(enabled==null)return "未连接";
   ComponentName ours=new ComponentName(context,Receipt.class);
   for(String name:enabled.split(":"))
    if(ours.equals(ComponentName.unflattenFromString(name)))return "已开启 · 未连接";
   return "去开启";
  }catch(RuntimeException ignored){return "未连接";}
 }
 static final String WX="com.tencent.mm";
 final Handler h=new Handler(Looper.getMainLooper());
 int window=-1,remaining;
 boolean detail,offered,queued;
 protected void onServiceConnected(){super.onServiceConnected();connect();}
 void connect(){
  if(active!=null && active!=this)active.disconnect();
  active=this;
  Standby.refresh();
  Quick.connected();
 }
 public void onRebind(Intent intent){super.onRebind(intent);connect();}
 public void onInterrupt(){ /* No spoken feedback to interrupt. Keep the requested scan. */ }
 public boolean onUnbind(Intent intent){disconnect();return super.onUnbind(intent);}
 public void onDestroy(){disconnect();super.onDestroy();}
 void disconnect(){if(active==this){Quick.interrupted(this);active=null;Standby.refresh();}reset();}
 void reset(){if(active==null||active==this){Quick.gate.disconnect();}h.removeCallbacksAndMessages(null);window=-1;offered=false;queued=false;}
 void note(String message){
  String stamp=new java.text.SimpleDateFormat("HH:mm:ss",Locale.CHINA).format(new Date());
  getSharedPreferences("book",0).edit().putString("receiptNote",stamp+"  "+message).apply();
 }
 public void onAccessibilityEvent(AccessibilityEvent e){}
 void collect(AccessibilityNodeInfo node,StringBuilder out,int depth){
  if(depth>28||--remaining<0||node.isPassword()||node.isEditable()||out.length()>4096)return;
  if(node.isVisibleToUser()){
   CharSequence t=node.getText();
   if(t==null||t.length()==0)t=node.getContentDescription();
   if(t!=null&&t.length()<=4096)out.append(t).append('\n');
   CharSequence desc=node.getContentDescription();
   if(desc!=null&&desc!=t&&desc.length()<1024&&(desc.toString().contains("商品")||desc.toString().startsWith("【")||desc.toString().matches("(?s).*20[0-9]{2}[年/.-].*"))&&!desc.toString().equals(String.valueOf(t)))out.append(desc).append((char)10);
  }
  for(int i=0;i<node.getChildCount()&&remaining>0;i++){
   AccessibilityNodeInfo child=node.getChild(i);
   if(child!=null)try{collect(child,out,depth+1);}finally{child.recycle();}
  }
 }
}
