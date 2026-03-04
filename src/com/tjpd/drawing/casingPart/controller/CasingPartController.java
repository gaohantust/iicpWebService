package com.tjpd.drawing.casingPart.controller;

import com.alibaba.fastjson.JSON;
import com.tjpd.coding.casingPartCodings.domain.CasingPartCodings;
import com.tjpd.coding.casingPartCodings.service.CasingPartCodingsService;
import com.tjpd.drawing.casingPart.domain.CasingPart;

import com.tjpd.drawing.casingPart.service.CasingPartService;

import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.page.QueryCondition;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.sortingMatching.casingPartFeatures.domain.CasingPartFeatures;
import com.tjpd.sortingMatching.casingPartFeatures.service.CasingPartFeaturesService;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSucker;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.List;

@Controller
@RequestMapping("/drawing/casingPart")
public class CasingPartController extends BaseController<CasingPart> {

    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private CasingPartCodingsService casingPartCodingsService;
    @Autowired
    private CasingPartFeaturesService casingPartFeaturesService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;

    @Override
    public BaseService<CasingPart> getService() {
        return casingPartService;
    }

    /**
     * 页面条件查询
     * @param queryCondition
     * @return
     */
    @RequestMapping("/pageQuery.do")
    @ResponseBody
    public String pageQuery(@RequestBody QueryCondition queryCondition) {
        // queryCondition.setPageSize(-1); // 不分页
        return casingPartService.findPage(queryCondition);
    }



    @RequestMapping("/initCasingPartDetail.do")
    @ResponseBody
    public String initCasingPartDetail(@RequestBody String casing_part_id) {
        HashMap<String, Object> hashMap = new HashMap<>();
        //获取套料图工件抓取点 特征点 打码位置 等信息
        List<CasingPartSucker> casingPartSuckers = casingPartSuckerService.findListByField("casing_part_id", casing_part_id);
        List<CasingPartFeatures> casingPartFeatures = casingPartFeaturesService.findListByField("casing_part_id", casing_part_id);
        List<CasingPartCodings> casingPartCodings = casingPartCodingsService.findListByField("casing_part_id", casing_part_id);
        StringBuilder suckerGrabPoint = new StringBuilder();
        StringBuilder featurePoint = new StringBuilder();
        StringBuilder codingPoint = new StringBuilder();

        if (casingPartSuckers!=null){
            casingPartSuckers.forEach(casingPartSucker -> {
                double grab_x_steel = casingPartSucker.getGrab_x_steel();
                double grab_y_steel = casingPartSucker.getGrab_y_steel();
                suckerGrabPoint.append("(").append(grab_x_steel).append(",").append(grab_y_steel).append("),");
            });
        }
        if (casingPartFeatures!=null){
            casingPartFeatures.forEach(casingPartFeature -> {
                double left_top_x_steel = casingPartFeature.getLeft_top_x_steel();
                double left_top_y_steel = casingPartFeature.getLeft_top_y_steel();
                featurePoint.append("(").append(left_top_x_steel).append(",").append(left_top_y_steel).append("),");
            });
        }
        if (casingPartCodings!=null){
            casingPartCodings.forEach(casingPartCoding->{
                double code_x_steel = casingPartCoding.getCode_x_steel();
                double code_y_steel = casingPartCoding.getCode_y_steel();
                codingPoint.append("(").append(code_x_steel).append(",").append(code_y_steel).append("),");
            } );

        }

        String suckerGrabPointStr = suckerGrabPoint.toString();
        String featurePointStr = featurePoint.toString();
        String codingPointStr = codingPoint.toString();
        if (suckerGrabPointStr.endsWith(",")) {
            suckerGrabPointStr = suckerGrabPointStr.substring(0,suckerGrabPointStr.length()-1);
        }
        hashMap.put("suckerGrabPoint", suckerGrabPointStr);
        if (suckerGrabPointStr.endsWith(",")) {
            featurePointStr = featurePointStr.substring(0,featurePointStr.length()-1);
        }
        hashMap.put("featurePoint",featurePointStr );
        if (codingPointStr.endsWith(",")) {
            codingPointStr = codingPointStr.substring(0,codingPointStr.length()-1);
        }
        hashMap.put("codingPoint",codingPointStr );

        return JSONUtil.getJson(hashMap);
    }

}
