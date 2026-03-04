package com.tjpd.sortingMatching.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.synxfj.vision.SynxfjRobotFinishSortingVisionSenderService;
import com.tjpd.extension.synxfj.vision.SynxfjRobotSortingVisionSenderService;
import com.tjpd.extension.synxfj.vision.SynxfjTrussStationVisionSenderService;
import com.tjpd.extension.tzfj.vsion.TZCodingVisionSenderService;
import com.tjpd.extension.tzfj.vsion.TZRobotPalletVisionSenderService;
import com.tjpd.extension.tzfj.vsion.TZRobotSortingVisionSenderService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 默认视觉报文发送器实现类
 *
 * @author zhangyong
 * @date 2023/10/10 10:44
 */
@Service("DefaultVisionSenderService")
public class DefaultVisionSenderService  {
    protected final static Logger log = LoggerFactory.getLogger(DefaultVisionSenderService.class);
    private LogService logService = new LogService();
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TZRobotSortingVisionSenderService tzRobotSortingVisionSenderService;
    @Autowired
    private TZRobotPalletVisionSenderService tzRobotPalletVisionSenderService;
    @Autowired
    private SynxfjTrussStationVisionSenderService synxfjTrussStationVisionSender;
    @Autowired
    private SynxfjRobotSortingVisionSenderService synxfjRobotSortingVisionSenderService;
    @Autowired
    private SynxfjRobotFinishSortingVisionSenderService synxfjRobotFinishSortingVisionSenderService;
    @Autowired
    private SynxfjTrussStationVisionSenderService synxfjTrussStationVisionSenderService;
    @Autowired
    private TZCodingVisionSenderService tzCodingVisionSenderService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private CasingPartService casingPartService;

    //全局声明“共享根目录Map”。Map<String 共享根目录,Boolean 是否能访问> isCanInterviewMap
    public static Map<String,Boolean> isCanInterviewMap = new LinkedHashMap<>();
    /**
     * 更新钢板就位报文文件名
     *
     * @param isVirtualSteelPlate 是否虚拟钢板
     * @param steel_no            钢板编号
     * @param leftfilename        左侧任务清单文件名称
     * @param rightfilename       右侧任务清单文件名称
     * @date 2023-10-11
     * @auth zhangyong
     */
    public void updateStartSoringFilename(boolean isVirtualSteelPlate, String steel_no, String leftfilename, String rightfilename) {
        //(1)申明任务清单文件名称变量并赋值。
        // 如果入参的“左侧任务清单文件名称”和“右侧任务清单文件名称”都不为空，则“左侧任务清单文件名称”+“，”+“右侧任务清单文件名称”拼接赋值给变量
        String fileName = "";
        if (StringUtils.isNotEmpty(leftfilename)) {
            fileName = leftfilename;
        }
        if (StringUtils.isNotEmpty(rightfilename)) {
            if (StringUtils.isNotEmpty(leftfilename)) {
                fileName += "," + rightfilename;
            } else {
                fileName = rightfilename;
            }
        }

        if (isVirtualSteelPlate) {
            //(2)如果入参“是否虚拟钢板”为1（是），
            // 则更新主键id为入参“钢板编号”数据，将“虚拟托盘基础信息表”中的“钢板就位报文文件名”字段为“任务清单文件名称变量”。
            virtualPalletsService.updateStartSortingFilenameById(steel_no, fileName);
        } else {
            //(3)如果入参“是否虚拟钢板”为0（否），
            // 则更新任务编号为入参“钢板编号”数据，将“生产任务表”中的“钢板就位报文文件名”字段为“任务清单文件名称变量”。
            receiveTaskService.updateStartSortingFilenameByTaskNo(steel_no, fileName);
        }

    }

    public Map<String, Object> steelReady(Station station3, JSONObject content, String fileName, String localImagePath)  {
        String parentId = station3.getParentId();
        Station stationByNo = virtualPalletsService.getStationByNo(parentId);
        String visionSenderName = stationByNo.getVisionSenderBeanName();
        if ("TZRobotSortingVisionSenderService".equals(visionSenderName)) {
            return tzRobotSortingVisionSenderService.steelReady(station3, content, fileName, localImagePath);
        } else if ("SynxfjRobotSortingVisionSenderService".equals(visionSenderName)) {
            return synxfjRobotSortingVisionSenderService.steelReady(station3, content, fileName, localImagePath);
        } else {
            return null;
        }
    }

