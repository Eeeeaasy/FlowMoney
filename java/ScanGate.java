package cn.flow.local;

/** Main-thread only. Deadlines use elapsedRealtime, including device sleep. */
final class ScanGate {
 static final long CONNECT_MS=8000, READ_MS=25000;
 private long serial, current, until;
 private boolean reading;
 long begin(long now){
  if(current!=0 && now<until)return 0;
  current=++serial;
  reading=false;
  until=now+CONNECT_MS;
  return current;
 }
 boolean pending(long id){return id!=0 && current==id && !reading;}
 boolean valid(long id,long now){return id!=0 && current==id && now<until;}
 boolean startRead(long id,long now){
  if(!pending(id)||!valid(id,now))return false;
  reading=true;until=now+READ_MS;
  return true;
 }
 boolean finish(long id){
  if(id==0||id!=current)return false;
  current=0;return true;
 }
 void disconnect(){if(reading)current=0;}
}
