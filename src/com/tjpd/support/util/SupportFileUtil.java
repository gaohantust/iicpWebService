package com.tjpd.support.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.system.BeanUtil;

import com.tjpd.setting.param.system.service.ParamsService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SupportFileUtil {
    private final static Logger log = LoggerFactory.getLogger(SupportFileUtil.class);

    /**
     * 根据停靠位和文件名查找文件
     *  @param station 停靠位
     *  @param fileName 文件名
     *  @return JSONObject 返回读取到的文件内容
     *  @auther zhangyong
     * */
    public static JSONObject getFileByFileName(String station,String fileName){
        JSONObject jsonObject = null;
        ParamsService paramsService = BeanUtil.getBean(ParamsService.class);
        String filePath =  paramsService.getParam("test_data_folder") + File.separator;
        if(StringUtils.isNotEmpty(station)){
            filePath +=  station + File.separator;
        }
        if(StringUtils.isNotEmpty(fileName)){
            filePath += fileName;
        }
        File file = new File(filePath);
        try {
            if(!file.isDirectory()){
                String jsonString = FileUtils.readFileToString(file);
                jsonObject = JSON.parseObject(jsonString);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }finally {
            return jsonObject;
        }
    }

    /**
     * 根据停靠位查找停靠位下的所有文件
     *  @param station 停靠位
     *  @return Map<String,JSONObject> key为文件名，value为读取到的文件内容
     *  @auther zhangyong
     * */
    public static Map<String,JSONObject> getFileListByPath(String station) throws Exception {
        Map<String,JSONObject> returnMap = new HashMap<>();
        ParamsService paramsService = BeanUtil.getBean(ParamsService.class);
        String filePath =  paramsService.getParam("test_data_folder") + File.separator;
        if(StringUtils.isNotEmpty(station)){
            filePath +=  station + File.separator;
            File file = new File(filePath);
            if(file.isDirectory()){
                File[] files = file.listFiles();
                for(File f : files){
                    if(!f.isDirectory()){

                        try {
                            String fileName = f.getName();
                            if(!"json".equals(fileName.substring(fileName.lastIndexOf(".")+1))){
                                continue;
                            }
                            String jsonString = FileUtils.readFileToString(f);
                            JSONObject jsonObject = JSON.parseObject(jsonString);
                            returnMap.put(fileName,jsonObject);
                        } catch (Exception e) {
                            log.error(filePath+e.getLocalizedMessage());
                            throw new Exception(f.getPath()+"解析失败！");
                        }
                    }
                }
            }
        }
        return returnMap;
    }
    public static boolean getFileListByPath2(String station,String fileName2){
        ParamsService paramsService = BeanUtil.getBean(ParamsService.class);
        String filePath =  paramsService.getParam("test_data_folder") + File.separator +  station + File.separator+fileName2;
        File file = new File(filePath);
        if(file.exists()){
            return true;
        }
        return false;
    }

    /**
     * 根据停靠位、文件前缀和文件后缀 查找停靠位下的文件
     *  @param station 停靠位
     *  @param fileNamePrefix 文件名前缀 例如 20221215103511751_returnPallet.json 的前缀为 文件名 “_” 前 “20221215103511751” 的最后几位（751）
     *  @param fileNameSuffix 文件名后缀 例如 20221215103511751_returnPallet.json 的后缀为returnPallet.json
     *  @return Map<String,JSONObject> key为文件名，value为读取到的文件内容
     *  @auther zhangyong
     * */
    public static Map<String,JSONObject> getFileListByFileNameSuffix(String station, String fileNamePrefix ,
                                                                     String fileNameSuffix) throws Exception {
        Map<String,JSONObject> returnMap = new HashMap<>();
        Map<String,JSONObject> allFileMap = null;
        try {
            allFileMap = getFileListByPath(station);
        } catch (Exception e) {
            log.error(e.getLocalizedMessage());
            throw e;
        }
        if(StringUtils.isNotEmpty(fileNameSuffix) && allFileMap != null && allFileMap.size() > 0){
            for(Map.Entry<String,JSONObject> entry : allFileMap.entrySet()){
                String fileName = entry.getKey();
                String[] fileNameArray = fileName.split("_");
                String realFileNamePrefix = fileNameArray[0];
                JSONObject addFileJsonObject = entry.getValue();
                boolean isAddFile = true;
                if(StringUtils.isNotEmpty(fileNamePrefix) && !realFileNamePrefix.endsWith(fileNamePrefix)){
                    isAddFile = false;
                }
                if(StringUtils.isNotEmpty(fileNameSuffix) && !fileName.endsWith(fileNameSuffix)){
                    isAddFile = false;
                }
                if(isAddFile){
                    returnMap.put(fileName,addFileJsonObject);
                }

            }
        }
        return returnMap;
    }

    public static String getStationByFileName(String fileName){
        String returnStr = null;
        if(StringUtils.isNotEmpty(fileName)){
            String[] fileNameArray = fileName.split("_");
            String fileNamePrefix = fileNameArray[0];
            int cutLength = SysConfig.getInt("cutLength");
            String stationNoStr = fileNamePrefix.substring(fileNamePrefix.length()-cutLength,fileNamePrefix.length());
            returnStr = clearUselessCharacters("0",stationNoStr);
        }
        return returnStr;
    }

    public static String clearUselessCharacters(String useLessChar,String str){
        if(StringUtils.isNotEmpty(str)){
            if(str.startsWith(useLessChar)){
                str = str.substring(useLessChar.length());
                return clearUselessCharacters(useLessChar,str);
            }else{
                return str;
            }
        }else{
            return null;
        }
    }

    public static List<String> getFileNameByStation(String station,String fileNameSuffix){
        List<String> returnList = new ArrayList<>();
        ParamsService paramsService = BeanUtil.getBean(ParamsService.class);
        String filePath =  paramsService.getParam("test_data_folder") + File.separator;
        if(StringUtils.isNotEmpty(station)){
            filePath +=  station + File.separator;
        }
        File file = new File(filePath);
        if(file.isDirectory()){
            File[] files = file.listFiles();
            for(File f : files){
                if(!f.isDirectory()){
                    String fileName = f.getName();
                    if(StringUtils.isNotEmpty(fileNameSuffix) && fileName.endsWith(fileNameSuffix)){
                        returnList.add(fileName);
                    }
                }
            }
        }
        return returnList;
    }
}
