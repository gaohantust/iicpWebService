package com.tjpd.drawing.standardParts.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.standardPartCodings.domain.StandardPartCodings;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.drawing.standardParts.dao.StandardPartsDao;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.standardpart.SynchronizeStandardPartService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.*;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.standardPartFeatures.domain.StandardPartFeatures;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerSubService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StandardPartsService extends BaseService<StandardParts> {

    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(StandardPartsService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StandardPartsDao standardPartsDao;
    @Autowired
    private StandardPartFeaturesService standardPartFeaturesService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private StandardPartSuckerService standardPartSuckerService;
    @Autowired
    private StandardPartSuckerSubService standardPartSuckerSubService;
    @Autowired
    private StationService stationService;
    @Autowired
    private SynchronizeStandardPartService synchronizeStandardPartService;

    @Override
    public BaseDao<StandardParts> getDao() {
        return standardPartsDao;
    }

    public Map<String,String> batchDeleteParts(List<String> standardPartIdList){
        Map<String,String> returnMap = new HashMap<>();
        returnMap.put("result","0");
        returnMap.put("msg","删除成功！");
        boolean isDeleteFeatures = standardPartFeaturesService.deleteByStandardPartIds(standardPartIdList);
        if(!isDeleteFeatures){
            returnMap.put("result","1");
            returnMap.put("msg","删除失败！");
            return returnMap;
        }
        boolean isDeleteCodings = standardPartCodingsService.deleteByStandardPartIds(standardPartIdList);
        if(!isDeleteCodings){
            returnMap.put("result","1");
            returnMap.put("msg","删除失败！");
            return returnMap;
        }
        List<StandardPartSucker> suckerList = standardPartSuckerService.getByStandardPartIds(standardPartIdList);
        if(suckerList != null && suckerList.size() > 0){
            List<String> suckerIdList = new ArrayList<>();
            for (StandardPartSucker sps : suckerList) {
                if(sps != null){
                    suckerIdList.add(sps.getId());
                }
            }
            if(suckerIdList != null && suckerIdList.size() > 0){
                boolean isDeleteSuckerSub = standardPartSuckerSubService.deleteBySuckerIds(suckerIdList);
                if(!isDeleteSuckerSub){
                    returnMap.put("result","1");
                    returnMap.put("msg","删除失败！");
                    return returnMap;
                }
            }
            boolean isDeleteSucker = standardPartSuckerService.deleteByStandardPartIds(standardPartIdList);
            if(!isDeleteSucker){
                returnMap.put("result","1");
                returnMap.put("msg","删除失败！");
                return returnMap;
            }

        }
        boolean isDeletePart = standardPartsDao.deleteByIds(standardPartIdList);
        if(!isDeletePart){
            returnMap.put("result","1");
            returnMap.put("msg","删除失败！");
            return returnMap;
        }
        return returnMap;
    }

    public Map<String,Object> getStandardPartsInfo(String standardPartId){
        Map<String,Object> returnMap = new HashMap<>();
        //获取标准工件信息
        List<Map<String,Object>> partInfoList = standardPartsDao.selectStandardPartsInfo(standardPartId);
        if(partInfoList != null && partInfoList.size() > 0){
            returnMap = partInfoList.get(0);
            List<String> standardPartIdList = new ArrayList<>();
            standardPartIdList.add(standardPartId);

            //获取抓取点信息
            List<StandardPartSucker> suckerList = standardPartSuckerService.getByStandardPartIds(standardPartIdList);
            String suckerStr1 = "";//细分拣
            String suckerStr2 = "";//粗分拣
            if(suckerList != null && suckerList.size() > 0){
                for(StandardPartSucker sps : suckerList){
                    Station station = getStationByNo(sps.getStation_no());
                    int station_type = station.getStationType();
                    if(Global.stationType_1101 == station_type || Global.stationType_1102 == station_type || Global.stationType_1201 == station_type ||
                            Global.stationType_1202 == station_type || Global.stationType_1203 == station_type || Global.stationType_1301 == station_type ||
                            Global.stationType_2201 == station_type ){
                        //粗分拣
                        suckerStr2 += "(" + sps.getGrab_x() + "," + sps.getGrab_y()+"),";
                    }else {
                       //细分拣，码盘用
                        suckerStr1 += "(" + sps.getGrab_x() + "," + sps.getGrab_y()+"),";

                    }
                }
                if(suckerStr1.endsWith(",")){
                    suckerStr1 = suckerStr1.substring(0,suckerStr1.length()-1);
                }
                if(suckerStr2.endsWith(",")){
                    suckerStr2 = suckerStr2.substring(0,suckerStr2.length()-1);
                }
            }
            returnMap.put("suckerStr1",suckerStr1);
            returnMap.put("suckerStr2",suckerStr2);

            //获取特征点信息
            List<StandardPartFeatures> featuresList =
                    standardPartFeaturesService.getByStandardPartIds(standardPartIdList);
            String featuresStr = "";
            if(featuresList != null && featuresList.size() > 0){
                for(StandardPartFeatures spf : featuresList){
                    featuresStr += "(" + spf.getLeft_top_x_part() + "," + spf.getLeft_top_y_part()+"),";
                }
                if(featuresStr.endsWith(",")){
                    featuresStr = featuresStr.substring(0,featuresStr.length()-1);
                }
            }
            returnMap.put("featuresStr",featuresStr);

            //获取打码信息
            List<StandardPartCodings> codingsList = standardPartCodingsService.getByStandardPartIds(standardPartIdList);
            String codingsStr = "";
            if(codingsList != null && codingsList.size() > 0){
                for(StandardPartCodings spc : codingsList){
                    codingsStr += "(" + spc.getCode_x_part()+ "," + spc.getCode_y_part()+"),";
                }
                if(featuresStr.endsWith(",")){
                    codingsStr = codingsStr.substring(0,featuresStr.length()-1);
                }
            }
            returnMap.put("codingsStr",codingsStr);

        }
        return returnMap;
    }

    public String updateStandardPartsInfo(Map<String ,Object> standardPartMap){
        List<StandardParts> list = new ArrayList<>();
        StandardParts standardParts = standardPartsDao.findByID(StringUtils.getStringValue(standardPartMap.get("id")));
        standardParts.setSize_type_id(StringUtils.getStringValue(standardPartMap.get("size_type_no")));
        standardParts.setSize_type_no(StringUtils.getIntegerValue(standardPartMap.get("size_type_no")));
        standardParts.setPart_thickness(StringUtils.getDoubleValue(standardPartMap.get("part_thickness")));
        standardParts.setPart_weight(StringUtils.getIntegerValue(standardPartMap.get("part_weight")));
        standardPartsDao.update(standardParts);
        list.add(standardParts);
        synchronizeStandardPartService.synchronizeStandardPart(list,2);
        return "";
    }
    /**
     * @author maohaiyang
     * @date 2023/10/23
     */
    public List<Map<String, Object>> findByPartModel(String part_model) {
        return standardPartsDao.findByPartModel(part_model);
    }

    /**
     * 手动添加标准工件方法
     * 注意：！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！
     * 注意：要确保本地存在D:\website\webapps\casings目录，并且启动了tomcat服务（IDEA中启动不可以！！！！）
     * 注意：！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！！
     * @param date
     * @return
     * @throws Exception
     */
    public String importTuzhi(Map<String ,Object> date) throws Exception{
        //查询id为123456789的附件
        String sql = "select path from pl_file WHERE entity_id = '1234567890' order by entity_createdate desc ";
        List<Map<String, Object>> findListBySql = standardPartsDao.findBySql(sql, null);

        if (findListBySql.size()>0){
            Map<String, Object> map = findListBySql.get(0);
            String path = map.get("path").toString();
            File file = new File(path);
            String[] split = path.split("/");
            String fileName = split[split.length - 1];
            String workingDir = "D:\\website\\webapps\\ROOT\\casings\\";
            if (file.exists()) {
                file.renameTo(new File(workingDir + file.getName()));
                file.delete();
                standardPartsDao.execteSql("delete from pl_file WHERE entity_id = '1234567890' ", null);
            }
            new Thread(()->{
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                //组装导图报文
                JSONObject jsonObject = new JSONObject();
                JSONArray jsonArray = new JSONArray();
                JSONObject object = new JSONObject();
                Map<String, Object> hashMap = new HashMap<>();
                jsonObject.put("partModel", StringUtils.getStringValue(date.get("part_model")));
                hashMap.put("partModel", StringUtils.getStringValue(date.get("part_model")));
                jsonObject.put("partThickness", StringUtils.getDoubleValue(date.get("part_thickness")));
                jsonObject.put("partWeight", StringUtils.getDoubleValue(date.get("part_weight")));
                jsonObject.put("sizeType", StringUtils.getIntegerValue(date.get("size_type_no")));
                jsonObject.put("partUrl", "http://127.0.0.1/casings/"+fileName);
//            Integer codingMode = Integer.parseInt(stationService.getParam("coding_mode"));
//            jsonObject.put("codingMode", codingMode);//打码处理方式 具体取值参考“下发套料图”接口相关属性描述
//            jsonObject.put("processRoute", "");//工艺路线 用于码盘策略
//            jsonObject.put("machineType", "");//机型 用于码盘策略
//            jsonObject.put("graphCodeContent", "");//图形码打码内容
//            jsonObject.put("plainCodeContent", "");//明码打码内容
                jsonObject.put("partVersion", "1.0");//工件版本号
                jsonObject.put("other", new HashMap<Object, Object>());//工件其它扩展字段
                jsonArray.add(jsonObject);
                object.put("parts", jsonArray);
                object.put("requestId",UUIDGenerator.getUUID());//请求报文ID
                String jsonString = JSON.toJSONString(object);
                //监控中心网址前缀
                String monitorCenterUrl = stationService.getParam("monitor_center_url");
                //下发工件图路径
                String postUrl = monitorCenterUrl + "/iicp/drawing/issuePartDrawing";
                Map<String, Object> returnMap = null;
                try {
                    log.info(logService.formatMap("开始调用“下发工件图接口", "TZJX", null,hashMap));
                    returnMap = PostUtil.sendPost("",postUrl, jsonString);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                Object responseObject = returnMap.get("response");
                JSONObject response = JSONObject.parseObject(responseObject.toString());
                Integer code = response.getInteger("code");
                String message = response.getString("message");
                //（3）如果调用结果返回code为0或1时，向LES系统返回response_result为0、response_data为“完成接收处理，等待解析”的响应报文。否则向LES系统返回response_result为code的值、response_data为message的响应报文。
                if (code == 0 || code == 1) {
                    log.info(logService.formatMap("完成调用“下发工件图接口,接口返回处理成功", "TZJX", jsonString+JSON.toJSONString(returnMap),hashMap));
                    log.warn(logService.formatMap("手动导入工件图纸成功，正在解析中", "TZJX","",hashMap));
                } else {
                    hashMap.put("ERROR",message);
                    log.error(logService.formatMap("完成调用“下发工件图接口,接口返回处理错误", "TZJX", jsonString+JSON.toJSONString(returnMap),hashMap));
                    log.error(logService.formatMap("手动导入工件图纸失败", "TZJX","",hashMap));
                }
            }).start();
        }
        return "";
    }

    public String importPartMode(Map<String ,Object> date){
        StandardParts standardParts = standardPartsDao.findByID(StringUtils.getStringValue(date.get("id")));
        standardParts.setPart_thickness(StringUtils.getDoubleValue(date.get("part_thickness")));
        standardParts.setPart_weight(StringUtils.getDoubleValue(date.get("part_weight")));
        String size_type_no = StringUtils.getStringValue(date.get("size_type_no"));
        standardParts.setSize_type_no(StringUtils.getIntegerValue(size_type_no));
        standardParts.setSize_type_id(size_type_no);
        standardPartsDao.update(standardParts);
        return "";
    }

    public static void copyFileUsingFileStreams(File source, File dest) {
        InputStream input = null;
        OutputStream output = null;
        try {
            input = new FileInputStream(source);

            output = new FileOutputStream(dest);
            byte[] buf = new byte[1024];
            int bytesRead;
            while ((bytesRead = input.read(buf)) > 0) {
                output.write(buf, 0, bytesRead);
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                input.close();
                output.close();
            } catch (IOException e) {

                e.printStackTrace();
            }
        }
    }
}
