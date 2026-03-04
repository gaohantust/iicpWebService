package com.tjpd.setting.param.system.service;

import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.param.system.dao.ParamsDao;
import com.tjpd.setting.param.system.domain.Params;
import com.tjpd.support.controller.BigPartCodingController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * @Description 参数Service层
 * @Version 1.0
 */
@Service
public class ParamsService extends BaseService<Params> {

    private final static Logger log = LoggerFactory.getLogger(ParamsService.class);
    private LogService logService = new LogService();
    @Autowired
    public ParamsDao paramsDao;
    @Autowired
    private RedisService redisService;

    @Override
    public BaseDao<Params> getDao() {
        return paramsDao;
    }

    /**
     * 获取图纸解析参数列表
     *
     * @return
     */
    public List<Params> getParams(String group) {
        return paramsDao.getParams(group);
    }

    public Params getParams(String group, String key) {
        return paramsDao.getParams(group,key);
    }

    /**
     * 更新全部参数
     */
    public void updateDrawingParamsAll(List<Params> dxf) {
        for (int i = 0; i < dxf.size(); i++) {
            Params params = null;
            if(dxf.get(i)==null||dxf.get(i).getId()==null){
                params = new Params();
            }else{
                params = paramsDao.findByID(dxf.get(i).getId());
            }
            params.setDescription(dxf.get(i).getDescription());
            params.setGroup(dxf.get(i).getGroup());
            params.setParamKey(dxf.get(i).getParamKey());
            params.setParamName(dxf.get(i).getParamName());
            params.setParamValue(dxf.get(i).getParamValue());
            this.save(params);
            this.flush();
//            sanyParamsDao.update(dxf.get(i));
        }
    }


    /**
     * 保存码盘策略的优先级
     * 2023.02.06
     */
    public void palletStrategyPriority(List<String> obj) {
        paramsDao.palletStrategyPriority(obj);
    }

    public void sortDisorderingGrab(List<String> obj) {
        paramsDao.sortDisorderingGrab(obj);
    }


    void updateParamsValueById(String id,String param_value){
        String sql = "update params set param_value =:param_value where id =:id";
        Map<String, Object> execteMap = new HashMap<>();
        execteMap.put("id",id);
        execteMap.put("param_value",param_value);
        batchUpdate(sql,execteMap);
    }

    /**
     * 更新系统参数内存
     * @param params
     * @param isSave 是否存库
     */
    public void updateSystemParams(List<Params> params,boolean isSave) {
        String logStation = "XTJK";
        try {
            for (int i = 0; i < params.size(); i++) {
                Params param = params.get(i);
                if(isSave){
                    Params oldValue = findByID(param.getId());
                    if(!oldValue.getParamValue().equals(param.getParamValue())){
                        log.info(logService.formatDetail("已成功加载配置表数据",logStation,"系统参数","参数名称（"+oldValue.getParamName()+"）原值为【"+oldValue.getParamValue()+"】，修改为【"+param.getParamValue()+"】"));
                    }
                    updateParamsValueById(param.getId(),param.getParamValue());
                }
                //若监控中心网址前缀未配置，默认配置为http://127.0.0.1:9999
                if("monitor_center_url".equals(param.getParamKey()) && StringUtils.isEmpty(param.getParamValue())){
                    param.setParamValue(Global.MONITOR_CENTER_URL_IP+":"+Global.MONITOR_CENTER_URL_PORT);
                }
                redisService.set(Global.redis_params+param.getParamKey(),param.getParamValue());
            }
        } catch (Exception e) {
            log.error(logService.formatDetail("更新系统参数内存异常",logStation,"系统参数",StringUtils.getExceptionInfo(e)));
        }
    }

    /**
     * 更新图纸解析内存
     *
     * @param params
     */
    public void updateDrawingParams(List<Params> params,boolean isSave) {
        String logStation = "XTJK";
        try {
            for (int i = 0; i < params.size(); i++) {
                Params param = params.get(i);
                if(isSave){
                    Params oldValue = findByID(param.getId());
                    if(!oldValue.getParamValue().equals(param.getParamValue())){
                        log.warn(logService.formatDetail("已成功加载配置表数据",logStation,"图纸解析参数","参数名称（"+oldValue.getParamName()+"）原值为【"+oldValue.getParamValue()+"】，修改为【"+param.getParamValue()+"】"));
                    }
                    updateParamsValueById(param.getId(),param.getParamValue());
                }
                redisService.set(Global.redis_params+param.getParamKey(),param.getParamValue());
            }
        } catch (Exception e) {
            log.error(logService.formatDetail("更新图纸解析参数内存异常",logStation,"图纸解析参数",StringUtils.getExceptionInfo(e)));
        }
    }

