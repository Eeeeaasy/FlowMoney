package cn.flow.local;
import android.content.Context;
import android.graphics.*;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.*;
import java.util.*;

final class ProductImage {
 static int[] findBand(Bitmap image){
  int w=image.getWidth(),h=image.getHeight(),first=h/6,rows=h*39/100-first;
  if(rows<=0)return null;
  int[] pixels=new int[w*rows];
  image.getPixels(pixels,0,w,0,first,w,rows);
  return AmountImage.groupBand(pixels,w,h,first);
 }
 static String read(Context context,Bitmap image,boolean group,java.util.function.BooleanSupplier active)throws IOException{
  File dir=new File(context.getFilesDir(),"ocr/tessdata");dir.mkdirs();
  File model=new File(dir,"chi_sim.traineddata");
  if(model.length()!=42089623){
   try(InputStream input=context.getAssets().open("chi_sim.traineddata");OutputStream out=new FileOutputStream(model)){
    byte[] buf=new byte[65536];int n;
    while((n=input.read(buf))>0)out.write(buf,0,n);
   }
  }
  if(!active.getAsBoolean())return "";
  TessBaseAPI api=new TessBaseAPI();
  try{
   if(!api.init(dir.getParent()+"/","chi_sim"))return "";
   int w=image.getWidth(),h=image.getHeight();
   if(group){
    int[] band=findBand(image);
    if(band==null)return "";
    int y=band[1];
    return Product.clean(recognize(api,image,w/22,Math.max(0,y-w/5),w*9/10,y-w/14,6,65));
   }
   // Find bill labels down the left column, then read only the paired value.
   int l=w/20,r=w*28/100;
   int[] row=new int[w];int start=-1,last=0,count=0;
   for(int y=h/5;y<h*85/100;y++){
    image.getPixels(row,0,w,0,y,w,1);
    int base=row[w/28]&255,n=0;
    for(int x=l;x<r;x++)if(Math.abs((row[x]&255)-base)>55)n++;
    if(n>w/400&&n<(r-l)*9/10){
     if(start<0)start=y;
     last=y;
    }else if(start>=0&&y-last>w/200){
     int top=start;start=-1;
     int height=last-top+1;
     if(height<w/52||height>w/17||top<height/3)continue;
     if(++count>15||!active.getAsBoolean())break;
     int pad=height/3;
     String key=recognize(api,image,l,top-pad,r,last+pad,7,0).replace(" ","");
     if(key.matches("商品|商品说明|商品名称|商品描述|转账备注|转账说明")){
      String value=recognize(api,image,r,top-pad,w*95/100,last+pad,7,52);
      return Product.clean(value);
     }
     if(key.equals("交易详情")&&top>h/2){
      String card=recognize(api,image,w*22/100,last+height*4,w*83/100,Math.min(h,last+height*8),6,58);
      return Product.extract("交易详情\n"+card);
     }
    }
   }
   return "";
  }finally{api.end();}
 }
 static String recognize(TessBaseAPI api,Bitmap source,int l,int t,int r,int b,int mode,int minimum){
  if(b<=t||t<0||b>source.getHeight())return "";
  Bitmap region=Bitmap.createBitmap(source,l,t,r-l,b-t);
  if(minimum>0&&source.getWidth()<1000){
   int scale=2;
   Bitmap large=Bitmap.createScaledBitmap(region,region.getWidth()*scale,region.getHeight()*scale,true);
   region.recycle();region=large;
  }
  int width=region.getWidth(),height=region.getHeight();
  int[] pixels=new int[width*height];
  region.getPixels(pixels,0,width,0,0,width,height);
  boolean dark=(pixels[0]&255)<110;
  for(int i=0;i<pixels.length;i++){
   int c=pixels[i],v=((c>>16&255)+2*(c>>8&255)+(c&255))/4;
   if(dark)v=255-v;
   v=Math.max(0,Math.min(255,(v-130)*3));
   pixels[i]=0xff000000|v*65793;
  }
  Bitmap contrast=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
  try{
   api.setPageSegMode(mode);api.setImage(contrast);
   String raw=api.getUTF8Text();
   if(raw==null||api.meanConfidence()<minimum)return "";
   String text=raw.trim().replaceAll("(?<=[一-龥]) +(?=[一-龥])","");
   return minimum==0?text:refine(text,pixels,width,height);
  }finally{contrast.recycle();region.recycle();}
 }
 // Only correct OCR output when both the surrounding text and the original
 // glyphs support the replacement. Never rewrite accessible text or user edits.
 static String refine(String text,int[] pixels,int width,int height){
  text=text.replaceAll("】 +(?=[一-龥])","】").replaceAll(" *\\n *","\n");
  String[] lines=text.split("\n");
  int line=0;
  for(int y=0;y<height&&line<lines.length;){
   if(!hasInk(pixels,width,y)){y++;continue;}
   int top=y++;
   while(y<height&&hasInk(pixels,width,y))y++;
   int h=y-top;
   if(h<14)continue;
   String s=lines[line];
   boolean price=s.matches(".*‖\\s*(元|块|折|件|份|杯|包|张|寸|克|瓶|斤|盒|毫升|天|次).*");
   boolean dash=s.matches("[一-龥]+[一_][一-龥]+");
   if(price||dash){
    ArrayList<int[]> spans=new ArrayList<>();
    for(int x=0,start=-1;x<=width;x++){
     int first=y,last=-1;
     if(x<width)for(int j=top;j<y;j++)if((pixels[j*width+x]&255)<90){
      first=Math.min(first,j);last=j;
     }
     if(last>=0){
      if(start<0){start=x;spans.add(new int[]{x,x,first,last});}
      int[] box=spans.get(spans.size()-1);
      box[1]=x;box[2]=Math.min(box[2],first);box[3]=Math.max(box[3],last);
     }else start=-1;
    }
    if(price&&s.indexOf('‖')==s.lastIndexOf('‖')){
     for(int j=1;j<spans.size();j++){
      int[] a=spans.get(j-1),b=spans.get(j);
      int gap=b[0]-a[1]-1;
      if(gap<h*.06||gap>h*.32||Math.abs(a[2]-b[2])>h*.1||Math.abs(a[3]-b[3])>h*.1)continue;
      if(one(a,pixels,width,h)&&one(b,pixels,width,h)){
       lines[line]=s.replace("‖","11");break;
      }
     }
    }
    if(dash&&spans.size()>2){
     int left=spans.get(0)[0],right=spans.get(spans.size()-1)[1]+1;
     for(int[] box:spans){
      int w=box[1]-box[0]+1;
      if(w<h*.22||w>h*.59||box[3]-box[2]+1>h*.17)continue;
      double mid=((box[2]+box[3])*.5-top)/h;
      if(mid<.34||mid>.67)continue;
      double pitch=(right-left-w)/(double)(s.length()-1);
      int idx=(int)Math.round((box[0]-left)/pitch);
      if(idx<=0||idx>=s.length()-1||pitch<h*.9||pitch>h*1.35)continue;
      if(Math.abs((box[0]-left)-idx*pitch)>h*.25)continue;
      if(s.charAt(idx)=='一'||s.charAt(idx)=='_')lines[line]=s.substring(0,idx)+"-"+s.substring(idx+1);
     }
    }
   }
   line++;
  }
  return String.join("\n",lines);
 }
 static boolean hasInk(int[] pixels,int w,int y){
  int count=0;
  for(int i=y*w;i<(y+1)*w;i++)if((pixels[i]&255)<90&&++count>=3)return true;
  return false;
 }
 static boolean one(int[] box,int[] pixels,int width,int h){
  int w=box[1]-box[0]+1,height=box[3]-box[2]+1;
  if(height<h*.72||w<height*.19||w>height*.47)return false;
  // A 1 has a short angled flag, unlike a plain vertical bar.
  int x=box[1];
  for(int y=box[2]+height/2;y<=box[3];y++)
   for(int i=box[0];i<=box[1];i++)if((pixels[y*width+i]&255)<90)x=Math.min(x,i);
  return x-box[0]>=w*.24;
 }
}