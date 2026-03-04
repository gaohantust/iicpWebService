package com.tjpd.platform.redis.vo;


import com.tjpd.platform.redis.properties.RedisProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Data
@Slf4j
public class RedisInfoVo {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(RedisInfoVo.class);

    public RedisInfoVo(){
        getConfigResource();
    }

    private String deployType;

    private String host;
    private int port;
    private String password;
    private int database;

    private int maxTotal;
    private int maxIdle;
    private int minIdle;

    private String master;
    private Set<String> hosts;

    public void getConfigResource(){
        loadBaseConfigInfo();     //加载基础参数配置
        loadPropEvnConfigInfo();  //加载环境参数配置
    }
    /**
     * 加载基础参数配置
     */
    public void loadBaseConfigInfo(){
        int maxTotal = RedisProperties.getInt("lettuce.pool.maxTotal");
        int maxIdle = RedisProperties.getInt("lettuce.pool.maxIdle");
        int minIdle = RedisProperties.getInt("lettuce.pool.minIdle");

        this.maxTotal = maxTotal;
        this.maxIdle = maxIdle;
        this.minIdle = minIdle;
    }

    /**
     * 加载环境参数配置
     */
    public void loadPropEvnConfigInfo(){
        String deploy = RedisProperties.getString("redis.deploy");
        String host = RedisProperties.getString("redis.host");
        int port = RedisProperties.getInt("redis.port");
        String password = RedisProperties.getString("redis.password");
        int database = RedisProperties.getInt("redis.database");

        String master = RedisProperties.getString("lettuce.sentinel.master");
        String sentinelNodes = RedisProperties.getString("lettuce.sentinel.nodes");

        this.deployType = deploy;
        this.host = host;
        this.port = port;
        this.password = password;
        this.database = database;

        this.master = master;

        if(sentinelNodes != null && !"".equals(sentinelNodes.trim())){
            String[] sentinels = sentinelNodes.split(",");
            hosts = new HashSet<>();
            hosts.addAll(Arrays.asList(sentinels));
        }
      /*  if("single".equals(deployType)){
            log.info("load redis single conn info from properties : host->"  + this.host + ", port->" + this.port + ", password->" + this.password+ ", database->" + this.database);
        }else if("sentinel".equals(deployType)){
            log.info("load redis sentinel conn info from properties : master->"  + this.master + ", hosts->" + sentinelNodes);
        }*/
    }

    public String getDeployType() {
        return deployType;
    }

    public void setDeployType(String deployType) {
        this.deployType = deployType;
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getMaxTotal() {
        return maxTotal;
    }

    public void setMaxTotal(int maxTotal) {
        this.maxTotal = maxTotal;
    }

    public int getMaxIdle() {
        return maxIdle;
    }

    public void setMaxIdle(int maxIdle) {
        this.maxIdle = maxIdle;
    }

    public int getMinIdle() {
        return minIdle;
    }

    public void setMinIdle(int minIdle) {
        this.minIdle = minIdle;
    }

    public String getMaster() {
        return master;
    }

    public void setMaster(String master) {
        this.master = master;
    }

    public Set<String> getHosts() {
        return hosts;
    }

    public void setHosts(Set<String> hosts) {
        this.hosts = hosts;
    }

    public int getDatabase() {
        return database;
    }

    public void setDatabase(int database) {
        this.database = database;
    }
}