    public Map<String, Object> returnPart(Station station3, JSONObject content, String fileName, String localImagePath, Map<String, Object> keyFieldsMap) {
        //(1)	获取“视觉报文共享文件夹根目录”。从上面获取的三级工位实体中获取“视觉报文共享文件夹根目录”。
        String visionShareFolder = station3.getVisionShareFolder();
        //(2)	发送路径。“视觉报文共享文件夹根目录”+三级工位简称。
        String sendPath = visionShareFolder + station3.getStationName();
        //(3)	获取二级工位实体。根据三级工位获取二级工位实体。
        String parentId = station3.getParentId();
        Station stationByNo = virtualPalletsService.getStationByNo(parentId);
        String visionSenderName = stationByNo.getVisionSenderBeanName();
        if ("TZRobotSortingVisionSenderService".equals(visionSenderName)) {
            return tzRobotSortingVisionSenderService.returnPart(station3, content, fileName, localImagePath, keyFieldsMap);
        } else if ("SynxfjRobotSortingVisionSenderService".equals(visionSenderName)) {
            return synxfjRobotSortingVisionSenderService.returnPart(station3, content, fileName, localImagePath, keyFieldsMap);
        } else if ("SynxfjTrussStationVisionSenderService".equals(visionSenderName)) {
            return synxfjTrussStationVisionSender.returnPart(station3, content, fileName, localImagePath, keyFieldsMap);
        } else {
            //(6)	发送图片和报文
            //发送的JSON报文的文件名与图片一致，都由入参获取。
            //①　发送图片，将入参本地图片路径拷贝到发送路径下。如果图片拷贝失败，提示错误日志，将发送JSON内容存入到异常重发表。
            //②　如果图片发送成功，将报文内容发送到发送路径下。如果json报文发送失败提示错误日志，将发送JSON内容存入到异常重发表。
            String imageFileName = "";
            if (fileName.contains(".json")){
                imageFileName = fileName.substring(0, fileName.lastIndexOf(".json"));
            }else {
                imageFileName = fileName;
            }
            String logStation = "XTJK";
            if (station3 != null){
                logStation = station3.getStationNoL1();
            }
            String interfaceUrl = stationService.getInterfaceUrl("2102");
            boolean isCopyImage = returnPartService.copeImageFile(localImagePath, sendPath, imageFileName);
            if (isCopyImage){
                File file = new File(visionShareFolder + fileName);
                try {
                    FileUtils.writeStringToFile(file, JSON.toJSONString(content), "UTF-8");
                } catch (Exception e) {
                    log.error(logService.formatMap("文件保存失败！",logStation,JSON.toJSONString(content),keyFieldsMap));
                    sendFailureMessagesService.addFailuerMessage(21,JSON.toJSONString(content),new Date(),interfaceUrl,"2102",1,0,null,null,logStation,keyFieldsMap);
                    throw new RuntimeException(e);
                }
            }else {
                log.error(logService.formatMap("图片拷贝失败！",logStation,JSON.toJSONString(content),keyFieldsMap));
                sendFailureMessagesService.addFailuerMessage(21,JSON.toJSONString(content),new Date(),interfaceUrl,"2102",1,0,null,null,logStation,keyFieldsMap);
            }
            return null;
        }
    }

    public Integer sendTemplate(Station station3, JSONObject content, String fileName, String localImagePath) {
        String systemCode = virtualPalletsService.getParam("sys_code");

        String parentId = station3.getParentId();
        Station stationByNo = virtualPalletsService.getStationByNo(parentId);
        String visionSenderName = stationByNo.getVisionSenderBeanName();
        // if ("TZRobotSortingVisionSenderService".equals(visionSenderName)){
        if (systemCode.equals("tz_fj")) {
            // return tzRobotSortingVisionSenderService.sendTemplate(station3,content,fileName,localImagePath);
            return tzRobotPalletVisionSenderService.sendTemplate(station3, content, fileName, localImagePath);
        } else if ("SynxfjRobotSortingVisionSenderService".equals(visionSenderName)) {
            return synxfjRobotSortingVisionSenderService.sendTemplate(station3, content, fileName, localImagePath);
        } else {
            return null;
        }
    }

    public Map<String, Object> finishSorting(Station station3, JSONObject content, String fileName, String localImagePath, Map<String, Object> keyFieldsMap) {
        String parentId = station3.getParentId();
        Station stationByNo = virtualPalletsService.getStationByNo(parentId);
        String visionSenderName = stationByNo.getVisionSenderBeanName();
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        if (StringUtils.isEmpty(visionSenderName)) {
            linkedHashMap.put("mark", "1");
            return linkedHashMap;
        } else {
            if ("SynxfjRobotSortingVisionSenderService".equals(visionSenderName)) {
                Map<String, Object> stringObjectMap = synxfjRobotFinishSortingVisionSenderService.finishSorting(station3, content, fileName, localImagePath, keyFieldsMap);
                return stringObjectMap;
            } else if ("SynxfjTrussStationVisionSenderService".equals(visionSenderName)) {
                Map<String, Object> stringObjectMap = synxfjTrussStationVisionSenderService.finishSorting(station3, content, fileName, localImagePath, keyFieldsMap);
                return stringObjectMap;
            }else if ("TZCodingVisionSenderService".equals(visionSenderName)) {
                Map<String, Object> stringObjectMap = tzCodingVisionSenderService.finishSorting(station3, content, fileName, localImagePath, keyFieldsMap);
                return stringObjectMap;
            }  else {
                linkedHashMap.put("mark", "2");
                return linkedHashMap;
            }
        }

    }
    /**
     * ====20240819以下设计修改====
     */

    /**
     * 9.29.2.1.获取报文发送器Bean静态方法
     * 方法名称：getSender
     * 修饰符：static
     * 输入参数：
     * bean名称：String beanName
     * beamClass：class beanClass
     * 返回值：VisionSender
     * 功能概要设计：
     * (1)如果入参的“beanName”不为空，则返回getBeanByName(入参beanName)。
     * (2)如果入参的“beanClass”不为空，则返回getBean(入参beanClass)。
     */
    public static DefaultVisionSenderService getSender(String beanName, Class beanClass) {
        if (StringUtils.isNotEmpty(beanName)) {
            return BeanUtil.getBeanByName(beanName);
        }
        beanName = beanClass.getSimpleName();
        return (DefaultVisionSenderService)  BeanUtil.getBeanByName(beanName);

    }
    /**
     * 9.29.2.2.方法名称：send
     * 输入参数：
     * 三级工位实体：Station station3
     * 目标目录：String destDir  只有发送模板此参数为必传
     * json文件名称：String  jsonFileName
     * json文件内容：JSONObject  jsonContent
     * 原始图片路径：String srcImageFileName
     * 返回值：无
     */

    public OperationResult send(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String srcImageFileName, String business_key, Map<String, Object> keyFieldsMap) {
        return new OperationResult(0,"成功");
    }

