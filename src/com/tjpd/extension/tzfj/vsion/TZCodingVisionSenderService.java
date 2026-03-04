package com.tjpd.extension.tzfj.vsion;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.CodingVisionSenderService;
import com.tjpd.sortingMatching.vision.deviceSecurity.DeviceSecurityService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;


@Service
public class TZCodingVisionSenderService extends CodingVisionSenderService {
    protected final static Logger log = LoggerFactory.getLogger(TZCodingVisionSenderService.class);

    private LogService logService = new LogService();
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private StandardPartFeaturesService standardPartFeaturesService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private DeviceSecurityService deviceSecurityService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;

    /**
     * 太重虚拟钢板打码视觉报文发送器实现类
     *
     * @param station3       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     */
    public Map<String,Object> steelReady(Station station3, JSONObject content, String filename, String localImagePath) {
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();

        String stationNoL1 = station3.getStationNoL1();
        Station stationByNo = casingService.getStationByNo(stationNoL1);
        String parentId = station3.getParentId();
        Station stationByNoL2 = casingService.getStationByNo(parentId);

        List<Station> stationList = casingService.cloudStations(null, parentId,null, null);


        //(1)声明右半托盘工件列表变量。
        JSONArray rightHalfPalletPartList = new JSONArray();

        //(2)申请左半托盘工件列表变量。
        JSONArray leftHalfPalletPartList = new JSONArray();

        String visionShareFolder = stationByNo.getVisionShareFolder();
        //替换{STATION_SHORT_NAME3}
        visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}","");
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }

        //(3)获取无工件的发送路径。入参的一级工位实体中获取“视觉报文共享文件夹根目录”+“1”。
        String withoutPartSendUrl = visionShareFolder + "1"+"\\";

        //(4)获取有工件的发送路径。入参的一级工位实体中获取“视觉报文共享文件夹根目录”+“2”。
        String havePartSendUrl = visionShareFolder + "2"+"\\";

        //(5)获取停靠方式。三级工位实体的“虚拟钢板停靠方式”属性。
        Integer virtualPalletStopMode = station3.getVirtualPalletStopMode();

        //(7)获取钢板长度。从入参“报文内容”中获取steel_length钢板长度。
        double steel_length = 5000;
        JSONObject data = content.getJSONObject("data");
        JSONObject steel_info = null;
        String steel_no = "";
        JSONArray steelInfo = data.getJSONArray("steel_info");
        if (steelInfo!=null &&steelInfo.size()>0){
            steel_info =steelInfo.getJSONObject(0);
            steel_no = steel_info.getString("steel_no");
        }

        boolean mark = true;

        //(8)获取工件列表。从入参“报文内容”中获取parts列表。
        JSONArray parts = data.getJSONArray("parts");
