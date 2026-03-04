package com.tjpd.sortingMatching.ccs.plc.plcConfig.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.platform.util.json.request.RequestJsonNode;
import com.tjpd.sortingMatching.ccs.plc.kepserverConnector.UtgardToKepserver;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigMain;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/plc")
public class PLCConfigMainController extends BaseController<PLCConfigMain> {
    private static Logger log= LoggerFactory.getLogger(PLCConfigMainController.class);
    @Autowired
    private PLCConfigMainService plcConfigMainService;

    @Override
    public BaseService<PLCConfigMain> getService() {
        return plcConfigMainService;
    }

    //分页查询
    @RequestMapping("/loadData.do")
    @ResponseBody
    public String loadData(@RequestBody QueryCondition condition) {
        Page<Map<String, Object>> page = plcConfigMainService.loadPage(condition);
        return page.toJson();
    }
    //保存
    @RequestMapping("/findById.do")
    @ResponseBody
    public String savePlc(@RequestBody String plcConfigMainId) {
        PLCConfigMain plcConfigMain = plcConfigMainService.findByID(plcConfigMainId);
        JSONObject jsonObject = JSON.parseObject(JSON.toJSONString(plcConfigMain));
        return JSONUtil.getJson(jsonObject);
    }

    //状态修改
    @RequestMapping("/changeValidate.do")
    @ResponseBody
    public String changeValidate(@RequestJsonNode("id") String id, @RequestJsonNode("state") int state) {
        plcConfigMainService.updateState(id, state);
        PLCConfigMain plcConfigMain = plcConfigMainService.findByID(id);
        //1:S7,2:Keepserver,3:ModbusTCP,4:Ads
        Integer plcType = plcConfigMain.getPlc_type();
        plcConfigMainService.updatePLCConfigInfo();
        if (plcType == 2){
            if (state == 1){
                UtgardToKepserver.reInitServer();
            }else{
                UtgardToKepserver.stopServer();
            }
        }
        return "";
    }

    @RequestMapping("/save.do")
    @ResponseBody
    public String save(@RequestBody PLCConfigMain entity) {
        plcConfigMainService.save(entity);
        plcConfigMainService.updatePLCConfigInfo();
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("id", entity.getId());
        return JSONUtil.getJson(map);
    }

}