    /**
     * 9.29.2.3.
     * 方法名称：send
     * 输入参数：
     * 三级工位实体：Station station3
     * 目标目录：String  destDir
     * json文件名称：String  jsonFileName
     * json文件内容：JSONObject  jsonContent
     * 返回值：无
     */
    public OperationResult send(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String business_key, Map<String, Object> keyFieldsMap) {
        return new OperationResult(0,"成功");
    }

    /**
     * 9.29.2.4.
     * (3)方法名称：resend
     * 输入参数：
     * 发送失败报文记录实体：SendFailureMessages sendFailureMessages
     * 数据接口参数实体：DataInterfaceParam dataInterfaceParam
     * 返回值：“OperationResult”对象
     */
    public OperationResult resend( SendFailureMessages sendFailureMessages, DataInterfaceParam dataInterfaceParam) throws Exception{
        //(1)验证“目标目录”是否能访问。调用“判断共享目录是否存在”，入参为“目标目录”，如果返回值为“false”,则执行以下逻辑：
        String pendingUrlAll = sendFailureMessages.getPending_url();
        String pendingUrl = "";
        //路径是文件的全路径 结尾是 .json 或者 .bmp这类的图 需要截取掉文件名 留文件夹路径
        //
        String pendingContent = sendFailureMessages.getPending_content();
        JSONObject json = JSON.parseObject(pendingContent);
        String fileName = "";
        if (pendingUrlAll.contains(".")) {
            pendingUrl = pendingUrlAll.substring(0, pendingUrlAll.lastIndexOf("\\") + 1);
            fileName = pendingUrlAll.substring(pendingUrlAll.lastIndexOf("\\") + 1);
        }else{
            pendingUrl = pendingUrlAll;
        }
        //(2)获取“原始图片路径”。
        String drawingPath = standardPartsService.getParam("drawing_dir") + File.separator;
            //①　获取“数据接口编号”，从入参的“发送失败报文记录实体”中获取“数据接口编号”属性值。
        String interfaceId = sendFailureMessages.getInterface_id();
            //②　获取“待发送内容JSONObject”，从入参的“发送失败报文记录实体”中获取“待发送内容”属性值，将字符串转成JSONObject对象。
            //③　如果“数据接口编号”为“2102”，表示“分拣系统返回钢板的工件信息的数据接口”，则执行以下逻辑：
        String localImagePath = "";
        if ("2102".equals(interfaceId)) {
            //获取套料图型号。从“待发送内容JSONObject”获取“data”属性下的“steel”下的“model”属性值为套料图型号。
            String model = json.getJSONObject("data").getJSONObject("steel").getString("model");
            //获取工件序号。从“待发送内容JSONObject”获取“data”属性下的“part_info”下的“sort_no”属性值为工件序号。
            int sortNo = json.getJSONObject("data").getJSONObject("part_info").getIntValue("sort_no");
            //根据套料图型号和工件序号从“套料图工件表”获取工件的原始图片路径
            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(model, sortNo);
            if (casingPart != null) {
                localImagePath = casingPart.getImage_path();
            }

        }
            //④　如果“数据接口编号”为“2104”，表示“发送工件匹配模板”，则执行以下逻辑：
        if ("2104".equals(interfaceId)) {
            String part_model = json.getJSONObject("data").getJSONObject("part_info").getString("part_model");
            //获取工件型号。从“待发送内容JSONObject”获取“data”属性下的“part_info”下的“part_model”属性值为工件型号。
            //根据工件型号从“标准工件表”获取工件的原始图片路径
            StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
            if (standardParts != null) {
                localImagePath = standardParts.getImage_path();
            }
        }

        localImagePath =localImagePath.replace("/","\\");
        String imagePath = drawingPath.substring(0,drawingPath.length()-1) + localImagePath;
        boolean checkImagePath = checkShareDir(imagePath);
        if (!checkImagePath) {
            return new OperationResult(3, "图片发送失败，原始图片路径{"+imagePath+"}不存在！");
        }


        String[] rootSplit = pendingUrl.split("\\\\");
        String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";

        boolean checkShareDir = checkShareDir(rootPath);
        if (!checkShareDir) {
            //①　给OperationResult对象添加“code”属性值为“2”，“message”属性值为“共享目录连接不通”。
            //②　返回OperationResult对象，结束处理。
            return new OperationResult(2, "共享目录连接不通");
        }
        //(2)如果入参的“原始图片路径”不为空，则调用“发送图片”方法，用try catch 包裹，如果被catch 捕获,则执行以下逻辑：
        boolean writeImageFile = false;
        if (!StringUtils.isEmpty(localImagePath)) {
            try {
                writeImageFile = writeImageFile(imagePath, pendingUrl, fileName);
            }catch (Exception e){
                //①　给OperationResult对象添加“code”属性值为“3”，“message”属性值为“图片发送失败”，“exceptionMessage”属性值为抛出异常的{error message}。
                //②　返回OperationResult对象，结束处理。
                return new OperationResult(3, "图片发送失败");
            }
        }else {
            writeImageFile = true;
        }

        //(3)发送json文件。调用“发送JSON文件”，用try catch 包裹，如果被catch 捕获,则执行以下逻辑：
        boolean writeJSONFile = false;
        try {
            String jsonName = "";
            if (fileName.contains(".")){
                jsonName = fileName.substring(0,fileName.lastIndexOf("."))+".json";
            }
            writeJSONFile= writeJSONFile(pendingUrl, jsonName, json);
        }catch (Exception e){
            //①　给OperationResult对象添加“code”属性值为“4”，“message”属性值为“json文件发送失败”，“exceptionMessage”属性值为抛出异常的{error message}。
            //②　返回OperationResult对象，结束处理。
            return new OperationResult(4, "json文件发送失败");
        }

        if (writeJSONFile&&writeImageFile) {
            //(4)如果发送json文件的返回值为“true”，则执行以下逻辑：
            //①　给OperationResult对象添加“code”属性值为“0”，“message”属性值为“成功”。
            //②　返回OperationResult对象
            return new OperationResult(0, "成功");
        }else {
            if (!writeJSONFile){
                return new OperationResult(4, "json文件发送失败");
            }
            return new OperationResult(3, "图片发送失败");
        }
    }


