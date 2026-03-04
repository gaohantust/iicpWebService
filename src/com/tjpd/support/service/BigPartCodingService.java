package com.tjpd.support.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;

import com.tjpd.support.util.SupportFileUtil;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.*;

@Service
public class BigPartCodingService {
    private final static Logger log = LoggerFactory.getLogger(BigPartCodingService.class);
    private LogService logService = new LogService();

    @Autowired
    private ReceiveDataService receiveDataService;

    public int startAndSkipCoding(String station, List<String> requestFileNameList,List<String> responseFileNameList, String fileNameSuffix,String leftRight) throws Exception {
        Map<String, JSONObject> startSortJsonObjectMap = SupportFileUtil.getFileListByFileNameSuffix(station,"",
                fileNameSuffix);
        String max = "";
        String min = "";
        if(startSortJsonObjectMap != null && startSortJsonObjectMap.size() > 0){
            if("finishSorting.json".equals(fileNameSuffix) && startSortJsonObjectMap.size() > 1){
                Map<String,String> tempMap = sortMapByKey(startSortJsonObjectMap);    //按Key进行排序
                max = tempMap.get("max");
                min = tempMap.get("min");
            }
            for(Map.Entry<String,JSONObject> entry : startSortJsonObjectMap.entrySet()){
                String fileName = entry.getKey();
                //跳过左侧的取最大 跳过右侧的取最小
                if(("1".equals(leftRight) && fileName.indexOf(max)==-1)|| ("2".equals(leftRight) && fileName.indexOf(min)==-1 )){
                    continue;
                }
                responseFileNameList.add(fileName);
                JSONObject writeData = entry.getValue();
                String robotStationNo = SupportFileUtil.getStationByFileName(fileName);
                String filePath = receiveDataService.getPathByStation(station,robotStationNo) + File.separator;
                File jsonFile = new File(filePath + fileName );
                if (!jsonFile.exists()){
                    try {
                        FileUtils.writeStringToFile(jsonFile, JSON.toJSONString(writeData, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames), "UTF-8");
                    } catch (IOException e) {
                        return 2;
                    }
                }
            }
        }else{
            return 1;
        }
        return 0;
    }

    /**
     * 使用 Map按key进行排序
     * @param map
     * @return
     */
    public  Map<String, String> sortMapByKey(Map<String, JSONObject> map) {
        Map<String, String> sortMap = new HashMap<>();
        if (map == null || map.isEmpty()) {
            return null;
        }
        String max = "";
        String min = "";
        int i = 0;
        for(Map.Entry<String,JSONObject> entry : map.entrySet()){
            String fileName = entry.getKey().substring(0,17);
            if(i == 0){
                max = fileName;
                min = fileName;
            }
            if(fileName.compareTo(max)>0){
                max = fileName;
            }else  if(fileName.compareTo(min)<0){
                min = fileName;
            }
            i++;
        }
        sortMap.put("max",max);
        sortMap.put("min",min);
        return sortMap;
    }
}




