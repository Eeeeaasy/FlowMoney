package cn.flow.local;
import java.util.regex.*;
import java.math.BigDecimal;
class Parse {
 static final Pattern paid=Pattern.compile("支付成功|付款成功|成功付款|成功支付|已付款|已支付|消费成功|支出|付款金额|支付金额|实付");
 static final Pattern skip=Pattern.compile("退款|退回|收款|到账|收入|失败|待支付|待付款|取消|验证码|还款|转入|红包|撤销|待确认|未支付");
 static final Pattern money=Pattern.compile("(?:[¥￥]\\s*|(?<![0-9.,-])(?=[0-9,]+(?:\\.\\d{1,2})?\\s*元))((?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d{1,2})?)(?![\\d.,])");
 static final Pattern outgoing=Pattern.compile("你(?:已|成功)?向.{1,40}?转账|您(?:已|成功)?向.{1,40}?转账|(?:你|您)(?:已|成功)?转账给|已转账给|转账支出|转账成功|成功转账|转出成功|已转出|转账已发起|转账已被领取");
 static final Pattern incoming=Pattern.compile("向[你您]转账|转账给[你您]|给[你您]转账|收到|待领取|请收款|待收款|待支付|未成功|不成功|待验证|转账申请");
 static class Result {
  long amount;
  boolean transfer;
  String reason;
  Result(String reason){this.reason=reason;}
 }
 static Result inspect(String title,String body,boolean wx){
  String prefix="^(?:\\[\\d+条\\])?\\s*微信支付(?:通知|凭证|助手)?";
  if(wx && !title.matches(prefix+"\\s*$") &&
      !(title.equals("微信")&&body.matches("(?s)"+prefix+"\\s*[:：].*")))
   return new Result("未匹配微信支付来源，已跳过");
  String s=title+" "+body;
  boolean transfer=outgoing.matcher(s).find();
  if(skip.matcher(s.replace("收款方","").replace("收款人","")).find()||incoming.matcher(s).find())
   return new Result("可能是收款、退款或未完成的交易");
  if((s.contains("转账")&&!transfer)||(!transfer&&!paid.matcher(s).find()))
   return new Result("没有明确的付款或转出标记");
  Matcher m=money.matcher(s);
  if(!m.find())return new Result("未读到带元或 ¥ 的金额");
  String a=m.group(1).replace(",","");
  if(a.length()>12||m.find())return new Result("金额过长或存在多个金额");
  Result r=new Result(transfer?"已识别转出":"已识别付款");
  r.amount=new BigDecimal(a).movePointRight(2).longValueExact();
  r.transfer=transfer;
  if(r.amount==0)r.reason="零金额已跳过";
  return r;
 }
 static long cents(String title,String body,boolean wx){
  return inspect(title,body,wx).amount;
 }
 static long candidate(String raw){
  Matcher m=Pattern.compile("(?<![0-9.,])([0-9]{1,9}\\.\\d{2})(?![0-9.,])").matcher(raw.replaceAll("(?<=\\d),(?=\\d{3}(?:,|\\.))",""));
  if(!m.find())return 0;
  long v=new BigDecimal(m.group(1)).movePointRight(2).longValueExact();
  return m.find()?0:v;
 }
 static long input(String raw){
  String s=raw.trim();
  return s.matches("[0-9]{1,9}(\\.[0-9]{1,2})?")?new BigDecimal(s).movePointRight(2).longValueExact():0;
 }
 static long ocrAmount(String raw){
  if(raw==null)return 0;
  String s=raw.trim().replaceAll("\\s+","").replace('￥','¥');
  if(!s.matches("[-¥$]?[¥$]?(?:\\d{1,3}(?:,\\d{3})+|\\d{1,9})(?:\\.\\d{2})?(?:元)?"))return 0;
  boolean marked=s.contains("¥")||s.contains("$")||s.endsWith("元");
  if(!marked&&!s.contains("."))return 0;
  return input(s.replaceAll("[-¥$,元]",""));
 }
 static long agree(long a,int ca,long b,int cb,long c,int cc){
  if(a<=0||ca<65||b<=0||cb<65||a!=b)return 0;
  return c>0&&cc>=65&&c!=a?0:a;
 }
 static Result receipt(String text){
  String s=text.replaceAll("\\s+"," ").trim();
  if(s.contains("群收款"))return group(s);
  if(s.matches(".*(退回|退款|已退|转入|待付款|支付密码|失败|取消|撤销|未成功|未支付|收到转账|转账给[你您]|向[你您]转账|确认收款|收款成功|已存入零钱|[你您]已收款|已到账).*"))
   return new Result("收款、退款或状态不明确，跳过");
  boolean transfer=outgoing.matcher(s).find()||s.matches(".*(对方已收款|等待对方收款|待对方收款|已转账，等待对方确认).*");
  if(!transfer&&!s.contains("转账")&&(s.contains("支付成功")||s.contains("付款成功")))
   return inspect("微信支付",s,true);
  if(!transfer)
   return new Result("读到页面，未确认转出方向");
  Matcher m=money.matcher(s);
  if(!m.find())return new Result("读到转出状态，未读到明确金额");
  String value=m.group(1).replace(",","");
  if(value.length()>12||m.find())return new Result("金额不唯一或超出范围");
  Result r=new Result("已识别转出，请核对后确认");
  r.transfer=true;
  r.amount=new BigDecimal(value).movePointRight(2).longValueExact();
  if(r.amount==0)r.reason="零金额已跳过";
  return r;
 }
 static Result group(String s){
  Result r=new Result("群收款尚未读到本人的已支付金额");
  if(s.matches(".*(退款|退回|未支付|待支付).*"))return r;
  String summary=s.split("\\d+\\s*人已支付",2)[0];
  Matcher m=Pattern.compile("已支付\\s*[¥￥]\\s*(\\d{1,9}(?:\\.\\d{1,2})?)(?![\\d.])").matcher(summary);
  if(!m.find())return r;
  long value=input(m.group(1));
  if(value<=0||m.find())return r;
  r.amount=value;r.reason="群收款本人已支付";return r;
 }
}