    /**
     *9.29.2.5.转换Json文件内容的方法
     * 方法名称：convertJsonContent(参数)throw Exception
     * 修饰符：protected
     * 输入参数：
     * json文件内容：JSONObject jsonConten
     */
    protected JSONObject convertJsonContent(JSONObject jsonContent) {
        /**
         * 默认实现类，不对入参进行任何处理，直接用一条语句“return null;”。
         * 假如发送报文不是内核标准格式，则创建一个外挂扩展发送子类，继承相应的内核子类，在该外挂类中实现convertJsonContent()转换函数。
         */
        return null;
    }



    /**
     * 9.29.1.6.写报文和图片文件的方法
     * 方法名称：writeFile(参数)throw
     * 修饰符：protected
     * 输入参数：
     * 三级工位实体：Station station3
     * 目标目录：String destDir
     * json文件名称：String  jsonFileName
     * json文件内容：JSONObject  jsonContent
     * 原始图片路径：String srcImageFileName
     * 数据接口实体:DataInterfaceParam dataInterfaceParam
     * 返回值：OperationResult
     */
    protected OperationResult writeFile(Station station3, String destDir, String jsonFileName, JSONObject jsonContent, String srcImageFileName, DataInterfaceParam dataInterfaceParam, Map<String, Object> keyFieldsMap, String business_key) {
        //(1)实例化OperationResult对象。
        OperationResult operationResult = new OperationResult();
        //(2)处理入参“目标目录”。
        // 如果入参“目标目录”为空
        // 则替换入参“三级工位实体”的“视觉报文共享文件夹根目录”属性中的“{STATION_SHORT_NAME3}”为入参“三级工位实体”的“三级工位简称”属性，
        // 并赋值给入参“目标目录”。
        if (StringUtils.isEmpty(destDir)) {
            String visionShareFolder = station3.getVisionShareFolder();
            if (visionShareFolder.contains("{STATION_SHORT_NAME3}")){
                destDir = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName() );
            }else {
                destDir = visionShareFolder;
            }

        }
        if (destDir.contains("{STATION_SHORT_NAME3}")){
            destDir = destDir.replace("{STATION_SHORT_NAME3}", station3.getStationShortName() );
        }
        //(3)获取“当前目标目录根目录”。获取入参“目标目录”的上一级目录，即为当前目标目录根目录。
        String[] rootSplit = destDir.split("\\\\");
        String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
        String logStation = station3.getStationNoL1();
        //(4)验证“目标目录”是否能访问。
            //1)声明“是否已经访问过根目录”。默认false。
        boolean isVisitedRootDir = false;
            //2)声明并获取“当前根目录是否可以访问”，Boolean flag = false。
        boolean flag = false;
            //3)获取Map中的数据值。将“当前目标目录根目录”作为key，从“共享根目录Map”中获取Map中的数据。
        Boolean aBoolean = isCanInterviewMap.get(rootPath);
        //4)如果Map中的数据值为空(null)，
        if (aBoolean == null){
            // 则首先调用“判断共享目录是否存在”，入参为“目标目录”。
            flag = checkShareDir(rootPath);
            // 将“当前目标目录根目录”添加到“共享根目录Map”中，值为调用返回值，其次根据返回值给“当前根目录是否可以访问”赋值。
            isCanInterviewMap.put(rootPath,flag);
        }else {
            //5)如果Map中的数据值不为空，则首先将获取Map数据值赋值给“当前根目录是否可以访问”变量，其次给“是否已经访问过根目录”赋值为true。
            flag = aBoolean;
            isVisitedRootDir = true;
        }
        log.debug(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】是否记录错误日志：共享目录是否能访问状态："+flag+"共享目录是否已经访问过状态："+isVisitedRootDir,logStation, null,null));

        // 调用“判断共享目录是否存在”，入参为“目标目录”，如果返回值为“false”,则执行以下逻辑：
        if (!flag) {
            //①　是否已经访问过根目录”为“fasle”，则记录错误日志“向视觉子系统发送【{入参“数据接口实体”的数据接口名称}】发送失败”，
            // 记录错误关键字“共享目录连接不通，共享目录为{目标目录}。请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的帐户凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。”
            keyFieldsMap.put("ERROR","共享目录连接不通，共享目录为{"+destDir+"}。请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的帐户凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。");
            //②　调用“新增发送失败报文记录的方法”。入参为：“数据接口实体”、目标目录+json文件名称和json文件内容。
            addFailedRecord(destDir, jsonContent, jsonFileName, srcImageFileName, dataInterfaceParam,logStation,business_key,keyFieldsMap);

            String requestData = JSON.toJSONString(jsonContent, SerializerFeature.WriteMapNullValue);
            if (!isVisitedRootDir){
                log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStation, requestData,keyFieldsMap));

            }
            //③　给OperationResult对象添加“code”属性值为“2”，“message”属性值为“共享目录连接不通”。
            operationResult.setCode(2);
            operationResult.setMessage("共享目录连接不通");
            //④　返回OperationResult对象，结束处理。
            return operationResult;
        }
        //(4)如果入参的“原始图片路径”不为空，则调用“发送图片”方法，用try catch 包裹，如果被catch 捕获,则执行以下逻辑：
            //①　记录错误日志“向视觉子系统发送【{入参“数据接口实体”的数据接口名称}】发送失败”，
            // 记录错误关键字“发送图片失败，{error message}，共享目录为{发送路径}，文件名为{原始图片路径}。
            // 请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。”
        if (!StringUtils.isEmpty(srcImageFileName)) {
            //srcImageFileName
            // srcImageFileName 是这种 D:\website\drawings/parts/GJ1171/GJ1171.png 这种格式 截取GJ1171.png 取出 .png这种后缀格式
            String fileName = srcImageFileName.substring(srcImageFileName.lastIndexOf("/") + 1);
            String[] split = fileName.split("\\.");
            String[] jsonSplit = jsonFileName.split("\\.");
            String image_name = "";
            if (split.length > 1 && jsonSplit.length >1){
//                image_name = jsonSplit[0]+"."+split[1];
                image_name = jsonSplit[0]+"."+split[split.length-1];
            }
            try {
                //原始图片路径截取 文件名称
                boolean writeImageFile = writeImageFile(srcImageFileName, destDir, image_name);
                if (!writeImageFile){
                    keyFieldsMap.put("ERROR","发送图片失败，共享目录为{"+destDir+"}，文件名为{"+fileName+"}。\\r\\n " +
                            "请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。");

                    //②　调用“新增发送失败报文记录的方法”。入参为：“数据接口实体”、目标目录+json文件名称和json文件内容。
                    addFailedRecord(destDir, jsonContent, jsonFileName, srcImageFileName, dataInterfaceParam,logStation,business_key,keyFieldsMap);

                    log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStation, keyFieldsMap));
                    //③　给OperationResult对象添加“code”属性值为“3”，“message”属性值为“图片发送失败”。
                    operationResult.setCode(3);
                    operationResult.setMessage("图片发送失败");
                    //④　返回OperationResult对象，结束处理。
                    return operationResult;
                }
            } catch (Exception e){
                String exceptionInfo = StringUtils.getExceptionInfo(e);
                keyFieldsMap.put("ERROR","发送图片失败，{"+exceptionInfo+"}，共享目录为{"+destDir+"}，文件名为{"+fileName+"}。\\r\\n " +
                        "请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。");

                //②　调用“新增发送失败报文记录的方法”。入参为：“数据接口实体”、目标目录+json文件名称和json文件内容。
                addFailedRecord(destDir, jsonContent, jsonFileName, srcImageFileName, dataInterfaceParam,logStation,business_key,keyFieldsMap);

                log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStation, keyFieldsMap));
                //③　给OperationResult对象添加“code”属性值为“3”，“message”属性值为“图片发送失败”。
                operationResult.setCode(3);
                operationResult.setMessage("图片发送失败");
                //④　返回OperationResult对象，结束处理。
                return operationResult;
            }

        }
        //(5)发送json文件。调用“发送JSON文件”，用try catch 包裹，如果被catch 捕获,则执行以下逻辑：
        try {
            boolean writeJSONFile = writeJSONFile(destDir, jsonFileName, jsonContent);
            if (!writeJSONFile){
                keyFieldsMap.put("ERROR","发送json文件失败，共享目录为{"+destDir+"}，文件名为{"+jsonFileName+"}。\\r\\n " +
                        "请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。");
                addFailedRecord(destDir, jsonContent, jsonFileName, srcImageFileName, dataInterfaceParam,logStation,business_key,keyFieldsMap);
                log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStation, keyFieldsMap));
                //③　给OperationResult对象添加“code”属性值为“4”，“message”属性值为“json文件发送失败”。
                operationResult.setCode(4);
                operationResult.setMessage("json文件发送失败");
                //④　返回OperationResult对象，结束处理。
            }else {
                operationResult.setCode(0);
                operationResult.setMessage("成功");
                keyFieldsMap.remove("ERROR");
                keyFieldsMap.remove("error");
                //④　返回OperationResult对象，结束处理。
            }
            return operationResult;
        } catch (Exception e){
            //①　记录错误日志“向视觉子系统发送【{入参“数据接口实体”的数据接口名称}】发送失败”，
            // 记录错误关键字“发送JSON文件失败，{error message}，共享目录为{发送路径}，文件名为{json文件名称}。
            // 请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。”
            String exceptionInfo = StringUtils.getExceptionInfo(e);
            keyFieldsMap.put("ERROR","发送json文件失败，{"+exceptionInfo+"}，共享目录为{"+destDir+"}，文件名为{"+jsonFileName+"}。\\r\\n " +
                    "请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。");

            //②　调用“新增发送失败报文记录的方法”。入参为：“数据接口实体”、目标目录+json文件名称和json文件内容。
            addFailedRecord(destDir, jsonContent, jsonFileName, srcImageFileName, dataInterfaceParam,logStation,business_key,keyFieldsMap);

            log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStation, keyFieldsMap));
            //③　给OperationResult对象添加“code”属性值为“4”，“message”属性值为“json文件发送失败”。
            operationResult.setCode(4);
            operationResult.setMessage("json文件发送失败");
            //④　返回OperationResult对象，结束处理。
            return operationResult;
        }
        //(6)返回OperationResult对象。
    }

    /**
     * 9.29.2.7.处理结果类
     * 类名称：OperationResult
     * 实现方式：protected 内部类
     * 属性：
     * int code;
     * String message;
     * code和message对应关系表如下：
     * code	message
     * 0	成功
     * 1	失败
     * 2	共享目录连接不通
     * 3	图片发送失败
     * 4	json文件发送失败
     */
    public static class OperationResult {
        int code;
        String message;
        Object response;

        public OperationResult(int code, String message, Object response) {
            this.code = code;
            this.message = message;
            this.response = response;
        }

        public OperationResult(int code, String message) {
            this.code = code;
            this.message = message;
            this.response = "";
        }

        public OperationResult() {

        }

        // Getter 和 Setter 方法
        public int getCode() {
            return code;
        }

        public void setCode(int code) {
            this.code = code;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public Object getResponse() {
            return response;
        }

        public void setResponse(Object response) {
            this.response = response;
        }
    }

    /**
     * 9.29.2.8.判断共享目录是否存在
     * 方法名：checkShareDir
     * 修饰符：protected
     * 输入参数：
     * 目标目录：String destDir
     * 返回值：true/false
     */
    public boolean checkShareDir(String destDir) {
        /**
         * 验证入参存不存在就行了，入参为共享目录，或者原图片路径
         */
        File file = new File(destDir);
        return file.exists();
    }
    /**
     * 9.29.2.9.发送图片
     * 方法名：writeImageFile
     * 输入参数：
     * 本地图片路径：String image_path
     * 需发送图片路径：String sharePath
     * 需发送图片名称：String fileName
     * 返回值：true/false
     */
    protected boolean writeImageFile(String image_path, String sharePath, String fileName) throws Exception{
        boolean flag = false;
        if (org.apache.commons.lang3.StringUtils.isNotEmpty(image_path)) {// 判断图片路径是否为空
            if (!sharePath.endsWith("\\")) {
                sharePath = sharePath + "\\";
            }
            File fileSource = new File(image_path);
            if (fileSource.exists()) {// 判断源文件是否存在
                File fileAimsPath = new File(sharePath);
                if (!fileAimsPath.exists()) {// 判断目标文件路径是否存在，如果不存在创建目标文件路径
                    fileAimsPath.mkdirs();
                }
                File fileAims = new File(sharePath + fileName);
                flag = _copy(fileSource, fileAims);// 从源文件拷贝到目标文件

            }

        }
        return flag;
    }
    private boolean _copy(File source, File target) throws Exception{
        boolean mark = true;
        InputStream fis = null;
        OutputStream fos = null;
        try {
            fis = new BufferedInputStream(new FileInputStream(source));
            File file = target.getParentFile();
            file.mkdirs();
            fos = new BufferedOutputStream(new FileOutputStream(target));
            byte[] buf = new byte[4096];
            int i;
            while ((i = fis.read(buf)) != -1) {
                fos.write(buf, 0, i);
            }
        } catch (Exception e) {
            mark = false;
        } finally {
            try {
                if (fis != null) {
                    fis.close();
                }
                if (fos != null) {
                    fos.close();
                }
            } catch (IOException e) {
                mark = false;
            }
        }
        return mark;
    }

    /**
     * 9.29.2.10.发送JSON文件
     * 方法名：writeJSONFile
     * 输入参数：
     * 需发送文件路径：String sharePath
     * 文件名称：String fileName
     * 需发送文件内容：String writeJson
     * 返回值：true/false
     */
    protected boolean writeJSONFile(String sharePath, String fileName, JSONObject writeJson) throws Exception{
        JSONObject newJson = this.convertJsonContent(writeJson);
        if(newJson != null) writeJson= newJson;
        File filePath = new File(sharePath);
        if (!filePath.exists()) {// 判断共享路径是否存在，如果不存在创建文件路径
            filePath.mkdirs();
        }
        if (!sharePath.endsWith("\\")) {
            sharePath = sharePath + "\\";
        }
        File file = new File(sharePath + fileName);
        String str = JSON.toJSONString(writeJson, SerializerFeature.WriteMapNullValue, SerializerFeature.QuoteFieldNames);
        FileUtils.writeStringToFile(file, str, "UTF-8");
        return true;
    }

    /**
     * 9.29.2.11.新增发送失败报文记录的方法
     * 方法名称：addFailedRecord
     * 输入参数：
     * 目标目录：String destDir
     * 发送内容（json文件内容）：JSONObject  pendingContent
     * json文件名称：String  jsonFileName
     * 原始图片路径：String srcImageFileName
     * 数据接口实体：DataInterfaceParam dataInter
     * 返回值：无
     */
    protected void addFailedRecord(String destDir, JSONObject pendingContent, String jsonFileName, String srcImageFileName, DataInterfaceParam dataInter,String stationNo,String business_key,Map<String, Object> keyFieldsMap) {
        //如果“数据接口实体”中的“重试次数”为0，退出处理。
        if (dataInter.getRetryTimes() == 0) {
            return;
        }
        boolean endsWith = destDir.endsWith("\\");
        if (endsWith){
            destDir = destDir.substring(0,destDir.length()-1);
        }



        String sendTo = "";
        //发送到地址：如果“原始图片路径”不为空，则为“目标目录”+“\\”+“原始图片路径”。否则为“目标目录”+“\\”+“json文件名称”。
        boolean notEmpty = StringUtils.isNotEmpty(srcImageFileName);
        if (notEmpty){
            String fileName = srcImageFileName.substring(srcImageFileName.lastIndexOf("/") + 1);
            String[] split = fileName.split("\\.");
            String[] jsonSplit = jsonFileName.split("\\.");
            String image_name = "";
            if (split.length > 1 && jsonSplit.length >1){
                image_name = jsonSplit[0]+"."+split[1];
            }
            sendTo = destDir+"\\"+image_name;
        }else {
            sendTo = destDir + "\\" + jsonFileName;
        }
        //根据入参的“数据接口实体”、“发送到地址”和“发送内容”，组织数据插入到“发送失败报文记录表”。
        String id = UUIDGenerator.getUUID();
        SendFailureMessages sendFailureMessages = new SendFailureMessages();
        sendFailureMessages.setId(id);
        sendFailureMessages.setSend_to_system(21);
        String interId = dataInter.getId();
        sendFailureMessages.setInterface_id(interId);
        sendFailureMessages.setPending_content(pendingContent.toJSONString());
        sendFailureMessages.setPending_url(sendTo);
        sendFailureMessages.setNeed_send(1);
        sendFailureMessages.setFirst_sent_time(new Date());
        sendFailureMessages.setSent_times(0);
        sendFailureMessages.setLast_sent_time(new Date());
        sendFailureMessages.setStation_no1(stationNo);
        sendFailureMessages.setBusiness_key(business_key);
        String ACTION_RESEND_URL = StringUtils.getStringValue(keyFieldsMap.get("ACTION_RESEND_URL"));
        if(StringUtils.isNotEmpty(ACTION_RESEND_URL)){
            ACTION_RESEND_URL = ACTION_RESEND_URL.replace("sendVisionFiles.do","sendVisionFiles/"+id+".do");
            keyFieldsMap.put("ACTION_RESEND_URL",ACTION_RESEND_URL);
        }
        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
        String devUrl = dataInter.getDevUrl();
        String prodUrl = dataInter.getProdUrl();
        String productionEnvironment = stationService.getParam("production_environment");
        if ("2104".equals(interId)){
//            if ("0".equals(productionEnvironment)){
//                sendFailureMessages.setTrigger_interface_id(devUrl);
//            }else {
//                sendFailureMessages.setTrigger_interface_id(prodUrl);
//            }
            sendFailureMessages.setTrigger_interface_id("startSorting");
        }


        sendFailureMessagesService.save(sendFailureMessages);
    }


    /**
     * 采用HTTP协议与视觉交互
     * @param interfaceId
     * @return
     */
    public OperationResult sendVisionReportPost(String interfaceId, String desDir,JSONObject jsonContent, Station station3,
                                                String business_key, Map<String, Object> keyFieldsMap) {

        OperationResult operationResult = new OperationResult();
        String logStationNo = station3.getStationNoL1();
//            targetFolder = url1 + "\\";//目标路径  给desDir 去掉最后的斜杠
        if (desDir.lastIndexOf("\\")!=-1){
            desDir = desDir.substring(0,desDir.lastIndexOf("\\"));
        }
        String interfaceData = stationService.getInterfaceData(interfaceId);
        DataInterfaceParam dataInterfaceParam = JSON.parseObject(interfaceData, DataInterfaceParam.class);
        try {

            String interfaceUrl = desDir + stationService.getInterfaceUrl(interfaceId);

            String localIPAndPort = PostUtil.getLocalIPAndPort();
            String ID = UUIDGenerator.getUUID();
            String clearURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
            jsonContent.put("RESEND_URL",interfaceUrl);
            jsonContent.put("CLEAR_URL",clearURL);

            String jsonContentStr = JSON.toJSONString(jsonContent, SerializerFeature.WriteMapNullValue);

            log.debug(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】开始请求,请求URL：【"
                    + interfaceUrl + "】",logStationNo, jsonContentStr,keyFieldsMap));
            Map<String,Object> returnMap = new HashMap<>();
            try{
                returnMap = PostUtil.sendPost(interfaceId,interfaceUrl,jsonContentStr);
            }catch (Exception e){
                returnMap.put("status","404");
            }


            String returnMapStr = JSON.toJSONString(returnMap, SerializerFeature.WriteMapNullValue);
            log.debug(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】完成,请求URL：【"
                    + interfaceUrl + "】",logStationNo, jsonContentStr + returnMapStr,keyFieldsMap));

            String status = (String)returnMap.get("status");
            if ("404".equals(status)) {
                keyFieldsMap.put("ERROR","HTTP连接不通，HTTP状态码：{"+status+"}");
                log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStationNo, jsonContentStr + returnMapStr,keyFieldsMap));
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setId(ID);
                sendFailureMessages.setSend_to_system(21);
                sendFailureMessages.setInterface_id(interfaceId);
                sendFailureMessages.setBusiness_key(business_key);
                sendFailureMessages.setPending_content(jsonContentStr);
                sendFailureMessages.setPending_url(interfaceUrl);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setFirst_sent_time(new Date());
                sendFailureMessages.setSent_times(0);
                sendFailureMessages.setLast_sent_time(new Date());
                if ("2104".equals(interfaceId)){
                    sendFailureMessages.setTrigger_interface_id("startSorting");
                }

                sendFailureMessages.setStation_no1(logStationNo);
                keyFieldsMap.remove("ERROR");
                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                sendFailureMessagesService.save(sendFailureMessages);
                log.debug(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败-存入异常重发表信息", logStationNo, JSON.toJSONString(sendFailureMessages), keyFieldsMap));
                operationResult.setCode(2);
                operationResult.setMessage("HTTP连接不通");
                return operationResult;
            }
            if (!"200".equals(status)){
                keyFieldsMap.put("ERROR","HTTP连接问题，HTTP状态码：{"+status+"}");
                log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStationNo, jsonContentStr + returnMapStr,keyFieldsMap));

                String responseStr = (String)returnMap.get("response");
                if(StringUtils.isNotEmpty(responseStr)){
                    JSONObject responseJson = JSON.parseObject(responseStr);
                    int responseResult = responseJson.getIntValue("response_result");
                    String responseData = responseJson.getString("response_data");
                    operationResult.setCode(responseResult);
                    operationResult.setMessage(responseData);
                    operationResult.setResponse(responseJson);
                }else{
                    operationResult.setCode(2);
                    operationResult.setMessage("HTTP连接问题");
                }
                return operationResult;
            }
            String responseStr = (String)returnMap.get("response");
            JSONObject responseJson = JSON.parseObject(responseStr);
            int responseResult = responseJson.getIntValue("response_result");
            String responseData = responseJson.getString("response_data");
            if (responseResult != 0) {
                keyFieldsMap.put("ERROR","视觉子系统响应代码为{"+responseResult+"}，响应信息为{"+responseData+"}");
                log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送失败",logStationNo, jsonContentStr + responseStr,keyFieldsMap));
            }
            operationResult.setCode(responseResult);
            operationResult.setMessage(responseData);
            operationResult.setResponse(responseJson);
            return operationResult;
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("向视觉子系统发送【"+dataInterfaceParam.getInterfaceName()+"】发送异常",logStationNo, null,keyFieldsMap));
            operationResult.setCode(4);
            operationResult.setMessage("发送异常");
            return operationResult;
        }
    }

    public String getImgUrl(String imgPath) {
        // 统一路径分隔符为 /
        String normalizedPath = imgPath.replace("\\", "/");

        // 生成时间戳
        long timestamp = System.currentTimeMillis();
        String monitorSuffix = stationService.getParam("monitor_center_url");
        // 判断路径类型并处理
        if (normalizedPath.contains("casings")) {
            return handleCasingsPartPath(monitorSuffix,normalizedPath, timestamp);
        } else if (normalizedPath.contains("parts")) {
            return handleStandardPartsPath(monitorSuffix,normalizedPath, timestamp);
        } else {
            return imgPath;
        }
    }

    private String handleCasingsPartPath(String monitorSuffix, String path, long timestamp) {
        try {
            //path路径示例：D:\website\drawings\/casings/J23BL062/11_80718007.png
            // 找到casings后面的部分
            int casingsIndex = path.indexOf("casings/");
            String afterCasings = path.substring(casingsIndex + 8); // 8是"casings/"的长度

            // 分割路径
            String[] casingAndpartArray = afterCasings.split("/");
            if (casingAndpartArray.length < 2) {
                throw new IllegalArgumentException("casings路径格式不正确：" + path);
            }

            String casingModel = casingAndpartArray[0]; // J23BL062
            String partFileName = casingAndpartArray[1]; // 11_80718007.png

            // 处理文件名：移除扩展名，分割下划线
            String nameWithoutExt = partFileName.substring(0, partFileName.lastIndexOf('.'));
            String[] partNameArray = nameWithoutExt.split("_");

            if (partNameArray.length < 2) {
                throw new IllegalArgumentException("casings文件名格式不正确：" + partFileName);
            }

            String sortNo = partNameArray[0]; // 11
            String partModel = partNameArray[1]; // 80718007

            // 组装URL
            return String.format("%s/iicp/cloud/image/21/%s/%s/%s?%d",
                    monitorSuffix,casingModel, sortNo, partModel, timestamp);

        } catch (Exception e) {
            throw new IllegalArgumentException("处理casings路径时出错：" + path, e);
        }
    }

    private String handleStandardPartsPath(String monitorSuffix, String path, long timestamp) {
        try {
            //path路径示例：D:\website\drawings/parts/GJ1171/GJ1171.png
            // 找到parts后面的部分
            int partsIndex = path.indexOf("parts/");
            String afterParts = path.substring(partsIndex + 6); // 6是"parts/"的长度

            // 分割路径
            String[] parts = afterParts.split("/");
            if (parts.length < 2) {
                throw new IllegalArgumentException("parts路径格式不正确：" + path);
            }

            String partModel = parts[0]; // GJ1171

            // 组装URL
            return String.format("%s/iicp/cloud/image/11/%s?%d",
                    monitorSuffix, partModel, timestamp);

        } catch (Exception e) {
            throw new IllegalArgumentException("处理parts路径时出错：" + path, e);
        }
    }
    public OperationResult resendForHttp( SendFailureMessages sendFailureMessages){
        OperationResult operationResult = new OperationResult();
        String interfaceId = sendFailureMessages.getInterface_id();
        String pending_url = sendFailureMessages.getPending_url();
        String pending_content = sendFailureMessages.getPending_content();
        Map<String, Object> returnMap = new HashMap<String, Object>();
        String logStationNo = StringUtils.isEmpty(sendFailureMessages.getStation_no1())?"XTJK":sendFailureMessages.getStation_no1();
        try {
            returnMap = PostUtil.sendPost(interfaceId,pending_url, pending_content);
        } catch (Exception e) {
            operationResult.setCode(12);
            operationResult.setMessage("_");
            returnMap.put("status","404");
        }

        if (returnMap.get("response") != null) {
            try{
                JSONObject response = JSON.parseObject(returnMap.get("response").toString());
                Integer status  = response.getInteger("response_result");
                if(status == null){
                    String returnStr = JSON.toJSONString(response, SerializerFeature.WriteMapNullValue);
                    operationResult.setCode(2);
                    operationResult.setMessage("视觉系统返回报文内容错误。请视觉系统排查反馈报文内容。"+returnStr);
                    log.error(logService.formatMap("调用视觉接口【"+pending_url+"】异常，报文中缺失response_result或者值为空。",
                            logStationNo,pending_content + returnStr ,null));
                }else{
                    operationResult.setCode(status);
                    if(status==0){
                        operationResult.setMessage(response.getString("response_data"));
                    }else {
                        String responseData = response.getString("response_data");
                        if(responseData.indexOf("视觉系统返回异常信息：")!=-1){
                            operationResult.setMessage(responseData);
                        }else {
                            operationResult.setMessage("视觉系统返回异常信息："+responseData);
                        }

                    }
                }
            }catch (Exception e){
                operationResult.setMessage("视觉系统（请求网址为"+pending_url+"）返回报文内容错误。请中控系统排查反馈报文内容。"+StringUtils.getStringValue(returnMap.get("response")));
                log.error(logService.formatMap("调用视觉接口【"+pending_url+"】异常",
                        logStationNo,pending_content + StringUtils.getStringValue(returnMap.get("response")),null));
            }
        }
        return operationResult;
    }

    public static void main(String[] args) {
        String filePath = "\\127.0.2.1\\shareFiles\\zlzkgqg_fj\\vision\\A31A01\\";

        String[] split = filePath.split("\\\\");
        String rootPath = "\\"+split[0]+"\\"+split[1]+"\\"+split[2]+"\\";


    }
}
