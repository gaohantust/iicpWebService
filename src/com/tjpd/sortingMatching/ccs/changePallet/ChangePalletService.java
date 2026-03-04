package com.tjpd.sortingMatching.ccs.changePallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletPullBackStrategy.PalletPullBackStrategy;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy;
import com.tjpd.extension.tzfj.SortingSystemDataInterfaceTransitionController;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.*;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.pallet.PalletCommonService;
import com.tjpd.sortingMatching.ccs.palletReady.service.PalletReadyService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingCompletedStation.SortingCompletedStationService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletBasicHistory.domain.PalletBasicHistory;
import com.tjpd.sortingMatching.palletBasicHistory.service.PalletBasicHistoryService;
import com.tjpd.sortingMatching.palletDelivered.domain.PalletDelivered;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import com.tjpd.sortingMatching.palletHalfBasic.domain.PalletHalfBasic;
import com.tjpd.sortingMatching.palletHalfBasic.service.PalletHalfBasicService;
import com.tjpd.sortingMatching.palletHalfPostStackPart.domain.PalletHalfPostStackPart;
import com.tjpd.sortingMatching.palletHalfPostStackPart.service.PalletHalfPostStackPartService;
import com.tjpd.sortingMatching.palletHalfPreStackPart.domain.PalletHalfPreStackPart;
import com.tjpd.sortingMatching.palletHalfPreStackPart.service.PalletHalfPreStackPartService;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.domain.PalletPostStackPartHistory;
import com.tjpd.sortingMatching.palletPostPtackPartHistory.service.PalletPostStackPartHistoryService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.palletToBeChanged.domain.PalletToBeChanged;
import com.tjpd.sortingMatching.palletToBeChanged.service.PalletToBeChangedService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.detectionResult.DetectionResultService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.*;

@Service
@Transactional
public class ChangePalletService extends CommonMethod {
    private final static Logger log = LoggerFactory.getLogger(ChangePalletService.class);
    private LogService logService = new LogService();
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletToBeChangedService palletToBeChangedService;
    @Autowired
    private PalletBasicHistoryService palletBasicHistoryService;
    @Autowired
    private DetectionResultService detectionResultService;
    @Autowired
    private PalletPullBackStrategy palletPullBackStrategy;
    @Autowired
    private DataInterfaceParamService dataInterfaceParamService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPostStackPartHistoryService palletPostStackPartHistoryService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletDeliveredService palletDeliveredService;
    @Autowired
    private SortingStrategy sortingStrategyService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ChangePalletPrintService changePalletPrintService;
    @Autowired
    private PalletHalfBasicService palletHalfBasicService;
    @Autowired
    private PalletReadyService palletReadyService;
    @Autowired
    private PalletHalfPostStackPartService palletHalfPostStackPartService;
    @Autowired
    private PalletHalfPreStackPartService palletHalfPreStackPartService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private SortingSystemDataInterfaceTransitionController sortingSystemDataInterfaceTransitionController;
    @Autowired
    private SortingCompletedStationService sortingCompletedStationService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private PalletCommonService palletCommonService;


    /**
     * 调用更换托盘逻辑
     *
     * @param pallet_position_ids
     * @param flag                1.人工点击【更换托盘】按钮
     *                            2.人工点击【批量更换托盘】按钮
     *                            3.拉走托盘策略调用
     *                            4.钢板分拣完成自动调起
     */

    public void changePallet(String pallet_position_ids, int flag, String part_model) {
        this.changePallet(pallet_position_ids, flag, part_model,null);
    }


