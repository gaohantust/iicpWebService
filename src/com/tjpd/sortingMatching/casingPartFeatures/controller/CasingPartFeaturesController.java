package com.tjpd.sortingMatching.casingPartFeatures.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.sortingMatching.casingPartFeatures.domain.CasingPartFeatures;
import com.tjpd.sortingMatching.casingPartFeatures.service.CasingPartFeaturesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/sortingMatching/casingPartFeatures")
public class CasingPartFeaturesController extends BaseController<CasingPartFeatures> {

    @Autowired
    private CasingPartFeaturesService casingPartFeaturesService;


    @Override
    public BaseService<CasingPartFeatures> getService() {
        return casingPartFeaturesService;
    }


    @RequestMapping("/initConfigFeatureData.do")
    @ResponseBody
    public String initConfigFeatureData(@RequestBody String casing_part_id) {
        List<CasingPartFeatures> listByField = casingPartFeaturesService.initConfigFeatureData(casing_part_id);
        String toJSONString = JSON.toJSONString(listByField);

        return toJSONString;
    }

//    @RequestMapping("/saveFeatureData.do")
//    @ResponseBody
//    public boolean saveFeatureData(@RequestBody JSONObject data) {
//
//
//        try {
//            Map<String, Object> map = casingPartFeaturesService.saveFeatureData(data);
//            Integer status = StringUtils.getIntegerValue(map.get("status"));
//            if (200==status){
//                return true;
//            }else {
//                return false;
//            }
//
//        } catch (Exception e) {
//            e.printStackTrace();
//            return false;
//        }
//
//    }
}
