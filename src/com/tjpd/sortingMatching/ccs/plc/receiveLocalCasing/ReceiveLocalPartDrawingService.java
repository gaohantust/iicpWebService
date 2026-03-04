package com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.*;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.partdrawing.controller.PartDrawingController;
import com.tjpd.tasks.ReceiveLocalCasingSF;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * 2.1.下发本地目录中的工件图（打磨）
 */
@Service
public class ReceiveLocalPartDrawingService extends BaseService<BusinessEntity> {
    private static boolean isRunning = false;

    public static boolean isIsRunning() {
        return isRunning;
    }

    public static void setIsRunning(boolean isRunning) {
        ReceiveLocalPartDrawingService.isRunning = isRunning;
    }
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveLocalPartDrawingService.class);//新增
    private final LogService logService = new LogService();
    @Override
    public BaseDao<BusinessEntity> getDao() {
        return null;
    }

    public void execute() throws Exception {

        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);
        try {
            //（1）声明根目录变量rootPath。
            String rootPath = null;
            //（2）声明初始图纸目录变量initalPath。
            String initalPath = null;
            //（3）声明错误图纸目录变量errorPath。
            String errorPath = null;
            //（4）声明临时图纸目录变量tempPath。
            String tempPath = null;
            //（5）获取目录：
            //①　获取根目录。调用SystemParamManage.getlocalDataFolder().get(3)获取根目录。
            String  localDataFolder =  getParam("local_data_folder");
            //②　获取项目名称。调用SystemParamManage.getSysCode().get(3)获取项目名称。
            String  sysCode =  getParam("sys_code");
            //③　给“根目录变量”赋值。“根目录变量”=第①步获取“根目录”+“\..\..\”+第②步项目名称+“\parts\”。
            rootPath = localDataFolder + "\\..\\..\\" + sysCode + "\\parts\\";
            //④　给“初始图纸目录变量”赋值。“初始图纸目录变量”=“根目录变量”+“initial\”。
            initalPath = rootPath + "initial\\";
            //⑤　给“错误图纸目录变量”赋值。“错误图纸目录变量”= “根目录变量”+“error\”。
            errorPath = rootPath + "error\\";
            //⑥　给“临时图纸目录变量”赋值。“临时图纸目录变量”= “根目录变量”+“temp\”。
            tempPath = rootPath + "temp\\";
            //（6）读取“初始图纸目录变量”路径下所有子文件夹下“修改日期”为1s之前的文件。遍历每个工件执行以下逻辑：
            File initalFile = new File(initalPath);
            File[] initalFilsList = initalFile.listFiles();
            if (initalFilsList!=null){
                for (File fileTem:initalFilsList){
                    if (fileTem.isDirectory()){
                        File[] files = fileTem.listFiles();
                        if (files!=null){
                            for (File file:files){
                                long currentTime = System.currentTimeMillis();
                                // 减去1秒
                                long targetTime = currentTime - 5;
                                // 获取文件的修改时间
                                long lastModifiedTime = file.lastModified();
                                // 比较文件的修改时间
                                //2)获取“图纸来源”变量。获取当前工件文件的上级目录名，即为图纸来源。
                                String drawingSource = file.getParentFile().getName();
                                if (lastModifiedTime < targetTime) {
                                    String lastDirectoryName = file.getName();
                                    String path_temp = errorPath+"\\"+drawingSource+"\\"+lastDirectoryName;
                                    String tempPath_new = tempPath+"\\"+drawingSource+"\\"+lastDirectoryName;
                                    //3)验证文件格式是否正确。调用“验证当前工件相关信息是否正确”子类。如果返回值Map中的“flag”属性为false，继续下一个文件的处理。
                                    Map<String, Object> validate = validate(file.getAbsolutePath(), path_temp);
                                    boolean flag = (boolean) validate.get("flag");
                                    //4)将文件拷贝到“临时图纸目录变量”，再执行以下逻辑：
                                    if (flag){
                                        //4)将当前文件夹和文件拷贝到“临时图纸目录变量”路径。
                                        // 获取文件路径的最后一级目录名
                                        FileUtil.copyFile(file.getAbsolutePath(),tempPath_new);
                                        //copy完成后删除当前目录
                                        file.delete();
                                    }else {
                                        file.delete();
                                        log.error(logService.formatMap("定时扫描图纸导入异常", "TZJX", null,validate));
                                    }
                                }
                            }
                        }
                    }
                }
            }
            //获取tempPath路径下的文件夹图纸信息并遍历下发图纸解析任务
            File tempFile = new File(tempPath);
            File[] tempFilsList = tempFile.listFiles();
            if (tempFilsList!=null){
                for (File fileTemp:tempFilsList) {
                    if (fileTemp.isDirectory()) {
                        File[] files = fileTemp.listFiles();
                        if (files!=null){
                            for (File file:files){

                                long currentTime = System.currentTimeMillis();
                                // 减去1秒
                                long targetTime = currentTime - 1;
                                // 获取文件的修改时间
                                long lastModifiedTime = file.lastModified();
                                // 比较文件的修改时间
                                //2)获取“图纸来源”变量。获取当前工件文件的上级目录名，即为图纸来源。
                                String drawingSource = file.getParentFile().getName();
                                String lastDirectoryName = file.getName();
                                String path_temp = errorPath+"\\"+drawingSource+"\\"+lastDirectoryName;
                                String tempPath_new = tempPath+"\\"+drawingSource+"\\"+lastDirectoryName;
                                Map<String, Object> validate = validate(file.getAbsolutePath(), path_temp);
                                boolean flag = (boolean) validate.get("flag");
                                if (flag){
                                    List<Map<String,Object>> parts = new ArrayList<Map<String,Object>>();
                                    //A.组织工件图相关信息，声明“工件对象”。Map<String,Object> part = new Linkedhashmap<String,Object>()。
                                    Map<String, Object> part = new LinkedHashMap<String, Object>();
                                    //①　给工件对象添加key为“part_model”，值为数据验证返回值中“part_model”。
                                    part.put("part_model", validate.get("part_model"));
                                    //②　给工件对象添加key为“part_thickness”，值为数据验证返回值中“part_thickness”
                                    part.put("part_thickness", validate.get("part_thickness"));
                                    //③　给工件对象添加key为“part_version”，值为数据验证返回值中“0”
                                    part.put("part_version", "0");
                                    //④　给工件对象添加key为“part_file_url”，值为“临时图纸目录变量”+文件名。
                                    part.put("part_file_url", tempPath_new);
                                    //B.给“工件列表”变量添加“工件对象”。parts.add(part)。
                                    parts.add(part);
                                    //5)声明“请求数据”对象。JSONObject jsonO = new JSONObject()。
                                    JSONObject jsonO = new JSONObject();
                                    //①　给“请求数据”对象添加key为“source”，值为“图纸来源”。
                                    jsonO.put("source", drawingSource);
                                    //②　给“请求数据”对象添加key为“parts”，值为“工件列表”
                                    jsonO.put("parts", parts);
                                    //6)声明“请求参数”并赋值。IicpRequestBody req = new IicpRequestBody()。
                                    IicpRequestBody req = new IicpRequestBody();
                                    //①　给“请求参数”添加key为“request_code”，值为UUID。
                                    req.setRequest_code(UUIDGenerator.getUUID());
                                    //②　给“请求参数”添加key为“request_time”，值为当前系统时间。
                                    req.setRequest_time(DateUtils.getCurrentYYYYMMDDHHMMSS());
                                    //③　给“请求参数”添加key为“request_name”，值为“本地导入套料图工件请求”。
                                    req.setRequest_name("本地导入套料图工件请求");
                                    //④　给“请求参数”对象添加key为“request_data”，值为请求数据。
                                    req.setRequest_data(jsonO);
                                    //
                                    //7)调用“PartDrawingController”中的“process”方法。入参为“请求参数”。
                                    PartDrawingController partDrawingController = BeanUtil.getBean(PartDrawingController.class);
                                    IicpResponseBody iicpResponseBody = partDrawingController.autoReceivePartDrawing(req);
                                    Object responseData = iicpResponseBody.getResponse_data();
                                    //8)根据第7）的响应值处理对应图纸。如果第7）的响应值为0或1，则删除当前文件，否则将当前文件夹拷贝到“错误图纸目录变量”中。
                                    if (iicpResponseBody.getResponse_result().equals("0") || iicpResponseBody.getResponse_result().equals("1")){
                                        file.delete();
                                        log.info(logService.formatMap("定时扫描图纸导入成功--删除临时图纸目录", "TZJX", null,validate));

                                    }else {
                                        FileUtil.copyFile(file.getAbsolutePath(),path_temp);
                                        //copy完成后删除当前目录
                                        file.delete();
                                        log.error(logService.formatMap("定时扫描图纸导入失败"+responseData+",移动图纸到错误目录", "TZJX", null,validate));

                                    }
                                }else {
                                    FileUtil.copyFile(file.getAbsolutePath(),path_temp);
                                    //copy完成后删除当前目录
                                    file.delete();
                                    log.error(logService.formatMap("定时扫描图纸导入失败,移动图纸到错误目录", "TZJX", null,validate));

                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }finally {
            setIsRunning(false);
        }

    }
    /**
     * 方法名称：validate(String nowFilePath，String errorPath)
     * 入参：nowFolderPath 当前文件路径，errorPath 错误图纸目录
     * 返回值：Map （key为工件型号/厚度/验证成功失败标记 value  对应工件型号/厚度/验证成功失败标记值）
     */
    public Map<String, Object> validate(String nowFilePath, String errorPath) {
        //声明返回值变量Map map = new LinkedHashMap()；
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        //声明变量 boole flag = true。
        boolean flag = true;
        //声明工件名称变量 String part_model。
        String part_model = "";
        //声明工件厚度变量 String part_thickness。
        String part_thickness = "";
        //声明文件名称变量fileName。从入参“当前文件路径”中获取文件名称，并赋值。
        String fileName = nowFilePath.substring(nowFilePath.lastIndexOf("\\") + 1);
        //如果文件名称中没有下划线，则将对应文件拷贝到“错误图纸目录变量”目录下，记录错误日志，结束逻辑并组织“返回值变量（其中flag=false）”，结束处理。
        File sorceFile = new File(nowFilePath);
        File errorFile = new File(errorPath);
        if (!fileName.contains("_")) {
            try {
                FileUtil.copyFile(nowFilePath,errorPath);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            log.error(logService.formatMap("定时扫描图纸导入失败文件名称中没有下划线,移动图纸到错误目录", "TZJX", null,null));
            map.put("flag", false);
            return map;
        }
        //获取工件厚度，从文件名称中获取最后一个下划线到最后一个“.”之间的内容，尝试转换成小数。如果不能转换成小数，
        // 则将对应文件拷贝到“错误图纸目录变量”目录下，记录错误日志“工件厚度不合法，必须为数字”，组织“返回值变量（其中flag=false），结束处理。
        part_thickness = fileName.substring(fileName.lastIndexOf("_") + 1, fileName.lastIndexOf("."));
        part_model = fileName.substring(0, fileName.lastIndexOf("_"));
        try {
            part_thickness = String.valueOf(Double.parseDouble(part_thickness));
        }catch (Exception e) {
            try {
                FileUtil.copyFile(nowFilePath,errorPath);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
            log.error(logService.formatMap("定时扫描图纸导入失败文件名称中厚度不合法，必须为数字,移动图纸到错误目录", "TZJX", null,null));
            map.put("flag", false);
            return map;
        }
        //组织“返回值变量（其中flag=true；part_model=“工件名称变量”；part_thickness=“工件厚度变量”）。
        map.put("flag", true);
        map.put("part_model", part_model);
        map.put("part_thickness", part_thickness);
        return map;
    }


    public static void main(String[] args) {
        String  s= "D:\\website\\drawings\\casings\\TEST001.dxf";

        String fileName = s.substring(s.lastIndexOf("\\") + 1);
        System.out.println(fileName);
    }
}



