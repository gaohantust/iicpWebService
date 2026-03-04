package com.tjpd.sortingMatching.ccs.plc.receiveLocalCasing;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.tasks.ReceiveLocalCasingSF;
import org.apache.commons.io.FileUtils;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * 1.16.下发本地目录中套料图（森峰）
 * 由于现场没有中控系统，解析图纸是人工通过移动设备拷贝到指定目录，内部中控自动扫描文件，组装报文，调用图纸解析方法。
 */
@Service
public class ReceiveLocalCasingService extends BaseService<BusinessEntity> {
    private static boolean isRunning = false;

    public static boolean isIsRunning() {
        return isRunning;
    }

    public static void setIsRunning(boolean isRunning) {
        ReceiveLocalCasingService.isRunning = isRunning;
    }
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveLocalCasingSF.class);//新增
    private final LogService logService = new LogService();
    /**
     *
     */
    public void execute() throws Exception {

        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);

        try {
            //系统配置localDrawingAnalysisJob,定时500ms扫描一次。
            //以分拣工作站目录结构为例如下：
            //（1）声明根目录变量rootPath。
            String rootPath = null;
            //（2）声明初始图纸目录变量initalPath。
            String initalPath = null;
            //（3）声明错误图纸目录变量errorPath。
            String errorPath = null;
            //（4）声明临时图纸目录变量tempPath。
            String tempPath = null;
            //（5）获取目录：
            //①　获取根目录。调用stationService.getParam("local_data_folder")获取根目录。
            StationService stationService = BeanUtil.getBean(StationService.class);
            String  localDataFolder =  stationService.getParam("local_data_folder");
            //②　获取项目名称。调用getParam("sys_code")获取项目名称。
            String  sysCode =  getParam("sys_code");
            //③　给“根目录变量”赋值。“根目录变量”=第①步获取“根目录”+“\..\..\”+第②步项目名称+“\casings\”。
            rootPath = localDataFolder+"\\"+".."+"\\"+".."+"\\"+sysCode+"\\"+"casings"+"\\";
            //④　给“初始图纸目录变量”赋值。“初始图纸目录变量”=“根目录变量”+“initial\”。
            initalPath = rootPath+"initial"+"\\";
            //⑤　给“错误图纸目录变量”赋值。“错误图纸目录变量”= “根目录变量”+“error\”。
            errorPath = rootPath+"error"+"\\";
            //⑥　给“临时图纸目录变量”赋值。“临时图纸目录变量”= “根目录变量”+“temp\”。
            tempPath = rootPath+"temp"+"\\";
            //（6）读取文件，组装报文。读取“初始图纸目录变量”路径下文件夹“修改日期”为5s之前的文件夹。遍历执行以下逻辑：

            //
            LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();

            File initalFile = new File(initalPath);
            File[] initalFilsList = initalFile.listFiles();
            if (initalFilsList!=null){
                for (File fileTem:initalFilsList){
                    if (fileTem.isDirectory()){
                        // 获取当前系统时间
                        long currentTime = System.currentTimeMillis();
                        // 减去5秒
                        long targetTime = currentTime - 5000;
                        // 获取文件的修改时间
                        long lastModifiedTime = fileTem.lastModified();
                        // 比较文件的修改时间
                        if (lastModifiedTime < targetTime) {
                            //1)验证文件夹格式是否正确。
                            // 调用“验证当前套料图相关信息是否正确”子类，
                            // 如果返回值Map中的“flag”属性为false则继续下一个文件夹的处理，
                            // 否则执行以下逻辑。
                            String lastDirectoryName = fileTem.getName();
                            String path_temp = errorPath+lastDirectoryName+"\\";
                            JSONObject validate = validate(fileTem.getAbsolutePath(), path_temp,hashMap);
                            String tempPath_new = tempPath+lastDirectoryName+"\\";
                            Boolean flag = validate.getBoolean("flag");
                            if (flag){
                                //4)将当前文件夹和文件拷贝到“临时图纸目录变量”路径。
                                // 获取文件路径的最后一级目录名
                                FileUtil.fileCopy(fileTem,new File(tempPath_new));
                                //copy完成后删除当前目录
                                FileUtil.deleteDirectory(fileTem);
                            }else {
                                log.error(logService.formatMap("定时扫描图纸导入异常", "TZJX", null,hashMap));
                            }
                        }



                    }
                }
            }
            //获取tempPath路径下的文件夹图纸信息并遍历下发图纸解析任务
            File tempFile = new File(tempPath);
            File[] tempFilsList = tempFile.listFiles();
            if (tempFilsList!=null){
                for (File file:tempFilsList){
                    if (file.isDirectory()){
                        //1)验证文件夹格式是否正确。
                        // 调用“验证当前套料图相关信息是否正确”子类，
                        // 如果返回值Map中的“flag”属性为false则继续下一个文件夹的处理，
                        // 否则执行以下逻辑。
                        String lastDirectoryName = file.getName();
                        String path_temp = errorPath+lastDirectoryName+"\\";
                        JSONObject validate = validate(file.getAbsolutePath(), path_temp,hashMap);
                        String tempPath_new = tempPath+lastDirectoryName+"\\";
//                                    Boolean flag = validate.getBoolean("flag");
                        //5)组织报文。
                        //A.组织工件图相关信息
                        //获取文件夹下不与文件夹同名的所有文件并正序排序，遍历组织parts。
                        //①　partModel:文件名称。
                        //②　partUrl：【“临时图纸目录变量”+当前文件名称】
                        //③　厚度：从第1）步返回值Map获取key为“steel_thickness”的值。
                        JSONArray parts = validate.getJSONArray("part_models");
                        for (int i = 0; i < parts.size(); i++) {
                            JSONObject partsJSONObject = parts.getJSONObject(i);
                            String partModel = partsJSONObject.getString("partModel");
                            partsJSONObject.put("partModel",partModel.substring(0,partModel.lastIndexOf(".")));
                            partsJSONObject.put("partUrl",tempPath_new+partModel);
                            partsJSONObject.put("partThickness",validate.getDoubleValue("steel_thickness"));
                            partsJSONObject.put("partModelQty",-1);
                        }
                        JSONObject casing_request = new JSONObject();
                        //B.组织套料图相关信息
                        //①　requestId：UUID。
                        //②　获取套料图型号：从第1）步返回值Map获取key为“casing_model”的值。
                        //③　和钢板厚度。从第1）步返回值Map获取key为“steel_thickness”的值。
                        //④　casingUrl：【“临时图纸目录变量”+从第1）步返回值Map获取key为“casing_model”的值】。
                        //⑤　autoSorting：true。
                        //⑥　codingMode：0。
                        //⑦　steelDegrees：-1。
                        //⑧　partModelLevel：true。
                        //⑨　source：1。
                        //⑩　Parts:第A步获取的数据。
                        String casing_model = validate.getString("casing_model");
                        casing_request.put("requestId", UUIDGenerator.getUUID());
//                        casing_request.put("casingModel", casing_model);
                        if (casing_model.contains("_")){
                            casing_request.put("casingModel", casing_model.substring(0,casing_model.lastIndexOf("_")));
                        }else {
                            casing_request.put("casingModel", casing_model);
                        }
                        casing_request.put("steelThickness",validate.getDoubleValue("steel_thickness"));
                        casing_request.put("casingUrl",tempPath_new+ casing_model+".dxf");
                        casing_request.put("autoSorting",true);
                        casing_request.put("codingMode",0);
                        casing_request.put("steelDegrees",-1);
                        casing_request.put("partModelLevel",true);
                        casing_request.put("source",100);
                        casing_request.put("Parts",parts);
//                                    Map<String, Object> linkedHashMap = new LinkedHashMap<>();
//                                    linkedHashMap.put("filePath",file.getAbsolutePath());
//                                    linkedHashMap.put("errorPath",path_temp);
//
//                                    casing_request.put("others",linkedHashMap);
                        //6)调用图纸解析。根据第5）步获取的报文调用《分拣子系统数据接口中的“2.3.下发套料图”》接口进行异步解析。
                        //监控中心网址前缀
                        String monitorCenterUrl = getParam("monitor_center_url");
                        //下发套料图路径
                        String postUrl = monitorCenterUrl + "/iicp/drawing/issueCasing";

                        Map<String,Object> returnMap = PostUtil.sendPost("",postUrl, JSON.toJSONString(casing_request));


                        if ("200".equals( StringUtils.getStringValue(returnMap.get("status")))){
                            Object responseObject = returnMap.get("response");
                            JSONObject response = JSONObject.parseObject(responseObject.toString());
                            Integer code = response.getInteger("code");
                            String message = response.getString("message");
                            //7)根据第6）的返回值处理对应图纸。
                            //如果第6）的返回值为0，则删除当前文件夹所有文件。
                            //如果第6）的返回值不为0，则将当前文件夹拷贝到“错误图纸目录变量”中。 。{"code":1,"message":"接收【下发套料图】套料图解析正在处理中，不能再次启动"}
                            if (code==0){
                                //状态码 0表示“完成接收处理，等待解析”，
                                // 1表示“套料图解析正在处理中，
                                // 不能再次启动”，其它数字表示处理出错。具体错误信息请参考message属性内容。
                                FileUtil.deleteDirectory(file);
                                log.debug(logService.formatMap("定时扫描图纸导入成功--删除临时图纸目录", "TZJX", null,hashMap));
                            }else if (code==1){
                                //{"code":1,"message":"接收【下发套料图】套料图解析正在处理中，不能再次启动"}
                                FileUtil.deleteDirectory(file);
                                log.debug(logService.formatMap("定时扫描图纸导入成功--删除临时图纸目录", "TZJX", null,hashMap));
                            }else {
                                FileUtil.fileCopy(file,new File(path_temp));
                                FileUtil.deleteDirectory(file);
                                log.error(logService.formatMap("定时扫描图纸导入失败"+message+",移动图纸到错误目录", "TZJX", null,hashMap));
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            throw e;
        }finally {
            setIsRunning(false);
        }

    }

    /**
     *1.16.1.验证当前套料图相关信息是否正确
     * @param nowFolderPath 当前文件夹路径
     * @param errorPath 错误图纸目录
     * @param hashMap
     * @return Map （key为套料图型号/厚度/验证成功失败标记 value  对应套料图型号/厚度/验证成功失败标记值）
     */
    public JSONObject validate(String nowFolderPath, String errorPath, LinkedHashMap<String, Object> hashMap) throws Exception {
        //声明返回值变量Map map = new LinkedHashMap()；
        Map<String,Object> map = new LinkedHashMap();
        //声明变量 boolean flag = true。
        boolean flag = true;
        //声明套料图名称变量
        String casing_model = null;
        //声明套料图厚度变量
        String steel_thickness = null;
        map.put("flag",flag);
        map.put("casing_model",casing_model);
        map.put("steel_thickness",steel_thickness);
        ArrayList<Map<String,Object>> arrayList = new ArrayList<>();
        //声明文件名称变量F。读取当前入参路径下文件夹名称，并给“文件名称变量F”赋值。
        String F = null;
        File currentFile = new File(nowFolderPath);

        if (currentFile.isDirectory()){
            F = currentFile.getName();
        }

        //如果F.lastIndexOf("_")值为“-1”表示未找到，
        int index = F.lastIndexOf("_");
        if (index==-1){
            // 则将文件夹和文件夹对应文件拷贝到“错误图纸目录变量”目录下，
            // 记录错误日志，结束逻辑并组织“返回值变量（其中flag=false）”返回，否则执行下面验证。
            FileUtil.fileCopy(currentFile,new File(errorPath));
            flag = false;
            map.put("flag",flag);
            hashMap.put("File",F);
            hashMap.put("ERROR","文件夹名称不规范无法获取套料信息");
            FileUtil.deleteDirectory(currentFile);
            return JSON.parseObject(JSON.toJSONString(map));
        }
        //“套料图名称变量”= F.substring(0,F.lastIndexOf("_")。
        casing_model = F;

        // 如果“套料图名称变量”的值为空，则表示套料图名称不存在，
        // 则文件夹和文件夹对应文件拷贝到“错误图纸目录变量”目录下
        // ，记录错误日志，结束逻辑并组织“返回值变量（其中flag=false），否则执行下面验证。
        if (StringUtils.isEmpty(casing_model.substring(0,F.lastIndexOf("_")))){
            FileUtil.fileCopy(currentFile,new File(errorPath));
            flag = false;
            map.put("flag",flag);
            hashMap.put("File",F);
            hashMap.put("ERROR","文件夹名称不规范无法获取套料图名称");
            FileUtil.deleteDirectory(currentFile);
            return JSON.parseObject(JSON.toJSONString(map));
        }

        //“套料图厚度变量”=F.substring(F.lastIndexOf("_")+1,F.length())。
        // 如果“套料图厚度变量”的值不是0-100的整形数字，表示文件夹不存在钢板厚度，
        // 则将文件夹和文件夹对应文件拷贝到“错误图纸目录变量”目录下，记录错误日志，
        // 结束逻辑并组织“返回值变量（其中flag=false），否则执行下面验证。
        steel_thickness = F.substring(F.lastIndexOf("_")+1);
        Double integerValue = null;
        try {
            integerValue = StringUtils.getDoubleValue(steel_thickness);
        } catch (Exception e) {
            FileUtil.fileCopy(currentFile,new File(errorPath));
            flag = false;
            map.put("flag",flag);
            hashMap.put("File",F);
            hashMap.put("ERROR","文件夹名称不规范无法获取钢板厚度");
            FileUtil.deleteDirectory(currentFile);
            return JSON.parseObject(JSON.toJSONString(map));
        }
//        if (!(0<integerValue&&integerValue<100)){
//            FileUtil.fileCopy(currentFile,new File(errorPath));
//            flag = false;
//            map.put("flag",flag);
//            hashMap.put("File",F);
//            hashMap.put("ERROR","套料图厚度不在[1-100)范围内");
//            FileUtil.deleteDirectory(currentFile);
//            return JSON.parseObject(JSON.toJSONString(map));
//        }

        File[] fileTempIntoFiles = currentFile.listFiles();
        if (fileTempIntoFiles!=null){
            boolean hasSameFile = false;
            boolean hasNoSameFile = false;
            boolean hasNODXFModelFile = false;
//            boolean hasNODXFPartFile = false;
            ArrayList<Object> errorFileNames = new ArrayList<>();
            for (File file:fileTempIntoFiles){
                Map<String,Object> part = new LinkedHashMap();
                if (file.isFile()) {
                    String substring = file.getName().substring(0, file.getName().lastIndexOf("."));
                    if (substring.equals(F)){
                        hasSameFile = true;
                        if (!file.getName().endsWith(".dxf")) {
                            hasNODXFModelFile = true;
                        }
                    }else {
                        hasNoSameFile = true;
                        if (file.getName().endsWith(".dxf")) {
                            part.put("partModel",file.getName());
                            arrayList.add(part);
                        }
                    }
                }
            }
            if (!hasSameFile){
                //验证套料图格式是否正确。
                // 获取文件夹下与文件夹同名的文件，
                // 如果未找到，则将文件夹和文件夹对应文件拷贝到“错误图纸目录变量”目录下，
                // 结束逻辑并组织“返回值变量（其中flag=false），否则执行下面验证。
                FileUtil.fileCopy(currentFile,new File(errorPath));
                flag = false;
                hashMap.put("File",F);
                hashMap.put("ERROR","未找到套料图DXF文件");
                map.put("flag",flag);
                FileUtil.deleteDirectory(currentFile);
                return JSON.parseObject(JSON.toJSONString(map));
            }
            if (hasNODXFModelFile){
                FileUtil.fileCopy(currentFile,new File(errorPath));
                flag = false;
                hashMap.put("File",F);
                hashMap.put("ERROR","图纸文件不是DXF格式");
                map.put("flag",flag);
                FileUtil.deleteDirectory(currentFile);
                return JSON.parseObject(JSON.toJSONString(map));
            }
            if (!hasNoSameFile){
                //验证工件图格式是否正确。
                // 获取文件夹下不与文件夹同名的文件，
                // 如果文件不存在，
                // 则将文件夹和文件夹对应的文件拷贝到“错误图纸目录变量”目录下，
                // 结束逻辑并组织“返回值变量（其中flag=false）,否则执行下面步骤。
                FileUtil.fileCopy(currentFile,new File(errorPath));
                flag = false;
                map.put("flag",flag);
                hashMap.put("File",F);
                hashMap.put("ERROR","未找到工件图DXF文件");
                FileUtil.deleteDirectory(currentFile);
                return JSON.parseObject(JSON.toJSONString(map));
            }
        }else {
            FileUtil.fileCopy(currentFile,new File(errorPath));
            flag = false;
            map.put("flag",flag);
            hashMap.put("File",F);
            hashMap.put("ERROR","当前"+currentFile.getAbsolutePath()+"目录下没有文件信息！");
            FileUtil.deleteDirectory(currentFile);
            return JSON.parseObject(JSON.toJSONString(map));
        }

        //并组织“返回值变量（其中flag=true；casing_model=“套料图名称变量”；steel_thickness=“套料图厚度变量”）。
        flag = true;
        map.put("flag",flag);
        map.put("casing_model",casing_model);
        map.put("steel_thickness",steel_thickness);
        map.put("part_models",arrayList);
        hashMap.put("File",F);
        return JSON.parseObject(JSON.toJSONString(map));
    }

    @Override
    public BaseDao<BusinessEntity> getDao() {
        return null;
    }
    public void executeNew() throws Exception{
        try {
            if (isIsRunning()) {
                return;
            }
            setIsRunning(true);
            //（1）声明根目录变量rootPath。
            String rootPath = "";
            //（2）声明初始图纸目录变量initialPath。
            String initialPath = "";
            //（3）声明错误图纸目录变量errorPath。
            String errorPath = "";
            //（4）声明临时图纸目录变量tempPath。
            String tempPath = "";
            //（5）获取目录：
            //①　获取根目录。调用SystemParamManage.getlocalDataFolder().get(3)获取根目录。
            //stationService.getParam("local_data_folder");
            String localDataFolder = BeanUtil.getBean(StationService.class).getParam("local_data_folder");
            //③　给“根目录”变量赋值。“根目录变量”=第①步获取“根目录”+\..\casings\”。
            rootPath = localDataFolder + "\\..\\casings\\";
            //④　给“初始图纸目录”变量赋值。“初始图纸目录变量”=“根目录”变量+“initial\”。
            initialPath = rootPath + "initial\\";
            //⑤　给“错误图纸目录”变量赋值。“错误图纸目录变量”= “根目录变量”+“error\”。
            errorPath = rootPath + "error\\";
            //⑥　给“临时图纸目录变量”赋值。“临时图纸目录变量”= “根目录变量”+“temp\”。
            tempPath = rootPath + "temp\\";
            //（6）获取“图纸来源”和“初始图纸来源目录”。
            // 获取“初始图纸目录”变量的第一个子目录。“图纸来源”为子目录名称。“初始图纸来源目录”为“初始图纸目录”+“\”+“图纸来源”。
            String source = "";
            File file = new File(initialPath);
            if (file.exists()){
                File[] files = file.listFiles();
                if (files != null){
                    for (File F : files) {
                        if (F.isDirectory()){
                            source = F.getName();
                            break;
                        }
                    }
                }
            }
            try {
                if (!StringUtils.isEmpty(source)){
                    Integer.parseInt(source);
                }
            } catch (NumberFormatException e) {
                log.error(logService.formatMap("未检测到图纸来源，图纸来源不正确，请核对图纸目录", "TZJX", null,null));
                return;
            }
            String initialPathSource = initialPath + source;
            //（7）迁移文件或文件夹到“临时图纸目录”。读取“初始图纸来源目录”下“修改日期”为5s之前的文件夹或文件。遍历文件夹和文件执行以下逻辑：
            File initialPathSourceFiles = new File(initialPathSource);
            if (initialPathSourceFiles.exists()){
                if (initialPathSourceFiles.isDirectory()){
                    File[] files = initialPathSourceFiles.listFiles();
                    if (files != null){
                        for (File F : files) {
                            long currentTime = System.currentTimeMillis();
                            // 减去1秒
                            long targetTime = currentTime - 5;
                            // 获取文件的修改时间
                            long lastModifiedTime = file.lastModified();
                            // 比较文件的修改时间
                            //2)获取“图纸来源”变量。获取当前工件文件的上级目录名，即为图纸来源。
                            String drawingSource = file.getParentFile().getName();
                            if (lastModifiedTime < targetTime) {
                                //1)将DXF套料图+DXF工件图文件夹移动到临时目录下。
                                // 如果当前文件类型为“文件夹”，则将当前文件夹迁移到“临时图纸目录”下，改名为“当前文件夹名称”+“#1”。
                                String fName = F.getName();
                                if (F.isDirectory()) {
                                    FileUtil.fileCopy(F,new File(tempPath + fName + "#1"));
                                    FileUtil.deleteDirectory(F);
                                }
                                //2)将JSON套料图文件移动到临时目录下。
                                // 如果当前文件类型为“文件”并且扩展名为“.json”，则在“临时图纸目录”下创建子目录，子目录命名为“不包含扩展名的当前文件名”+“#2”。再将json图纸文件迁移到新子目录下。
                                if (F.isFile()){
                                    String fileName = fName.substring(0, fName.lastIndexOf("."));
                                    if (F.isFile() && fName.endsWith(".json")) {
                                        String pathname = tempPath + fileName + "#2";
                                        File destinationDirectory = new File(pathname);
                                        if (!destinationDirectory.exists()) {
                                            boolean mkdirs = destinationDirectory.mkdirs();
                                        }
                                        FileUtil.copyFile(F.getAbsolutePath(),pathname + "\\" + fName);
                                        F.delete();
                                    }
                                    //3)将DXF套料图和附属文件移动到临时目录下。
                                    // 如果当前文件类型为“文件”并且扩展名为“.dxf”，
                                    // 则在“临时图纸目录”下创建子目录，子目录命名为“不包含扩展名的当前文件名”+“#3”。
                                    // 再将dxf套料图文件迁移到新子目录下。将同名的.csv、.xlsx或.xls附属文件迁移到新子目录下。
                                    if (F.isFile() && fName.endsWith(".dxf")) {
                                        String pathname = tempPath + fileName + "#3";
                                        File destinationDirectory = new File(pathname);
                                        if (!destinationDirectory.exists()) {
                                            boolean mkdirs = destinationDirectory.mkdirs();
                                        }
                                        for (File Ft : files) {
                                            String name = Ft.getName();
                                            if(fileName.equals(name.substring(0, name.lastIndexOf(".")))){
                                                FileUtil.copyFile(Ft.getAbsolutePath(),pathname + "\\" + name);
                                                Ft.delete();
                                            }
                                        }
                                    }
                                }
                            }

                        }
                    }
                }
            }
            //（8）读取临时图纸目录，组装报文。读取“临时图纸目录”下的文件夹。遍历文件夹执行以下逻辑：
            File tempPathFiles = new File(tempPath);
            if (tempPathFiles.exists()){
                if (tempPathFiles.isDirectory()){
                    File[] files = tempPathFiles.listFiles();
                    if (files != null){
                        for (File F : files) {
                            //name“#”之前的内容。
                            try {
                                Map<String, Object> keyMap = new LinkedHashMap<>();
                                //1)声明“处理成功标志”，初始值为true。
                                boolean success = true;
                                //2)获取当前文件夹名称。
                                String folderName = F.getName();
                                //3)获取“图纸格式”。从当前文件夹名称中截取“#”后面的文本。
                                String drawingFormat = folderName.substring(folderName.indexOf("#") + 1);
                                //4)获取“临时套料图文件名称”。根据入参的“临时套料图目录对象”获取目录名称（file.getName()），然后截取“#”之前的内容赋值给“临时套料图文件名称”。
                                String tempCasingFileName = F.getName().substring(0, F.getName().indexOf("#"));
                                //5)解析临时套料图文件名称。如果“图纸格式”为“1”和“3”时，进行数据验证。
                                Map<String, Object> preprocess = new HashMap<>();
                                //(6)partExtendFile
                                boolean partExtendFile = false;
                                Double st = null;
                                String casing_model = "";
                                String steel_thickness = "";
                                String name = F.getName().substring(0, F.getName().indexOf("#"));
                                File errorFiles = new File(errorPath + name);
                                keyMap.put("fileName",folderName);
                                if ("1".equals(drawingFormat) || "3".equals(drawingFormat)) {
                                    //①　声明“套料图型号”变量 String casing_model。声明“钢板厚度”变量 String steel_thickness。
                                    //将“临时套料图文件名称”根据最后一个“_”拆分成2个元素。
                                    // 如果不能拆分出两个元素，则记录错误日志【套料图目录必须由“套料图型号”+“_”+“钢板厚度”组成】;
                                    // 调用“移动文件夹目录到错误目录下”子方法，入参：当前临时套料图目录对象，“错误图纸目录”变量；然后继续下一个套料图文件夹的处理。

                                    keyMap.put("fileName",folderName);
                                    String[] casing_model_steel_thickness = tempCasingFileName.split("_");

                                    if (casing_model_steel_thickness.length != 2) {
                                        log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录必须由“套料图型号”+“_”+“钢板厚度”组成", "TZJX", null,keyMap));
                                        FileUtil.fileCopy(F,errorFiles);
                                        FileUtil.deleteDirectory(F);
                                        continue;
                                    }
                                    //第一个元素赋值给“套料图型号”，第二个元素赋值给“钢板厚度”。
                                    casing_model = casing_model_steel_thickness[0];
                                    steel_thickness = casing_model_steel_thickness[1];
                                    keyMap.put("casing_model", casing_model);
                                    keyMap.put("steel_thickness", steel_thickness);
                                    //②　验证“套料图型号”是否存在。如果“套料图型号”为空，
                                    // 则记录错误日志“套料图目录中不存在套料图型号”，
                                    // 调用“移动文件夹目录到错误目录下”子方法，入参：当前临时套料图目录对象，“错误图纸目录”变量；然后继续下一个套料图文件夹的处理。
                                    if (StringUtils.isEmpty(casing_model)) {
                                        log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录中不存在套料图型号", "TZJX", null,keyMap));
                                        FileUtil.fileCopy(F,errorFiles);
                                        FileUtil.deleteDirectory(F);
                                        continue;

                                    }
                                    //③　验证“钢板厚度”是否存在
                                    // 。如果“钢板厚度”为空，则记录错误日志“套料图目录中不存在套料图厚度”，
                                    // 调用“移动文件夹目录到错误目录下”子方法，入参：当前临时套料图目录对象，“错误图纸目录”变量；然后继续下一个套料图文件夹的处理。
                                    if (StringUtils.isEmpty(steel_thickness)) {
                                        log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录中不存在套料图厚度", "TZJX", null,keyMap));
                                        FileUtil.fileCopy(F,errorFiles);
                                        FileUtil.deleteDirectory(F);
                                        continue;
                                    }
                                    //④　验证“钢板厚度”是否正确。将“钢板厚度”尝试转换成小数。如果不能转换成小数，
                                    // 则记录错误日志“套料图目录中的套料图厚度必须为数字”，调用“移动文件夹目录到错误目录下”子方法，入参：当前临时套料图目录对象，“错误图纸目录”变量；然后继续下一个套料图文件夹的处理。
                                    try {
                                        st = Double.parseDouble(steel_thickness);
                                    }catch (Exception e) {
                                        log.error(logService.formatMap("定时扫描图纸导入失败!套料图目录中的套料图厚度必须为数字", "TZJX", null,keyMap));
                                        FileUtil.fileCopy(F,errorFiles);
                                        FileUtil.deleteDirectory(F);
                                    }
                                }
                                //6)验证“DXF套料图+DXF工件图”文件夹格式。如果“图纸格式”为“1”，表示是DXF套料图+DXF工件图，则调用“DXF套料图+DXF工件图数据预处理”子方法，
                                // 入参：当前临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度。将返回值中“flag”赋值给“处理成功标志”变量。
                                if ("1".equals(drawingFormat)){
                                    LocalDxfCasingAndPartsService localDxfCasingAndPartsService = BeanUtil.getBean(LocalDxfCasingAndPartsService.class);
                                    preprocess = localDxfCasingAndPartsService.preprocess(F, tempCasingFileName, casing_model, st);
    //                                preprocess = preprocessDxf1(F, tempCasingFileName, casing_model, st);
                                    success = (boolean) preprocess.get("flag");
                                }
                                //7)验证“JSON套料图”文件夹格式。如果“图纸格式”为“2”，则执行以下逻辑：
                                //如果“图纸来源”为“1”，
                                // 表示南京学思的套料软件，则调用“JSON套料图数据预处理（南京学思）”，
                                // 入参：当前临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度。将返回值中“flag”赋值给“处理成功标志”变量。
                                if ("2".equals(drawingFormat)){
                                    if ("1".equals(source)){
                                        LocalJsonCasingFormat1Service localJsonCasingFormat1Service = BeanUtil.getBean(LocalJsonCasingFormat1Service.class);
                                        preprocess =localJsonCasingFormat1Service.preprocess(F, tempCasingFileName, casing_model, st);
                                        success = (boolean) preprocess.get("flag");
                                    }else if("2".equals(source)){
                                        //如果“图纸来源”为“2”，表示卓畅的套料软件，则调用“JSON套料图数据预处理（卓畅）”，入参：当前临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度。将返回值中“flag”赋值给“处理成功标志”变量。
                                        LocalJsonCasingFormat2Service localJsonCasingFormat2Service = BeanUtil.getBean(LocalJsonCasingFormat2Service.class);
                                        preprocess =localJsonCasingFormat2Service.preprocess(F, tempCasingFileName, casing_model, st);
                                        success = (boolean) preprocess.get("flag");
                                    }else{
                                        //否则记录错误日志“不支持该来源的JSON图纸”，继续处理下一个套料图文件夹。
                                        log.error(logService.formatMap("定时扫描图纸导入失败!不支持该来源的JSON图纸", "TZJX", null,null));
                                        FileUtil.fileCopy(F,errorFiles);
                                        FileUtil.deleteDirectory(F);
                                        continue;
                                    }
                                    //否则记录错误日志“不支持该来源的JSON图纸”，继续处理下一个套料图文件夹。
//                                    if (!"1".equals(source)){
//                                        log.error(logService.formatMap("定时扫描图纸导入失败!不支持该来源的JSON图纸", "TZJX", null,null));
//                                        FileUtil.fileCopy(F,errorFiles);
//                                        FileUtil.deleteDirectory(F);
//                                        continue;
//                                    }
                                }
                                //8)验证“DXF套料图和附属文件”文件夹格式。
                                // 如果“图纸格式”为“3”，则调用“DXF套料图+附属文件数据预处理”，
                                // 入参：当前临时套料图目录对象、临时套料图文件名称、套料图型号、钢板厚度。将返回值中“flag”赋值给“处理成功标志”变量。
                                if ("3".equals(drawingFormat)){
                                    LocalDxfCasingAndAttachService localDxfCasingAndAttachService = BeanUtil.getBean(LocalDxfCasingAndAttachService.class);
                                    preprocess = localDxfCasingAndAttachService.preprocess(F, tempCasingFileName, casing_model, st);
                                    success = (boolean) preprocess.get("flag");
                                    partExtendFile = (boolean) preprocess.get("partExtendFile");
                                }
                                //9)如果“处理成功标志”为false，则调用“移动文件夹目录到错误目录下”子方法，然后继续下一个套料图文件夹的处理。
                                if (!success){
                                    FileUtil.fileCopy(F,errorFiles);
                                    FileUtil.deleteDirectory(F);
                                    continue;
                                }
                                //10)记录信息日志，用于记录导入图纸形式，具体逻辑如下：
                                //①　如果“图纸格式”为“1”，则记录信息日志“图纸文件组织形式为DXF套料图+DXF工件图文件夹”。详细信息为套料图文件路径。
                                if ("1".equals(drawingFormat)){
                                    keyMap.put("detail", F.getAbsolutePath());
                                    log.info(logService.formatMap("图纸文件组织形式为DXF套料图+DXF工件图文件夹", "TZJX", null,null));
                                }
                                //②　如果“图纸格式”为“2”，则记录信息日志“图纸文件组织形式为JSON套料图文件”。详细信息为套料图文件路径。
                                if ("2".equals(drawingFormat)){
                                    keyMap.put("detail", F.getAbsolutePath());
                                    log.info(logService.formatMap("图纸文件组织形式为JSON套料图文件", "TZJX", null,null));
                                }
                                //③　如果“图纸格式”为“3”并且“partExtendFile 工件扩展属性”为“true”则记录信息日志“图纸文件组织形式为DXF套料图和附属文件”，
                                // 否则记录信息日志“图纸文件组织形式为DXF套料图”。详细信息为套料图文件路径。
                                if ("3".equals(drawingFormat) && partExtendFile){
                                    keyMap.put("detail", F.getAbsolutePath());
                                    log.info(logService.formatMap("图纸文件组织形式为DXF套料图和附属文件", "TZJX", null,null));
                                }else{
                                    keyMap.put("detail", F.getAbsolutePath());
                                    log.info(logService.formatMap("图纸文件组织形式为DXF套料图", "TZJX", null,null));
                                }

                                //10)组织下发套料图接口的请求报文
                                //①　组织套料图相关信息
                                JSONObject jsonObject = new JSONObject();
                                //requestId：UUID。
                                jsonObject.put("requestId",UUIDGenerator.getUUID());
                                //casing_model：从返回值Map获取key为“casing_model”的值。
                                jsonObject.put("casingModel",preprocess.get("casing_model"));
                                //steel_thickness。从返回值Map获取key为“steel_thickness”的值。
                                jsonObject.put("steelThickness",preprocess.get("steel_thickness"));
                                //casingUrl：从返回值Map获取key为“套料图URL”的值。
                                jsonObject.put("casingUrl",preprocess.get("casingUrl"));
                                //autoSorting：true。
                                jsonObject.put("autoSorting",true);
                                //codingMode：0。
                                jsonObject.put("codingMode",StringUtils.getIntegerValue(getParam("coding_mode")));
                                //partModelLevel：如果“图纸格式”为“2 JSON套料图”则为false，否则为true。
                                jsonObject.put("partModelLevel",!"2".equals(drawingFormat));
                                //source：“图纸来源”变量。
                                jsonObject.put("source",Integer.parseInt(source));
                                //Parts:从返回值Map获取key为“parts”的值。
                                jsonObject.put("parts",preprocess.get("parts"));
                                jsonObject.put("steelMaterial",preprocess.get("material"));
                                //11)调用图纸解析接口。根据请求报文调用《分拣子系统数据接口中的“2.3.下发套料图”》接口进行解析。
                                //12)如果下发套料图的返回值为0或1，调用“删除文件夹目录”子方法删除当前套料图文件夹及其下所有文件，入参为当前临时套料图目录对象。否则调用“移动文件夹目录到错误目录下”子方法，将当前文件夹移动到“错误图纸目录变量”文件夹下。入参：当前临时套料图目录对象，“错误图纸目录”变量。
                                //监控中心网址前缀
                                String monitorCenterUrl = getParam("monitor_center_url");
                                //下发套料图路径
                                String postUrl = monitorCenterUrl + "/iicp/drawing/issueCasing";

                                log.info(logService.formatMap("从本地目录导入套料图", "TZJX", JSON.toJSONString(jsonObject),keyMap));
                                log.info(logService.formatMap("开始调用“下发套料图”接口", "TZJX", null,keyMap));


                                Map<String,Object> returnMap = PostUtil.sendPost("",postUrl, JSON.toJSONString(jsonObject));
                                if ("200".equals( StringUtils.getStringValue(returnMap.get("status")))){
                                    Object responseObject = returnMap.get("response");
                                    JSONObject response = JSONObject.parseObject(responseObject.toString());
                                    Integer code = response.getInteger("code");
                                    String message = response.getString("message");
                                    //7)根据第6）的返回值处理对应图纸。
                                    //如果第6）的返回值为0，则删除当前文件夹所有文件。
                                    //如果第6）的返回值不为0，则将当前文件夹拷贝到“错误图纸目录变量”中。 。{"code":1,"message":"接收【下发套料图】套料图解析正在处理中，不能再次启动"}
                                    if (code==0){
                                        //状态码 0表示“完成接收处理，等待解析”，
                                        // 1表示“套料图解析正在处理中，
                                        // 不能再次启动”，其它数字表示处理出错。具体错误信息请参考message属性内容。
                                        FileUtil.deleteDirectory(F);
                                        String logMsg = "完成调用“下发套料图”接口,接口返回处理成功";
                                        log.info(logService.formatMap(logMsg, "TZJX",  JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap), keyMap));

                                        log.debug(logService.formatMap("定时扫描图纸导入成功--删除临时图纸目录", "TZJX", JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap),keyMap));
                                    }else if (code==1){
                                        //{"code":1,"message":"接收【下发套料图】套料图解析正在处理中，不能再次启动"}
                                        String logMsg = "完成调用“下发套料图”接口,接口返回处理成功";
                                        log.info(logService.formatMap(logMsg, "TZJX",  JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap)+JSON.toJSONString(returnMap), keyMap));

                                        FileUtil.deleteDirectory(F);
                                        log.debug(logService.formatMap("定时扫描图纸导入成功--删除临时图纸目录", "TZJX", JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap),keyMap));
                                    }else {
                                        keyMap.put("ERROR",message);
                                        String logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                                        log.error(logService.formatMap(logMsg, "TZJX", JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap), keyMap));
                                        FileUtil.fileCopy(F,errorFiles);
                                        FileUtil.deleteDirectory(F);
                                        log.error(logService.formatMap("定时扫描图纸导入失败原因："+message+",移动图纸到错误目录", "TZJX", JSON.toJSONString(jsonObject),keyMap));
                                    }
                                }else {
                                    String logMsg = "完成调用“下发套料图”接口,接口返回处理错误";
                                    log.error(logService.formatMap(logMsg, "TZJX", JSON.toJSONString(jsonObject)+JSON.toJSONString(returnMap), keyMap));

                                }
                            } catch (Exception e) {
                                File file1 = new File(errorPath + F.getName());
                                FileUtil.fileCopy(F,file1);
                                FileUtil.deleteDirectory(F);
                                LinkedHashMap<String, Object> map = new LinkedHashMap<>();
                                map.put("ERROR",StringUtils.getExceptionInfo(e));
                                map.put("fileName",F.getName());
                                log.error(logService.formatMap("定时扫描图纸导入处理异常", "TZJX", null,map));

                            }
                        }
                    }
                }
            }

        } finally {
            setIsRunning(false);
        }
    }


}
