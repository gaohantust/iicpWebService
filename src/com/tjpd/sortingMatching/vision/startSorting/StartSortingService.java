package com.tjpd.sortingMatching.vision.startSorting;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.param.cameraconfig.domain.CameraConfig;
import com.tjpd.setting.param.cameraconfig.service.CameraConfigService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.domain.StationRunStatus;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.SteelReadyVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class StartSortingService {

    protected final static Logger log = LoggerFactory.getLogger(StartSortingService.class);
    @Autowired
    private RedisService redisService;
    private LogService logService = new LogService();

    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private CameraConfigService cameraConfigService;
    @Autowired
    private CasingService casingService;

    /**
     * 8.4.1.发送钢板就位信号(第二批)
     *
     * @param station_no   工位编号（二级工位）

     */
    // public void startSorting(String station_no, String task_no, String casing_model, List<PartsOfStation3> partList) {
    public void startSorting(String station_no, List<TaskAndParts> taskAndParts,String pallet_position_no) {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        // 如果入参“钢板就位任务工件列表”中的所有参数工件列表为空，不执行下列逻辑直接退出方法。
        if (null == taskAndParts || taskAndParts.size() <= 0) {
            return;
        }

        //获取工位信息
        Station stationByNo = virtualPalletsService.getStationByNo(station_no);
        String stationNoL1 = stationByNo.getStationNoL1();
        Station station = virtualPalletsService.getStationByNo(stationNoL1);
        String visionTemplatesShareFolders = station.getVisionTemplatesShareFolders();
        boolean isSendTemplate = false;
        String visionShareFolder = station.getVisionShareFolder();
        boolean isSendStartSorting = true;

        if (stationByNo.getIsSortingType() && !stationByNo.getHasRealPallets()) {
            for (TaskAndParts taskAndPart : taskAndParts) {

                String task_no = taskAndPart.getTaskNo();
                String casing_model = taskAndPart.getCasingModel();
                List<PartsOfStation3> partsOfStation3 = taskAndPart.getPartsOfStation3List();

                //②获取“发送模板工件列表”List<Map<String,Object>> templatePartList。从“托盘预分配工件实时表”中查询去重后的“工件型号”，查询条件：工位编号为入参“工位编号”，任务编号为入参“任务编号”。
                List<Map<String, Object>> mapList = palletPreAllocatePartRealtimesService.getTemplatePartList(task_no, station_no);

                if (!StringUtils.isEmpty(visionTemplatesShareFolders)) {
                    LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                    hashMap.put("DETAIL","共享文件夹目录为["+visionTemplatesShareFolders+"]");
                    log.debug(logService.formatMap("向视觉子系统发送【工件模板】开始", stationNoL1, null, hashMap));
                    isSendTemplate = templateService.autoSendPartTemplate(task_no, station_no, casing_model, mapList,
                            visionTemplatesShareFolders);
                    log.debug(logService.formatMap("向视觉子系统发送【工件模板】结束", stationNoL1, null, hashMap));
                    if (!isSendTemplate){
                        isSendStartSorting = false;
                    }
                } else {
                    isSendTemplate = true;
                }

            }
        }

        //调用发送startSorting

        if (isSendStartSorting) { //模板下发成功后发送了开始分拣
            try {
                isSendStartSorting = startSorting(station_no,taskAndParts, visionShareFolder,pallet_position_no);
                // isSendStartSorting = startSorting(station_no, task_no, casing_model, partList, visionShareFolder);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        TaskAndParts taskAndPart = taskAndParts.get(0);
        String task_no = taskAndPart.getTaskNo();
        String casing_model = taskAndPart.getCasingModel();

        //从内存中获取‘返回工件信息方式（returnPartType）
        int returnPartType = station.getReturnPartInfoType();//1视觉请求工件;2分拣主动发送工件
        if (2 == returnPartType && isSendStartSorting) {
            //调用“返回钢板的工件信息（发送下一个可分拣的工件）
            //等待工件预规划完成后再进行后续操作
            String redisKey = Global.redis_planPalletPosition + station_no;
            while (redisService.hasKey(redisKey)) {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
            Station secondLayerStation = palletPreAllocatePartRealtimesService.getStationByNo(station_no);
            returnPartService.invokeReturnPart(secondLayerStation, null, task_no, "", casing_model, null);
        }

    }

    /**
     * 8.5.6.下发startSorting文件公共方法(第二批)
     *
     * @param station_no          工位编号（二级工位）

     * @param taskAndParts        钢板就位任务工件列表
     * @param vision_share_folder 视觉报文共享文件夹根目录
     */
    // public boolean startSorting(String station_no, String task_no, String casing_model, List<PartsOfStation3> partsOfStation3, String vision_share_folder) {
    public boolean startSorting(String station_no, List<TaskAndParts> taskAndParts, String vision_share_folder,String pallet_position_no) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        String msg = "";

        //1)获取二级工位实体。根据入参二级工位编号调用“调取缓存数据通用方法”中getStationByNo方法，获取二级工位实体。
        Station secondLayerStation = virtualPalletsService.getStationByNo(station_no);
        Integer secondLayerStationSn = StringUtils.getIntegerValue(secondLayerStation.getStationShortName());
        String stationNoL1 = secondLayerStation.getStationNoL1();

        //监控中心关键字map
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();

        keyFieldsMap.put("STATION_NO2", secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName());


        //2)获取三级工位实体列表。根据输入参数停靠位的工位编号，调用“调取缓存数据通用方法”接口中的“getStation3sByParentId”方法，
        // 从缓存中获取已启用的三级工位信息。
        Map<String, Station> thirdLayerStationMap = new HashMap<>();
        List<Station> thirdLayerStationList = virtualPalletsService.getStation3sByParentId(station_no);
        if (thirdLayerStationList == null || thirdLayerStationList.size() == 0) {
            //如果没有数据返回，表示所有三级工位全部禁用，记录日志“该工位被禁用或没有可用的机器人/桁架”，不执行以下逻辑。
            msg = "该工位被禁用或没有可用的机器人/桁架";
            return false;
        }

        for (Station s : thirdLayerStationList) {
            thirdLayerStationMap.put(s.getStationNo(), s);
        }

        //3)组装文件名。{yyyyMMddHHmmssSSS}_startSorting.json。
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String fileName = sdfsss.format(new Date()) + "_startSorting.json";



        keyFieldsMap.put("FILE", fileName);

        //4)声明变量returnValue表示返回值。returnValue值默认为true。需要发送startSorting但没有全部发送成功该值为false，需要发送startSorting全部发送成功该值为true。
        boolean returnValue = true;

        //(5)定义变量“三级工位发送文件路径集合”Map<String,String>(key为三级工位编号，value为发送文件路径)，“三级工位发送报文集合”Map<String,JSONObject>（key为三级工位编号，value为发送报文）
        Map<String, String> station3SendFileUrlMap = new HashMap<>();
        Map<String, JSONObject> station3SendMsgMap = new HashMap<>();
        Map<String,Map<String,Object>> keyFieldsMapAll = new HashMap<>();


        ArrayList<String> rootList = new ArrayList<>();
        for (TaskAndParts taskAndPart : taskAndParts) {
            String task_no = taskAndPart.getTaskNo();
            String casing_model = taskAndPart.getCasingModel();
            List<PartsOfStation3> partsOfStation3 = taskAndPart.getPartsOfStation3List();
            Tasks tasks = receiveTaskService.findByField("task_no", task_no);

            keyFieldsMap.put("TASK_NO", task_no);
            keyFieldsMap.put("CASING_MODEL", casing_model);

            if (secondLayerStation.getIsStackType()) {
                //    更新”虚拟托盘基础信息表“中钢板就位报文文件名
                virtualPalletsService.updateStartSortingFilename(task_no, station_no, fileName);
            }

            //5)插入开始分拣钢板钢板概要信息记录。如果是否虚拟钢板为是，更新“虚拟托盘基础信息表”中当前任务编号，钢板就位报文文件名为第2）步文件名。
            String taskId = null;
            String realTakNo = null;
            if (secondLayerStation.getIsVirtualSteel()) { //如果是否虚拟钢板为是，更新“虚拟托盘基础信息表”中当前任务编号，钢板就位报文文件名为第2）步文件名。
                VirtualPallets virtualPallets = virtualPalletsService.findByField("task_no", task_no);
                if (virtualPallets == null) {
                    virtualPallets = virtualPalletsService.findByID(task_no);
                    if (virtualPallets == null) {
                        msg = "虚拟托盘基础信息表中没有当前任务编号";
                        return false;
                    }
                }
                virtualPallets.setStart_soring_filename(fileName);
                virtualPalletsService.save(virtualPallets);
                taskId = virtualPallets.getId();
//            task_no = virtualPallets.getTask_no();
                realTakNo = virtualPallets.getTask_no();
            } else { //如果是否虚拟钢板为否，更新“生产任务表”当前任务编号，钢板就位报文文件名为第2）步文件名。
                String sql = "select 1 from tasks where task_no = '" + task_no + "' ";
                List<Map<String, Object>> mapList = receiveTaskService.findListBySql(sql, null);
                if (mapList.isEmpty()) {
                    msg = "生产任务表中没有当前任务编号";
                    return false;
                }
                String updateSql = "update tasks set start_soring_filename = '" + fileName + "' where id = '" + task_no + "'";
                receiveTaskService.batchUpdate(updateSql, null);
                taskId = task_no;
                realTakNo = task_no;
            }
            //6)调整工件列表。如果第1）步获取是否桁架中大件输送线为true，执行以下逻辑：
            boolean isTrussLineType = secondLayerStation.getIsTrussLineType();
            //将双桁架的工件放到单抓工件的最前端
            Map<String, List<JSONObject>> partsMap = new HashMap<>();
//        if (isTrussLineType){
            //①　遍历入参工件列表，判断是否存在双抓工位。
            // 遍历第1）步获取的三级工位列表，
            // 如果三级工位与入参工件列表实体中三级工位编号相同，
            // 从上面获取的三级工位实体中获取“是否双桁架”为true，表示双抓工位。
            // 如果没有双抓工位（不存在是否双桁架为true的数据），结束当前步骤。
            boolean isExistDoubleTruss = false;
            for (PartsOfStation3 pos : partsOfStation3) {
                //获取参数partsOfStation3中的三级工位号和工件列表
                String stationNo3 = pos.getSortingStationNo3();
                if (thirdLayerStationMap.containsKey(stationNo3)) {
                    //获取三级工位
                    Station thirdLayerStation = thirdLayerStationMap.get(stationNo3);
                    isExistDoubleTruss = isExistDoubleTruss || thirdLayerStation.getIsDoubleTruss();
                }
            }
            //如果存在双桁架的数据
            if (isExistDoubleTruss) {
                //②　遍历上面获取的三级工位实体列表
                // 再遍历入参工件实体列表，获取所有实体。
                // 如果三级工位实体列表中的三级工位在入参工件实体列表中不存在，创建当前工位的实体。
                thirdLayerStationMap.forEach((key, value) -> {
                    AtomicBoolean atomicBoolean = new AtomicBoolean(false);
                    partsOfStation3.forEach(item -> {
                        String sortingStationNo3 = item.getSortingStationNo3();
                        if (sortingStationNo3.equals(key)) {
                            atomicBoolean.set(true);
                        }
                    });
                    if (!atomicBoolean.get()) {
                        PartsOfStation3 parts = new PartsOfStation3();
                        parts.setSortingStationNo3(key);
                        List<Part> partTemp = new ArrayList<Part>();
                        parts.setParts(partTemp);
                        partsOfStation3.add(parts);
                    }
                });

                //③　将实体中双抓三级工位编号的工件列表与单抓工位的工件列表合并，双抓在前。
                //整理工件信息数据
                //双抓列表
                List<JSONObject> doubleTrussPartsList = new ArrayList<>();
                //单抓的工位key，工件列表value
                Map<String, List<JSONObject>> partsTempMap = new HashMap<>();
                for (PartsOfStation3 pos : partsOfStation3) {
                    String stationNo3 = pos.getSortingStationNo3();
                    List<Part> partList = pos.getParts();
                    //获取三级工位
                    Station thirdLayerStation = thirdLayerStationMap.get(stationNo3);
                    boolean doubleTruss = thirdLayerStation.getIsDoubleTruss();//是否双桁架
                    //获取partsTempMap三级工位key下对应的list 如果partsTempMap的Key中没有当前三级工位 新建一个List
                    List<JSONObject> partJsonObjectList = new ArrayList<>();
                    if (partsTempMap.containsKey(stationNo3)) {
                        partJsonObjectList = partsTempMap.get(stationNo3);
                    }
                    for (Part p : partList) {
                        JSONObject partsJsonObject = new JSONObject();
                        partsJsonObject.put("station_sn", secondLayerStationSn);
                        if(secondLayerStation.getGrabPutTypes().contains(",2,")){
                            partsJsonObject.put("station_sn", tasks.getTask_sort_number());
                        }
                        partsJsonObject.put("part_model", p.getPartModel());
                        partsJsonObject.put("sort_no", p.getSortNumber());
                        if (doubleTruss) {
                            //如果“是否双桁架”为true：双桁架 添加到双抓工件列表
                            boolean isSortingType = secondLayerStation.getIsSortingType();
                            if (isSortingType) {
                                partsJsonObject.put("station_no", p.getSortStationNo3());
                            } else {
                                partsJsonObject.put("station_no", p.getStackStationNo3());
                            }

                            doubleTrussPartsList.add(partsJsonObject);
                        } else {
                            //将工件信息添加到partsTempMap对应的三级工位key下的list中
                            partJsonObjectList.add(partsJsonObject);
                        }
                    }
                    if (!doubleTruss) {
                        //将工件信息添加到partsTempMap对应的三级工位key下
                        partsTempMap.put(stationNo3, partJsonObjectList);
                    }

                }

                if (doubleTrussPartsList.size() > 0) {
                    for (Map.Entry<String, List<JSONObject>> entry : partsTempMap.entrySet()) {
                        String key = entry.getKey();
                        Station singleStation = stationService.getStationByNo(key);
                        boolean isLeftTruss = singleStation.getIsLeftTruss();//左单
                        boolean isMiddleTruss = singleStation.getIsMiddleTruss();//中单
                        boolean isRightTruss = singleStation.getIsRightTruss();//右单
                        List<JSONObject> oldPartList = entry.getValue();
                        List<JSONObject> newPartList = new ArrayList<>();
                        for (JSONObject jsonObject : doubleTrussPartsList) {
                            String stationNo = jsonObject.getString("station_no");
                            if (StringUtils.isEmpty(stationNo)) {
                                continue;
                            }
                            String jsonString = JSON.toJSONString(jsonObject);
                            JSONObject object = JSON.parseObject(jsonString);
                            object.remove("station_no");
                            Station doubleStation = stationService.getStationByNo(stationNo);
                            boolean isLRDoubleTruss = doubleStation.getIsLRDoubleTruss();//左右双
                            boolean isLMDoubleTruss = doubleStation.getIsLMDoubleTruss();//左中
                            boolean isRMDoubleTruss = doubleStation.getIsRMDoubleTruss();//右中
                            if (isLRDoubleTruss) {
                                newPartList.add(object);
                            }
                            if (isLMDoubleTruss) {
                                if (isLeftTruss || isMiddleTruss) {
                                    newPartList.add(object);
                                }
                            }
                            if (isRMDoubleTruss) {
                                if (isMiddleTruss || isRightTruss) {
                                    newPartList.add(object);
                                }
                            }

                        }
//                    newPartList.addAll(doubleTrussPartsList);
                        newPartList.addAll(oldPartList);
                        partsMap.put(key, newPartList);
                    }
                } else {
                    partsMap = partsTempMap;
                }

            } else {
                for (PartsOfStation3 pos : partsOfStation3) {
                    String stationNo3 = pos.getSortingStationNo3();
                    List<Part> partList = pos.getParts();
                    List<JSONObject> partJsonObjectList = new ArrayList<>();
                    for (Part p : partList) {
                        JSONObject partsJsonObject = new JSONObject();
                        partsJsonObject.put("station_sn", secondLayerStationSn);
                        if(secondLayerStation.getGrabPutTypes().contains(",2,")){
                            partsJsonObject.put("station_sn", tasks.getTask_sort_number());
                        }
                        partsJsonObject.put("part_model", p.getPartModel());
                        partsJsonObject.put("sort_no", p.getSortNumber());
                        //将工件信息添加到partsTempMap对应的三级工位key下的list中
                        partJsonObjectList.add(partsJsonObject);

                    }
                    partsMap.put(stationNo3, partJsonObjectList);

                }
            }

//        }
            Collection<List<JSONObject>> values = partsMap.values();
            values.removeIf(List::isEmpty);
            //7)遍历上一步调整后的工件列表，存入“工位运行状态表”，其中安全标志状态为3（有分拣任务）。
            for (Map.Entry<String, List<JSONObject>> next : partsMap.entrySet()) {
                StationRunStatus stationRunStatus = new StationRunStatus();
                String id = next.getKey();
                stationRunStatusService.execteSql("delete from station_running_status where id = '" + id + "'", null);
                stationRunStatus.setId(id);
                stationRunStatus.setStation_no(id);
                stationRunStatus.setParent_id(station_no);
                stationRunStatus.setSafety_mark_status(3);
                stationRunStatusService.save(stationRunStatus);
            }


            //组织报文
            // JSONObject startSortingJsonObject = new JSONObject();
            // startSortingJsonObject.put("status", 0);
            // startSortingJsonObject.put("message", "OK");
            // startSortingJsonObject.put("web_share_path", stationRunStatusService.getParam("local_share_folder"));

            //1钢板信息报文
            JSONArray steelInfoJsonArray = new JSONArray();
            JSONObject steelInfoJsonObject = new JSONObject();
            steelInfoJsonObject.put("model", casing_model);
            steelInfoJsonObject.put("station", station_no);
            steelInfoJsonObject.put("station_sn", secondLayerStationSn);
            if(secondLayerStation.getGrabPutTypes().contains(",2,")){
                steelInfoJsonObject.put("station_sn", tasks.getTask_sort_number());
            }
            steelInfoJsonObject.put("steel_no", task_no);

            //10)获取“任务信息”。根据任务编号从“生产任务表”获取数据。
            Double steel_x_offset = tasks.getSteel_x_offset();
            Double steel_y_offset = tasks.getSteel_y_offset();
            Double steel_angle_offset = tasks.getSteel_angle_offset();
            double steel_thickness = tasks.getSteel_thickness();
            double steel_length = tasks.getSteel_length();
            double steel_width = tasks.getSteel_width();

            // 11)获取“曝光时间”。如果“任务信息”中的“钢板材质”不为空，则根据“钢板材质”从“视觉相机参数表”获取曝光时间。
            Integer exposureTime = null;
            if (StringUtils.isNotEmpty(tasks.getSteel_material())) {
                CameraConfig steelMaterial = cameraConfigService.findByField("steel_material", tasks.getSteel_material());
                if (steelMaterial != null) {
                    exposureTime = steelMaterial.getExposure_time();
                }
            }

            boolean virtualSteel = secondLayerStation.getIsVirtualSteel();
            if (virtualSteel) {
                VirtualPallets virtualPallets = virtualPalletsService.findByField("task_no", task_no);
                if (virtualPallets == null) {
                    virtualPallets = virtualPalletsService.findByID(task_no);
                    if (virtualPallets == null) {
                        msg = "虚拟托盘基础信息表中没有当前任务编号";
                        return false;
                    }
                }
                PalletPosition palletPosition = palletPositionService.findByID(virtualPallets.getPallet_position_no());
                String pallet_type_id = palletPosition.getPallet_type_id();
                PalletType palletType = palletTypeService.findByID(pallet_type_id);
                steel_length = palletType.getLength();
                steel_width = palletType.getWidth();
         /*   steel_angle_offset = 0.0;
            steel_x_offset = 0.0;
            steel_y_offset = 0.0;*/
            }
            //如果“二级工位实体”的“是否（自动）分拣工位”为“true”并且“任务信息”的“其它属性”中的“钢板X方向偏移量”、“钢板Y方向偏移量”和“钢板角度偏移量”至少有一个不为0
            if (secondLayerStation.getIsSortingType() && !(steel_x_offset == 0 && steel_y_offset == 0 && steel_angle_offset == 0)) {
                steelInfoJsonObject.put("offset_x", steel_x_offset);
                steelInfoJsonObject.put("offset_y", steel_y_offset);
                steelInfoJsonObject.put("offset_angle", steel_angle_offset);
            }
            steelInfoJsonObject.put("steel_thickness", steel_thickness);
            steelInfoJsonObject.put("steel_length", steel_length);
            steelInfoJsonObject.put("steel_width", steel_width);
            if (secondLayerStation.getIsSortingType()) {
                //TODO
                int total_part_qty = 0;
                Casings casings = casingService.findByField("casing_model", casing_model);
                if (casings != null) total_part_qty = casings.getQty();
                steelInfoJsonObject.put("total_part_qty", total_part_qty);//2025-09-16 添加钢板工件总数量
            }
            steelInfoJsonArray.add(steelInfoJsonObject);

            //遍历整理好的parts工件列表
            int useType = 0;
            Station layerOneStation = virtualPalletsService.getStationByNo(secondLayerStation.getParentId());
//        int stationType = layerOneStation.getStationType();

            //如果上面获取的二级工位实体中“是否打码工位”为true，报文中use_type为1（打码），
            // 如果“是否虚拟钢板”为true且“是否带实物托盘的（自动）分拣工位”为true，报文中use_type为4（分拣及码盘），
            // 如果“是否拥有实物托盘或虚拟托盘”为false，报文中use_type为3（分拣）。
            boolean codingType = layerOneStation.getIsCodingType();
            if (codingType) {
                useType = 1;//打码
            }
            if (layerOneStation.getIsStackType()) {
                useType = 2;//码盘
            }
            boolean isSortingType = layerOneStation.getIsSortingType();
            boolean hasPallets = layerOneStation.getHasRealPallets();
            boolean isSortingWithPalletsType = layerOneStation.getIsSortingWithPalletsType();

            if (isSortingType && !hasPallets) {
                useType = 3;//分拣
            }

            if (isSortingWithPalletsType) {
                useType = 4;//分拣及码盘
            }
            boolean isManualSortingType = layerOneStation.getIsManualSortingType();
            if (isManualSortingType) {
                useType = 5;//人工分拣
            }
            //②　如果“钢板工件定位方式”不为0，则给“钢板信息组”添加“key”为“position_type”，值为“任务信息”的“钢板工件定位方式”。
            Integer positionType = tasks.getPosition_type();
            if (positionType != 0) {
                steelInfoJsonObject.put("position_type", positionType);
            } else {
                steelInfoJsonObject.put("position_type", 2);
            }

            Map<String, Object> map = new HashMap<>();
            /**
             * 20240830  新增共享根目录
             *
             */

            for (Map.Entry<String, List<JSONObject>> entry : partsMap.entrySet()) {


                //填充报文内容
                String robotStation = entry.getKey();
                /**
                 * 如果三级工位的视觉共享路径是非空的优先使用三级工位，没有配置使用一级工位的共享路径
                 */
                Station stationByNo3 = receiveTaskService.getStationByNo(robotStation);
                String shareFolder = stationByNo3.getVisionShareFolder();
                if (StringUtils.isNotEmpty(shareFolder)) {
                    vision_share_folder = shareFolder;
                }

                //拼接发送路径
                String shortName = thirdLayerStationMap.get(robotStation).getStationShortName();
                String visionShareFolder = vision_share_folder + File.separator + shortName + File.separator;
                if (StringUtils.isNotEmpty(shareFolder)) {
                    visionShareFolder = shareFolder;
                }
                //替换{STATION_SHORT_NAME3}
                visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", stationByNo3.getStationShortName());
                if (!visionShareFolder.endsWith("\\")) {
                    visionShareFolder = visionShareFolder + "\\";
                }

                List<JSONObject> partsJsonList = entry.getValue();
                JSONArray partsJsonArray = JSON.parseArray(JSON.toJSONString(partsJsonList));


                //E.定义变量“startSorting报文”JSONObject startSortingJsonObject。通过当前三级工位编号从“三级工位发送报文集合”中获取。
                JSONObject startSortingJsonObject = station3SendMsgMap.get(robotStation);




                //F.如果“startSorting报文”为空，设置“status”为0、“message”为“OK”、“web_share_path”为系统参数“local_share_folder”的值、“data”属性为空JSONObject对象（new JSONObject）。
                if (null == startSortingJsonObject) {
                    startSortingJsonObject = new JSONObject();
                    startSortingJsonObject.put("status", 0);
                    startSortingJsonObject.put("message", "OK");
                    startSortingJsonObject.put("web_share_path", stationRunStatusService.getParam("local_share_folder"));
                    JSONObject startSortingDataJsonObject = new JSONObject();
                    startSortingDataJsonObject.put("robot_station", robotStation);
                    startSortingDataJsonObject.put("use_type", useType);
                    startSortingDataJsonObject.put("notify_complete", 1);
                    startSortingJsonObject.put("data", startSortingDataJsonObject);
                }

                JSONObject startSortingDataJsonObject = startSortingJsonObject.getJSONObject("data");
                JSONObject jsonObject = steelInfoJsonArray.getJSONObject(0);

                JSONArray steelInfo = startSortingDataJsonObject.getJSONArray("steel_info");
                if (null == steelInfo){
                    steelInfo = new JSONArray();
                }
                steelInfo.add(jsonObject);

                JSONArray parts = startSortingDataJsonObject.getJSONArray("parts");
                if (null == parts){
                    parts = new JSONArray();
                }
                parts.addAll(partsJsonArray);

                startSortingDataJsonObject.put("notify_complete", 1);
                startSortingDataJsonObject.put("steel_info", steelInfo);
                startSortingDataJsonObject.put("parts",parts );
                if (exposureTime != null) {
                    JSONObject camera = new JSONObject();
                    camera.put("exposure_time", exposureTime);
                    startSortingDataJsonObject.put("camera", camera);
                }

                startSortingJsonObject.put("vision_share_path", visionShareFolder);

                //L.将“startSorting报文”添加到“三级工位发送报文集合”中。
                station3SendMsgMap.put(robotStation,startSortingJsonObject);

                //M.将“拼接上子目录”的完整目录添加到“三级工位发送文件路径集合”中。
                station3SendFileUrlMap.put(robotStation,visionShareFolder);

                String detail = "当前工位可分拣[" + partsJsonArray.size() + "]个工件";
                keyFieldsMap.put("DETAIL", detail);
                Station thirdLayerStation = thirdLayerStationMap.get(robotStation);
                keyFieldsMap.put("STATION_NO3", thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName());

                Map<String, Object> mapNew = new HashMap<>();
                mapNew.put("DETAIL",detail);
                mapNew.put("STATION_NO3", thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName());
                keyFieldsMapAll.put(robotStation,mapNew);

                Map<String, Object> map1 = new HashMap<>();
                map1.put("STATION_NO3", robotStation);
                map1.put("DETAIL", visionShareFolder);
                log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】位置", stationNoL1, null, map1));
                //④　如果上面获取的二级工位实体中是否打码工位为true且是否虚拟钢板为true：
                //从二级工位实体中获取出“视觉报文发送器bean名称”。
                // 如果“视觉报文发送器bean名称”为空，使用Bean名称为“CodingVisionSenderService”的默认虚拟钢板打码视觉报文发送器实现类，
                // 否则使用“视觉报文发送器bean名称”对应的虚拟钢板打码视觉报文发送器实现类。
                //遍历每个三级工位实体，调用根据bean名称获取的虚拟钢板打码视觉报文发送器实现类。其中本地图片路径为空，钢板长宽为上面获取的虚拟托盘长宽。
                //根据发送结果，如果失败returnValue改为false。(与何工确认，没有返回值不需要做)
                // log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】开始处理", stationNoL1, null, keyFieldsMap));
                // DefaultVisionSenderService.OperationResult send = DefaultVisionSenderService.getSender(secondLayerStation.getSteelReadyBeanName(), SteelReadyVisionSenderService.class)
                //         .send(secondLayerStation, visionShareFolder, fileName, startSortingJsonObject, task_no, keyFieldsMap);
                // log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】完成处理", stationNoL1, null, keyFieldsMap));
                rootList.add(visionShareFolder);
            }



        }

        //(9)遍历“三级工位发送文件路径集合”，对于每条数据执行以下逻辑：
        station3SendFileUrlMap.forEach((key,value)->{
            JSONObject jsonObject = station3SendMsgMap.get(key);
            keyFieldsMap.put("DETAIL",keyFieldsMapAll.get(key).get("DETAIL"));
            keyFieldsMap.put("STATION_NO3",keyFieldsMapAll.get(key).get("STATION_NO3"));
            log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】开始处理", stationNoL1, null, keyFieldsMap));
            //①　调用“发送钢板就位信号发送器实现类”方法，发送startSorting报文。startSorting报文内容通过当前三级工位编号在“三级工位发送报文集合”中获取。发送路径当前记录的完整发送路径。
            DefaultVisionSenderService.OperationResult send = DefaultVisionSenderService.getSender(secondLayerStation.getSteelReadyBeanName(), SteelReadyVisionSenderService.class)
                    .send(secondLayerStation, value, fileName, jsonObject, taskAndParts.get(0).getTaskNo(), keyFieldsMap);
            log.debug(logService.formatMap("向视觉子系统发送【发送钢板就位信号】完成处理", stationNoL1, null, keyFieldsMap));
            /**
             * ②　redis中存储startsorting文件名称与托盘的关系。如果“二级工位”的“分拣策略”为“8考虑托盘偏载的分拣码盘”，
             * key为“iicpWeb:{入参“二级工位编号”}:{当前三级工位编号}:startSortingFile:{入参“托盘位置编号”}”，值为上面获取的“组装文件名（startSorting文件名称）”。
             */
            if (secondLayerStation.getSortingStrategy() == 8) {
                redisService.set("iicpWeb:" + station_no + ":" + key + ":" + "startSortingFile" + ":" + pallet_position_no, fileName);
            }
            //从“DefaultVisionSenderService.isCanInterviewMap”中删除key为当前记录完整发送路径的数据
            if (!"1".equals(visionInterfaceType)){
                for (int i = 0; i < rootList.size(); i++) {
                    String s = rootList.get(i);
                    String[] rootSplit = s.split("\\\\");
                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                }
            }
        });


        return returnValue;
    }

    public static void main(String[] args) {
        String str = "http://192.168.1.213:9999";
        System.out.println(str.substring(0, str.lastIndexOf(":")) + "/iicpWeb/vision/sendVisionFiles.do");
    }

    /**
     * 8.5.17.调用startSorting方法(第二批)
     *
     * @param task_no    任务编号
     * @param station_no 停靠位
     */
    public void startSorting(String task_no, String station_no) {
        String msg = "";
        //获取生产任务组编号
        String task_group_no = "";
        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByTaskNo(task_no);
        if(palletPreAllocatePartRealtimes.size()>0){
            task_group_no = palletPreAllocatePartRealtimes.get(0).getTask_group_no();
        }
        //从“托盘预分配工件实时表”中查询，组装成工件列表数据作为参数
        List<Map<String, Object>> partList = palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(task_group_no,
                station_no, null, null, 0);
        if (partList == null || partList.size() == 0) {
            msg = "未找到工件列表";
            return;
        }
        Station station = palletPreAllocatePartRealtimesService.getStationByNo(station_no);
        if (station == null) {
            msg = "未找到工件列表";
            return;
        }
        String casing_model = StringUtils.getStringValue(partList.get(0).get("casing_model"));
        if (StringUtils.isEmpty(casing_model)) {
            msg = "未获取到casing_model";
            return;
        }
        String vision_share_folder = station.getVisionShareFolder();

        //整理参数 List<Map<String, Object>> partList转成 List<PartsOfStation3> partsOfStation3List
        List<PartsOfStation3> partsOfStation3List = new ArrayList<>();
        Map<String, List<Part>> partsOfStation3TempMap = new HashMap<>();
        for (Map<String, Object> map : partList) {
            String partModel = StringUtils.getStringValue(map.get("part_model"));
            int sortNo = StringUtils.getIntegerValue(map.get("sort_number"));
            String sortStation = map.get("sort_station").toString();
            Part part = new Part();
            part.setPartModel(partModel);
            part.setSortNumber(sortNo);
            part.setSortStationNo3(sortStation);
            if (!partsOfStation3TempMap.containsKey(sortStation)) {
                List<Part> parts = new ArrayList<>();
                parts.add(part);
                partsOfStation3TempMap.put(sortStation, parts);
            } else {
                partsOfStation3TempMap.get(sortStation).add(part);

            }

        }
        partsOfStation3TempMap.forEach((k, v) -> {
            PartsOfStation3 partsOfStation3 = new PartsOfStation3();
            partsOfStation3.setSortingStationNo3(k);
            partsOfStation3.setParts(v);
            partsOfStation3List.add(partsOfStation3);
        });

//        for (Map.Entry<String, List<Part>> entry : partsOfStation3TempMap.entrySet()) {
//            String key = entry.getKey();
//            List<Part> value = entry.getValue();
//            PartsOfStation3 partsOfStation3 = new PartsOfStation3();
//            partsOfStation3.setSortingStationNo3(key);
//            partsOfStation3.setParts(value);
//            partsOfStation3List.add(partsOfStation3);
//        }
        //调用“下发startSorting文件公共方法”
        List<TaskAndParts> taskAndParts = new ArrayList<>();
        TaskAndParts taskAndParts1 = new TaskAndParts();
        taskAndParts1.setTaskNo(task_no);
        taskAndParts1.setCasingModel(casing_model);
        taskAndParts1.setPartsOfStation3List(partsOfStation3List);
        taskAndParts.add(taskAndParts1);
        startSorting(station_no, taskAndParts, vision_share_folder);
    }

}
