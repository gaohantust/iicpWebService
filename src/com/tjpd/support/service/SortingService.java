package com.tjpd.support.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.SysConfig;

import com.tjpd.setting.station.service.StationService;
import com.tjpd.support.util.SupportFileUtil;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
public class SortingService {

    private final static Logger log = LoggerFactory.getLogger(SortingService.class);
    @Autowired
    private ReceiveDataService receiveDataService;
    @Autowired
    private StationService stationService;

    public int startSorting(String station, List<String> requestFileNameList, List<String> responseFileNameList) throws Exception {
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


    public int forceFinishSorting(String station, List<String> requestFileNameList, List<String> responseFileNameList) throws Exception {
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

    public int getPart(String station,String sortNo, List<String> requestFileNameList, List<String> responseFileNameList) throws Exception {
        String fileNameSuffix = "returnPart.json";
        Map<String, JSONObject> returnPalletJsonObjectMap = SupportFileUtil.getFileListByFileNameSuffix(station,"",
                fileNameSuffix);
        if(returnPalletJsonObjectMap != null && returnPalletJsonObjectMap.size() > 0){
            boolean isHaveFile = false;
            for(Map.Entry<String,JSONObject> entry : returnPalletJsonObjectMap.entrySet()){
                String fileName = entry.getKey();
                JSONObject writeData = entry.getValue();
                JSONObject partJson = writeData.getJSONObject("data");
                JSONObject writeDataPart = partJson.getJSONObject("part_info");
                String writeDataPartSortNo = writeDataPart.getString("sort_no");
                if(sortNo.equals(writeDataPartSortNo)){
                    String robotStationNo = SupportFileUtil.getStationByFileName(fileName);
                    String fileName2 = fileName.substring(0,fileName.indexOf("."))+".bmp";
                    String fileName3 = fileName.substring(0,fileName.indexOf("."))+".png";
                    String filePath = receiveDataService.getPathByStation(station,robotStationNo) + File.separator;

                    if(SupportFileUtil.getFileListByPath2(station,fileName2)){
                        responseFileNameList.add(fileName2);
                        File bmpSourceFile =
                                new File(stationService.getParam("test_data_folder") + File.separator +  station + File.separator+fileName2);
                        File bmpTargetFile = new File(filePath + fileName2);
                        FileUtil.customBufferBufferedStreamCopy(bmpSourceFile, bmpTargetFile);
                    }else if(SupportFileUtil.getFileListByPath2(station,fileName3)){
                        responseFileNameList.add(fileName3);
                        File bmpSourceFile = new File(stationService.getParam("test_data_folder") + File.separator +  station + File.separator+fileName3);
                        File bmpTargetFile = new File(filePath + fileName3);
                        FileUtil.customBufferBufferedStreamCopy(bmpSourceFile, bmpTargetFile);
                    }
                    responseFileNameList.add(fileName);
                    File jsonFile = new File(filePath + fileName );
                    if (!jsonFile.exists()){
                        try {
                            FileUtils.writeStringToFile(jsonFile, JSON.toJSONString(writeData, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames), "UTF-8");
                        } catch (IOException e) {
                            e.printStackTrace();
                            return 2;
                        }
                    }
                    isHaveFile = true;
                    break;
                }
            }
            if(!isHaveFile){
                return 3;
            }
        }else{
            return 1;
        }
        return 0;
    }
}
