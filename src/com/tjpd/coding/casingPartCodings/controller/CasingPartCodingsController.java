package com.tjpd.coding.casingPartCodings.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.casingPartCodings.domain.CasingPartCodings;
import com.tjpd.coding.casingPartCodings.service.CasingPartCodingsService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.json.JSONUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("casingPartCodings")
public class CasingPartCodingsController extends BaseController<CasingPartCodings> {

    @Autowired
    private CasingPartCodingsService casingPartCodingsService;
    @Override
    public BaseService<CasingPartCodings> getService() {
        return casingPartCodingsService;
    }

    /**
     * 查询打码位置
     * @param casing_part_id
     * @return
     */
    @RequestMapping("/initCasingPartCodingData.do")
    @ResponseBody
    public String initStandardPartCodingData(@RequestBody String casing_part_id) {
        return JSONUtil.getJson(casingPartCodingsService.initStandardPartCodingData(casing_part_id));
    }
    /**
     * 保存打码位置
     * @param
     * @return
     */
    @RequestMapping("/saveCasingPartCodings.do")
    @ResponseBody
    public boolean saveCasingPartCodings(@RequestBody JSONObject data) {
        try {
            casingPartCodingsService.saveCasingPartCodings(data);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
