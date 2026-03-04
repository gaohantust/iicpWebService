package com.tjpd.coding.standardPartCodings.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.json.JSONUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/standardPartCodings")
public class StandardPartCodingsController extends BaseController<StandardPartCodings> {
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Override
    public BaseService<StandardPartCodings> getService() {
        return standardPartCodingsService;
    }

    /**
     * 查询打码位置
     * @param standard_part_id
     * @return
     */
    @RequestMapping("/initStandardPartCodingData.do")
    @ResponseBody
    public String initStandardPartCodingData(@RequestBody String standard_part_id) {
        return JSONUtil.getJson(standardPartCodingsService.initStandardPartCodingData(standard_part_id));
    }

}
