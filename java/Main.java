package cn.flow.local;
import android.app.*;
import android.os.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.provider.Settings;
import android.webkit.*;
import android.view.*;
import android.widget.Toast;
import android.util.Base64;
import org.json.*;
import java.util.*;
import java.io.*;

public class Main extends Activity {
 public static class Confirm extends Main {
  private long frameId=-1;
  void frameReady(long id){
   frameId=id;
   if(id>=0&&!isFinishing()&&!isDestroyed()&&web.isShown()&&hasWindowFocus()){
    Quick.panelResult(id,true);
    frameId=-1;
   }
  }
  public void onWindowFocusChanged(boolean focused){
   super.onWindowFocusChanged(focused);
   if(focused&&frameId>=0)frameReady(frameId);
  }
  protected void onDestroy(){
   Quick.Update update=Quick.pendingUpdate;
   if(!isChangingConfigurations()&&update!=null&&update.token.equals(getIntent().getStringExtra("scan")))Quick.pendingUpdate=null;
   super.onDestroy();
  }
 }
 WebView web;
 SQLiteDatabase db;
 byte[] export;
 ValueCallback<android.net.Uri[]> chooser;
 volatile long revision=-1;
 boolean ready;
 android.net.Uri camera;
 boolean fromWidget,openBook;
 static String read(InputStream in)throws IOException{
  try(InputStream src=in;ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] buf=new byte[8192];int n;
   while((n=src.read(buf))!=-1)out.write(buf,0,n);
   return out.toString("UTF-8");
  }
 }
 void notifyUser(String s){runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_SHORT).show());}
 protected void onCreate(Bundle b){
  super.onCreate(b);
  fromWidget=b==null&&"cn.flow.ADD".equals(getIntent().getAction());
  db=openOrCreateDatabase("flow.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS ledger(id INTEGER PRIMARY KEY, payload TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS config(id INTEGER PRIMARY KEY, rev INTEGER, payload TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS previous(id INTEGER PRIMARY KEY, payload TEXT)");
  web=new WebView(this);
  web.setBackgroundColor(this instanceof Confirm?0:0xfff6f7f5);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  android.widget.FrameLayout root=new android.widget.FrameLayout(this);
  root.addView(web);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,w)->{
   android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   v.setPadding(i.left,i.top,i.right,i.bottom);return WindowInsets.CONSUMED;
  });
  setContentView(root);
  WebSettings opts=web.getSettings();
  opts.setDomStorageEnabled(true);opts.setCacheMode(WebSettings.LOAD_NO_CACHE);opts.setJavaScriptEnabled(true);opts.setAllowFileAccess(false);opts.setBlockNetworkLoads(true);
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return r.isForMainFrame()||!"https://coffee.invalid/".equals(r.getUrl().toString());}
   public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
    String url=r.getUrl().toString();
    if("https://coffee.invalid/ledger".equals(url)||"https://coffee.invalid/".equals(url))try{
     return new WebResourceResponse("text/html","UTF-8",getAssets().open(url.endsWith("/")?"coffee.html":"ledger.html"));
    }catch(IOException ignored){}
    return null;
   }
   public void onPageFinished(WebView w,String url){ready=true;openWidget();}
  });
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView w,ValueCallback<android.net.Uri[]> cb,FileChooserParams params){
    if(chooser!=null)chooser.onReceiveValue(null);
    chooser=cb;
    camera=null;
    try{
     Intent i;
     if(params.isCaptureEnabled()){
      Coffee.photo(Main.this).delete();
      camera=android.net.Uri.parse("content://cn.flow.local.photo/shot.jpg");
      i=new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).putExtra(android.provider.MediaStore.EXTRA_OUTPUT,camera).addFlags(3);
      i.setClipData(ClipData.newRawUri("photo",camera));
     }else i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
     startActivityForResult(i,2);
    }catch(RuntimeException e){chooser=null;camera=null;cb.onReceiveValue(null);notifyUser("无法打开，请尝试从相册选择");}
    return true;
   }
  });
  web.addJavascriptInterface(new Bridge(),"Flow");
  loadPage();
 }
 void loadPage(){
  ready=false;
  web.loadUrl("https://coffee.invalid/ledger");
 }
 void openWidget(){
  if(!ready||(!fromWidget&&!openBook))return;
  web.evaluateJavascript("widgetEntry("+fromWidget+")",null);
  fromWidget=false;openBook=false;
 }
 protected void onNewIntent(Intent i){
  super.onNewIntent(i);
  fromWidget="cn.flow.ADD".equals(i.getAction());openBook="cn.flow.OPEN".equals(i.getAction());
  if(current()==revision)openWidget();
 }
 long current(){return DatabaseUtils.longForQuery(db,"SELECT coalesce(max(rev),0) FROM config",null);}
 protected void onResume(){
  super.onResume();
  if(ready){if(current()!=revision)loadPage();else web.evaluateJavascript("refreshAccess()",null);}
 }
 public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
  super.onRequestPermissionsResult(code,permissions,results);
  if(code==51){
   if(results.length>0&&results[0]==0)Standby.enable(this);
   else notifyUser("稳定模式需要显示常驻通知，可在应用设置中允许通知。控制中心仍可使用。");
  }
 }
 public void onBackPressed(){web.evaluateJavascript("nativeBack()",null);}
 protected void onDestroy(){web.destroy();db.close();super.onDestroy();}
 protected void onActivityResult(int request,int result,Intent intent){
  super.onActivityResult(request,result,intent);
  android.net.Uri uri=result==RESULT_OK&&intent!=null?intent.getData():null;
  if(request==2&&chooser!=null){
   if(camera!=null){revokeUriPermission(camera,3);uri=result==RESULT_OK?camera:null;camera=null;}
   chooser.onReceiveValue(uri!=null&&"content".equals(uri.getScheme())?new android.net.Uri[]{uri}:null);chooser=null;
  }
  if(request==1){
   final android.net.Uri destination=uri;
   byte[] bytes=export;export=null;
   if(uri!=null&&bytes!=null)new Thread(()->{
    try{try(OutputStream out=getContentResolver().openOutputStream(destination,"wt")){out.write(bytes);}notifyUser("已保存文件");}
    catch(Exception ex){notifyUser("保存失败，请重新选择位置");}
   }).start();
  }
 }
 JSONArray legacy()throws Exception{
  JSONArray rows=new JSONArray();
  SharedPreferences p=getSharedPreferences("book",0);
  for(Map.Entry<String,?> entry:p.getAll().entrySet()){
   String key=entry.getKey();
   if(!key.matches("[BP][0-9]+"))continue;
   String[] a=entry.getValue().toString().split(" ");
   if(a.length!=3||a[0].startsWith("模拟"))continue;
   Calendar c=Calendar.getInstance();c.setTimeInMillis(Long.parseLong(a[2]));
   rows.put(new JSONObject().put("ym",c.get(1)*100+c.get(2)+1).put("day",c.get(5))
     .put("time",String.format(Locale.US,"%02d:%02d",c.get(11),c.get(12)))
     .put("ch",a[0].startsWith("微信")?"微信":a[0].startsWith("支付宝")?"支付宝":"手动")
     .put("v",-Long.parseLong(a[1])).put("pending",key.startsWith("P"))
     .put("tag",p.getString("T"+p.getInt("R"+key.substring(1),0),"未分类")));
  }
  return rows;
 }
 public class Bridge {
  @JavascriptInterface public void pin(){runOnUiThread(()->LedgerWidget.pin(Main.this));}
  @JavascriptInterface public void png(String data){
   if(!data.startsWith("data:image/png;base64,"))return;
   export=Base64.decode(data.substring(22),Base64.DEFAULT);
   runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
    .setType("image/png").putExtra(Intent.EXTRA_TITLE,"流记-"+System.currentTimeMillis()+".png"),1));
  }
  @JavascriptInterface public void coffee(){runOnUiThread(()->startActivity(new Intent(Main.this,Coffee.class)));}
  @JavascriptInterface public String timings(){
   return getSharedPreferences("scanTiming",0).getString("recent","");
  }
  @JavascriptInterface public void clearTimings(){
   getSharedPreferences("scanTiming",0).edit().clear().apply();
  }
  @JavascriptInterface public void amountVisible(){
   if(!(Main.this instanceof Confirm))return;
   runOnUiThread(()->{
    if(isFinishing()||isDestroyed())return;
    long id=getIntent().getLongExtra("timingId",-1);
    web.postVisualStateCallback(id,new WebView.VisualStateCallback(){
     public void onComplete(long request){
      ((Confirm)Main.this).frameReady(request);
     }
    });
   });
  }
  @JavascriptInterface public String scanUpdate(){
   Quick.Update update=Quick.pendingUpdate;
   return Main.this instanceof Confirm&&update!=null&&update.token.equals(getIntent().getStringExtra("scan"))?update.result:null;
  }
  @JavascriptInterface public String draft(){return Main.this instanceof Confirm?getIntent().getStringExtra("draft"):null;}
  @JavascriptInterface public boolean first14(){
   SharedPreferences prefs=getSharedPreferences("ui",0);
   if(prefs.getBoolean("seen14",false))return false;
   prefs.edit().putBoolean("seen14",true).apply();
   return true;
  }
  @JavascriptInterface public boolean clearLegacy(){
   clearTimings();
   return getSharedPreferences("book",0).edit().clear().commit();
  }
  @JavascriptInterface public boolean standby(){return Standby.running!=null;}
  @JavascriptInterface public String accessState(){return Receipt.status(Main.this);}
  @JavascriptInterface public void action(String s){
   runOnUiThread(()->{
    if(s.equals("standbyOn")){
     if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)
      requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},51);
     else Standby.enable(Main.this);
    }
    if(s.equals("standbyOff"))stopService(new Intent(Main.this,Standby.class));
    if(s.equals("background"))try{
     startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));
    }catch(RuntimeException e){notifyUser("请在系统应用管理中查看流记的电池设置");}
    if(s.equals("tile"))QuickTile.add(Main.this);
    if(s.equals("reload"))loadPage();
    if(s.equals("access"))try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
    catch(RuntimeException e){notifyUser("请在系统设置中搜索无障碍，选择流记");}
    if(s.equals("close"))finish();
    if(s.equals("saved")){notifyUser("已记账");finish();}
   });
  }
  @JavascriptInterface public void file(String base64,boolean excel){
   export=excel?Base64.decode(base64,Base64.DEFAULT):base64.getBytes(java.nio.charset.StandardCharsets.UTF_8);
   runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
     .setType(excel?"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet":"application/json")
     .putExtra(Intent.EXTRA_TITLE,"流记-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date())+(excel?".xlsx":".json")),1));
  }
  @JavascriptInterface public String previous(){
   try{
    db.beginTransaction();
    try{
    JSONObject b=new JSONObject(DatabaseUtils.stringForQuery(db,"SELECT payload FROM previous WHERE id=-1",null));
    JSONArray rows=new JSONArray();
    try(Cursor c=db.rawQuery("SELECT payload FROM previous WHERE id>=0 ORDER BY id",null)){
     while(c.moveToNext())rows.put(new JSONObject(c.getString(0)));
    }
    return b.put("data",rows).toString();
    }finally{db.endTransaction();}
   }catch(Exception ex){return null;}
  }
  @JavascriptInterface public String load(){
   try{
    db.beginTransaction();
    try{
    revision=current();
    if(revision==0)return new JSONObject().put("legacy",legacy()).toString();
    JSONObject book=new JSONObject(DatabaseUtils.stringForQuery(db,"SELECT payload FROM config WHERE id=1",null));
    JSONArray rows=new JSONArray();
    try(Cursor c=db.rawQuery("SELECT payload FROM ledger ORDER BY id",null)){
     while(c.moveToNext())rows.put(new JSONObject(c.getString(0)));
    }
    return book.put("data",rows).toString();
    }finally{db.endTransaction();}
   }catch(Exception e){revision=-1;return null;}
  }
  @JavascriptInterface public boolean save(String payload){
   try{
    db.beginTransaction();
    try{
    if(revision!=current())return false;
    JSONObject book=new JSONObject(payload);
    JSONArray rows=(JSONArray)book.remove("data");
    db.execSQL("DELETE FROM previous");
    if(!book.optBoolean("clearCopy")){
     db.execSQL("INSERT INTO previous SELECT -1,payload FROM config WHERE id=1");
     db.execSQL("INSERT INTO previous SELECT id,payload FROM ledger");
    }
    book.remove("clearCopy");
    db.execSQL("DELETE FROM ledger WHERE id>=?",new Object[]{rows.length()});
    try(SQLiteStatement stmt=db.compileStatement("INSERT OR REPLACE INTO ledger(id,payload) SELECT ?,? WHERE NOT EXISTS(SELECT 1 FROM ledger WHERE id=? AND payload=?)")){
     for(int i=0;i<rows.length();i++){
      String r=rows.getJSONObject(i).toString();
      stmt.bindLong(1,i);stmt.bindString(2,r);stmt.bindLong(3,i);stmt.bindString(4,r);stmt.execute();
     }
    }
    db.execSQL("INSERT OR REPLACE INTO config VALUES(1,?,?)",new Object[]{revision+1,book.toString()});
    db.setTransactionSuccessful();
    }finally{db.endTransaction();}
   }catch(Exception e){return false;}
   revision++;
   web.postDelayed(()->{
    try{LedgerWidget.refresh(Main.this);}catch(RuntimeException ignored){}
   },100);
   return true;
  }
 }
}