//        for (int i = 0; i < steel_info.size(); i++) {
//            JSONObject steelJsonObject = steel_info.getJSONObject(i);
//            steel_length = steelJsonObject.getDoubleValue("steel_length");
//        }
        if (steel_info!=null){
            List<VirtualPalletParts> virtualPalletPartsList = virtualPalletPartsService.findListByField("virtual_pallet_id", steel_info.getString("steel_no"));
            keyFieldsMap.put("TASK_NO", steel_info.get("steel_no"));
            keyFieldsMap.put("CASING_MODEL", steel_info.get("model"));
            //(9)如果停靠方式为3（右撞线停），处理以下逻辑：
            //(10)如果停靠方式属性为2（左撞线停），处理以下逻辑：
            //与右撞线相同，由于太重是右撞线，故此处不做设计。
            if (virtualPalletStopMode == 3 || virtualPalletStopMode == 2) {
                //1)遍历获取的“工件列表”。
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject jsonObject = parts.getJSONObject(i);
                    Integer sort_no = jsonObject.getInteger("sort_no");
                    for (VirtualPalletParts virtualPalletParts : virtualPalletPartsList) {
                        //如果工件的基于虚拟钢板左上角打码X坐标code_rect_top_lett_x_mm大于钢板长度/2，则表示为右侧工件，工件的所有信息加入到“右半托盘工件列表变量”中。
                        double code_rect_top_left_x_mm = virtualPalletParts.getCode_rect_top_left_x_mm();
                        int sort_number = virtualPalletParts.getNew_sort_number();
                        if (sort_number==sort_no){
                            JSONObject object = JSON.parseObject(JSON.toJSONString(jsonObject));
                            if (code_rect_top_left_x_mm > 5600) {
                                rightHalfPalletPartList.add(object);
                            } else {
                                //如果工件的基于虚拟钢板左上角打码X坐标code_rect_top_lett_x_mm小于钢板长度/2，则表示为右侧工件，工件的所有信息加入到“左半托盘工件列表变量”中。
                                leftHalfPalletPartList.add(object);
                            }
                        }
                    }
                }
            }

            SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String rigntFileName = "";
            String leftFileName = "";
            //2)给右侧桁架视觉发送任务清单文件。如果“右半托盘工件列表变量”不为空，执行以下逻辑：
            Date date = new Date();
            keyFieldsMap.put("STATION_NO2", stationByNoL2.getStationNo() + ", " + stationByNoL2.getStationShortName());

            // 创建一个Calendar实例
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            if (rightHalfPalletPartList.size() > 0) {
                //a.文件名称为{yyyyMMddHHmmssSSS}_startSorting.json
                //确定文件名
                rigntFileName = sdfsss.format(calendar.getTime()) + "_startSorting.json";

                //A.发送不带工件列表的任务清单
                //c.组织发送报文内容。将入参“报文内容”的data对象的“parts”属性赋值为空数组，
                // 将data对象下的steel_info数组对象的下的“steel_no”属性赋值为“steel_no”值+“$1”。
                JSONObject copyHasParts = JSON.parseObject(JSON.toJSONString(content));
                JSONArray rightNewSteelInfo = copyHasParts.getJSONObject("data").getJSONArray("steel_info");

                for (int i = 0; i < rightNewSteelInfo.size(); i++) {
                    JSONObject jsonObject = rightNewSteelInfo.getJSONObject(i);
                    jsonObject.put("steel_no", jsonObject.getString("steel_no")+ "$1");
                    //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为1。
                    jsonObject.put("station_sn",1);
                }

                JSONObject copyNoParts = JSON.parseObject(JSON.toJSONString(copyHasParts));;
                copyNoParts.getJSONObject("data").put("parts",null);
                //d.将c步组织的内容，发送b步的路径下，如果失败将当前信息存入“发送失败报文记录表”中。
                //发送文件
                keyFieldsMap.put("FILE", rigntFileName);
                String detail = "当前工位可分拣[" + rightHalfPalletPartList.size() + "]个工件";
                keyFieldsMap.put("DETAIL", detail);
                keyFieldsMap.put("STATION_NO3", station3.getStationNo() + ", " + station3.getStationShortName());
                for (int i = 1; i <=3 ; i++) {
                    boolean sendFileNoParts = sendFile(withoutPartSendUrl, rigntFileName, copyNoParts, steel_no,stationNoL1,keyFieldsMap);
                    if (sendFileNoParts){
                        log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无工件列表）发送成功", stationNoL1, JSON.toJSONString(copyNoParts), keyFieldsMap));
                        break;
                    }else {
                        if (i==3){
                            log.error(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyNoParts), keyFieldsMap));
                            mark = false;
                        }else {
                            log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyNoParts), keyFieldsMap));

                        }
                    }
                }

                //B.发送工件列表的任务清单
                //c.组织发送报文内容。将入参“报文内容”的data的“parts”替换为“右半托盘工件列表变量”，
                // 将data对象下的steel_info数组对象的下的“steel_no”属性赋值为“steel_no”值+“$1”。
                //d.将c步组织的内容，发送到b步的路径下，如果失败将当前信息存入“发送失败报文记录表”中。
                //发送文件
                if (stationList!=null&&!stationList.isEmpty()){
                    if (stationList.size()==2){
                        Station station = stationList.get(1);
                        keyFieldsMap.put("STATION_NO3", station.getStationNo() + ", " + station.getStationShortName());
                        copyHasParts.getJSONObject("data").put("robot_station",station.getStationNo());

                    }

                }
                //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为2。
                for (int i = 0; i < rightNewSteelInfo.size(); i++) {
                    JSONObject jsonObject = rightNewSteelInfo.getJSONObject(i);
                    //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为1。
                    jsonObject.put("station_sn",2);
                }
                for (int i = 0; i < rightHalfPalletPartList.size(); i++) {
                    JSONObject jsonObject = rightHalfPalletPartList.getJSONObject(i);
                    //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为1。
                    jsonObject.put("station_sn",2);
                }
                copyHasParts.getJSONObject("data").put("parts",rightHalfPalletPartList);
                for (int i = 1; i <=3 ; i++) {
                    boolean sendFileHasParts = sendFile(havePartSendUrl, rigntFileName, copyHasParts, steel_no,stationNoL1,keyFieldsMap);
                    if (sendFileHasParts){
                        log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（有工件列表）发送成功", stationNoL1, JSON.toJSONString(copyHasParts), keyFieldsMap));
                        break;
                    }else {
                        if (i==3){
                            log.error(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（有工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyHasParts), keyFieldsMap));
                            mark = false;
                        }else {
                            log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（有工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyHasParts), keyFieldsMap));

                        }
                    }
                }

            }


            //3)给左侧桁架视觉发送任务清单文件。如果“左半托盘工件列表变量”不为空，执行以下逻辑：
            if (leftHalfPalletPartList.size() > 0) {
                //a.文件名称为{yyyyMMddHHmmssSSS}_startSorting.json
                //确定文件名
                calendar.add(Calendar.MILLISECOND,1);
                leftFileName = sdfsss.format(calendar.getTime()) + "_startSorting.json";
                //A.发送不带工件列表的任务清单
                //c.组织发送报文内容。将入参“报文内容”的data对象的“parts”属性赋值为空数组。

                JSONObject copyHasParts =JSON.parseObject(JSON.toJSONString(content));
                JSONArray leftNewSteelInfo = copyHasParts.getJSONObject("data").getJSONArray("steel_info");
                steel_no = leftNewSteelInfo.getJSONObject(0).getString("steel_no");;
                //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为1。
                for (int i = 0; i < leftNewSteelInfo.size(); i++) {
                    JSONObject jsonObject = leftNewSteelInfo.getJSONObject(i);
                    //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为1。
                    jsonObject.put("station_sn",1);
                }
                JSONObject copyNoParts = JSON.parseObject(JSON.toJSONString(copyHasParts));
                copyNoParts.getJSONObject("data").put("parts",null);

                //d.将c步组织的内容，发送b步的路径下，如果失败将当前信息存入“发送失败报文记录表”中。
                //发送文件
                keyFieldsMap.put("FILE", leftFileName);
                String detail = "当前工位可分拣[" + leftHalfPalletPartList.size() + "]个工件";
                keyFieldsMap.put("DETAIL", detail);
                keyFieldsMap.put("STATION_NO3", station3.getStationNo() + ", " + station3.getStationShortName());
                for (int i = 1; i <=3 ; i++) {
                    boolean sendFileNoParts = sendFile(withoutPartSendUrl, leftFileName, copyNoParts, steel_no,stationNoL1,keyFieldsMap);
                    if (sendFileNoParts){
                        log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无工件列表）发送成功", stationNoL1, JSON.toJSONString(copyNoParts), keyFieldsMap));
                        break;
                    }else {
                         if (i==3){
                             log.error(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyNoParts), keyFieldsMap));
                             mark = false;
                         }
                         else {
                             log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyNoParts), keyFieldsMap));
                         }
                    }
                }


                //B.发送工件列表的任务清单
                //c.c.组织发送报文。将入参“报文内容”的data的“parts”替换为“左半托盘工件列表变量”。
                //d.将c步组织的内容，发送到b步的路径下，如果失败将当前信息存入“发送失败报文记录表”中。
                //d.将c步组织的内容，发送b步的路径下，如果失败将当前信息存入“发送失败报文记录表”中。
                //发送文件
                //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为2。
                for (int i = 0; i < leftNewSteelInfo.size(); i++) {
                    JSONObject jsonObject = leftNewSteelInfo.getJSONObject(i);
                    //将入参“报文内容”的data对象的“steel_info”中“station_sn”字段赋值为1。
                    jsonObject.put("station_sn",2);
                }
                for (int i = 0; i < leftHalfPalletPartList.size(); i++) {
                    JSONObject jsonObject = leftHalfPalletPartList.getJSONObject(i);
                    //将入参“报文内容”的data对象的“parts”中“station_sn”字段赋值为2。
                    jsonObject.put("station_sn",2);
                }
                copyHasParts.getJSONObject("data").put("parts",leftHalfPalletPartList);

                if (stationList!=null&&!stationList.isEmpty()){
                    if (stationList.size()==2){
                        Station station = stationList.get(1);
                        keyFieldsMap.put("STATION_NO3", station.getStationNo() + ", " + station.getStationShortName());
                        copyHasParts.getJSONObject("data").put("robot_station",station.getStationNo());
                    }
                }

                for (int i = 1; i <=3 ; i++) {
                    boolean sendFileHasParts = sendFile(havePartSendUrl, leftFileName, copyHasParts, steel_no,stationNoL1,keyFieldsMap);
                    if (sendFileHasParts){
                        log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（有工件列表）发送成功", stationNoL1, JSON.toJSONString(copyHasParts), keyFieldsMap));
                        break;
                    }else {
                        if (i==3){
                            log.error(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（有工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyHasParts), keyFieldsMap));
                            mark = false;
                        }else {
                            log.info(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（有工件列表）第"+i+"次发送失败", stationNoL1, JSON.toJSONString(copyHasParts), keyFieldsMap));
                        }
                    }
                }
            }

            //4)调用父类的“更新钢板就位报文文件名”方法，入参为左侧任务清单的文件名称、右侧任务清单的文件名称、是否虚拟钢板和钢板编号（从入参的报文内容中获取）。
            updateStartSoringFilename(station3.getIsVirtualSteel(), steel_no, leftFileName, rigntFileName);
            //5)遍历发送startsorting中工件列表，发送对应工件的returnPart。
            //①　获取钢板信息数据对象。从入参的报文内容中获取steel_info对象。
            //②　获取三级工位编号。从入参的报文内容中获取robot_station属性。
            //③　获取工件列表数组对象。从入参的报文内容中获取parts列表。
            //④　遍历工件数组对象列表。
            //a.组织报文，调起ReturnPartService类中的“steelWorkpieceDataInterface”方法
            //获取二级工位编号。根据第①步获取二级工位编号。
            //获取二级工位简称。根据第①步获取二级工位简称。
            //获取三级工位编号。
            //获取钢板编号。根据第①步获取钢板编号。
            //获取套料型号。根据第①步获取套料图型号。
            //获取工件序号。当前工件序号
            //获取视觉子系统共享文件夹路径

            String robot_station = data.getString("robot_station");
            if (mark){
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject partsJSONObject = parts.getJSONObject(i);
                    JSONObject requestData = new JSONObject();
                    requestData.put("sort_station",steel_info.get("station"));
                    requestData.put("station_sn",steel_info.get("station_sn"));
                    requestData.put("task_no",steel_info.get("steel_no"));
                    requestData.put("casing_model",steel_info.get("model"));
                    requestData.put("robot_station",robot_station);
                    requestData.put("sort_number",partsJSONObject.get("sort_no"));
                    requestData.put("graph_code_content",partsJSONObject.get("graph_code_content"));
                    requestData.put("plain_code_content",partsJSONObject.get("plain_code_content"));

                    String requestId = StringUtils.getRequestId(station3, steel_no, partsJSONObject.getInteger("sort_no"), "");
                    requestData.put("id", requestId);
                    calendar.add(Calendar.MILLISECOND,1);
                    returnPartService.steelWorkpieceDataInterface(requestData, calendar.getTime(),"");
                }
            }


        }
        return null;
    }


    /**
     * @param station3       三级工位实体
     * @param content        报文内容
     * @param filename       不包括路径的文件名称
     * @param localImagePath 本地图片路径
     * @param keyFieldsMap
     */
    public Map<String,Object> returnPart(Station station3, JSONObject content, String filename, String localImagePath, Map<String, Object> keyFieldsMap) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        String mark = "0";
        Station stationByNo = casingService.getStationByNo(station3.getStationNoL1());
        //(2)获取发送路径。发送路径为“视觉报文共享文件夹根目录”+“/”+工位简称
        String stationShortName = station3.getStationShortName();
        String codeContentShareFolder = stationByNo.getVisionShareFolder();
        String postUrl = codeContentShareFolder;
        //替换{STATION_SHORT_NAME3}
        postUrl = postUrl.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        if (!postUrl.endsWith("\\")) {
            postUrl = postUrl + "\\";
        }

        //(3)将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）拷贝到发送路径。
        JSONObject data = content.getJSONObject("data");
        JSONObject part_info = data.getJSONObject("part_info");
        String imageFileName = part_info.getString("bmp_path");//工件图路径
        Integer sort_no = part_info.getInteger("sort_no");//工件图路径

        String drawingPath = casingService.getParam("drawing_dir") + File.separator;
        String bmp_path = part_info.getString("image_path");
        bmp_path =bmp_path.replace("/","\\");
        String imagePath = drawingPath.substring(0,drawingPath.length()-1) + bmp_path;

        //将入参“报文内容”的data对象的“suckers”对象下的“screw_config（丝杠长度）”属性值等于原有值减去单片长度（原有丝杠-135），
        // 把文件发送到“发送路径”，如果失败将当前信息存入“发送失败报文记录表”中。
        JSONArray suckers = data.getJSONArray("suckers");
        JSONArray feature_points = data.getJSONArray("feature_points");

        JSONObject steel = data.getJSONObject("steel");
        String steel_no = steel.getString("steel_no");
        Double rightOffsetX = steel.getDouble("offsetX");//x偏移量
        steel.put("steel_width_px", 5000.0);
        steel.put("steel_width_mm", 5000.0);
        steel.put("station_sn", 2);
        steel.put("girder_sync_flag",0);
        data.put("steel",steel);

        VirtualPalletParts virtualPalletParts =
                virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(steel_no, sort_no);
        //根据标准工件ID从“标准工件表”中获取工件数据
        StandardParts standardParts = standardPartsService.findByField("part_model",
                virtualPalletParts.getPart_model());

        double leftOffsetX = 0d;
        // ①　获取入参二级工位实体中“码盘工位虚拟托盘停靠方式”。
        Integer virtualPalletStopMode = station3.getVirtualPalletStopMode();//码盘工位虚拟托盘停靠方式

        //获得工件左上角最左侧的X坐标和工件右上角最右侧的X坐标
        // Double minLeftX = 999999d;
        Double maxRightX = 0d;
        List<Map<String, Object>> virtualPalletPartMapList = virtualPalletPartsService.getByVirtualPalletId(steel_no);
        if (virtualPalletPartMapList != null && virtualPalletPartMapList.size() > 0) {
            for (Map<String, Object> map : virtualPalletPartMapList) {
                Double leftTopX = StringUtils.getDoubleValue(map.get("left_top_x"));
                Double partLenght = StringUtils.getDoubleValue(map.get("part_length"));
                Double rightX = leftTopX + partLenght;
                if (rightX>5000){
                    continue;
                }
                // if (leftTopX.compareTo(minLeftX) < 0) {
                //     minLeftX = leftTopX;
                // }
                if (maxRightX.compareTo(rightX) < 0) {
                    maxRightX = rightX;
                }
            }
        }

        if (virtualPalletStopMode == 2) {//左撞线停

            // offsetX = minLeftX;
        } else if (virtualPalletStopMode == 3) {//右撞线停

            leftOffsetX = 5000 - maxRightX;
        }

        double left_top_x = virtualPalletParts.getLeft_top_x();

        double core_x = standardParts.getCore_x_base_part();

        double core_steel_x = left_top_x + core_x;

        JSONArray code_info = data.getJSONArray("code_info");
        String writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                SerializerFeature.QuoteFieldNames);
        Double rect_top_left_x_mm = part_info.getDouble("rect_top_left_x_mm");
        if (rect_top_left_x_mm-rightOffsetX>5600) {
            part_info.put("rect_top_left_x_mm", rect_top_left_x_mm -5600);
            part_info.put("rect_top_left_x_px", rect_top_left_x_mm  -5600);
        }else {
            part_info.put("rect_top_left_x_mm",left_top_x+ leftOffsetX );
            part_info.put("rect_top_left_x_px",  left_top_x+ leftOffsetX);
        }

        Double core_steel_x_mm = part_info.getDouble("core_steel_x_mm");
        if (core_steel_x_mm-rightOffsetX>5600) {
            part_info.put("core_steel_x_mm", core_steel_x_mm  -5600);
            part_info.put("core_steel_x_px", core_steel_x_mm  -5600);
        }else {
            part_info.put("core_steel_x_mm", core_steel_x+ leftOffsetX);
            part_info.put("core_steel_x_px", core_steel_x + leftOffsetX);
        }

        part_info.put("robot_station_sn",2);
        String production_line = SysConfig.getString("production_line");
        part_info.put("robot_station",production_line.equals("A")?"AC32":"BC32");
        linkedHashMap.put("robot_station",production_line.equals("A")?"AC32":"BC32");

        data.put("part_info", part_info);
        // if (suckers!=null){
        //     for (int i = 0; i < suckers.size(); i++) {
        //         JSONObject jsonObject = suckers.getJSONObject(i);
        //         Integer screw_config = jsonObject.getInteger("screw_config");
        //         jsonObject.put("screw_config", screw_config - 135*10);
        //         Double grab_steel_x_mm = jsonObject.getDouble("grab_steel_x_mm");
        //         if (grab_steel_x_mm>5600) {
        //             jsonObject.put("grab_steel_x_mm", grab_steel_x_mm + rightOffsetX -5600);
        //             jsonObject.put("grab_steel_x_px", grab_steel_x_mm + rightOffsetX -5600);
        //         }else {
        //             jsonObject.put("grab_steel_x_mm", grab_steel_x_mm + leftOffsetX);
        //             jsonObject.put("grab_steel_x_px", grab_steel_x_mm + leftOffsetX);
        //         }
        //     }
        //     data.put("suckers", suckers);
        // }

        List<Map<String, Object>> featuresInfoMapList = null;
        // if (2 == grabType && rightTruss) {
        //     //如果入参三级工位实体中桁架类型为2（右桁架），那么特征点信息按照从右到左的顺序排序
        //     featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "DESC");
        // } else {
            //如果入参三级工位实体中桁架类型为1（左桁架），那么特征点信息按照从左到右的顺序排序
            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(steel_no, sort_no, "ASC");
        // }

        if (feature_points!=null){
            for (int i = 0; i < feature_points.size(); i++) {
                Double feature_x = StringUtils.getDoubleValue(featuresInfoMapList.get(i).get("left_top_x_part"));
                double left_top_x_steel = left_top_x+ feature_x;
                JSONObject jsonObject = feature_points.getJSONObject(i);
                Double feature_steel_x_mm = jsonObject.getDouble("feature_steel_x_mm");
                if (feature_steel_x_mm-rightOffsetX>5600) {
                    jsonObject.put("feature_steel_x_mm", feature_steel_x_mm  -5600);
                    jsonObject.put("feature_steel_x_px", feature_steel_x_mm  -5600);
                }else {
                    jsonObject.put("feature_steel_x_mm", left_top_x_steel + leftOffsetX);
                    jsonObject.put("feature_steel_x_px", left_top_x_steel + leftOffsetX);
                }
            }
            data.put("feature_points", feature_points);
        }


        List<Map<String, Object>> codingInfoMapList =
                standardPartCodingsService.getByVirtualPalletIdAndSortNumber(steel_no, sort_no);

        if (code_info!=null){
            for (int i = 0; i < code_info.size(); i++) {
                double code_x = StringUtils.getDoubleValue(codingInfoMapList.get(i).get("code_x_part"));
                double codeSteelX = left_top_x + code_x;
                JSONObject obj = code_info.getJSONObject(i);
                Double code_steel_x_mm = obj.getDouble("code_steel_x_mm");
                if (code_steel_x_mm-rightOffsetX>5600) {
                    obj.put("code_steel_x_mm", code_steel_x_mm  -5600);
                    obj.put("code_steel_x_px", code_steel_x_mm  -5600);
                }else {
                    obj.put("code_steel_x_mm", codeSteelX + leftOffsetX);
                    obj.put("code_steel_x_px", codeSteelX + leftOffsetX);
                }
            }
            data.put("code_info", code_info);
        }

        content.put("data",data);
        int lastIndexOf = imageFileName.lastIndexOf(".");
        String jsonFileName = imageFileName.substring(0, lastIndexOf) + ".json";
        File jsonFile = new File(postUrl+"2\\" + jsonFileName);
        boolean isCopyImage = true;
        for (int i = 1; i <=3 ; i++) {
            isCopyImage = returnPartService.copeImageFile(imagePath, postUrl+"2\\", imageFileName);
            if (isCopyImage){
                log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送工件图模板成功", station3.getStationNoL1(), writeStr, null));
                break;
            }else {
                if (i==3){
                    log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】第"+i+"次发送工件图模板失败", station3.getStationNoL1(), writeStr, null));
                }else {
                    log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】第"+i+"次发送工件图模板失败", station3.getStationNoL1(), writeStr, null));
                }
            }
        }
        writeStr = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue,
                SerializerFeature.QuoteFieldNames);
        if (isCopyImage) {
            for (int i = 0; i < 3; i++) {
                if (!jsonFile.exists()) {
                    try {
                        FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
                        linkedHashMap.put("mark",mark);
                        linkedHashMap.put("content",content);
                        log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】发送工件信息模板成功", station3.getStationNoL1(), writeStr, null));
                        return linkedHashMap;
                    } catch (Exception e) {
                        if (i==2){
                            log.error(logService.formatMap("【转换】向视觉子系统发送【工件信息】第"+i+"发送工件信息模板失败", station3.getStationNoL1(), writeStr, null));
                         /*   //发送失败将当前信息存入“发送失败报文记录表”中
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setSend_to_system(21);
                            sendFailureMessages.setInterface_id("2101");
                            sendFailureMessages.setBusiness_key(steel_no);
                            sendFailureMessages.setPending_content(writeStr);
                            sendFailureMessages.setPending_url(postUrl + imageFileName);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessagesService.save(sendFailureMessages);*/
                            mark = "1";
                        }else {
                            log.info(logService.formatMap("【转换】向视觉子系统发送【工件信息】第"+i+"次发送工件信息模板失败", station3.getStationNoL1(), writeStr, null));
                        }
                    }
                }
            }

        }else {
//            发送失败将当前信息存入“发送失败报文记录表”中
         /*   SendFailureMessages sendFailureMessages = new SendFailureMessages();
            sendFailureMessages.setSend_to_system(21);
            sendFailureMessages.setInterface_id("2101");
            sendFailureMessages.setBusiness_key(steel_no);
            sendFailureMessages.setPending_content(writeStr);
            sendFailureMessages.setPending_url(postUrl + imageFileName);
            sendFailureMessages.setNeed_send(1);
            sendFailureMessagesService.save(sendFailureMessages);*/
            mark = "1";
        }
        linkedHashMap.put("mark",mark);
        linkedHashMap.put("content",content);
        return linkedHashMap;
    }

    /**
     * 发送文件
     *
     * @param url        发送文件路径
     * @param fileName   文件名
     * @param jsonObject 发送内容
     * @param steel_no   任务号
     */
    public boolean sendFile(String url, String fileName, JSONObject jsonObject, String steel_no,String logStation,Map<String,Object> map) {
        File jsonFile = new File(url + fileName);
        if (!jsonFile.exists()) {
            String writeStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue,
                    SerializerFeature.QuoteFieldNames);
            try {
                FileUtils.writeStringToFile(jsonFile, writeStr, "UTF-8");
            } catch (Exception e) {
                //发送失败将当前信息存入“发送失败报文记录表”中
                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                sendFailureMessages.setSend_to_system(21);
                sendFailureMessages.setInterface_id("2104");
                sendFailureMessages.setTrigger_interface_id("startSorting");
                sendFailureMessages.setBusiness_key(steel_no);
                sendFailureMessages.setPending_content(writeStr);
                sendFailureMessages.setPending_url(url + fileName);
                sendFailureMessages.setNeed_send(1);
                sendFailureMessages.setLast_sent_time(new Date());
                sendFailureMessages.setStation_no1(logStation);
                if (map == null){
                    map = new HashMap<String,Object>();
                }
                map.remove("ERROR");
                sendFailureMessages.setKey_fields(JSON.toJSONString(map));
                sendFailureMessagesService.save(sendFailureMessages);
                return false;
            }
        }
        return true;
    }


    public Map<String, Object> finishSorting(Station station3, JSONObject content, String filename, String localImagePath,Map<String, Object> keyMap){
        String logMsg = "";
        String logStationNo = station3.getStationNoL1();
        String start_sorting_filename = "";

        String mark;
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        //(2)获取发送路径。
        // 如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简。
        //(1)获取工位信息。根据入参的工位编号，调用“BaseService”类中的“getStationByNo”方法获取工位信息。
        String visionShareFolder = station3.getVisionShareFolder();
        //替换{STATION_SHORT_NAME3}
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")){
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}",station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }
        //(3)获取二级停靠位。根据第（1）步获取。
        String stationL2 = station3.getParentId();
        //(5)获取是否第一个发送的任务。
        String jsonString = JSON.toJSONString(content, SerializerFeature.WriteMapNullValue);
        Integer total = StringUtils.getIntegerValue(keyMap.get("total"));
        total = total<=2?1:2;
        File jsonFile = new File(visionShareFolder+total+"\\" + filename);
        //(7)发送当前任务的报文。
        //①　获取发送路径。如果第(1)步获取的“视觉报文共享文件夹根目录”中 包含{STATION_SHORT_NAME3},则将{STATION_SHORT_NAME3}替换为三级工位简称。
        //②　将入参的报文内容，发送到第②步的文件路径下。
        try {
            FileUtils.writeStringToFile(jsonFile, jsonString, "UTF-8");
            mark= "0";
            logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送成功";
            log.info(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
        } catch (IOException e) {
            mark= "1";
            logMsg = "【转换】向视觉子系统发送【发送结束分拣钢板信号】发送失败";
            keyMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(content, SerializerFeature.WriteMapNullValue), keyMap));
        }
        List<StationRunStatus> runStationList = stationRunStatusService.findByStationL2AndStatus(station3.getParentId(), 3);
        if(runStationList.isEmpty() || (runStationList.size()==1 && runStationList.get(0).getStation_no().equals(station3.getStationNo()))){
            //(8)调用内部安全标志。调用“DeviceSecurityService”中的“receiveSafetyMark”方法，入参为二级停靠位。
            JSONObject dataMap = new JSONObject();
            Map<String, Object> stationMap = new HashMap<>();
            stationMap.put("station_no", stationL2);
            dataMap.put("data", stationMap);
            dataMap.put("status", 0);
            dataMap.put("message", "");
            deviceSecurityService.receiveSafetyMark(dataMap,"",new AtomicReference<>(),new LinkedHashMap<>());
        }
        linkedHashMap.put("mark", mark);
        linkedHashMap.put("content", content);
        return linkedHashMap;
    }
}