    /**
     * 更新磁吸参数内存
     */
    public void updateSuckerParams(List<Params> params,boolean isSave) {
        String logStation = "XTJK";
        try {
            for (int i = 0; i < params.size(); i++) {
                Params param = params.get(i);
                if(isSave){
                    Params oldValue = findByID(param.getId());
                    if(!oldValue.getParamValue().equals(param.getParamValue())){
                        log.info(logService.formatDetail("已成功加载配置表数据",logStation,"端拾器配置参数","参数名称（"+oldValue.getParamName()+"）原值为【"+oldValue.getParamValue()+"】，修改为【"+param.getParamValue()+"】"));
                    }
                    updateParamsValueById(param.getId(),param.getParamValue());
                }
                redisService.set(Global.redis_params+param.getParamKey(),param.getParamValue());
            }
        } catch (Exception e) {
            log.error(logService.formatDetail("更新磁吸参数内存异常",logStation,"磁吸参数",StringUtils.getExceptionInfo(e)));
        }
    }

    /**
     * 更新中控集成参数内存
     */
    public void updateCcsParams(List<Params> params,boolean isSave) {
        String logStation = "XTJK";
        try {
            for (int i = 0; i < params.size(); i++) {
                Params param = params.get(i);
                if(isSave){ //判断是否为界面修改后要记录日志的情况
                    Params oldValue = findByID(param.getId());
                    if(!oldValue.getParamValue().equals(param.getParamValue())){
                        log.info(logService.formatDetail("已成功加载配置表数据",logStation,"中控参数","参数名称（"+oldValue.getParamName()+"）原值为【"+oldValue.getParamValue()+"】，修改为【"+param.getParamValue()+"】"));
                    }
                    updateParamsValueById(param.getId(),param.getParamValue());
                }
                redisService.set(Global.redis_params+param.getParamKey(),param.getParamValue());
            }
        } catch (Exception e) {
            log.error(logService.formatDetail("更新中控集成参数内存异常",logStation,"中控参数",StringUtils.getExceptionInfo(e)));
        }
    }

    /**
     * 更新视觉集成参数内存
     */
    public void updateVisionParams(List<Params> params,boolean isSave) {
        String logStation = "XTJK";
        try {
            for (int i = 0; i < params.size(); i++) {
                Params param = params.get(i);
                if(isSave){ //判断是否为界面修改后要记录日志的情况
                    Params oldValue = findByID(param.getId());
                    if(!oldValue.getParamValue().equals(param.getParamValue())){
                        log.info(logService.formatDetail("已成功加载配置表数据",logStation,"视觉参数","参数名称（"+oldValue.getParamName()+"）原值为【"+oldValue.getParamValue()+"】，修改为【"+param.getParamValue()+"】"));
                    }
                    updateParamsValueById(param.getId(),param.getParamValue());
                }
                redisService.set(Global.redis_params+param.getParamKey(),param.getParamValue());
            }
        } catch (Exception e) {
            log.error(logService.formatDetail("更新视觉集成参数内存异常",logStation,"中控参数",StringUtils.getExceptionInfo(e)));
        }
    }
    /**
     * 更新打码集成参数内存
     */
    public void updateCodeParams(List<Params> params,boolean isSave) {
        String logStation = "XTJK";
        try {
            for (int i = 0; i < params.size(); i++) {
                Params param = params.get(i);
                if(isSave){
                    Params oldValue = findByID(param.getId());
                    if(!oldValue.getParamValue().equals(param.getParamValue())){
                        log.info(logService.formatDetail("已成功加载配置表数据",logStation,"打码参数","参数名称（"+oldValue.getParamName()+"）原值为【"+oldValue.getParamValue()+"】，修改为【"+param.getParamValue()+"】"));
                    }
                    updateParamsValueById(param.getId(),param.getParamValue());
                }
                redisService.set(Global.redis_params+param.getParamKey(),param.getParamValue());
            }
        } catch (Exception e) {
            log.error(logService.formatDetail("更新打码集成参数内存异常",logStation,"打码参数",StringUtils.getExceptionInfo(e)));
        }
    }
}
