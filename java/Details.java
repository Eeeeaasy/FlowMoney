package cn.flow.local;
import java.util.regex.*;
import java.util.*;
class Details {
 String desc="",date="",time="";
 int side;
 long amount;
 boolean blocked,group;
 static Details parse(String raw){
  Details r=new Details();
  String s=raw.replace('−','-').replace('－','-').replace('＋','+').replace('￥','¥').replaceAll("[ \\t]*[\\r\\n]+[ \\t]*","\n").trim();
  String flat=s.replace('\n',' ');
  r.blocked=flat.matches(".*(支付密码|输入密码|验证码|指纹验证|确认付款|转账失败|支付失败|已退回|输入法|按住说话|本人账户互转|待付款|待支付|交易关闭|待领取|未支付|待收款|提现成功).*");
  if(r.blocked)return r;
  PaidAt.apply(r,PaidAt.text(raw));
  r.group=flat.contains("群收款")&&!flat.contains("发起群收款");
  if(r.group){
   String top=s.split("\\d+\\s*人已支付",2)[0];
   r.amount=Parse.group(top).amount;
   r.side=r.amount>0?-1:0;
   Matcher received=Pattern.compile("(?:已收到|已收款|共收款) *¥ *(\\d+\\.\\d{2})").matcher(top.replace('\n',' '));
   if(r.amount==0&&received.find()){r.amount=Parse.input(received.group(1));r.side=1;}
   r.desc=Product.note(top);
   return r;
  }
  boolean refund=flat.matches(".*(退款成功|退款到账|已退款|退款详情).*");
  boolean in=flat.matches(".*(已到账|收款成功|已存入零钱|收到转账|你已收款|已收钱|转账收入).*");
  boolean out=flat.matches(".*(付款成功|支付成功|已转出|对方已收款|转账支出|已支付|转账给对方).*");
  String[] lines=s.split("\\n");
  for(int i=0;i<Math.min(lines.length,14);i++){
   String a=lines[i].replace(" ","");
   boolean split=a.matches("[+¥-]")&&i+1<lines.length;
   if(split)a+=lines[i+1].trim();
   if(!a.matches("[+-]?¥?[0-9,]{1,12}\\.\\d{2}元?"))continue;
   if(i>0&&lines[i-1].matches(".*(优惠|原价|订单金额|立减|折扣).*"))continue;
   if(!flat.matches(".*(账单详情|交易详情|支付成功|交易成功|转账|已到账|收款成功|付款成功|退款|支付时间).*"))break;
   r.amount=Parse.input(a.replaceAll("[^0-9.]",""));
   in|=a.startsWith("+");out|=a.startsWith("-");
   break;
  }
  r.side=refund?2:in==out?0:in?1:-1;
  if(r.amount==0){
   Matcher signed=Pattern.compile("(?<![0-9.])([+-]) *¥? *([0-9]{1,9}\\.\\d{2})(?![0-9.])").matcher(flat.split("原价|订单金额|活动优惠|支付时间",2)[0]);
   if(signed.find()&&flat.matches(".*(交易详情|账单详情|交易成功|支付成功|已到账|支付时间).*")){
    long value=Parse.input(signed.group(2));
    boolean plus=signed.group(1).equals("+");
    if(!signed.find()){r.amount=value;r.side=refund?2:plus?(out?0:1):(in?0:-1);}
   }
  }
  if(r.amount==0&&!refund&&!in){
   Parse.Result result=Parse.receipt(flat);
   r.amount=result.amount;
   if(result.transfer&&result.amount>0)r.side=-1;
  }
  if(r.amount==0&&flat.matches(".*(交易成功|交易详情|账单详情|转账详情|支付成功|已到账|收款成功|付款成功).*"))r.amount=Parse.candidate(flat);
  r.desc=Product.extract(s);
  return r;
 }
}
