package cn.flow.local;
import java.util.*;

public final class ReceiptTest {
 static int count;
 static final Map<String,int[]> metrics=new LinkedHashMap<>();
 static final List<String> failures=new ArrayList<>();
 static void check(String name,String field,Object want,Object got){
  if(want==null)return;
  int[] pair=metrics.computeIfAbsent(field,k->new int[2]);
  pair[1]++;
  if(want.equals(got))pair[0]++;
  else failures.add(name+" "+field+": expected "+want+", got "+got);
 }
 static void bill(String name,String raw,long cents,int side,String stamp,String product){
  count++;
  Details d=Details.parse(raw);
  check(name,"blocked",false,d.blocked);
  check(name,"cents",cents,d.amount);
  check(name,"direction",side,d.side);
  check(name,"date/time",stamp,(d.date+" "+d.time).trim());
  check(name,"product",product,d.desc);
 }
 public static void main(String[] args){
  bill("wx-store","茶饮店\n附近门店\n小程序\n前往小程序\n服务\n交易详情\n−12.80\n茶饮店\n当前状态\n支付成功\n支付时间\n2026年12月26日 13:50:39\n商品\n茶饮店（示例分店）\n商户全称\n示例公司\n发起群收款",1280,-1,"2026-12-26 13:50","茶饮店（示例分店）");
  bill("wx-noodles","全部账单\n面馆\n−16.00\n当前状态\n支付成功\n支付时间\n2026年12月16日 19:14:13\n商品\n牛肉面\n商户全称\n示例商户\n发起群收款",1600,-1,"2026-12-16 19:14","牛肉面");
  bill("wx-discount","交易详情\n-5.20\n网购\n原价\n￥15.20\n优惠\n立减￥10.00\n支付成功\n支付时间 2026年12月16日 20:11:47\n商品\n商户单号\nXP123456789012345678901\n收单机构",520,-1,"2026-12-16 20:11","");
  bill("wx-split","朋友发起的群收款\n共￥26.34，均摊为3份，每份金额￥8.78\n打车+肉夹馍\n已支付￥8.78\n2人已支付\n甲 已支付￥8.78",878,-1,"","打车+肉夹馍");
  bill("ali-campus","账单详情\n学校\n-20.00\n交易成功\n支付时间\n2026-12-16 21:29:55\n商品说明\n校园充值\n支付奖励\n立即领取15积分",2000,-1,"2026-12-16 21:29","校园充值");
  bill("ali-coffee","账单详情\n咖啡店\n-4.51\n交易成功\n订单金额\n6.20\n活动优惠\n-0.30\n平台立减\n-0.89\n会员卡\n-0.50\n支付时间 2026-12-16 10:07:20\n交易详情\n咖啡店\n待使用\n【示例】冰拿铁11元券\n共1件",451,-1,"2026-12-16 10:07","【示例】冰拿铁11元券");
  bill("split-sign","支付成功\n－\n16.00\n支付时间 2024年2月29日 09:03",1600,-1,"2024-02-29 09:03","");
  bill("income","收款成功\n＋￥1,002.03\n到账时间 2025-01-01 00:01",100203,1,"2025-01-01 00:01","");
  bill("refund","退款成功\n+10.00\n退款时间 2025-02-29 10:00",1000,2,"","");
  for(String state:new String[]{"支付失败","待支付","本人账户互转","输入密码","交易关闭","待领取"}){
   Details d=Details.parse("账单详情\n-8.00\n"+state);
   count++;
   check(state,"blocked",true,d.blocked);
   check(state,"rejected amount",0L,d.amount);
  }
  System.out.println(count+" synthetic text cases (not image OCR)");
  metrics.forEach((field,n)->System.out.println(field+" "+n[0]+"/"+n[1]));
  if(!failures.isEmpty())throw new AssertionError(String.join("\n",failures));
 }
}