    public void changePallet(String pallet_position_ids, int flag, String part_model,Map<String, Object> keyFieldsMap) {


        String mes = "";
        switch (flag) {
            case 1:
                mes = "人工点击【更换托盘】按钮";
                break;
            case 2:
                mes = "人工点击【批量更换托盘】按钮";
                break;
            case 3:
                mes = "拉走托盘策略调用";
                break;
            case 4:
                mes = "钢板分拣完成自动调起";
                break;
            case 5:
                mes = "人工分拣工位拉走料箱";
                break;
            case 6:
                mes = "PLC调用更换托盘";
                break;
            case 7:
                mes = "人工点击【拉走托盘】按钮";
                break;
            case 8:
                mes = "人工点击【批量拉走托盘】按钮";
                break;
            default:
                mes = "其他调用";
                break;
        }
        String[] pallet_position_idss = pallet_position_ids.split(",");
        for (String pallet_position_id : pallet_position_idss) {
            //监控中心日志----start
            String logStationNo = "XTJK";
            Map<String, Object> keyMap = keyFieldsMap==null?new HashMap<String, Object>():keyFieldsMap;
            keyMap.put("MODULE", "托盘记录");
            keyMap.put("PALLET_POSITION_NO", pallet_position_id);
//            keyMap.put("PALLET_NO", "");
            PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_id);
            if (palletPosition != null) {
                String palletPositionNoForKeyMap = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                keyMap.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
            }
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
            if (palletBasic != null) {
                keyMap.put("PALLET_NO", palletBasic.getPallet_no());
                keyMap.put("CCS_PALLET_NO", palletBasic.getCcs_pallet_no());
            }
           /* PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
            if (palletBasic != null) {
                keyMap.put("PALLET_NO", palletBasic.getPallet_no());
            }else{
                if(pallet_position_idss.length==1){
                    throw new BusinessException("code", "托盘未就绪，请刷新界面！");
                }else{
                    continue;
                }
            }*/
            //托盘更换给redis中存储托盘的更换方式为0 更换
            if(flag == 1 || flag == 2){
                redisService.set("iicpWeb:"+pallet_position_id+":palletChangeOrDrawAway","0");
            }
            //托盘更换给redis中存储托盘的更换方式为1 拉走
            if(flag == 7 || flag == 8){
                redisService.set("iicpWeb:"+pallet_position_id+":palletChangeOrDrawAway","1");
            }
           Station station3 = null;
            //获取该托盘的一级工位号
            StationPalletRelation stationPalletRelation = stationPalletRelationService.findByField("palletPositionId", pallet_position_id);
            if (stationPalletRelation != null) {
                String thirdLayerStationNo = stationPalletRelation.getStationId();
                if (StringUtils.isNotEmpty(thirdLayerStationNo)) {
                    Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                    station3 = stationService.findStation3(thirdLayerStation);
                    if (thirdLayerStation != null) {
                        logStationNo = StringUtils.isEmpty(thirdLayerStation.getStationNoL1()) ? logStationNo : thirdLayerStation.getStationNoL1();
                    }
                }
            }
            //监控中心日志----end

            Map<String, Object> palletInfo = palletBasicService.findByPalletPositionId(pallet_position_id);
            int is_virtual = StringUtils.getIntegerValue(palletInfo.get("is_virtual")); // 0否，1是
            String pallet_basic_id = StringUtils.getStringValue(palletInfo.get("id"));
            //获取托盘已码放数量与预码放数量。
            // “托盘基础信息表”中的“已码放数量”
            int palletized_qty = StringUtils.getIntegerValue(palletInfo.get("palletized_qty"));
            String sql = "select sum(pre_palletized_qty) pre_palletized_qty,sum(palletized_qty) palletized_qty from pallet_post_stack_part where pallet_basic_id = '" + pallet_basic_id + "'";
            List<Map<String, Object>> mapList = palletBasicService.findListBySql(sql, null);
            //根据托盘位置编号从“托盘基础信息表”、“托盘已码放工件信息表”获取所有的预码放数量的和为“预码放数量”
            int pre_palletized_qty = 0;
            if (mapList.size() > 0) {
                pre_palletized_qty = StringUtils.getIntegerValue(mapList.get(0).get("pre_palletized_qty"));
                palletized_qty = StringUtils.getIntegerValue(mapList.get(0).get("palletized_qty"));
            }
         /*   String[] palletDetailStr = palletPositionService.getPalletDetail(null, stationPalletRelation.getStationId());
            keyMap.put("PALLET_DETAIL", palletDetailStr);*/
            //①如果当前托盘是实物托盘；
            String palletChangeType = getParam("change_pallet_type");
            if (is_virtual == 0) {
                //如果预码放数量等于已码放数量，直接调用公共方法“插入托盘待更换表的公共方法”。
                if (pre_palletized_qty == palletized_qty) {
                    if("1".equals(palletChangeType)){
                        if (flag == 3 ){ //get返回无可用，调用拉走托盘策略
                            keyMap.put("detail","就绪状态设置为需更换");
                            writeLogInfo("托盘无法放置该工件，请尽快拉走实物托盘。待拉回空托盘后，在界面中点击更换托盘按钮，人工完成更换托盘。",logStationNo, "", new IicpResponseBody(),keyMap,0,100L,null);
                        }else{
                            keyMap.put("ACTION_VIEW_PALLET_PART",1);
                            log.info(logService.formatMap(mes + "，不调用接口，系统内模拟拉走托盘", logStationNo, "", keyMap));
                        }
                    }else{
                        log.info(logService.formatMap(mes + "，调用实际托盘的“通知更换/呼叫托盘”接口", logStationNo, "", keyMap));
                    }
                    boolean isBackPallet = true;
                    if (flag == 5){
                        isBackPallet = false;
                    }
                    if (flag == 3){
                        changePallet(pallet_position_id, part_model, logStationNo, station3, isBackPallet, "0", flag == 1 || flag == 2 ? "1" : "0");
                    }else if (flag == 7||flag == 8){
                        changePallet(pallet_position_id, null, logStationNo, station3, false, "0", flag == 1 || flag == 2 ? "1" : "0","1");
                    } else if (flag==6) {//南京大全项目：PLC请求更换托盘时，按照拉走托盘处理，拉走托盘不判断托盘中是否放置工件
                        changePallet(pallet_position_id, null, logStationNo, station3, isBackPallet, "1", flag == 1 || flag == 2 ? "1" : "0","1");
                    } else {
                        changePallet(pallet_position_id, null, logStationNo, station3, isBackPallet, "0", flag == 1 || flag == 2 ? "1" : "0");
                    }
                  /*  String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_id,keyMap);
                    keyMap.put("PALLET_DETAIL", palletDetailStr);*/
                   /*  String palletPartStr = palletPositionService.getPalletPart(pallet_position_id);
                   keyMap.put("PALLET_PART", palletPartStr);
                    keyMap.put("ACTION_VIEW_PALLET_PART", 1);*/
                   /* if (flag == 1 || flag == 2){
                        keyMap.put("ACTION_VIEW_PALLET_PART",1);
                    }*/
                } else if (pre_palletized_qty > palletized_qty) {
                    keyMap.put("DETAIL", "请耐心等待，工件码放完成后，自动启动更换托盘。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
                    log.info(logService.formatMap(mes + "，当前托盘已码放数量≠预码放数量，更新托盘就绪状态为“需更换”", logStationNo, "", keyMap));
                    //如果预码放数量大于已码放数量，将“托盘基础信息表”中“就绪状态”改为 “5（需更换）”
                    palletBasicService.updateStatus(pallet_position_id, 5);
                }

            } else {
                if (pre_palletized_qty == palletized_qty) {
                    //手动更换和保存结果的时候不传入工件型号
                    changePallet(pallet_position_id, null, logStationNo,station3,false);

                    String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_id, keyMap, "");
                    keyMap.put("PALLET_DETAIL", palletDetailStr);
                  /*  String palletPartStr = palletPositionService.getPalletPart(pallet_position_id);
                    keyMap.put("PALLET_PART", palletPartStr);
                    keyMap.put("ACTION_VIEW_PALLET_PART", 1);*/
                    if (flag == 1 || flag == 2) {
                        keyMap.put("ACTION_VIEW_PALLET_PART", 1);
                    }
                    log.info(logService.formatMap(mes + "，调用虚拟托盘的“通知更换/呼叫托盘”接口", logStationNo, "", keyMap));
                } else if (pre_palletized_qty > palletized_qty) {
                    //如果预码放数量大于已码放数量，则将“托盘基础信息表”中“就绪状态”改为 “5（需更换）”。
                    keyMap.put("DETAIL", "请耐心等待，工件码放完成后，自动启动更换托盘。若长时间未更换托盘，请进入“托盘状态预览”页面中人工确认工件码盘结果，以排除问题。");
                    log.info(logService.formatMap(mes + "，当前托盘已码放数量≠预码放数量，更新托盘就绪状态为“需更换”", logStationNo, "", keyMap));
                    palletBasicService.updateStatus(pallet_position_id, 5);
                }

            }
        }

    }

    /*
     * 插入托盘待更换表的公共方法
     *
     * 入参： pallet_position_id 拉走托盘位置ID,
     *       part_model 需拉回托盘的工件型号（页面按钮调用时此参数为空）
     *       logStationNo 一级工位编号
     *       station3 三级工位
     *       isBackPallet 是否拉回托盘（true 需要拉回，false 不需要拉回）
     *       destinations destination 拉走托盘目的地(0：默认，1：倒垛拉到立库)
     *                    trigger_opportunity 默认0，页面人工点击更换按钮调用时传入1。
     *                    isDrawAwayPallet 默认0，拉走时传入1。
     * */
    public void changePallet(String pallet_position_id, String part_model,String logStationNo,Station station3,boolean isBackPallet, String... destinations) {
        int destination = 0;
        int trigger_opportunity = 0;
        int isDrawAwayPallet = 0;
        if (destinations != null && destinations.length > 0) {
            destination = Integer.parseInt(destinations[0]);
        }
        if (destinations != null && destinations.length > 1) {
            trigger_opportunity = Integer.parseInt(destinations[1]);
        }
        if (destinations != null && destinations.length > 2) {
            isDrawAwayPallet = Integer.parseInt(destinations[2]);
        }
        logStationNo = StringUtils.isEmpty(logStationNo) ?"XTJK": logStationNo;
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        StandardParts standardParts = null;
        if (StringUtils.isNotEmpty(part_model)) {
            standardParts = standardPartsService.findByField("part_model", part_model);
        }
        //获取需初始化托盘的信息
        Map<String, Object> palletInfo = palletBasicService.findByPalletPositionId(pallet_position_id);
        //TODO 调用“按托盘回退工件”方法，如果预码放数量等于0,结束处理。
        //（9）调用《项目模块设计说明书(托盘处理)》中的“3.按托盘回退工件”方法。入参为：托盘位置编号、三级工位实体。
        palletCommonService.rollbackPartByPallet(pallet_position_id,station3);
        int pre_qty = StringUtils.getIntegerValue(palletInfo.get("pre_qty"));
        if(pre_qty==0&&isDrawAwayPallet==0){
            String pallet_basic_id = StringUtils.getStringValue(palletInfo.get("id"));
            palletPostStackPartService.deleteByPalletBasicId(pallet_basic_id);
            palletPreStackPartService.deleteByPalletBasicId(pallet_basic_id);
            if (station3.getSortingStrategy()==8){
                log.debug(logService.formatMap("空托盘不能更换，直接调用就绪托盘", logStationNo, null, keyFieldsMap));
                initPalletReady(logStationNo, palletInfo);
            }else{
                PalletBasic palletBasic = palletBasicService.findByID(pallet_basic_id);
                palletBasic.setStatus(1);
                palletBasicService.save(palletBasic);
            }
            return;
        }
        //判断待更换表中是否存在当前需更换托盘
        String getSql = "select * from pallet_to_be_changed where take_away_pallet_position_id = '"+pallet_position_id+"'";
        List<Map<String,Object>> palletToBeChangedList = palletToBeChangedService.getPallet(getSql);
//        PalletToBeChanged palletToBeChanged = palletToBeChangedService.findByField("take_away_pallet_position_id", pallet_position_id);
//        if (palletToBeChanged == null) {
        if (palletToBeChangedList == null || palletToBeChangedList.size() == 0) {

            //更新托盘工件预分配实时表中的相关字段
            // palletPreAllocatePartRealtimesService.updatePalletAndStatus(pallet_position_id);

            //是否为虚拟托盘   0否，1是。
            int is_virtual = StringUtils.getIntegerValue(palletInfo.get("is_virtual"));
            if (is_virtual == 0) {//实际托盘
                //获取拉回托盘的信息.（4）如果入参的“是否拉回托盘”为“true”,则调用《项目模块设计说明书(托盘拉回策略)》文档中的主类方法，
                // 获取拉回托盘map对象（包含拉回托盘位置ID，拉回中控托盘编号和拉回托盘类型ID）。
                //拉回托盘位置ID
                String back_pallet_position_id = "";
                //拉回中控托盘编号
                String back_ccs_pallet_no = "";
                //拉回托盘类型ID
                String back_pallet_type_id = "";
                if (isBackPallet) {
                    List<Map<String, Object>> backPallets = palletPullBackStrategy.getBackPallets(pallet_position_id, standardParts, null);
                    if (!backPallets.isEmpty()) {
                        for (Map<String, Object> backPallet : backPallets) {
                            back_pallet_position_id += StringUtils.getStringValue(backPallet.get("back_pallet_position_id")) + ",";
                            back_ccs_pallet_no += StringUtils.getStringValue(backPallet.get("back_ccs_pallet_no")) + ",";
                            back_pallet_type_id += StringUtils.getStringValue(backPallet.get("back_pallet_type_id")) + ",";
                        }
                        back_pallet_position_id = back_pallet_position_id.substring(0, back_pallet_position_id.length() - 1);
                        back_ccs_pallet_no = StringUtils.isEmpty(back_ccs_pallet_no) ? "" : back_ccs_pallet_no.substring(0, back_ccs_pallet_no.length() - 1);
                        back_pallet_type_id = back_pallet_type_id.substring(0, back_pallet_type_id.length() - 1);
                    }
                }


                //插入托盘待更换表
                PalletToBeChanged palletToBeChangedNew = new PalletToBeChanged();
                palletToBeChangedNew.setId(UUIDGenerator.getUUID());
                if (destinations != null && destinations.length > 0) {
                    palletToBeChangedNew.setDestination(destination);
                }
                //拉走托盘位置ID
                palletToBeChangedNew.setTake_away_pallet_position_id(pallet_position_id);
                //拉走托盘类型ID
                palletToBeChangedNew.setTake_away_pallet_type_id(StringUtils.getStringValue(palletInfo.get("pallet_type_id")));
                //拉走托盘基础信息表ID
                palletToBeChangedNew.setTake_away_pallet_basic_id(StringUtils.getStringValue(palletInfo.get("id")));
                //是否虚拟托盘
                palletToBeChangedNew.setIs_virtual(0);
                if (isDrawAwayPallet==0){
                    //拉回托盘位置ID
                    palletToBeChangedNew.setBack_pallet_position_id(back_pallet_position_id);
                }else{
                    palletToBeChangedNew.setBack_pallet_position_id("");
                }
                //拉回中控托盘编号
                palletToBeChangedNew.setBack_ccs_pallet_no(back_ccs_pallet_no);
                //拉回托盘类型ID
                palletToBeChangedNew.setBack_pallet_type_id(back_pallet_type_id);
                //触发换盘时机 0:系统判断换盘，1：人工点击按钮换盘
                palletToBeChangedNew.setTrigger_opportunity(trigger_opportunity);
                palletToBeChangedService.save(palletToBeChangedNew);

                //修改【托盘基础信息表】中状态等于待更换（2）。
                palletBasicService.updateStatus(pallet_position_id, 2);
                //（6）获取“分拣策略”。
                // 根据入参“拉走托盘位置ID”从“工位托盘关系表”中查询一个三级工位ID，
                // 根据三级工位ID调用“调取缓存数据通用方法”中的getStationByNo方法获取三级工位实体数据。获取三级工位实体数据中的“分拣策略”。
                Integer sortingStrategy = null;
                if (station3 != null) {
                    if (station3.getIsSortingType()) {
                        sortingStrategy = station3.getSortingStrategy();
                    }
                    if (station3.getIsStackType()) {
                        sortingStrategy = station3.getSortingStrategyOfSortingType();
                    }
                }else {
                    List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(pallet_position_id);
                    if (stationPalletRelations.size() > 0) {
                        String stationId = stationPalletRelations.get(0).getStationId();
                        Station stationByNo = palletBasicService.getStationByNo(stationId);
                        int sortingStrategyOfSortingType = stationByNo.getSortingStrategyOfSortingType();
                        sortingStrategy = stationByNo.getSortingStrategy();
                    }
                }
                if (sortingStrategy!=null&&sortingStrategy >= 50) {
                    //重新规划回退工件。如果“分拣策略”为按需分拣（分拣策略值大于等于50），
                    // 调用“按托盘回退托盘上的工件”方法，入参托盘位置编号为入参“拉走托盘位置ID”。
                    // 再调用项目模块设计说明书(分拣策略码盘策略)文档中“托盘就位或托盘区域回退时执行的按需分拣策略”方法。入参请求ID为空，内部托盘编号为上面获取的托盘编号。

                    String pallet_no = StringUtils.getStringValue(palletInfo.get("pallet_no"));
                    detectionResultService.rollbackPalletPartByPallet(pallet_position_id);
                    sortingStrategyService.execute("", pallet_no, "");
                }
            } else {//虚拟托盘
                //插入托盘待更换表
                PalletToBeChanged palletToBeChangedNew = new PalletToBeChanged();
                palletToBeChangedNew.setId(UUIDGenerator.getUUID());
                //拉走托盘位置ID
                palletToBeChangedNew.setTake_away_pallet_position_id(pallet_position_id);
                //拉走托盘类型ID
                palletToBeChangedNew.setTake_away_pallet_type_id(StringUtils.getStringValue(palletInfo.get("pallet_type_id")));
                //拉走托盘基础信息表ID
                palletToBeChangedNew.setTake_away_pallet_basic_id(StringUtils.getStringValue(palletInfo.get("id")));
                //是否虚拟托盘
                palletToBeChangedNew.setIs_virtual(1);

//                palletToBeChangedService.save(palletToBeChangedNew);
                palletToBeChangedService.addPallet(palletToBeChangedNew);
                //修改【托盘基础信息表】中状态等于待更换（2）。
                palletBasicService.updateStatus(pallet_position_id, 2);
            }
            redisService.del("iicpWeb:"+pallet_position_id+":palletChangeOrDrawAway");
        } else {
            log.info(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】当前托盘正在更换处理中，请耐心等待！", logStationNo, null, keyFieldsMap));
        }
        // }
    }

    private void initPalletReady(String logStationNo, Map<String, Object> palletInfo) {
        String pallet_basic_id = StringUtils.getStringValue(palletInfo.get("id"));
        String pallet_position_id = StringUtils.getStringValue(palletInfo.get("pallet_position_id"));
        String pallet_no = StringUtils.getStringValue(palletInfo.get("pallet_no"));
        String pallet_type_id = StringUtils.getStringValue(palletInfo.get("pallet_type_id"));
        String pallet_usage = StringUtils.getStringValue(palletInfo.get("pallet_usage"));
        //删除托盘基础表数据
        if (StringUtils.isNotEmpty(pallet_basic_id)){
            palletBasicService.delete(pallet_basic_id);
            JSONObject jsonObjectData = new JSONObject();
            jsonObjectData.put("request_code",UUIDGenerator.getUUID());
            jsonObjectData.put("request_name", "空托盘就绪");
            jsonObjectData.put("request_time", DateUtils.getDate2());
            JSONObject request_data = new JSONObject();
            JSONArray pallets = new JSONArray();
            JSONObject data = new JSONObject();
            data.put("pallet_position_no",pallet_position_id);
            data.put("pallet_no","");
            data.put("pallet_status",0);
            data.put("pallet_size_type",pallet_type_id);
            data.put("pallet_usage",pallet_usage);
            pallets.add( data);
            request_data.put("pallets",pallets);
            jsonObjectData.put("request_data",request_data);
            new Thread(() -> {
                palletReadyService.process(jsonObjectData, null, logStationNo,"3");
            }).start();
        }
    }

    /**
     * 9.17.1.插入托盘待更换表的公共方法重载
     * @param palletPositionList 拉走托盘位置列表
     * @param part_model  需拉回托盘的工件型号（页面按钮调用时此参数为空）
     * @param destination 目的地（倒垛拉入立库传1）
     * @param backPallet 拉回托盘位置
     * */
    public void changePallet(List<String> palletPositionList,String part_model,int destination,List<String>  backPallet,Station station3){
        //遍历入参的拉走托盘位置列表：
        if(palletPositionList != null && palletPositionList.size() > 0){
            for(int i=0;i<palletPositionList.size();i++){
                //(1)获取需初始化托盘的信息。通过位置id，【托盘位置配置表】、【托盘类型配置表】、【托盘基础信息表】联表查询，获取该位置对应的托盘信息。
                String palletPositionId = palletPositionList.get(i);
                Map<String, Object> palletInfo = palletBasicService.findByPalletPositionId(palletPositionId);
                if(palletInfo == null || palletInfo.isEmpty()){
                    continue;
                }
                //(2)判断待更换表中是否存在当前需更换托盘。根据托盘id，查下【托盘待更换表】中是否存在，如果存在直接退出当前循环，继续处理下一个拉走托盘，如果不存在执行以下逻辑：
                String palletId = StringUtils.getStringValue(palletInfo.get("id"));

                boolean b = redisService.synchronizedSetKey(Global.redis_takeAwayPalletPositionId + palletId, "", 60);
                if (!b){
                    continue;
                }
                // PalletToBeChanged palletToBeChanged = palletToBeChangedService.findByField("take_away_pallet_basic_id",palletId);
                // if(palletToBeChanged != null){
                //     continue;
                // }
                //(3)如果当前托盘位置不是“拉走托盘位置列表”中最后一个拉走托盘，则组织并处理数据。托盘信息插入【托盘待更换表】，修改【托盘基础信息表】中状态等于待更换（2），注意拉回托盘相关信息为空。
                //插入托盘待更换表
                PalletToBeChanged palletToBeChangedNew = new PalletToBeChanged();
                palletToBeChangedNew.setId(UUIDGenerator.getUUID());
                palletToBeChangedNew.setDestination(destination);
                //拉走托盘位置ID
                palletToBeChangedNew.setTake_away_pallet_position_id(palletPositionId);
                //拉走托盘类型ID
                palletToBeChangedNew.setTake_away_pallet_type_id(StringUtils.getStringValue(palletInfo.get("pallet_type_id")));
                //拉走托盘基础信息表ID
                palletToBeChangedNew.setTake_away_pallet_basic_id(palletId);
                //是否虚拟托盘
                palletToBeChangedNew.setIs_virtual(0);
                //拉回托盘位置ID
                String back_pallet_position_id = "";
                //拉回中控托盘编号
                String back_ccs_pallet_no = "";
                //拉回托盘类型ID
                String back_pallet_type_id = "";

                if(i == palletPositionList.size()-1){
                    //(4)如果当前托盘位置是“拉走托盘位置列表”中最后一个拉走托盘，则执行以下逻辑：
                    //①　获取拉回托盘的信息。调用《项目模块设计说明书(托盘拉回策略)》文档中的主类方法（入参：拉走托盘位置id，需要拉回托盘的工件信息，拉回托盘位置编号），获取拉回托盘List<map<String,Object>>对象列表（每个对象包含拉回托盘位置ID，拉回中控托盘编号和拉回托盘类型ID）。
                    //②　组织并处理数据。托盘信息插入【托盘待更换表】，其中拉走托盘目的地为入参的目的地，修改【托盘基础信息表】中状态等于待更换（2）。注：遍历拉回托盘列表，将托盘位置编号，托盘类型和中控托盘编号通过逗号拼接存储到“托盘带更换表”。
                    StandardParts standardParts = null;
                    if (StringUtils.isNotEmpty(part_model)) {
                        standardParts = standardPartsService.findByField("part_model", part_model);
                    }
                    List<Map<String, Object>> backPallets = palletPullBackStrategy.getBackPallets(palletPositionId, standardParts,backPallet);
                    if (backPallets != null && backPallets.size() > 0) {
                        for (Map<String, Object> backPalletMap : backPallets) {
                            back_pallet_position_id += StringUtils.getStringValue(backPalletMap.get("back_pallet_position_id")) + ",";
                            back_ccs_pallet_no += StringUtils.getStringValue(backPalletMap.get("back_ccs_pallet_no")) + ",";
                            back_pallet_type_id += StringUtils.getStringValue(backPalletMap.get("back_pallet_type_id")) + ",";
                        }
                        if(StringUtils.isNotEmpty(back_pallet_position_id) && back_pallet_position_id.endsWith(",")){
                            back_pallet_position_id = back_pallet_position_id.substring(0, back_pallet_position_id.length()-1);
                        }
                        if(StringUtils.isNotEmpty(back_ccs_pallet_no) && back_ccs_pallet_no.endsWith(",")){
                            back_ccs_pallet_no = back_ccs_pallet_no.substring(0, back_ccs_pallet_no.length()-1);
                        }
                        if(StringUtils.isNotEmpty(back_pallet_type_id) && back_pallet_type_id.endsWith(",")){
                            back_pallet_type_id = back_pallet_type_id.substring(0, back_pallet_type_id.length()-1);
                        }
                    }
                }
                //拉回托盘位置ID
                palletToBeChangedNew.setBack_pallet_position_id(back_pallet_position_id);
                //拉回中控托盘编号
                palletToBeChangedNew.setBack_ccs_pallet_no(back_ccs_pallet_no);
                //拉回托盘类型ID
                palletToBeChangedNew.setBack_pallet_type_id(back_pallet_type_id);
                palletToBeChangedService.save(palletToBeChangedNew);
                //修改【托盘基础信息表】中状态等于待更换（2）。
                palletBasicService.updateStatus(palletPositionId, 2);

                //（6）获取“分拣策略”。
                // 根据入参“拉走托盘位置ID”从“工位托盘关系表”中查询一个三级工位ID，
                // 根据三级工位ID调用“调取缓存数据通用方法”中的getStationByNo方法获取三级工位实体数据。获取三级工位实体数据中的“分拣策略”。
                Integer sortingStrategy = null;
                if (station3 != null) {
                    if (station3.getIsSortingType()) {
                        sortingStrategy = station3.getSortingStrategy();
                    }
                    if (station3.getIsStackType()) {
                        sortingStrategy = station3.getSortingStrategyOfSortingType();
                    }
                }else {
                    List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findByPallePositionId(palletPositionId);
                    if (stationPalletRelations.size() > 0) {
                        String stationId = stationPalletRelations.get(0).getStationId();
                        Station stationByNo = palletBasicService.getStationByNo(stationId);
                        int sortingStrategyOfSortingType = stationByNo.getSortingStrategyOfSortingType();
                        sortingStrategy = stationByNo.getSortingStrategy();
                    }
                }
                if (sortingStrategy >= 50) {
                    //重新规划回退工件。如果“分拣策略”为按需分拣（分拣策略值大于等于50），
                    // 调用“按托盘回退托盘上的工件”方法，入参托盘位置编号为入参“拉走托盘位置ID”。
                    // 再调用项目模块设计说明书(分拣策略码盘策略)文档中“托盘就位或托盘区域回退时执行的按需分拣策略”方法。入参请求ID为空，内部托盘编号为上面获取的托盘编号。

                    String pallet_no = StringUtils.getStringValue(palletInfo.get("pallet_no"));
                    detectionResultService.rollbackPalletPartByPallet(palletPositionId);
                    sortingStrategyService.execute("", pallet_no, "");
                }
            }
        }
    }


    /**
     * 通知更换/呼叫托盘(包括自动模式和手动模式)
     * @param pallet_no
     * @param list
     * @param pallet_state
     * @return
     */
    public boolean changePalletReport(String pallet_no, List<Map<String, Object>> list, String pallet_state) {
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
        SimpleDateFormat sdf = new SimpleDateFormat();
        //④　根据传来的信息，组装报文。
        IicpRequestBody sanyRequestBody = new IicpRequestBody();
        String requestId = UUIDGenerator.getUUID();
        sanyRequestBody.setRequest_code(requestId);
        sanyRequestBody.setRequest_data(sdf.format(new Date()));
        sanyRequestBody.setRequest_name("通知更换/呼叫托盘");
        sanyRequestBody.setRequest_data(list.get(0));
        sanyRequestBody.setCLEAR_URL(sendURL);

        String ccs_pallet_no = "";
        String pallet_status = "";

        //监控中心日志----start
        String logStationNo = "XTJK";

        List<String> stationNo3List = new ArrayList<>();
        String palletPositionNoForKeyMap = "";
        String cssPalletNoForKeyMap = "";
        String detailForKeyMap = "";

        //监控中心日志----end
        String palletPositionNo = "";
        PalletPosition palletPosition = new PalletPosition();
        if (!list.isEmpty()) {
            List<String> takeAwayReasonList = new ArrayList<>();
            String changePalletType = palletBasicService.getParam("change_pallet_type");
            for (Map<String, Object> map : list) {
                List<Map<String, Object>> take_away_pallets = (List<Map<String, Object>>) map.get("take_away_pallets");
                ccs_pallet_no = StringUtils.getStringValue(take_away_pallets.get(0).get("pallet_no"));
                //监控中心日志----start
                palletPositionNo = StringUtils.getStringValue(take_away_pallets.get(0).get("pallet_position_no"));
                palletPosition = palletPositionService.findByField("pallet_position_no", palletPositionNo);
                List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", palletPosition.getId());
                if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                    for (StationPalletRelation spr : stationPalletRelationList) {
                        String thirdLayerStationNo = spr.getStationId();
                        Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                        logStationNo = thirdLayerStation.getStationNoL1();
                        sanyRequestBody.setStationNo1(logStationNo);
                        String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                        stationNo3List.add(stationNo3ForKeyMap);
                    }
                }
                palletPositionNoForKeyMap += palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                if (StringUtils.isNotEmpty(ccs_pallet_no))
                    cssPalletNoForKeyMap += ccs_pallet_no + ", ";
                String pallet_state_str = dictionaryService.replace("pallet_state", pallet_state);
                detailForKeyMap += "托盘就绪状态为" + pallet_state_str + ", ";
                String takeAwayReason = StringUtils.getStringValue(redisService.get(Global.redis_pullAwayPallet + palletPositionNo));
                if(StringUtils.isNotEmpty(takeAwayReason)){
                    takeAwayReasonList.add(takeAwayReason);
                }
                //监控中心日志----end
                /**
                 * 获取“当前托盘中的物料型号摞列表”。
                 * “托盘预码放工件信息表”、（PALLET_PRE_STACK_PART） as apps,
                 * “托盘已码放工件信息表”（PALLET_POST_STACK_PART）as bpps,
                 * 与“托盘基础信息表” （PALLET_BASIC）as pb
                 * 关联查询“
                 *  放置工件型号”、 bpps.part_model,
                 * “已码放工件数量”、bpps.palletized_qty,
                 * “工件放置点X坐标” apps.put_x,
                 * 和“工件放置点Y坐标”。 apps.put_y
                 * 关联条件：
                 * “托盘预码放工件信息表”的“托盘基础信息表id”等于“托盘基础信息表”的id，
                 * “托盘已码放工件信息表”的“id”等于“托盘预码放工件信息表”的id。
                 * 查询条件：“托盘编号”为上面获取的“托盘编号”，“托盘位置ID”为上面获取的“托盘位置编号”。
                 */
                String sql = "select bpps.part_model, bpps.palletized_qty, apps.put_x, apps.put_y,apps.place_angle,apps.put_height from PALLET_PRE_STACK_PART apps, PALLET_POST_STACK_PART bpps, " +
                        "PALLET_BASIC pb where apps.pallet_basic_id = pb.id and bpps.id = apps.id  and pb.pallet_position_id = '" + palletPositionNo + "'";
                if (StringUtils.isEmpty(pallet_no)){
                    sql += " and pb.pallet_no is null";
                }else {
                    sql += " and pb.pallet_no = '" + pallet_no + "' ";
                }
                sql += " and bpps.palletized_qty >0";

                List<Map<String, Object>> mapList = palletPostStackPartService.findListBySql(sql, null);
                if (mapList != null && !mapList.isEmpty()) {
                    ArrayList<Map<String, Object>> mapArrayList = new ArrayList<>();
                    for (Map<String, Object> itemMap : mapList) {
                        LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
                        hashMap.put("materialModel", itemMap.get("part_model"));
                        hashMap.put("materialModelQty", itemMap.get("palletized_qty"));
                        hashMap.put("takePhotosX", itemMap.get("put_x"));
                        hashMap.put("takePhotosY", itemMap.get("put_y"));
                        hashMap.put("takePhotosR", itemMap.get("place_angle"));
                        hashMap.put("takePhotosHeight", itemMap.get("put_height"));
                        mapArrayList.add(hashMap);
                    }
                    take_away_pallets.get(0).put("materialPiles", mapArrayList);
                }



            }
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
            keyFieldsMap.put("REQUEST_ID", requestId);
            keyFieldsMap.put("MODULE", "");
            keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
            keyFieldsMap.put("PALLET_POSITION_NO", palletPositionNoForKeyMap);
            keyFieldsMap.put("PALLET_NO", StringUtils.isEmpty(pallet_no)?"":pallet_no);
            String[] takeAwayReasonArray = takeAwayReasonList.toArray(new String[takeAwayReasonList.size()]);
            keyFieldsMap.put("DETAIL",takeAwayReasonArray);
            if("1".equals(changePalletType)){ //手动模式
                log.debug(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】-----手动模式", logStationNo, null, keyFieldsMap));
                //处理托盘数据公共方法
                handlePalletToBeChangedData(palletPositionNo);
                palletToBeChangedService.flush();
                //调用托盘就绪核心方法
                Map<String, LinkedHashMap<String, Object>> keyFieldsMap2 = new HashMap<>();
                JSONObject jsonObject = new JSONObject();
                JSONObject jsonObjectSub0 = new JSONObject();
                jsonObject.put("request_code",sanyRequestBody.getRequest_code());
                JSONArray pallets = new JSONArray();
                JSONObject jsonObjectSub = new JSONObject();
                jsonObjectSub.put("pallet_position_no", palletPositionNo);
                jsonObjectSub.put("pallet_no","");
                jsonObjectSub.put("pallet_status",0);
                PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
                String sizeTypeNo = "";
                if(palletType!=null){
                    sizeTypeNo = palletType.getSize_type_no();
                }
                jsonObjectSub.put("pallet_size_type",sizeTypeNo);
                jsonObjectSub.put("pallet_usage",0);
                jsonObjectSub.put("partlist",new JSONArray());
                pallets.add(jsonObjectSub);
                jsonObjectSub0.put("pallets",pallets);
                jsonObject.put("request_data",jsonObjectSub0);
                palletReadyService.process(jsonObject,keyFieldsMap2, logStationNo,"1");
            }else{//自动模式
                log.debug(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】-----自动模式", logStationNo, null, keyFieldsMap));
                //⑤　发送报文。
                //获取发送URL、数据接口名称、分组编号、重试周期和重试次数。
                String interfaceUrl = palletBasicService.getInterfaceUrl("1108", logStationNo, "0".equals(changePalletType)?true:false); //发送URL
                sanyRequestBody.setRESEND_URL(interfaceUrl);

                DataInterfaceParam dataInterfaceParam = dataInterfaceParamService.findByID("1108");
                String interfaceName = dataInterfaceParam.getInterfaceName();//数据接口名称reportReplacePallet.do
                String groupNo = dataInterfaceParam.getGroupNo();//分组编号
                int retryDuration = dataInterfaceParam.getRetryDuration();//重试周期
                int retryTimes = dataInterfaceParam.getRetryTimes();        //重试次数。
                String sendString = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
                if (!StringUtils.isEmpty(cssPalletNoForKeyMap) && cssPalletNoForKeyMap.trim().endsWith(",")) {
                    cssPalletNoForKeyMap = cssPalletNoForKeyMap.trim().substring(0, cssPalletNoForKeyMap.trim().length() - 1);
                }
                keyFieldsMap.put("CCS_PALLET_NO", cssPalletNoForKeyMap == null ? "" : cssPalletNoForKeyMap);
                if (StringUtils.isNotEmpty(interfaceUrl)) {
                    log.debug(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】-----接口路径不是空", logStationNo, null, keyFieldsMap));
                    //监控中心日志----start

                    String requestData = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
                    palletPositionNoForKeyMap = palletPositionNoForKeyMap.replace("#*#*", " ");
                    cssPalletNoForKeyMap = cssPalletNoForKeyMap.trim();
                    if (!StringUtils.isEmpty(cssPalletNoForKeyMap)&&cssPalletNoForKeyMap.trim().endsWith(",")){

                        cssPalletNoForKeyMap = cssPalletNoForKeyMap.trim().substring(0,cssPalletNoForKeyMap.trim().length() - 1);
                    }
                    detailForKeyMap = detailForKeyMap.trim();
                    if (detailForKeyMap.endsWith(",")) {
                        detailForKeyMap = detailForKeyMap.substring(0, detailForKeyMap.length() - 1);
                    }
                    IicpResponseBody responseBody = new IicpResponseBody();
                    try {
                        sanyRequestBody.setStationNo1(logStationNo);
                        requestData = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
                        log.debug(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】-----发送更换托盘接口开始", logStationNo, null, keyFieldsMap));
                        responseBody = palletBasicService.sendMESReportPost(interfaceUrl, sanyRequestBody, "1108");
                        log.debug(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】-----发送更换托盘接口结束", logStationNo, null, keyFieldsMap));
                        String status = responseBody.getResponse_result();
                        String palletDetailStr = palletPositionService.getPalletDetail2(palletPositionNo,keyFieldsMap,"");
                        keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                        if ("0".equals(status)) {
                            keyFieldsMap.put("MODULE", "托盘记录");
                            keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                            //发送成功
                            log.info(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】通知更换托盘发送成功，等待就绪托盘", logStationNo, requestData + JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                            /**
                             * c.如果给中控发送成功，则将拉回托盘位置ID、拉回中控托盘编号、拉回托盘类型ID
                             * 和柔性托盘位置组等字段插入到“托盘已呼叫表”。
                             */
                            Map<String, Object> map = list.get(0);
                            List<Map<String, Object>> back_pallets = (List<Map<String, Object>>) map.get("back_pallets");
                            for (int i = 0; i < back_pallets.size(); i++) {
                                Map<String, Object> back_palletsMap = back_pallets.get(i);
                                if (back_palletsMap == null) {
                                    continue;
                                }
                                //获取托盘位置编号
                                String back_pallet_position_no = StringUtils.getStringValue(back_palletsMap.get("back_pallet_position_no"));
                                //获取中控托盘编号
                                String back_pallet_no = StringUtils.getStringValue(back_palletsMap.get("back_pallet_no"));
                                //获取托盘尺寸类型
                                String pallet_type = StringUtils.getStringValue(back_palletsMap.get("pallet_type"));
                                //获取柔性托盘位置组
                                palletPosition = palletPositionService.findByID(back_pallet_position_no);
                                String flexible_position_group = palletPosition.getFlexible_position_group();
                                //保存到托盘已呼叫表
                                PalletDelivered delivered = palletDeliveredService.findByID(back_pallet_position_no);
                                if (delivered!= null){
                                    palletDeliveredService.delete(back_pallet_position_no);
                                }
                                PalletDelivered palletDelivered = new PalletDelivered();
                                palletDelivered.setId(back_pallet_position_no);
                                palletDelivered.setPallet_position_no(back_pallet_position_no);
                                palletDelivered.setFlexible_position_group(flexible_position_group);
                                palletDelivered.setPallet_type_id(pallet_type);
                                palletDelivered.setCcs_pallet_no(back_pallet_no);
                                if (StringUtils.isNotEmpty(back_pallet_no)){
                                    PalletHalfBasic palletHalfBasic = palletHalfBasicService.findByField("ccs_pallet_no", back_pallet_no);
                                    palletDelivered.setPallet_no(palletHalfBasic.getPallet_no());
                                }
                                palletDeliveredService.save(palletDelivered);
                            }
                        } else {
                            PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                            palletBasic.setStatus(4);
                            palletBasicService.save(palletBasic);
                            //发送失败
                            keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(responseBody,interfaceUrl));
                            responseBody.setStationNo1(sanyRequestBody.getStationNo1());
                            log.error(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】通知更换托盘发送失败", logStationNo, requestData +  ("404".equals(responseBody.getResponse_result())?(String)responseBody.getResponse_data():JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                            if("404".equals(responseBody.getResponse_result())) {
                                String sql = "select 1 from send_failure_messages where interface_id = '1108' and need_send = 1 and business_key ='"+palletPositionNo+"'";
                                List<Map<String, Object>> mapList =  palletBasicService.findListBySql(sql, null);
                                if(mapList.isEmpty()){
                                    SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                    sendFailureMessages.setId(ID);
                                    sendFailureMessages.setSend_to_system(Integer.parseInt(groupNo));
                                    sendFailureMessages.setInterface_id("1108");
                                    sendFailureMessages.setBusiness_key(palletPositionNo);
                                    sendFailureMessages.setTrigger_interface_id("");
                                    sendFailureMessages.setPending_content(sendString);
                                    sendFailureMessages.setPending_url(interfaceUrl);
                                    sendFailureMessages.setNeed_send(1);
                                    sendFailureMessages.setFirst_sent_time(new Date());
                                    sendFailureMessages.setLast_sent_time(new Date());
                                    sendFailureMessages.setSent_times(0);
                                    sendFailureMessages.setStation_no1(logStationNo);
                                    keyFieldsMap.remove("ERROR");
                                    sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                    sendFailureMessagesService.save(sendFailureMessages);
                                }
                            }

                            return false;
                        }
                        /**
                         * e.从redis中删除key为“iicpWeb:jointGrab:partNotPutPallets:{上面获取的“托盘编号”}:*”。
                         */
                        redisService.del("iicpWeb:jointGrab:partNotPutPallets:"+pallet_no);
                    } catch (Exception e) {
                        PalletBasic palletBasic = palletBasicService.findByID(pallet_no);
                        if(palletBasic!=null){
                            palletBasic.setStatus(4);
                            palletBasicService.save(palletBasic);
                        }
                        //发送失败
                        keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                        log.error(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】出现问题", logStationNo, requestData + JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue), keyFieldsMap));
                        return false;
                    }
                } else {
                    log.warn(logService.formatMap("请维护《通知更换/呼叫托盘》数据接口参数", logStationNo, null, keyFieldsMap));
                }
            }
            log.debug(logService.formatMap("向中控子系统发送【通知更换/呼叫托盘】方法结束", logStationNo, null, keyFieldsMap));
        }
        return true;
    }

    /**
     * 判断是否需要呼叫空托盘
     * @param type station:按照1/2/3级工位获取托盘位置，pallet_positions:按照托盘位置编号获取
     * @param data 工位编号 或者 逗号分隔的托盘位置编号
     */
    public List<String> isNeedChangePallet(String type,String data){
        String logStationNo = "XTJK";
        List<String> needChangePostionNoList = new ArrayList<>();
        List<SendFailureMessages> sendFailureMessagesList = sendFailureMessagesService.findListByField("interface_id", "1108");
        if ("pallet_positions".equals(type)) {
            String [] palletPositionNos = data.split(",");
            for (String palletPositionNo : palletPositionNos){
                List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findListByField("palletPositionId", palletPositionNo);
                String stationId = stationPalletRelations.get(0).getStationId();
                Station station = stationPalletRelationService.getStationByNo(stationId);
                logStationNo = station.getStationNoL1();
                //如果异常重发表里已经存在当前托盘位置号的数据了，就不在呼叫空托盘了
                if (!sendFailureMessagesList.isEmpty()){
                    for (SendFailureMessages sendFailureMessages : sendFailureMessagesList) {
                        String pending_content = sendFailureMessages.getPending_content();
                        JSONObject jsonObject = JSON.parseObject(pending_content);
                        JSONObject request_data1 = jsonObject.getJSONObject("request_data");
                        JSONArray take_away_pallets1 = request_data1.getJSONArray("take_away_pallets");
                        for (int i = 0; i < take_away_pallets1.size(); i++) {
                            JSONObject object = take_away_pallets1.getJSONObject(i);
                            String pallet_position_no = object.getString("pallet_position_no");
                            if (palletPositionNo.equals(pallet_position_no) && 1 == sendFailureMessages.getNeed_send()){
                                String logMsg = "人工操作【呼叫托盘】按钮";
                                Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                                keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
                                keyFieldsMap.put("DETAIL", "托盘位置正在进行重发操作，不可进行重发呼叫操作");
                                log.info(logService.formatMap(logMsg, logStationNo,null, keyFieldsMap));
                                return null;
                            }

                        }
                        JSONArray back_pallets = request_data1.getJSONArray("back_pallets");
                        for (int j = 0; j < back_pallets.size(); j++) {
                            JSONObject object = back_pallets.getJSONObject(j);
                            String pallet_position_no = object.getString("back_pallet_position_no");
                            if (palletPositionNo.equals(pallet_position_no) && 1 == sendFailureMessages.getNeed_send()){
                                String logMsg = "人工操作【呼叫托盘】按钮";
                                Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                                keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
                                keyFieldsMap.put("DETAIL", "托盘位置正在进行重发操作，不可进行重发呼叫操作");
                                log.info(logService.formatMap(logMsg, logStationNo,null, keyFieldsMap));
                                return null;
                            }
                        }
                    }
                }
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionNo);
                // 如果不存在数据，记录当前托盘位置编号
                if (palletBasic == null) {
                    needChangePostionNoList.add(palletPositionNo);
                    String logMsg = "人工操作【呼叫托盘】按钮";
                    Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                    keyFieldsMap.put("PALLET_POSITION_NO", palletPositionNo);
                    log.info(logService.formatMap(logMsg, logStationNo,null, keyFieldsMap));
                }
            }
        }else if("station".equals(type)){
            List<Station> stations = new ArrayList<>();
            if(StringUtils.isEmpty(data) || "all".equals(data)){ //工位编号为空或者选择所有工位时默认查询所有三级工位
                stations = stationPalletRelationService.cloudStations(-2, null, null,3);
            }else{
                //获取当前工位下的所有三级工位
                Station stationTemp = getStationByNo(data);
                if (stationTemp.getStationLevel() == 1){
                    stations = stationPalletRelationService.cloudStations(-2, null, data,3);
                }else if(stationTemp.getStationLevel() == 2){
                    stations = stationPalletRelationService.cloudStations(-2, data, null,3);
                }else if(stationTemp.getStationLevel() == 3){
                    stations.add(stationTemp);
                }
            }
            //遍历三级工位列表，获取“是否拥有实物托盘”为true且（“是否自动分拣工位”或“是否自动码盘工位”）为true的三级工位列表。
            for (int i = 0; i < stations.size(); i++) {
                Station station = stations.get(i);
                boolean hasRealPallets = station.getHasRealPallets();//是否拥有实物托盘
                boolean isSortingType = station.getIsSortingType();
                boolean isStackType = station.getIsStackType();
                if (!(hasRealPallets && (!isSortingType || !isStackType))) {
                    stations.remove(i);
                    i--;
                }
            }

            String stationStr = "";
            //根据三级工位列表中的所有三级工位编号从“工位托盘关系表”中去重获取“托盘位置状态”为已启用“是否子托盘”为否的托盘位置编号列表。
            if (stations != null && stations.size() > 0) {
                stationStr += "(";
                for (int i = 0; i < stations.size(); i++) {
                    Station station = stations.get(i);
                    String stationNo3 = station.getStationNo();
                    stationStr += "'" + stationNo3 + "',";
                }
                stationStr = stationStr.substring(0, stationStr.length() - 1);
                stationStr += ")";
            }
            if (stationStr.length() > 0) {
                List<Map<String, Object>> pallets = stationPalletRelationService.findPallet(stationStr);
                firstLevel:
                for (Map<String, Object> palletMap : pallets) {
                    String pallet_position_id = StringUtils.getStringValue(palletMap.get("pallet_position_id"));

                    List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
                    String stationId = stationPalletRelations.get(0).getStationId();
                    Station station = stationPalletRelationService.getStationByNo(stationId);
                    logStationNo = station.getStationNoL1();

                    //如果异常重发表里已经存在当前托盘位置号的数据了，就不在呼叫空托盘了
                    if (!sendFailureMessagesList.isEmpty()){
                        for (SendFailureMessages sendFailureMessages : sendFailureMessagesList) {
                            String pending_content = sendFailureMessages.getPending_content();
                            JSONObject jsonObject = JSON.parseObject(pending_content);
                            JSONObject request_data1 = jsonObject.getJSONObject("request_data");
                            JSONArray take_away_pallets1 = request_data1.getJSONArray("take_away_pallets");
                            for (int i = 0; i < take_away_pallets1.size(); i++) {
                                JSONObject object = take_away_pallets1.getJSONObject(i);
                                String pallet_position_no = object.getString("pallet_position_no");
                                if (pallet_position_id.equals(pallet_position_no) && 1 == sendFailureMessages.getNeed_send()){
                                    String logMsg = "人工操作【呼叫托盘】按钮";
                                    Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                                    keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
                                    keyFieldsMap.put("DETAIL", "托盘位置正在进行重发操作，不可进行重发呼叫操作");
                                    log.info(logService.formatMap(logMsg, logStationNo,null, keyFieldsMap));
                                    continue firstLevel;
                                }

                            }
                            JSONArray back_pallets = request_data1.getJSONArray("back_pallets");
                            for (int j = 0; j < back_pallets.size(); j++) {
                                JSONObject object = back_pallets.getJSONObject(j);
                                String pallet_position_no = object.getString("back_pallet_position_no");
                                if (pallet_position_id.equals(pallet_position_no) && 1 == sendFailureMessages.getNeed_send()){
                                    String logMsg = "人工操作【呼叫托盘】按钮";
                                    Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                                    keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_no);
                                    keyFieldsMap.put("DETAIL", "托盘位置正在进行重发操作，不可进行重发呼叫操作");
                                    log.info(logService.formatMap(logMsg, logStationNo,null, keyFieldsMap));
                                    continue firstLevel;
                                }
                            }
                        }
                    }
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
                    // 如果不存在数据，记录当前托盘位置编号
                    if (palletBasic == null) {
                        needChangePostionNoList.add(pallet_position_id);
                        String logMsg = "人工操作【呼叫托盘】按钮";
                        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                        keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id);
                        log.info(logService.formatMap(logMsg, logStationNo,null, keyFieldsMap));
                    }

                }
            }
        }
        return needChangePostionNoList;
    }


    /**
     * 呼叫空托盘
     *
     * @param palletPositionNo
     * @param flag   呼叫类型   1 更换托盘  2呼叫空托盘
     * @return
     */
    public boolean changePalletReport(String palletPositionNo,String flag) {
        String localIPAndPort = PostUtil.getLocalIPAndPort();
        String ID = UUIDGenerator.getUUID();
        String sendURL = "http://" + localIPAndPort + "/clearResendRecord.do?id=" + ID;
        SimpleDateFormat sdf = new SimpleDateFormat();
        //④　根据传来的信息，组装报文。
        IicpRequestBody sanyRequestBody = new IicpRequestBody();

        sanyRequestBody.setRequest_data(sdf.format(new Date()));
        sanyRequestBody.setRequest_name("通知更换/呼叫托盘");
        sanyRequestBody.setCLEAR_URL(sendURL);
        String logStationNo = "XTJK";


        //获取发送URL。传入“1108”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需发送。退出逻辑。
        String postUrl = palletBasicService.getInterfaceUrl("1108", logStationNo, true); //发送URL
        sanyRequestBody.setRESEND_URL(postUrl);
        DataInterfaceParam dataInterfaceParam = dataInterfaceParamService.findByID("1108");

        String interfaceName = dataInterfaceParam.getInterfaceName();//数据接口名称reportReplacePallet.do
        String groupNo = dataInterfaceParam.getGroupNo();//分组编号
        int retryDuration = dataInterfaceParam.getRetryDuration();//重试周期
        int retryTimes = dataInterfaceParam.getRetryTimes();        //重试次数。
        Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();


        //(1)获取系统参数“托盘更换方式”。
        String change_pallet_type = getParam("change_pallet_type");
        //(2)如果“托盘更换方式”是1（手动更换），那么直接就绪当前托盘，执行以下逻辑，之后退出逻辑：
        if ("1".equals(change_pallet_type) && !StringUtils.isEmpty(palletPositionNo)) {
            List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findListByField("palletPositionId", palletPositionNo);
            String stationId = stationPalletRelations.get(0).getStationId();
            Station station = stationPalletRelationService.getStationByNo(stationId);
            logStationNo = station.getStationNoL1();
            PalletPosition palletPosition = palletPositionService.findByID(palletPositionNo);
            //组织托盘就绪报文。根据《分拣子系统数据接口（与中控系统）.docx》中的“接收托盘就绪”接口组织报文。
            String finalPalletPositionNo = palletPositionNo;
            PalletPosition finalPalletPosition = palletPosition;
            String finalLogStationNo = logStationNo;
            new Thread(new Runnable() {
                @Override
                public void run() {
                    Map<String, LinkedHashMap<String, Object>> keyFieldsMap2 = new HashMap<>();
                    JSONObject jsonObject = new JSONObject();
                    JSONObject jsonObjectSub0 = new JSONObject();
                    jsonObject.put("request_code", sanyRequestBody.getRequest_code());
                    JSONArray pallets = new JSONArray();
                    JSONObject jsonObjectSub = new JSONObject();
                    jsonObjectSub.put("pallet_position_no", finalPalletPositionNo);
                    jsonObjectSub.put("pallet_no", "");
                    jsonObjectSub.put("pallet_status", 0);
                    PalletType palletType = palletTypeService.findByID(finalPalletPosition.getPallet_type_id());
                    String sizeTypeNo = "";
                    if (palletType != null) {
                        sizeTypeNo = palletType.getSize_type_no();
                    }
                    jsonObjectSub.put("pallet_size_type", sizeTypeNo);
                    jsonObjectSub.put("pallet_usage", 0);
                    jsonObjectSub.put("partlist", new JSONArray());
                    pallets.add(jsonObjectSub);
                    jsonObjectSub0.put("pallets", pallets);
                    jsonObject.put("request_data", jsonObjectSub0);
                    //线程调用“PalletReadyService”类的“process”方法。入参为上面组织托盘就绪报文。
                    palletReadyService.process(jsonObject, keyFieldsMap2, finalLogStationNo,"2");
                }
            }).start();

            return true;
        }





        if (!StringUtils.isEmpty(postUrl)) {
            //(1)如果入参托盘位置编号不为空。
            if (!StringUtils.isEmpty(palletPositionNo)) {
                String requestId = UUIDGenerator.getUUID();
                sanyRequestBody.setRequest_code(requestId);
                List<StationPalletRelation> stationPalletRelations = stationPalletRelationService.findListByField("palletPositionId", palletPositionNo);
                String stationId = stationPalletRelations.get(0).getStationId();
                Station station = stationPalletRelationService.getStationByNo(stationId);
                logStationNo = station.getStationNoL1();
                sanyRequestBody.setStationNo1(logStationNo);
                //①　组装接口报文。
                Map<String, Object> request_data = new LinkedHashMap<>();
                List<Map<String, Object>> take_away_pallets = new ArrayList<>();
                // Map<String, Object> take_away_pallet = new HashMap<>();
                // take_away_pallet.put("pallet_position_no", palletPositionNo);
                // take_away_pallet.put("pallet_no", "");
                // take_away_pallet.put("pallet_status", 0);
                // take_away_pallet.put("pallet_usage", 0);
                // take_away_pallet.put("task_no", "");
                // take_away_pallet.put("task_finished", true);
                // List<Map<String, Object>> palletized_parts = new ArrayList<>();
                // take_away_pallet.put("palletized_parts", palletized_parts);
                // take_away_pallets.add(take_away_pallet);

                PalletPosition palletPosition = palletPositionService.findByID(palletPositionNo);

                List<Map<String, Object>> back_pallets = new ArrayList<>();
                Map<String, Object> back_pallet = new LinkedHashMap<>();
                back_pallet.put("back_pallet_position_no", palletPositionNo);
                back_pallet.put("back_pallet_no", "");
                back_pallet.put("pallet_usage", 0);
                List<StationPalletRelation> stationList = stationPalletRelationService.findListByField("palletPositionId", palletPositionNo);
                String stationId1 = stationList.get(0).getStationId();
                Station station1 = getStationByNo(stationId1);
                back_pallet.put("station_no2",  station1.getParentId());

                int pallet_type = -1;
                try {
                    pallet_type = Integer.parseInt(palletPosition.getPallet_type_id());
                } catch (Exception e) {
                    keyFieldsMap.put("pallet_type", palletPosition.getPallet_type_id());
                    log.debug(logService.formatMap("向中控子系统发送【托盘更换信号】托盘类型转成INT异常", logStationNo,
                            JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                    keyFieldsMap.remove("pallet_type");
                }
                back_pallet.put("pallet_type", pallet_type >= 0 ? pallet_type+"" : palletPosition.getPallet_type_id());
                back_pallets.add(back_pallet);

                request_data.put("take_away_pallets", take_away_pallets);
                request_data.put("back_pallets", back_pallets);

                sanyRequestBody.setRequest_data(request_data);

                List<String> stationNo3List = new ArrayList<>();
                List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", palletPosition.getId());
                if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                    for (StationPalletRelation spr : stationPalletRelationList) {
                        String thirdLayerStationNo = spr.getStationId();
                        Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                        logStationNo = thirdLayerStation.getStationNoL1();
                        String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                        stationNo3List.add(stationNo3ForKeyMap);
                    }
                }

                keyFieldsMap.put("REQUEST_ID", requestId);
                keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                keyFieldsMap.put("PALLET_POSITION_NO", palletPosition.getId() + "," + palletPosition.getPallet_short_name());
                keyFieldsMap.put("PALLET_NO", "");
                keyFieldsMap.put("CCS_PALLET_NO", "");
               /*  PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionNo);
               if (palletBasic!=null){
                    String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
                    keyFieldsMap.put("DETAIL", "托盘就绪状态为"+pallet_state_str+"。");
                }*/
              /*  String palletDetailStr = palletPositionService.getPalletDetail2(palletPositionNo,keyFieldsMap);
                keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);*/
                //②　根据URL调用对应接口。
                String sendString = JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue);
                IicpResponseBody responseBody = stationPalletRelationService.sendMESReportPost(postUrl, sanyRequestBody, "1108");
                String result = responseBody.getResponse_result();
                String logMsg = "";
                if ("0".equals(result)) {
                    logMsg += "向中控子系统发送【通知更换/呼叫托盘】通知呼叫托盘发送成功，等待就绪托盘  ";
//                    keyFieldsMap.put("MODULE", "托盘记录");
                    //keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                    log.info(logService.formatMap(logMsg, logStationNo,
                            JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(responseBody), keyFieldsMap));
                    return true;
                } else {
                    logMsg += "向中控子系统发送【通知更换/呼叫托盘】通知呼叫托盘发送失败";
                    keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(responseBody,postUrl));
                    log.error(logService.formatMap(logMsg, logStationNo,
                            JSON.toJSONString(sanyRequestBody) +  ("404".equals(responseBody.getResponse_result())?(String)responseBody.getResponse_data():JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                    if("404".equals(responseBody.getResponse_result())){
                        String sql = "select 1 from send_failure_messages where interface_id = '1108' and need_send = 1 and business_key ='" + palletPositionNo + "'";
                        List<Map<String, Object>> mapList = palletBasicService.findListBySql(sql, null);
                        if (mapList.isEmpty()) {
                            SendFailureMessages sendFailureMessages = new SendFailureMessages();
                            sendFailureMessages.setId(ID);
                            sendFailureMessages.setSend_to_system(Integer.parseInt(groupNo));
                            sendFailureMessages.setInterface_id("1108");
                            sendFailureMessages.setBusiness_key(palletPositionNo);
                            sendFailureMessages.setTrigger_interface_id("");
                            sendFailureMessages.setPending_content(sendString);
                            sendFailureMessages.setPending_url(postUrl);
                            sendFailureMessages.setNeed_send(1);
                            sendFailureMessages.setFirst_sent_time(new Date());
                            sendFailureMessages.setLast_sent_time(new Date());
                            sendFailureMessages.setSent_times(0);
                            sendFailureMessages.setStation_no1(logStationNo);
                            keyFieldsMap.remove("ERROR");
                            sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                            sendFailureMessagesService.save(sendFailureMessages);
                        }
                    }
                    return false;
                }

            } else {//(2)如果入参托盘位置编号为空。

                //①　调用“调取缓存数据通用方法”中cloudStations方法，获取所有三级工位列表。
                List<Station> stations = stationPalletRelationService.cloudStations(-2, null, null, 3);


                //遍历三级工位列表，获取“是否拥有实物托盘”为true且（“是否自动分拣工位”或“是否自动码盘工位”）为true的三级工位列表。
                for (int i = 0; i < stations.size(); i++) {
                    Station station = stations.get(i);
                    boolean hasRealPallets = station.getHasRealPallets();//是否拥有实物托盘
                    boolean isSortingType = station.getIsSortingType();
                    boolean isStackType = station.getIsStackType();
                    if (!(hasRealPallets && (!isSortingType || !isStackType))) {
                        stations.remove(i);
                        i--;
                    }
                }

                String stationStr = "";
                //根据三级工位列表中的所有三级工位编号从“工位托盘关系表”中去重获取“托盘位置状态”为已启用“是否子托盘”为否的托盘位置编号列表。
                if (stations != null && stations.size() > 0) {
                    stationStr += "(";
                    for (int i = 0; i < stations.size(); i++) {
                        Station station = stations.get(i);
                        String stationNo3 = station.getStationNo();
                        stationStr += "'" + stationNo3 + "',";
                    }
                    stationStr = stationStr.substring(0, stationStr.length() - 1);
                    stationStr += ")";
                }

                if (stationStr.length() > 0) {
                    List<Map<String, Object>> pallets = stationPalletRelationService.findPallet(stationStr);

                    //③　遍历托盘位置编号列表，根据托盘位置编号列表从“托盘基础信息表”中获取数据。
                    //①　组装接口报文。
                    Map<String, Object> request_data = new HashMap<>();
                    firstLevel:
                    for (Map<String, Object> palletMap : pallets) {
                        String requestId = UUIDGenerator.getUUID();
                        sanyRequestBody.setRequest_code(requestId);
                        List<Map<String, Object>> take_away_pallets = new ArrayList<>();
                        List<Map<String, Object>> back_pallets = new ArrayList<>();
                        String pallet_position_id = StringUtils.getStringValue(palletMap.get("pallet_position_id"));
                        //如果异常重发表里已经存在当前托盘位置号的数据了，就不在呼叫空托盘了
                        List<SendFailureMessages> sendFailureMessagesList = sendFailureMessagesService.findListByField("interface_id", "1108");
                        if (!sendFailureMessagesList.isEmpty()) {
                            for (SendFailureMessages sendFailureMessages : sendFailureMessagesList) {
                                String pending_content = sendFailureMessages.getPending_content();
                                JSONObject jsonObject = JSON.parseObject(pending_content);
                                JSONObject request_data1 = jsonObject.getJSONObject("request_data");
                                JSONArray take_away_pallets1 = request_data1.getJSONArray("take_away_pallets");
                                for (int i = 0; i < take_away_pallets1.size(); i++) {
                                    JSONObject object = take_away_pallets1.getJSONObject(i);
                                    String pallet_position_no = object.getString("pallet_position_no");
                                    if (pallet_position_id.equals(pallet_position_no)) {
                                        continue firstLevel;
                                    }

                                }

                            }
                        }


                        List<StationPalletRelation> pallet_position_id1 = stationPalletRelationService.findListByField("palletPositionId", pallet_position_id);
                        String stationId = pallet_position_id1.get(0).getStationId();
                        Station station = stationPalletRelationService.getStationByNo(stationId);
                        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
                        logStationNo = station.getStationNoL1();
                        sanyRequestBody.setStationNo1(logStationNo);
                        // 如果不存在数据，记录当前托盘位置编号，组装报文。
                        if (palletBasic == null) {
                            //①　组装接口报文。
                            Map<String, Object> request_data2 = new LinkedHashMap<>();
                            List<Map<String, Object>> take_away_pallets2 = new ArrayList<>();
                            PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);

                            List<Map<String, Object>> back_pallets2 = new ArrayList<>();
                            Map<String, Object> back_pallet2 = new LinkedHashMap<>();
                            back_pallet2.put("back_pallet_position_no", pallet_position_id);
                            back_pallet2.put("back_pallet_no", "");
                            back_pallet2.put("pallet_usage", 0);
                            int pallet_type = -1;
                            try {
                                pallet_type = Integer.parseInt(palletPosition.getPallet_type_id());
                            } catch (Exception e) {
                                keyFieldsMap.put("pallet_type", palletPosition.getPallet_type_id());
                                log.debug(logService.formatMap("向中控子系统发送【托盘更换信号】托盘类型转成INT异常", logStationNo,
                                        JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                                keyFieldsMap.remove("pallet_type");
                            }
                            back_pallet2.put("pallet_type", pallet_type >= 0 ? pallet_type : palletPosition.getPallet_type_id());
                            back_pallets2.add(back_pallet2);

                            request_data2.put("take_away_pallets", take_away_pallets2);
                            request_data2.put("back_pallets", back_pallets2);

                            List<String> stationNo3List = new ArrayList<>();
                            List<StationPalletRelation> stationPalletRelationList = stationPalletRelationService.findListByField("palletPositionId", palletPosition.getId());
                            if (stationPalletRelationList != null && stationPalletRelationList.size() > 0) {
                                for (StationPalletRelation spr : stationPalletRelationList) {
                                    String thirdLayerStationNo = spr.getStationId();
                                    Station thirdLayerStation = palletBasicService.getStationByNo(thirdLayerStationNo);
                                    logStationNo = thirdLayerStation.getStationNoL1();
                                    String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                                    stationNo3List.add(stationNo3ForKeyMap);
                                }
                            }
                            keyFieldsMap.put("REQUEST_ID", requestId);
                            keyFieldsMap.put("STATION_NO3", stationNo3List.toArray(new String[stationNo3List.size()]));
                            keyFieldsMap.put("PALLET_POSITION_NO", pallet_position_id + "," + palletPosition.getPallet_short_name());
                            keyFieldsMap.put("PALLET_NO", "");
                            keyFieldsMap.put("CCS_PALLET_NO", "");
                         /*   if (palletBasic!=null){
                                String pallet_state_str = dictionaryService.replace("pallet_state", palletBasic.getStatus()+"");
                                keyFieldsMap.put("DETAIL", "托盘就绪状态为"+pallet_state_str+"。");
                            }*/
                            String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_id, keyFieldsMap, "");
                            keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                            sanyRequestBody.setRequest_data(request_data2);
                            sanyRequestBody.setStationNo1(station.getStationNoL1());
                            sanyRequestBody.setRESEND_URL(postUrl);
                            //②　根据URL调用对应接口。
                            IicpResponseBody responseBody = stationPalletRelationService.sendMESReportPost(postUrl, sanyRequestBody, "1108");
                            String result = responseBody.getResponse_result();
                            String logMsg = "";
                            if ("0".equals(result)) {
                                logMsg += "向中控子系统发送【通知更换/呼叫托盘】通知更换托盘发送成功，等待就绪托盘";
                                keyFieldsMap.put("MODULE", "托盘记录");
                                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
//                                keyFieldsMap.put("ERROR", responseBody.getResponse_data());
                                log.info(logService.formatMap(logMsg, logStationNo,
                                        JSON.toJSONString(sanyRequestBody) + JSON.toJSONString(responseBody), keyFieldsMap));

                            } else {
                                logMsg += "向中控子系统发送【通知更换/呼叫托盘】通知更换托盘发送失败";
                                keyFieldsMap.put("ERROR", StringUtils.getLogErrorKey(responseBody,postUrl));
                                log.error(logService.formatMap(logMsg, logStationNo,
                                        JSON.toJSONString(sanyRequestBody) +  ("404".equals(responseBody.getResponse_result())?(String)responseBody.getResponse_data():JSON.toJSONString(responseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));

                                if("404".equals(responseBody.getResponse_result())){
                                    String sql = "select 1 from send_failure_messages where interface_id = '1108' and need_send = 1 and business_key ='" + pallet_position_id + "'";
                                    List<Map<String, Object>> mapList = palletBasicService.findListBySql(sql, null);
                                    if (mapList.isEmpty()) {
                                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                        sendFailureMessages.setSend_to_system(Integer.parseInt(groupNo));
                                        sendFailureMessages.setInterface_id("1108");
                                        sendFailureMessages.setBusiness_key(pallet_position_id);
                                        sendFailureMessages.setTrigger_interface_id("");
                                        sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody));
                                        String interfaceUrl = palletBasicService.getInterfaceUrl("1108"); //发送URL
                                        sendFailureMessages.setPending_url(interfaceUrl);
                                        sendFailureMessages.setNeed_send(1);
                                        sendFailureMessages.setFirst_sent_time(new Date());
                                        sendFailureMessages.setLast_sent_time(new Date());
                                        sendFailureMessages.setSent_times(0);
                                        sendFailureMessages.setStation_no1(logStationNo);
                                        keyFieldsMap.remove("ERROR");
                                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                        sendFailureMessagesService.save(sendFailureMessages);
                                    }
                                }

                            }
                        }


                    }

                }

            }

        }
        return true;
    }

    /**
     * 清理托盘数据接口
     *
     * @param pallet_position_id
     * @param currentTime
     * @param eliminateId        剔除got_position_not_return_result表中当前即将删除的id
     */
    public void clearPallet(String pallet_position_id, long currentTime, String eliminateId) {
        SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        long time = System.currentTimeMillis();
        if (!StringUtils.isEmpty(pallet_position_id)) {
        /*(1)获取“已请求托盘位置未返回码盘结果表”数据。根据入参托盘位置配置表ID从“已请求托盘位置未返回码盘结果表”获取数据，
        如果数据为空，将“托盘基础信息表”就绪状态改为6（需初始化），否则执行以下逻辑：*/
            List<Map<String, Object>> list = gotPositionNotReturnResultService.findByPalletPositionNo(pallet_position_id, eliminateId);
            if (!list.isEmpty()) {
                palletBasicService.updateStatus(pallet_position_id, 6);
            } else {

                //(1)获取该托盘位置相关托盘信息。根据托盘位置配置表ID
                // 从“托盘位置配置表”、“托盘类型配置表”、“托盘基础信息表”、“托盘预码放工件信息表”
                // 查询托盘信息。托盘位置编号，是否虚拟托盘，托盘基础信息表id等。如果不存在则调用2）逻辑，否则执行以下逻辑：
                PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
                palletPosition.setPallet_state(1);
                palletPositionService.update(palletPosition);
                //将工位托盘关系表中的状态同步更新
                stationPalletRelationService.updatePalletStateByPalletStationId(pallet_position_id, 1);
                PalletType palletType = palletTypeService.findByID(palletPosition.getPallet_type_id());
                int is_virtual = palletType.getIs_virtual();
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_id);
                Date end_time = new Date();
                String pallet_no = "";
                if (palletBasic != null) {
                    pallet_no = palletBasic.getPallet_no();
                    // 1)回退预码放工件。调用“按托盘回退托盘上的工件”公共方法。
                    detectionResultService.rollbackPalletPartByPallet(pallet_position_id);

                    // 2)处理“托盘预分配工件实时表”。
                    // 对于非虚拟盘，分配托盘id为托盘编号，码盘工位码盘状态为1（码盘成功），从“托盘预分配工件实时表”删除对应的数据。
                    if (is_virtual == 0) {
                        palletPreAllocatePartRealtimesService.deleteByPalletNoAndStackStatus(palletBasic.getPallet_no(), 1);
                    }

                    //1)清理托盘相关数
                    String pallet_basic_id = palletBasic.getId();
                    //①　删除“托盘预码放工件信息表”中当前托盘的数据。
                    palletPreStackPartService.deleteByPalletBasicId(pallet_basic_id);
                    //②　根据托盘基础信息表id从“托盘已码放工件信息表”中查询当前托盘数据，
                    // 将数据存入“托盘已码放工件信息历史表”。然后删除“托盘已码放工件信息表”中当前托盘的数据。
                    List<PalletPostStackPart> palletPostStackPartList = palletPostStackPartService.findByPalletBasicId(pallet_basic_id);
                    for (PalletPostStackPart palletPostStackPart : palletPostStackPartList) {
                        PalletPostStackPartHistory palletPostStackPartHistory = new PalletPostStackPartHistory();
                        BeanUtils.copyProperties(palletPostStackPart, palletPostStackPartHistory);
                        palletPostStackPartHistory.setId(palletPostStackPart.getId());
                        palletPostStackPartHistoryService.save(palletPostStackPartHistory);
                    }
                    palletPostStackPartService.deleteByPalletBasicId(pallet_basic_id);
                    //③　根据托盘基础信息表id从“托盘基础信息表”中查询当前托盘数据，将数据存入“托盘基础信息历史表”。
                    //只有托盘中存在工件才存储到历史表
                    if (palletBasic != null && palletBasic.getPalletized_qty() > 0) {
                        PalletBasicHistory palletBasicHistory = new PalletBasicHistory();
                        BeanUtils.copyProperties(palletBasic, palletBasicHistory);
                        palletBasicHistory.setId(palletBasic.getId());
                        palletBasicHistory.setStatus(0);
//                    palletBasicHistory.setPre_qty(palletBasicHistory.getPalletized_qty());
//                    palletBasicHistory.setPre_weight(palletBasicHistory.getPalletized_weight());
//                    if (palletBasicHistory.getEnd_time()==null) {
//                        palletBasicHistory.setEnd_time(end_time);
//                    }
//                    if (palletBasicHistory.getStart_time()==null){
//                        palletBasicHistory.setStart_time(end_time);
//                    }
                        palletBasicHistoryService.save(palletBasicHistory);
                    }
                    // 然后删除“托盘基础信息表”中当前托盘的数据。
                    palletBasicService.delete(pallet_basic_id);
                    //④　清空虚拟托盘相关表数据
                    if (is_virtual == 1) {
                        // 。如果第（1）步获取到的“是否虚拟托盘”字段为是，执行以下逻辑：
                        //获取虚拟托盘基础信息表id。从“虚拟托盘基础信息表”中当前虚拟托盘的、结束时间为空、状态是1分拣进行中的数据。
                        VirtualPallets virtualPallets = virtualPalletsService.getVirtualPallets(palletPosition.getPallet_position_no(), null, 1);
                        if (virtualPallets != null) {
                            //删除“虚拟托盘工件表”。根据上一步得到的虚拟托盘基础信息表id，删除“虚拟托盘工件表”中所有数据。
                            virtualPalletPartsService.deleteVirtualPalletId(virtualPallets.getId());
                            //删除“虚拟托盘基础信息表”。根据上一步得到的虚拟托盘基础信息表id删除“虚拟托盘基础信息表”。
                            virtualPalletsService.delete(virtualPallets.getId());
                        }
                    }
                }
                //④　根据“托盘基础信息表”中托盘位置ID为父托盘位置ID从“托盘位置配置表”中获取子托盘列表，遍历子托盘列表，将子托盘对应的“托盘基础信息表”数据删除。
                palletBasicService.deletePallBasicByParentPositionId(palletPosition.getId());

                //(3)删除“托盘待更换表”中“拉走托盘位置ID”是对应托盘位置编号的数据。
                palletToBeChangedService.deleteByTakeAwayPalletPositionId(pallet_position_id);

                //2)插入新托盘相关数据
                //①　向“托盘基础信息表”插入一条记录，
                // 其中是否混码、实物托盘工件间安全距离、托盘网格行数、托盘网格列数、是否混码与删除前一样。
                PalletBasic palletBasicNew = new PalletBasic();
//                // 获取当前系统时间
//                long currentTime = System.currentTimeMillis();
                // 加上1毫秒
//                long newTime = currentTime + 1;
                // 可以选择将新时间转换为日期对象进行格式化输出
                Date date = new Date(currentTime);
                String pallet_no_new = is_virtual == 1 ? ("PV" + DateUtils.getCurrentYYYYMMDDHHMMSSSSS(date)) : ("PA" + DateUtils.getCurrentYYYYMMDDHHMMSSSSS(date));

                //实物托盘工件间安全距离
                int partInterval = Integer.parseInt(getParam("part_interval"));
                Double length = palletType.getLength();  //托盘长度(单位mm)
                Double width = palletType.getWidth(); //托盘宽度(单位mm)
                double newLength = Math.ceil(length / partInterval);
                double newWidth = Math.ceil(width / partInterval);
                //是否虚拟托盘(0否，1是)  虚拟占2个 真实占1个
                if (is_virtual == 1) {
                    //partInterval = 2 * partInterval;
                    /**
                     * 2023/12/16新修改逻辑：虚拟托盘工件安全距离为：安全距离×虚拟托盘工件间安全距离倍数
                     */
                    String vpIntervalMultiple = palletBasicService.getParam("vp_interval_multiple");
                    partInterval = Integer.parseInt(vpIntervalMultiple) * partInterval;
                }
                // 是否已预码放为否，状态为1已就绪。托盘编号由系统内部生成。托盘位置ID、托盘类型ID、网格数据ID为第（1）步中获取到的值。
                // 码垛开始时间、码垛结束时间、工件流向、已码放重量、已码放数量都为空。
                palletBasicNew.setId(pallet_no_new);
                palletBasicNew.setPallet_no(pallet_no_new);
                palletBasicNew.setCcs_pallet_no(null);//空
                palletBasicNew.setPallet_position_id(palletPosition.getId());
                palletBasicNew.setPallet_type_id(palletPosition.getPallet_type_id());
//                palletBasicNew.setStart_time(new Date());//空
//                palletBasicNew.setEnd_time(new Date());//空
                String part_types = palletType.getPart_types();
                if (StringUtils.isEmpty(part_types)){
                    String part_type_str = "";
                    List<Map<String, Object>> stationByPallePositionId = stationPalletRelationService.findStationByPallePositionId(palletPosition.getId());
                    for (int j = 0; j < stationByPallePositionId.size(); j++) {
                        Map<String, Object> map = stationByPallePositionId.get(j);
                        String station_id = map.get("station_id").toString();
                        Station stationByNo = palletPositionService.getStationByNo(station_id);
                        String[] split = stationByNo.getPartSizeTypeNos().split(",");
                        for (int k = 0; k < split.length; k++) {
                            String s = split[k];
                            if (!part_type_str.contains(s)) {
                                part_type_str += s + ",";
                            }
                        }

                    }
                    if (!StringUtils.isEmpty(part_type_str)) {
                        part_type_str = part_type_str.substring(0, part_type_str.length() - 1);
                    }
                    palletBasicNew.setPart_types(part_type_str);
                }else {
                    palletBasicNew.setPart_types(part_types);
                }

                palletBasicNew.setPut_part_type(palletPosition.getPut_part_type());
                palletBasicNew.setPart_flow(palletPosition.getPart_flow());
                palletBasicNew.setPallet_strategy(palletPosition.getPallet_strategy());
                palletBasicNew.setPut_part_type(palletPosition.getPut_part_type());
                palletBasicNew.setSucker_fixed_height(palletPosition.getSucker_fixed_height());
                palletBasicNew.setSucker_max_height(palletPosition.getSucker_max_height());
                palletBasicNew.setPre_weight(0);
                palletBasicNew.setPre_qty(0);
                palletBasicNew.setPalletized_weight(0);
                palletBasicNew.setPalletized_qty(0);
                palletBasicNew.setIs_pre_palletized(0);
                palletBasicNew.setIs_mixed(palletPosition.getIs_mixed());
                palletBasicNew.setIs_full(0);
                palletBasicNew.setPart_interval(partInterval);
                palletBasicNew.setPallet_grid_columns((int) newLength);
                palletBasicNew.setPallet_grid_rows((int) newWidth);
                palletBasicNew.setStatus(1);
                palletBasicNew.setEmpty_grid_rate(1);
                palletBasicNew.setPallet_usage(0);
                palletBasicNew.setIs_first_use(1);
                palletBasicNew.setEntity_createdate(end_time);
                palletBasicService.save(palletBasicNew);

                //就绪成功删除“托盘已呼叫表”中对应托盘位置编号的数据
                palletDeliveredService.deleteByBackPallet(palletPosition.getId());

                //    就绪成功删除“发送失败报文记录表”中对应托盘数据
                if (is_virtual != 1) {//实际托盘
                    List<SendFailureMessages> sendFailureMessagesList = sendFailureMessagesService.findListByField("interface_id", "1108");
                    if (!sendFailureMessagesList.isEmpty()) {
                        for (SendFailureMessages sendFailureMessages : sendFailureMessagesList) {
                            String pending_content = sendFailureMessages.getPending_content();
                            JSONObject json = JSON.parseObject(pending_content);
                            JSONObject request_data1 = json.getJSONObject("request_data");
                            JSONArray take_away_pallets1 = request_data1.getJSONArray("take_away_pallets");
                            boolean flag = false;
                            for (int j = 0; j < take_away_pallets1.size(); j++) {
                                JSONObject object = take_away_pallets1.getJSONObject(j);
                                String palletPositionNo = object.getString("pallet_position_no");
                                if (palletPositionNo.equals(palletPosition.getId())) {
                                    sendFailureMessagesService.delete(sendFailureMessages.getId());
                                    flag = true;
                                    break;
                                }

                            }
                            if (flag) continue;
                            JSONArray back_pallets = request_data1.getJSONArray("back_pallets");
                            for (int j = 0; j < back_pallets.size(); j++) {
                                JSONObject object = back_pallets.getJSONObject(j);
                                String palletPositionNo = object.getString("back_pallet_position_no");
                                if (palletPositionNo.equals(palletPosition.getId())) {
                                    sendFailureMessagesService.delete(sendFailureMessages.getId());
                                    break;
                                }
                            }

                        }
                    }
                }

                //获取当前托盘下所有子托盘数据
                List<PalletPosition> palletPositions = palletPositionService.findListByField("parent_position_id", palletPosition.getId());
                if (!palletPositions.isEmpty()) {
                    time++;
                    for (PalletPosition position : palletPositions) {
                        time++;
                        PalletType sonPalletType = palletTypeService.findByID(position.getPallet_type_id());
                        String son_pallet_no = "";
                        if (palletType.getIs_virtual() == 1) {//虚拟托盘
                            son_pallet_no = "PV" + sdfsss.format(new Date(time));
                        } else {//实际托盘
                            son_pallet_no = "PA" + sdfsss.format(new Date(time));
                        }
                        PalletBasic sonPalletBasic = new PalletBasic();
                        sonPalletBasic.setId(son_pallet_no);
                        sonPalletBasic.setPallet_no(son_pallet_no);
                        sonPalletBasic.setPallet_position_id(position.getId());
                        sonPalletBasic.setPallet_type_id(sonPalletType.getId());
                        sonPalletBasic.setPart_types(sonPalletType.getPart_types());
                        sonPalletBasic.setStatus(1);
                        sonPalletBasic.setIs_first_use(1);
                        palletBasicService.save(sonPalletBasic);
                    }
                }

                boolean is_sorting_strategy = false;//是否按需分拣
        /*4)获取分拣策略。根据入参托盘位置配置表ID从“工位托盘关系表”中获取“是否子托盘”为0否，“是否备用工位”为0否的三级工位ID，
        根据三级工位ID调用“调取缓存数据通用方法”中cloudStations方法，获取三级工位实体信息列表。*/
                List<Map<String, Object>> stationList = stationPalletRelationService.findStationByPallePositionId(pallet_position_id);
                for (int j = 0; j < stationList.size(); j++) {
                    Map<String, Object> map = stationList.get(j);
                    String station_id = StringUtils.getStringValue(map.get("station_id"));
                    Station stationByNo = getStationByNo(station_id);

                    int sortingStrategy = stationByNo.getSortingStrategyOfSortingType();
                    if (sortingStrategy >= 50) {//按需分拣
                        is_sorting_strategy = true;
                        break;
                    }
                }
                //如果三级工位实体信息列表中只要有一个工位的分拣策略为“按需分拣”，调用项目模块设计说明书(分拣策略码盘策略)文档中“托盘就位或托盘区域回退时执行的按需分拣策略”方法。
                if (is_sorting_strategy) {
                    SortingStrategy sortingStrategy = BeanUtil.getBean(SortingStrategy.class);
                    sortingStrategy.execute("", palletBasicNew.getId(), "");
                }


                //删除redis中当前托盘的缓存数据。调用“根据托盘位置编号删除redis中托盘数据公共方法”方法删除托盘的缓存数据。
                if (!StringUtils.isEmpty(pallet_no)) {
                    palletBasicService.clearPalletGridData(pallet_no, null);
                }
            }
        }
    }

    /**
     * 10.21.1.	处理托盘数据公共方法
     * @param palletPositionNo 托盘位置编号
     */
    public void handlePalletToBeChangedData(String palletPositionNo){
        //（1）获取需要更换托盘列表。“托盘待更换表”和“托盘基础信息表”联表查询，获取需更换托盘的相关信息。
        // List<Map<String, Object>> needChangePallet = palletToBeChangedService.findNeedChangePallet();
        List<Map<String, Object>> needChangePallet = palletToBeChangedService.findNeedChangePalletByPalletPositionNo(palletPositionNo);

        int is_virtual;                  //是否虚拟托盘  0否，1是。预留
        String pallet_position_no;       //拉走托盘位置编号
        String ccs_pallet_no;
        String pallet_no;                //拉走托盘编号
        int is_full;                     //是否已满  0否，1是 初始值为0
        int palletized_qty;              //已码放数量


        PalletBasic palletBasic;                                    //托盘基础信息表对象
        PalletHalfBasic palletHalfBasic;                            //托盘基础信息历史表对象
        PalletBasicHistory palletBasicHistory;                      //托盘已码放工件信息表对象
        List<PalletPostStackPart> palletPostStackPartList = new ArrayList<>();          //托盘已码放工件信息表数据
        PalletPostStackPartHistory palletPostStackPartHistory;      //托盘已码放工件信息历史表对象
        PalletHalfPostStackPart palletHalfPostStackPart;            //托盘半托已码放工件信息表
        PalletHalfPreStackPart palletHalfPreStackPart;              //托盘半托预码放工件信息表
        List<PalletPreStackPart> palletPreStackPartList = new ArrayList<>();            //托盘预码放工件信息表
        Map<String, Object> palletMap;

        //（2）遍历第（1）步获取的托盘列表。
        for (int i = 0; i < needChangePallet.size(); i++) {
            //声明“是否存入历史表”。
            Boolean flag=false;
            palletMap = needChangePallet.get(i);
            is_virtual = StringUtils.getIntegerValue(palletMap.get("is_virtual"));
            pallet_position_no = StringUtils.getStringValue(palletMap.get("pallet_position_no"));
            ccs_pallet_no = StringUtils.getStringValue(palletMap.get("ccs_pallet_no"));
            pallet_no = StringUtils.getStringValue(palletMap.get("pallet_no"));
            palletized_qty = StringUtils.getIntegerValue(palletMap.get("palletized_qty"));
            is_full = StringUtils.getIntegerValue(palletMap.get("is_full"));

            //删除redis中当前托盘的缓存数据。调用“根据托盘位置编号删除redis中托盘数据公共方法”方法删除托盘的缓存数据。
            palletBasicService.clearPalletGridData(pallet_no,null);

            //获取当前托盘下的子托盘
            palletBasicService.deletePallBasicByParentPositionId(pallet_position_no);
            //托盘基础信息表数据
            palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
            if (null == palletBasic){
                continue;
            }

            List<StationPalletRelation> stationList = stationPalletRelationService.findListByField("palletPositionId", palletBasic.getPallet_position_id());
            String stationId = stationList.get(0).getStationId();
            Station station = stationService.getStationByNo(stationId);
            String logStationNo = station.getStationNoL1();
            Map<String, Object> keyFieldsMap = new HashMap<>();
            keyFieldsMap.put("is_virtual",is_virtual);
            keyFieldsMap.put("pallet_position_no",pallet_position_no);
            keyFieldsMap.put("pallet_no",pallet_no);
            keyFieldsMap.put("palletized_qty",palletized_qty);
            keyFieldsMap.put("is_full",is_full);
            log.debug(logService.formatMap("处理托盘数据公共方法-----开始", logStationNo,null, keyFieldsMap));

            //如果当前托盘的“已码放数量”为0，则根据托盘编号从“托盘基础信息表”删除当前数据，否则执行以下逻辑：
            if (palletized_qty == 0) {
                log.debug(logService.formatMap("处理托盘数据公共方法-----已码放数量为空直接删除托盘解除信息表", logStationNo,null, keyFieldsMap));
                // palletBasicService.delete(pallet_no);
                palletBasicService.deleteByPalletNo(pallet_no);
            } else {
                //如果拉走托盘“是否已满”属性为“是”或者“是否虚拟托盘”为“是”或者入参“中控托盘编号”为空，则“是否存入历史表”为“true”。
                if(is_full == 1 || is_virtual == 1 || StringUtils.isEmpty(ccs_pallet_no) ){
                    flag = true;
                }


                //如果拉走托盘“是否已满”属性为“是”或者“是否虚拟托盘”为是，
                // 则首先将该托盘数据从“托盘基础信息表”中拷贝到“托盘基础信息历史表”，
                // 其次将该托盘数据从“托盘基础信息表”删除。
                //如果“是否存入历史表”为“true”
                if (flag) {   //已码满
                    log.debug(logService.formatMap("处理托盘数据公共方法-----托盘已码满或者是虚拟托盘1", logStationNo,null, keyFieldsMap));
                    //将该托盘数据从“托盘基础信息表”中拷贝到“托盘基础信息历史表”
                    palletBasicHistory = new PalletBasicHistory();

                    //达不到预期效果就用get，set方法赋值
                    if (palletBasic != null) {
                        //如果托盘基础信息表中的预码放数量大于已码放数量，在拷贝到“托盘基础信息历史表”或者“托盘半托基础信息”时
                        //需要将预码放数量等于已码放数量，预码放重量等于已码放重量。
                        BeanUtils.copyProperties(palletBasic, palletBasicHistory);
                        if (palletBasic.getPre_qty() > palletBasic.getPalletized_qty()) {
                            //palletBasic.setPre_qty(palletBasic.getPalletized_qty());
                            palletBasicHistory.setPre_weight(palletBasicHistory.getPalletized_weight());
                            palletBasicHistory.setPre_qty(palletBasicHistory.getPalletized_qty());
                        }
                        palletBasicHistory.setStatus(0);
                        palletBasicHistoryService.save(palletBasicHistory);
                        palletBasicService.deleteByPalletPositionId(palletBasic.getPallet_position_id());
                        // palletHalfBasicService.delete(palletHalfBasic.getId());
                        log.debug(logService.formatMap("处理托盘数据公共方法-----将托盘基础信息表数据拷贝到托盘基础信息历史表", logStationNo,null, keyFieldsMap));
                    }

                }
                // 如果拉走托盘“是否已满”属性为“否”，
                // 则将该托盘数据从“托盘基础信息表”中拷贝到“托盘半托基础信息”。
                // 并将该托盘数据从“托盘基础信息表”删除。
                if (!flag) {
                    log.debug(logService.formatMap("处理托盘数据公共方法-----托盘没满且不是虚拟托盘", logStationNo,null, keyFieldsMap));
                    if (palletBasic != null) {

                        palletHalfBasic = new PalletHalfBasic();
                        BeanUtils.copyProperties(palletBasic, palletHalfBasic);

                        //如果托盘基础信息表中的预码放数量大于已码放数量，在拷贝到“托盘基础信息历史表”或者“托盘半托基础信息”时
                        // 需要将预码放数量等于已码放数量，预码放重量等于已码放重量。
                        if (palletBasic.getPre_qty() > palletBasic.getPalletized_qty()) {
                            //                            palletBasic.setPre_qty(palletBasic.getPalletized_qty());
                            palletHalfBasic.setPre_weight(palletHalfBasic.getPalletized_weight());
                            palletHalfBasic.setPre_qty(palletHalfBasic.getPalletized_qty());
                        }
                        //往托盘半托基础信息表迁移数据时应该将托盘状态置为已就绪
                        palletHalfBasic.setStatus(1);
                        palletHalfBasicService.save(palletHalfBasic);
                        PalletBasic basic = palletBasicService.findByID(palletBasic.getId());
                        if (basic!=null){
                            palletBasicService.delete(palletBasic.getId());
                        }

                        log.debug(logService.formatMap("处理托盘数据公共方法-----将托盘基础信息表数据拷贝到半托表", logStationNo,null, keyFieldsMap));
                    }

                }
            }
            //2.todo 处理托盘已码放工件信息表。

            //如果拉走托盘“是否已满”属性为“是”或者“是否虚拟托盘”为是，
            // 则首先将该托盘数据从“托盘已码放工件信息表”中拷贝到“托盘已码放工件信息历史表”，
            // 其次并将该托盘数据从“托盘已码放工件信息表”删除。
            if (flag) {       //已码满
                log.debug(logService.formatMap("处理托盘数据公共方法-----托盘满了且是虚拟托盘", logStationNo,null, keyFieldsMap));
                if (palletBasic != null) {
                    palletPostStackPartList = palletPostStackPartService.findByPalletBasicId(palletBasic.getId());

                    for (PalletPostStackPart palletPostStackPart : palletPostStackPartList) {
                        palletPostStackPartHistory = new PalletPostStackPartHistory();
                        BeanUtils.copyProperties(palletPostStackPart, palletPostStackPartHistory);
                        palletPostStackPartHistory.setPre_palletized_height(palletPostStackPartHistory.getPalletized_height());
                        palletPostStackPartHistory.setPre_palletized_qty(palletPostStackPartHistory.getPalletized_qty());
                        palletPostStackPartHistoryService.save(palletPostStackPartHistory);
                        //将该托盘数据从“托盘已码放工件信息表”删除 这里改为循环删除因为下面的删除可能报锁表 原因未知
                        palletPostStackPartService.delete(palletPostStackPart.getId());
                    }
                    //将该托盘数据从“托盘已码放工件信息表”删除
//                    palletPostStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    //从“托盘半托已码放工件信息表”中删除该托盘的信息。
                    palletHalfPostStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    log.debug(logService.formatMap("处理托盘数据公共方法-----删除已码放表和半托已码放表", logStationNo,null, keyFieldsMap));
                }
            }
            //如果拉走托盘“是否已满”属性为“否”，
            // 则将该托盘数据从“托盘已码放工件信息表”中拷贝到“托盘半托已码放工件信息表”。
            // 并将该托盘数据从“托盘已码放工件信息表”删除。
            if (!flag) {         //未码满
                log.debug(logService.formatMap("处理托盘数据公共方法-----托盘没码满1", logStationNo,null, keyFieldsMap));
                if (palletBasic != null) {
                    palletPostStackPartList = palletPostStackPartService.findByPalletBasicId(palletBasic.getId());

                    //将该托盘数据从“托盘已码放工件信息表”中拷贝到“托盘半托已码放工件信息表”
                    for (PalletPostStackPart palletPostStackPart : palletPostStackPartList) {
                        palletHalfPostStackPart = new PalletHalfPostStackPart();
                        BeanUtils.copyProperties(palletPostStackPart, palletHalfPostStackPart);
                        palletHalfPostStackPart.setPre_palletized_height(palletHalfPostStackPart.getPalletized_height());
                        palletHalfPostStackPart.setPre_palletized_qty(palletHalfPostStackPart.getPalletized_qty());
                        palletHalfPostStackPartService.save(palletHalfPostStackPart);
                        palletPostStackPartService.delete(palletPostStackPart.getId());
                    }
                    //将该托盘数据从“托盘已码放工件信息表”删除。
//                    palletPostStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    log.debug(logService.formatMap("处理托盘数据公共方法-----删除已码放表", logStationNo,null, keyFieldsMap));
                }
            }


            //todo 处理托盘预码放工件信息表

            //如果拉走托盘“是否已满”属性为“是”或者“是否虚拟托盘”为是，从“托盘预码放工件信息表”删除该托盘的预码放信息。
            if (flag) {
                log.debug(logService.formatMap("处理托盘数据公共方法-----托盘已码满或者是虚拟托盘2", logStationNo,null, keyFieldsMap));
                if (palletBasic != null) {
                    palletPreStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    log.debug(logService.formatMap("处理托盘数据公共方法-----删除预码放表1", logStationNo,null, keyFieldsMap));
                }
            }
            //如果拉走托盘“是否已满”属性为“否”，
            // 则将该托盘数据从“托盘预码放工件信息表”中拷贝到“托盘半托预码放工件信息表”。
            // 并将该托盘数据从“托盘预码放工件信息表”删除。
            if (!flag) {
                log.debug(logService.formatMap("处理托盘数据公共方法-----托盘没码满2", logStationNo,null, keyFieldsMap));
                if (palletBasic != null) {

                    palletPreStackPartList = palletPreStackPartService.findByPalletBasicId(palletBasic.getId());

                    for (PalletPreStackPart ppsp : palletPreStackPartList) {
                        palletHalfPreStackPart = new PalletHalfPreStackPart();
                        BeanUtils.copyProperties(ppsp, palletHalfPreStackPart);
                        palletHalfPreStackPartService.save(palletHalfPreStackPart);
                        //从“托盘预码放工件信息表”删除该托盘的预码放信息。
                        palletPreStackPartService.delete(ppsp.getId());
                    }
                    //从“托盘预码放工件信息表”删除该托盘的预码放信息。
//                    palletPreStackPartService.deleteByPalletBasicId(palletBasic.getId());
                    log.debug(logService.formatMap("处理托盘数据公共方法-----删除预码放表2", logStationNo,null, keyFieldsMap));
                }

            }
            //todo 处理“托盘预分配工件实时表”。
            //对于非虚拟盘 ，分配托盘id为托盘编号，码盘工位码盘状态为1（码盘成功），从“托盘预分配工件实时表”删除对应的数据。
            if(flag && is_virtual == 0){
                log.debug(logService.formatMap("处理托盘数据公共方法-----不是虚拟托盘", logStationNo,null, keyFieldsMap));
                palletPreAllocatePartRealtimesService.deleteByPalletNoAndStackStatus(pallet_no, 1);
                log.debug(logService.formatMap("处理托盘数据公共方法-----删除实时表", logStationNo,null, keyFieldsMap));
            }
            if(!flag && is_virtual == 0){
                //如果“是否存入历史表”为“false”并且托盘“是否虚拟托盘”属性为“否”，分配托盘id为托盘编号，码盘工位码盘状态为1（码盘成功），从“托盘预分配工件实时表”拷贝到“托盘预分配工件历史表”。
                log.debug(logService.formatMap("处理托盘数据公共方法-----移动实时表数据到历史表中", logStationNo,null, keyFieldsMap));
                List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.getByPalletNoAndStackStatus(pallet_no,1);
                if(palletPreAllocatePartRealtimesList != null && palletPreAllocatePartRealtimesList.size() > 0){
                    for(PalletPreAllocatePartRealtimes ppapr : palletPreAllocatePartRealtimesList){
                        PalletPreAllocatePartHistories palletPreAllocatePartHistories = new PalletPreAllocatePartHistories();
                        BeanUtils.copyProperties(ppapr, palletPreAllocatePartHistories);
                        palletPreAllocatePartHistories.setPallet_no(pallet_no);
                        palletPreAllocatePartHistories.setStack_status(1);
                        palletPreAllocatePartHistoriesService.save(palletPreAllocatePartHistories);
                        palletPreAllocatePartRealtimesService.delete(ppapr.getId());
                    }
                }
                log.debug(logService.formatMap("处理托盘数据公共方法-----复制实时表数据到历史表中完成", logStationNo,null, keyFieldsMap));
//                palletPreAllocatePartRealtimesService.deleteByPalletNoAndStackStatus(pallet_no, 1);
                log.debug(logService.formatMap("处理托盘数据公共方法-----删除实时表数据完成", logStationNo,null, keyFieldsMap));
            }
            log.debug(logService.formatMap("处理托盘数据公共方法-----结束", logStationNo,null, keyFieldsMap));
        }
    }

    /**
     * 定时更换托盘
     */
    public void palletToBeChangedTiming() {
        //（1）获取需要更换托盘列表。“托盘待更换表”和“托盘基础信息表”联表查询，获取需更换托盘的相关信息。
        List<Map<String, Object>> needChangePallet = palletToBeChangedService.findNeedChangePallet();
        int is_virtual;                  //是否虚拟托盘  0否，1是。预留
        String trigger_opportunity;         //触发换盘时机  0:系统判断换盘，1：人工点击按钮换盘
        String pallet_position_no;       //拉走托盘位置编号
        String pallet_no;                //拉走托盘编号
        String ccs_pallet_no;            //拉走中控托盘编号
        String back_ccs_pallet_no = null;           //拉回托盘编号
        String back_pallet_position_no;  //拉回托盘位置编号
        String back_pallet_type;         // 托盘尺寸类型 10超小托盘，20小托盘，30中托盘，40大托盘，50 超宽托盘,60超长托盘，70 超大托盘…。
        int is_full;                     //是否已满  0否，1是 初始值为0
        int palletized_qty;              //已码放数量
        String pallet_state;         //更换之前托盘就绪状态
        PalletBasic palletBasic;                                    //托盘基础信息表对象
        PalletHalfBasic palletHalfBasic;                            //托盘基础信息历史表对象
        PalletBasicHistory palletBasicHistory;                      //托盘已码放工件信息表对象
        List<PalletPostStackPart> palletPostStackPartList = new ArrayList<>();          //托盘已码放工件信息表数据
        PalletPostStackPartHistory palletPostStackPartHistory;      //托盘已码放工件信息历史表对象
        PalletHalfPostStackPart palletHalfPostStackPart;            //托盘半托已码放工件信息表
        PalletHalfPreStackPart palletHalfPreStackPart;              //托盘半托预码放工件信息表
        List<PalletPreStackPart> palletPreStackPartList = new ArrayList<>();            //托盘预码放工件信息表
        Map<String, Object> palletMap;
        List<LinkedHashMap<String, Object>> palletizedPartsInfo = new ArrayList<>();               //托盘已码放工件信息

        //（2）遍历第（1）步获取的托盘列表。
        for (int i = 0; i < needChangePallet.size(); i++) {
            List<LinkedHashMap<String, Object>> take_away_pallets = new ArrayList<>();    //需要拉走的的托盘列表
            List<LinkedHashMap<String, Object>> back_pallets = new ArrayList<>();         //需要拉回的的托盘列表
            palletMap = needChangePallet.get(i);
            trigger_opportunity = StringUtils.getStringValue(palletMap.get("trigger_opportunity"));
            is_virtual = StringUtils.getIntegerValue(palletMap.get("is_virtual"));
            pallet_position_no = StringUtils.getStringValue(palletMap.get("pallet_position_no"));
            pallet_no = StringUtils.getStringValue(palletMap.get("pallet_no"));
            ccs_pallet_no = StringUtils.getStringValue(palletMap.get("ccs_pallet_no"));
            back_pallet_position_no = StringUtils.getStringValue(palletMap.get("back_pallet_position_id"));
            palletized_qty = StringUtils.getIntegerValue(palletMap.get("palletized_qty"));
            back_pallet_type = StringUtils.getStringValue(palletMap.get("back_pallet_type_id"));
            is_full = StringUtils.getIntegerValue(palletMap.get("is_full"));
            back_ccs_pallet_no = StringUtils.getStringValue(palletMap.get("back_ccs_pallet_no"));
            pallet_state = StringUtils.getStringValue(palletMap.get("pallet_status"));

            //获取当前托盘下的子托盘
            palletBasicService.deletePallBasicByParentPositionId(pallet_position_no);
            LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("MODULE", new String[]{"分拣码盘记录","托盘记录"});
            keyFieldsMap.put("pallet_position_no", pallet_position_no);

            String logStationNo = "GBYCL";
            //托盘基础信息表数据
            palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
            if (palletBasic == null){
                List<StationPalletRelation> stationIds = stationPalletRelationService.findListByField("palletPositionId", pallet_position_no);
                String stationId = stationIds.get(0).getStationId();
                Station stationByNo = getStationByNo(stationId);
                logStationNo = stationByNo.getStationNoL1();
                log.debug(logService.formatMap("【定时更换托盘】未找到当前托盘基础信息数据", logStationNo, null, keyFieldsMap));
                continue;
            }
            //①　获取托盘是否为虚拟托盘，如果是虚拟托盘，执行以下逻辑：
            boolean flag = false;
            //调用分拣系统与小中控的“发送虚拟托盘步进”接口。
            if (is_virtual == 1) {//虚拟托盘
                //获取虚拟托盘数据  根据托盘位置编号从“虚拟托盘基础信息表”中获取任务数据。
                List<VirtualPallets> virtualPallets = virtualPalletsService.findAll(" from VirtualPallets where id = '"+pallet_no+"'  ");
                if(virtualPallets.isEmpty()){
                    virtualPallets = virtualPalletsService.findAll(" from VirtualPallets where status = 1 and pallet_position_no='" + pallet_position_no + "' order by status asc,start_time desc ");
                }
                List<PalletPostStackPart> palletPostStackParts = palletPostStackPartService.findListByField("pallet_basic_id", palletBasic.getId());
                if (!virtualPallets.isEmpty()&& !palletPostStackParts.isEmpty()) {
                    for(int z=0;z<virtualPallets.size();z++){
                        VirtualPallets  virtualPallet = virtualPallets.get(z);
                        String sort_station_no = virtualPallet.getSort_station_no();
                        String task_no = virtualPallet.getTask_no();
                        Station stationByNo = getStationByNo(sort_station_no);
                        keyFieldsMap.put("station_no2",stationByNo.getStationNo()+","+stationByNo.getStationShortName());
                        keyFieldsMap.put("virtual_steel_no",virtualPallet.getId());
                        PalletPosition palletPosition = palletPositionService.findByID(virtualPallet.getPallet_position_no());
                        keyFieldsMap.put("pallet_position_no",pallet_position_no+","+palletPosition.getPallet_short_name());

                        Station stationByNoL1 = getStationByNo(sort_station_no);
                        virtualPallet.setStatus(2);//分拣已完成
                        virtualPallet.setEnd_time(new Date());
                        virtualPalletsService.save(virtualPallet);

                        if(z>0) continue;//只报最新的 其他的改成“分拣已完成”
                        //调用分拣系统与小中控的“发送虚拟托盘步进”接口。
                        //组织上报数据
                        JSONArray requestDataArray = new JSONArray();
                        JSONObject  requestDataJson = new JSONObject();
                        requestDataJson.put("pallet_position_nos", pallet_position_no);
                        requestDataJson.put("sort_batch_nos", virtualPallet.getId());
                        requestDataArray.add(requestDataJson);

                        String localIPAndPort = PostUtil.getLocalIPAndPort();
                        String ID = UUIDGenerator.getUUID();
                        String sendURL = "http://"+localIPAndPort+"/clearResendRecord.do?id="+ID;

                        //准备请求体
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                        IicpRequestBody sanyRequestBody = new IicpRequestBody();
                        sanyRequestBody.setRequest_code(UUID.randomUUID().toString());
                        sanyRequestBody.setRequest_name("发送虚拟托盘步进");
                        sanyRequestBody.setRequest_time(sdf.format(new Date()));
                        sanyRequestBody.setRequest_data(requestDataArray);
                        sanyRequestBody.setCLEAR_URL(sendURL);

                        //获取中控url
                        String postUrl = virtualPalletsService.getInterfaceUrl("3103");
                        sanyRequestBody.setRESEND_URL(postUrl);
                        Map<String, Object> returnMap = new HashMap<>();
                        String logMsg = "向中控子系统发送【发送虚拟托盘步进】";
                        logStationNo = stationByNoL1.getStationNoL1();
                        sanyRequestBody.setStationNo1(logStationNo);
                        keyFieldsMap.put("MODULE","托盘记录");
                        String palletDetailStr = palletPositionService.getPalletDetail2(pallet_position_no,keyFieldsMap,"");
                        keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);
                        if (postUrl != null) {
                            try {
                                IicpResponseBody iicpResponseBody = palletBasicService.sendMESReportPost(postUrl, sanyRequestBody, "3103");
                                flag = true;
                                if ("0".equals(iicpResponseBody.getResponse_result()) ){
                                    keyFieldsMap.put("ACTION_VIEW_PALLET_PART",1);
                                    log.info(logService.formatMap("向中控子系统发送【发送虚拟托盘步进】发送成功，等待就绪托盘", logStationNo, JSON.toJSONString(sanyRequestBody)+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                                }else{
                                    if("404".equals(iicpResponseBody.getResponse_result())) {
                                        //发送失败将当前信息存入“发送失败报文记录表”中
                                        SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                        sendFailureMessages.setSend_to_system(51);
                                        sendFailureMessages.setId(ID);
                                        sendFailureMessages.setInterface_id("3103");
                                        sendFailureMessages.setBusiness_key(virtualPallet.getId());
                                        sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue));
                                        sendFailureMessages.setPending_url(postUrl);
                                        sendFailureMessages.setNeed_send(1);
                                        sendFailureMessages.setLast_sent_time(new Date());
                                        sendFailureMessages.setStation_no1(logStationNo);
                                        keyFieldsMap.remove("ERROR");
                                        sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                        sendFailureMessagesService.save(sendFailureMessages);
                                    }
                                    keyFieldsMap.put("ERROR",iicpResponseBody.getResponse_data());
                                    palletBasic.setStatus(4);
                                    palletBasicService.save(palletBasic);
                                    keyFieldsMap.put("ERROR",StringUtils.getLogErrorKey(iicpResponseBody,postUrl));
                                    log.error(logService.formatMap("向中控子系统发送【发送虚拟托盘步进】发送失败", logStationNo, JSON.toJSONString(sanyRequestBody)+ ("404".equals(iicpResponseBody.getResponse_result())?(String)iicpResponseBody.getResponse_data():JSON.toJSONString(iicpResponseBody, SerializerFeature.WriteMapNullValue)), keyFieldsMap));
                                }
                                //调用【反馈工位分拣完成】接口。
                                sortingCompletedStationService.sortingCompletionReport(task_no, sort_station_no);
                                boolean is_exist = redisService.hasKey(Global.redis_existException2);
                                log.debug(logService.formatMap("定时更换托盘中判断是否存在redis_existException2数据"+is_exist, logStationNo,
                                        JSON.toJSONString(sanyRequestBody)+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                                // 太重外挂 303步进之后调起302之前等待的反馈报工
                                if(is_exist){
                                    JSONArray virtualPallet1Map = (JSONArray) redisService.get(Global.redis_existException2);
                                    JSONObject jsonObject = virtualPallet1Map.getJSONObject(0);
                                    String  vp_pallet_id = jsonObject.getString("sort_batch_no");
                                    String  mission_no = jsonObject.getString("mission_no");
                                    String  casing_model = jsonObject.getString("casing_model");
                                    String  steel_station_no = jsonObject.getString("steel_station_no");
                                    Tasks taskParam = receiveTaskService.findByID(mission_no);
                                    if (null != taskParam && 1==taskParam.getTask_status()) {
                                        sortingCompletedStationService.stationCompletionReport(taskParam.getTask_group_no(), steel_station_no, casing_model, 1);
                                    }
                                    redisService.del(Global.redis_existException2);
                                    log.debug(logService.formatMap("虚拟托盘步进中删除redis_existException2数据", logStationNo,
                                            JSON.toJSONString(sanyRequestBody)+JSON.toJSONString(iicpResponseBody), keyFieldsMap));
                                }
                            } catch (Exception e) {
                                keyFieldsMap.put("ERROR",e.getMessage());
                                String exceptionInfo = StringUtils.getExceptionInfo(e);
                                //发送失败将当前信息存入“发送失败报文记录表”中
                                SendFailureMessages sendFailureMessages = new SendFailureMessages();
                                sendFailureMessages.setId(ID);
                                sendFailureMessages.setSend_to_system(51);
                                sendFailureMessages.setInterface_id("3103");
                                sendFailureMessages.setBusiness_key(virtualPallet.getId());
                                sendFailureMessages.setPending_content(JSON.toJSONString(sanyRequestBody, SerializerFeature.WriteMapNullValue));
                                sendFailureMessages.setPending_url(postUrl);
                                sendFailureMessages.setNeed_send(1);
                                sendFailureMessages.setLast_sent_time(new Date());
                                sendFailureMessages.setStation_no1(logStationNo);
                                keyFieldsMap.remove("ERROR");
                                sendFailureMessages.setKey_fields(JSON.toJSONString(keyFieldsMap));
                                sendFailureMessagesService.save(sendFailureMessages);
                                palletBasic.setStatus(4);
                                palletBasicService.save(palletBasic);
                                log.error(logService.formatMap("向中控子系统发送【发送虚拟托盘步进】发送异常", logStationNo, JSON.toJSONString(sanyRequestBody), keyFieldsMap));
                            }
                        }
                    }
                }else if(palletPostStackParts.isEmpty()){
                    flag = true;
                    sortingSystemDataInterfaceTransitionController.palletStep(pallet_position_no);
                }
            } else { //实际托盘
                try {
                    String stack_station_no = "";
                    log.debug(logService.formatMap("定时更换托盘-----实际托盘定时更换托盘任务开始", logStationNo, null, keyFieldsMap));
                    if (palletBasic!=null) {
                        log.debug(logService.formatMap("定时更换托盘-----palletBasic不为空", logStationNo, null, keyFieldsMap));
                        List<StationPalletRelation> stationList = stationPalletRelationService.findListByField("palletPositionId", palletBasic.getPallet_position_id());
                        String stationId = stationList.get(0).getStationId();
                        Station station = getStationByNo(stationId);
                        stack_station_no = station.getParentId();
                        logStationNo = station.getStationNoL1();
                    }else{
                        List<StationPalletRelation> stationIds = stationPalletRelationService.findListByField("palletPositionId", pallet_position_no);
                        String stationId = stationIds.get(0).getStationId();
                        Station station = getStationByNo(stationId);
                        stack_station_no = station.getParentId();
                    }
                    String palletChangeType = getParam("change_pallet_type");
                    //如果“托盘更换方式”为“1 手动更换”，则修改“托盘基础信息表”的“（就绪）状态”为“5需更换”。
                    if("1".equals(palletChangeType) && palletBasic != null){
                        keyFieldsMap.put("pallet_basic_id",palletBasic.getId());
                        palletBasic.setStatus(5);
                        palletBasicService.save(palletBasic);
                        log.debug(logService.formatMap("“托盘更换方式”为“1 手动更换”，则修改“托盘基础信息表”的“（就绪）状态”为“5需更换”", logStationNo,null, keyFieldsMap));
                    }
                    //如果“托盘更换方式”为“1 手动更换”并且“触发换盘时机”为“0 系统判断换盘”，则从“托盘待更换表”删除对应数据，结束处理。
                    if("1".equals(palletChangeType) && "0".equals(trigger_opportunity)){
                        if (palletBasic != null) {
                            log.debug(logService.formatMap("定时更换托盘-----删除托盘待更换表开始", logStationNo,null, keyFieldsMap));
                            palletToBeChangedService.deleteByTakeAwayPalletBasicId(palletBasic.getId());
                            log.debug(logService.formatMap("定时更换托盘-----删除托盘待更换表结束", logStationNo,null, keyFieldsMap));
                        }
                        log.debug(logService.formatMap("“托盘更换方式”为“1 手动更换”并且“触发换盘时机”为“0 系统判断换盘”，则从“托盘待更换表”删除对应数据，结束处理", logStationNo,null, keyFieldsMap));
                        return;
                    }
                    //查询给中控报工的已码放工件信息
                    palletizedPartsInfo = new ArrayList<>();
                    List<Map<String, Object>> dataForMes = palletPostStackPartService.findDataForMes(palletBasic.getId());
                    List<Map<String, Object>> palletizedPartsInfoHistories = palletPostStackPartService.findDataFormHistoriesForMes(palletBasic.getId());
                    dataForMes.addAll(palletizedPartsInfoHistories);
                    if (!dataForMes.isEmpty()) {
                        for (Map<String, Object> map : dataForMes) {
                            LinkedHashMap<String, Object> dataMap = new LinkedHashMap<>();
                            String task_no = StringUtils.getStringValue(map.get("task_no"));
                            String part_no = StringUtils.getStringValue(map.get("part_no"));
                            Integer sort_number = StringUtils.getIntegerValue(map.get("sort_number"));
                            String part_model = StringUtils.getStringValue(map.get("part_model"));
                            String stack_station = StringUtils.getStringValue(map.get("stack_station"));
                            String palletize_time = StringUtils.getStringValue(map.get("palletize_time"));
                            Object graph_code_content = map.get("graph_code_content");
                            Object plain_code_content = map.get("plain_code_content");
                            Object weight = map.get("weight");
                            Object process_route = map.get("process_route");
                            String others = StringUtils.getStringValue(map.get("others"));
                            if (part_model.contains("$")) {
                                int index = part_model.indexOf("$");
                                part_model = part_model.substring(0, index);
                            }
                            dataMap.put("task_no", task_no);
                            dataMap.put("sort_number", sort_number);
                            dataMap.put("part_no", StringUtils.isEmpty(part_no)?"":part_no);
                            dataMap.put("part_model", part_model);
                            dataMap.put("part_model_qty", "1");
                            dataMap.put("graph_code_content", null == graph_code_content?"":graph_code_content);
                            dataMap.put("plain_code_content",null == plain_code_content?"":plain_code_content);
                            dataMap.put("process_route", process_route);
                            dataMap.put("weight", weight);
                            dataMap.put("station_no3", stack_station);
                            dataMap.put("palletize_time", palletize_time);
                            JSONObject parseObject = JSON.parseObject(others);
                            dataMap.put("others", parseObject);
                            palletizedPartsInfo.add(dataMap);
                        }
                    }
                    //组织拉走托盘数据
                    LinkedHashMap<String, Object> dataMap = new LinkedHashMap<>();
                    dataMap.put("pallet_position_no", pallet_position_no);
                    dataMap.put("station_no2", stack_station_no);
                    dataMap.put("pallet_no", StringUtils.isEmpty(ccs_pallet_no)?"":ccs_pallet_no); //中控托盘编号，每个托盘的唯一编号。
                    // 托盘状态 0-空托(已码放数量为零时) 1-半托(托盘有件未满) 2-满托（托盘已满）
                    int pallet_status = 0;
                    if (palletized_qty != 0) {
                        if (is_full == 1) {
                            pallet_status = 2;
                        } else {
                            pallet_status = 1;
                        }
                    }

                    String systemCode = stationService.getParam("sys_code");

                    if ("zlzkgqg_fj".equals(systemCode)) {
                        pallet_status = pallet_status == 1?2:pallet_status==2?3:1;
                    }
                    dataMap.put("pallet_status", pallet_status);
                    dataMap.put("palletized_parts", palletizedPartsInfo);
                    take_away_pallets.add(dataMap);
                    //组织拉回托盘数据
                    if (StringUtils.isNotEmpty(back_pallet_position_no)) {
                        //获取托盘位置数组，用逗号“，”拆分字符串
                        String[] positionNoArray = back_pallet_position_no.split(",");
                        //获取中控托盘编号数组，如果中控托盘编号为空，数组为null，否则用逗号“，”拆分字符串
                        String[] ccsPalletNoArray = null;
                        if(StringUtils.isNotEmpty(back_ccs_pallet_no)){
                            ccsPalletNoArray = back_ccs_pallet_no.split(",");
                        }
                        //获取托盘类型数组，用逗号“，”拆分字符串
                        String[] palletTypeStrArray = back_pallet_type.split(",");
                        //填充拉回托盘信息，如果中控托盘编号为空，填充空字符串
                        for(int j=0;j<positionNoArray.length;j++){
                            List<StationPalletRelation> stationList = stationPalletRelationService.findListByField("palletPositionId", positionNoArray[j]);
                            String stationId = stationList.get(0).getStationId();
                            Station station = getStationByNo(stationId);
                            LinkedHashMap<String, Object> dataMap02 = new LinkedHashMap<>();
                            dataMap02.put("back_pallet_position_no", positionNoArray[j]);
                            dataMap02.put("station_no2",  station.getParentId());
                            //这里加入索引判断是因为有的托盘没有托盘编号会索引越界
                            dataMap02.put("back_pallet_no", StringUtils.isNotEmpty(back_ccs_pallet_no)&&ccsPalletNoArray.length>j?ccsPalletNoArray[j]:"");
                            dataMap02.put("pallet_usage", 0);
                            dataMap02.put("pallet_type", palletTypeStrArray[j]);
                            back_pallets.add(dataMap02);
                        }
                    }
                    log.debug(logService.formatMap("定时更换托盘-----组装报文结束", logStationNo, null, keyFieldsMap));
                    LinkedHashMap<String, Object> map = new LinkedHashMap<>();
                    map.put("take_away_pallets", take_away_pallets);
                    map.put("back_pallets", back_pallets);
                    List<Map<String, Object>> sendList = new ArrayList<>();
                    sendList.add(map);
                    // 调用“通知更换/呼叫托盘”接口，上报中控
                    log.debug(logService.formatMap("定时更换托盘-----调用通知更换托盘接口开始", logStationNo, null, keyFieldsMap));
                    boolean isSend = changePalletReport(pallet_no, sendList, pallet_state);
                    keyFieldsMap.put("isSend", isSend);
                    log.debug(logService.formatMap("定时更换托盘-----调用通知更换托盘接口结束", logStationNo, null, keyFieldsMap));
                    if("1".equals(palletChangeType)){ //手动方式再changePalletReport(pallet_no, sendList, pallet_state)中已迁移数据到立库，后面无需迁移数据
                        flag = false;
                    }else{
                        flag = true;
                    }

                }catch (Exception e){
                    keyFieldsMap.put("ERROR",StringUtils.getExceptionInfo(e));
                    log.error(logService.formatMap("定时更换托盘-----调用通知更换托盘接口结束,出现问题", logStationNo, null, keyFieldsMap));
                }
            }
            //处理托盘数据公共方法
            if (flag){
                log.debug(logService.formatMap("定时更换托盘-----处理托盘基础数据开始", logStationNo,null, keyFieldsMap));
                handlePalletToBeChangedData(pallet_position_no);
                log.debug(logService.formatMap("定时更换托盘-----处理托盘基础数据结束", logStationNo,null, keyFieldsMap));
            }
            //从“托盘待更换表”中删除该托盘的数据。
            if (palletBasic != null) {
                keyFieldsMap.put("pallet_basic_id",palletBasic.getId());
                log.debug(logService.formatMap("定时更换托盘-----删除托盘待更换表开始", logStationNo,null, keyFieldsMap));
                palletToBeChangedService.deleteByTakeAwayPalletBasicId(palletBasic.getId());
                log.debug(logService.formatMap("定时更换托盘-----删除托盘待更换表结束", logStationNo,null, keyFieldsMap));
            }
        }
    }

}
