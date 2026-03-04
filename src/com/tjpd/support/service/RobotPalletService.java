package com.tjpd.support.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;

import com.tjpd.setting.param.system.service.ParamsService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.support.util.SupportFileUtil;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class RobotPalletService {

    @Autowired
    private ParamsService paramsService;
    @Autowired
    private ReceiveDataService receiveDataService;


    private List<String> createDirForGQG(String stationNo,Boolean isCoding){
        if(isCoding){
            return createDirForCode(stationNo);
        }else{
            return createDirForPallet(stationNo);
        }
    }
    private List<String> createDirForCode(String stationNo){
        List<String> targetPahtList = new ArrayList<>();
        Station station = paramsService.getStationByNo(stationNo);
        if(station != null){
            //vision_templates_share_folders(\\visionHost\zlzkgqg\vision\A31A01,\\visionHost\zlzkgqg\vision\A31A02)
            String codeContentShareFolder = station.getCodeContentShareFolder();
            if(StringUtils.isNotEmpty(codeContentShareFolder)){
                //用“，”分割获取array
                String[]  codeContentShareFolderArray = codeContentShareFolder.split(",");
                if(codeContentShareFolderArray.length > 0){
                    for(int i=0;i<codeContentShareFolderArray.length;i++){
                        //vision_templates_share_foldersStr(\\visionHost\zlzkgqg\vision\A31A01)
                        String targetPath = codeContentShareFolderArray[i];
                        targetPahtList.add(targetPath);
                    }
                }
            }
        }
        if(targetPahtList != null && targetPahtList.size() > 0){
            //如果目录不存在则创建目录
            for(String menu : targetPahtList){
                File menuFile = new File(menu);
                if(!menuFile.exists()){
                    menuFile.mkdirs();
                }
            }
        }
        return targetPahtList;
    }
    private List<String> createDirForPallet(String stationNo){
        List<String> targetPahtList = new ArrayList<>();
        Station station = paramsService.getStationByNo(stationNo);
        if(station != null){
            //vision_templates_share_folders(2=\\visionHost\zlzkgqg\vision\A31A01,2=\\visionHost\zlzkgqg\vision\A31A02)
            String vision_templates_share_folders = station.getVisionTemplatesShareFolders();
            if(StringUtils.isNotEmpty(vision_templates_share_folders)){
                //用“，”分割获取array
                String[]  vision_templates_share_foldersArray = vision_templates_share_folders.split(",");
                if(vision_templates_share_foldersArray.length > 0){
                    for(int i=0;i<vision_templates_share_foldersArray.length;i++){
                        //vision_templates_share_foldersStr(2=\\visionHost\zlzkgqg\vision\A31A01)
                        String vision_templates_share_foldersStr = vision_templates_share_foldersArray[i];
                        //用“=”分割获取路径
                        String[] vision_templates_share_foldersStrArray = vision_templates_share_foldersStr.split(
                                "=");
                        if(vision_templates_share_foldersStrArray.length > 1){
                            //targetPath(\\visionHost\zlzkgqg\vision\A31A01)
                            String targetPath = vision_templates_share_foldersStrArray[1];
                            //将路径添加到targetPahtList中
                            targetPahtList.add(targetPath);
                        }
                    }
                }
            }
        }
        if(targetPahtList != null && targetPahtList.size() > 0){
            //如果目录不存在则创建目录
            for(String menu : targetPahtList){
                File menuFile = new File(menu);
                if(!menuFile.exists()){
                    menuFile.mkdirs();
                }
            }
        }
        return targetPahtList;
    }

    public int startCodingPallet(String station,List<String> requestFileNameList,List<String> responseFileNameList,Boolean isCoding){
        List<String> targetPahtList = createDirForGQG("A11000",isCoding);
        if(targetPahtList.size()==0){
            return 1;
        }

        String sourcePath =  paramsService.getParam("test_data_folder") + File.separator +  station + File.separator;

        //打码先发模板文件
        List<String> responseFileNameListAll = new ArrayList<>();
        responseFileNameListAll.addAll(SupportFileUtil.getFileNameByStation(station,"bmp"));
        responseFileNameListAll.addAll(SupportFileUtil.getFileNameByStation(station,"png"));
        responseFileNameListAll.addAll(SupportFileUtil.getFileNameByStation(station,"json"));
        //再发打码内容文件到文件名的目录中
        List<String> responseFileNameListMb = new ArrayList<>();

        for(String fileName:responseFileNameListAll){
            if(isCoding){
                if(fileName.indexOf("_return") == -1){
                    responseFileNameListMb.add(fileName);
                }
            }else{
                if(fileName.indexOf("_return") == -1 && fileName.indexOf("code_") == -1){
                    responseFileNameListMb.add(fileName);
                }
            }


//            if( fileName.indexOf("_return") == -1 && fileName.indexOf("code_") == -1){
//                responseFileNameListMb.add(fileName);
//            }else if(isCoding && fileName.indexOf("code_") != -1){
//                String fileSourcePath = sourcePath + fileName;
//                File fileSourceFile = new File(fileSourcePath);
//
//                String fileNameTemp = fileName.replaceAll("code_","");
//                String robotStationNo = SupportFileUtil.getStationByFileName(fileNameTemp);
//                String filePath = SupportFileUtil.remoteShareFilesPath ;
//                if(StringUtils.isNotEmpty(robotStationNo)){
//                    filePath += robotStationNo +  File.separator;
//                }
//                File fileTargetFile = new File(filePath + fileName );
//                FileUtil.customBufferBufferedStreamCopy(fileSourceFile,fileTargetFile);
//                responseFileNameList.add(fileName);
//            }
        }
        copyFile(responseFileNameListMb,sourcePath,targetPahtList);
        responseFileNameList.addAll(responseFileNameListMb);
        if(responseFileNameList.size()==0){
            return 1;
        }
        return 0;
    }

    private void copyFile(List<String> sourceFileNameList,String sourcePath,List<String> targetPathList){
        if(sourceFileNameList != null && sourceFileNameList.size() > 0 && targetPathList != null && targetPathList.size() > 0 && StringUtils.isNotEmpty(sourcePath)){
            for(String soureFileName : sourceFileNameList){
                String bmpSourcePath = sourcePath + soureFileName;
                File bmpSourceFile = new File(bmpSourcePath);
                for(String targetPath : targetPathList){
                    String bmpTargetPath = targetPath + File.separator + soureFileName;
                    File bmpTargetFile = new File(bmpTargetPath);
                    FileUtil.customBufferBufferedStreamCopy(bmpSourceFile,bmpTargetFile);
                }
            }
        }
    }

    public int getPallet(String robot_station,String partModel,String station,List<String> requestFileNameList,List<String> responseFileNameList) throws Exception {
        String fileNameSuffix = "returnPallet.json";
        Map<String, JSONObject> returnPalletJsonObjectMap = SupportFileUtil.getFileListByFileNameSuffix(station,"",
                fileNameSuffix);
        if(returnPalletJsonObjectMap != null && returnPalletJsonObjectMap.size() > 0){
            boolean isHavePallet = false;
            for(Map.Entry<String,JSONObject> entry : returnPalletJsonObjectMap.entrySet()){
                String fileName = entry.getKey();
                JSONObject writeData = entry.getValue();
                JSONObject writeDataPart = writeData.getJSONObject("data");
                String writeDataPartModel = writeDataPart.getString("part_model");
                String robotStationNo = SupportFileUtil.getStationByFileName(fileName);
                if(partModel.equals(writeDataPartModel) && robotStationNo.equals(robot_station)){
                    responseFileNameList.add(fileName);
                   //
                    String filePath = receiveDataService.getPathByStation(station,robot_station) + File.separator;
                 /*   if(StringUtils.isNotEmpty(robotStationNo)){
                        filePath += robotStationNo +  File.separator;
                    }*/
                    File jsonFile = new File(filePath + fileName );
                    if (!jsonFile.exists()){
                        try {
                            FileUtils.writeStringToFile(jsonFile, JSON.toJSONString(writeData, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames), "UTF-8");
                        } catch (IOException e) {
                            e.printStackTrace();
                            return 2;
                        }
                    }
                    isHavePallet = true;
                    break;
                }
            }
            if(!isHavePallet){
                return 3;
            }
        }else{
            return 1;
        }
        return 0;
    }
}
