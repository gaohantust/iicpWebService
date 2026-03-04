package com.tjpd.sortingMatching.ccs.plc.plcConfig.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.Page;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.damain.PLCConfigDetails;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigDetailsService;
import com.tjpd.sortingMatching.ccs.plc.plcConfig.service.PLCConfigMainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/plcDetails")
public class PLCConfigDetailsController extends BaseController<PLCConfigDetails> {
    @Autowired
    private PLCConfigDetailsService plcConfigDetailsService;
    @Autowired
    private PLCConfigMainService plcConfigMainService;

    @Override
    public BaseService<PLCConfigDetails> getService() {
        return plcConfigDetailsService;
    }

    //根据PLC配置主表id查询
    @RequestMapping("/findByMainId.do")
    @ResponseBody
    public String loadData(@RequestBody String plcId) {
        List<PLCConfigDetails> byConfigId = plcConfigDetailsService.findByConfigId(plcId);
        return JSONUtil.getJson(byConfigId);
    }

    //保存配置子表数据
    @RequestMapping("/saveDetails.do")
    @ResponseBody
    public void saveDetail(@RequestBody List<Map<String, Object>> plcDetails) {

        PLCConfigDetails plcConfigDetails;

        for (Map<String, Object> plcDetail : plcDetails) {
            plcConfigDetails = new PLCConfigDetails();

            //赋值
            plcConfigDetails.setId(StringUtils.getStringValue(plcDetail.get("id")));
            plcConfigDetails.setConfig_main_id(StringUtils.getStringValue(plcDetail.get("config_main_id")));
            plcConfigDetails.setInterface_zh_name(StringUtils.getStringValue(plcDetail.get("interface_zh_name")));
            plcConfigDetails.setInterface_en_name(StringUtils.getStringValue(plcDetail.get("interface_en_name")));
            plcConfigDetails.setAttribute_zh_name(StringUtils.getStringValue(plcDetail.get("attribute_zh_name")));
            plcConfigDetails.setAttribute_en_name(StringUtils.getStringValue(plcDetail.get("attribute_en_name")));
            plcConfigDetails.setDescription(StringUtils.getStringValue(plcDetail.get("description")));
            plcConfigDetails.setOrigin_address(StringUtils.getIntegerValue(plcDetail.get("origin_address")));
            plcConfigDetails.setVersion(StringUtils.getIntegerValue(plcDetail.get("version")));
            plcConfigDetails.setReg_numbers(StringUtils.getIntegerValue(plcDetail.get("reg_numbers")));
            plcConfigDetails.setData_type(StringUtils.getIntegerValue(plcDetail.get("data_type")));
            plcConfigDetails.setBean_name(StringUtils.getStringValue(plcDetail.get("bean_name")));
            //保存实体
            plcConfigDetailsService.save(plcConfigDetails);
        }
        plcConfigMainService.updatePLCConfigInfo();
    }

    //根据PLC配置主表id删除子表数据
    @RequestMapping("/deleteByMainId.do")
    @ResponseBody
    public void deleteByMainId(@RequestBody String plcId) {
         plcConfigDetailsService.deleteByMainId(plcId);
    }
}
