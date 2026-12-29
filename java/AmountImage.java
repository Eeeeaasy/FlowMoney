package cn.flow.local;
// Pure pixel geometry. Removes only a detached, horizontal leading minus.
class AmountImage {
 static boolean green(int p){
  int r=(p>>16)&255,g=(p>>8)&255,b=p&255;
  return g>100&&g>r+45&&g>b+20;
 }
 static int[] groupBand(int[] p,int w,int h){return groupBand(p,w,h,0);}
 static int[] groupBand(int[] p,int w,int h,int firstRow){
  int bestStart=0,bestEnd=0,start=-1;
  for(int y=h/6;y<h*39/100;y++){
   int count=0;
   for(int x=w/4;x<w*4/5;x++)if(green(p[(y-firstRow)*w+x]))count++;
   if(count>w/100){if(start<0)start=y;}
   else if(start>=0){if(y-start>bestEnd-bestStart){bestStart=start;bestEnd=y;}start=-1;}
  }
  if(start>=0&&h*39/100-start>bestEnd-bestStart){bestStart=start;bestEnd=h*39/100;}
  if(bestEnd-bestStart<h/80)return null;
  int left=w,right=0;
  for(int y=bestStart;y<bestEnd;y++)for(int x=w/4;x<w*4/5;x++)
   if(green(p[(y-firstRow)*w+x])){left=Math.min(left,x);right=Math.max(right,x);}
  int pad=Math.max(6,(bestEnd-bestStart)/5);
  // This layout places "已支付" on the left and the amount on the right.
  int bandHeight=bestEnd-bestStart;
  java.util.ArrayList<int[]> spans=new java.util.ArrayList<>();
  int at=left;
  while(at<=right){
   boolean ink=false;for(int y=bestStart;y<bestEnd;y++)if(green(p[(y-firstRow)*w+at])){ink=true;break;}
   if(!ink){at++;continue;}
   int begin=at++;
   for(;at<=right;at++){
    boolean found=false;for(int y=bestStart;y<bestEnd;y++)if(green(p[(y-firstRow)*w+at])){found=true;break;}
    if(!found)break;
   }
   spans.add(new int[]{begin,at});
  }
  // Require three broad status glyphs before the narrower currency and digits.
  if(spans.size()<8)return null;
  for(int i=0;i<3;i++)if(spans.get(i)[1]-spans.get(i)[0]<bandHeight*0.75)return null;
  if(spans.get(3)[1]-spans.get(3)[0]>bandHeight*0.8)return null;
  left=spans.get(4)[0]-Math.max(2,pad/3);
  return new int[]{left,Math.max(0,bestStart-pad),Math.min(w,right+pad),Math.min(h,bestEnd+pad)};
 }
 // Input is the middle half of the normal OCR area. Return a vertical
 // interval only for a single, prominent, centered line with decimal cents.
 static int[] priceRows(int[] pixels,int width,int height,int screenWidth){
  int start=-1, best=0, runnerUp=0, top=0;
  int[] first=new int[width],last=new int[width];
  for(int y=0;y<=height;y++){
   int ink=0;
   if(y<height){
    int offset=y*width, base=luma(pixels[offset]);
    for(int x=0;x<width;x++){
     if(Math.abs(luma(pixels[offset+x])-base)>95)ink++;
    }
   }
   if(ink>screenWidth/110){
    if(start<0)start=y;
    continue;
   }
   if(start<0)continue;
   int row=start,h=y-start;
   start=-1;
   if(h*28<screenWidth||h*10>=screenWidth)continue;
   java.util.Arrays.fill(first,h);
   java.util.Arrays.fill(last,-1);
   for(int j=0;j<h;j++){
    int offset=(row+j)*width,base=luma(pixels[offset]);
    for(int x=0;x<width;x++){
     if(Math.abs(luma(pixels[offset+x])-base)<=95)continue;
     first[x]=Math.min(first[x],j);
     last[x]=j;
    }
   }
   int left=width,right=0,glyphs=0,dot=-1;
   for(int x=0;x<width;){
    if(last[x]<0){x++;continue;}
    int from=x,lo=h,hi=-1;
    while(x<width&&last[x]>=0){
     lo=Math.min(lo,first[x]);hi=Math.max(hi,last[x]);x++;
    }
    left=Math.min(left,from);right=x;glyphs++;
    if((x-from)*100>=3*h&&(x-from)*100<29*h&&(hi-lo+1)*100<32*h&&lo*2>h)dot=glyphs;
   }
   if(glyphs<4||glyphs>14||dot!=glyphs-2||left<h/3||width-right<h/3)continue;
   if(Math.abs(left+right-width)>screenWidth/12)continue;
   if(h>best){runnerUp=best;best=h;top=row;}else runnerUp=Math.max(runnerUp,h);
  }
  if(best==0||runnerUp*5>=best*4)return null;
  return new int[]{Math.max(0,top-best/3),Math.min(height,top+best+best/3)};
 }
 // Last resort for a clean signed price. Require two independent binarizations
 // to agree on every digit, including exactly two after the decimal point.
 static long signedPrice(int[] pixels,int w,int[] rows){
  if(rows==null)return 0;
  long a=readPrice(pixels,w,rows,100);
  return a>0&&a==readPrice(pixels,w,rows,160)?a:0;
 }
 private static long readPrice(int[] pixels,int w,int[] rows,int threshold){
  int h=rows[1]-rows[0],top=h,bottom=0;
  boolean[] mask=new boolean[w*h],column=new boolean[w];
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){
   if(luma(pixels[(rows[0]+y)*w+x])>=threshold)continue;
   mask[y*w+x]=column[x]=true;
   top=Math.min(top,y);bottom=Math.max(bottom,y+1);
  }
  int size=bottom-top;
  if(size<16||top==0||bottom==h)return 0;
  StringBuilder price=new StringBuilder();
  int previous=0;
  for(int x=0;x<w;){
   if(!column[x]){x++;continue;}
   int left=x,lo=bottom,hi=top;
   while(x<w&&column[x]){
    for(int y=top;y<bottom;y++)if(mask[y*w+x]){
     lo=Math.min(lo,y);hi=Math.max(hi,y+1);
    }
    x++;
   }
   int width=x-left,height=hi-lo;
   if(previous!=0&&left-previous>size/2)return 0;
   previous=x;
   if(price.length()==0){
    if(width<size/3||width>size||height*3>width||lo<top+size/4||hi>bottom-size/4)return 0;
    price.append('-');
   }else if(height*3<size&&width*3<size&&lo>top+size*2/3){
    price.append('.');
   }else{
    if(height*10<size*9)return 0;
    int digit=PaidAt.digit(mask,w,left,x,lo,hi,42,10);
    if(digit<0)return 0;
    price.append(digit);
   }
  }
  String text=price.toString();
  return text.matches("-[0-9]{1,9}[.][0-9]{2}")?Parse.ocrAmount(text):0;
 }
 private static int luma(int p){
  return (299*((p>>16)&255)+587*((p>>8)&255)+114*(p&255)+500)/1000;
 }
 static int numberStart(int[] pixels,int w,int h){
  int[] count=new int[w],top=new int[w],bottom=new int[w];
  java.util.Arrays.fill(top,h);
  int minY=h,maxY=-1;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){
   int p=pixels[y*w+x];
   int gray=(((p>>16)&255)*299+((p>>8)&255)*587+(p&255)*114)/1000;
   if(gray<120){count[x]++;top[x]=Math.min(top[x],y);bottom[x]=y;minY=Math.min(minY,y);maxY=Math.max(maxY,y);}
  }
  int left=0;while(left<w&&count[left]==0)left++;
  int end=left;while(end<w&&count[end]>0)end++;
  if(left==w||end==w)return 0;
  int y0=h,y1=-1;
  for(int x=left;x<end;x++){y0=Math.min(y0,top[x]);y1=Math.max(y1,bottom[x]);}
  int width=end-left,height=y1-y0+1,full=maxY-minY+1;
  if(height<2||width<height*2||height>full*0.3)return 0;
  if((y0+y1)/2.0<minY+full*0.3||(y0+y1)/2.0>minY+full*0.8)return 0;
  int next=end;while(next<w&&count[next]==0)next++;
  if(next==w||next-end>full||next-end<2)return 0;
  return end;
 }
}
