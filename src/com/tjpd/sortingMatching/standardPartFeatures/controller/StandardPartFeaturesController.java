package com.tjpd.sortingMatching.standardPartFeatures.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;


@Controller
@RequestMapping("/standardPartFeatures")
public class StandardPartFeaturesController extends BaseController<StandardPartFeatures> {

    @Autowired
    private StandardPartFeaturesService standardPartFeaturesService;

    @Override
    public BaseService<StandardPartFeatures> getService() {
        return standardPartFeaturesService;
    }

    /**
     * 查询特征点
     * @param standard_part_id
     * @return
     */
    @RequestMapping("/initStandardPartFeatureData.do")
    @ResponseBody
    public String initStandardPartFeatureData(@RequestBody String standard_part_id) {
        return JSONUtil.getJson(standardPartFeaturesService.initStandardPartFeatureData(standard_part_id));
    }

    /**
     * 保存特征点
     * @param
     * @return
     */
    @RequestMapping("/saveStandardPartFeatures.do")
    @ResponseBody
    public String saveStandardPartFeatures(@RequestBody JSONObject data) {
        return JSONUtil.getJson(standardPartFeaturesService.saveStandardPartFeatures(data));
    }

}
