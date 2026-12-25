package cn.flow.local;
import java.util.Arrays;

public final class AmountImageTest {
 public static void main(String[] args){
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
