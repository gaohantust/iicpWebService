package com.tjpd.sortingMatching.standardPartFeatures.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;

import com.tjpd.sortingMatching.standardPartFeatures.dao.StandardPartFeaturesDao;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StandardPartFeaturesService extends BaseService<StandardPartFeatures> {
    @Autowired
    private StandardPartFeaturesDao standardPartFeaturesDao;
    @Override
    public BaseDao<StandardPartFeatures> getDao() {
        return standardPartFeaturesDao;
    }

    public boolean deleteByStandardPartIds(List<String> standardPartIdList){
        List<StandardPartFeatures> featuresList = standardPartFeaturesDao.selectByStandardPartIds(standardPartIdList);
        if(featuresList != null && featuresList.size() > 0){
            return standardPartFeaturesDao.deleteByStandardPartIds(standardPartIdList);
        }
        return true;
    }

    public List<StandardPartFeatures> getByStandardPartIds(List<String> standardPartIdList){
        return standardPartFeaturesDao.selectByStandardPartIds(standardPartIdList);
    }

    public List<StandardPartFeatures> initStandardPartFeatureData(@RequestBody String standard_part_id) {
        List<StandardPartFeatures> featuresList = super.findListByField("standard_part_id", standard_part_id);
        return featuresList;
    }

    public Map<String,String> saveStandardPartFeatures(JSONObject data){
        Map<String,String> resultMap = new HashMap<>();
        resultMap.put("code","0");
        resultMap.put("msg","保存成功");
        //获取标准工件信息
        JSONObject standardParts = data.getJSONObject("standardParts");
        //特征点列表
        JSONArray featurePointsArr = data.getJSONArray("featurePointsArr");

        Double rx2 = data.getDouble("rx2");
        Double ry2 = data.getDouble("ry2");
        Double featureSize = data.getDouble("featureSize");
        Double zoomVal = data.getDouble("zoomVal");

        //标准工件id
        String standard_part_id = standardParts.getString("id");

        JSONArray featuresJsonArray = new JSONArray();
        //循环特征点列表
        for (int i = 0; i < featurePointsArr.size(); i++) {
            //获取每个特征点
            JSONObject featurePoint = featurePointsArr.getJSONObject(i);
            Double topTemp = featurePoint.getDouble("topTemp");
            Double leftTemp = featurePoint.getDouble("leftTemp");
            String featureId = featurePoint.getString("featureId");
            double left_top_x_part =  (leftTemp-rx2+featureSize/2)/zoomVal;
            double left_top_y_part =  (topTemp-ry2+featureSize/2)/zoomVal;
            JSONObject featuresJsonObject = new JSONObject();
            featuresJsonObject.put("leftTopXPart",left_top_x_part);
            featuresJsonObject.put("leftTopYPart",left_top_y_part);
            featuresJsonArray.add(featuresJsonObject);
        }
        JSONObject params = new JSONObject();
        params.put("standardPartId",standard_part_id);
        params.put("features",featuresJsonArray);

        String portUrl = getParam("monitor_center_url")+"/iicp/drawing/saveStandardPartFeatures";
        try {
            Map<String,Object> returnMap = PostUtil.sendPost("",portUrl, JSON.toJSONString(params));
            String status = StringUtils.getStringValue(returnMap.get("status"));
            String response = StringUtils.getStringValue(returnMap.get("response"));
            if("200".equals(status)){
                JSONObject responseJson = JSON.parseObject(response);
                String responseCode = responseJson.getString("code");
                String responseMsg = responseJson.getString("message");
                resultMap.put("code",responseCode);
                resultMap.put("msg",responseMsg);
            }else {
                resultMap.put("code","-1");
                resultMap.put("msg","调用监控中心方法失败");
            }
        } catch (Exception e) {
            e.printStackTrace();
            resultMap.put("code","-2");
            resultMap.put("msg","调用监控中心方法异常");
        }
        return resultMap;
    }

    public List<StandardPartFeatures> getFeatures(String standardPartsId) {
        return standardPartFeaturesDao.getFeatures(standardPartsId);
    }

    public List<Map<String,Object>> getByVirtualPalletIdAndSortNumber(String virtualPalletId, int sortNumber,String order) {
        return standardPartFeaturesDao.getByVirtualPalletIdAndSortNumber(virtualPalletId,sortNumber,order);
    }

    public List<Map<String, Object>> getPartFeatures(String part_model) {
        return standardPartFeaturesDao.getPartFeatures(part_model);
    }

}
