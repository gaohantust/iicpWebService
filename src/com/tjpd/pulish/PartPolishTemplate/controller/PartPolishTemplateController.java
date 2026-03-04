package com.tjpd.pulish.PartPolishTemplate.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.pulish.PartPolishTemplate.service.PartPolishTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;


@Controller
@RequestMapping("/polish/partPolishTemplate")
public class PartPolishTemplateController {

    @Autowired
    private PartPolishTemplateService partPolishTemplateService;

    /**
     * 开始打磨工件
     * @return
     */
    @RequestMapping(value = "/startPolish.do")
    @ResponseBody
    public String startPolish(@RequestBody JSONObject jsonObject) {
        String stationNo1 = StringUtils.getStringValue(jsonObject.get("stationNo1"));
        String polisherNo1 = StringUtils.getStringValue(jsonObject.get("polisher_no1"));
        String polisherNo2 = StringUtils.getStringValue(jsonObject.get("polisher_no2"));
        String visionDir = StringUtils.getStringValue(jsonObject.get("vision_dir"));
        Double partThickness = StringUtils.getDoubleValue(jsonObject.get("part_thickness"));
        Double polisherLength = StringUtils.getDoubleValue(jsonObject.get("polisher_length"));
        Double polisherWidth = StringUtils.getDoubleValue(jsonObject.get("polisher_width"));
        return JSONUtil.getJson(partPolishTemplateService.startPolish(stationNo1,polisherNo1,polisherNo2,visionDir,partThickness,polisherLength,polisherWidth));
    }

    /**
     * 删除工件模板
     * @param jsonObject
     * @param type single 单个操作  batch 批量操作
     * @return
     */
    @RequestMapping(value = "/deletePartTemplate/{type}.do")
    @ResponseBody
    public String deletePartTemplate(@RequestBody JSONObject jsonObject,@PathVariable("type") String type){
        String stationNo1 = StringUtils.getStringValue(jsonObject.get("stationNo1"));
        String partModelStr = StringUtils.getStringValue(jsonObject.get("partModels"));
        String polisherNo = StringUtils.getStringValue(jsonObject.get("polisherNo"));
        return  partPolishTemplateService.deletePartTemplate(partModelStr,stationNo1,polisherNo,type);
    }

    @RequestMapping(value = "/pushPartTemplate/{type}.do")
    @ResponseBody
    public String pushPartTemplate(@RequestBody JSONObject jsonObject,@PathVariable("type") String type){
        String partModelStr = jsonObject.getString("partModels");
        String stationNo1 = jsonObject.getString("stationNo1");
        String[] partModels = partModelStr.split(",");
        return partPolishTemplateService.pushPartTemplate("1",null,partModels,stationNo1,type);
    }
}
