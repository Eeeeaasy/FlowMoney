package cn.flow.local;

import java.util.LinkedHashMap;
import java.util.Map;

// Only fixed stage labels and monotonic durations. Never pass recognized content.
final class ScanTrace {
 final long start;
 final String entry;
 private long last;
 private boolean ended;
 private final Map<String,Long> stages=new LinkedHashMap<>();
 ScanTrace(long click,long opened){
  boolean tile=click>0&&click<=opened&&opened-click<120000;
  start=last=tile?click:opened;
  entry=tile?"控制中心":"快捷入口";
  if(tile)mark("启动入口",opened);
 }
 synchronized void mark(String name,long time){
  if(ended||time<last)return;
  stages.put(name,stages.getOrDefault(name,0L)+time-last);
  last=time;
 }
 synchronized String finish(String status,long time){
  if(ended)return null;
  if(time>last)mark("其他等待",time);
  ended=true;
  StringBuilder text=new StringBuilder(entry).append(" · ").append(status).append("|").append(last-start);
  for(Map.Entry<String,Long> e:stages.entrySet())
   text.append("\n").append(e.getKey()).append("|").append(e.getValue());
  return text.toString();
 }
 static String prepend(String item,String previous){
  String[] entries=previous.split("\n\n",5);
  StringBuilder result=new StringBuilder(item);
  for(int i=0;i<Math.min(4,entries.length);i++)if(!entries[i].isEmpty())result.append("\n\n").append(entries[i]);
  return result.toString();
 }
}
