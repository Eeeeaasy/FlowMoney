package cn.flow.local;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import android.accessibilityservice.AccessibilityService;
import com.googlecode.tesseract.android.TessBaseAPI;
import com.googlecode.tesseract.android.ResultIterator;
import java.io.*;

public class Quick extends Activity {
 static final ScanGate gate=new ScanGate();
 static final Handler retry=new Handler(Looper.getMainLooper());
 static long ticket,start;
 static android.content.Context app;
 static long now(){return SystemClock.elapsedRealtime();}
 protected void onCreate(Bundle b){
  super.onCreate(b);
  if(b==null)begin();
  finish();
 }
 protected void onNewIntent(android.content.Intent i){super.onNewIntent(i);begin();finish();}
 void begin(){
  app=getApplicationContext();
  long id=gate.begin(now());
  if(id==0){Toast.makeText(app,"正在处理上一笔，请稍候",Toast.LENGTH_SHORT).show();return;}
  ticket=id;start=now();
  retry.removeCallbacksAndMessages(null);
  retry.postDelayed(()->resumeRequest(id),450);
 }
 static void connected(){
  if(!gate.pending(ticket)||now()-start<450)return;
  final long id=ticket;
  retry.removeCallbacksAndMessages(null);
  retry.post(()->resumeRequest(id));
 }
 static void resumeRequest(long id){
  if(!gate.pending(id))return;
  Receipt service=Receipt.active;
  long time=now();
  if(service==null||!gate.valid(id,time)){
   boolean disabled="去开启".equals(Receipt.status(app));
   if(!disabled&&gate.valid(id,time)){
    if(time-start<650)Toast.makeText(app,"正在连接，请停留在付款详情页",Toast.LENGTH_SHORT).show();
    retry.postDelayed(()->resumeRequest(id),250);return;
   }
   gate.finish(id);
   String msg=disabled?"请在无障碍设置开启流记的付款页识别":
     service==null?"服务暂未连接，请到「我的 → 快捷记账」查看后台限制":"请求已过期，请重新点击记一笔";
   Toast.makeText(app,msg,Toast.LENGTH_LONG).show();return;
  }
  if(!gate.startRead(id,time))return;
  service.h.postDelayed(()->{
   if(gate.finish(id))notifyError(service,"识别超时，请再点一次记一笔");
  },ScanGate.READ_MS);
  attempt(service,id,6);
 }
 static void notifyError(Receipt s,String reason){
  Toast.makeText(s,"流记 · "+reason,Toast.LENGTH_LONG).show();
 }
 static void error(Receipt s,String reason){
  if(s==Receipt.active&&gate.finish(ticket))notifyError(s,reason);
 }
 static boolean live(Receipt s,long id){
  if(s!=Receipt.active||ticket!=id)return false;
  if(gate.valid(id,now()))return true;
  error(s,"请求已过期，请重新点击记一笔");return false;
 }
 static void attempt(Receipt s,long id,int retries){
  if(!live(s,id))return;
  try{read(s,id,retries);}
  catch(RuntimeException ex){
   if(retries>0)s.h.postDelayed(()->attempt(s,id,retries-1),220);
   else error(s,"页面暂时不可用，请重新打开付款详情页");
  }
 }
 static void read(Receipt s,long id,int retries){
  AccessibilityNodeInfo root=s.getRootInActiveWindow();
  String pkg=root==null?"":String.valueOf(root.getPackageName());
  boolean wx=Receipt.WX.equals(pkg);
  if(!wx&&!"com.eg.android.AlipayGphone".equals(pkg)){
   if(root!=null)root.recycle();
   if(retries>0)s.h.postDelayed(()->attempt(s,id,retries-1),220);
   else error(s,"请停留在微信或支付宝的单笔详情页，再点记一笔");
   return;
  }
  int window=root.getWindowId();
  StringBuilder text=new StringBuilder();
  try{s.remaining=220;s.collect(root,text,0);}finally{root.recycle();}
  Details info=Details.parse(text.toString());
  if(info.blocked){error(s,"请打开已完成的单笔交易，内部转账不计收支");return;}
  String from=wx?"微信":"支付宝";
  if(info.amount>0&&(Build.VERSION.SDK_INT<30||(!wx||!info.date.isEmpty()||info.group)&&(!info.desc.isEmpty()||info.side==2))){done(s,from,info.amount,info);return;}
  if(Build.VERSION.SDK_INT<30){error(s,"未读到金额，截屏识别需要安卓 11 或以上");return;}
  Capture.take(s,from,pkg,window,info);
 }
 static void done(Receipt s,String from,long value,Details info){
  if(!live(s,ticket))return;
  try{
   String draft=new org.json.JSONObject().put("ch",from).put("v",value).put("name","")
    .put("desc",info.desc).put("side",info.side).put("date",info.date).put("time",info.time).toString();
   s.startActivity(new android.content.Intent(s,Main.Confirm.class)
    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
    .putExtra("draft",draft));
   gate.finish(ticket);
  }catch(Exception e){error(s,"无法打开记账面板");}
 }
 static class Capture {
  static boolean same(Receipt s,String pkg,int window){
   AccessibilityNodeInfo n;
   try{n=s.getRootInActiveWindow();}catch(RuntimeException e){return false;}
   if(n==null)return false;
   try{return s==Receipt.active&&window==n.getWindowId()&&pkg.equals(String.valueOf(n.getPackageName()));}
   finally{n.recycle();}
  }
  static void fallback(Receipt s,String from,String pkg,int window,Details info,String reason){
   if(info.amount>0&&same(s,pkg,window))done(s,from,info.amount,info);
   else error(s,reason);
  }
  static void take(Receipt s,String from,String pkg,int window,Details info){
   final long id=ticket;
   try{
    s.takeScreenshot(0,s.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
     public void onFailure(int code){if(live(s,id))fallback(s,from,pkg,window,info,"系统无法截取此页，请换到单笔账单详情重试");}
     public void onSuccess(AccessibilityService.ScreenshotResult shot){
      try(android.hardware.HardwareBuffer buffer=shot.getHardwareBuffer()){
       if(!live(s,id))return;
       if(!same(s,pkg,window)){error(s,"页面已切换，请重新点击");return;}
       Bitmap image=Bitmap.wrapHardwareBuffer(buffer,shot.getColorSpace());
       if(image==null){fallback(s,from,pkg,window,info,"无法读取画面");return;}
       Bitmap copy=image.copy(Bitmap.Config.ARGB_8888,false);image.recycle();
       Toast.makeText(s,"正在本机识别账单…",Toast.LENGTH_SHORT).show();
       new Thread(()->{
        try{
         long value=info.amount>0?info.amount:ocr(s,copy,info.group);
         if(Receipt.WX.equals(pkg)&&!info.group&&info.date.isEmpty()){
          try{
           int w=copy.getWidth(),h=copy.getHeight();
           int[] pixels=new int[w*h];
           copy.getPixels(pixels,0,w,0,0,w,h);
           PaidAt.apply(info,PaidAt.scan(pixels,w,h));
          }catch(RuntimeException ignored){}
         }
         if(info.desc.isEmpty()&&info.side!=2&&value>0){
          try{info.desc=ProductImage.read(s,copy,info.group);}
          catch(Exception|LinkageError ignored){}
         }
         s.h.post(()->{
          if(!live(s,id))return;
          if(same(s,pkg,window))done(s,from,value,info);
          else error(s,"已离开付款页面，本次识别已取消");
         });
        }catch(Exception|LinkageError|OutOfMemoryError ex){s.h.post(()->{if(live(s,id))fallback(s,from,pkg,window,info,"此设备无法使用离线识别");});}
        finally{copy.recycle();}
       }).start();
      }catch(RuntimeException|OutOfMemoryError ex){fallback(s,from,pkg,window,info,"系统无法读取此页");}
     }
    });
   }catch(RuntimeException|OutOfMemoryError ex){fallback(s,from,pkg,window,info,"截屏不可用，请检查付款页识别权限");}
  }
  static long ocr(Receipt s,Bitmap screen,boolean group)throws IOException{
   File dir=new File(s.getFilesDir(),"ocr/tessdata");dir.mkdirs();
   File model=new File(dir,"eng.traineddata");
   if(model.length()!=21876550){
    try(InputStream in=s.getAssets().open("eng.traineddata");OutputStream out=new FileOutputStream(model)){
     byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
    }
   }
   Bitmap crop;
   {
    int w=screen.getWidth(),h=screen.getHeight();int[] data=new int[w*h];
    screen.getPixels(data,0,w,0,0,w,h);
    int[] b=AmountImage.groupBand(data,w,h);
    if(b==null){
     if(group)return 0;
     crop=Bitmap.createBitmap(screen,0,h/10,w,h*47/100);
    }else{
    crop=Bitmap.createBitmap(screen,b[0],b[1],b[2]-b[0],b[3]-b[1]);
    int[] colors=new int[crop.getWidth()*crop.getHeight()];
    crop.getPixels(colors,0,crop.getWidth(),0,0,crop.getWidth(),crop.getHeight());
    for(int i=0;i<colors.length;i++)colors[i]=AmountImage.green(colors[i])?0xff111111:0xffffffff;
    Bitmap contrast=Bitmap.createBitmap(colors,crop.getWidth(),crop.getHeight(),Bitmap.Config.ARGB_8888);
    crop.recycle();crop=contrast;
    }
   }
   TessBaseAPI api=new TessBaseAPI();
   try{
    if(!api.init(dir.getParent()+"/","eng"))throw new IOException();
    api.setPageSegMode(11);api.setImage(crop);api.getUTF8Text();
    ResultIterator it=api.getResultIterator();
    Rect best=null;int bestHeight=0,secondHeight=0;
    if(it==null)return 0;
    try{
     it.begin();
     do{
      String text=it.getUTF8Text(2);
      if(Parse.ocrAmount(text)<=0||it.confidence(2)<45)continue;
      Rect line=it.getBoundingRect(2);
      if(line.height()>bestHeight){secondHeight=bestHeight;bestHeight=line.height();best=new Rect(line);}
      else secondHeight=Math.max(secondHeight,line.height());
     }while(it.next(2));
    }finally{it.delete();}
    if(best==null||secondHeight>bestHeight*0.8)return 0;
    int pad=Math.max(5,best.height()/5);
    best.left=Math.max(0,best.left-pad);best.right=Math.min(crop.getWidth(),best.right+pad);
    best.top=Math.max(0,best.top-pad);best.bottom=Math.min(crop.getHeight(),best.bottom+pad);
    Bitmap region=Bitmap.createBitmap(crop,best.left,best.top,best.width(),best.height());
    int[] pixels=new int[region.getWidth()*region.getHeight()];
    region.getPixels(pixels,0,region.getWidth(),0,0,region.getWidth(),region.getHeight());
    int start=AmountImage.numberStart(pixels,region.getWidth(),region.getHeight());
    Bitmap line=start>0?Bitmap.createBitmap(region,start,0,region.getWidth()-start,region.getHeight()):region;
    if(line!=region)region.recycle();
    Bitmap scaled=Bitmap.createScaledBitmap(line,line.getWidth()*2,line.getHeight()*2,true);
    Bitmap gray=Bitmap.createBitmap(scaled.getWidth(),scaled.getHeight(),Bitmap.Config.ARGB_8888);
    try{
     Canvas canvas=new Canvas(gray);Paint paint=new Paint();
     ColorMatrix cm=new ColorMatrix();cm.setSaturation(0);paint.setColorFilter(new ColorMatrixColorFilter(cm));
     canvas.drawBitmap(scaled,0,0,paint);
     long[] values=new long[3];int[] confidence=new int[3];
     Bitmap[] versions={line,scaled,gray};
     api.setPageSegMode(7);
     for(int i=0;i<3;i++){
      api.setImage(versions[i]);values[i]=Parse.ocrAmount(api.getUTF8Text());confidence[i]=api.meanConfidence();
     }
     return Parse.agree(values[0],confidence[0],values[1],confidence[1],values[2],confidence[2]);
    }finally{if(scaled!=line)scaled.recycle();line.recycle();gray.recycle();}
   }finally{api.end();crop.recycle();}
  }
 }
}
