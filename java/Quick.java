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
 static final long SETTLE_MS=160;
 final Handler ui=new Handler(Looper.getMainLooper());
 android.app.AlertDialog panel;
 long waitingUntil;
 boolean waiting;
 ScanTrace request;
 static ScanTrace trace;
 static void record(ScanTrace t,String status){
  if(t==null)return;
  String row=t.finish(status,now());
  if(row==null)return;
  android.content.SharedPreferences prefs=app.getSharedPreferences("scanTiming",0);
  prefs.edit().putString("recent",ScanTrace.prepend(row,prefs.getString("recent",""))).apply();
 }
 static void panelResult(long id,boolean visible){
  if(trace==null||ticket!=id)return;
  trace.mark("打开核对面板",now());
  record(trace,visible?"金额已显示":"未确认显示");
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  if(b!=null){finish();return;}
  begin();
 }
 protected void onNewIntent(android.content.Intent i){super.onNewIntent(i);setIntent(i);begin();}
 protected void onStop(){
  super.onStop();
  if(waiting){record(request,"已取消");finish();}
 }
 protected void onDestroy(){
  ui.removeCallbacksAndMessages(null);
  if(panel!=null)panel.dismiss();
  super.onDestroy();
 }
 void settings(boolean access){
  record(request,"进入设置");
  waiting=false;
  ui.removeCallbacksAndMessages(null);
  try{
   startActivity(access?new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS):
    new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));
  }catch(RuntimeException e){Toast.makeText(this,"请在系统设置中搜索流记",Toast.LENGTH_LONG).show();}
  finish();
 }
 void begin(){
  app=getApplicationContext();
  request=new ScanTrace(getIntent().getLongExtra("tileClick",0),now());
  ui.removeCallbacksAndMessages(null);
  if(Receipt.active!=null){launch();return;}
  waiting=true;
  waitingUntil=now()+ScanGate.CONNECT_MS;
  if(panel==null){
   panel=new AlertDialog.Builder(this).setTitle("付款页识别").setMessage("正在检查连接…")
    .setPositiveButton("无障碍设置",(d,w)->settings(true))
    .setNegativeButton("取消",(d,w)->finish())
    .setNeutralButton("后台设置",(d,w)->settings(false))
    .setOnCancelListener(d->finish()).create();
   panel.getWindow().setGravity(android.view.Gravity.BOTTOM);
   panel.show();
  }
  checkConnection();
 }
 void checkConnection(){
  if(!waiting||isFinishing()||isDestroyed())return;
  String state=Receipt.status(this);
  if("去开启".equals(state)){
   record(request,"未授权");
   panel.setMessage("请在无障碍设置里开启「流记 · 付款页识别」。");return;
  }
  if(now()>=waitingUntil){
   request.mark("等待连接",now());record(request,"连接超时");
   panel.setMessage("系统没有接通识别服务。请检查后台限制；若开关已开启，可关闭再开启一次，然后返回付款页重试。");return;
  }
  if(Receipt.active!=null){launch();return;}
  panel.setMessage(state+"。正在等待系统连接，请停留在付款页。连接后会继续识别。");
  ui.postDelayed(this::checkConnection,250);
 }
 void launch(){
  waiting=false;
  if(panel!=null)panel.dismiss();
  finish();
  app=getApplicationContext();
  long id=gate.begin(now());
  if(id==0){Toast.makeText(app,"正在处理上一笔，请稍候",Toast.LENGTH_SHORT).show();return;}
  record(trace,"未确认显示");
  ticket=id;start=now();
  trace=request;
  trace.mark("等待连接",start);
  retry.removeCallbacksAndMessages(null);
  retry.postDelayed(()->resumeRequest(id),SETTLE_MS);
 }
 static void connected(){
  if(!gate.pending(ticket)||now()-start<SETTLE_MS)return;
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
    if(time-start<SETTLE_MS+250)Toast.makeText(app,"正在连接，请停留在付款详情页",Toast.LENGTH_SHORT).show();
    retry.postDelayed(()->resumeRequest(id),250);return;
   }
   gate.finish(id);
   trace.mark("等待连接",time);record(trace,disabled?"未授权":"连接超时");
   String msg=disabled?"请在无障碍设置开启流记的付款页识别":
     service==null?"服务暂未连接，请到「我的 → 快捷记账」查看后台限制":"请求已过期，请重新点击记一笔";
   Toast.makeText(app,msg,Toast.LENGTH_LONG).show();return;
  }
  if(!gate.startRead(id,time))return;
  trace.mark("入口收起与连接",time);
  service.h.postDelayed(()->{
   if(gate.finish(id))notifyError(service,"识别超时，请再点一次记一笔");
  },ScanGate.READ_MS);
  attempt(service,id,6);
 }
 static void interrupted(Receipt service){
  if(gate.pending(ticket)||!gate.finish(ticket))return;
  notifyError(service,"识别连接已中断，请再点一次记一笔");
 }
 static void notifyError(Receipt s,String reason){
  record(trace,reason);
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
  trace.mark("等待付款窗口",now());
  int window=root.getWindowId();
  StringBuilder text=new StringBuilder();
  try{s.remaining=220;s.collect(root,text,0);}finally{root.recycle();}
  trace.mark("读取页面节点",now());
  Details info=Details.parse(text.toString());
  trace.mark("解析页面文字",now());
  if(info.blocked){error(s,"请打开已完成的单笔交易，内部转账不计收支");return;}
  String from=wx?"微信":"支付宝";
  if(info.amount>0&&(Build.VERSION.SDK_INT<30||(!wx||!info.date.isEmpty()||info.group)&&(!info.desc.isEmpty()||info.side==2))){done(s,from,info.amount,info);return;}
  if(Build.VERSION.SDK_INT<30){error(s,"未读到金额，截屏识别需要安卓 11 或以上");return;}
  Capture.take(s,from,pkg,window,info,true);
 }
 // Only the currently visible confirmation may consume an OCR update.
 static final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 // A previous product description must never queue ahead of a new amount.
 static final java.util.concurrent.ScheduledExecutorService amounts=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
 static volatile Update pendingUpdate;
 static class Update {
  final String token=java.util.UUID.randomUUID().toString();
  volatile String result="";
  boolean active(){return pendingUpdate==this;}
  void post(long amount,Details info,boolean complete){
   if(!active())return;
   try{result=new org.json.JSONObject().put("v",amount).put("date",info.date)
     .put("time",info.time).put("desc",info.desc).put("complete",complete).toString();}
   catch(org.json.JSONException ignored){}
  }
 }
 static void done(Receipt s,String from,long value,Details info){open(s,from,value,info,null);}
 static void open(Receipt s,String from,long value,Details info,Update update){
  if(!live(s,ticket))return;
  if(value<=0){error(s,"未能确认金额，请打开单笔账单详情重试");return;}
  try{
   String draft=new org.json.JSONObject().put("scan",update==null?"":update.token).put("ch",from).put("v",value).put("name","")
    .put("desc",info.desc).put("side",info.side).put("date",info.date).put("time",info.time).toString();
   final long requestId=ticket;
   trace.mark("核对前检查",now());
   s.startActivity(new android.content.Intent(s,Main.Confirm.class)
    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
    .putExtra("timingId",requestId).putExtra("draft",draft).putExtra("scan",update==null?"":update.token));
   retry.postDelayed(()->panelResult(requestId,false),10000);
   pendingUpdate=update;
   if(update!=null)expireUpdate(update);
   gate.finish(ticket);
  }catch(Exception e){error(s,"无法打开记账面板");}
 }
 static void expireUpdate(Update update){
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   if(update.active())pendingUpdate=null;
  },30000);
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
   trace.mark("截屏失败或超时",now());
   if(info.amount>0&&same(s,pkg,window))done(s,from,info.amount,info);
   else error(s,reason);
  }
  static void take(Receipt s,String from,String pkg,int window,Details info,boolean first){
   final long id=ticket;
   if(info.amount<=0){
    // Load the digit model concurrently with the system screenshot request.
    amounts.execute(()->{
     try{digitEngine(s);}catch(IOException|RuntimeException|LinkageError|OutOfMemoryError ignored){}
    });
   }
   Runnable timeout=()->{
    if(live(s,id))fallback(s,from,pkg,window,info,"系统截屏超时，请在付款详情页重试");
   };
   s.h.postDelayed(timeout,info.amount>0?1200:3500);
   try{
    s.takeScreenshot(0,s.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
     public void onFailure(int code){s.h.removeCallbacks(timeout);if(live(s,id))fallback(s,from,pkg,window,info,"系统无法截取此页，请换到单笔账单详情重试");}
     public void onSuccess(AccessibilityService.ScreenshotResult shot){
      s.h.removeCallbacks(timeout);
      try(android.hardware.HardwareBuffer buffer=shot.getHardwareBuffer()){
       if(!live(s,id))return;
       if(!same(s,pkg,window)){error(s,"页面已切换，请重新点击");return;}
       final long captured=now();
       trace.mark("系统截屏与窗口确认",captured);
       Bitmap image=Bitmap.wrapHardwareBuffer(buffer,shot.getColorSpace());
       if(image==null){fallback(s,from,pkg,window,info,"无法读取画面");return;}
       Bitmap copy;
       try{copy=image.copy(Bitmap.Config.ARGB_8888,false);}finally{image.recycle();}
       if(copy==null){fallback(s,from,pkg,window,info,"系统无法读取此页");return;}
       trace.mark("复制截图",now());
       if(info.amount>0){showAmount(s,from,pkg,info,copy);return;}
       Runnable progress=()->{
        if(live(s,id))Toast.makeText(s,"流记 · 正在识别金额，请停留在付款页",Toast.LENGTH_SHORT).show();
       };
       s.h.postDelayed(progress,850);
       final ScanTrace current=trace;
       amounts.execute(()->{
        current.mark("识别排队与预热",now());
        long result=0;
        try{result=ocr(s,copy,info.group,current);}
        catch(Exception|LinkageError|OutOfMemoryError ex){current.mark("金额引擎异常",now());releaseEngine();}
        final long value=result;
        // This callback owns the bitmap even if the service disconnects.
        new Handler(Looper.getMainLooper()).post(()->{
         s.h.removeCallbacks(progress);
         if(!live(s,id)){copy.recycle();return;}
         if(value<=0||!same(s,pkg,window)){
          copy.recycle();
          if(value<=0&&first){
           // The first frame may still contain the collapsing system shade.
           s.h.postDelayed(()->retryFrame(s,id,from,pkg,window),Math.max(0L,600-(now()-captured)));
          }else error(s,value<=0?"两次都没读清金额，请保持金额完整可见后再试":"已离开付款页，本次识别已取消");
          return;
         }
         info.amount=value;
         showAmount(s,from,pkg,info,copy);
        });
       });
      }catch(RuntimeException|OutOfMemoryError ex){fallback(s,from,pkg,window,info,"系统无法读取此页");}
     }
    });
   }catch(RuntimeException|OutOfMemoryError ex){s.h.removeCallbacks(timeout);fallback(s,from,pkg,window,info,"截屏不可用，请检查付款页识别权限");}
  }
  static void retryFrame(Receipt s,long id,String from,String pkg,int window){
   if(!live(s,id))return;
   try{
    AccessibilityNodeInfo root=s.getRootInActiveWindow();
    StringBuilder text=new StringBuilder();
    try{
     if(root==null||window!=root.getWindowId()||!pkg.equals(String.valueOf(root.getPackageName()))){
      error(s,"已离开付款页，本次识别已取消");return;
     }
     s.remaining=220;s.collect(root,text,0);
    }finally{if(root!=null)root.recycle();}
    Details fresh=Details.parse(text.toString());
    if(fresh.blocked){error(s,"页面已切换，本次识别已取消");return;}
    trace.mark("重新确认页面并补拍",now());
    take(s,from,pkg,window,fresh,false);
   }catch(RuntimeException ex){error(s,"无法重新读取付款页，请重试");}
  }
  static void showAmount(Receipt s,String from,String pkg,Details info,Bitmap copy){
   if(info.side==2||(!info.desc.isEmpty()&&(!Receipt.WX.equals(pkg)||info.group||!info.date.isEmpty()))){
    copy.recycle();done(s,from,info.amount,info);return;
   }
   Update update=new Update();
   open(s,from,info.amount,info,update);
   if(!update.active()){copy.recycle();return;}
   worker.execute(()->complete(s,update,info,pkg,copy));
  }
  static void complete(Receipt s,Update update,Details info,String pkg,Bitmap copy){
   long value=info.amount;
   try{
    if(!update.active())return;
    if(update.active()&&Receipt.WX.equals(pkg)&&!info.group&&info.date.isEmpty()){
     int w=copy.getWidth(),h=copy.getHeight();
     int[] pixels=new int[w*h];
     copy.getPixels(pixels,0,w,0,0,w,h);
     PaidAt.apply(info,PaidAt.scan(pixels,w,h));
     update.post(value,info,false);
    }
    if(update.active()&&info.desc.isEmpty()&&value>0)
     info.desc=ProductImage.read(s,copy,info.group,update::active);
   }catch(Exception|LinkageError|OutOfMemoryError ignored){}
   finally{copy.recycle();update.post(value,info,true);}
  }
  // All engine access, including cleanup, runs on the amounts executor.
  static TessBaseAPI digits;
  static java.util.concurrent.ScheduledFuture<?> idle;
  static void releaseEngine(){
   TessBaseAPI old=digits;digits=null;
   if(old!=null)try{old.end();}catch(RuntimeException|LinkageError ignored){}
  }
  static TessBaseAPI digitEngine(Receipt s)throws IOException{
   if(idle!=null)idle.cancel(false);
   idle=amounts.schedule(Capture::releaseEngine,45,java.util.concurrent.TimeUnit.SECONDS);
   if(digits!=null)return digits;
   File dir=new File(s.getFilesDir(),"ocr/tessdata");dir.mkdirs();
   File model=new File(dir,"eng.traineddata");
   if(model.length()!=21876550){
    try(InputStream in=s.getAssets().open("eng.traineddata");OutputStream out=new FileOutputStream(model)){
     byte[] buf=new byte[65536];int n;while((n=in.read(buf))>0)out.write(buf,0,n);
    }
   }
   TessBaseAPI engine=new TessBaseAPI();
   try{
    if(!engine.init(dir.getParent()+"/","eng"))throw new IOException();
    engine.setVariable("classify_enable_learning","0");
    digits=engine;
    return engine;
   }finally{if(digits==null)engine.end();}
  }
  static long ocr(Receipt s,Bitmap screen,boolean group,ScanTrace timing)throws IOException{
   int w=screen.getWidth(),h=screen.getHeight();
   int[] b=ProductImage.findBand(screen);
   timing.mark("检查群收款区域",now());
   if(b!=null){
    int cw=b[2]-b[0],ch=b[3]-b[1];
    int[] colors=new int[cw*ch];
    screen.getPixels(colors,0,cw,b[0],b[1],cw,ch);
    for(int i=0;i<colors.length;i++)colors[i]=AmountImage.green(colors[i])?0xff111111:0xffffffff;
    Bitmap contrast=Bitmap.createBitmap(colors,cw,ch,Bitmap.Config.ARGB_8888);
    return recognize(s,contrast,timing,"群收款");
   }
   if(group)return 0;
   int top=h/10,height=h*47/100,left=w/4,width=w-2*left;
   long backup=0;
   try{
    int[] pixels=new int[width*height];
    screen.getPixels(pixels,0,width,left,top,width,height);
    int[] rows=AmountImage.priceRows(pixels,width,height,w);
    timing.mark("定位居中金额",now());
    if(rows!=null){
     backup=AmountImage.signedPrice(pixels,width,rows);
     timing.mark("负号与数字轮廓复核",now());
     Bitmap small=Bitmap.createBitmap(screen,left,top+rows[0],width,rows[1]-rows[0]);
     long value=recognize(s,small,timing,"局部");
     if(value>0)return checked(value,backup,timing);
    }
   }catch(IOException|RuntimeException|LinkageError ex){timing.mark("局部识别异常",now());releaseEngine();}
   if(backup>0){timing.mark("采用轮廓金额",now());return backup;}
   return recognize(s,Bitmap.createBitmap(screen,0,top,w,height),timing,"大范围");
  }
  static long checked(long value,long backup,ScanTrace timing){
   if(backup>0&&backup!=value){timing.mark("金额复核冲突",now());return 0;}
   return value;
  }
  static long recognize(Receipt s,Bitmap crop,ScanTrace timing,String path)throws IOException{
   String stage=path+"识别";
   try{
    TessBaseAPI api=digitEngine(s);
    api.setPageSegMode(11);api.setImage(crop);api.getUTF8Text();
    ResultIterator it=api.getResultIterator();
    Rect best=null;int bestHeight=0,secondHeight=0;long firstValue=0;
    if(it==null)return 0;
    try{
     it.begin();
     do{
      String text=it.getUTF8Text(2);
      if(Parse.ocrAmount(text)<=0||it.confidence(2)<45)continue;
      Rect line=it.getBoundingRect(2);
      if(line.height()>bestHeight){secondHeight=bestHeight;bestHeight=line.height();best=new Rect(line);firstValue=Parse.ocrAmount(text);}
      else secondHeight=Math.max(secondHeight,line.height());
     }while(it.next(2));
    }finally{it.delete();}
    if(best==null||secondHeight>bestHeight*0.8)return 0;
    timing.mark(stage,now());
    stage=path+"数字复核";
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
      // A failed mandatory vote cannot be rescued by the third image.
      if(i<2&&(values[i]<=0||confidence[i]<65||values[i]!=values[0]))return 0;
     }
     if("局部".equals(path)&&firstValue!=values[0])return 0;
     return Parse.agree(values[0],confidence[0],values[1],confidence[1],values[2],confidence[2]);
    }finally{if(scaled!=line)scaled.recycle();line.recycle();gray.recycle();}
   }finally{crop.recycle();if(digits!=null)digits.clear();timing.mark(stage,now());}
  }
 }
}
