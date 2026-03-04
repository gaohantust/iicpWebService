package com.tjpd.platform.util;

import com.tjpd.platform.redis.service.RedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author GH
 * @description: 用于给工位、托盘进行加锁、解锁操作。
 * @date 2023-12-28 18:47:45
 * @version: 1.0
 */
@Component
public class IicpLock {

    @Autowired
    private RedisService redisService;

    public void lock(String key){
        while(true) {
            if(redisService.synchronizedSetKey(key, "",30)) {
                break;
            }
            try{
                Thread.sleep(100);
            }catch (Exception e){}
        }
    }
    public void lock(String key,long expireSeconds){
        while(true) {
            if(redisService.synchronizedSetKey(key, "",expireSeconds)) {
                break;
            }
            try{
                Thread.sleep(100);
            }catch (Exception e){}
        }
    }
    public void unLock(String key){
        // reentrantLock.unlock();
        redisService.del(key);
    }

    /**工位锁**/
    public void stationLock(String key){
        lock(Global.redis_locks +"station:"+key);
    }
    public void unStationLock(String key){
        unLock(Global.redis_locks +"station:"+key);
    }

    /**托盘锁**/
    public void palletLock(String key){
        if(StringUtils.isNotEmpty(key)){
            lock(Global.redis_lock_pallet_pre+key);
           // System.out.println(sdf.format(new Date())+"__________加锁"+Global.redis_lock_pallet_pre+key);
        }
    }
    public void unPalletLock(String key){
        if(StringUtils.isNotEmpty(key)){
            unLock(Global.redis_lock_pallet_pre+key);
           // System.out.println(sdf.format(new Date())+"__________解锁"+Global.redis_lock_pallet_pre+key);
        }
    }

    /**任务锁**/
    public void taskLock(String key){
        if(StringUtils.isNotEmpty(key)){
            lock(Global.redis_lock_task_pre+key);
           // System.out.println(sdf.format(new Date())+"__________加锁"+Global.redis_lock_pallet_pre+key);
        }
    }
    public void unTaskLock(String key){
        if(StringUtils.isNotEmpty(key)){
            unLock(Global.redis_lock_task_pre+key);
           // System.out.println(sdf.format(new Date())+"__________解锁"+Global.redis_lock_pallet_pre+key);
        }
    }

    /**套料图型号锁**/
    public void casingModelLock(String key){
        if(StringUtils.isNotEmpty(key)){
            lock(Global.redis_lock_casingModel_pre+key);
        }
    }
    public void unCasingModelLock(String key){
        if(StringUtils.isNotEmpty(key)){
            unLock(Global.redis_lock_casingModel_pre+key);
        }
    }

    // 可解决并发场景下机器人getPallt通过工件型号从实时表中重复获取表ID，然后保存时报乐观锁问题
    public boolean tryLock(String key){
        return redisService.synchronizedSetKey(Global.redis_locks +key, "",10);
    }
}
