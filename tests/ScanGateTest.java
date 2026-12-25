package cn.flow.local;
public class ScanGateTest {
 public static void main(String[] args){
  ScanGate gate=new ScanGate();
  long a=gate.begin(0);
  assert a!=0 && gate.begin(100)==0;
  gate.disconnect();
  assert gate.pending(a) && gate.startRead(a,500);
  assert !gate.startRead(a,600);
  assert gate.begin(25499)==0;
  long b=gate.begin(25500);
  assert b!=0 && !gate.valid(a,25500) && !gate.finish(a);
  assert !gate.startRead(b,33500);
  long c=gate.begin(3600000);
  assert c!=0 && gate.startRead(c,3600500);
  gate.disconnect();
  assert !gate.valid(c,3600600);
  long d=gate.begin(3600600);
  assert d!=0 && !gate.finish(c);
  assert gate.finish(d)&&!gate.finish(d);
  System.out.println("PASS: duplicate taps, sleep, timeout, reconnect and stale completion");
 }
}
