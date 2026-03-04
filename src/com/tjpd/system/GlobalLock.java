package com.tjpd.system;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class GlobalLock {
    //创建并实例化静态类变量“分拣策略工位锁集合”
    public static volatile Map<String, ReentrantLock> stationLocksOfSortingStrategy = new ConcurrentHashMap<>();
    //创建并实例化静态类变量“托盘位置锁集合”
  //  public static volatile Map<String, ReentrantLock> palletPositionLocks = new ConcurrentHashMap<>();
    //创建并实例化静态类变量“PLC读写锁”
    public static volatile ReentrantReadWriteLock plcReadWriteLock = new ReentrantReadWriteLock();
    //创建并实例化静态类变量“停靠位已发送returnPart工件集合” key:sortingStationNo2分拣停靠位编号 value:HashSet<任务编号+“,”+工件序号>
    public static volatile Map<String, Set<String>> partsOfSentReturnPart = new ConcurrentHashMap<>();

    public static volatile ReentrantLock queueLock = new ReentrantLock();

    public static ReentrantLock getStationLocksOfSortingStrategy(String stationNo){
        ReentrantLock lock = new ReentrantLock();
        if(stationLocksOfSortingStrategy.containsKey(stationNo)){
            lock = stationLocksOfSortingStrategy.get(stationNo);
        }else {
            stationLocksOfSortingStrategy.put(stationNo, lock);
        }
        return lock;
    }

}
