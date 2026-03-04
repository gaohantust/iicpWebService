package com.tjpd.sortingMatching.standardpartattributes.controller;

import com.alibaba.fastjson.JSONObject;
import com.mysql.cj.xdevapi.JsonArray;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.standardpartattributes.domain.StandardPartAttributes;
import com.tjpd.sortingMatching.standardpartattributes.service.StandardPartAttributesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * @author hanyubao
 */
@Controller
@RequestMapping("/standardPartAttributes")
public class StandardPartAttributesController extends BaseController<StandardPartAttributes> {
    @Autowired
    private StandardPartAttributesService standardPartAttributesService;

    @Override
    public BaseService<StandardPartAttributes> getService() {
        return standardPartAttributesService;
    }

    @RequestMapping(value = "/saveStandardPart.do")
    @ResponseBody
    public void saveStandardPart(@RequestBody JSONObject jsonObject){
        /**
         * 将已配置标准工件端拾器标记保存到“标准工件属性表（STANDARD_PART_ATTRIBUTES）”。
         * 如果“标准工件属性表”中有此工件型号，则根据ID更新“是否手动配置过端拾器”为“1是”，
         * 否则插入工件型号为当前工件型号、“是否手动配置过端拾器”为“1是”的记录。
         */
        String standard_part_id = jsonObject.getString("standard_part_id");
        StandardPartAttributes standardPartAttributes = standardPartAttributesService.findByID(standard_part_id);
        if(standardPartAttributes != null){
            standardPartAttributes.setConfigured_sucker(1);
        }else{
            standardPartAttributes = new StandardPartAttributes();
            standardPartAttributes.setId(standard_part_id);
            standardPartAttributes.setConfigured_sucker(1);
        }
        save(standardPartAttributes);
    }


}
