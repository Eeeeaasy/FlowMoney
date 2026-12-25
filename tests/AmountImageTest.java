package cn.flow.local;
import java.util.Arrays;

public final class AmountImageTest {
 static void row(int[] p,int w,int y,int left,int color){
  int[] widths={24,24,7,24,24};
  for(int i=0;i<widths.length;i++){
   for(int j=i==2?52:0;j<60;j++)
    Arrays.fill(p,(y+j)*w+left,(y+j)*w+left+widths[i],color);
   left+=widths[i]+5;
  }
 }
 static void priceTests(){
  int w=600,h=900;
  int[] p=new int[w*h];
  for(int background:new int[]{0xff111111,0xffeeeeee}){
   Arrays.fill(p,background);
   assert AmountImage.priceRows(p,w,h,2*w)==null;
   row(p,w,300,238,~background);
   assert Arrays.equals(AmountImage.priceRows(p,w,h,2*w),new int[]{280,380});
   row(p,w,550,238,~background);
   assert AmountImage.priceRows(p,w,h,2*w)==null;
   Arrays.fill(p,background);
   row(p,w,200,50,~background);
   assert AmountImage.priceRows(p,w,h,2*w)==null;
  }
 }
 public static void main(String[] args){
  priceTests();
  for(int h:new int[]{1600,2341,3200}){
   int w=h*45/100, first=h/6, end=h*39/100;
   int[] full=new int[w*h];
   int size=h/40, x=w/3, top=h*29/100;
   for(int i=0;i<8;i++){
    int width=i<3?size:size/2;
    for(int row=top;row<top+size;row++)
     Arrays.fill(full,row*w+x,row*w+x+width,0xff25c774);
    x+=width+size/5;
   }
   int[] band=Arrays.copyOfRange(full,first*w,end*w);
   int[] expected=AmountImage.groupBand(full,w,h);
   assert expected!=null&&expected[1]==top-Math.max(6,size/5);
   assert Arrays.equals(expected,AmountImage.groupBand(band,w,h,first));
   Arrays.fill(band,0);
   assert AmountImage.groupBand(band,w,h,first)==null;
   System.out.println(w+"x"+h+" group search: "+band.length+" / "+full.length+" pixels copied");
  }
 }
}
