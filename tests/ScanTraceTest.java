package cn.flow.local;
public class ScanTraceTest {
 public static void main(String[] args){
  ScanTrace trace=new ScanTrace(10,50);
  trace.mark("等待连接",60);
  trace.mark("读取页面节点",83);
  trace.mark("打开核对面板",135);
  String result=trace.finish("金额已显示",135);
  assert result.equals("控制中心 · 金额已显示|125\n启动入口|40\n等待连接|10\n读取页面节点|23\n打开核对面板|52");
  assert trace.finish("超时",500)==null;
  String items="";
  for(int i=1;i<=7;i++){
   ScanTrace failed=new ScanTrace(0,200);
   items=ScanTrace.prepend(failed.finish("连接超时",200+i),items);
  }
  assert items.split("\n\n").length==5;
  assert items.startsWith("快捷入口 · 连接超时|7")&&items.endsWith("等待|3");
  System.out.println("PASS: elapsed stages, stale results, five-entry limit");
 }
}
