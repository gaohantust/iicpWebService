package com.tjpd.coding.casingPartCodings.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.casingPartCodings.dao.CasingPartCodingsDao;
import com.tjpd.coding.casingPartCodings.domain.CasingPartCodings;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;

import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class CasingPartCodingsService extends BaseService<CasingPartCodings> {

    @Autowired
    private CasingPartCodingsDao casingPartCodingsDao;

    @Override
    public BaseDao<CasingPartCodings> getDao() {
        return casingPartCodingsDao;
    }

    public List<CasingPartCodings> initStandardPartCodingData(String casing_part_id){
        return super.findListByField("casing_part_id", casing_part_id);
    }
    public void saveCasingPartCodings(JSONObject data){
        //获取套料图工件信息
        JSONObject casingParts = data.getJSONObject("casingParts");
        //打码位置列表
        JSONArray codingPointsArr = data.getJSONArray("codingPointsArr");
        //
        Double rx2 = data.getDouble("rx2");
        Double ry2 = data.getDouble("ry2");
        //
        Double featureSize = data.getDouble("featureSize");
        Double zoomVal = data.getDouble("zoomVal");
        //标准工件id
        String casing_part_id = casingParts.getString("id");
        //根据套料图工件id获取标准工件的特征点集合
        List<CasingPartCodings> casingPartFeatures = findListByField("standard_part_id",casing_part_id);
        List<StandardPartFeatures> casingPartFeaturesToSave = new ArrayList<>();
        //循环特征点列表
        for (int i = 0; i < codingPointsArr.size(); i++) {
            //获取每个特征点
            JSONObject featurePoint = codingPointsArr.getJSONObject(i);
            Double topTemp = featurePoint.getDouble("topTemp");
            Double leftTemp = featurePoint.getDouble("leftTemp");
            String featureId = featurePoint.getString("featureId");
            double left_top_x_part =  (leftTemp-rx2+featureSize/2)/zoomVal;
            double left_top_y_part =  (topTemp-ry2+featureSize/2)/zoomVal;
            StandardPartFeatures standardPartFeatures = new StandardPartFeatures();
            for (CasingPartCodings standardPartFeaturesToSave:casingPartFeatures) {
                String standardPartFeatureId = standardPartFeaturesToSave.getId();
                if (!StringUtils.isEmpty(featureId) && featureId.equals(standardPartFeatureId)) {
                    BeanUtils.copyProperties(standardPartFeaturesToSave,standardPartFeatures);
                }
            }
            if (StringUtils.isEmpty(standardPartFeatures.getId())){
                standardPartFeatures.setId(UUIDGenerator.getUUID());
            }
            standardPartFeatures.setStandard_part_id(casing_part_id);
            standardPartFeatures.setLeft_top_x_part(new BigDecimal(left_top_x_part).setScale(2, RoundingMode.UP).doubleValue());
            standardPartFeatures.setLeft_top_y_part(new BigDecimal(left_top_y_part).setScale(2, RoundingMode.UP).doubleValue());
            casingPartFeaturesToSave.add(standardPartFeatures);
//            this.save(casingPartFeature);
        }
        //TODO 调用保存的接口 等待接口开发完
        String portUrl = getParam("monitor_center_url")+"/iicp/cloud/stations";
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, JSON.toJSONString(casingPartFeaturesToSave));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public List<Map<String,Object>> getByCasingModelAndSortNumber(String task_no,String casingModel,int sortNumber) {
        return casingPartCodingsDao.getByCasingModelAndSortNumber(task_no,casingModel,sortNumber);
    }

    public List<Map<String, Object>> getPartCodingList(String casingModel,String task_no) {
        return casingPartCodingsDao.getPartCodingList(casingModel,task_no);
    }
}
