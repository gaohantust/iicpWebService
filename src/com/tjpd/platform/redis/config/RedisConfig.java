package com.tjpd.platform.redis.config;


import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectMapper.DefaultTyping;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.vo.RedisInfoVo;
import com.tjpd.platform.util.Decrypt;
import com.tjpd.platform.util.StringUtils;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurerSupport;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.lettuce.DefaultLettucePool;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@EnableCaching // 开启缓存支持
public class RedisConfig extends CachingConfigurerSupport {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(RedisConfig.class);
    private final LogService logService = new LogService();

    @Resource
    LettuceConnectionFactory factory;


    /**
     * 配置redis数据库，默认为db0
     * @return
     */
    @Bean
    public StringRedisTemplate getStringRedisTemplate() {
        // 设置使用的redis数据库
        factory.setDatabase(redisVo.getDatabase());
        // 重新初始化工厂
        factory.afterPropertiesSet();
        return new StringRedisTemplate(factory);
    }

    //redis参数配置信息
    private RedisInfoVo redisVo = new RedisInfoVo();

    @Override
    @Bean
    public KeyGenerator keyGenerator() {
        return new KeyGenerator() {
            @Override
            public Object generate(Object target, Method method, Object... params) {
                StringBuffer sb = new StringBuffer();
                sb.append(target.getClass().getName());
                sb.append(method.getName());
                for (Object obj : params) {
                    //由于参数可能不同, 缓存的key也需要不一样
                    sb.append(obj.toString());
                }
                return sb.toString();
            }
        };
    }

    /**
     * 缓存管理器
     */
    @Bean
    public CacheManager cacheManager(RedisTemplate redisTemplate) {
        RedisCacheManager rcm = new RedisCacheManager(redisTemplate);
        //设置缓存过期时间
        rcm.setUsePrefix(false);
        rcm.setDefaultExpiration(600);  //默认策略 ，10分钟
        //配置不同缓存区域的过期时间，应用使用@Cacheable注解，设置value属性为以下指定的key，缓存的过期时间即为以下key值的过期时间
        Map<String, Long> expires = new HashMap<String, Long>();
        expires.put("business_data", 1800L);      //指定key策略，30分钟
        expires.put("system_data", 1800L);        //指定key策略，30分钟
        expires.put("common_data", 1800L);        //指定key策略，30分钟
        expires.put("test_data", 60L);            //指定key策略，30分钟
        rcm.setExpires(expires);
        try{
            redisTemplate.getClientList();
        }catch (Exception ex){
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("error", StringUtils.getExceptionInfo(ex));
            log.error(logService.formatMap("系统启动时连接redis服务失败,tomcat服务自动停止", "XTJK","", keyFieldsMap));
            System.exit(1);
        }
        return rcm;
    }

    /**
     * RedisTemplate配置
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(LettuceConnectionFactory lettuceConnectionFactory) {
        // 设置序列化
        Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer = new Jackson2JsonRedisSerializer<Object>(
                Object.class);
        ObjectMapper om = new ObjectMapper();
        om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        om.enableDefaultTyping(DefaultTyping.NON_FINAL);
        jackson2JsonRedisSerializer.setObjectMapper(om);
        // 配置redisTemplate
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<String, Object>();
        redisTemplate.setConnectionFactory(lettuceConnectionFactory);
        RedisSerializer<?> stringSerializer = new StringRedisSerializer();
        redisTemplate.setKeySerializer(stringSerializer);// key序列化
        redisTemplate.setValueSerializer(jackson2JsonRedisSerializer);// value序列化
        redisTemplate.setHashKeySerializer(stringSerializer);// Hash key序列化
        redisTemplate.setHashValueSerializer(jackson2JsonRedisSerializer);// Hash value序列化
        redisTemplate.afterPropertiesSet();
        return redisTemplate;
    }

    /**
     * @Function: RedisConfig.java
     * @Description: 连接工厂配置
     * @param:描述1描述
     * @return：返回结果描述
     * @throws：异常描述
     */
    @Bean
    public LettuceConnectionFactory lettuceConnectionFactory(DefaultLettucePool defaultLettucePool) {
        LettuceConnectionFactory factory = new LettuceConnectionFactory(defaultLettucePool);
        factory.setValidateConnection(true);
        return factory;
    }


    /**
     * @Function: RedisConfig.java
     * @Description: 连接池配置
     * @param:描述1描述
     * @return：返回结果描述
     * @throws：异常描述
     *
     */
    @Bean
    public DefaultLettucePool getDefaultLettucePool(RedisSentinelConfiguration redisSentinelConfiguration, GenericObjectPoolConfig poolConfig) throws Exception {
        if("single".equalsIgnoreCase(redisVo.getDeployType())){
            //redis单机模式配置
            DefaultLettucePool defaultLettucePool = new DefaultLettucePool(redisVo.getHost(), redisVo.getPort(), poolConfig);
            if(redisVo.getPassword() != null && !"".equals(redisVo.getPassword())){
                //将密文转换为明文
                String decPassword = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes(redisVo.getPassword()));
                //将解密后的密码放入property对象中
                redisVo.setPassword(decPassword);
                defaultLettucePool.setPassword(redisVo.getPassword());
                defaultLettucePool.setDatabase(redisVo.getDatabase());

            }
            return defaultLettucePool;
        }else if("sentinel".equalsIgnoreCase(redisVo.getDeployType())){
            // redis主从哨兵模式配置
            DefaultLettucePool defaultLettucePool = new DefaultLettucePool(redisSentinelConfiguration);
            defaultLettucePool.setPoolConfig(poolConfig);
            defaultLettucePool.afterPropertiesSet();
            return defaultLettucePool;
        }else{
            throw new RuntimeException("redis deploy type config error !!!, please check redis.properties.", new Throwable());
        }

    }

    /**
     * @Function: RedisConfig.java
     * @Description: 配置哨兵集群信息 master和host:ip
     * @param:描述1描述
     * @return：返回结果描述
     * @throws：异常描述
     *
     */
    @Bean
    public RedisSentinelConfiguration redisSentinelConfiguration() {
        return new RedisSentinelConfiguration(redisVo.getMaster(), redisVo.getHosts());
    }

    /**
     * @Function: RedisConfig.java
     * @Description: 线程池配置参数设置
     * @param:描述1描述
     * @return：返回结果描述
     * @throws：异常描述
     */
    @Bean
    public GenericObjectPoolConfig genericObjectPoolConfig() {
        GenericObjectPoolConfig poolConfig = new GenericObjectPoolConfig();
        poolConfig.setMaxIdle(redisVo.getMaxIdle());
        poolConfig.setMinIdle(redisVo.getMinIdle());
        poolConfig.setMaxTotal(redisVo.getMaxTotal());
        //todo 其他配置
        return poolConfig;
    }

}
