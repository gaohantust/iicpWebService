package com.tjpd.support.util;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;

import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;

import java.util.HashMap;
import java.util.Map;

public class ReturnPartUtil {


    /**
     * 如果sortNo小于0，则获取第一个sortNo
     * 如果robotStationNo为空，则获取所有的startsorting文件中对应sortNo的下一个工件的sortNo
     * */
    public static Map<String,String> getReturnPartSortNo(String stationNo,String robotStationNo, int sortNo){
        Map<String,String> returnMap = new HashMap<>();
        //从内存中获取‘返回工件信息方式（returnPartType）’

        StationService stationService = BeanUtil.getBean(StationService.class);
        Station stationByNo = stationService.getStationByNo(stationNo);
//        String returnPartType = stationService.getParam("return_part_info_type");//1视觉请求工件;2分拣主动发送工件
        String returnPartType = StringUtils.getStringValue(stationByNo.getReturnPartInfoType());//1视觉请求工件;2分拣主动发送工件
        if(StringUtils.isEmpty(returnPartType)){
            returnMap.put("code","100");
            returnMap.put("msg","获取'返回工件信息方式'失败");
            return returnMap;
        }
        if("2".equals(returnPartType)){//2分拣主动发送工件
            return getReturnPartSortNoForAuto(stationNo,robotStationNo,sortNo);
        }else if("1".equals(returnPartType)){//1视觉请求工件
            return getReturnPartSortNoForGet(stationNo,robotStationNo,sortNo);
        }else{
            returnMap.put("code","101");
            returnMap.put("msg","返回工件信息方式为 【"+returnPartType+"】");
            return returnMap;
        }

    }

    private static Map<String,String> getReturnPartSortNoForAuto(String stationNo,String robotStationNo, int sortNo){
        Map<String,String> returnMap = new HashMap<>();
        returnMap.put("code","0");
        returnMap.put("msg","成功获取sortNo");
        try {
            //查找需要使用的startsorting文件，如果robotStationNo为空，则获取所有的startsorting文件
            Map<String, JSONObject> needStartSortJsonObjectMap = new HashMap<>();
            String fileNameSuffix = "startSorting.json";
            Map<String, JSONObject> startSortJsonObjectMap = SupportFileUtil.getFileListByFileNameSuffix(stationNo,"",
                    fileNameSuffix);
            if(startSortJsonObjectMap != null && startSortJsonObjectMap.size() > 0){
                for(Map.Entry<String,JSONObject> entry : startSortJsonObjectMap.entrySet()){
                    String fileName = entry.getKey();
                    JSONObject fileData = entry.getValue();
                    String startSortingRobotStationNo = SupportFileUtil.getStationByFileName(fileName);
                    //将需要的startsorting文件放到needStartSortJsonObjectMap中
                    if(StringUtils.isEmpty(robotStationNo) || robotStationNo.equals(startSortingRobotStationNo)){
                        needStartSortJsonObjectMap.put(fileName,fileData);
                    }
                }
            }else{
                returnMap.put("code","1");
                returnMap.put("msg","未查询到startsorting文件");
            }
            //查找需要使用的sortNo，如果sortNo小于0，则获取第一个sortNo
            if(needStartSortJsonObjectMap != null && needStartSortJsonObjectMap.size() > 0){
                for(Map.Entry<String, JSONObject> entry : needStartSortJsonObjectMap.entrySet()){
                    String fileName = entry.getKey();
                    JSONObject fileData = entry.getValue();
                    String startSortingRobotStationNo = SupportFileUtil.getStationByFileName(fileName);
                    //获取startsorting文件中的parts数组
                    JSONObject data = fileData.getJSONObject("data");
                    JSONArray partJsonArray = data.getJSONArray("parts");
                    if(!partJsonArray.isEmpty()){
                        int partJsonArrayIndex = 0;//下一个sortno在parts数组中的索引
                        boolean isHaveSortNo = false;//startsorting文件中是否包含传入的sortNo
                        if(sortNo >= 0){
                            for(int i=0;i<partJsonArray.size();i++){
                                JSONObject partJsonObject = partJsonArray.getJSONObject(i);
                                int partSortNo = partJsonObject.getInteger("sort_no");
                                if(sortNo == partSortNo){
                                    isHaveSortNo = true;
                                    partJsonArrayIndex = i+1;
                                    break;
                                }
                            }
                        }else{
                            //如果如果sortNo小于0则返回parts数组中的第一个工件，parts数组中的索引（partJsonArrayIndex）为默认值0
                            isHaveSortNo = true;
                        }
                        if(isHaveSortNo){
                            if(partJsonArrayIndex < partJsonArray.size()){
                                JSONObject returnPartJsonObject = partJsonArray.getJSONObject(partJsonArrayIndex);
                                int returnPartSortNo = returnPartJsonObject.getInteger("sort_no");
                                returnMap.put(startSortingRobotStationNo,returnPartSortNo+"");
                            }else if(partJsonArrayIndex == partJsonArray.size()){
                                //如果索引值等于parts数组的size，则判定全部工件已经发送return
                                returnMap.put("code","4");
                                returnMap.put("msg","工件已全部发送return信息");
                            }
                        }else{
                            if(StringUtils.isNotEmpty(robotStationNo)){
                                returnMap.put("code","3");
                                returnMap.put("msg","未查询到工件列表中上一个sortNo");
                            }
                        }
                    }else{
                        returnMap.put("code","2");
                        returnMap.put("msg","未查询到startsorting文件中的工件列表");
                    }
                }
            }
        } catch (Exception e) {
            returnMap.put("code","5");
            returnMap.put("msg",e.getMessage());
        }
        return returnMap;
    }

    private static Map<String,String> getReturnPartSortNoForGet(String stationNo,String robotStationNo, int sortNo){
        Map<String,String> returnMap = new HashMap<>();
        returnMap.put("code","999");
        returnMap.put("msg","等待视觉get请求");
        return returnMap;
    }
}
