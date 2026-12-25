package cn.flow.local;
import java.util.*;
import java.util.regex.*;

final class Product {
 static final String KEY="商品说明|商品名称|商品信息|商品描述|商品详情|交易商品|订单描述|订单说明|付款说明|付款备注|转账说明|转账备注|收款说明|商品";
 static final String END="商户单号|订单编号|交易单号|订单号|商家单号|商户全称|商家全称|收款方|付款方|收单机构|支付方式|付款方式|支付时间|交易时间|支付奖励|交易详情|交易服务|账单管理|账单分类|交易状态|当前状态|商家小程序|订单金额|原价|活动优惠|平台立减|支付优惠|优惠金额|立即领取|更多|查看详情|共\\s*\\d+\\s*件|实付金额|发起群收款|交易对方|开票|银行单号|备注信息|商户名称|店铺名称|服务商|支付成功|交易成功";
 static final Pattern LABEL=Pattern.compile("(?:^|[\\n\\s,，;；|])("+KEY+")[：:,， \\t]*");
 static final Pattern STOP=Pattern.compile("(?:^|[\\n\\s,，;；|])(?:"+END+"|"+KEY+")(?:[：:,， \\n]|$)|(?:商户单号|交易单号|收款方全称|商户全称|收单机构|支付方式|付款方式|支付奖励|共\\s*\\d+\\s*件)");
 static String clean(String s){
  s=s.replaceAll("[\\u200B-\\u200F\\uFEFF]","").trim();
  Matcher end=STOP.matcher(s);
  if(end.find())s=s.substring(0,end.start());
  s=s.replaceAll("^[：:,，|\\s]+|[›>＞,，|\\s]+$","").replaceAll("\\s*\\n\\s*","").trim();
  if(s.isEmpty()||s.length()>180||s.matches("(?i).*(单号|订单编号|流水号|验证码|订单ID|[0-9]{9,}|https?://|卡号|储蓄卡\\(|信用卡\\().*")
   ||s.matches("(?i)(?:[a-z0-9_-]{10,}|[+¥￥.0-9 -]+元?|待使用|待核销|已使用|已完成|更多|暂无|无|详情|商品|交易详情|查看订单|商家|积分|商品说明|展开|收起|已支付.*|立即领取.*|[0-9]{1,2}:[0-9]{2}.*)"))return "";
  return s;
 }
 static String extract(String raw){
  String s=raw.replaceAll("[\\p{Cf}]","").replaceAll("[\\p{Z}\\t]+"," ").replaceAll("\\r?\\n+","\n")
   .replaceAll("商\\s*品\\s*说\\s*明","商品说明").replaceAll("商\\s+品","商品");
  Matcher label=LABEL.matcher(s);
  String best="";int score=0;
  while(label.find()){
   String tail=s.substring(label.end()).trim();
   String[] parts=tail.split("\\n",4);
   String single=clean(parts[0]);
   if(single.isEmpty())continue;
   String joined=single;
   for(int i=1;i<Math.min(3,parts.length);i++){
    String next=clean(parts[i]);
    if(next.isEmpty()||next.equals(single)||next.matches("^(?:"+END+"|"+KEY+").*"))break;
    if(!(next.length()<=2||single.endsWith("-")||single.length()>=14||single.startsWith("【")))break;
    joined+=next;
   }
   int rank=label.group(1).equals("商品")?2:3;
   if(rank>score&&joined.length()<=180){best=joined;score=rank;}
  }
  if(score>=3)return best;
  int section=s.lastIndexOf("交易详情");
  if(section>=0){
   String tail=s.substring(section+4);
   Matcher card=Pattern.compile("【[^】\\n]{1,32}】[^\\n]{1,150}(?:\\n[^\\n]{1,50})?").matcher(tail);
   if(card.find()){
    String product=clean(card.group());
    if(!product.isEmpty())return product;
   }
   Matcher product=Pattern.compile("(?:待使用|待核销|已核销|已使用)\\s+(.{1,180}?)\\s*共\\s*\\d+\\s*件",Pattern.DOTALL).matcher(tail);
   if(product.find())return clean(product.group(1));
  }
  return best;
 }
 static String note(String s){
  Matcher m=Pattern.compile("每份金额\\s*[¥￥]?\\s*\\d+(?:\\.\\d{1,2})?\\s+(.{1,100}?)\\s+已支付",Pattern.DOTALL).matcher(s);
  return m.find()?clean(m.group(1)):"";
 }
}