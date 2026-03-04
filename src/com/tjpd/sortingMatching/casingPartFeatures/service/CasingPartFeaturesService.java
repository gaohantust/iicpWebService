package com.tjpd.sortingMatching.casingPartFeatures.service;


import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.sortingMatching.casingPartFeatures.dao.CasingPartFeaturesDao;
import com.tjpd.sortingMatching.casingPartFeatures.domain.CasingPartFeatures;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class CasingPartFeaturesService extends BaseService<CasingPartFeatures> {

    @Autowired
    private CasingService casingService;


    @Autowired
    private CasingPartFeaturesDao casingPartFeaturesDao;
    @Override
    public BaseDao<CasingPartFeatures> getDao() {
        return casingPartFeaturesDao;
    }

//    public Map<String,Object> saveFeatureData(JSONObject data) throws Exception {
//        JSONObject casingPart = data.getJSONObject("casingPart");
//        JSONArray featurePointsArr = data.getJSONArray("featurePointsArr");
//        Double rx2 = data.getDouble("rx2");
//        Double ry2 = data.getDouble("ry2");
//        Double featureSize = data.getDouble("featureSize");
//        Double zoomVal = data.getDouble("zoomVal");
//        String casing_part_id = casingPart.getString("id");
//        /**
//         * 对已有的保存
//         */
//        List<Map<String,Object>> casingPartFeaturesToSave = new ArrayList<>();
//        for (int i = 0; i < featurePointsArr.size(); i++) {
//            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
//            JSONObject featurePoint = featurePointsArr.getJSONObject(i);
//            Double topTemp = featurePoint.getDouble("topTemp");
//            Double leftTemp = featurePoint.getDouble("leftTemp");
//            double left_top_x_part =  (leftTemp-rx2+featureSize/2)/zoomVal;
//            double left_top_y_part =  (topTemp-ry2+featureSize/2)/zoomVal;
//            map.put("leftTopXPart",new BigDecimal(left_top_x_part).setScale(2, RoundingMode.UP).doubleValue());
//            map.put("leftTopYPart",new BigDecimal(left_top_y_part).setScale(2, RoundingMode.UP).doubleValue());
//            casingPartFeaturesToSave.add(map);
//        }
//
//        //TODO 调用保存的接口 等待接口开发完
//        LinkedHashMap<String, Object> post_map = new LinkedHashMap<>();
//        post_map.put("casingPartId",casing_part_id);
//        post_map.put("features",casingPartFeaturesToSave);
//        String portUrl = stationService.getParam("monitor_center_url")+"/iicp/drawing/saveCasingPartFeatures";
//        return PostUtil.sendPost(portUrl, JSON.toJSONString(post_map));
//    }

    public List<CasingPartFeatures> initConfigFeatureData(String casing_part_id) {

        return casingPartFeaturesDao.initConfigFeatureData(casing_part_id);
    }

    public List<Map<String,Object>> getByCasingModelAndSortNumber(String casingModel,int sortNumber,String order) {
        return casingPartFeaturesDao.getByCasingModelAndSortNumber(casingModel,sortNumber,order);
    }

    public List<CasingPartFeatures> getFeatures(String casingPartId) {
        return casingPartFeaturesDao.getFeatures(casingPartId);
    }
}
