package com.tjpd.tasks;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ReadWriteLockDemo {
    private static boolean isRunning = false;
    public static ReadWriteLock readWriteLock = new ReentrantReadWriteLock();
    public static void main(String[] args) {

    }

}
/*
  自定义缓存 set get
 */
class MyCache {
    private volatile Map<String,Object> map = new HashMap<>();

    //存，写
    public void put(String key,Object value){
        ReadWriteLockDemo.readWriteLock.writeLock().lock();
        try {
            System.out.println(Thread.currentThread().getName()+"写入"+key);

            map.put(key,value);
            System.out.println(Thread.currentThread().getName()+"写入成功"+key);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            ReadWriteLockDemo.readWriteLock.writeLock().unlock();
        }
    }
    //取，读
    public void get(String key){
        ReadWriteLockDemo.readWriteLock.readLock().lock();
        try {
            System.out.println(Thread.currentThread().getName()+"读取"+key);
            Object o = map.get(key);
            System.out.println(Thread.currentThread().getName()+"读取成功"+o);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            ReadWriteLockDemo.readWriteLock.readLock().unlock();
        }
    }
}