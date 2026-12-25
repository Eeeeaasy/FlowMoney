package cn.flow.local;
import android.app.Activity;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import java.io.*;

public class Coffee extends Activity {
 WebView web;
 ValueCallback<Uri[]> callback;
 Uri camera;
 static File photo(Context c){return new File(c.getCacheDir(),"coffee-shot.jpg");}
 public static class Shot extends ContentProvider {
  public boolean onCreate(){return true;}
  public String getType(Uri uri){return "image/jpeg";}
  public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
   if(!"/shot.jpg".equals(uri.getPath()))throw new FileNotFoundException();
   return ParcelFileDescriptor.open(photo(getContext()),ParcelFileDescriptor.parseMode(mode));
  }
  public android.database.Cursor query(Uri u,String[] p,String s,String[] a,String o){
   android.database.MatrixCursor rows=new android.database.MatrixCursor(new String[]{"_display_name","_size"});
   rows.addRow(new Object[]{"shot.jpg",photo(getContext()).length()});return rows;
  }
  public Uri insert(Uri u,ContentValues v){return null;}
  public int delete(Uri u,String s,String[] a){return 0;}
  public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
 }
 protected void onCreate(Bundle state){
  super.onCreate(state);
  web=new WebView(this);
  getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  FrameLayout root=new FrameLayout(this);
  root.addView(web);
  if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,w)->{
   android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   v.setPadding(i.left,i.top,i.right,i.bottom);return WindowInsets.CONSUMED;
  });
  setContentView(root);
  WebSettings settings=web.getSettings();
  settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false);settings.setBlockNetworkLoads(true);
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
   public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
    if("https://coffee.invalid/".equals(r.getUrl().toString()))try{
     return new WebResourceResponse("text/html","UTF-8",getAssets().open("coffee.html"));
    }catch(IOException ignored){}
    return null;
   }
  });
  web.addJavascriptInterface(new Object(){
   @JavascriptInterface public String expenses(){
    org.json.JSONArray out=new org.json.JSONArray();
    try(android.database.sqlite.SQLiteDatabase db=openOrCreateDatabase("flow.db",0,null);
        android.database.Cursor c=db.rawQuery("SELECT payload FROM ledger ORDER BY id DESC",null)){
     while(c.moveToNext()){
      org.json.JSONObject a=new org.json.JSONObject(c.getString(0));
      if(a.optLong("v")<0&&a.has("uid"))out.put(a);
     }
     return out.toString();
    }catch(Exception e){return null;}
   }
   @JavascriptInterface public void exit(){runOnUiThread(()->finish());}},"Diary");
  web.setWebChromeClient(new WebChromeClient(){
   public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams params){
    if(callback!=null)callback.onReceiveValue(null);
    callback=cb;camera=null;
    try{
     Intent i;
     if(params.isCaptureEnabled()){
      photo(Coffee.this).delete();
      camera=Uri.parse("content://cn.flow.local.photo/shot.jpg");
      i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,camera)
       .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
      i.setClipData(ClipData.newRawUri("photo",camera));
     }else i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
     startActivityForResult(i,7);
    }catch(Exception e){callback=null;cb.onReceiveValue(null);Toast.makeText(Coffee.this,"无法打开，请尝试从相册选择",Toast.LENGTH_SHORT).show();}
    return true;
   }
  });
  web.loadUrl("https://coffee.invalid/");
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code!=7||callback==null)return;
  Uri uri=camera!=null?camera:data==null?null:data.getData();
  if(camera!=null)revokeUriPermission(camera,3);
  callback.onReceiveValue(result==RESULT_OK&&uri!=null&&"content".equals(uri.getScheme())?new Uri[]{uri}:null);
  callback=null;camera=null;
 }
 public void onBackPressed(){web.evaluateJavascript("typeof pop!=='undefined' && pop.open ? (closePop(),true) : false",r->{if(!"true".equals(r))finish();});}
 protected void onDestroy(){if(callback!=null)callback.onReceiveValue(null);web.destroy();photo(this).delete();super.onDestroy();}
}
