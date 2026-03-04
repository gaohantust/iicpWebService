package com.tjpd.support.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;

import com.tjpd.support.util.SupportFileUtil;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
public class TrussPalletService {
    @Autowired
    private ReceiveDataService receiveDataService;

    public int startPallet(String station, List<String> requestFileNameList, List<String> responseFileNameList) throws Exception {
        String fileNameSuffix = "startSorting.json";
        Map<String, JSONObject> startSortJsonObjectMap = SupportFileUtil.getFileListByFileNameSuffix(station,"",
                fileNameSuffix);
        if(startSortJsonObjectMap != null && startSortJsonObjectMap.size() > 0){
            for(Map.Entry<String,JSONObject> entry : startSortJsonObjectMap.entrySet()){
                String fileName = entry.getKey();
                responseFileNameList.add(fileName);
                JSONObject writeData = entry.getValue();
                String robotStationNo = SupportFileUtil.getStationByFileName(fileName);
                String filePath = receiveDataService.getPathByStation(station,robotStationNo) + File.separator;

                File jsonFile = new File(filePath + fileName );
                if (!jsonFile.exists()){
                    try {
                        FileUtils.writeStringToFile(jsonFile, JSON.toJSONString(writeData, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames), "UTF-8");
                    } catch (IOException e) {
                        e.printStackTrace();
                        return 2;
                    }
                }
            }
        }else{
            return 1;
        }
        return 0;
    }


    public int skipPallet(String station, List<String> requestFileNameList, List<String> responseFileNameList) throws Exception {
        String fileNameSuffix = "finishSorting.json";
        Map<String, JSONObject> finishSortingJsonObjectMap = SupportFileUtil.getFileListByFileNameSuffix(station,"",
                fileNameSuffix);
        if(finishSortingJsonObjectMap != null && finishSortingJsonObjectMap.size() > 0){
            for(Map.Entry<String,JSONObject> entry : finishSortingJsonObjectMap.entrySet()){
                String fileName = entry.getKey();
                responseFileNameList.add(fileName);
                JSONObject writeData = entry.getValue();
                String robotStationNo = SupportFileUtil.getStationByFileName(fileName);
                String filePath = receiveDataService.getPathByStation(station,robotStationNo) + File.separator;

                File jsonFile = new File(filePath + fileName );
                if (!jsonFile.exists()){
                    try {
                        FileUtils.writeStringToFile(jsonFile, JSON.toJSONString(writeData, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames), "UTF-8");
                    } catch (IOException e) {
                        e.printStackTrace();
                        return 2;
                    }
                }
            }
        }else{
            return 1;
        }
        return 0;
    }
}
