package cn.flow.local;
import java.util.*;
import java.util.regex.*;
import java.time.*;
import java.text.Normalizer;

final class PaidAt {
 static final Pattern STAMP=Pattern.compile("(?<!\\d)(20\\d\\d)[年./-](\\d{1,2})[月./-](\\d{1,2})(?:日|(?=\\D|$))(?:[ T,，]*(\\d{1,2}):(\\d{2})(?::(\\d{2}))?)?");
 static final Pattern LABEL=Pattern.compile("(?:支付|付款|交易|转账|到账|收款|退款|完成)(?:日期|时间)[,:， ]*");
 static String valid(int y,int m,int d,int h,int min){
  try{
   String date=LocalDate.of(y,m,d).toString();
   return h<0?date:date+" "+LocalTime.of(h,min).toString();
  }catch(DateTimeException ex){return "";}
 }
 static String text(String raw){
  String s=Normalizer.normalize(raw,Normalizer.Form.NFKC).replaceAll("[\\p{Cf}\\s\\p{Z}]+"," ")
   .replaceAll(" *([年月日:./-]) *","$1").replaceAll("(?<=[\\p{IsHan}]) +(?=[\\p{IsHan}])","").trim();
  Matcher labels=LABEL.matcher(s);
  while(labels.find()){
   Matcher m=STAMP.matcher(s.substring(labels.end()));
   if(m.lookingAt()){
    String value=stamp(m);
    if(!value.isEmpty())return value;
   }
  }
  // Some WebViews expose column headers and values in separate subtrees.
  if(!s.matches(".*(时间|日期|支付成功|交易成功|交易详情|账单详情).*"))return "";
  Matcher m=STAMP.matcher(s);
  String result="";
  while(m.find()){
   if(m.group(4)==null)continue;
   String value=stamp(m);
   if(!result.isEmpty()&&!result.equals(value))return "";
   result=value;
  }
  return result;
 }
 static String stamp(Matcher m){
  if(m.group(6)!=null&&Integer.parseInt(m.group(6))>59)return "";
  return valid(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),
   m.group(4)==null?-1:Integer.parseInt(m.group(4)),m.group(5)==null?0:Integer.parseInt(m.group(5)));
 }
 static void apply(Details info,String stamp){
  if(stamp.length()<10)return;
  if(!info.date.isEmpty()&&!info.date.equals(stamp.substring(0,10)))return;
  info.date=stamp.substring(0,10);
  if(stamp.length()==16)info.time=stamp.substring(11);
 }
 // Normalized digit shapes, four sans-serif fonts, 12 x 18 pixels, 0 through 9.
 static final String[] MODELS={
 "1f83fc70e607e07e03e03c03c03c03c03e03e0360760770e3fc1f8",
"00701f07f3fffeff8f00f00f00f00f00f00f00f00f00f00f00f00f",
"1f83fe70fe07e03e0300700700e01c0380701c0380700e00ffffff",
"1f03fc70c60ee0600e00c0780fc01e007007007e07e0770e3fc1f8",
"00c01c03c07c06c0cc18c18c30c70c60cc0cffffff00c00c00c00c",
"3fe3fe3003007007006f87fc70e607007003003e07e0770e3fc1f8",
"0f83fc30e706607e00c70dfcf8ef06e07e07e07e0760770e3fc0f8",
"ffffff00600e01c0380300700600600c00c01c01c0180180180380",
"1f83fc70e60e60660670e3fc1f871ee06e07c03e07e0770e3fc1f8",
"1f03fc70ee06e07e07e07e0760f79f3f30e7007e06e0e70c3fc1f0",
"0f83fc30e606607e03c03c03c03c03c03c03e03e0760670e3fc1f8",
"00703f1fffefc0f00f00f00f00f00f00f00f00f00f00f00f00f00f",
"3f87fce0e80e00600600600e01c0380f01c0380700c00c00ffffff",
"3f87fc40e00e00600600e0383f03fc00e007007007006c0effc7f0",
"00c01c01c03c02c06c0cc1cc18c30c20c60cffffff00c00c00c00c",
"7fe7fe6006006006006007f87fc00600700300300300600effc7f8",
"07e1fe380300600e00c00cfcdfef06e07c03c03c0360770e3fc1f8",
"ffffff00600e00c01c0180300300700600600c00c01c0180180180",
"1f83fc70e60660660670e1f81f838e606e03c03c03e0770e3fe1f8",
"1f87fc60ee06c07c07c03c07e0771f3fb00700600600c01c7f87e0",
"0f81fc30e607607e07e03e03e03e03e03e03e07e0760670e1fc1f8",
"00703f1fffcfe0f00f00f00f00f00f00f00f00f00f00f00f00f00f",
"1f87fc70e00600700700600e01c0380f01e0380700e00e00ffffff",
"7f87fc00e00e00600e00e03c3f00fc00e00700700700780effc7f0",
"0180180380380780780d8198198318618618ffffff018018018018",
"7fe7fee00e00e00e00e00ff0ffc01e00600700700600ec3cff8ff0",
"07e0fe380300700600e00efcffef07e07e03e03e0370770f3fc0f8",
"ffffff00700e00c00c0180380300700700e00e00c00c01c0180180",
"1f83fc70e60660660670e3fc1f870ee07c03c03c03e07f0f3fc1f8",
"1f83fc70ee06c07c07c07e07e0f7ff3f700700700600e01c7f87f0",
"1f83fc70e606e07c07c07c03c03c03c03c07c07e06e0670e7fc1f8",
"0701f07f0f70c70070070070070070070070070070070070ffffff",
"3f87fc40e00e00e00e00e00c01c0180780f01e0380300600fff7ff",
"3f87fc40e00e00e00e00c03c3f03fc00e007007007007c0effc7f8",
"03803c03c07c0dc0dc19c19c31c61c61cc1cffffff01c01c01c01c",
"7fe7fe6006006006006007f87fe00e007007007007006c1effc3e0",
"0fe1fe380700600600e00ffcffee06e07e07e0760760670e3fc1f8",
"ffefff00600600e00c01c0180380300700600e00e00c01c0180380",
"1f87fc60e606e0660e70c3f81f01f871e60ec07c07c07e067fe3f8",
"1f87fc60ee0ec06c06c06e06e077fe3fe00600600e00c01cff87e0"
 };
 static int digit(boolean[] p,int w,int x,int end,int top,int bottom){
  return digit(p,w,x,end,top,bottom,62,4);
 }
 static int digit(boolean[] p,int w,int x,int end,int top,int bottom,int limit,int margin){
  while(top<bottom&&!row(p,w,top,x,end))top++;
  while(bottom>top&&!row(p,w,bottom-1,x,end))bottom--;
  int h=bottom-top,b=end-x;
  if(h<9||b*6<h||b>h)return -1;
  int[] cost=new int[10];Arrays.fill(cost,999);
  for(int k=0;k<MODELS.length;k++){
   int diff=0;
   String model=MODELS[k];
   for(int j=0;j<216;j++){
    boolean ink=p[(top+(2*(j/12)+1)*h/36)*w+x+(2*(j%12)+1)*b/24];
    boolean ref=(Character.digit(model.charAt(j/4),16)&(8>>(j%4)))!=0;
    if(ink!=ref)diff++;
   }
   cost[k%10]=Math.min(cost[k%10],diff);
  }
  int best=0;
  for(int j=1;j<10;j++)if(cost[j]<cost[best])best=j;
  if(cost[best]>limit)return -1;
  for(int j=0;j<10;j++)if(j!=best&&cost[j]-cost[best]<margin)return -1;
  return best;
 }
 static boolean row(boolean[] p,int w,int y,int l,int r){
  for(int x=l;x<r;x++)if(p[y*w+x])return true;
  return false;
 }
 static String scan(int[] rgb,int w,int h){
  for(int threshold:new int[]{140,115,165,95}){String v=scan(rgb,w,h,threshold);if(!v.isEmpty())return v;}return "";
 }
 static String scan(int[] rgb,int w,int h,int threshold){
  int l=w*24/100,r=w*96/100;
  boolean[] ink=new boolean[w*h];
  String found="";
  for(int y=h/6,start=-1;y<h*9/10;y++){
   boolean dark=(rgb[y*w+w/20]&255)<110;
   for(int x=l;x<r;x++){
    int c=rgb[y*w+x],v=((c>>16&255)+2*(c>>8&255)+(c&255))/4;
    ink[y*w+x]=dark?v>255-threshold:v<threshold;
   }
   if(row(ink,w,y,l,r)){if(start<0)start=y;continue;}
   if(start<0)continue;
   if(y-start>=Math.max(12,w/60)&&y-start<w/14){
    String stamp=line(ink,w,l,r,start,y);
    if(!stamp.isEmpty()){
     if(!found.isEmpty()&&!found.equals(stamp))return "";
     found=stamp;
    }
   }
   start=-1;
  }
  return found;
 }
 static String line(boolean[] p,int w,int l,int r,int top,int bottom){
  int[] a=new int[48],b=new int[48];int n=0,start=-1,h=bottom-top;
  for(int x=l;x<=r;x++){
   boolean ink=false;
   if(x<r)for(int y=top;y<bottom;y++)if(p[y*w+x]){ink=true;break;}
   if(ink){if(start<0)start=x;}
   else if(start>=0){
    if(n==48)return "";
    a[n]=start;b[n++]=x;start=-1;
   }
  }
  // YYYY年M月D日 HH:mm[:ss]. Require the three separators and a narrow colon.
  for(int i=0;i+14<n;i++){
   if(b[i+4]-a[i+4]<h*.7)continue;
   for(int mo=1;mo<=2;mo++)for(int day=1;day<=2;day++){
    int month=i+5,dt=month+mo+1,t=dt+day+1;
    if(t+4>=n||b[dt-1]-a[dt-1]<h*.6||b[t-1]-a[t-1]<h*.5||b[t+2]-a[t+2]>h*.23)continue;
    if(a[t]-b[t-1]<h*.18||b[t+4]-a[i]>h*14)continue;
    int year=number(p,w,a,b,i,4,top,bottom);
    if(year<2000||year>2099)continue;
    int m=number(p,w,a,b,month,mo,top,bottom),d=number(p,w,a,b,dt,day,top,bottom);
    int hour=number(p,w,a,b,t,2,top,bottom),min=number(p,w,a,b,t+3,2,top,bottom);
    if(hour<0||min<0)continue;
    String v=valid(year,m,d,hour,min);
    if(!v.isEmpty())return v;
   }
  }
  return "";
 }
 static int number(boolean[] p,int w,int[] a,int[] b,int i,int count,int top,int bottom){
  int v=0;
  for(int j=i;j<i+count;j++){
   int d=digit(p,w,a[j],b[j],top,bottom);
   if(d<0)return -1;
   v=v*10+d;
  }
  return v;
 }
}