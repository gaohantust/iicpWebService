package com.tjpd.platform.redis.service;


import java.util.*;
import java.util.concurrent.TimeUnit;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.util.Global;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

/**
 * @Description: Redis服务入口类
 */
@Service
public class RedisService {

    @Autowired
    RedisTemplate<String, Object> redisTemplate;

    public BoundListOperations getBoundListOperationsByKey(String listKeyName) {
        return redisTemplate.boundListOps(listKeyName);
    }

    // =============================common============================

    /**
     * 指定缓存失效时间
     *
     * @param key键
     * @param time 时间(秒)
     * @return
     */
    public boolean expire(String key, long time) {
        try {
            if (time > 0) {
                redisTemplate.expire(key, time, TimeUnit.SECONDS);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 根据key 获取过期时间
     *
     * @param key 键 不能为null
     * @return 时间(秒) 返回0代表为永久有效
     */
    public long getExpire(String key) {
        return redisTemplate.getExpire(key, TimeUnit.SECONDS);
    }

    /**
     * 判断key是否存在
     *
     * @param key 键
     * @return true 存在 false不存在
     */
    public boolean hasKey(String key) {
        try {
            return redisTemplate.hasKey(key);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public synchronized boolean synchronizedSetKey(String redisKey, String value) {
        if (!hasKey(redisKey)) {
            set(redisKey, value, 30);
            return false;
        }
        return true;
    }

    public synchronized boolean synchronizedSetKey(String redisKey, Object value) {
        if (!hasKey(redisKey)) {
            set(redisKey, value, 30);
            return false;
        }
        return true;
    }

    public synchronized boolean synchronizedSetKey(String redisKey, String value, long time) {
        if (!hasKey(redisKey)) {
            set(redisKey, value, time);
            return true;
        }
        return false;
    }
    
    public synchronized void synchronizedCount(String redisKey, int step,int flag) {
        int t = (int)get(redisKey);
        if(flag==1){//增加
            t = t+step;
        }else{
            t = t-step;
        }
        set(redisKey, t);
    }

    /**
     * 删除缓存
     *
     * @param key 可以传一个值 或多个
     */
    @SuppressWarnings("unchecked")
    public void del(String... key) {
        if (key != null && key.length > 0) {
            if (key.length == 1) {
                redisTemplate.delete(key[0]);
            } else {
                redisTemplate.delete(CollectionUtils.arrayToList(key));
            }
        }
    }

    /**
     * 根据前缀删除key
     *
     * @param key
     * @return
     */
    public void delPrefix(String key) {
        // TODO Auto-generated method stub
       /* Set<String> keys = redisTemplate.keys(key);
        redisTemplate.delete(keys);*/

        Set<String> keys = redisTemplate.keys(key + "*");
        if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(keys)) {
            redisTemplate.delete(keys);
        }
    }

    /**
     * 匹配删除key（清理托盘已码放数据使用）
     *
     * @param prefix 前缀
     * @param suffix 后缀
     */
    public void delMatchingData(String prefix, String suffix) {
        Set<String> keys = redisTemplate.keys(prefix + "*" + suffix);
        if (org.apache.commons.collections4.CollectionUtils.isNotEmpty(keys)) {
            redisTemplate.delete(keys);
        }
    }

    // ============================String=============================

    /**
     * 普通缓存获取
     *
     * @param key键
     * @return 值
     */
    public Object get(String key) {
        return key == null ? null : redisTemplate.opsForValue().get(key);
    }

    /**
     * 普通缓存放入
     *
     * @param key   键
     * @param value 值
     * @return true成功 false失败
     */
    public boolean set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 普通缓存放入并设置时间
     *
     * @param key   键
     * @param value 值
     * @param time  时间(秒) time要大于0 如果time小于等于0 将设置无限期
     * @return true成功 false 失败
     */
    public boolean set(String key, Object value, long time) {
        try {
            if (time > 0) {
                redisTemplate.opsForValue().set(key, value, time, TimeUnit.SECONDS);
            } else {
                set(key, value);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 递增
     *
     * @param key 键
     * @param by  要增加几(大于0)
     * @return
     */
    public long incr(String key, long delta) {
        if (delta < 0) {
            throw new RuntimeException("递增因子必须大于0");
        }
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /**
     * 递减
     *
     * @param key 键
     * @param by  要减少几(小于0)
     * @return
     */
    public long decr(String key, long delta) {
        if (delta < 0) {
            throw new RuntimeException("递减因子必须大于0");
        }
        return redisTemplate.opsForValue().increment(key, -delta);
    }

    /**
     * 通过前缀获取储存在redis中的value
     *
     * @param prefix
     * @return
     */
    public Set<String> getByPrefix(String prefix) {
        // TODO Auto-generated method stub
        return redisTemplate.keys(prefix + "*");
    }

    // ================================Map=================================

    /**
     * HashGet
     *
     * @param key  键 不能为null
     * @param item 项 不能为null
     * @return 值
     */
    public Object hget(String key, String item) {
        return redisTemplate.opsForHash().get(key, item);
    }

    /**
     * 获取hashKey对应的所有键值
     *
     * @param key 键
     * @return 对应的多个键值
     */
    public Map<Object, Object> hmget(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * HashSet
     *
     * @param key 键
     * @param map 对应多个键值
     * @return true 成功 false 失败
     */
    public boolean hmset(String key, Map<String, Object> map) {
        try {
            redisTemplate.opsForHash().putAll(key, map);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * HashSet 并设置时间
     *
     * @param key  键
     * @param map  对应多个键值
     * @param time 时间(秒)
     * @return true成功 false失败
     */
    public boolean hmset(String key, Map<String, Object> map, long time) {
        try {
            redisTemplate.opsForHash().putAll(key, map);
            if (time > 0) {

                expire(key, time);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 向一张hash表中放入数据,如果不存在将创建
     *
     * @param key   键
     * @param item  项
     * @param value 值
     * @return true 成功 false失败
     */
    public boolean hset(String key, String item, Object value) {
        try {
            redisTemplate.opsForHash().put(key, item, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 向一张hash表中放入数据,如果不存在将创建
     *
     * @param key   键
     * @param item  项
     * @param value 值
     * @param time  时间(秒) 注意:如果已存在的hash表有时间,这里将会替换原有的时间
     * @return true 成功 false失败
     */
    public boolean hset(String key, String item, Object value, long time) {
        try {
            redisTemplate.opsForHash().put(key, item, value);
            if (time > 0) {
                expire(key, time);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 删除hash表中的值
     *
     * @param key  键 不能为null
     * @param item 项 可以使多个 不能为null
     */
    public void hdel(String key, Object... item) {
        redisTemplate.opsForHash().delete(key, item);
    }

    /**
     * 判断hash表中是否有该项的值
     *
     * @param key  键 不能为null
     * @param item 项 不能为null
     * @return true 存在 false不存在
     */
    public boolean hHasKey(String key, String item) {
        return redisTemplate.opsForHash().hasKey(key, item);
    }

    /**
     * hash递增 如果不存在,就会创建一个 并把新增后的值返回
     *
     * @param key  键
     * @param item 项
     * @param by   要增加几(大于0)
     * @return
     */
    public double hincr(String key, String item, double by) {
        return redisTemplate.opsForHash().increment(key, item, by);
    }

    /**
     * hash递减
     *
     * @param key键
     * @param item项
     * @param by要减少记(小于0)
     * @return
     */
    public double hdecr(String key, String item, double by) {
        return redisTemplate.opsForHash().increment(key, item, -by);
    }

    // ============================set=============================

    /**
     * 根据key获取Set中的所有值
     *
     * @param key键
     * @return
     */
    public Set<Object> sGet(String key) {
        try {
            return redisTemplate.opsForSet().members(key);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 根据value从一个set中查询,是否存在
     *
     * @param key键
     * @param value值
     * @return true 存在 false不存在
     */
    public boolean sHasKey(String key, Object value) {
        try {
            return redisTemplate.opsForSet().isMember(key, value);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 将数据放入set缓存
     *
     * @param key键
     * @param values值 可以是多个
     * @return 成功个数
     */
    public long sSet(String key, Object... values) {
        try {
            return redisTemplate.opsForSet().add(key, values);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 将set数据放入缓存
     *
     * @param key键
     * @param time时间(秒)
     * @param values值   可以是多个
     * @return 成功个数
     */
    public long sSetAndTime(String key, long time, Object... values) {
        try {
            Long count = redisTemplate.opsForSet().add(key, values);
            if (time > 0) {
                expire(key, time);
            }
            return count;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 获取set缓存的长度
     *
     * @param key键
     * @return
     */
    public long sGetSetSize(String key) {
        try {
            return redisTemplate.opsForSet().size(key);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 移除值为value的
     *
     * @param key键
     * @param values值 可以是多个
     * @return 移除的个数
     */
    public long setRemove(String key, Object... values) {
        try {
            Long count = redisTemplate.opsForSet().remove(key, values);
            return count;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    // ===============================list=================================

    /**
     * 获取list缓存的内容
     *
     * @param key键
     * @param start开始
     * @param end结束   0 到 -1代表所有值
     * @return
     */
    public List<Object> lGet(String key, long start, long end) {
        try {
            return redisTemplate.opsForList().range(key, start, end);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取list缓存的长度
     *
     * @param key键
     * @return
     */
    public long lGetListSize(String key) {
        try {
            return redisTemplate.opsForList().size(key);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 通过索引 获取list中的值
     *
     * @param key键
     * @param index索引 index>=0时， 0 表头，1 第二个元素，依次类推；index<0时，-1，表尾，-2倒数第二个元素，依次类推
     * @return
     */
    public Object lGetIndex(String key, long index) {
        try {
            return redisTemplate.opsForList().index(key, index);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 将list放入缓存
     *
     * @param key键
     * @param value值
     * @param time时间(秒)
     * @return
     */
    public boolean lSet(String key, Object value) {
        try {
            redisTemplate.opsForList().rightPush(key, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 将list放入缓存
     *
     * @param key键
     * @param value值
     * @param time时间(秒)
     * @return
     */
    public boolean lSet(String key, Object value, long time) {
        try {
            redisTemplate.opsForList().rightPush(key, value);
            if (time > 0) {
                expire(key, time);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 将list放入缓存
     *
     * @param key键
     * @param value值
     * @param time时间(秒)
     * @return
     */
    public boolean lSet(String key, List<Object> value) {
        try {
            redisTemplate.opsForList().rightPushAll(key, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 将list放入缓存
     *
     * @param key键
     * @param value值
     * @param time时间(秒)
     * @return
     */
    public boolean lSet(String key, List<Object> value, long time) {
        try {
            redisTemplate.opsForList().rightPushAll(key, value);
            if (time > 0) {
                expire(key, time);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 根据索引修改list中的某条数据
     *
     * @param key键
     * @param index索引
     * @param value值
     * @return
     */
    public boolean lUpdateIndex(String key, long index, Object value) {
        try {
            redisTemplate.opsForList().set(key, index, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 移除N个值为value
     *
     * @param key键
     * @param count移除多少个
     * @param value值
     * @return 移除的个数
     */
    public long lRemove(String key, long count, Object value) {
        try {
            Long remove = redisTemplate.opsForList().remove(key, count, value);
            return remove;
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 根据托盘位置编号新增托盘数据到redis公共方法
     *
     * @param request_id          请求工件id
     * @param pallet_position_no  托盘位置编号
     * @param palletPostStackPart 托盘已码放工件信息实体
     * @param palletPreStackPart  托盘预码放工件信息实体
     */
    public void addPalletDataToRedis(String request_id, String pallet_position_no, PalletPostStackPart palletPostStackPart, PalletPreStackPart palletPreStackPart) {
        // 如果“托盘已码放工件信息实体”不为空
        if (palletPostStackPart != null) {
            // （1）将“托盘已码放工件信息实体”存储到redis中，key为Global.redis_partRequestId+请求工件id+“$$”+托盘位置编号，redis缓存过期时间3分钟。
            set(Global.redis_partRequestId + request_id + "$$" + pallet_position_no, JSON.toJSON(palletPostStackPart).toString(), 1000 * 60 * 3);
        }

        //如果“托盘预码放工件信息实体”不为空
        if (palletPreStackPart != null) {
            //将“托盘预码放工件信息实体”存储到redis中，key为Global.redis_partPreStackPart+请求工件id+“$$”+托盘位置编号，Redis过期时间设置为3分钟。
            set(Global.redis_partPreStackPart + request_id + "$$" + pallet_position_no, JSON.toJSON(palletPreStackPart).toString(), 1000 * 60 * 3);
        }

    }

    /**
     * 根据托盘位置编号删除redis中托盘数据公共方法
     *
     * @param pallet_position_no 托盘位置编号
     */
    public void delPalletDataFromRedis(String pallet_position_no) {
        //删除redis中当前托盘的缓存数据。
        // 调用RedisService中delMatchingData方法删除key为（Global.redis_partRequestId+*+$$+托盘位置编号）的数据。
        delMatchingData(Global.redis_partRequestId, "$$" + pallet_position_no);
        // 删除key为（Global.redis_partPreStackPart+*+$$+托盘位置编号）的数据。
        delMatchingData(Global.redis_partPreStackPart, "$$" + pallet_position_no);
    }

    /**
     * 根据请求工件id删除redis中托盘数据公共方法
     *
     * @param request_id 请求工件id
     */
    public void delPalletPartDataFromRedis(String request_id) {
        //删除redis中当前工件对应的托盘缓存数据。
        // 调用RedisService中delPrefix方法删除key为（Global.redis_partRequestId+请求工件id+“*”）的数据。
        delPrefix(Global.redis_partRequestId + request_id);
        // 删除key为（Global.redis_partPreStackPart+请求工件id+“*”）的数据。
        delPrefix(Global.redis_partPreStackPart + request_id);
    }

    /**
     * 根据托盘位置编号查询redis中托盘预码放数据公共方法
     *
     * @param request_id 请求工件id
     * @return
     */
    public PalletPreStackPart getPalletPreDataFromRedis(String request_id) {
        //根据Global.redis_partPreStackPart+请求id+“$$”调用RedisService中getByPrefix方法从Redis中获取数据，如果存在数据，将value返回。
        Set<String> byPrefix = getByPrefix(Global.redis_partPreStackPart + request_id + "$$");
        if (!byPrefix.isEmpty()) {
            List<Object> objects = redisTemplate.opsForValue().multiGet(byPrefix);
            for (Object object : objects) {
                String value = object.toString();
                PalletPreStackPart palletPreStackPart = JSON.parseObject(value, PalletPreStackPart.class);
                return palletPreStackPart;
            }
        }
        return null;
    }

    /**
     * 根据托盘位置编号查询redis中托盘已码放数据公共方法
     *
     * @param request_id 请求工件id
     * @return
     */
    public PalletPostStackPart getPalletPostDataFromRedis(String request_id) {
        //根据Global.redis_partRequestId+请求id+“$$”调用RedisService中getByPrefix方法从Redis中获取数据，如果存在数据，将value返回。
        Set<String> byPrefix = getByPrefix(Global.redis_partRequestId + request_id + "$$");
        if (!byPrefix.isEmpty()) {
            List<Object> objects = redisTemplate.opsForValue().multiGet(byPrefix);
            for (Object object : objects) {
                String value = object.toString();
                PalletPostStackPart palletPostStackPart = JSON.parseObject(value, PalletPostStackPart.class);
                return palletPostStackPart;
            }
        }
        return null;
    }


    /**
     * 设置指定key的值，只有当key不存在时才设置成功
     *
     * @param key   键
     * @param value 值
     * @return true 设置成功 false 设置失败(键已存在)
     */
    public boolean setNX(String key, Object value) {
        try {
            return redisTemplate.opsForValue().setIfAbsent(key, value);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 设置指定key的值，只有当key不存在时才设置成功，并同时设置过期时间
     *
     * @param key   键
     * @param value 值
     * @param time  过期时间(秒)
     * @return true 设置成功 false 设置失败(键已存在)
     */
    public boolean setNX(String key, Object value, long time) {
        try {
            Boolean result = redisTemplate.opsForValue().setIfAbsent(key, value);
            if (result != null && result && time > 0) {
                redisTemplate.expire(key, time, TimeUnit.SECONDS);
            }
            return result != null && result;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }


}

