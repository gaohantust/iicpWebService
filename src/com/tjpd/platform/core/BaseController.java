package com.tjpd.platform.core;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.json.JSONUtil;

/**
 * @author LZ.T
 * @version V1.0
 * @ClassName: BaseController
 * @Description: TODO Controller 基类，实现抽象方法可以继承CRUD操作
 * @date 2017年8月15日 上午10:23:48
 */
public abstract class BaseController<T extends BusinessEntity> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(BaseController.class);//新增
    private final LogService logService = new LogService();

    public abstract BaseService<T> getService();

    /**
     * @param @param  entity
     * @param @return
     * @return String
     * @throws
     * @Title: save
     * @Description: TODO 通过URL映射保存操作，调用服务层保存方法
     * @author LZ.T
     */
    @RequestMapping("/save.do")
    @ResponseBody
    public String save(@RequestBody T entity) {
        getService().save(entity);
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("id", entity.getId());
        return JSONUtil.getJson(map);
    }

    /**
     * @param @param  id
     * @param @return
     * @return String
     * @throws
     * @Title: save
     * @Description: TODO 根据ID获取当前实体
     * @author LZ.T
     */
    @RequestMapping("/get.do")
    @ResponseBody
    public String get(@RequestBody String id) {
        return getService().findByIDToJson(id);
    }

    /**
     * @param @param  condition
     * @param @return
     * @return String
     * @throws
     * @Title: findPage 分页查询，通过前台指令(查询指令)自动包装成QueryCondition对象
     * @Description: TODO
     * @author LZ.T
     */
    @RequestMapping("/query.do")
    @ResponseBody
    public String findPage(@RequestBody QueryCondition condition) {
        return getService().findPage(condition);
    }

    @RequestMapping("/query2.do")
    @ResponseBody
    public String findPage2(@RequestBody QueryCondition condition) {
        return getService().findPage(condition);
    }

    /**
     * @param @param  id
     * @param @return
     * @return String
     * @throws
     * @Title: delete
     * @Description: TODO 根据ID删除
     * @author LZ.T
     */
    @RequestMapping("/delete.do")
    @ResponseBody
    public String delete(@RequestBody String id) {
        getService().delete(id);
        return "";
    }

    /**
     * 判断是否是模拟异常信号
     *
     * @param data
     * @return
     */
    public boolean isSimulatedException(JSONObject data) {
        int action = data.getIntValue("action");
        return action != 0;
    }


    /**
     * @param log_station
     * @param e
     * @param requestLogString
     * @param responseBody
     */
    public void logException(String log_station, Exception e, String logMsg,Integer response_result, Map<String, Object> log_map, String requestLogString, IicpResponseBody responseBody) {
        String message = e.getMessage();
        log_map.put("ERROR",message);
        if(StringUtils.isEmpty(message)){
            log_map.put("ERROR",StringUtils.getExceptionInfo(e));
        }
        if (responseBody != null) {
            responseBody.setResponse_data(logMsg);
            if(response_result != null){
                responseBody.setResponse_result(response_result);
            }else{
                responseBody.setResponse_result(1);// 0成功  1 失败
            }
        }
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("ERROR",StringUtils.getExceptionInfo(e));
        log.error(logService.formatMap(logMsg, log_station, requestLogString + JSON.toJSONString(responseBody), log_map));
        log.debug(logService.formatMap(logMsg, log_station, JSON.toJSONString(linkedHashMap), log_map));
    }
}
