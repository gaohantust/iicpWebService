package com.tjpd.sortingMatching.vision.returnPart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.coding.casingPartCodings.service.CasingPartCodingsService;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.standardPartCodings.service.StandardPartCodingsService;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletPullingStrategy.PalletPullAwayStrategy;
import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerPlan;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategySub;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.*;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.partSizeSucker.domain.PartSizeSucker;
import com.tjpd.setting.partSizeSucker.service.PartSizeSuckerService;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.domain.StationPalletRelation;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.casingPartFeatures.service.CasingPartFeaturesService;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSuckerSub;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerSubService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.sortingPartStart.SortingPartStartService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.domain.UnSortPartsTemp;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.service.UnSortPartsTempService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultStationsService;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultsService;
import com.tjpd.sortingMatching.standardPartFeatures.service.StandardPartFeaturesService;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSuckerSub;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerSubService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnPartVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import com.tjpd.system.GlobalLock;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundListOperations;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReturnPartService {
    private final static Logger log = LoggerFactory.getLogger(ReturnPalletService.class);

    private LogService logService = new LogService();
    @Autowired
    private UnSortPartsTempService unSortPartsTempService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private PalletizerPlan palletizerPlan;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;
    @Autowired
    private StandardPartSuckerService standardPartSuckerService;
    @Autowired
    private CasingPartFeaturesService casingPartFeaturesService;
    @Autowired
    private StandardPartFeaturesService standardPartFeaturesService;
    @Autowired
    private CasingPartCodingsService casingPartCodingsService;
    @Autowired
    private StandardPartCodingsService standardPartCodingsService;
    @Autowired
    private CasingPartSuckerSubService casingPartSuckerSubService;
    @Autowired
    private StandardPartSuckerSubService standardPartSuckerSubService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PartSizeSuckerService partSizeSuckerService;
    //    @Autowired
//    private ReturnPalletPositionService returnPalletPositionService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private StartSortTaskService startSortTaskService;
    @Autowired
    private SortingResultsService sortingResultsService;
    @Autowired
    private SortingResultStationsService sortingResultStationsService;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private PalletPullAwayStrategy palletPullAwayStrategy;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private IicpLock iicpLock;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private SortingPartStartService sortingPartStartService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private ReturnMGMPPartService returnMGMPPartService;
    @Autowired
    private ReturnOGMPPartService returnOGMPPartService;
    @Autowired
    private ReturnCPLPartService returnCPLPartService;


    ExecutorService newFixedThreadPool = Executors.newFixedThreadPool(10);

    /**
     * 8.4.2.返回钢板的工件信息（发送下一个可分拣的工件，第二批）
     *
     * @param station2        二级工位实体
     * @param sortPartId      已分拣工件id（如果是实际钢板，就是预分配表id，否则就是虚拟托盘工件表id）
     * @param taskNo          任务编号
     * @param virtualPalletNo 虚拟托盘编号
     * @param casingModel     套料图型号
     */
    public void invokeReturnPart(Station station2, String sortPartId, String taskNo, String virtualPalletNo,
                                 String casingModel, Map<String, Object> keyFieldsMap) {
        newFixedThreadPool.execute(() -> {
            _invokeReturnPart(station2, sortPartId, taskNo, virtualPalletNo, casingModel, keyFieldsMap);
        });
    }

    private void _invokeReturnPart(Station station2, String sortPartId, String taskNo, String virtualPalletNo,
                                   String casingModel, Map<String, Object> keyFieldsMap) {
        String firstLayerStationNo = station2.getStationNoL1();//一级工位号
        String secondLayerStationNo = station2.getStationNo();//二级工位号
        //获取该分拣工位对应的锁对象
        ReentrantLock sortingStrategyLock = GlobalLock.getStationLocksOfSortingStrategy(firstLayerStationNo);
        //声明变量“未分拣工件列表”List<Part> notSortParts
        List<Part> notSortParts = new ArrayList<>();
        //声明变量“发送工件列表”List<Part> sendParts
        List<Part> sendParts = new ArrayList<>();

        try {
            //取得分拣工位锁。
            sortingStrategyLock.lock();

            //获取“未分拣工件列表”
            if (station2.getIsVirtualSteel()) {
                List<Map<String, Object>> partMapList =
                        virtualPalletPartsService.getByVirtualPalletNo(virtualPalletNo, 0);
                for (Map<String, Object> map : partMapList) {
                    String mapCasingModel = StringUtils.getStringValue(map.get("casing_model"));
                    Casings casings = casingService.findByField("casing_model", mapCasingModel);
                    int oldSortNumber = StringUtils.getIntegerValue(map.get("sort_number"));
                    CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casings.getId(), oldSortNumber);
                    String id = casingPart.getId();
                    String virtualPalletPartId = StringUtils.getStringValue(map.get("id"));
                    String casingId = casings.getId();
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    int sortNumber = StringUtils.getIntegerValue(map.get("new_sort_number"));
                    int sizeTypeNo = StringUtils.getIntegerValue(map.get("size_type_no"));
                    int grab_type = StringUtils.getIntegerValue(map.get("grab_type"));
                    String partNo = casingPart.getPart_no();
                    String partFlow = StringUtils.getStringValue(map.get("part_flow"));
                    String graphCodeContent = StringUtils.getStringValue(map.get("graph_code_content"));
                    String plainCodeContent = StringUtils.getStringValue(map.get("plain_code_content"));
                    String stackStationNo3 = StringUtils.getStringValue(map.get("station_no3"));
                    Part part = new Part();
                    part.setId(id);
                    part.setVirtualPalletPartId(virtualPalletPartId);
                    part.setCasingId(casingId);
                    part.setPartModel(partModel);
                    part.setSortNumber(sortNumber);
                    part.setSizeTypeNo(sizeTypeNo);
                    part.setPartNo(partNo);
                    part.setPartFlow(partFlow);
                    part.setGraphCodeContent(graphCodeContent);
                    part.setPlainCodeContent(plainCodeContent);
                    part.setStackStationNo3(stackStationNo3);
                    part.setGrabType(grab_type);
                    notSortParts.add(part);
                }
            } else {
                List<Map<String, Object>> partMapList =
                        palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(taskNo, secondLayerStationNo, 0);
                for (Map<String, Object> map : partMapList) {
                    //获取 属性 allocated 的值 如果 值不是1 进行下一次遍历
                    if (StringUtils.getIntegerValue(map.get("allocated")) != 1) {
                        continue;
                    }

                    String mapCasingModel = StringUtils.getStringValue(map.get("casing_model"));
                    Casings casings = casingService.findByField("casing_model", mapCasingModel);
                    String id = StringUtils.getStringValue(map.get("casing_part_id"));
                    String palletPreAllocatePartRealtimesId = StringUtils.getStringValue(map.get("id"));
                    String casingId = casings.getId();
                    String partModel = StringUtils.getStringValue(map.get("part_model"));
                    int sortNumber = StringUtils.getIntegerValue(map.get("sort_number"));
                    int sizeTypeNo = StringUtils.getIntegerValue(map.get("size_type_no"));
                    int grab_type = StringUtils.getIntegerValue(map.get("grab_type"));
                    String partNo = StringUtils.getStringValue(map.get("part_no"));
                    String partFlow = StringUtils.getStringValue(map.get("part_flow"));
                    String graphCodeContent = StringUtils.getStringValue(map.get("graph_code_content"));
                    String plainCodeContent = StringUtils.getStringValue(map.get("plain_code_content"));
                    String stackStationNo3 = StringUtils.getStringValue(map.get("stack_station"));
                    String sortStationNo3 = StringUtils.getStringValue(map.get("sort_station"));
                    Part part = new Part();
                    part.setId(id);
                    part.setPalletPreAllocatePartRealtimesId(palletPreAllocatePartRealtimesId);
                    part.setCasingId(casingId);
                    part.setPartModel(partModel);
                    part.setSortNumber(sortNumber);
                    part.setSizeTypeNo(sizeTypeNo);
                    part.setPartNo(partNo);
                    part.setPartFlow(partFlow);
                    part.setGraphCodeContent(graphCodeContent);
                    part.setPlainCodeContent(plainCodeContent);
                    part.setStackStationNo3(stackStationNo3);
                    part.setSortStationNo3(sortStationNo3);
                    part.setGrabType(grab_type);
                    notSortParts.add(part);
                }
            }

            //获取“发送工件列表”
            if (StringUtils.isEmpty(sortPartId)) {
                sendParts.addAll(notSortParts);
            } else {
                //获取当前工件数据。
                int grab_type = -1;
                String thirdLayerStationNo = "";
                if (station2.getIsVirtualSteel()) {
                    //如果是虚拟钢板，就是虚拟托盘工件表id
                    VirtualPalletParts virtualPalletParts = virtualPalletPartsService.findByID(sortPartId);
                    grab_type = virtualPalletParts.getGrab_type();
                    thirdLayerStationNo = virtualPalletParts.getStation_no3();
                } else {
                    //如果是实际钢板，就是预分配表id
                    PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes =
                            palletPreAllocatePartRealtimesService.findByID(sortPartId);
                    grab_type = palletPreAllocatePartRealtimes.getGrab_type();
                    thirdLayerStationNo = palletPreAllocatePartRealtimes.getSort_station();
                }

                if (grab_type == 2) {
                    //如果当前工件数据中“抓取工件类型”为２（桁架双抓），将“未分拣工件列表”全部插入“发送工件列表”中
                    sendParts.addAll(notSortParts);
                } else {
                    //从“未分拣工件列表”中获取与上面“当前工件数据”中三级工位编号对应的所有工件数据，插入“发送工件列表”中 传了part_id说明是保存的时候触发应该再发一个和该工件相同工位的工件
                    for (Part p : notSortParts) {
                        String pStackStationNo3 = p.getStackStationNo3();
                        if (thirdLayerStationNo.equals(pStackStationNo3) || thirdLayerStationNo.equals(p.getSortStationNo3())) {
                            sendParts.add(p);
                            break;
                        }
                    }
                }
            }
            Station leftStation = null; //左桁架
            Station rightStation = null; //右桁架
            //根据入参二级工位实体中工位编号调用“调取缓存数据通用方法”中getStation3sByParentId方法获取已启用三级工位实体列表
            List<Station> thirdLayerStationList = casingService.getStation3sByParentId(secondLayerStationNo);
            Map<String, Station> thirdLayerStationMap = new HashMap<>();
            for (Station s : thirdLayerStationList) {
                thirdLayerStationMap.put(s.getStationNo(), s);
            }
            List<String> tempStation = new ArrayList<>();//临时工位编号
            //遍历“发送工件列表”
            for (Part p : sendParts) {
                String pThirdLayerStationNo = p.getStackStationNo3();
                int grabType = p.getGrabType();
                if (StringUtils.isEmpty(pThirdLayerStationNo)) {
                    pThirdLayerStationNo = p.getSortStationNo3();
                }
                //如果当前待发送工件对应的已启用三级工位实体不存在（说明当前工位未启用）
                if (!(thirdLayerStationMap.containsKey(pThirdLayerStationNo) || thirdLayerStationMap.containsKey(p.getSortStationNo3()))) {
                    //更新Part实体中发送工件信息状态为2（失败）
                    p.setReturnPartStatus(2);
                    //处理下一个工件
                    continue;
                } else {
                    pThirdLayerStationNo = thirdLayerStationMap.get(pThirdLayerStationNo) == null ? thirdLayerStationMap.get(p.getSortStationNo3()).getStationNo() : thirdLayerStationMap.get(pThirdLayerStationNo).getStationNo();
                }
                if (2 == grabType) {
                    Station station = thirdLayerStationMap.get(pThirdLayerStationNo);
                    boolean leftTruss = station.getIsLeftTruss();
                    boolean rightTruss = station.getIsRightTruss();
                    if (leftTruss) {
                        leftStation = station;
                    } else if (rightTruss) {
                        rightStation = station;
                    }

                    //分别为左右桁架调用“返回钢板的工件信息（发送一个工件）”方法
                    if (leftStation != null && rightStation != null) {
                        //组织报文
                        JSONObject sendPartJsonObject = new JSONObject();
                        sendPartJsonObject.put("id", taskNo + "_" + p.getSortNumber());
                        sendPartJsonObject.put("request_log_id", "");
                        sendPartJsonObject.put("sort_station", secondLayerStationNo);
                        sendPartJsonObject.put("station_sn", station2.getSortNumber());
                        sendPartJsonObject.put("task_no", taskNo);
                        sendPartJsonObject.put("casing_model", casingModel);
                        sendPartJsonObject.put("sort_number", p.getSortNumber());
                        sendPartJsonObject.put("robot_station", leftStation.getStationNo());
                        int isSendPartForLeft = -1;
                        int isSendPartForRight = -1;
                        if (!tempStation.contains(leftStation.getStationNo())) {
                            isSendPartForLeft = steelWorkpieceDataInterface(sendPartJsonObject, null, null);
                            if (isSendPartForLeft == 0) {
                                tempStation.add(leftStation.getStationNo());
                            }
                        }
                        sendPartJsonObject.put("robot_station", rightStation.getStationNo());
                        if (!tempStation.contains(rightStation.getStationNo())) {
                            isSendPartForRight = steelWorkpieceDataInterface(sendPartJsonObject, null, null);
                            if (isSendPartForRight == 0) {
                                tempStation.add(rightStation.getStationNo());
                            }
                        }
                        if (isSendPartForLeft == 0 && isSendPartForRight == 0) {
                            //如果两个返回值都为true，表示发送双抓工件成功，退出循环
                            //如果成功，更新Part实体中发送工件信息状态为1（成功）
                            p.setReturnPartStatus(1);
                            break;
                        } else {
                            //如果失败更新Part实体中发送工件信息状态为2（失败）
                            p.setReturnPartStatus(2);
                        }
                    }
                } else if (1 == grabType) {
                    if (!tempStation.contains(pThirdLayerStationNo)) {
//                        Station thridLayerStation = thirdLayerStationMap.get(pThirdLayerStationNo)==null?thirdLayerStationMap.get(p.getSortStationNo3()):thirdLayerStationMap.get(pThirdLayerStationNo);
                        JSONObject sendPartJsonObject = new JSONObject();
                        sendPartJsonObject.put("id", taskNo + "_" + p.getSortNumber());
                        sendPartJsonObject.put("sort_station", secondLayerStationNo);
                        sendPartJsonObject.put("station_sn", station2.getSortNumber());
                        sendPartJsonObject.put("task_no", taskNo);
                        sendPartJsonObject.put("casing_model", casingModel);
                        sendPartJsonObject.put("sort_number", p.getSortNumber());
                        sendPartJsonObject.put("robot_station", pThirdLayerStationNo);
                        int isSendPart = steelWorkpieceDataInterface(sendPartJsonObject, null, null);
                        if (isSendPart == 0) {
                            p.setReturnPartStatus(1);
                            tempStation.add(pThirdLayerStationNo);
                        } else {
                            p.setReturnPartStatus(2);
                        }
                    }
                }
            }
        } catch (Exception e) {
            //TODO 异常处理
        } finally {
            sortingStrategyLock.unlock();
            //TODO 调用拉走托盘策略方法
            palletPullAwayStrategy.getPallets(sendParts, null, keyFieldsMap);
        }


    }

    /**
     * 8.4.3.返回钢板的工件信息（发送一个工件，第二批）
     *
     * @param jsonObject 请求id
     *                   工位编号(sort_station)：二级工位。
     *                   工位顺序号(station_sn)：停靠位简称。
     *                   任务编号(task_no)：实际钢板时是任务编号，虚拟钢板时是批次号（“虚拟托盘基础信息表”id）。
     *                   套料图型号(casing_model):实际钢板时是套料图型号，虚拟钢板时是批次号（“虚拟托盘基础信息表”id）。
     *                   工件序号(sort_number)：实际钢板为工件序号，虚拟钢板为“虚拟托盘工件表”中的放置工件序号。
     *                   工位编号(robot_station)：三级工位
     *                   视觉检测系统工控机共享文件夹路径
     * @return int status （0 成功、 1 发送失败、  2表示无可用位置失败、3处理失败（代码出错或数据验证出错））  ` 4需要等待另一个桁架进行双抓的工件
     */
    public int steelWorkpieceDataInterface(JSONObject jsonObject, Date reciveDate, String fileName) {
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        //（1）在所有的后续处理外面包裹try finally ，
        // 在try代码块的开始处增加：使用Redis的SetNX()方法尝试获得“getPart处理锁”，
        // 如果不能获得“getPart处理锁”则退出处理。SetNX()方法的key为“iicpWeb:getPart:{入参“二级工位实体”的“工位编号”}:{入参“三级工位实体”的“工位编号”}:lock”，value为1，
        // 过期时间为60秒。
        String logStation = "XTJK";
        String  exceptionKey = "";
        String lockKey = "iicpWeb:getPart:{sort_station}:{robot_station}:lock";
        lockKey = lockKey.replace("{sort_station}", jsonObject.getString("sort_station"));
        lockKey = lockKey.replace("{robot_station}", jsonObject.getString("robot_station"));
        boolean setNX = redisService.setNX(lockKey, 1, 60);
        if (!setNX) {
            return 3;
        }
        //TODO 获取锁
        try {
            if (reciveDate == null) {
                reciveDate = new Date();
            }
            Date date = new Date();
            SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String msg = "";
            String id = jsonObject.getString("id");
            Long request_file_time = jsonObject.getLong("request_file_time");
            String request_log_id = jsonObject.getString("request_log_id");
            AtomicReference<String> uuid = new AtomicReference<>(id);
            String sortStationNo = jsonObject.getString("sort_station");
            String sortStationSn = jsonObject.getString("station_sn");
            String task_no_old = jsonObject.getString("task_no");
            String casing_model = jsonObject.getString("casing_model");
            String robotStationNo = jsonObject.getString("robot_station");
            Integer sort_number = jsonObject.getInteger("sort_number");
            String requestSortNo = sort_number + ""; //记录视觉申请的顺序号
            String graph_code_content = jsonObject.getString("graph_code_content");//图形码内容
            String plain_code_content = jsonObject.getString("plain_code_content");//明码内容
            String task_number = jsonObject.get("task_number") == null ? "" : jsonObject.getString("task_number");
            //（1）根据工位编号（二级工位），调用“调取缓存数据通用方法”接口中的getStationByNo方法，从缓存中获取二级工位实体。
            //（2）如果二级工位实体中“是否虚拟钢板”为true且“是否打码工位”为true，
            // 判断入参中任务编号中是否存在“$”符号。如果存在，获取“$”之前的数据为任务编号做下面所有处理逻辑的参数。
            // （注：返回给视觉的returnPart文件的任务编号还是入参中的任务编号）。
            // （原因：太重分拣项目桁架打码工位虚拟托盘右半部分发送startSorting中任务编号拼接“$”字符给视觉做区分用的，
            // 视觉请求工件信息时会使用带“$”字符的任务编号，所以分拣系统需要做处理）
            Station stationByNo2 = casingPartService.getStationByNo(sortStationNo);
            boolean virtualSteel = stationByNo2.getIsVirtualSteel();
            boolean isCodingType = stationByNo2.getIsCodingType();
            if (virtualSteel && isCodingType) {
                if (task_no_old.contains("$")) {
                    int index = task_no_old.indexOf("$");
                    task_no_old = task_no_old.substring(0, index);
                }
            }

            String task_no = task_no_old;
            String realTaskNo = task_no;

            //监控中心日志----start
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String logStationNo = casingPartService.getStationByNo(robotStationNo).getStationNoL1();
            logStation = logStationNo;
            Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();


            //如果不是HTTP交互
            if(!"1".equals(visionInterfaceType)) {
                keyFieldsMap.put("vision_interface_type","共享文件夹");
            }else {
                keyFieldsMap.put("vision_interface_type","HTTP");
            }


            keyFieldsMap.put("REQUEST_ID", request_log_id);
            keyFieldsMap.put("MODULE", "");//分拣码盘记录（仅“信息”级别显示模块，始终显示）
            keyFieldsMap.put("MODULE", "");//托盘记录（仅“信息”级别显示模块，有托盘信息时才需要记录）
            keyFieldsMap.put("STATION_NO2", "");
            keyFieldsMap.put("STATION_NO3", "");
            keyFieldsMap.put("TASK_NO", "");
            keyFieldsMap.put("CASING_MODEL", "");
            keyFieldsMap.put("SORT_NUMBER", "");
            keyFieldsMap.put("VIRTUAL_STEEL_NO", "");
            keyFieldsMap.put("PART_MODEL", "");
            keyFieldsMap.put("SIZE_TYPE_NO", "");
            keyFieldsMap.put("PART_FLOW", "");
            keyFieldsMap.put("PALLET_POSITION_NO", "");
            keyFieldsMap.put("PALLET_NO", "");
            keyFieldsMap.put("PART_POSITION_NO", "");
            keyFieldsMap.put("FILE", "");
            keyFieldsMap.put("DETAIL", "");
            keyFieldsMap.put("SPENT", "");
            keyFieldsMap.put("PALLET_DETAIL", "");
            keyFieldsMap.put("ACTION_VIEW_CASING_PART", "");
            keyFieldsMap.put("ACTION_VIEW_STD_PART", "");
            keyFieldsMap.put("ACTION_VIEW_PALLET_PART", "");
            keyFieldsMap.put("FILE", fileName);


            Station secondLayerStation = stationService.getStationByNo(sortStationNo);
            if (secondLayerStation != null) {
                String stationNo2ForKeyMap = secondLayerStation.getStationNo() + ", " + secondLayerStation.getStationShortName();
                keyFieldsMap.put("STATION_NO2", stationNo2ForKeyMap);
                logStationNo = secondLayerStation.getStationNoL1();
            }

            Station thirdLayerStation = stationService.getStationByNo(robotStationNo);
            if (thirdLayerStation != null) {
                String stationNo3ForKeyMap = thirdLayerStation.getStationNo() + ", " + thirdLayerStation.getStationShortName();
                keyFieldsMap.put("STATION_NO3", stationNo3ForKeyMap);
                if ("XTJK".equals(logStationNo)) {
                    logStationNo = secondLayerStation.getStationNoL1();
                }
            }
            boolean isVirtualSteelForKeyMap = thirdLayerStation.getIsVirtualSteel();
            VirtualPallets virtualPalletsForKeyMap = null;
            VirtualPalletParts virtualPalletPartsForKeyMap = null;
            Tasks tasksForKeyMap = null;
            CasingPart casingPartForKeyMap = null;

            if (isVirtualSteelForKeyMap) {
                virtualPalletsForKeyMap = virtualPalletsService.findByID(task_no);
                if (virtualPalletsForKeyMap != null) {
                    virtualPalletPartsForKeyMap = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(task_no, sort_number);
                }
            } else {
                tasksForKeyMap = receiveTaskService.findByField("task_no", task_no);
                if (tasksForKeyMap != null) {
                    Casings casings = casingService.findByField("casing_model", casing_model);
                    if (casings != null) {
                        casingPartForKeyMap = casingPartService.getByCasingIdAndSortNumber(casings.getId(), sort_number);
                    }
                }
            }

            String casingMode = "";
            if (virtualPalletsForKeyMap != null) {
                keyFieldsMap.put("TASK_NO", virtualPalletsForKeyMap.getTask_no());
                keyFieldsMap.put("CASING_MODEL", virtualPalletsForKeyMap.getCasing_model());
                keyFieldsMap.put("VIRTUAL_STEEL_NO", virtualPalletsForKeyMap.getId());
                casingMode = virtualPalletsForKeyMap.getCasing_model();
            }

            if (tasksForKeyMap != null) {
                keyFieldsMap.put("TASK_NO", tasksForKeyMap.getTask_no());
                keyFieldsMap.put("CASING_MODEL", tasksForKeyMap.getCasing_model());
                casingMode = tasksForKeyMap.getCasing_model();
            }

            String partModel = "";
            int grab_type = 1;//工件抓取类型，1单抓，2双抓
            if (casingPartForKeyMap != null) {
                partModel = casingPartForKeyMap.getPart_model();
                grab_type = casingPartForKeyMap.getGrab_type();
            } else if (virtualPalletPartsForKeyMap != null) {
                partModel = virtualPalletPartsForKeyMap.getPart_model();
                grab_type = virtualPalletPartsForKeyMap.getGrab_type();
            }
            keyFieldsMap.put("PART_MODEL", partModel);
            StandardParts standardPart = standardPartsService.findByField("part_model", partModel);
            if (standardPart != null) {
                List<PartSizeType> partSizeTypeList = partSizeTypeService.findListByField("sizeTypeNo", standardPart.getSize_type_no());
                if (partSizeTypeList != null && partSizeTypeList.size() > 0) {
                    for (PartSizeType partSizeType : partSizeTypeList) {
                        if (1 == partSizeType.getStatus()) {
                            keyFieldsMap.put("SIZE_TYPE_NO", partSizeType.getSizeTypeName());
                            break;
                        }
                    }
                }
                //            keyFieldsMap.put("PART_FLOW", standardPart.getPart_flow());
            }
            String actionViewCasingPartStr = casingMode + "," + sort_number;
            if (isVirtualSteelForKeyMap) {
                keyFieldsMap.put("ACTION_VIEW_STD_PART", partModel);
            } else {
                keyFieldsMap.put("ACTION_VIEW_CASING_PART", actionViewCasingPartStr);
            }
            String requestDataStr = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
            //监控中心日志----end
            log.debug(logService.formatMap("向视觉子系统发送【接收视觉系统请求工件信息的数据】开始处理", logStationNo, null, keyFieldsMap));

            Map<String, Object> returnMap = new HashMap<>();
            //非空验证
            if (StringUtils.isEmpty(sortStationNo)) {
                msg = "向视觉子系统发送【工件信息】工位编号（sort_station）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            if (StringUtils.isEmpty(robotStationNo)) {
                msg = "向视觉子系统发送【工件信息】三级工位号（robot_station）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            if (StringUtils.isEmpty(task_no)) {
                msg = "向视觉子系统发送【工件信息】任务编号（task_no）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            if (StringUtils.isEmpty(casing_model)) {
                msg = "向视觉子系统发送【工件信息】套料图型号（casing_model）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            if (sort_number == null) {
                msg = "向视觉子系统发送【工件信息】工件序号（sort_number）不能为空";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            //逻辑验证
            Station sortStation = receiveTaskService.getStationByNo(sortStationNo);
            if (sortStation == null) {
                msg = "向视觉子系统发送【工件信息】工位编号（sort_station）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            Station robotStation = receiveTaskService.getStationByNo(robotStationNo);
            if (robotStation == null) {
                msg = "向视觉子系统发送【工件信息】三级工位号（robot_station）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            int robotStationStatus = robotStation.getStatus();
            if (robotStationStatus == 0) {
                msg = "向视觉子系统发送【工件信息】工位编号（sort_station）已禁用";
                returnMap.put("response_result","3");
                returnMap.put("response_data",msg);
                log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            }
            boolean isSortingType = sortStation.getIsSortingType();//是否自动分拣工位
            boolean isStackType = sortStation.getIsStackType();//是否自动码盘工位
            GotPositionNotReturnResult gotPositionNotReturnResultList = null;
            int sortingStrategy = sortStation.getSortingStrategy();
            boolean isVirtualSteel = robotStation.getIsVirtualSteel();
            VirtualPallets virtualPallets = null;
            virtualPallets = virtualPalletsService.findByID(task_no);
            String taskNo = task_no;
            VirtualPalletParts virtualPalletParts = null;
            Tasks tasks = null;
            CasingPart casingPart = null;
            if (isVirtualSteel) {

                realTaskNo = virtualPallets.getTask_no();
                Tasks realTask = receiveTaskService.findByField("task_no", realTaskNo);
                //如果上面获取的“是否虚拟钢板”为是，根据第（13）步获取的虚拟托盘基础信息表ID、工件序号从“虚拟托盘工件表”中查询数据，如果不存在，则调用子方法“处理跳过工件”。
                VirtualPalletParts palletParts = virtualPalletPartsService.queryByIdAndSortNumber(task_no, sort_number);
                if (palletParts == null) {
                    keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO", sort_number);
                    JSONObject sednJsonObject = new JSONObject();
                    JSONObject resultJson = processSkipPart(realTaskNo, task_no, stationByNo2.getStationNo(), StringUtils.getIntegerValue(sortStationSn), casing_model, sort_number, realTask.getSteel_length(), realTask.getSteel_width(), robotStation, sednJsonObject, keyFieldsMap);
                    Integer result = resultJson.getInteger("code");
                    if (result == 1) {
                        sednJsonObject = resultJson.getJSONObject("sendJsonObject");
                        keyFieldsMap = resultJson.getObject("keyFieldsMap", Map.class);
                        msg = "向视觉子系统发送【工件信息】已人工删除该工件，无需分拣";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.info(logService.formatMap(msg, logStationNo, JSON.toJSONString(sednJsonObject)+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    } else {
                        msg = "向视觉子系统发送【工件信息】工件序号（sort_number）不存在";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    }
                } else {
                    keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO", sort_number);
                    keyFieldsMap.put("SURT_NUMBER", palletParts.getSort_number());
                    //已经存在虚拟钢板码盘结果的工件，再次请求时不再响应
                    if (palletParts.getStack_status() != 0) {
                        msg = "向视觉子系统发送【工件信息】工件序号（sort_number）已存在码盘结果，不再响应工件请求";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    }
                }
            } else {
                keyFieldsMap.put("SORT_NUMBER", sort_number);
                tasks = receiveTaskService.findByField("task_no", task_no);
                //如果上面是获取的“是否虚拟钢板”为否，根据第（13）步中的套料图型号和工件序号从“托盘预分配工件实时表”中查询数据,如果不存在，则调用子方法“处理跳过工件”。
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.queryByCasingAndSortNumber(tasks.getCasing_model(), sort_number);
                //virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(task_no, sort_number);
                int no2SortingStrategy = stationByNo2.getSortingStrategy();
                if (13 == no2SortingStrategy) {
//如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，不做工件序号验证。
//否则
                } else {


                    if (palletPreAllocatePartRealtimes == null) {
                        JSONObject sednJsonObject = new JSONObject();
                        JSONObject resultJson = processSkipPart(task_no, null, stationByNo2.getStationNo(), StringUtils.getIntegerValue(sortStationSn), casing_model, sort_number, tasks.getSteel_length(), tasks.getSteel_width(), robotStation, sednJsonObject, keyFieldsMap);
                        Integer result = resultJson.getInteger("code");
                        if (result == 1) {
                            sednJsonObject = resultJson.getJSONObject("sendJsonObject");
                            keyFieldsMap = resultJson.getObject("keyFieldsMap", Map.class);
                            msg = "向视觉子系统发送【工件信息】已人工删除该工件，无需分拣";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.info(logService.formatMap(msg, logStationNo, JSON.toJSONString(sednJsonObject)+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 3;
                        } else {
                            msg = "向视觉子系统发送【工件信息】工件序号（sort_number）不存在";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 3;
                        }
                    } else {
                        boolean doubleTrussGetOnePart = isDoubleTrussGetOnePart(palletPreAllocatePartRealtimes, robotStationNo);
                        if (!doubleTrussGetOnePart) {
                            msg = "向视觉子系统发送【工件信息】等待另一个桁架完成单抓任务";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.info(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 4;
                        }
                    }
                }
                if (12 != robotStation.getSortingStrategy() && 13 != robotStation.getSortingStrategy()) {
                    //已经存在分拣结果的工件，再次请求时不再响应
                    PalletPreAllocatePartRealtimes ppaprForIsHaveResult = palletPreAllocatePartRealtimesService.queryByTaskNoAndSortNumber(tasks.getTask_no(), sort_number);
                    if (ppaprForIsHaveResult != null) {
                        if (ppaprForIsHaveResult.getStatus() != 0 && ppaprForIsHaveResult.getStatus() != 2) {
                            msg = "向视觉子系统发送【工件信息】工件序号（sort_number）已存在分拣结果，不再响应工件请求";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 3;
                        }
                    }
                }
            }
            if (isSortingType) {
                gotPositionNotReturnResultList = gotPositionNotReturnResultService.findByTaskNumberAndSortNo(task_no, sort_number);
            }
            if (isStackType) {
                VirtualPalletParts virtualPalletPart = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(task_no, sort_number);
                if (virtualPalletPart == null) {
                    msg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）不存在";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                //先获取已码放表ID，根据虚拟托盘工件实体中原钢板工件序号和任务号从“托盘预分配工件实时表”中获取已码放表ID
                String palletPreStackPartId = null;
                PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.findByTaskNoAndSortNumber(virtualPalletPartsForKeyMap.getTask_no(), virtualPalletPartsForKeyMap.getSort_number());
                if (palletPreAllocatePartRealtimes == null) {
                    PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(virtualPalletPartsForKeyMap.getTask_no(), virtualPalletPartsForKeyMap.getSort_number());
                    if (palletPreAllocatePartHistories == null) {
                        msg = "向视觉子系统发送【工件信息】未获取到托盘预分配实时数据信息";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    }
                    palletPreStackPartId = palletPreAllocatePartHistories.getPallet_pre_stack_part_id();

                } else {
                    palletPreStackPartId = palletPreAllocatePartRealtimes.getPallet_pre_stack_part_id();
                }
                gotPositionNotReturnResultList = gotPositionNotReturnResultService.getByPalletPositionIdAndSortNumber(palletPreStackPartId, sort_number);
                if (!sortStation.getIsRobotLineType()) {
                    keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO", sort_number);
                    keyFieldsMap.put("SORT_NUMBER", virtualPalletPartsForKeyMap.getSort_number());
                }
            }

        /*int sortingStrategy = sortStation.getSortingStrategy();
        boolean isVirtualSteel = robotStation.getIsVirtualSteel();
        String taskNo = task_no;
        VirtualPallets virtualPallets = null;
        VirtualPalletParts virtualPalletParts = null;
        Tasks tasks = null;
        CasingPart casingPart = null;*/
            //12)
            // 声明“工件流向”变量并赋值。从代码中查看，returnPart类中日志关键字用到了工件流向。
            //如果入参二级工位实体的“是否自动分拣工位”为是：//20240218 修改
            if (isSortingType) {
                //根据任务编号和工件序号从“生产任务子表”获取“工件流向”，并赋值给“工件流向”。
                TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(taskNo, sort_number);
                keyFieldsMap.put("PART_FLOW", taskParts.getPart_flow());
            }
            Casings casings = null;
            if (isVirtualSteel) {//false：码盘
                virtualPallets = virtualPalletsService.findByID(task_no);
                if (virtualPallets == null) {
                    msg = "向视觉子系统发送【工件信息】虚拟托盘基础信息不存在";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                if ((1 == virtualPallets.getForce_finish_status() || 2 == virtualPallets.getForce_finish_status()) && gotPositionNotReturnResultList == null) {
                    keyFieldsMap.put("DETAIL", "由于人工强制结束任务或者触发桁架分拣二工位同时步进，造成任务已被强制结束，但有工件还未保存结果。请打开“人工确认分拣/码盘结果”进行处理。");
                    msg = "向视觉子系统发送【工件信息】强制结束任务状态（force_finish_status）为需结束/已结束，不再响应工件请求";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                if (virtualPallets.getReport_status() == 1) {
                    msg = "向视觉子系统发送【工件信息】强制报工状态（report_status）为需报工，不再响应工件请求";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }

                virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(task_no, sort_number);
                /*if (virtualPalletParts == null) {
                    msg = "向视觉子系统发送【工件信息】工件序号（sort_number）不存在";
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
                    return 3;
                }*/
                realTaskNo = virtualPallets.getTask_no();
                Tasks realTask = receiveTaskService.findByField("task_no", realTaskNo);
                //如果上面获取的“是否虚拟钢板”为是，根据第（13）步获取的虚拟托盘基础信息表ID、工件序号从“虚拟托盘工件表”中查询数据，如果不存在，则调用子方法“处理跳过工件”。
                /*VirtualPalletParts palletParts = virtualPalletPartsService.queryByIdAndSortNumber(task_no, sort_number);
                if (palletParts == null){
                    JSONObject sednJsonObject = new JSONObject();
                    JSONObject resultJson = processSkipPart(realTaskNo,task_no, stationByNo2.getStationNo(), StringUtils.getIntegerValue(sortStationSn), casing_model, sort_number, realTask.getSteel_length(), realTask.getSteel_width(), robotStation, sednJsonObject, keyFieldsMap);
                    Integer result = resultJson.getInteger("code");
                    if (result == 1) {
                        sednJsonObject = resultJson.getJSONObject("sendJsonObject");
                        keyFieldsMap = resultJson.getObject("keyFieldsMap", Map.class);
                        msg = "向视觉子系统发送【工件信息】已人工删除该工件，无需分拣";
                        log.error(logService.formatMap(msg, logStationNo, JSON.toJSONString(sednJsonObject), keyFieldsMap));
                        return 3;
                    }else {
                        msg = "向视觉子系统发送【工件信息】工件序号（sort_number）不存在";
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
                        return 3;
                    }
                }*/
                //20240218 修改
                //如果入参二级工位实体的“是否虚拟钢板”为是：
                //根据任务编号和工件序号从“虚拟托盘工件表”获取“工件流向”，并赋值给“工件流向”。
                keyFieldsMap.put("PART_FLOW", virtualPalletParts.getPart_flow());
            } else {
                tasks = receiveTaskService.findByField("task_no", task_no);
                if (tasks == null) {
                    msg = "向视觉子系统发送【工件信息】任务编号（task_no）不存在";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                //（11）验证“任务编号”是否当前工位执行中任务。
                //如果上一步获取的“生产任务实体”中“任务状态”不为“1执行中”或者“二级工位编号”不等于入参中“二级工位编号”，则提示“向视觉子系统发送【工件信息】任务编号（task_no）不是当前工位执行中任务”。
                int taskStatus = tasks.getTask_status();
                if (taskStatus != 1 || !stationByNo2.getStationNo().equals(tasks.getStation_no())) {
                    msg = "向视觉子系统发送【工件信息】任务编号（task_no）不是当前工位执行中任务";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }


                //（11）验证“强制结束任务状态”是否为需结束。//如果上面获取数据为空，
                //如果“工位实体”的“分拣策略”不为“13 联抓多工件同时抓取多次码放”，执行以下逻辑：
                //如果上面获取的二级工位实体中是否（自动）分拣工位为true，
                // 那么根据入参任务编号和工件序号从“已请求工件信息（托盘位置）未返回码盘结果表”中获取数据。
                //如果上面获取的二级工位实体中是否（自动）码盘工位为true（当前是getPart方法，机器人码盘不会进来，
                // 所以不用考虑机器人码盘也是虚拟钢板工位的情况），
                // 那么根据入参虚拟托盘编号和工件序号从“已请求工件信息（托盘位置）未返回码盘结果表”中获取数据。
                if (stationByNo2.getSortingStrategy() != 13) {
                    if (gotPositionNotReturnResultList == null) {
                        if (1 == tasks.getForce_finish_status() || 2 == tasks.getForce_finish_status()) {
                            keyFieldsMap.put("DETAIL", "由于人工强制结束任务或者触发桁架分拣二工位同时步进，造成任务已被强制结束，但有工件还未保存结果。请打开“人工确认分拣/码盘结果”进行处理。");
                            msg = "向视觉子系统发送【工件信息】强制结束任务状态（force_finish_status）为需结束/已结束，不再响应工件请求";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 3;
                        }
                    }
                    if (tasks.getReport_status() == 1) {
                        msg = "向视觉子系统发送【工件信息】强制报工状态（report_status）为需报工，不再响应工件请求";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    }
                    if (tasks.getPause_status() == 1 || tasks.getPause_status() == 2) {
                        msg = "向视觉子系统发送【工件信息】暂停任务状态（pause_status）为需暂停工/已暂停，不再响应工件请求";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    }
                }

                //（18）验证“生产任务组”的生产任务是否都已完成。
                //获取“生产任务列表”。从“生产任务表”查询“任务状态”，查询条件：“生产任务组编号”为上面生产任务时的“生产任务组编号”。
                List<Tasks> tasksList = receiveTaskService.findListByField("task_group_no", tasks.getTask_group_no());

                //如果“工位实体”的“是否（自动）分拣工位”为true并且“是否拥有实物托盘”为“true”，则判断“生产任务列表”中“生产任务状态”为“3”，
                // 则提示“向视觉子系统发送【工件信息】生产任务（task_no）已完成，不再响应工件请求”，结束处理。否则判断“生产任务列表”中“生产任务状态”为“2”
                // 提示“向视觉子系统发送【工件信息】生产任务（task_no）已完成，不再响应工件请求”，结束处理。
                if (sortStation.getIsSortingType()){
                    for (Tasks task : tasksList) {
                        Integer forceFinishStatus = task.getForce_finish_status();
                        Integer pauseStatus = task.getPause_status();
                        if (forceFinishStatus == 2){
                            msg = "向视觉子系统发送【工件信息】生产任务（task_no）已结束，不再响应工件请求";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 3;
                        }
                        if (pauseStatus == 2){
                            msg = "向视觉子系统发送【工件信息】生产任务（task_no）已暂停，不再响应工件请求";
                            returnMap.put("response_result","3");
                            returnMap.put("response_data",msg);
                            log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                            return 3;
                        }
                    }
                }


                //（12）验证宁乡分拣机器人分拣工位是否存在巡边结果。
                //如果系统代码为“synxfj”并且第
                // （6）步中“isSortingType（是否（自动）分拣工位）”为true
                // 并且
                // 第（6）步中“ isRobotLineType（是否机器人小件输送线工位）”为true
                // 并且
                // 第（6）步中“hasRealPallets（是否拥有实物托盘）”为false时需要进行下列验证：
                //根据任务编号+“-”+停靠位从redis中key为“iicpWeb:synxfj:steelPlateCornerResult”获取数据，
                // 如果数据不存在则提示“向视觉子系统发送【工件信息】巡边结果不能为空”。
                String systemCode = stationService.getParam("sys_code");

                if ("synx_fj".equals(systemCode)) {
                    boolean isSortingType1 = stationByNo2.getIsSortingType();
                    boolean isRobotLineType = stationByNo2.getIsRobotLineType();
                    boolean hasRealPallets = stationByNo2.getHasRealPallets();
                    if (isSortingType1 && isRobotLineType && !hasRealPallets) {
                        String key = "iicpWeb:synxfj:steelPlateCornerResult" + sortStationNo + "-" + task_no;
                        Object o = redisService.get(key);
                        if (o == null) {
                            msg = "向视觉子系统发送【工件信息】巡边结果不能为空";
                            log.error(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
                            try {
                                String isReissueReturnPart = SysConfig.getString("isReissueReturnPart");
                                if ("1".equals(isReissueReturnPart)) {
                                    String key2 = "iicpWeb:synxfj:waitReturnPart" + task_no_old;
                                    BoundListOperations boundListOperations = redisService.getBoundListOperationsByKey(key2);
                                    jsonObject.put("fileName", fileName);
                                    String jsonString = JSON.toJSONString(jsonObject);
                                    Map<String, Object> map = JSON.parseObject(jsonString, Map.class);
                                    boundListOperations.leftPush(key, map);
                                    log.debug(logService.formatMap("未接收的工件巡边结果工件存储待待返回列表中等待巡边结果之后返回", logStationNo,
                                            JSON.toJSONString(boundListOperations), null));
                                }
                            } catch (Exception e) {
                                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                                linkedHashMap.put("ERROR", e.getStackTrace());
                                log.debug(logService.formatMap("未接收的工件巡边结果工件存储待待返回列表中等待巡边结果之后返回", logStationNo,
                                        JSON.toJSONString(linkedHashMap), null));
                            }
                            return 3;
                        }
                    }
                }

                casings = casingService.findByField("casing_model", casing_model);
                if (casings == null) {
                    msg = "向视觉子系统发送【工件信息】套料图型号（casing_model）不存在";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                casingPart = casingPartService.getByCasingIdAndSortNumber(casings.getId(), sort_number);
                if (casingPart == null) {
                    msg = "向视觉子系统发送【工件信息】工件序号（sort_number）不存在";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
            }
            if (tasks != null) {
                int taskStatus = tasks.getTask_status();
                if (1 != taskStatus) {
                    msg = "向视觉子系统发送【工件信息】任务编号（task_no）不是执行中";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                String taskStation = tasks.getStation_no();
                if (!sortStationNo.equals(taskStation)) {
                    msg = "向视觉子系统发送【请求工件信息】未在当前工位下找到正在执行的任务";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
            }


            Station firstLayerStation = receiveTaskService.getStationByNo(sortStation.getParentId());
            int firstLayerStationType = firstLayerStation.getStationType();

            //声明变量虚拟托盘编号
            String virtualPalletNo = "";
            //声明变量寻找托盘状态（0 成功、 1 发送失败、 2表示无可用位置失败）。默认为0成功
            int status = 0;

            //确定文件名
            String fileNamePrefix = sdfsss.format(new Date());
            fileName = fileNamePrefix + "_returnPart.json";

            keyFieldsMap.put("FILE", fileName);
            int grabType = 1;
            String redisKey = Global.redis_grabType2Lock + sortStationNo;
            try {
                if (standardPart != null) {
                    //联调工件同时get请求，顺序执行
                    if (sortStation.getIsStackType()) {
                        grabType = standardPart.getGrab_type();//抓取工件类型
                    } else {
                        if (casingPart != null) {
                            grabType = casingPart.getGrab_type();
                        }
                    }
                    if (2 == grabType) {
                        //  iicpLock.stationLock(sortStationNo);
                        boolean isRun = true;
                        while (isRun) {
                            isRun = redisService.synchronizedSetKey(redisKey, sortStationNo);
                            Thread.sleep(10);
                        }
                    }
                }
                msg = "向视觉子系统发送【工件信息】开始执行";
                log.debug(logService.formatMap(msg, logStationNo, null, keyFieldsMap));
                //获取工位坐标原点位置。从数据验证中第（2）步中取用工位坐标原点位置。
                int originPosition = sortStation.getOriginPosition();
                //获取钢板长宽
                double steelLength = 0;
                double steelWidth = 0;
                //获取X偏移量
                double offsetX = 0;
                if (isVirtualSteel) {
                    virtualPalletNo = taskNo;

                    //如果码盘工位虚拟钢板 获取当前虚拟托盘长宽
                    List<Map<String, Object>> palletType = palletTypeService.getByVirtualPallets(virtualPalletNo);
                    if (palletType == null || palletType.size() == 0) {
                        msg = "获取托盘类型失败";
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
                        return 3;
                    }
                    steelLength = StringUtils.getDoubleValue(palletType.get(0).get("length"));
                    steelWidth = StringUtils.getDoubleValue(palletType.get(0).get("width"));
                    offsetX = getXOffest(virtualPalletNo, secondLayerStation, steelLength);
                } else {
                    //如果为实际钢板分拣工位
                    casings = casingService.findByField("casing_model", casing_model);
                    steelLength = casings.getSteel_length();
                    steelWidth = casings.getSteel_width();
                }

                // 如果“工位实体”的“分拣策略”为“12 联抓多工件多次抓取多次码放”，则调用“处理多次抓取多次码放”，获取“多次抓取多次码放信息”
                String joint_grab_no = "";//联抓编号
                MGMPPartInfo mgmpPartInfo = null;
                if (12 == stationByNo2.getSortingStrategy()) {
                    mgmpPartInfo = returnMGMPPartService.getMGMPPartInfo(stationByNo2, robotStation, tasks, casings, offsetX, fileName, request_log_id, keyFieldsMap);
                    //如果返回值为“0 成功”，则将“多次抓取多次码放信息”的“工件序号”和“工件型号”赋值给入参的“工件序号”和“工件型号”，将“联抓编号”赋值给“联抓编号”变量
                    if (0 == mgmpPartInfo.getStatus()) {

                        //                    String requestSortNoRedisKey = "iicpWeb:" + robotStation.getParentId() + ":jointGrab:" + robotStation.getStationNo() +":"+tasks.getTask_no()+":requestSortNo:"+requestSortNo;//key为视觉请求的sort_no，value为分拣系统分配的sort_no
                        String grabPutTypes = robotStation.getGrabPutTypes();
                        if (grabPutTypes.contains(","))
                            grabPutTypes = grabPutTypes.substring(1, grabPutTypes.length() - 1);
                        String requestSortNoRedisKey = "iicpWeb:" + robotStation.getParentId() + ":jointGrab:" + grabPutTypes + ":" + robotStation.getStationNo() + ":" + tasks.getTask_no() + ":requestSortNo:" + requestSortNo;//key为视觉请求的sort_no，value为分拣系统分配的sort_no
                        redisService.set(requestSortNoRedisKey, mgmpPartInfo.getSort_number());

                        String logMsg = "向视觉子系统发送【工件信息】多次抓取多次码放策略工件序号转换";
                        Map<String, Object> keyFieldsMapForSortNo = new LinkedHashMap<String, Object>();
                        keyFieldsMapForSortNo.put("DETAIL", "视觉系统申请的工件序号为【 " + requestSortNo + " 】，转换后的工件序号为【 " + mgmpPartInfo.getSort_number() + " 】");
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.info(logService.formatMap(logMsg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMapForSortNo));

                        sort_number = mgmpPartInfo.getSort_number();
                        partModel = mgmpPartInfo.getPart_model();
                        joint_grab_no = mgmpPartInfo.getJoint_grab_no();
                        String new_id = task_no + "_" + sort_number;
                        uuid = new AtomicReference<>(new_id);
                        keyFieldsMap.put("SORT_NUMBER", sort_number);
                    } else {
                        return 3;
                    }
                }

                /**
                 * 20201027
                 * 13)声明“内部工件序号” 变量 innerSortNumber，设置为入参中“工件序号”；
                 * 14)声明“内部任务编号” 变量 innerTaskNo，设置为入参中“任务编号”。
                 * 15)声明“内部套料图型号” 变量 innerCasingModel，设置为入参中“套料图型号”
                 * 16)如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，则调用“处理同时抓取多次码放方式的工件信息”获取“同时抓取多次码放信息”Bean对象，方法入参说明如下：
                 * 二级工位实体：入参“二级工位实体”
                 * 三级工位实体：入参“三级工位实体”
                 * 任务组编号：入参“任务实体”的“任务组编号”属性值
                 * 请求报文ID：入参“请求id”
                 * ①　如果返回值不为“0 成功”，结束处理。
                 * ②　将“同时抓取多次码放信息”的“联抓编号”赋值给“联抓编号”变量；将“同时抓取多次码放信息”的“工件序号”赋值给“内部工件序号”变量；将“同时抓取多次码放信息”的“任务编号”赋值给“内部任务编号”变量；将“同时抓取多次码放信息”的“套料图型号”赋值给“内部套料图型号”变量。
                 * ③　向Redis中存入在“保存工件分拣或码盘结果”方法中用到的“内部任务编号”和“内部工件序号”。key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{入参“三级级工位实体”的“工位编号”}:{入参“任务编号”}:{入参“工件序号”}”，value为“内部任务编号”变量 + “,”+ “内部工件序号”变量。
                 */
                //声明“内部工件序号” 变量 innerSortNumber，设置为入参中“工件序号”；
                Integer innerSortNumber = sort_number;
                //声明“内部任务编号” 变量 innerTaskNo，设置为入参中“任务编号”。
                String innerTaskNo = tasks.getTask_no();
                //声明“内部套料图型号” 变量 innerCasingModel，设置为入参中“套料图型号”
                String innerCasingModel;

                String innerPartModel = "";
                //如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，则调用“处理同时抓取多次码放方式的工件信息”获取“同时抓取多次码放信息”Bean对象，
                OGMPPartInfo ogmpPartInfo = null;
                if (13 == stationByNo2.getSortingStrategy()) {
                    ogmpPartInfo = returnOGMPPartService.getOGMPPartInfo(stationByNo2, robotStation, tasks.getTask_group_no(),task_no, request_log_id,requestDataStr,keyFieldsMap);
                    if (0 != ogmpPartInfo.getStatus()) {
                        innerCasingModel = casing_model;


                        //如果返回值不为“0 成功”，结束处理
                        return 2;
                    } else {
                        //将“同时抓取多次码放信息”的“联抓编号”赋值给“联抓编号”变量；
                        joint_grab_no = ogmpPartInfo.getJointGrabNo();
                        // 将“同时抓取多次码放信息”的“工件序号”赋值给“内部工件序号”变量；
                        innerSortNumber = ogmpPartInfo.getInnerSortNumber();
                        // 将“同时抓取多次码放信息”的“任务编号”赋值给“内部任务编号”变量；
                        innerTaskNo = ogmpPartInfo.getInnerTaskNo();
                        // 将“同时抓取多次码放信息”的“套料图型号”赋值给“内部套料图型号”变量。
                        innerCasingModel = ogmpPartInfo.getInnerCasingModel();
                        List<Object[]> partList = ogmpPartInfo.getPartList();
                        if (partList != null&&partList.size()>0){
                            Object[] objects = partList.get(0);
                            innerPartModel = StringUtils.getStringValue(objects[3]);
                        }

                        //向Redis中存入在“保存工件分拣或码盘结果”方法中用到的“内部任务编号”和“内部工件序号”。
                        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{入参“三级级工位实体”的“工位编号”}:{入参“任务编号”}:{入参“工件序号”}”，
                        // value为“内部任务编号”变量 + “,”+ “内部工件序号”变量。
                        String key = "iicpWeb:" + stationByNo2.getStationNo() + ":jointGrab:" + robotStation.getStationNo() + ":" + tasks.getTask_no() + ":" + sort_number;
                        redisService.set(key, innerTaskNo + "," + innerSortNumber);
                        uuid = new AtomicReference<>(innerTaskNo + "_" + innerSortNumber);
                    }
                    List<Object[]> partList = ogmpPartInfo.getPartList();

                    String sortNumberList = partList.stream()
                            .map(objects -> StringUtils.getStringValue(objects[2]))
                            .collect(Collectors.joining(","));

                    String partModelList = partList.stream()
                            .map(objects -> StringUtils.getStringValue(objects[3]))
                            .collect(Collectors.joining(","));

                    keyFieldsMap.put("PART_MODEL", partModelList);
                    keyFieldsMap.put("SORT_NUMBER", sortNumberList);
                } else {
                    innerCasingModel = casing_model;
                }


                //组装钢板长宽、X偏移量的Map
                Map<String, Object> steelAndOffsetMap = new HashMap<>();
                steelAndOffsetMap.put("steel_length", steelLength);
                steelAndOffsetMap.put("steel_width", steelWidth);
                steelAndOffsetMap.put("offset_x", offsetX);
                //11)获取工件分配的三级工位。2023-11-13 新增设计
                //是否虚拟钢板为否时，为实际钢板分拣，执行以下逻辑：
                String stationL3 = "";
                if (isVirtualSteel) {
                    //是否虚拟钢板为是时，为虚拟钢板分拣，执行以下逻辑：
                    //根据任务编号和工件序号从“虚拟托盘工件表”查询获取“三级码盘工位编号”。
                    // 注：入参的任务编号为虚拟托盘基础表id，入参的工件序号为放置工件序号。
                    VirtualPalletParts virtualPalletIdAndNewSortNumber = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(task_no, sort_number);
                    stationL3 = virtualPalletIdAndNewSortNumber.getStation_no3();

                } else {
                    //根据任务编号和工件序号从“托盘预分配工件实时表”获取“机器人/桁架分拣工位编号”。
                    PalletPreAllocatePartRealtimes partRealtimesServiceByParams = palletPreAllocatePartRealtimesService.findByParams(innerTaskNo, String.valueOf(innerSortNumber), null);
                    stationL3 = partRealtimesServiceByParams.getSort_station();
                }

                ////获取工件分配三级工位信息。根据第②步获取的工件编号，调用“BaseService”类中“getStationByNo”方法获取工件分配三级工位信息。
                if (StringUtils.isEmpty(stationL3)) {
                    msg = "向视觉子系统发送【请求工件信息】未获取到工件分配的三级工位编号";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }
                Station stationByNoL3 = stationService.getStationByNo(stationL3);
                if (stationByNoL3 == null) {
                    msg = "向视觉子系统发送【请求工件信息】未获取到工件分配的三级工位";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return 3;
                }

                //13)	调用“还原工件数据到托盘预分配工件实时表公共方法”。入参：停靠位实体，任务编号和工件序号。
                palletPreAllocatePartRealtimesService.restorePartDataToPalletPreAllocate(stationByNo2, task_no, partModel, StringUtils.getStringValue(sort_number), null, null, "0");
                //TODO:获取钢板信息
                Map steelInfoJsonObject = getSteelInfo(sortStationNo, Integer.parseInt(sortStation.getStationShortName()), innerCasingModel,
                        steelLength, steelWidth, innerTaskNo, offsetX);
                //②　如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”,则：
                if (13 == stationByNo2.getSortingStrategy()) {
                    //使用入参的任务编号，与存入redis里的key值中的任务编号保持一致
                    steelInfoJsonObject.put("steel_no", tasks.getTask_no());
                    //“钢板信息”中“钢板横向长度毫米值”赋值为“同时抓取多次码放信息”的“基于视觉基准点的包围多张钢板范围的横向长度”；
                    steelInfoJsonObject.put("steel_width_mm", ogmpPartInfo.getSteelWidth());
                    //“钢板信息”中“钢板纵向宽度毫米值”赋值为“同时抓取多次码放信息”的“基于视觉基准点的包围多张钢板范围的纵向长度”；
                    steelInfoJsonObject.put("steel_height_mm", ogmpPartInfo.getSteelHeight());
                }


                //TODO:获取钢板工件基本信息
                Map partInfoJsonObject = null;
                int sortStationType = 0;
                try {
                    sortStationType = sortStation.getStationTypeL1();
                    if (isVirtualSteel) {
                        partInfoJsonObject = getVirtualSteelPlatePartInfo(task_no, casing_model, sort_number, robotStationNo,
                                robotStation.getStationType(), Integer.parseInt(robotStation.getStationShortName()), originPosition, steelLength,
                                steelWidth, offsetX, fileName, 1);
                    } else {
                        if (12 == stationByNo2.getSortingStrategy()) {
                            partInfoJsonObject = mgmpPartInfo.getPart_info();
                        } else {
                            partInfoJsonObject = getPartInfo(innerCasingModel, innerTaskNo, innerSortNumber, robotStationNo,
                                    robotStation.getStationType(), Integer.parseInt(robotStation.getStationShortName()), originPosition, steelLength,
                                    steelWidth, offsetX, fileName, 0);
                        }
                    }
                    if (partInfoJsonObject == null) {
                        msg = "向视觉子系统发送【工件信息】获取钢板工件基本信息为空";
                        returnMap.put("response_result","3");
                        returnMap.put("response_data",msg);
                        log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                        return 3;
                    }
                } catch (Exception e) {
                    String logMsg = "向视觉子系统发送【工件信息】组织工件信息信息处理异常";
                    keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));

                    throw e;
                }

                //TODO:获取端拾器配置信息
                List<LinkedHashMap<String, Object>> suckerInfos = null;
                try {
                    suckerInfos = new ArrayList<LinkedHashMap<String, Object>>();

                    if (Global.stationType_1601 == sortStationType) {

                    } else if (partInfoJsonObject == null || partInfoJsonObject.isEmpty()) {
                        suckerInfos = null;
                    } else {
                        if (Global.stationType_1501 == sortStationType) {
                            suckerInfos = getVirtualSteelPlatePartSuckers(task_no, stationService.getStationByNo(robotStationNo), stationByNoL3, casing_model,
                                    sort_number, robotStation.getStationShortName(), robotStation.getStationType(), originPosition, steelLength,
                                    steelWidth, offsetX, 1);
                        } else {
                            if (12 == stationByNo2.getSortingStrategy()) {
                                List<LinkedHashMap<String, Object>> sucker = new ArrayList<>();
                                sucker.add(mgmpPartInfo.getSuckers());
                                suckerInfos = sucker;
                            } else if (13 == stationByNo2.getSortingStrategy()){

                                LinkedHashMap<String, Object> suckers = ogmpPartInfo.getSuckers();
                                suckerInfos = new ArrayList<>();
                                suckerInfos.add(suckers);
                            }else {
                                suckerInfos = getSuckers(stationService.getStationByNo(robotStationNo), stationByNoL3, innerCasingModel,
                                        innerSortNumber, robotStation.getStationShortName(), robotStation.getStationType(), originPosition, steelLength,
                                        steelWidth, offsetX, 0);
                            }
                        }
                    }
                } catch (Exception e) {
                    String logMsg = "向视觉子系统发送【工件信息】组织磁吸信息处理异常";

                    keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));

                    throw e;
                }
                List<LinkedHashMap<String, Object>> featurePointsInfos = null;
                try {
                    //TODO:获取局部识别特征点位置信息
                    featurePointsInfos = new ArrayList<LinkedHashMap<String, Object>>();
                    if (Global.stationType_1601 == sortStationType) {

                    } else if (partInfoJsonObject == null || partInfoJsonObject.isEmpty()) {
                        featurePointsInfos = null;
                    } else {
                        if (isVirtualSteel) {
                            thirdLayerStation = standardPartsService.getStationByNo(robotStationNo);
                            featurePointsInfos = getVirtualSteelPlatePartFeaturePoints(task_no, thirdLayerStation,
                                    stationByNoL3, casing_model, sort_number, originPosition, steelLength, steelWidth, offsetX, 1);
                        } else {
                            if (12 != stationByNo2.getSortingStrategy()) {
                                featurePointsInfos = getFeaturePoints(stationService.getStationByNo(robotStationNo), stationByNoL3, innerTaskNo, innerCasingModel, innerSortNumber,
                                        robotStation.getStationType(), originPosition, steelLength, steelWidth, offsetX, 0);
                            }
                        }
                    }
                } catch (Exception e) {
                    String logMsg = "向视觉子系统发送【工件信息】组织特征点信息处理异常";
                    keyFieldsMap.put("ERROR", e.getMessage());
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));

                    throw e;
                }
                //如果是双抓工件获取当前二级工位下的双桁架工位
                String stationNo = robotStationNo;
                if (grab_type == 2) {
                    List<Station> station3sByParentId = stationService.getStation3sByParentId(sortStationNo);
                    for (Station station : station3sByParentId) {
                        boolean isDoubleTruss = station.getIsDoubleTruss();
                        if (isDoubleTruss) {
                            stationNo = station.getStationNo();
                        }
                    }
                }

                boolean is_all_part_size_over_pallet = false;//是否工位下所有托盘都是工件尺寸大于托盘

                //TODO:获取托盘区域位置信息
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】开始获取托盘区域信息", logStationNo, keyFieldsMap));
                List<Map<String, Object>> palletInfos = new ArrayList<Map<String, Object>>();
                Map<String, Object> palletInfoMap = null;

                boolean is_send_file = true;//是否发送return文件
                boolean is_not_used_pallet = false;
                Integer is_sort = 0;
                if (partInfoJsonObject == null || partInfoJsonObject.isEmpty()) {
                    palletInfos = null;
                } else {

                    if (Global.stationType_1601 == sortStationType) {

                    } else if (Global.stationType_1501 == sortStationType) {
                        palletInfoMap = getPalletPlace(id, null, task_no, thirdLayerStation, secondLayerStation.getStationNo(), casing_model, sort_number, uuid, graph_code_content, plain_code_content, stationByNoL3, request_log_id, keyFieldsMap);

                    } else {
                        if (8 == stationByNo2.getSortingStrategy()){
                            //②　否则如果“工位实体”的“分拣策略”为“8 考虑托盘偏载的分拣码盘”，则调用“获取考虑偏载的工件码放托盘信息”方法获取“托盘信息”作为钢板工件可放置的托盘区域位置信息；
                            String jsonString = JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue);
                            LinkedHashMap<String, Object> considerPartialLoadPalletInfo = returnCPLPartService.getConsiderPartialLoadPalletInfo(thirdLayerStation, task_no, sort_number, jsonString, keyFieldsMap);
                            List< Map<String, Object> > pallet = new ArrayList<>();
                            pallet.add(considerPartialLoadPalletInfo);
                            palletInfos = pallet;
                            insertGotPositionNotReturnResult(task_no + "_" + sort_number, robotStation, casing_model, sort_number, task_no, partModel, considerPartialLoadPalletInfo,"");
                        }else if (12 == stationByNo2.getSortingStrategy()) {
                            is_sort = 1;//分拣
                            List<Map<String, Object>> pallet = new ArrayList<>();
                            pallet.add(mgmpPartInfo.getPallet());
                            palletInfos = pallet;
                            //如果当前工位是否需要联抓工件为true，将实时表中相同联抓编号的工件的分拣状态全部改成分拣中
                            String palletId = StringUtils.getStringValue(mgmpPartInfo.getPallet().get("pallet_id"));
                            PalletBasic palletBasic = palletBasicService.findByID(palletId);
                            if (palletBasic != null) {
                                TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(taskNo, sort_number);
                                taskParts.setCcs_pallet_no(palletBasic.getCcs_pallet_no());
                                taskParts.setPallet_position_no(palletBasic.getPallet_position_id());
                                taskParts.setPallet_type_no(palletBasic.getPallet_type_id());
                                receiveTaskPartsService.save(taskParts);
                            }
                            palletPreAllocatePartRealtimesService.updateStatusAndRequestIdByTaskNoAndSortNo(task_no, sort_number, 2, uuid.get(), robotStation);
                            insertGotPositionNotReturnResult(task_no + "_" + sort_number, robotStation, casing_model, sort_number, task_no, partModel, mgmpPartInfo.getPallet(),"");
                        } else if (13 == stationByNo2.getSortingStrategy()) {
                            //③　否则如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，则从“同时抓取多次码放信息”获取“托盘信息”属性值为钢板工件的码放托盘信息；
                            palletInfoMap = ogmpPartInfo.getPallet();
                            List< Map<String, Object> > pallet = new ArrayList<>();
                            pallet.add(palletInfoMap);
                            palletInfos = pallet;
                            List<Object[]> partList = ogmpPartInfo.getPartList();
                            for (Object[] objects : partList) {
                                String superPartModel = StringUtils.getStringValue(objects[3]);//工件型号
                                int superSortNumber = StringUtils.getIntegerValue(objects[2]);//工件序号
                                String superTaskNo = StringUtils.getStringValue(objects[0]);//生产任务
                                String key = "iicpWeb:" + stationByNo2.getStationNo() + ":jointGrab:" + robotStation.getStationNo() + ":" + tasks.getTask_no() + ":" + sort_number;
                                insertGotPositionNotReturnResult(superTaskNo + "_" + superSortNumber, robotStation, casing_model, superSortNumber, superTaskNo, superPartModel, ogmpPartInfo.getPallet(),key);
                            }
                        } else {
                            palletInfoMap = getPalletPlace(id, innerTaskNo, null, thirdLayerStation, secondLayerStation.getStationNo(), innerCasingModel, innerSortNumber, uuid, graph_code_content, plain_code_content, stationByNoL3, request_log_id, keyFieldsMap);
                        }
                    }
                    if (12 != stationByNo2.getSortingStrategy() && 13!= stationByNo2.getSortingStrategy()) {
                        if (palletInfoMap != null) {
                            int isError = StringUtils.getIntegerValue(palletInfoMap.get("isError"));
                            if (isError == 1) {
                                return 3;
                            }
                            is_sort = palletInfoMap.get("is_sort") == null ? null : StringUtils.getIntegerValue(palletInfoMap.get("is_sort"));

                            Map<String, FindPalletPositionResultEnum> findResultMap = null;
                            PalletPostStackPart palletPostStackPart = palletInfoMap.get("palletPostStackPart") == null ? null : (PalletPostStackPart) palletInfoMap.get("palletPostStackPart");
                            if (null != palletPostStackPart) {
                                findResultMap = palletPostStackPart.getFindResultMap();
                                int equal3Num = 0;//工件尺寸大于托盘尺寸数量
                                int equal3WholeNum = 0;//端拾器与工件整体尺寸大于托盘尺寸数量

                                Iterator<Map.Entry<String, FindPalletPositionResultEnum>> iterator = findResultMap.entrySet().iterator();
                                while (iterator.hasNext()) {
                                    Map.Entry<String, FindPalletPositionResultEnum> entry = iterator.next();
                                    if (entry.getValue() == FindPalletPositionResultEnum.PART_SIZE_OVER_PALLET) {
                                        equal3Num++;
                                    }

                                    if (entry.getValue() == FindPalletPositionResultEnum.PART_SUCKER_SIZE_OVER_PALLET) {
                                        equal3WholeNum++;
                                    }

                                }
                                if (equal3Num + equal3WholeNum == findResultMap.size()) {
                                    is_sort = 2;
                                    is_all_part_size_over_pallet = true;
                                }
                            }
                            //判断是否找到可用位置
                            boolean flag = palletizerStrategySub.determineNoAvailablePallet(palletPostStackPart);
                            if (is_sort != null) {
                                if (is_sort == 0) {
                                    //跳过工件
                                } else if (is_sort == 2) {
                                    //大于当前尺寸
                                    //                        palletInfos.add("向视觉子系统发送【工件信息】工件、端拾器和安全距离的总尺寸大于托盘尺寸，不可放置");
                                    msg = "向视觉子系统发送【工件信息】工件、端拾器和安全距离的总尺寸大于全部可用托盘尺寸，不可放置";
                                    returnMap.put("response_result","3");
                                    returnMap.put("response_data",msg);
                                    log.error(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), keyFieldsMap));
                                }
                            }

                            String[] palletDetailStr = palletPositionService.getPalletDetail(null, stationNo, findResultMap);
                            keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);


                            int palletStatus = StringUtils.getIntegerValue(palletInfoMap.get("palletStatus"));
                            Object palletDetail = keyFieldsMap.get("PALLET_DETAIL");
                            keyFieldsMap.put("DETAIL", palletDetail);
                            if (2 == palletStatus) {
                                //    palletInfos.add("无可用托盘");
                                is_not_used_pallet = true;
                                if (!flag) {
                                    boolean is_pulling = StringUtils.getBooleanValue(palletInfoMap.get("is_pulling"));
                                    msg = "向视觉子系统发送【工件信息】无可用托盘。" + (is_pulling ? "等待拉走托盘" : "不拉走托盘");
                                }
                                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                                LinkedHashMap<String, Object> map = new LinkedHashMap<>(keyFieldsMap);
                                map.remove("MODULE");
                                map.remove("PALLET_NO");
                                map.remove("DETAIL");
                                map.remove("ACTION_VIEW_PALLET_PART");
                                map.remove("PALLET_PART");
                                returnMap.put("response_result","3");
                                returnMap.put("response_data",msg);
                                log.info(logService.formatMap(msg, logStationNo, requestDataStr+JSONObject.toJSONString(returnMap), map));
                                status = 2;

                                //如果所有托盘都是工件尺寸大于托盘尺寸并且工位配置无可用托盘不拉走托盘时是否跳过为是，那么发送returnPart文件
                                if (null != is_sort && (2 == is_sort || 0 == is_sort) && stationByNo2.getSkipPartWhenNoPallet() == 1) {

                                } else {
                                    if (secondLayerStation.getHasPallets()) {
                                        is_send_file = false;
                                        // return 2;
                                    }
                                }
                            } else if (1 == palletStatus) {
                                palletInfos = null;
                                if (secondLayerStation.getHasPallets()) {
                                    is_send_file = false;
                                    // return 2;
                                }
                            } else {
                                palletInfos.addAll((List<Map<String,Object>>) palletInfoMap.get("palletArray"));

                                StringBuilder stringBuilder = new StringBuilder();
                                StringBuilder stringBuilder1 = new StringBuilder();


                                List<Map<String, Object>> palletArray = (List<Map<String, Object>>) palletInfoMap.get("palletArray");
                                for (Map<String, Object> map : palletArray) {
                                    String pallet = StringUtils.getStringValue(map.get("pallet"));
                                    stringBuilder.append(pallet);
                                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet);
                                    if (null != palletBasic && StringUtils.isNotEmpty(palletBasic.getCcs_pallet_no()))
                                        stringBuilder1.append(palletBasic.getCcs_pallet_no());
                                }

                                // 判断是否调起“反馈工件开始分拣信号”。
                                // 如果上面“工位实体”中的“是否（自动）分拣工位”为“true”并且“是否带实物托盘的（自动）分拣工位”为“true”并且“是否寻找到可用位置”为“true”，
                                // 则创建线程异步调起“反馈工件开始分拣信号”接口，调用入参为：

                                if (thirdLayerStation.getIsSortingType() && thirdLayerStation.getHasRealPallets()) {
                                    Integer sort_number_new = sort_number;
                                    Integer finalInnerSortNumber = innerSortNumber;
                                    String finalInnerTaskNo = innerTaskNo;
                                    new Thread(() -> {
                                        sortingPartStartService.sortingPartStart(finalInnerTaskNo, innerCasingModel, sortStationNo, robotStationNo,
                                                StringUtils.getStringValue(finalInnerSortNumber), stringBuilder1.toString(), stringBuilder.toString());
                                    }).start();
                                }
                            }
                        }
                    }
                }
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】获取托盘区域信息结束", logStationNo, JSON.toJSONString(palletInfos, SerializerFeature.WriteMapNullValue), null));

                String palletPositionId = "";
                Integer partPositionNo = null;
                //监控中心日志----start
                if (palletInfos != null && !palletInfos.isEmpty() && status != 2) {
                    for (int i = 0; i < palletInfos.size(); i++) {
                        Map<String, Object> palletInfoJsonObject = palletInfos.get(i);
                        palletPositionId = StringUtils.getStringValue(palletInfoJsonObject.get("pallet"));
                        Double put_rotation_angle = StringUtils.getDoubleValue(palletInfoJsonObject.get("put_rotation_angle"));

                        if (suckerInfos != null && suckerInfos.size() > 0) {
                            suckerInfos.get(0).put("put_rotation_angle", put_rotation_angle);
                        }

                        String palletPostStackPartId = StringUtils.getStringValue(palletInfoJsonObject.get("palletPostStackPartId"));
                        PalletPosition palletPosition = palletPositionService.findByID(palletPositionId);
                        String palletPositionNoStr = palletPosition.getPallet_position_no() + ", " + palletPosition.getPallet_short_name();
                        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionId);
                        PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(palletPostStackPartId);
                        if (palletPostStackPart == null) {
                            palletPostStackPart = redisService.getPalletPostDataFromRedis(id);
                        }
                        //预码放高度[20]mm，预码放数量[2]个，已码放高度[10]mm，已码放数量[1]个

                        //[托盘编号],[工件位置号],[当前时间yyyy-MM-dd HH:mm:ss]
                        String nowStr = sdf.format(new Date());
                        String actionViewPalletPartStr = palletBasic.getPallet_no() + "," + palletPostStackPart.getPart_position_no() +
                                "," + nowStr;
                        keyFieldsMap.put("PALLET_POSITION_NO", palletPositionNoStr);
                        keyFieldsMap.put("PALLET_NO", palletBasic.getPallet_no());
                        partPositionNo = palletPostStackPart.getPart_position_no();
                        keyFieldsMap.put("ACTION_VIEW_CASING_PART", "");
                        keyFieldsMap.put("ACTION_VIEW_PALLET_PART", actionViewPalletPartStr);
                    }
                }
                //监控中心日志----end

                //是否分拣字段“is_sort”
                int isSort = 1;
                if (palletInfoMap != null) {
                    isSort = null == palletInfoMap.get("is_sort") ? isSort : StringUtils.getIntegerValue(palletInfoMap.get("is_sort"));
                }

                //TODO:获取打码信息
                List<LinkedHashMap> codeInfos = new ArrayList<LinkedHashMap>();
                try {
                    codeInfos = new ArrayList();
                    if (partInfoJsonObject == null || partInfoJsonObject.isEmpty()) {
                        codeInfos = null;
                    } else {
                        if (isVirtualSteel) {
                            codeInfos = getVirtualCodeInfo(task_no, casing_model, sort_number, originPosition,
                                    firstLayerStationType, steelLength, steelWidth, offsetX, 1, thirdLayerStation);
                        } else {
                            if (12 != stationByNo2.getSortingStrategy()) {
                                codeInfos = getCodeInfo(innerTaskNo, innerCasingModel, innerSortNumber, originPosition,
                                        firstLayerStationType, steelLength, steelWidth, offsetX, 0, thirdLayerStation);
                            }
                        }
                    }
                } catch (Exception e) {
                    String logMsg = "向视觉子系统发送【工件信息】组织打码信息处理异常";
                    keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",msg);
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));

                    throw e;
                }

                try {
                    //设置同步标志
                    int girder_sync_flag = 0;
                    if (partInfoJsonObject != null && !partInfoJsonObject.isEmpty()) {
                        girder_sync_flag = StringUtils.getIntegerValue(partInfoJsonObject.get("girder_sync_flag"));
                        partInfoJsonObject.remove("girder_sync_flag");
                    }
                    steelInfoJsonObject.put("girder_sync_flag", girder_sync_flag);

                    //生成JSON报文
                    String drawingPath = stationService.getParam("drawing_dir") + File.separator;
                    String bmp_path = StringUtils.getStringValue(partInfoJsonObject.get("image_path"));
                    String imagePath = drawingPath + bmp_path;
                    String sharePath = robotStation.getVisionShareFolder();

                    /**
                     * 如果三级工位的视觉共享路径是非空的优先使用三级工位，没有配置使用一级工位的共享路径
                     */
                    Station stationByNo = receiveTaskService.getStationByNo(logStationNo);
                    String shareFolder = stationByNo.getVisionShareFolder();
                    if (StringUtils.isEmpty(sharePath)) {
                        sharePath = shareFolder + File.separator +
                                robotStation.getStationShortName() + File.separator;
                    }
                    //替换{STATION_SHORT_NAME3}
                    sharePath = sharePath.replace("{STATION_SHORT_NAME3}", robotStation.getStationShortName());
                    if (!sharePath.endsWith("\\")) {
                        sharePath = sharePath + "\\";
                    }
                    String imageFileName = StringUtils.getStringValue(partInfoJsonObject.get("bmp_path"));

                    //                partInfoJsonObject.remove("image_path");

                    JSONObject returnPartJsonObject = new JSONObject();
                    //组织报文
                    String web_share_path = receiveTaskService.getParam("local_share_folder");
                    Map returnPartDataJsonObject = new LinkedHashMap();
                    returnPartDataJsonObject.put("is_sort", isSort);
                    if (12 == stationByNo2.getSortingStrategy()) {
                        returnPartDataJsonObject.put("wait_next", mgmpPartInfo.getWait_next());
                    }
                    returnPartDataJsonObject.put("debug_device_type", stationByNo.getDebugDeviceType());
                    returnPartDataJsonObject.put("steel", steelInfoJsonObject);
                    returnPartDataJsonObject.put("part_info", partInfoJsonObject);
                    returnPartDataJsonObject.put("suckers", suckerInfos);
                    returnPartDataJsonObject.put("feature_points", featurePointsInfos);
                    if (palletInfos == null || palletInfos.size() <= 0) {
                        returnPartDataJsonObject.put("pallet", palletInfos);
                    } else {
                        JSONObject palletJsonObject = new JSONObject();
                        if (is_not_used_pallet) {
                            returnPartDataJsonObject.put("pallet", "无可用托盘");
                        } else {
                            returnPartDataJsonObject.put("pallet", palletInfos.get(0));
                        }
                        String palletId = StringUtils.getStringValue(palletInfos.get(0).get("pallet_id"));
                         exceptionKey =  palletId;

                    }

                    returnPartDataJsonObject.put("code_info", codeInfos);
                    returnPartDataJsonObject.put("task_number", task_number);
                    returnPartJsonObject.put("id", uuid.get());
                    returnPartJsonObject.put("status", 0);
                    returnPartJsonObject.put("message", "OK");
                    returnPartJsonObject.put("data", returnPartDataJsonObject);
                    returnPartJsonObject.put("web_share_path", web_share_path);

                    Integer virtualPalletStopMode = stationByNoL3.getVirtualPalletStopMode();

                    //19)如果上面获取的“视觉坐标原点位置”与“工位坐标原点位置”不同，将组装好的报文中所有基于原点坐标都要转换成基于“视觉坐标原点位置”坐标。
                    int vision_origin_position = sortStation.getVisionOriginPosition();
                    if (vision_origin_position != originPosition) {
                        //由于是要转换角度上面的尺寸都是通过偏移量计算之后的所以这里需要把偏移量置为0
                        offsetX = 0;

                        Double rect_top_left_x_mm = StringUtils.getDoubleValue(partInfoJsonObject.get("rect_top_left_x_mm"));
                        Double rect_top_left_y_mm = StringUtils.getDoubleValue(partInfoJsonObject.get("rect_top_left_y_mm"));
                        double[] doubles = coordAnyPositionToAnyPosition(rect_top_left_x_mm, rect_top_left_y_mm, steelLength, steelWidth, originPosition, vision_origin_position, offsetX, virtualPalletStopMode);
                        partInfoJsonObject.put("rect_top_left_x_mm", doubles[0]);
                        partInfoJsonObject.put("rect_top_left_x_px", doubles[0]);
                        partInfoJsonObject.put("rect_top_left_y_px", doubles[1]);
                        partInfoJsonObject.put("rect_top_left_y_mm", doubles[1]);

                        Double core_steel_x_mm = StringUtils.getDoubleValue(partInfoJsonObject.get("core_steel_x_mm"));
                        Double core_steel_y_mm = StringUtils.getDoubleValue(partInfoJsonObject.get("core_steel_y_mm"));
                        doubles = coordAnyPositionToAnyPosition(core_steel_x_mm, core_steel_y_mm, steelLength, steelWidth, originPosition, vision_origin_position, offsetX, virtualPalletStopMode);
                        partInfoJsonObject.put("core_steel_x_mm", doubles[0]);
                        partInfoJsonObject.put("core_steel_x_px", doubles[0]);
                        partInfoJsonObject.put("core_steel_y_px", doubles[1]);
                        partInfoJsonObject.put("core_steel_y_mm", doubles[1]);

                        returnPartDataJsonObject.put("part_info", partInfoJsonObject);

                        if (suckerInfos != null && suckerInfos.size() > 0) {
                            for (int i = 0; i < suckerInfos.size(); i++) {
                                LinkedHashMap<String, Object> obj = suckerInfos.get(i);
                                Double grab_steel_x_mm = StringUtils.getDoubleValue(obj.get("grab_steel_x_mm"));
                                Double grab_steel_y_mm = StringUtils.getDoubleValue(obj.get("grab_steel_y_mm"));
                                doubles = coordAnyPositionToAnyPosition(grab_steel_x_mm, grab_steel_y_mm, steelLength, steelWidth, originPosition, vision_origin_position, offsetX, virtualPalletStopMode);
                                obj.put("grab_steel_x_px", doubles[0]);
                                obj.put("grab_steel_x_mm", doubles[0]);
                                obj.put("grab_steel_y_px", doubles[1]);
                                obj.put("grab_steel_y_mm", doubles[1]);
                            }
                            returnPartDataJsonObject.put("suckers", suckerInfos);
                        }

                        if (featurePointsInfos != null && featurePointsInfos.size() > 0) {
                            for (int i = 0; i < featurePointsInfos.size(); i++) {
                                LinkedHashMap<String, Object> obj = featurePointsInfos.get(i);
                                Double feature_steel_x_mm = StringUtils.getDoubleValue(obj.get("feature_steel_x_mm"));
                                Double feature_steel_y_mm = StringUtils.getDoubleValue(obj.get("feature_steel_y_mm"));
                                doubles = coordAnyPositionToAnyPosition(feature_steel_x_mm, feature_steel_y_mm, steelLength, steelWidth, originPosition, vision_origin_position, offsetX, virtualPalletStopMode);
                                obj.put("feature_steel_x_px", doubles[0]);
                                obj.put("feature_steel_x_mm", doubles[0]);
                                obj.put("feature_steel_y_px", doubles[1]);
                                obj.put("feature_steel_y_mm", doubles[1]);
                            }
                            returnPartDataJsonObject.put("feature_points", featurePointsInfos);
                        }

                        double virtualPalletLength = steelLength;
                        double virtualPalletWidth = steelWidth;
                        List<Map<String, Object>> pallets = stationPalletRelationService.findPalletByStation(robotStationNo);
                        if (!pallets.isEmpty()) {
                            Double length = StringUtils.getDoubleValue(pallets.get(0).get("length"));
                            Double width = StringUtils.getDoubleValue(pallets.get(0).get("width"));
                            virtualPalletLength = length;
                            virtualPalletWidth = width;
                        }

                        if (codeInfos != null && codeInfos.size() > 0) {
                            for (int i = 0; i < codeInfos.size(); i++) {
                                LinkedHashMap obj = codeInfos.get(i);
                                Double code_steel_x_mm = StringUtils.getDoubleValue(obj.get("code_steel_x_mm"));
                                Double code_steel_y_mm = StringUtils.getDoubleValue(obj.get("code_steel_y_mm"));
                                doubles = coordAnyPositionToAnyPosition(code_steel_x_mm, code_steel_y_mm, virtualPalletLength, virtualPalletWidth, originPosition, vision_origin_position, offsetX, virtualPalletStopMode);
                                obj.put("code_steel_x_px", doubles[0]);
                                obj.put("code_steel_x_mm", doubles[0]);
                                obj.put("code_steel_y_px", doubles[1]);
                                obj.put("code_steel_y_mm", doubles[1]);
                            }
                            returnPartDataJsonObject.put("code_info", codeInfos);
                        }
                    }

                    if (13 == stationByNo2.getSortingStrategy()) {
                        //如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，则给data属性中添加key为“is_last_part”、value为“同时抓取多次码放信息”的“是否最后未分拣工件”属性值。
                        returnPartDataJsonObject.put("is_last_part", ogmpPartInfo.getIsLastPart());
                        //如果“工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，则给data属性中添加key为“wait_next”、value为“同时抓取多次码放信息”的“是否等待抓取下一个工件”属性值。
                        returnPartDataJsonObject.put("wait_next", ogmpPartInfo.getWaitNext());
                    }
                    //34)将入参task_number加入到data属性中。其中“工件信息part_info”中“工件序号”替换为入参中的“工件序号”。
//                    returnPartDataJsonObject.put("task_number", taskNumber);
                    partInfoJsonObject.put("sort_no",  Integer.parseInt(requestSortNo));
                    //“如果“停靠位实体”的“分拣策略”为“12联抓多工件多次抓取多次码放”，则执行以下逻辑：
                    if (12 == stationByNo2.getSortingStrategy()) {
                        if (StringUtils.isNotEmpty(requestSortNo)) {
                            partInfoJsonObject.put("sort_no", Integer.parseInt(requestSortNo));
                        }
                    }

                    String responseDataStr = JSON.toJSONString(returnPartJsonObject, SerializerFeature.WriteMapNullValue);

                    //②从二级工位实体中获取出“视觉报文发送器bean名称”。
                    // 如果“视觉报文发送器bean名称”为空，
                    // 使用Bean名称为“TZRobotSortingVisionSenderService”的调用“太重机器人分拣returnPart视觉报工发送器实现类”，
                    // 否则执行第③步（原先旧逻辑）。
                    if (is_send_file) {
                        LinkedHashMap<String, Object> returnPartInfo =  new LinkedHashMap<String, Object>();
                        String visionSenderName = secondLayerStation.getReturnPartBeanName();
                        if (StringUtils.isNotEmpty(visionSenderName)) {
                            DefaultVisionSenderService visionSender = BeanUtil.getBeanByName(visionSenderName);
                            if (palletInfos == null || palletInfos.isEmpty()) {
                                keyFieldsMap.put("MODULE", "分拣码盘记录");
                            } else {
                                String[] strings = new String[2];
                                strings[0] = "分拣码盘记录";
                                strings[1] = "托盘记录";
                                keyFieldsMap.put("MODULE", strings);
                            }

                            String palletDetailStr = palletPositionService.getPalletDetail2(palletPositionId, keyFieldsMap, "");
                            keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);

                            keyFieldsMap.remove("DETAIL");

                            String palletPartStr = palletPositionService.getPalletPart(palletPositionId, partPositionNo + "", casing_model + "_" + sort_number, 0);
                            keyFieldsMap.put("PALLET_PART", palletPartStr);
                            if (StringUtils.isNotEmpty(palletDetailStr))
                                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                            keyFieldsMap.put("SPENT", (new Date().getTime() - (request_file_time == null ? date.getTime() : request_file_time)) + "ms");
                            if (12 == robotStation.getSortingStrategy()) {
                                keyFieldsMap.put("ACTION_VIEW_NAME", "查看端拾器");
                            }
                            String visionShareFolder = thirdLayerStation.getVisionShareFolder();
                            String sendPath = visionShareFolder + thirdLayerStation.getStationName();
                            DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdLayerStation.getReturnPartBeanName(), ReturnPartVisionSenderService.class)
                                    .send(thirdLayerStation, sendPath, fileName, returnPartJsonObject, task_no, keyFieldsMap);
                            if (!"1".equals(visionInterfaceType)){
                                String[] rootSplit = sendPath.split("\\\\");
                                String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                                DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                            }

                            returnPartInfo.put("visionShareFolder",sendPath);
                            returnPartInfo.put("fileName",fileName);
                            returnPartInfo.put("returnPartJsonObject",returnPartJsonObject);
                            returnPartInfo.put("imagePath","");
                            returnPartInfo.put("keyFieldsMap",keyFieldsMap);

                        } else {
                            keyFieldsMap.put("MODULE", "托盘记录");
                            String palletDetailStr = palletPositionService.getPalletDetail2(palletPositionId, keyFieldsMap, "");
                            keyFieldsMap.put("PALLET_DETAIL", palletDetailStr);

                            keyFieldsMap.remove("DETAIL");

                            String palletPartStr = palletPositionService.getPalletPart(palletPositionId, partPositionNo + "", casing_model + "_" + sort_number, 0);
                            String suckerImage = "";
                            //联抓多工件多次抓取多次码放
                            if (12 == robotStation.getSortingStrategy()) {
                                //获取“多工件抓取日志信息”。从redis中获取key为“iicpWeb:{二级工位编号}:jointGrab:{入参三级工位编号}:{联抓编号变量}”的日志记录信息。
                                //                            String key = "iicpWeb:" + stationByNo2.getStationNo() + ":jointGrab:" + robotStation.getStationNo() + ":" + joint_grab_no;
                                String grabPutTypes = stationByNo2.getGrabPutTypes();
                                if (grabPutTypes.contains(","))
                                    grabPutTypes = grabPutTypes.substring(1, grabPutTypes.length() - 1);
                                String key = "iicpWeb:" + stationByNo2.getStationNo() + ":jointGrab:" + grabPutTypes + ":" + robotStation.getStationNo() + ":" + joint_grab_no;
                                String value = (String) redisService.get(key);
                                if (!"".equals(value)) {
                                    String str[] = value.split(";");
                                    String sortNumberArr[] = str[0].split(",");
                                    int index = StringUtils.findIndex(sortNumberArr, sort_number + "");
                                    if (index != -1) {
                                        String area = str[2].split(",")[index];
                                        suckerImage = standardPartCodingsService.getParam("monitor_center_url") + "/iicp/cloud/image/51/" + partModel + "/" + stationByNo2.getParentId() + "/suckerArea" + area;
//                                        keyFieldsMap.put("ACTION_VIEW_IMAGE",standardPartCodingsService.getParam("monitor_center_url")+"/iicp/cloud/image/51/"+partModel+"/"+stationByNo2.getParentId()+"/suckerArea"+area);
//                                        keyFieldsMap.put("ACTION_VIEW_NAME","查看端拾器");
                                    }
                                }
                                keyFieldsMap.put("SORT_NUMBER", sort_number);
                                keyFieldsMap.put("PART_MODEL", partModel);
                                keyFieldsMap.put("PALLET_POSITION_NO", mgmpPartInfo.getPallet().get("pallet"));
                                keyFieldsMap.put("PALLET_NO", mgmpPartInfo.getPallet().get("pallet_id"));
                                String kvalue = "工件放置点1坐标[" + mgmpPartInfo.getPallet().get("put_x_mm") + "," + mgmpPartInfo.getPallet().get("put_y_mm") + "]";
                                String oldStr = palletPartStr;
                                palletPartStr = StringUtils.replaceBetween(oldStr, oldStr.indexOf("工件放置点1坐标["), oldStr.indexOf(", 工件放置点2坐标["), kvalue);
                            }


                            //联抓多工件同时抓取多次码放
                            if (13 == robotStation.getSortingStrategy()) {
                                String key = "iicpWeb:" + stationByNo2.getStationNo() + ":" + robotStation.getStationNo() + ":jointGrab:2:suckerImage";
                                String value = (String) redisService.get(key);
                                if (StringUtils.isNotEmpty(value))
                                    suckerImage = standardPartCodingsService.getParam("monitor_center_url") + "/iicp/cloud/image/54/" + value;
                            }
                            keyFieldsMap.put("ACTION_VIEW_IMAGE", suckerImage);
                            keyFieldsMap.put("ACTION_VIEW_NAME", "查看端拾器");

                            keyFieldsMap.put("PALLET_PART", palletPartStr);
                            if (StringUtils.isNotEmpty(palletDetailStr))
                                keyFieldsMap.put("ACTION_VIEW_PALLET_PART", 1);
                            if (isVirtualSteelForKeyMap) {
                                keyFieldsMap.put("ACTION_VIEW_STD_PART", partModel);
                            } else {
                                keyFieldsMap.put("ACTION_VIEW_CASING_PART", actionViewCasingPartStr);
                            }
                            keyFieldsMap.put("SPENT", (new Date().getTime() - reciveDate.getTime()) + "ms");
                            String visionShareFolder = thirdLayerStation.getVisionShareFolder();
                            DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdLayerStation.getReturnPartBeanName(), ReturnPartVisionSenderService.class)
                                    .send(thirdLayerStation, visionShareFolder, fileName, returnPartJsonObject, imagePath, task_no, keyFieldsMap);

                            if (!"1".equals(visionInterfaceType)){
                                String[] rootSplit = visionShareFolder.split("\\\\");
                                String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                                DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                            }

                            returnPartInfo.put("visionShareFolder",visionShareFolder);
                            returnPartInfo.put("fileName",fileName);
                            returnPartInfo.put("returnPartJsonObject",returnPartJsonObject);
                            returnPartInfo.put("imagePath",imagePath);
                            returnPartInfo.put("keyFieldsMap",keyFieldsMap);

                        }
                        //redis的key为“iicpWeb:{入参的“二级工位编号”}:returnPartInfo:{入参的“三级工位编号”}:{入参“钢板编号”}:{入参“工件序号”}”，值为“返回工件信息Map”
                        String key = "iicpWeb:"+stationByNo2.getStationNo()+":returnPartInfo:"+thirdLayerStation.getStationNo()+":"+task_no+":"+sort_number;
                        redisService.hmset(key,returnPartInfo);
                    }

                    //21)如果上面获取的是否分拣字段“is_sort”为2（工件尺寸超出托盘，无法分拣）且当前工位一级工位类型为1102（机器人分拣到托盘）或1203（桁架分拣到托盘）时，
                    // 根据任务编号和二级工位编号从“托盘预分配工件实时表”中获取分拣状态为0（未分拣）的数据，如果不存在，表示当前工位所有工件全部分拣完成，调用“结束分拣处理公共方法”。
                    if (is_all_part_size_over_pallet && (Global.stationType_1102 == sortStationType || Global.stationType_1203 == sortStationType)) {
                        List<Map<String, Object>> byTaskNoAndStationNo2 = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo2(task_no, sortStationNo);
                        if (byTaskNoAndStationNo2.isEmpty()) {
                            startSortTaskService.endSortingDispose(task_no, sortStationNo, sortStationType, 1, id, null, null);
                        }
                    }
                    //2)获取缓存参数“无可用托盘是否跳过工件”。
                    // String notPalletIsSort = stationService.getParam("not_pallet_is_sort");
                    int skipPartWhenNoPallet = sortStation.getSkipPartWhenNoPallet();
                    //如果当前工件是跳过或工件大于托盘尺寸并且是桁架分拣工位且无可用托盘时跳过工件执行以下逻辑
                    // if (((isSort == 0 && notPalletIsSort.equals("1")) || isSort == 2) && Global.stationType_1201 == sortStationType) {
                    if (((isSort == 0 && skipPartWhenNoPallet == 1) || is_all_part_size_over_pallet) && sortStation.getHasPallets()) {
                        //②获取任务编号。根据入参三级工位实体中的二级工位编号从“生产任务表”中获取执行中的任务编号。
                        // Tasks task = receiveTaskService.findByStationNoAndStatus(sortStationNo, 1);

                        if (is_all_part_size_over_pallet) {
                            if (sortStation.getIsSortingType()) {
                                //③更新“托盘预分配工件实时表”中当前任务编号，当前入参钢板工件实体中工件序号的，将分拣状态改为5（托盘无法放置该工件）。
                                if (sortStation.getHasVirtualPallets()) {
                                    palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndSortNo(task_no, casingPart.getSort_number(), 3, 2);
                                    //更新“分拣/码盘结果工件记录表”。根据任务编号和工件序号更新“分拣/码盘结果工件记录表”中分拣状态为6（托盘无法放置该工件）。
                                    sortingResultPartsService.updateStatusByTaskNoAndSortNo(task_no, casingPart.getSort_number(), 4, stationByNo2.getStationNo());
                                }
                            } else {
                                //③更新“托盘预分配工件实时表”中当前任务编号，当前入参钢板工件实体中工件序号的，将分拣状态改为5（托盘无法放置该工件）。
                                palletPreAllocatePartRealtimesService.updateStackstatusByTaskNoAndSortNo(virtualPallets.getTask_no(), virtualPalletParts.getSort_number(), 3, 2);
                                //更新“分拣/码盘结果工件记录表”。根据任务编号和工件序号更新“分拣/码盘结果工件记录表”中分拣状态为6（托盘无法放置该工件）。
                                sortingResultPartsService.updateStatusByTaskNoAndSortNo(task_no, sort_number, 4, stationByNo2.getStationNo());
                                //修改虚拟托盘工件表状态码盘工位码盘状态为3无法码盘
                                boolean isRun2 = redisService.hasKey(task_no + "&&&&&&" + virtualPalletParts.getSort_number());
                                if (!isRun2) {
                                    log.debug(logService.formatMap("向视觉子系统发送【工件信息】3秒内第一次请求", logStationNo, "", keyFieldsMap));
                                    isRun2 = redisService.set(task_no + "&&&&&&" + virtualPalletParts.getSort_number(), "", 3);
                                    virtualPalletParts.setStack_status(3);
                                    virtualPalletPartsService.save(virtualPalletParts);
                                } else {
                                    log.debug(logService.formatMap("向视觉子系统发送【工件信息】3秒内再次请求", logStationNo, "", keyFieldsMap));
                                }


                                List<VirtualPalletParts> newVirtualPalletParts = virtualPalletPartsService.findByIdAndStatus(task_no, 0);
                                if (newVirtualPalletParts.isEmpty() || newVirtualPalletParts.size() == 1) {
                                    startSortTaskService.endSortingDispose(task_no, sortStationNo, sortStationType, 1, id, null, null);
                                }
                            }
                        }

                        //TODO:由于这里之前只有桁架分拣到静止链板线的时候才有跳过功能，现在其他工位也有跳过工件功能，那么这里需要加上条件判断是不是桁架分拣到静止链板线工位
                        if (isSort == 0 && Global.stationType_1201 == sortStationType) {
                            //③更新“托盘预分配工件实时表”中当前任务编号，当前入参钢板工件实体中工件序号的，将分拣状态改为5（托盘无法放置该工件）。
                            palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndSortNo(task_no, casingPart.getSort_number(), 5, null);
                            sortingResultPartsService.updateStatusByTaskNoAndSortNo(task_no, casingPart.getSort_number(), 6, stationByNo2.getStationNo());
                        }

                        //④获取未分拣工件。查询“托盘预分配工件实时表”中当前入参三级工位实体中二级工位编号的，当前任务编号的，分拣状态为未分拣的数据。
                        // 如果数据为空，调用“插入托盘待更换表的公共方法”，初始化入参托盘。
                        List<PalletPreAllocatePartRealtimes> noSortingList = palletPreAllocatePartRealtimesService.findNoSortingPart(task_no, stationByNo.getParentId(), 0);
                        if (noSortingList.isEmpty()) {
                            //                        changePalletService.changePallet(palletBasic.getPallet_position_id(), "");
                            startSortTaskService.endSortingDispose(task_no, sortStationNo, sortStationType, 1, id, null, null);
                        }
                    }
                    if (!is_send_file) {
                        log.debug(logService.formatMap("向视觉子系统发送【接收视觉系统请求工件信息的数据】完成处理", logStationNo, null, keyFieldsMap));
                        return 2;
                    }

                } catch (Exception e) {
                    String logMsg = "向视觉子系统发送【工件信息】组织报文向视觉写入信息处理异常";
                    String exceptionInfo = StringUtils.getExceptionInfo(e);
                    keyFieldsMap.put("ERROR", exceptionInfo);
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));

                    throw e;
                }

            } catch (Exception e) {
                e.printStackTrace();
                String logMsg = "向视觉子系统发送【工件信息】处理异常";
                keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, JSON.toJSONString(keyFieldsMap, SerializerFeature.WriteMapNullValue)+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return 3;
            } finally {
                if (2 == grabType) {
                    redisService.del(redisKey);
                }
            }
            log.debug(logService.formatMap("向视觉子系统发送【接收视觉系统请求工件信息的数据】完成处理", logStationNo, null, keyFieldsMap));
            return status;
        } finally {
            redisService.del(lockKey);
            if(!StringUtils.isEmpty(exceptionKey)){
                String redisLocksPalletGetSingleDataPre = Global.redis_locks_palletGetSingleData_pre+exceptionKey;
                iicpLock.unPalletLock(redisLocksPalletGetSingleDataPre);
            }
        }
    }

    /**
     * 钢板信息steel_info属性
     *
     * @param station_no   工位编号（二级工位）
     * @param station_sn   顺序号
     * @param model        套料图型号
     * @param steel_lenght 钢板长度
     * @param steel_width  钢板宽度
     * @param offsetX      X偏移量
     * @return JSONObject
     */
    public Map getSteelInfo(String station_no, int station_sn, String model,
                            double steel_lenght, double steel_width, String task_no_old, double offsetX) {
        Map steelInfo = new LinkedHashMap();
        steelInfo.put("station", station_no);
        steelInfo.put("station_sn", station_sn);
        steelInfo.put("steel_no", task_no_old);
        Station stationByNo = stationService.getStationByNo(station_no);
        boolean isCodingType = stationByNo.getIsCodingType();//是否打码工位
        boolean isStackType = stationByNo.getIsStackType();//是否（自动）码盘工位
        if (isCodingType && isStackType) {
            steelInfo.put("model", task_no_old);
        } else {
            steelInfo.put("model", model);
        }

        steelInfo.put("steel_width_px", steel_lenght);
        steelInfo.put("steel_width_mm", steel_lenght);
        steelInfo.put("steel_height_px", steel_width);
        steelInfo.put("steel_height_mm", steel_width);
        steelInfo.put("offsetX", offsetX);
        return steelInfo;
    }

    /**
     * 工件信息part_info属性--实际钢板
     *
     * @param casing_model     套料图型号（批次号）
     * @param sort_number      工件序号
     * @param robot_station    工位编号（三级工位）
     * @param station_type     工位类型 (一级工位类型)
     * @param robot_station_sn 工位顺序号（三级工位）
     * @param origin_position  工位坐标原点位置
     * @param steel_length     钢板长度
     * @param steel_width      钢板宽度
     * @param x_offset         X偏移量
     * @param fileName         文件名
     * @param is_virtual_steel 是否虚拟钢板(1是，0否)
     * @return JSONObject
     */
    public Map getPartInfo(String casing_model, String task_no, Integer sort_number, String robot_station, Integer station_type,
                           int robot_station_sn, Integer origin_position, double steel_length, double steel_width,
                           double x_offset, String fileName, Integer is_virtual_steel) {
        Station stationByNo = casingPartService.getStationByNo(robot_station);
        Integer virtualPalletStopMode = stationByNo.getVirtualPalletStopMode();
        //如果入参中是否虚拟钢板为0否,为实际钢板分拣
        if (is_virtual_steel == 0) {
            //获取工件信息
            List<Map<String, Object>> partInfoMapList = casingPartService.getByCasintModelAndSortNumber(casing_model,
                    sort_number);
            if (partInfoMapList == null || partInfoMapList.size() == 0) {
                //如果没有获取到钢板工件，记录错误日志直接退出
                return null;
            }
            Map<String, Object> partInfoMap = partInfoMapList.get(0);
            String part_model = StringUtils.getStringValue(partInfoMap.get("part_model"));
            //根据标准工件ID从“标准工件表”中获取工件数据
            StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
            if (standardParts == null) {
                //如果没有获取到标准工件，记录错误日志直接退出
                return null;
            }

            //组织报文并返回报文对象
            //获取同步标志。如果上一步获取的“抓取工件类型”为2桁架双抓，那么同步标志为1同步，否则为0 不同步。将同步标志组装到报文中。
            //判断是否 左右 左中 右中双抓， 左右，左中同步标致1，右中同步标致2
            //根据工件序号和任务编号从预分配工位实时表查询工位，如果工位是右中返回2，如果是左中和左右都为1，其他都为0
            int girder_sync_flag = 0;
            int grapType = StringUtils.getIntegerValue(partInfoMap.get("grab_type"));
            PalletPreAllocatePartRealtimes partRealtimesServiceByParams = palletPreAllocatePartRealtimesService.findByParams(task_no, String.valueOf(sort_number), part_model);
            if (partRealtimesServiceByParams != null) {
                String sortStation = partRealtimesServiceByParams.getSort_station();
                Station stationByNo1 = stationService.getStationByNo(sortStation);
                boolean isRMDoubleTruss = stationByNo1.getIsRMDoubleTruss();
                if (grapType == 2) {
                    if (isRMDoubleTruss) {
                        girder_sync_flag = 2;
                    } else {
                        girder_sync_flag = 1;
                    }
                }
            }

            //如果钢板工件状态或标准工件状态不为解析成功，则返回工件解析不成功的报文对象
            int standard_parts_status = StringUtils.getIntegerValue(partInfoMap.get("standard_parts_status"));
            int status = StringUtils.getIntegerValue(partInfoMap.get("status"));
            int coding_status = StringUtils.getIntegerValue(partInfoMap.get("coding_status"));
            if (stationByNo.getIsCodingType()) {
                if (coding_status != 2)
                    return null;
            } else {
                if (status != 2 || standard_parts_status != 2) {
                    return null;
                }
            }

            //根据第（1）步获取工件图路径，获取工件图路径扩展名
            String imagePath = StringUtils.getStringValue(partInfoMap.get("image_path"));
            String imageFileName = imagePath.substring(imagePath.lastIndexOf("\\") + 1);
            String imageExtName = imageFileName.substring(imageFileName.lastIndexOf(".") + 1);
            String fileNameNoExt = fileName.substring(0, fileName.lastIndexOf("."));
            //其中bmp_path字段为入参文件名+第3）步获取的扩展名。
            String bmp_path = fileNameNoExt + "." + imageExtName;

            //位置标记为入参中的工位顺序号
            int part_position = robot_station_sn;
            //工件唯一id为UUID随机生成
            String part_id = UUIDGenerator.getUUID();

            double scaling_factor = 1;//TODO 数据库中没有

            int sort_no = sort_number;
            double part_weight = standardParts.getPart_weight();
            double part_thickness = standardParts.getPart_thickness();

            int size_type = standardParts.getSize_type_no();
//            PartSizeType partSizeType = partSizeTypeService.findByField("size_type_no",sizeTypeNo);
//            int size_type = partSizeType.getSizeTypeNo();
            //20240218 标准工件表去除工艺路线字段修改
            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);
            String craft_routing = "";
            if (taskParts != null) {
                craft_routing = taskParts.getProcess_route();
            }
            double left_top_x = StringUtils.getDoubleValue(partInfoMap.get("left_top_x"));
            double left_top_y = StringUtils.getDoubleValue(partInfoMap.get("left_top_y"));
            double[] rect_top = coordConvert(left_top_x, left_top_y, steel_length, steel_width, origin_position, x_offset, virtualPalletStopMode);
            double rect_top_left_x = rect_top[0];
            double rect_top_left_y = rect_top[1];

            double rect_width = StringUtils.getDoubleValue(partInfoMap.get("part_length"));
            double rect_height = StringUtils.getDoubleValue(partInfoMap.get("part_width"));

            double core_x = standardParts.getCore_x_base_part();
            double core_y = standardParts.getCore_y_base_part();

            double core_steel_x = StringUtils.getDoubleValue(partInfoMap.get("core_x"));
            double core_steel_y = StringUtils.getDoubleValue(partInfoMap.get("core_y"));
            double[] core = coordConvert(core_steel_x, core_steel_y, steel_length, steel_width, origin_position, x_offset, virtualPalletStopMode);
            double return_core_steel_x = core[0];
            double return_core_steel_y = core[1];

            double rotation_angle = StringUtils.getDoubleValue(partInfoMap.get("rotation_angle"));

            double standard_rect_width = standardParts.getPart_length();
            double standard_rect_height = standardParts.getPart_width();

            double standard_core_x = standardParts.getCore_x_base_part();
            double standard_core_y = standardParts.getCore_y_base_part();

            Map partInfoJsonObject = new LinkedHashMap<>();
            partInfoJsonObject.put("girder_sync_flag", girder_sync_flag);
            partInfoJsonObject.put("sort_no", sort_no);
            partInfoJsonObject.put("part_model", part_model);
            partInfoJsonObject.put("part_weight", Math.round(part_weight * 10));
            partInfoJsonObject.put("part_thickness", part_thickness);
            partInfoJsonObject.put("size_type", size_type);
            partInfoJsonObject.put("craft_routing", craft_routing);
            partInfoJsonObject.put("bmp_path", bmp_path);
            partInfoJsonObject.put("image_path", imagePath);
            partInfoJsonObject.put("scaling_factor", scaling_factor);
            partInfoJsonObject.put("part_position", part_position);
            partInfoJsonObject.put("robot_station", robot_station);
            partInfoJsonObject.put("robot_station_sn", robot_station_sn);
            partInfoJsonObject.put("rect_top_left_x_px", rect_top_left_x);
            partInfoJsonObject.put("rect_top_left_x_mm", rect_top_left_x);
            partInfoJsonObject.put("rect_top_left_y_px", rect_top_left_y);
            partInfoJsonObject.put("rect_top_left_y_mm", rect_top_left_y);
            partInfoJsonObject.put("rect_width_px", Math.round(rect_width));
            partInfoJsonObject.put("rect_width_mm", rect_width);
            partInfoJsonObject.put("rect_height_px", Math.round(rect_height));
            partInfoJsonObject.put("rect_height_mm", rect_height);
            partInfoJsonObject.put("core_steel_x_px", 0);
            partInfoJsonObject.put("core_steel_x_mm", return_core_steel_x);
            partInfoJsonObject.put("core_steel_y_px", 0);
            partInfoJsonObject.put("core_steel_y_mm", return_core_steel_y);
            partInfoJsonObject.put("core_x_px", Math.round(core_x) + 10);
            partInfoJsonObject.put("core_x_mm", core_x);
            partInfoJsonObject.put("core_y_px", Math.round(core_y) + 10);
            partInfoJsonObject.put("core_y_mm", core_y);
            partInfoJsonObject.put("rotation_angle", rotation_angle);
            partInfoJsonObject.put("standard_rect_width_px", Math.round(standard_rect_width));
            partInfoJsonObject.put("standard_rect_width_mm", standard_rect_width);
            partInfoJsonObject.put("standard_rect_height_px", Math.round(standard_rect_height));
            partInfoJsonObject.put("standard_rect_height_mm", standard_rect_height);
            partInfoJsonObject.put("standard_core_x_px", Math.round(standard_core_x) + 10);
            partInfoJsonObject.put("standard_core_x_mm", standard_core_x);
            partInfoJsonObject.put("standard_core_y_px", Math.round(standard_core_y) + 10);
            partInfoJsonObject.put("standard_core_y_mm", standard_core_y);
            return partInfoJsonObject;
        }
        return null;
    }

    /**
     * 工件信息part_info属性--虚拟钢板
     *
     * @param virtualPalletNo  虚拟托盘编号
     * @param casing_model     套料图型号（虚拟托盘编号）
     * @param sort_number      工件序号
     * @param robot_station    工位编号（三级工位）
     * @param station_type     工位类型（一级工位）
     * @param robot_station_sn 工位顺序号（三级工位）
     * @param origin_position  工位坐标原点位置
     * @param steel_length     钢板长度
     * @param steel_width      钢板宽度
     * @param x_offset         X偏移量
     * @param fileName         文件名
     * @param is_virtual_steel 是否虚拟钢板(1是，0否)
     * @return JSONObject
     */
    public Map getVirtualSteelPlatePartInfo(String virtualPalletNo, String casing_model, Integer sort_number,
                                            String robot_station, Integer station_type, int robot_station_sn,
                                            Integer origin_position, double steel_length, double steel_width,
                                            double x_offset, String fileName, Integer is_virtual_steel) {
        Station stationByNo = virtualPalletPartsService.getStationByNo(robot_station);
        Integer virtualPalletStopMode = stationByNo.getVirtualPalletStopMode();
        //如果入参中是否虚拟钢板为1是，为虚拟钢板分拣
        if (is_virtual_steel == 1) {
            //获取工件信息数据
            VirtualPalletParts virtualPalletParts =
                    virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(virtualPalletNo, sort_number);
            if (virtualPalletParts == null) {
                //TODO 如果没有获取到，记录错误日志直接退出
                return null;
            }
            //根据标准工件ID从“标准工件表”中获取工件数据
            StandardParts standardParts = standardPartsService.findByField("part_model",
                    virtualPalletParts.getPart_model());
            if (standardParts == null) {
                //TODO 如果没有获取到，记录错误日志直接退出
                return null;
            }
            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casing_model, sort_number);
            //组织报文并返回报文对象
            //获取同步标志。如果上一步获取的“抓取工件类型”为2桁架双抓，那么同步标志为1同步，否则为0 不同步。将同步标志组装到报文中。
            int girder_sync_flag = 0;
            int grapType = standardParts.getGrab_type();

            if (stationByNo.getIsStackType()) {
                grapType = standardParts.getGrab_type();//抓取工件类型
            } else {
                if (casingPart != null) {
                    grapType = casingPart.getGrab_type();
                }
            }
            if (grapType == 2) {
                girder_sync_flag = 1;
            }

            //如果钢板工件状态或标准工件状态不为解析成功，则返回工件解析不成功的报文对象
            int standard_parts_status = standardParts.getStatus();
            if (standard_parts_status != 2) {
                return null;
            }

            //根据第（1）步获取工件图路径，获取工件图路径扩展名
            String imagePath = standardParts.getImage_path();
            String imageFileName = imagePath.substring(imagePath.lastIndexOf("\\") + 1);
            String imageExtName = imageFileName.substring(imageFileName.lastIndexOf(".") + 1);
            String fileNameNoExt = fileName.substring(0, fileName.lastIndexOf("."));
            //其中bmp_path字段为入参文件名+第3）步获取的扩展名。
            String bmp_path = fileNameNoExt + "." + imageExtName;

            //位置标记为入参中的工位顺序号
            int part_position = robot_station_sn;
            //工件唯一id为UUID随机生成
            String part_id = UUIDGenerator.getUUID();

            double scaling_factor = 1;//TODO 数据库中没有

            int sort_no = sort_number;
            String part_model = virtualPalletParts.getPart_model();
            double part_weight = standardParts.getPart_weight();
            double part_thickness = standardParts.getPart_thickness();

            String sizeTypeId = standardParts.getSize_type_id();
            PartSizeType partSizeType = partSizeTypeService.findByID(sizeTypeId);
            int size_type = partSizeType.getSizeTypeNo();
            //20240218 标准工件表去除工艺路线字段修改
            String craft_routing = "";
            if (casingPart != null) {
                craft_routing = casingPart.getProcess_route();
            }
            double left_top_x = virtualPalletParts.getLeft_top_x();
            double left_top_y = virtualPalletParts.getLeft_top_y();
            double[] rect_top = coordConvert(left_top_x, left_top_y, steel_length, steel_width, origin_position, x_offset, virtualPalletStopMode);
            double rect_top_left_x = rect_top[0];
            double rect_top_left_y = rect_top[1];

            double rect_width = standardParts.getPart_length();
            double rect_height = standardParts.getPart_width();

            double core_x = standardParts.getCore_x_base_part();
            double core_y = standardParts.getCore_y_base_part();

            double core_steel_x = left_top_x + core_x;
            double core_steel_y = left_top_y + core_y;
            double[] core = coordConvert(core_steel_x, core_steel_y, steel_length, steel_width, origin_position, x_offset, virtualPalletStopMode);
            double return_core_steel_x = core[0];
            double return_core_steel_y = core[1];

            double rotation_angle = 0;

            double standard_rect_width = standardParts.getPart_length();
            double standard_rect_height = standardParts.getPart_width();

            double standard_core_x = standardParts.getCore_x_base_part();
            double standard_core_y = standardParts.getCore_y_base_part();

            Map partInfoJsonObject = new LinkedHashMap<>();
            partInfoJsonObject.put("girder_sync_flag", girder_sync_flag);
            partInfoJsonObject.put("sort_no", sort_no);
            partInfoJsonObject.put("part_model", part_model);
            partInfoJsonObject.put("part_weight", Math.round(part_weight * 10));
            partInfoJsonObject.put("part_thickness", part_thickness);
            partInfoJsonObject.put("size_type", size_type);
            partInfoJsonObject.put("craft_routing", craft_routing);
            partInfoJsonObject.put("bmp_path", bmp_path);
            partInfoJsonObject.put("image_path", imagePath);
            partInfoJsonObject.put("scaling_factor", scaling_factor);
            partInfoJsonObject.put("part_position", part_position);
            partInfoJsonObject.put("robot_station", robot_station);
            partInfoJsonObject.put("robot_station_sn", robot_station_sn);
            partInfoJsonObject.put("rect_top_left_x_px", 0);
            partInfoJsonObject.put("rect_top_left_x_mm", rect_top_left_x);
            partInfoJsonObject.put("rect_top_left_y_px", 0);
            partInfoJsonObject.put("rect_top_left_y_mm", rect_top_left_y);
            partInfoJsonObject.put("rect_width_px", Math.round(rect_width));
            partInfoJsonObject.put("rect_width_mm", rect_width);
            partInfoJsonObject.put("rect_height_px", Math.round(rect_height));
            partInfoJsonObject.put("rect_height_mm", rect_height);
            partInfoJsonObject.put("core_steel_x_px", 0);
            partInfoJsonObject.put("core_steel_x_mm", return_core_steel_x);
            partInfoJsonObject.put("core_steel_y_px", 0);
            partInfoJsonObject.put("core_steel_y_mm", return_core_steel_y);
            partInfoJsonObject.put("core_x_px", Math.round(core_x) + 10);
            partInfoJsonObject.put("core_x_mm", core_x);
            partInfoJsonObject.put("core_y_px", Math.round(core_y) + 10);
            partInfoJsonObject.put("core_y_mm", core_y);
            partInfoJsonObject.put("rotation_angle", rotation_angle);
            partInfoJsonObject.put("standard_rect_width_px", Math.round(standard_rect_width));
            partInfoJsonObject.put("standard_rect_width_mm", standard_rect_width);
            partInfoJsonObject.put("standard_rect_height_px", Math.round(standard_rect_height));
            partInfoJsonObject.put("standard_rect_height_mm", standard_rect_height);
            partInfoJsonObject.put("standard_core_x_px", Math.round(standard_core_x) + 10);
            partInfoJsonObject.put("standard_core_x_mm", standard_core_x);
            partInfoJsonObject.put("standard_core_y_px", Math.round(standard_core_y) + 10);
            partInfoJsonObject.put("standard_core_y_mm", standard_core_y);
            return partInfoJsonObject;
        }
        return null;
    }

    /**
     * 端拾器配置信息suckers属性--实际钢板
     *
     * @param casing_model       套料图型号
     * @param sort_number        工件序号
     * @param station_short_name 工位简称
     * @param station_type       工位类型
     * @param origin_position    工位坐标原点位置
     * @param steel_length       钢板长度
     * @param steel_width        钢板宽度
     * @param x_offset           X偏移量
     * @param is_virtual_steel   是否虚拟钢板(1是，0否)
     * @return JSONArray
     */
    public List<LinkedHashMap<String, Object>> getSuckers(Station robotStation, Station distribution_station3, String casing_model, Integer sort_number, String station_short_name,
                                                          Integer station_type, Integer origin_position, double steel_length, double steel_width,
                                                          double x_offset, Integer is_virtual_steel) {
        List<LinkedHashMap<String, Object>> returnSuckerInfoJsonArray = new ArrayList<LinkedHashMap<String, Object>>();
//        Station robotStation = casingService.getStationByNo(station_no);
        Integer virtualPalletStopMode = robotStation.getVirtualPalletStopMode();
//        boolean isRightTruss = robotStation.getIsRightTruss();
        //如果入参中是否虚拟钢板为0否，为实际钢板分拣，执行以下逻辑：
        if (is_virtual_steel == 0) {
            //根据套料图型号和工件序号关联查询
            // “套料图表”、“套料图工件表”、“套料图工件配置端拾器表”、“套料图工件配置端拾器子表”、“端拾器表”
            // 以子端拾器序号升序查询工件磁吸数据。
            // 根据套料图工件ID、工位编号获取“套料图工件配置端拾器表”数据。
            List<Map<String, Object>> suckerInfoMapList =
                    casingPartSuckerService.getByCasingModelAndSortNumber(casing_model, sort_number, robotStation.getStationNoL1());
            if (suckerInfoMapList == null || suckerInfoMapList.size() == 0) {
                return null;
            }
            //根据工件型号从“标准工件表”和“标准工件配置端拾器表”联表查询，获取“grab_x”和“grab_y”字段。
            String part_model = StringUtils.getStringValue(suckerInfoMapList.get(0).get("part_model"));
            String sucker_id = StringUtils.getStringValue(suckerInfoMapList.get(0).get("sucker_id"));
            Integer size_type_no = null;
            List<PartSizeSucker> partSizeSuckers = partSizeSuckerService.findListByField("sucker_id", sucker_id);
            if (!partSizeSuckers.isEmpty()) {
                size_type_no = partSizeSuckers.get(0).getSize_type_no();
            }

//            StandardPartSucker standardPartSucker = standardPartSuckerService.findByField("standard_part_id", part_model);
//            double grabX = standardPartSucker.getGrab_x();
//            double grabY = standardPartSucker.getGrab_y();

            /**
             //左/右侧桁架端拾器left_right为入参工位简称，如果station_short_name等于右，left_right=2，其余情况等于1
             int left_right = 1;
             // if ("右".equals(station_short_name)) {
             if (isRightTruss) {
             left_right = 2;
             }

             //如果入参工位简称为“左”是左侧端拾器，
             //        从步骤①第一条记录中获取吸盘片顺序号、
             //        基于钢板左上角的抓取点位置、
             //        基于工件左上角的抓取点位置、
             //        抓取工件端拾器旋转角度、
             //        放置工件端拾器旋转角度、
             //        丝杠实际长度、
             //        吸柱通电数据、
             //        端拾器类型和吸力挡位。
             // 如果入参工位简称为“右”是右侧端拾器，从步骤①第二条记录中获取以上数据
             Map<String, Object> suckerInfoMap = suckerInfoMapList.get(0);
             // if ("右".equals(station_short_name)) {
             if (isRightTruss) {
             if (suckerInfoMapList.size() > 1) {
             suckerInfoMap = suckerInfoMapList.get(1);
             }
             }*/
            String left_right = robotStation.getStationShortName();
            //A.如果入参的工件分配三级工位实体中的“是否左中双桁架（三根桁架时）”为“true”。
            boolean isLMDoubleTruss = distribution_station3.getIsLMDoubleTruss();
            Map<String, Object> suckerInfoMap = suckerInfoMapList.get(0);
            if (isLMDoubleTruss) {
                //如果三级工位实体中的“是否左单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                boolean isLeftTruss = robotStation.getIsLeftTruss();
                if (isLeftTruss) {
                    left_right = robotStation.getStationShortName();
                    //b.从步骤①第一条记录中获取吸盘片顺序号、
                    // 基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、抓取工件端拾器旋转角度、
                    // 放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。
                    suckerInfoMap = suckerInfoMapList.get(0);
                }
                //如果三级工位实体中的“是否中单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.从步骤①第二条记录中获取以上数据.
                boolean isMiddleTruss = robotStation.getIsMiddleTruss();
                if (isMiddleTruss) {
                    left_right = robotStation.getStationShortName();
                    if (suckerInfoMapList.size() > 1) {
                        suckerInfoMap = suckerInfoMapList.get(1);
                    } else {
                        suckerInfoMap = suckerInfoMapList.get(0);
                    }
                }
            }

            //B.如果入参的工件分配三级工位实体中的“是否右中双桁架（三根桁架时）”为“true”。
            boolean isRMDoubleTruss = distribution_station3.getIsRMDoubleTruss();
            if (isRMDoubleTruss) {
                //如果三级工位实体中的“是否中单桁架”为“true”,则：
                boolean isMiddleTruss = robotStation.getIsMiddleTruss();
                if (isMiddleTruss) {
                    left_right = robotStation.getStationShortName();
                    //a.左/右侧桁架端拾器left_right为入参工位简称。
                    //b.从步骤①第一条记录中获取吸盘片顺序号、
                    // 基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、
                    // 抓取工件端拾器旋转角度、放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。
                    // 如果入参工位简称为“右”是右侧端拾器。
                    suckerInfoMap = suckerInfoMapList.get(0);
                }
                boolean isRightTruss = robotStation.getIsRightTruss();
                if (isRightTruss) {
                    //如果三级工位实体中的“是否右单桁架”为“true”,则：
                    //a.左/右侧桁架端拾器left_right为入参工位简称。
                    //b.从步骤①第二条记录中获取以上数据.
                    left_right = robotStation.getStationShortName();
                    if (suckerInfoMapList.size() > 1) {
                        suckerInfoMap = suckerInfoMapList.get(1);
                    } else {
                        suckerInfoMap = suckerInfoMapList.get(0);
                    }
                }
            }

            boolean isLRDoubleTruss = distribution_station3.getIsLRDoubleTruss();
            //C.如果入参的工件分配三级工位实体中的“是否左右双桁架（两根桁架时）”为“true”。
            if (isLRDoubleTruss) {
                boolean isLeftTruss = robotStation.getIsLeftTruss();
                //如果三级工位实体中的“是否左单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.如果入参工位简称为“左”是左侧端拾器，从步骤①第一条记录中获取吸盘片顺序号、基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、抓取工件端拾器旋转角度、放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。
                if (isLeftTruss) {
                    left_right = robotStation.getStationShortName();
                    suckerInfoMap = suckerInfoMapList.get(0);
                }
                //如果三级工位实体中的“是否左单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.从步骤①第二条记录中获取以上数据。
                //D.其他
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.从步骤①第一条记录中获取吸盘片顺序号
                // 、基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、抓取工件端拾器旋转角度、放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。如果入参工位简称为“右”是右侧端拾器。
                boolean isRightTruss = robotStation.getIsRightTruss();
                if (isRightTruss) {
                    left_right = robotStation.getStationShortName();
                    if (suckerInfoMapList.size() > 1) {
                        suckerInfoMap = suckerInfoMapList.get(1);
                    } else {
                        suckerInfoMap = suckerInfoMapList.get(0);
                    }
                }

            }

            int suckerStatus = StringUtils.getIntegerValue(suckerInfoMap.get("sucker_status"));
            if (suckerStatus != 2) {
                return null;
            }

            String casingPartSuckerId = StringUtils.getStringValue(suckerInfoMap.get("id"));
            List<CasingPartSuckerSub> casingPartSuckerSubList = casingPartSuckerSubService.findListByField(
                    "casing_part_sucker_id", casingPartSuckerId);

            String sucker_no = "";
            String slide_no = "";

            double grab_x_steel = StringUtils.getDoubleValue(suckerInfoMap.get("grab_x_steel"));
            double grab_y_steel = StringUtils.getDoubleValue(suckerInfoMap.get("grab_y_steel"));
            double[] grabSteelArray = coordConvert(grab_x_steel, grab_y_steel, steel_length, steel_width,
                    origin_position, x_offset, virtualPalletStopMode);
            //经过原点转换
            double grab_steel_x = grabSteelArray[0];
            double grab_steel_y = grabSteelArray[1];
            //工件的一直是基于钢板左上角
            double left_top_x = StringUtils.getDoubleValue(suckerInfoMap.get("left_top_x"));
            double left_top_y = StringUtils.getDoubleValue(suckerInfoMap.get("left_top_y"));
            double grab_part_x = grab_x_steel - left_top_x;
            double grab_part_y = grab_y_steel - left_top_y;

//            double[] grabPartArray = coordConvert(grab_part_x, grab_part_y, steel_length, steel_width,
//                    origin_position, x_offset);
//            double grab_x = grabPartArray[0];
//            double grab_y = grabPartArray[1];

            int magnetic_tool_type = StringUtils.getIntegerValue(suckerInfoMap.get("sucker_type"));
            double grab_height = StringUtils.getDoubleValue(suckerInfoMap.get("part_thickness"));
            double grab_rotation_angle = StringUtils.getDoubleValue(suckerInfoMap.get("grab_rotation_angle"));
            double put_rotation_angle = StringUtils.getDoubleValue(suckerInfoMap.get("put_rotation_angle"));
            double put_x_mm = StringUtils.getDoubleValue(suckerInfoMap.get("put_x"));
            double put_y_mm = StringUtils.getDoubleValue(suckerInfoMap.get("put_y"));
            double screw_distance = StringUtils.getDoubleValue(suckerInfoMap.get("screw_distance"));
            double screw_tolerance = robotStation.getScrewTolerance();
            int screwLengthFactor = StringUtils.getIntegerValue(stationService.getParam("screw_length_factor"));
            int screw_config = (int) ((screw_distance + screw_tolerance) * screwLengthFactor);

            long[] cylinder_config = new long[8];
            for (int i = 0; i < cylinder_config.length; i++) {
                cylinder_config[i] = 0;
            }
            if (casingPartSuckerSubList != null && casingPartSuckerSubList.size() > 0) {
                for (CasingPartSuckerSub cpss : casingPartSuckerSubList) {
                    long electrified3 = cpss.getElectrified3();
                    long electrified2 = cpss.getElectrified2();
                    long electrified1 = cpss.getElectrified1();
                    long electrified0 = cpss.getElectrified0();
                    long slice_sort_number = cpss.getSlice_sort_number();
                    if (electrified0 > 2147483647L) {
                        electrified0 = electrified0 - 4294967296L;
                    }
                    if (electrified1 > 2147483647L) {
                        electrified1 = electrified1 - 4294967296L;
                    }
                    if (electrified2 > 2147483647L) {
                        electrified2 = electrified2 - 4294967296L;
                    }
                    if (electrified3 > 2147483647L) {
                        electrified3 = electrified3 - 4294967296L;
                    }

                    if (1 == slice_sort_number) {
                        cylinder_config[0] = electrified3;
                        cylinder_config[1] = electrified2;
                        cylinder_config[2] = electrified1;
                        cylinder_config[3] = electrified0;
                    } else if (2 == slice_sort_number) {
                        cylinder_config[4] = electrified3;
                        cylinder_config[5] = electrified2;
                        cylinder_config[6] = electrified1;
                        cylinder_config[7] = electrified0;
                    }
                }
            }

            int magnetic_force_grade = StringUtils.getIntegerValue(suckerInfoMap.get("magnetic_grade"));

            LinkedHashMap<String, Object> returnSuckerInfoJsonObject = new LinkedHashMap<String, Object>();
            returnSuckerInfoJsonObject.put("left_right", Integer.valueOf(left_right));
            returnSuckerInfoJsonObject.put("sucker_id", size_type_no);
            returnSuckerInfoJsonObject.put("sucker_no", sucker_no);
            returnSuckerInfoJsonObject.put("slide_no", slide_no);
            returnSuckerInfoJsonObject.put("grab_steel_x_px", 0);
            returnSuckerInfoJsonObject.put("grab_steel_x_mm", Math.round(grab_steel_x * 100) / 100.0);
            returnSuckerInfoJsonObject.put("grab_steel_y_px", 0);
            returnSuckerInfoJsonObject.put("grab_steel_y_mm", Math.round(grab_steel_y * 100) / 100.0);
            returnSuckerInfoJsonObject.put("grab_x_px", Math.round(grab_part_x) + 10);
            returnSuckerInfoJsonObject.put("grab_x_mm", Math.round(grab_part_x));
            returnSuckerInfoJsonObject.put("grab_y_px", Math.round(grab_part_y) + 10);
            returnSuckerInfoJsonObject.put("grab_y_mm", Math.round(grab_part_y));
            returnSuckerInfoJsonObject.put("put_x_mm", Math.round(put_x_mm));
            returnSuckerInfoJsonObject.put("put_y_mm", Math.round(put_y_mm));

            returnSuckerInfoJsonObject.put("magnetic_tool_type", magnetic_tool_type);
            returnSuckerInfoJsonObject.put("grab_height", grab_height);
            returnSuckerInfoJsonObject.put("grab_rotation_angle", grab_rotation_angle);
            returnSuckerInfoJsonObject.put("put_rotation_angle", put_rotation_angle);
            returnSuckerInfoJsonObject.put("screw_config", screw_config);
            returnSuckerInfoJsonObject.put("cylinder_config", cylinder_config);
            returnSuckerInfoJsonObject.put("cylinder_hex_values", suckerInfoMap.get("cylinder_hex_values"));
            returnSuckerInfoJsonObject.put("magnetic_force_grade", magnetic_force_grade == 0 ? 5 : magnetic_force_grade);
            returnSuckerInfoJsonArray.add(returnSuckerInfoJsonObject);
            return returnSuckerInfoJsonArray;
        }
        return null;
    }

    /**
     * 端拾器配置信息suckers属性--虚拟钢板
     *
     * @param virtualPalletNo    虚拟托盘编号
     * @param casing_model       套料图型号
     * @param sort_number        工件序号
     * @param station_short_name 工位简称
     * @param station_type       工位类型
     * @param origin_position    工位坐标原点位置
     * @param steel_length       钢板长度
     * @param steel_width        钢板宽度
     * @param x_offset           X偏移量
     * @param is_virtual_steel   是否虚拟钢板(1是，0否)
     * @return JSONArray
     */
    public List<LinkedHashMap<String, Object>> getVirtualSteelPlatePartSuckers(String virtualPalletNo, Station robotStation, Station distribution_station3, String casing_model, Integer sort_number,
                                                                               String station_short_name, Integer station_type, Integer origin_position,
                                                                               double steel_length, double steel_width, double x_offset,
                                                                               Integer is_virtual_steel) {
        List<LinkedHashMap<String, Object>> returnSuckerInfoJsonArray = new ArrayList<LinkedHashMap<String, Object>>();
//        Station robotStation = casingService.getStationByNo(station_no);
        Integer virtualPalletStopMode = robotStation.getVirtualPalletStopMode();
        if (is_virtual_steel == 1) {
            //根据传入参数的任务编号、工件序号关联查询
            // “虚拟托盘基础信息表”、“虚拟托盘工件表”、“标准工件表”、“标准工件配置端拾器表”、“标准工件配置端拾器子表”、“端拾器表”
            // 以子端拾器序号升序查询。
            // 根据标准工件ID、工位编号获取“标准工件配置端拾器表”数据。
            List<Map<String, Object>> suckerInfoMapList =
                    standardPartSuckerService.getByVirtualPalletsIdAndSortNumber(virtualPalletNo, sort_number, robotStation.getStationNoL1());
            if (suckerInfoMapList == null || suckerInfoMapList.size() == 0) {
                return null;
            }

            //根据工件型号从“标准工件表”和“标准工件配置端拾器表”联表查询，获取“grab_x”和“grab_y”字段。
            String part_model = StringUtils.getStringValue(suckerInfoMapList.get(0).get("part_model"));
            String sucker_id = StringUtils.getStringValue(suckerInfoMapList.get(0).get("sucker_id"));
            Integer size_type_no = null;
            List<PartSizeSucker> partSizeSuckers = partSizeSuckerService.findListByField("sucker_id", sucker_id);
            if (!partSizeSuckers.isEmpty()) {
                size_type_no = partSizeSuckers.get(0).getSize_type_no();
            }

//            StandardPartSucker standardPartSucker = standardPartSuckerService.findByField("standard_part_id", part_model);
//            double grabX = standardPartSucker.getGrab_x();
//            double grabY = standardPartSucker.getGrab_y();


            /** //左/右侧桁架端拾器left_right为入参工位简称，如果station_short_name等于右，left_right=2，其余情况等于1
             int left_right = 1;
             if ("右".equals(station_short_name)) {
             left_right = 2;
             }

             //如果入参工位简称为“左”是左侧端拾器，
             //        从步骤①第一条记录中获取吸盘片顺序号、
             //        基于钢板左上角的抓取点位置、
             //        基于工件左上角的抓取点位置、
             //        抓取工件端拾器旋转角度、
             //        放置工件端拾器旋转角度、
             //        丝杠实际长度、
             //        吸柱通电数据、
             //        端拾器类型和吸力挡位。
             // 如果入参工位简称为“右”是右侧端拾器，从步骤①第二条记录中获取以上数据
             Map<String, Object> suckerInfoMap = suckerInfoMapList.get(0);
             if ("右".equals(station_short_name)) {
             if (suckerInfoMapList.size() > 1) {
             suckerInfoMap = suckerInfoMapList.get(1);
             }
             }*/
            String left_right = robotStation.getStationShortName();
            //A.如果入参的工件分配三级工位实体中的“是否左中双桁架（三根桁架时）”为“true”。
            boolean isLMDoubleTruss = distribution_station3.getIsLMDoubleTruss();
            Map<String, Object> suckerInfoMap = suckerInfoMapList.get(0);
            if (isLMDoubleTruss) {
                //如果三级工位实体中的“是否左单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                boolean isLeftTruss = robotStation.getIsLeftTruss();
                if (isLeftTruss) {
                    left_right = station_short_name;
                    //b.从步骤①第一条记录中获取吸盘片顺序号、
                    // 基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、抓取工件端拾器旋转角度、
                    // 放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。
                    suckerInfoMap = suckerInfoMapList.get(0);
                }
                //如果三级工位实体中的“是否中单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.从步骤①第二条记录中获取以上数据.
                boolean isMiddleTruss = robotStation.getIsMiddleTruss();
                if (isMiddleTruss) {
                    left_right = station_short_name;
                    if (suckerInfoMapList.size() > 1) {
                        suckerInfoMap = suckerInfoMapList.get(1);
                    } else {
                        suckerInfoMap = suckerInfoMapList.get(0);
                    }
                }
            }

            //B.如果入参的工件分配三级工位实体中的“是否右中双桁架（三根桁架时）”为“true”。
            boolean isRMDoubleTruss = distribution_station3.getIsRMDoubleTruss();
            if (isRMDoubleTruss) {
                //如果三级工位实体中的“是否中单桁架”为“true”,则：
                boolean isMiddleTruss = robotStation.getIsMiddleTruss();
                if (isMiddleTruss) {
                    left_right = robotStation.getStationShortName();
                    //a.左/右侧桁架端拾器left_right为入参工位简称。
                    //b.从步骤①第一条记录中获取吸盘片顺序号、
                    // 基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、
                    // 抓取工件端拾器旋转角度、放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。
                    // 如果入参工位简称为“右”是右侧端拾器。
                    suckerInfoMap = suckerInfoMapList.get(0);
                }
                boolean isRightTruss = robotStation.getIsRightTruss();
                if (isRightTruss) {
                    //如果三级工位实体中的“是否右单桁架”为“true”,则：
                    //a.左/右侧桁架端拾器left_right为入参工位简称。
                    //b.从步骤①第二条记录中获取以上数据.
                    left_right = robotStation.getStationName();
                    if (suckerInfoMapList.size() > 1) {
                        suckerInfoMap = suckerInfoMapList.get(1);
                    } else {
                        suckerInfoMap = suckerInfoMapList.get(0);
                    }
                }
            }

            boolean isLRDoubleTruss = distribution_station3.getIsLRDoubleTruss();
            //C.如果入参的工件分配三级工位实体中的“是否左右双桁架（两根桁架时）”为“true”。
            if (isLRDoubleTruss) {
                boolean isLeftTruss = robotStation.getIsLeftTruss();
                //如果三级工位实体中的“是否左单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.如果入参工位简称为“左”是左侧端拾器，从步骤①第一条记录中获取吸盘片顺序号、基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、抓取工件端拾器旋转角度、放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。
                if (isLeftTruss) {
                    left_right = robotStation.getStationName();
                    suckerInfoMap = suckerInfoMapList.get(0);
                }
                //如果三级工位实体中的“是否左单桁架”为“true”,则：
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.从步骤①第二条记录中获取以上数据。
                //D.其他
                //a.左/右侧桁架端拾器left_right为入参工位简称。
                //b.从步骤①第一条记录中获取吸盘片顺序号
                // 、基于钢板左上角的抓取点位置、基于工件左上角的抓取点位置、抓取工件端拾器旋转角度、放置工件端拾器旋转角度、丝杠实际长度、吸柱通电数据、端拾器类型和吸力挡位。如果入参工位简称为“右”是右侧端拾器。
                boolean isRightTruss = robotStation.getIsRightTruss();
                if (isRightTruss) {
                    left_right = robotStation.getStationName();
                    if (suckerInfoMapList.size() > 1) {
                        suckerInfoMap = suckerInfoMapList.get(1);
                    } else {
                        suckerInfoMap = suckerInfoMapList.get(0);
                    }
                }

            }
            int suckerStatus = StringUtils.getIntegerValue(suckerInfoMap.get("sucker_status"));
            if (suckerStatus != 2) {
                return null;
            }

            String standardPartSuckerId = StringUtils.getStringValue(suckerInfoMap.get("id"));
            List<StandardPartSuckerSub> standardPartSuckerSubList = standardPartSuckerSubService.findListByField(
                    "standard_part_sucker_id", standardPartSuckerId);

            String sucker_no = "";
            String slide_no = "";

            double grab_part_x = StringUtils.getDoubleValue(suckerInfoMap.get("grab_x"));
            double grab_part_y = StringUtils.getDoubleValue(suckerInfoMap.get("grab_y"));
            // double[] grabPartArray = coordConvert(grab_part_x, grab_part_y, steel_length, steel_width,
            //         origin_position, x_offset, virtualPalletStopMode);
            // double grab_x = grabPartArray[0];
            // double grab_y = grabPartArray[1];

            double left_top_x = StringUtils.getDoubleValue(suckerInfoMap.get("left_top_x"));
            double left_top_y = StringUtils.getDoubleValue(suckerInfoMap.get("left_top_y"));
            double grabSteelX = grab_part_x + left_top_x;
            double grabSteelY = grab_part_y + left_top_y;
            double[] grabSteelArray = coordConvert(grabSteelX, grabSteelY, steel_length, steel_width,
                    origin_position, x_offset, virtualPalletStopMode);
            double grab_steel_x = grabSteelArray[0];
            double grab_steel_y = grabSteelArray[1];

            int magnetic_tool_type = StringUtils.getIntegerValue(suckerInfoMap.get("sucker_type"));
            double grab_height = StringUtils.getDoubleValue(suckerInfoMap.get("part_thickness"));
            double grab_rotation_angle = StringUtils.getDoubleValue(suckerInfoMap.get("grab_rotation_angle"));

            double put_rotation_angle = 0;

            double screw_distance = StringUtils.getDoubleValue(suckerInfoMap.get("screw_distance"));
            double screw_tolerance = robotStation.getScrewTolerance();
            int screwLengthFactor = StringUtils.getIntegerValue(stationService.getParam("screw_length_factor"));
            int screw_config = (int) ((screw_distance + screw_tolerance) * screwLengthFactor);

            long[] cylinder_config = new long[8];
            for (int i = 0; i < cylinder_config.length; i++) {
                cylinder_config[i] = 0;
            }
            if (standardPartSuckerSubList != null && standardPartSuckerSubList.size() > 0) {
                for (StandardPartSuckerSub spss : standardPartSuckerSubList) {
                    long electrified3 = spss.getElectrified3();
                    long electrified2 = spss.getElectrified2();
                    long electrified1 = spss.getElectrified1();
                    long electrified0 = spss.getElectrified0();
                    long slice_sort_number = spss.getSlice_sort_number();
                    if (electrified0 > 2147483647L) {
                        electrified0 = electrified0 - 4294967296L;
                    }
                    if (electrified1 > 2147483647L) {
                        electrified1 = electrified1 - 4294967296L;
                    }
                    if (electrified2 > 2147483647L) {
                        electrified2 = electrified2 - 4294967296L;
                    }
                    if (electrified3 > 2147483647L) {
                        electrified3 = electrified3 - 4294967296L;
                    }

                    if (1 == slice_sort_number) {
                        cylinder_config[0] = electrified3;
                        cylinder_config[1] = electrified2;
                        cylinder_config[2] = electrified1;
                        cylinder_config[3] = electrified0;
                    } else if (2 == slice_sort_number) {
                        cylinder_config[4] = electrified3;
                        cylinder_config[5] = electrified2;
                        cylinder_config[6] = electrified1;
                        cylinder_config[7] = electrified0;
                    }
                }
            }

            int magnetic_force_grade = StringUtils.getIntegerValue(suckerInfoMap.get("magnetic_grade"));
            double put_x_mm = StringUtils.getDoubleValue(suckerInfoMap.get("grab_x"));
            double put_y_mm = StringUtils.getDoubleValue(suckerInfoMap.get("grab_y"));
            LinkedHashMap returnSuckerInfoJsonObject = new LinkedHashMap();
            returnSuckerInfoJsonObject.put("left_right", left_right);
            returnSuckerInfoJsonObject.put("sucker_id", size_type_no);
            returnSuckerInfoJsonObject.put("sucker_no", sucker_no);
            returnSuckerInfoJsonObject.put("slide_no", slide_no);
            returnSuckerInfoJsonObject.put("grab_steel_x_px", 0);
            returnSuckerInfoJsonObject.put("grab_steel_x_mm", Math.round(grab_steel_x * 100) / 100.0);
            returnSuckerInfoJsonObject.put("grab_steel_y_px", 0);
            returnSuckerInfoJsonObject.put("grab_steel_y_mm", Math.round(grab_steel_y * 100) / 100.0);
            returnSuckerInfoJsonObject.put("grab_x_px", Math.round(grab_part_x) + 10);
            returnSuckerInfoJsonObject.put("grab_x_mm", Math.round(grab_part_x));
            returnSuckerInfoJsonObject.put("grab_y_px", Math.round(grab_part_y) + 10);
            returnSuckerInfoJsonObject.put("grab_y_mm", Math.round(grab_part_y));

            returnSuckerInfoJsonObject.put("put_x_mm", Math.round(put_x_mm));
            returnSuckerInfoJsonObject.put("put_y_mm", Math.round(put_y_mm));

            returnSuckerInfoJsonObject.put("magnetic_tool_type", magnetic_tool_type);
            returnSuckerInfoJsonObject.put("grab_height", grab_height);
            returnSuckerInfoJsonObject.put("grab_rotation_angle", grab_rotation_angle);
            returnSuckerInfoJsonObject.put("put_rotation_angle", put_rotation_angle);
            returnSuckerInfoJsonObject.put("screw_config", screw_config);
            returnSuckerInfoJsonObject.put("cylinder_config", cylinder_config);
            returnSuckerInfoJsonObject.put("cylinder_hex_values", suckerInfoMap.get("cylinder_hex_values"));
            returnSuckerInfoJsonObject.put("magnetic_force_grade", magnetic_force_grade == 0 ? 5 : magnetic_force_grade);
            returnSuckerInfoJsonArray.add(returnSuckerInfoJsonObject);
            return returnSuckerInfoJsonArray;
        }
        return null;
    }

    /**
     * 局部识别特征点位置信息feature_points属性--实际钢板
     *
     * @param casing_model     套料图型号
     * @param sort_number      工件序号
     * @param station_type     工位类型
     * @param origin_position  工位坐标原点位置
     * @param steel_length     钢板长度
     * @param steel_width      钢板宽度
     * @param x_offset         X偏移量
     * @param is_virtual_steel 是否虚拟钢板(1是，0否)
     * @return JSONArray
     */
    public List<LinkedHashMap<String, Object>> getFeaturePoints(Station stationByNo, Station distribution_station3, String task_no, String casing_model, Integer sort_number, Integer station_type,
                                                                Integer origin_position, double steel_length, double steel_width, double x_offset,
                                                                Integer is_virtual_steel) {
//        Station stationByNo = casingService.getStationByNo(station_no);
        Integer virtualPalletStopMode1 = stationByNo.getVirtualPalletStopMode();
        String msg = "";
        //如果入参三级工位实体中“是否虚拟钢板”为0否，为实际钢板分拣
        if (is_virtual_steel == 0) {
            List<LinkedHashMap<String, Object>> returnFeaturesInfoJsonArray = new ArrayList<LinkedHashMap<String, Object>>();
            Casings casings = casingService.findByField("casing_model", casing_model);
            if (casings == null) {
                msg = "未获取到casings";
                return null;
            }
            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casings.getId(), sort_number);
            if (casingPart == null) {
                msg = "未获取到casingPart";
                return null;
            }
            int featureStatus = casingPart.getFeature_status();
            if (featureStatus == 0 || featureStatus == 1) {
                //如果特征点配置状态为配置中或者配置失败
                msg = "featureStatus = [" + featureStatus + "]";
                return null;
            } else if (featureStatus == -1) {
                //如果特征点配置状态为无需配置
                double left_top_x_steel = casingPart.getCore_x();
                double left_top_y_steel = casingPart.getCore_y();
                double[] leftTopSteel = coordConvert(left_top_x_steel, left_top_y_steel, steel_length, steel_width,
                        origin_position, x_offset, virtualPalletStopMode1);
                double feature_steel_x = leftTopSteel[0];
                double feature_steel_y = leftTopSteel[1];

                double feature_x = casingPart.getCore_x_base_part();
                double feature_y = casingPart.getCore_y_base_part();
                LinkedHashMap returnFeaturesInfoJsonObject = new LinkedHashMap<String, Object>();
                returnFeaturesInfoJsonObject.put("feature_steel_x_px", 0);
                returnFeaturesInfoJsonObject.put("feature_steel_x_mm", feature_steel_x);
                returnFeaturesInfoJsonObject.put("feature_steel_y_px", 0);
                returnFeaturesInfoJsonObject.put("feature_steel_y_mm", feature_steel_y);
                returnFeaturesInfoJsonObject.put("feature_x_px", Math.round(feature_x) + 10);
                returnFeaturesInfoJsonObject.put("feature_x_mm", feature_x);
                returnFeaturesInfoJsonObject.put("feature_y_px", Math.round(feature_y) + 10);
                returnFeaturesInfoJsonObject.put("feature_y_mm", feature_y);
                returnFeaturesInfoJsonArray.add(returnFeaturesInfoJsonObject);
            } else if (featureStatus == 2) {
                //如果特征点配置状态为配置成功
                Station thirdLayerStation = stationByNo;
                Integer virtualPalletStopMode = thirdLayerStation.getVirtualPalletStopMode();
                int grabType = casingPart.getGrab_type();
                boolean rightTruss = thirdLayerStation.getIsRightTruss();
                //如果特征点配置状态为已配置，默认按照从左到右的顺序排序。
                List<Map<String, Object>> featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "ASC");
                //如果当前工件为双抓工件
                // （如果是实际钢板从“套料图工件表”中获取抓取工件类型，如果是虚拟钢板，从“标准工件表”中获取抓取工件类型），执行以下逻辑：
                if (grabType == 2) {
                    boolean isLMDoubleTruss = distribution_station3.getIsLMDoubleTruss();
                    if (isLMDoubleTruss) {
                        //A.如果入参的工件分配三级工位实体中的“是否左中双桁架（三根桁架时）”为“true”。
                        //如果三级工位实体中的“是否左单桁架”为“true”,则特征点信息按照从左到右的顺序排序
                        //如果三级工位实体中的“是否中单桁架”为“true”,则特征点信息按照从右到左的顺序排序
                        boolean isLeftTruss = stationByNo.getIsLeftTruss();
                        boolean isMiddleTruss = stationByNo.getIsMiddleTruss();
                        if (isLeftTruss) {
                            featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "ASC");
                        }
                        if (isMiddleTruss) {
                            featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "DESC");
                        }
                    }
                    boolean isRMDoubleTruss = distribution_station3.getIsRMDoubleTruss();
                    if (isRMDoubleTruss) {
                        //B.如果入参的工件分配三级工位实体中的“是否右中双桁架（三根桁架时）”为“true”。
                        //如果三级工位实体中的“是否中单桁架”为“true”,则特征点信息按照从左到右的顺序排序。
                        //如果三级工位实体中的“是否右单桁架”为“true”,则特征点信息按照从右到左的顺序排序。
                        boolean isRightTruss = stationByNo.getIsRightTruss();
                        boolean isMiddleTruss = stationByNo.getIsMiddleTruss();
                        if (isRightTruss) {
                            featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "ASC");
                        }
                        if (isMiddleTruss) {
                            featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "DESC");
                        }
                    }
                    boolean isLRDoubleTruss = distribution_station3.getIsLRDoubleTruss();
                    if (isLRDoubleTruss) {
                        //C.如果入参的工件分配三级工位实体中的“是否左右双桁架（两根桁架时）”为“true”。
                        //如果三级工位实体中的“是否左单桁架”为“true”,则：特征点信息按照从左到右的顺序排序。
                        //如果三级工位实体中的“是否左单桁架”为“true”,则特征点信息按照从右到左的顺序排序。
                        boolean isLeftTruss = stationByNo.getIsLeftTruss();
                        if (isLeftTruss) {
                            featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "ASC");
                        }
                        boolean isRightTruss = stationByNo.getIsRightTruss();
                        if (isRightTruss) {
                            featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "DESC");

                        }
                    }

                }


                //D.其他，则特征点信息按照从左到右的顺序排序。
//                List<Map<String, Object>> featuresInfoMapList = null;
//                if (2 == grabType && rightTruss) {
//                    //如果入参三级工位实体中桁架类型为2（右桁架），那么特征点信息按照从右到左的顺序排序
//                    featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "DESC");
//                } else {
//                    //如果入参三级工位实体中桁架类型为1（左桁架），那么特征点信息按照从左到右的顺序排序
//                    featuresInfoMapList = casingPartFeaturesService.getByCasingModelAndSortNumber(casing_model, sort_number, "ASC");
//                }
                if (featuresInfoMapList == null || featuresInfoMapList.size() == 0) {
                    return null;
                }
                for (Map<String, Object> map : featuresInfoMapList) {
                    double left_top_x_steel = StringUtils.getDoubleValue(map.get("left_top_x_steel"));
                    double left_top_y_steel = StringUtils.getDoubleValue(map.get("left_top_y_steel"));
                    double[] leftTopSteel = coordConvert(left_top_x_steel, left_top_y_steel, steel_length, steel_width,
                            origin_position, x_offset, virtualPalletStopMode);
                    double feature_steel_x = leftTopSteel[0];
                    double feature_steel_y = leftTopSteel[1];

                    double feature_x = StringUtils.getDoubleValue(map.get("left_top_x_part"));
                    double feature_y = StringUtils.getDoubleValue(map.get("left_top_y_part"));
                    LinkedHashMap returnFeaturesInfoJsonObject = new LinkedHashMap<String, Object>();
                    returnFeaturesInfoJsonObject.put("feature_steel_x_px", 0);
                    returnFeaturesInfoJsonObject.put("feature_steel_x_mm", feature_steel_x);
                    returnFeaturesInfoJsonObject.put("feature_steel_y_px", 0);
                    returnFeaturesInfoJsonObject.put("feature_steel_y_mm", feature_steel_y);
                    returnFeaturesInfoJsonObject.put("feature_x_px", Math.round(feature_x) + 10);
                    returnFeaturesInfoJsonObject.put("feature_x_mm", feature_x);
                    returnFeaturesInfoJsonObject.put("feature_y_px", Math.round(feature_y) + 10);
                    returnFeaturesInfoJsonObject.put("feature_y_mm", feature_y);
                    returnFeaturesInfoJsonArray.add(returnFeaturesInfoJsonObject);
                }
                return returnFeaturesInfoJsonArray;
            } else {
                msg = "featureStatus = [" + featureStatus + "]";
                return null;
            }
        }
        msg = "不是实际钢板";
        return null;
    }

    /**
     * 局部识别特征点位置信息feature_points属性--虚拟钢板
     *
     * @param virtualPalletNo  虚拟托盘编号
     * @param station_no3      三级工位
     * @param casing_model     套料图型号
     * @param sort_number      工件序号
     * @param origin_position  工位坐标原点位置
     * @param steel_length     钢板长度
     * @param steel_width      钢板宽度
     * @param x_offset         X偏移量
     * @param is_virtual_steel 是否虚拟钢板(1是，0否)
     * @return JSONArray
     */
    public List<LinkedHashMap<String, Object>> getVirtualSteelPlatePartFeaturePoints(String virtualPalletNo, Station station_no3, Station distribution_station3, String casing_model,
                                                                                     Integer sort_number, Integer origin_position, double steel_length,
                                                                                     double steel_width, double x_offset, Integer is_virtual_steel) {
        Integer virtualPalletStopMode = station_no3.getVirtualPalletStopMode();
        String msg = "";
        //如果入参三级工位实体中“是否虚拟钢板”为1是，为虚拟钢板分拣
        if (is_virtual_steel == 1) {
            List<LinkedHashMap<String, Object>> returnFeaturesInfoJsonArray = new ArrayList<LinkedHashMap<String, Object>>();
            VirtualPalletParts virtualPalletParts =
                    virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(virtualPalletNo, sort_number);
            if (virtualPalletParts == null) {
                msg = "未获取到virtualPalletParts";
                return null;
            }
            StandardParts standardParts = standardPartsService.findByField("part_model",
                    virtualPalletParts.getPart_model());
            if (standardParts == null) {
                msg = "未获取到standardParts";
                return null;
            }
            int featureStatus = standardParts.getFeature_status();
            if (featureStatus == 0 || featureStatus == 1) {
                //如果特征点配置状态为配置中或者配置失败
                msg = "featureStatus = [" + featureStatus + "]";
                return null;
            } else if (featureStatus == -1) {
                //如果特征点配置状态为无需配置
                double feature_x = standardParts.getCore_x_base_part();
                double feature_y = standardParts.getCore_y_base_part();

                double left_top_x_steel = virtualPalletParts.getLeft_top_x() + feature_x;
                double left_top_y_steel = virtualPalletParts.getLeft_top_y() + feature_y;
                double[] leftTopSteel = coordConvert(left_top_x_steel, left_top_y_steel, steel_length, steel_width,
                        origin_position, x_offset, virtualPalletStopMode);
                double feature_steel_x = leftTopSteel[0];
                double feature_steel_y = leftTopSteel[1];

                LinkedHashMap<String, Object> returnFeaturesInfoJsonObject = new LinkedHashMap<String, Object>();
                returnFeaturesInfoJsonObject.put("feature_steel_x_px", 0);
                returnFeaturesInfoJsonObject.put("feature_steel_x_mm", feature_steel_x);
                returnFeaturesInfoJsonObject.put("feature_steel_y_px", 0);
                returnFeaturesInfoJsonObject.put("feature_steel_y_mm", feature_steel_y);
                returnFeaturesInfoJsonObject.put("feature_x_px", Math.round(feature_x) + 10);
                returnFeaturesInfoJsonObject.put("feature_x_mm", feature_x);
                returnFeaturesInfoJsonObject.put("feature_y_px", Math.round(feature_y) + 10);
                returnFeaturesInfoJsonObject.put("feature_y_mm", feature_y);
                returnFeaturesInfoJsonArray.add(returnFeaturesInfoJsonObject);
            } else if (featureStatus == 2) {


                //如果特征点配置状态为配置成功
                int grabType = standardParts.getGrab_type();
                CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casing_model, sort_number);
                if (station_no3.getIsStackType()) {
                    grabType = standardParts.getGrab_type();//抓取工件类型
                } else {
                    if (casingPart != null) {
                        grabType = casingPart.getGrab_type();
                    }
                }

                boolean rightTruss = station_no3.getIsRightTruss();
                //如果特征点配置状态为已配置，默认按照从左到右的顺序排序。

                List<Map<String, Object>> featuresInfoMapList = null;
                if (grabType == 2) {
                    boolean isLMDoubleTruss = distribution_station3.getIsLMDoubleTruss();
                    if (isLMDoubleTruss) {
                        //A.如果入参的工件分配三级工位实体中的“是否左中双桁架（三根桁架时）”为“true”。
                        //如果三级工位实体中的“是否左单桁架”为“true”,则特征点信息按照从左到右的顺序排序
                        //如果三级工位实体中的“是否中单桁架”为“true”,则特征点信息按照从右到左的顺序排序
                        boolean isLeftTruss = station_no3.getIsLeftTruss();
                        boolean isMiddleTruss = station_no3.getIsMiddleTruss();
                        if (isLeftTruss) {
                            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "ASC");
                        }
                        if (isMiddleTruss) {
                            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "DESC");
                        }
                    }
                    boolean isRMDoubleTruss = distribution_station3.getIsRMDoubleTruss();
                    if (isRMDoubleTruss) {
                        //B.如果入参的工件分配三级工位实体中的“是否右中双桁架（三根桁架时）”为“true”。
                        //如果三级工位实体中的“是否中单桁架”为“true”,则特征点信息按照从左到右的顺序排序。
                        //如果三级工位实体中的“是否右单桁架”为“true”,则特征点信息按照从右到左的顺序排序。
                        boolean isRightTruss = station_no3.getIsRightTruss();
                        boolean isMiddleTruss = station_no3.getIsMiddleTruss();
                        if (isRightTruss) {
                            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "ASC");
                        }
                        if (isMiddleTruss) {
                            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "DESC");
                        }
                    }
                    boolean isLRDoubleTruss = distribution_station3.getIsLRDoubleTruss();
                    if (isLRDoubleTruss) {
                        //C.如果入参的工件分配三级工位实体中的“是否左右双桁架（两根桁架时）”为“true”。
                        //如果三级工位实体中的“是否左单桁架”为“true”,则：特征点信息按照从左到右的顺序排序。
                        //如果三级工位实体中的“是否左单桁架”为“true”,则特征点信息按照从右到左的顺序排序。
                        boolean isLeftTruss = station_no3.getIsLeftTruss();
                        if (isLeftTruss) {
                            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "ASC");
                        }
                        boolean isRightTruss = station_no3.getIsRightTruss();
                        if (isRightTruss) {
                            featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "DESC");

                        }
                    }
                } else {
                    featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "ASC");
                }

//                List<Map<String, Object>> featuresInfoMapList = null;
//                if (2 == grabType && rightTruss) {
//                    //如果入参三级工位实体中桁架类型为2（右桁架），那么特征点信息按照从右到左的顺序排序
//                    featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "DESC");
//                } else {
//                    //如果入参三级工位实体中桁架类型为1（左桁架），那么特征点信息按照从左到右的顺序排序
//                    featuresInfoMapList = standardPartFeaturesService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number, "ASC");
//                }

                if (featuresInfoMapList == null || featuresInfoMapList.size() == 0) {
                    return null;
                }
                for (Map<String, Object> map : featuresInfoMapList) {
                    double feature_x = StringUtils.getDoubleValue(map.get("left_top_x_part"));
                    double feature_y = StringUtils.getDoubleValue(map.get("left_top_y_part"));

                    double left_top_x_steel = virtualPalletParts.getLeft_top_x() + feature_x;
                    double left_top_y_steel = virtualPalletParts.getLeft_top_y() + feature_y;
                    double[] leftTopSteel = coordConvert(left_top_x_steel, left_top_y_steel, steel_length, steel_width,
                            origin_position, x_offset, virtualPalletStopMode);
                    double feature_steel_x = leftTopSteel[0];
                    double feature_steel_y = leftTopSteel[1];

                    LinkedHashMap returnFeaturesInfoJsonObject = new LinkedHashMap();
                    returnFeaturesInfoJsonObject.put("feature_steel_x_px", 0);
                    returnFeaturesInfoJsonObject.put("feature_steel_x_mm", feature_steel_x);
                    returnFeaturesInfoJsonObject.put("feature_steel_y_px", 0);
                    returnFeaturesInfoJsonObject.put("feature_steel_y_mm", feature_steel_y);
                    returnFeaturesInfoJsonObject.put("feature_x_px", Math.round(feature_x) + 10);
                    returnFeaturesInfoJsonObject.put("feature_x_mm", feature_x);
                    returnFeaturesInfoJsonObject.put("feature_y_px", Math.round(feature_y) + 10);
                    returnFeaturesInfoJsonObject.put("feature_y_mm", feature_y);
                    returnFeaturesInfoJsonArray.add(returnFeaturesInfoJsonObject);
                }
                return returnFeaturesInfoJsonArray;
            } else {
                msg = "featureStatus = [" + featureStatus + "]";
                return null;
            }
        }
        msg = "不是虚拟钢板";
        return null;
    }

    /**
     * 托盘区域位置信息pallet属性
     *
     * @param requestId       请求id
     * @param task_no         任务编号
     * @param virtualPalletNo 虚拟托盘编号
     * @param stationNo3      工位编号（三级工位）
     * @param station_no2     工位编号（二级工位）
     * @param casing_model    套料图型号
     * @param sort_number     工件序号
     * @param uid             就是报文中的请求id
     * @return JSONArray
     */
    public Map<String, Object> getPalletPlace(String requestId, String task_no, String virtualPalletNo, Station stationNo3, String station_no2,
                                              String casing_model, Integer sort_number, AtomicReference<String> uid, String graph_code_content, String plain_code_content, Station distribution_station3, String request_log_id, Map<String, Object> keyFieldsMap) throws Exception {
        String station_no3 = stationNo3.getStationNo();
        Integer station_type = stationNo3.getStationType();
        boolean is_virtual_steel = stationNo3.getIsVirtualSteel();
        int sorting_strategy = stationNo3.getSortingStrategy();
        int stationTypeL1 = stationNo3.getStationTypeL1();
        Map<String, Object> result = new HashMap<>();
        List<LinkedHashMap> returnPalletInfoJsonArray = new ArrayList<LinkedHashMap>();
        result.put("palletArray", returnPalletInfoJsonArray);
        result.put("is_sort", null);
        result.put("palletStatus", 0);
        result.put("isError", 0);//判断是否数据有问题 0：没有问题；1有问题
        result.put("is_pulling", false);//是否找到更换的托盘 true 找到更换托盘/false 未找到更换托盘
        String msg = "";
//        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
//        keyFieldsMap.put("id", uid.get());
//        keyFieldsMap.put("REQUEST_ID", request_log_id);
        if (!stationNo3.getHasPallets()) {
            List<Map<String, Object>> list = sortingResultsService.findIdByTaskAndStation(task_no, stationNo3.getParentId());

            palletPreAllocatePartRealtimesService.updateStatusAndRequestIdByTaskNoAndSortNo(task_no, sort_number, 2, requestId, stationNo3);
            //如果当前工位是否需要联抓工件为true，将实时表中相同联抓编号的工件的分拣状态全部改成分拣中
//            boolean needJointGrabPart = stationNo3.getNeedJointGrabPart();//是否需要联抓工件 专用于分拣工位
//            if (needJointGrabPart) {
//            String grabPutTypes = stationNo3.getGrabPutTypes();
            if (stationNo3.supportMultiOnceGrabPut()) {
                TaskParts part = receiveTaskPartsService.findByTaskIdAndSortNum(task_no, sort_number);
                String joint_grab_no = part.getJoint_grab_no();

                List<Map<String, Object>> sortNoList = receiveTaskPartsService.findSortNoByTaskIdAndSortNo(task_no, stationNo3.getParentId(), joint_grab_no, sort_number);
                for (Map<String, Object> map : sortNoList) {
                    Integer sortNumber = StringUtils.getIntegerValue(map.get("sort_number"));

                    palletPreAllocatePartRealtimesService.updateStatusAndRequestIdByTaskNoAndSortNo(task_no, sortNumber, 2, task_no + "_" + sortNumber, stationNo3);

                    insertGotPositionNotReturnResult(task_no + "_" + sortNumber, stationNo3, casing_model, sortNumber, task_no, virtualPalletNo, keyFieldsMap);

                    if (!list.isEmpty()) {
                        String sorting_result_station_id = StringUtils.getStringValue(list.get(0).get("id"));
                        sortingResultPartsService.updateByResultStationIdAndSortNumber(sorting_result_station_id, sortNumber);
                    }
                }
            }

            //更新“托盘预分配工件实时表”中当前任务编号，当前工件序号，分拣状态改为分拣中

            //更新“分拣/码盘结果工件记录表”中当前任务编号，当前工件序号的开始时间为当前时间
            Date date = new Date();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String format = simpleDateFormat.format(date);


            if (!list.isEmpty()) {
                String sorting_result_station_id = StringUtils.getStringValue(list.get(0).get("id"));
                sortingResultPartsService.updateByResultStationIdAndSortNumber(sorting_result_station_id, sort_number);
            }

            boolean flag = insertGotPositionNotReturnResult(uid.get(), stationNo3, casing_model, sort_number, task_no, virtualPalletNo, keyFieldsMap);
            if (!flag) {
                return null;
            }


            result.put("palletArray", null);
            result.put("is_sort", 1);
            result.put("palletStatus", 1);
            return result;
        }


        StandardParts standardParts = null;
        CasingPart casingPart = null;
        VirtualPalletParts virtualPalletParts = null;
        if (is_virtual_steel) {
            //根据虚拟托盘编号，
            // 工件序号从“虚拟托盘基础信息表”、“虚拟托盘工件表”中获取工件型号，根据工件型号获取标准工件实体
            VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletNo);
            if (virtualPallets == null) {
                msg = "未获取到virtualPallets";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到virtualPallets", stationNo3.getStationNoL1(), null, keyFieldsMap));
                return null;
            } else {
                task_no = virtualPallets.getTask_no();
            }

            virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(virtualPallets.getId(), sort_number);
            if (virtualPalletParts == null) {
                msg = "未获取到virtualPalletParts";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到virtualPalletParts", stationNo3.getStationNoL1(), null, keyFieldsMap));
                return null;
            }
            standardParts = standardPartsService.findByField("part_model", virtualPalletParts.getPart_model());
            if (standardParts == null) {
                msg = "未获取到standardParts";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到standardParts", stationNo3.getStationNoL1(), null, keyFieldsMap));

                return null;
            }
            Casings casings = casingService.findByField("casing_model", virtualPalletParts.getCasing_model());
            if (casings == null) {
                msg = "未获取到casings";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到casings", stationNo3.getStationNoL1(), null, keyFieldsMap));

                return null;
            }
            casingPart = casingPartService.getByCasingIdAndSortNumber(casings.getId(), virtualPalletParts.getSort_number());
            if (casingPart == null) {
                msg = "未获取到casingPart";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到casingPart", stationNo3.getStationNoL1(), null, keyFieldsMap));
                return null;
            }
            //      casingPart = null;
        } else {
            //如果入参是否虚拟钢板为否
            // ，根据套料图型号和工件序号从“套料图表”、“套料图工件表”中获取钢板工件实体，根据工件型号获取标准工件实体
            Casings casings = casingService.findByField("casing_model", casing_model);
            if (casings == null) {
                msg = "未获取到casings";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到casings", stationNo3.getStationNoL1(), null, keyFieldsMap));

                return null;
            }
            casingPart = casingPartService.getByCasingIdAndSortNumber(casings.getId(), sort_number);
            if (casingPart == null) {
                msg = "未获取到casingPart";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到casingPart", stationNo3.getStationNoL1(), null, keyFieldsMap));

                return null;
            }
            standardParts = standardPartsService.findByField("part_model", casingPart.getPart_model());
            if (standardParts == null) {
                msg = "未获取到standardParts";
                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到standardParts", stationNo3.getStationNoL1(), null, keyFieldsMap));
                return null;
            }
        }
        int grab_type = standardParts.getGrab_type();
        //TODO  调用随动码盘

//        PalletPostStackPart palletPostStackPart = palletizerStrategySub.estimateExistingPosition(requestId,
//                standardParts,station_no3, station_type,casingPart,task_no,virtualPalletNo);
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘开始处理", stationNo3.getStationNoL1(), null, keyFieldsMap));

        PalletPostStackPart palletPostStackPart = palletizerPlan.stackAtOnce(null, requestId,
                standardParts, station_no3, casingPart, task_no, virtualPalletParts, graph_code_content, plain_code_content, request_log_id, new HashMap<String, Object>(), 0, keyFieldsMap);
        log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】随动码盘处理结束", stationNo3.getStationNoL1(), JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), keyFieldsMap));
        if (palletPostStackPart != null) {
            //打印托盘查找工件情况，无论是否获取到托盘位置，都将查找过的托盘查找工件情况打印出来
            Map<String, Object> keyFieldsMapForPalletDetail = new LinkedHashMap<String, Object>();
            keyFieldsMapForPalletDetail.putAll(keyFieldsMap);
            try {
                String stationNo3forLog = station_no3;
                if (2 == grab_type) {
                    stationNo3forLog = distribution_station3.getStationNo();
                }
                String[] palletDetailStr = palletPositionService.getPalletDetail(null, stationNo3forLog, palletPostStackPart.getFindResultMap());
                keyFieldsMapForPalletDetail.put("PALLET_DETAIL", palletDetailStr);
                log.debug(logService.formatMap("【调试支持】ReturnPart工件信息查找托盘信息", stationNo3.getStationNoL1(),
                        JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), keyFieldsMapForPalletDetail));
            } catch (Exception e) {
                keyFieldsMapForPalletDetail.put("Error", StringUtils.getExceptionInfo(e));
                log.debug(logService.formatMap("【调试支持】ReturnPart工件信息查找托盘信息异常", stationNo3.getStationNoL1(),
                        JSON.toJSONString(palletPostStackPart, SerializerFeature.WriteMapNullValue), keyFieldsMapForPalletDetail));
            }
        }
        //如果返回值为空，直接返回null
        //TODO 随动码盘
//        if(palletPostStackPart == null){
//            result.put("palletArray",null);
//            result.put("is_sort",1);
//            result.put("palletStatus",2);
//            return result;
//        }
        result.put("palletPostStackPart", palletPostStackPart);
        boolean flag = palletizerStrategySub.isNeedChangePallet(palletPostStackPart, stationNo3);//判断是否需要更换托盘
        if (flag) {
            result.put("palletArray", null);
            result.put("is_sort", null);
            result.put("palletStatus", 2);
            result.put("is_pulling", null != palletPostStackPart ? palletPostStackPart.getIs_pulling() : false);
            if (Global.stationType_1201 == stationTypeL1) {
                StationPalletRelation stationPalletRelation = stationPalletRelationService.findPalletByStationAndStatus(station_no3);

                String palletPositionId = stationPalletRelation.getPalletPositionId();
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionId);
                if (palletBasic != null) {
                    List<PalletPreAllocatePartRealtimes> all = palletPreAllocatePartRealtimesService.findAll("from PalletPreAllocatePartRealtimes where task_no = '" + task_no + "' and sort_number =" + sort_number);
                    if (all.size() > 0) {
                        String stationNo3Str = all.get(0).getSort_station();
                        stationNo3 = stationPalletRelationService.getStationByNo(stationNo3Str);
                    }
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】桁架分拣工位调用判断是否需要更换托盘", stationNo3.getStationNoL1(), null, keyFieldsMap));
                    boolean is_pulling = estimateIsNeedChangePallet(palletPositionId, stationNo3, task_no, keyFieldsMap);
                    result.put("is_pulling", is_pulling);
                }

            }

            return result;
        }

        result.put("is_pulling", palletPostStackPart.getIs_pulling());
        //如果返回位置号为0，表示内部出现问题，不做任何操作。
        if (palletPostStackPart == null || (palletPostStackPart.getPart_position_no() != null && palletPostStackPart.getPart_position_no() == 0)) {
            result.put("isError", 1);
            return result;
        }
        if (StringUtils.isEmpty(palletPostStackPart.getId())) {
            //20230311 调整 实时表和分拣/码盘结果工件记录表这两张表的状态更新操作改为在getPart的最外层的方法中进行
            /*if (palletPostStackPart.getIs_sort_eq(2)) {
                //修改托盘预分配工件实时表
                palletPreAllocatePartRealtimesService.updateStatusByTaskNoAndSortNo(task_no, sort_number, 3, null);
                palletPreAllocatePartRealtimesService.updateAllocated(task_no, station_no2, station_no3, sort_number, 2);
                //修改分拣/码盘结果工件记录表
                sortingResultPartsService.updateStatusByTaskNoAndSortNo(task_no, sort_number, 4);
            }*/
            result.put("palletArray", null);
            result.put("is_sort", palletPostStackPart.getIs_sort());
            result.put("palletStatus", 2);
            result.put("isError", 0);
            return result;
        }


        //根据视觉pallet接口组装报文
        PalletPreStackPart palletPreStackPart = palletPreStackPartService.findByID(palletPostStackPart.getId());
        if (palletPreStackPart == null) {
            PalletBasic palletBasic = palletBasicService.findByID(palletPostStackPart.getPallet_basic_id());
            String key = Global.redis_partPreStackPart + requestId + "$$" + palletBasic.getPallet_position_id();
            if (redisService.hasKey(key)) {
                palletPreStackPart = JSON.parseObject(redisService.get(key).toString(), PalletPreStackPart.class);
            }
        }
        String palletBasicId = palletPostStackPart.getPallet_basic_id();
        String palletPositionId = null;
        String pallet_position_no = null;
        String pallet_short_name = null;
        String pallet_no = null;
        PalletBasic palletBasic = palletBasicService.findByID(palletBasicId);
        if (palletBasic != null) {
            pallet_no = palletBasic.getPallet_no();
            palletPositionId = palletBasic.getPallet_position_id();
            PalletPosition palletPosition = palletPositionService.findByID(palletPositionId);
            pallet_position_no = palletPosition.getPallet_position_no();
            pallet_short_name = palletPosition.getPallet_short_name();
        }

        String palletAreaNo = palletPostStackPart.getFirst_grid_row() + "," + palletPostStackPart.getFirst_grid_column();


        //③　向“已请求托盘位置未返回码盘结果表”插入数据。

        //判断“已请求托盘位置未返回码盘结果表”中是否已存在当前工件数据。
        // 根据入参任务编号/虚拟托盘编号和工件序号查询“已请求托盘位置未返回码盘结果表”数据，
        // 如果存在数据直接执行第④步，如果不存在执行以下逻辑：
//        List<Map<String, Object>> mapList = gotPositionNotReturnResultService.selectByTaskNoAndModelAndSortNo(task_no, casing_model, sort_number);
        try {
            iicpLock.palletLock("got_position_not_return_result:" + uid.get());
            if (!redisService.hasKey("got_position_not_return_result:exist:" + uid.get())) {
                GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(uid.get());
                if (gotPositionNotReturnResult == null) {
                    gotPositionNotReturnResult = new GotPositionNotReturnResult();
                    //如果上一步返回值不是空，或者返回值的ID不是空，
                    //那么向“已请求托盘位置未返回码盘结果表”插入数据。如果入参三级工位实体中“是否（自动）分拣工位”为true且工位类型为1201（桁架分拣到静止链板线），
                    //其中分配托盘编号传入任务编号（虚拟托盘编号）。
                    if (palletPostStackPart != null && palletPostStackPart.getId() != null) {
                        String secondLayerStationNo = stationNo3.getParentId();
                        Station secondLayerStation2 = stationService.getStationByNo(secondLayerStationNo);
                        if (stationNo3.getIsSortingType()) {
                            gotPositionNotReturnResult.setTask_no(task_no);
                        } else {
                            if (is_virtual_steel) {
                                VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletNo);
                                if (virtualPallets == null) {
                                    msg = "未获取到virtualPallets";
                                    log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到virtualPallets", stationNo3.getStationNoL1(), null, keyFieldsMap));
                                    return null;
                                } else {
                                    task_no = virtualPalletNo;//virtualPallets.getTask_no();
                                }
                            }
                            gotPositionNotReturnResult.setTask_no(task_no);
                        }
                        String sql = "INSERT INTO `got_position_not_return_result` ( `id`, `part_model`, `station_no1`, " +
                                "`station_no2`, `station_no3`, `pallet_position_no`, `pallet_no`, `part_position_no`, " +
                                "`request_time`,  `pallet_pre_stack_part_id`,`casing_model`, `sort_number`, `task_no`) " +
                                " VALUES " +
                                " ( '" + uid.get() + "', '" + palletPostStackPart.getPart_model() + "', '" + stationNo3.getStationNoL1() + "', '" + secondLayerStation2.getStationNo() +
                                "', '" + station_no3 + "', '" + pallet_position_no + "',  '" + palletBasicId + "', " + palletPostStackPart.getPart_position_no() + ", now(), '"
                                + palletPostStackPart.getId() + "','" + casing_model + "'," + sort_number + ", '" + task_no + "' );";
                        gotPositionNotReturnResultService.execteSql(sql, null);
                        redisService.set("got_position_not_return_result:exist:" + uid.get(), "", 30);
                    }
                } else {
                    //TODO:太重北区出现请求工件这个表中预码放表ID为null了，这里做了补丁
                    String pallet_pre_stack_part_id = gotPositionNotReturnResult.getPallet_pre_stack_part_id();
                    if (StringUtils.isEmpty(pallet_pre_stack_part_id)) {
                        if (palletPostStackPart != null && palletPostStackPart.getId() != null) {
                            String sql = "update `got_position_not_return_result` set  `pallet_pre_stack_part_id` = '" + palletPostStackPart.getId() + "' where id = '" + uid.get() + "'";
                            gotPositionNotReturnResultService.execteSql(sql, null);
                            redisService.set("got_position_not_return_result:exist:" + uid.get(), "", 30);
                            //                    gotPositionNotReturnResult.setPallet_pre_stack_part_id(palletPostStackPart.getId());
                        }
                    }
                }
            }
        } finally {
            iicpLock.unPalletLock("got_position_not_return_result:" + uid.get());
        }


        boolean integer = StringUtils.isInteger(pallet_short_name);

        LinkedHashMap returnPalletInfoJsonObject = new LinkedHashMap();
        returnPalletInfoJsonObject.put("pallet", palletPositionId);
        if (integer) {
            returnPalletInfoJsonObject.put("pallet_sn", StringUtils.getIntegerValue(pallet_short_name));
        }
        returnPalletInfoJsonObject.put("pallet_area_no", palletPostStackPart.getId());
        returnPalletInfoJsonObject.put("is_first_used", palletPostStackPart.getIs_first_use());
        returnPalletInfoJsonObject.put("pallet_id", pallet_no);
        returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle());
        returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x());
        returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y());
        returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x());
        returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y());

        //如果入参标准工件实体中“抓取工件类型”如果为2（桁架双抓）
        // 且如果入参三级工位实体中“是否右单桁架”为true时，那么“基于托盘左上角的放置点位置X坐标毫米值”、
        // “基于托盘左上角的放置点位置Y坐标毫米值”、“放置工件前端拾器旋转角度”为工件放置点X坐标2、工件放置点Y坐标2、
        // 放置工件端拾器旋转角度2。

        /*
        *如果入参标准工件实体中“抓取工件类型”如果为2（桁架双抓）时，
        * 如果入参三级工位实体中“是否左单桁架”为true，那么“基于托盘左上角的放置点位置X坐标毫米值”、
        “基于托盘左上角的放置点位置Y坐标毫米值”、“放置工件前端拾器旋转角度”为工件放置点X坐标、
        工件放置点Y坐标、放置工件端拾器旋转角度。
        * */
        /**
         * 20231114设计修改
         * A.如果入参的工件分配三级工位实体中的“是否左中双桁架（三根桁架时）”为“true”。
         * a.如果三级工位实体中的“是否左单桁架”为“true”,则：
         * “基于托盘左上角的放置点位置X坐标毫米值”、
         * “基于托盘左上角的放置点位置Y坐标毫米值”、
         * “放置工件前端拾器旋转角度”为工件放置点X坐标、工件放置点Y坐标、放置工件端拾器旋转角度。
         * b.如果三级工位实体中的“是否中单桁架”为“true”,则：
         * “基于托盘左上角的放置点位置X坐标毫米值”、
         * “基于托盘左上角的放置点位置Y坐标毫米值”、
         * “放置工件前端拾器旋转角度”
         * 为工件放置点X坐标2、工件放置点Y坐标2、放置工件端拾器旋转角度2。
         *
         * B.如果入参的工件分配三级工位实体中的“是否右中双桁架（三根桁架时）”为“true”。
         * a.如果三级工位实体中的“是否中单桁架”为“true”,则：
         * “基于托盘左上角的放置点位置X坐标毫米值”、
         * “基于托盘左上角的放置点位置Y坐标毫米值”、“放置工件前端拾器旋转角度”
         * 为工件放置点X坐标、工件放置点Y坐标、放置工件端拾器旋转角度。
         * b.如果三级工位实体中的“是否右单桁架”为“true”,则：
         * “基于托盘左上角的放置点位置X坐标毫米值”、“基于托盘左上角的放置点位置Y坐标毫米值”、“放置工件前端拾器旋转角度”为工件放置点X坐标2、工件放置点Y坐标2、放置工件端拾器旋转角度2。
         * C.如果入参的工件分配三级工位实体中的“是否左右双桁架（两根桁架时）”为“true”。
         * a.如果三级工位实体中的“是否左单桁架”为“true”,则：
         * “基于托盘左上角的放置点位置X坐标毫米值”、“基于托盘左上角的放置点位置Y坐标毫米值”、“放置工件前端拾器旋转角度”为工件放置点X坐标、工件放置点Y坐标、放置工件端拾器旋转角度。
         * b.如果三级工位实体中的“是否左单桁架”为“true”,则：
         * “基于托盘左上角的放置点位置X坐标毫米值”、“基于托盘左上角的放置点位置Y坐标毫米值”、“放置工件前端拾器旋转角度”为工件放置点X坐标2、工件放置点Y坐标2、放置工件端拾器旋转角度2。
         */


        if (grab_type == 2) {
            boolean isLMDoubleTruss = distribution_station3.getIsLMDoubleTruss();
            if (isLMDoubleTruss) {
                boolean isLeftTruss = stationNo3.getIsLeftTruss();
                boolean isMiddleTruss = stationNo3.getIsMiddleTruss();
                if (isLeftTruss) {
                    returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle());
                    returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x());
                    returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y());
                    returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x());
                    returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y());
                }
                if (isMiddleTruss) {
                    returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x2());
                    returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y2());
                    returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x2());
                    returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y2());
                    returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle2());
                }
            }
            boolean isRMDoubleTruss = distribution_station3.getIsRMDoubleTruss();
            if (isRMDoubleTruss) {
                boolean isRightTruss = stationNo3.getIsRightTruss();
                boolean isMiddleTruss = stationNo3.getIsMiddleTruss();
                if (isRightTruss) {
                    returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x2());
                    returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y2());
                    returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x2());
                    returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y2());
                    returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle2());
                }
                if (isMiddleTruss) {
                    returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle());
                    returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x());
                    returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y());
                    returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x());
                    returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y());

                }
            }
            boolean isLRDoubleTruss = distribution_station3.getIsLRDoubleTruss();
            if (isLRDoubleTruss) {
                boolean isLeftTruss = stationNo3.getIsLeftTruss();
                if (isLeftTruss) {
                    returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle());
                    returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x());
                    returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y());
                    returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x());
                    returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y());
                }
                boolean isRightTruss = stationNo3.getIsRightTruss();
                if (isRightTruss) {
                    returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x2());
                    returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y2());
                    returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x2());
                    returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y2());
                    returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle2());
                }
            }

        }
//        if (stationNo3.getIsStackType()) {
//            grab_type = grab_type;//抓取工件类型
//        } else {
//            if (casingPart != null) {
//                grab_type = casingPart.getGrab_type();
//            }
//        }
//        if (grab_type == 2) {
//            if (stationNo3.getIsLeftTruss()) {
//                returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle());
//                returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x());
//                returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y());
//                returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x());
//                returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y());
//            }
//            //如果入参三级工位实体中“是否右单桁架”为true，
//            //那么“基于托盘左上角的放置点位置X坐标毫米值”、“基于托盘左上角的放置点位置Y坐标毫米值”、
//            //“放置工件前端拾器旋转角度”为工件放置点X坐标2、工件放置点Y坐标2、放置工件端拾器旋转角度2。
//            if (stationNo3.getIsRightTruss()) {
//                returnPalletInfoJsonObject.put("put_x_mm_old", palletPreStackPart.getPut_x2());
//                returnPalletInfoJsonObject.put("put_y_mm_old", palletPreStackPart.getPut_y2());
//                returnPalletInfoJsonObject.put("put_x_mm", palletPreStackPart.getPut_x2());
//                returnPalletInfoJsonObject.put("put_y_mm", palletPreStackPart.getPut_y2());
//                returnPalletInfoJsonObject.put("put_rotation_angle", palletPreStackPart.getPut_rotation_angle2());
//            }
//        }

        returnPalletInfoJsonObject.put("put_height_mm", palletPreStackPart.getPut_height());
        returnPalletInfoJsonObject.put("palletPostStackPartId", palletPostStackPart.getId());//打印日志使用
        returnPalletInfoJsonArray.add(returnPalletInfoJsonObject);


        result.put("palletArray", returnPalletInfoJsonArray);
        result.put("is_sort", 1);
        result.put("palletStatus", 0);
        return result;
    }

    /**
     * 没有实际托盘的工位新增got表数据
     *
     * @param uuid
     * @param stationNo3
     * @param casing_model
     * @param sort_number
     * @param task_no
     * @param virtualPalletNo
     * @param keyFieldsMap
     * @return
     */
    private boolean insertGotPositionNotReturnResult(String uuid, Station stationNo3, String casing_model, Integer sort_number, String task_no, String virtualPalletNo, Map<String, Object> keyFieldsMap) {
        String msg = "";
        boolean is_virtual_steel = stationNo3.getIsVirtualSteel();
        String station_no3 = stationNo3.getStationNo();
        try {
            iicpLock.palletLock("got_position_not_return_result:" + uuid);
            if (!redisService.hasKey("got_position_not_return_result:exist:" + uuid)) {
                GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(uuid);
                if (gotPositionNotReturnResult == null) {
                    gotPositionNotReturnResult = new GotPositionNotReturnResult();
                    String partModel = "";
                    //获取工件型号
                    if (stationNo3.getIsSortingType() || stationNo3.getIsCodingType()) {//自动分拣工位
                        CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casing_model, sort_number);
                        partModel = casingPart.getPart_model();
                    } else {
                        VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(task_no, sort_number);
                        partModel = virtualPalletParts.getPart_model();
                    }
                    String secondLayerStationNo = stationNo3.getParentId();
                    Station secondLayerStation2 = stationService.getStationByNo(secondLayerStationNo);

                    if (stationNo3.getIsSortingType()) {
                        gotPositionNotReturnResult.setTask_no(task_no);
                    } else {
                        virtualPalletNo = virtualPalletNo == null ? task_no : virtualPalletNo;
                        if (is_virtual_steel) {
                            VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletNo);
                            if (virtualPallets == null) {
                                msg = "未获取到virtualPallets";
                                log.error(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】未获取到virtualPallets", stationNo3.getStationNoL1(), null, keyFieldsMap));
                                return false;
                            } else {
                                task_no = virtualPalletNo;// virtualPallets.getTask_no();
                            }
                        }
                        gotPositionNotReturnResult.setTask_no(task_no);
                    }
                    String sql = "INSERT INTO `got_position_not_return_result` ( `id`, `part_model`, `station_no1`, " +
                            "`station_no2`, `station_no3`, `pallet_position_no`, `pallet_no`, `part_position_no`, " +
                            "`request_time`, `casing_model`, `sort_number`, `task_no`) " +
                            " VALUES " +
                            " ( '" + uuid + "', '" + partModel + "', '" + stationNo3.getStationNoL1() + "', '" + secondLayerStation2.getStationNo() +
                            "', '" + station_no3 + "', '',  '', 0, now(), '" + casing_model + "'," + sort_number + ", '" + task_no + "' );";
                    gotPositionNotReturnResultService.execteSql(sql, null);
                    redisService.set("got_position_not_return_result:exist:" + uuid, "", 30);
                }
            }
        } finally {
            iicpLock.unPalletLock("got_position_not_return_result:" + uuid);
        }


        return true;
    }

    /**
     * 嘉强工作站
     *
     * @param uuid
     * @param stationNo3
     * @param casing_model
     * @param sort_number
     * @param task_no
     * @param pallet
     * @return
     */
    private boolean insertGotPositionNotReturnResult(String uuid, Station stationNo3, String casing_model, Integer sort_number,
                                                     String task_no, String partModel, LinkedHashMap<String, Object> pallet,String key) {
        String station_no3 = stationNo3.getStationNo();
        try {
            iicpLock.palletLock("got_position_not_return_result:" + uuid);
            if (!redisService.hasKey("got_position_not_return_result:exist:" + uuid)) {
                GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(uuid);
                if (gotPositionNotReturnResult == null) {
                    gotPositionNotReturnResult = new GotPositionNotReturnResult();
                    String secondLayerStationNo = stationNo3.getParentId();
                    Station secondLayerStation2 = stationService.getStationByNo(secondLayerStationNo);

                    if (stationNo3.getIsSortingType()) {
                        gotPositionNotReturnResult.setTask_no(task_no);
                    }
                    int partPositonNo = 0;
                    String palletPostStackPartId = StringUtils.getStringValue(pallet.get("palletPostStackPartId"));
                    if (StringUtils.isNotEmpty(palletPostStackPartId)) {
                        PalletPostStackPart palletPostStackPart = palletPostStackPartService.findByID(palletPostStackPartId);
                        if (palletPostStackPart != null) {
                            partPositonNo = palletPostStackPart.getPart_position_no();
                        }
                    }
                    String sql = "INSERT INTO `got_position_not_return_result` ( `id`, `part_model`, `station_no1`, " +
                            "`station_no2`, `station_no3`, `pallet_position_no`, `pallet_no`, `part_position_no`, " +
                            "`request_time`, `casing_model`, `sort_number`, `task_no`,`pallet_pre_stack_part_id`,`redis_id`) " +
                            " VALUES " +
                            " ( '" + uuid + "', '" + partModel + "', '" + stationNo3.getStationNoL1() + "', '" + secondLayerStation2.getStationNo() +
                            "', '" + station_no3 + "', '" + pallet.get("pallet") + "',  '" + pallet.get("pallet_id") + "', " + partPositonNo + ", now(), '" + casing_model + "'," + sort_number + ", '" + task_no + "','" + pallet.get("palletPostStackPartId") + "', '" + key + "' );";
                    gotPositionNotReturnResultService.execteSql(sql, null);
                    redisService.set("got_position_not_return_result:exist:" + uuid, "", 30);
                }
            }
        } finally {
            iicpLock.unPalletLock("got_position_not_return_result:" + uuid);
        }


        return true;
    }

    /**
     * 打码信息code_info属性--实际钢板
     *
     * @param task_no          任务编号（批次号）
     * @param casing_model     套料图型号
     * @param sort_number      工件序号
     * @param origin_position  钢板坐标原点位置
     * @param station_type     工位类型
     * @param steel_length     钢板长度
     * @param steel_width      钢板宽度
     * @param x_offset         X偏移量
     * @param is_virtual_steel 是否虚拟钢板(1是，0否)
     * @return JSONObject
     */
    public List<LinkedHashMap> getCodeInfo(String task_no, String casing_model, Integer sort_number, int origin_position,
                                           Integer station_type, double steel_length, double steel_width, double x_offset,
                                           Integer is_virtual_steel, Station thirdLayerStation) {
        Integer virtualPalletStopMode = thirdLayerStation.getVirtualPalletStopMode();
        boolean existPlateCoding = thirdLayerStation.getExistPlateCoding();//是否存在分拣前钢板打码工位
        boolean existPartCoding = thirdLayerStation.getExistPartCoding();//是否存在分拣后工件打码工位
        List<LinkedHashMap> returnPalletInfos = new ArrayList<LinkedHashMap>();
        String msg = "";
        //如果入参中是否虚拟钢板为0否，为实际钢板分拣
        if (is_virtual_steel == 0) {
            Casings casings = casingService.findByField("casing_model", casing_model);
            if (casings == null) {
                msg = "未获取到casings";
                return null;
            }
            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casings.getId(), sort_number);
            if (casingPart == null) {
                msg = "未获取到casingPart";
                return null;
            }
            String part_model = casingPart.getPart_model();
            int codingStatus = 0;
            if (existPlateCoding) {
                codingStatus = casingPart.getCoding_status();
            }
            if (existPartCoding) {
                StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
                codingStatus = standardParts.getCoding_status();
            }

            if (codingStatus == -1) {
                //如果打码位置配置状态为-1无需配置，返回null
                return null;
            } else if (codingStatus == 2) {
                List<Map<String, Object>> codingInfoMapList =
                        casingPartCodingsService.getByCasingModelAndSortNumber(task_no, casing_model, sort_number);
                if (existPartCoding) {
                    codingInfoMapList =
                            standardPartCodingsService.getByCasingModelAndSortNumber(part_model, sort_number, task_no);
                }
                if (codingInfoMapList == null || codingInfoMapList.size() == 0) {
                    //如果数据不存在，则无需进行打码，返回null
                    msg = "未获取到codingInfoMapList";
                    return null;
                }
                for (Map<String, Object> codingInfoMap : codingInfoMapList) {
                    String graph_code_content = StringUtils.getStringValue(codingInfoMap.get("graph_code_content"));
                    String plain_code_content = StringUtils.getStringValue(codingInfoMap.get("plain_code_content"));
                    if (StringUtils.isEmpty(graph_code_content) && StringUtils.isEmpty(plain_code_content)) {
                        //如果数据不存在，则无需进行打码，返回null
                        msg = "打码内容为空";
                        return null;
                    }
                    String codingForm = stationService.getParam("coding_form");
                    if ("2".equals(codingForm)) {
                        if (StringUtils.isEmpty(plain_code_content)) {
                            //如果数据不存在，则无需进行打码，返回null
                            msg = "打码内容明码为空";
                            return null;
                        }
                    } else {
                        if (StringUtils.isEmpty(graph_code_content)) {
                            //如果数据不存在，则无需进行打码，返回null
                            msg = "打码内容二维码或条形码为空";
                            return null;
                        }
                    }

                    double codeSteelX = StringUtils.getDoubleValue(codingInfoMap.get("code_x_steel"));
                    double codeSteelY = StringUtils.getDoubleValue(codingInfoMap.get("code_y_steel"));
                    double[] codeSteelArray = coordConvert(codeSteelX, codeSteelY, steel_length, steel_width,
                            origin_position, x_offset, virtualPalletStopMode);
                    double code_steel_x = codeSteelArray[0];
                    double code_steel_y = codeSteelArray[1];

                    double code_x = StringUtils.getDoubleValue(codingInfoMap.get("code_x_part"));
                    double code_y = StringUtils.getDoubleValue(codingInfoMap.get("code_y_part"));

                    double code_length = StringUtils.getDoubleValue(codingInfoMap.get("length"));
                    double code_width = StringUtils.getDoubleValue(codingInfoMap.get("width"));
                    double code_height = StringUtils.getDoubleValue(codingInfoMap.get("part_thickness"));
                    double code_rotation_angle = StringUtils.getDoubleValue(codingInfoMap.get("rotation_angle"));
                    // String qr_code = StringUtils.getStringValue(codingInfoMap.get("graph_code_content"));

                   /* if ("2".equals(codingForm)) {
                        qr_code = StringUtils.getStringValue(codingInfoMap.get("plain_code_content"));
                    }*/

                    LinkedHashMap returnCodingInfoJsonObject = new LinkedHashMap();
                    returnCodingInfoJsonObject.put("code_steel_x_px", 0);
                    returnCodingInfoJsonObject.put("code_steel_x_mm", code_steel_x);
                    returnCodingInfoJsonObject.put("code_steel_y_px", 0);
                    returnCodingInfoJsonObject.put("code_steel_y_mm", code_steel_y);
                    returnCodingInfoJsonObject.put("code_x_px", Math.round(code_x) + 10);
                    returnCodingInfoJsonObject.put("code_x_mm", code_x);
                    returnCodingInfoJsonObject.put("code_y_px", Math.round(code_y) + 10);
                    returnCodingInfoJsonObject.put("code_y_mm", code_y);
                    returnCodingInfoJsonObject.put("code_length", code_length);
                    returnCodingInfoJsonObject.put("code_width", code_width);
                    returnCodingInfoJsonObject.put("code_height", code_height);
                    returnCodingInfoJsonObject.put("code_rotation_angle", code_rotation_angle);
                    returnCodingInfoJsonObject.put("qr_code", graph_code_content);
                    returnCodingInfoJsonObject.put("plain_code_content", plain_code_content);
                    returnPalletInfos.add(returnCodingInfoJsonObject);
                }
                return returnPalletInfos;
            } else {
                msg = "codingStatus = [" + codingStatus + "]";
                return null;
            }
        }
        return null;
    }

    /**
     * 打码信息code_info属性--虚拟钢板
     *
     * @param virtualPalletNo  虚拟托盘编号
     * @param casing_model     套料图型号
     * @param sort_number      工件序号
     * @param origin_position  钢板坐标原点位置
     * @param station_type     工位类型
     * @param steel_length     钢板长度
     * @param steel_width      钢板宽度
     * @param x_offset         X偏移量
     * @param is_virtual_steel 是否虚拟钢板(1是，0否)
     * @return JSONObject
     */
    public List<LinkedHashMap> getVirtualCodeInfo(String virtualPalletNo, String casing_model, Integer sort_number, int origin_position,
                                                  Integer station_type, double steel_length, double steel_width, double x_offset,
                                                  Integer is_virtual_steel, Station thirdLayerStation) {
        Integer virtualPalletStopMode = thirdLayerStation.getVirtualPalletStopMode();
        List<LinkedHashMap> returnPalletInfos = new ArrayList<LinkedHashMap>();
        String msg = "";
        //如果入参中是否虚拟钢板为1是，为虚拟钢板分拣
        if (is_virtual_steel == 1) {
            VirtualPalletParts virtualPalletParts =
                    virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(virtualPalletNo, sort_number);
            if (virtualPalletParts == null) {
                msg = "未获取到virtualPalletParts";
                return null;
            }
            StandardParts standardParts = standardPartsService.findByField("part_model",
                    virtualPalletParts.getPart_model());
            if (standardParts == null) {
                msg = "未获取到standardParts";
                return null;
            }
            int codingStatus = standardParts.getCoding_status();
            if (codingStatus == -1) {
                //如果打码位置配置状态为-1无需配置，返回null
                return null;
            } else if (codingStatus == 2) {
                //如果打码位置配置状态为2配置成功
                List<Map<String, Object>> codingInfoMapList =
                        standardPartCodingsService.getByVirtualPalletIdAndSortNumber(virtualPalletNo, sort_number);
                if (codingInfoMapList == null || codingInfoMapList.size() == 0) {
                    //如果数据不存在，则无需进行打码，返回null
                    msg = "未获取到codingInfoMapList";
                    return null;
                }
                for (Map<String, Object> codingInfoMap : codingInfoMapList) {
                    String graph_code_content = StringUtils.getStringValue(codingInfoMap.get("graph_code_content"));
                    String plain_code_content = StringUtils.getStringValue(codingInfoMap.get("plain_code_content"));
                    if (StringUtils.isEmpty(graph_code_content) && StringUtils.isEmpty(plain_code_content)) {
                        //如果数据不存在，则无需进行打码，返回null
                        msg = "打码内容为空";
                        return null;
                    }
                    String codingForm = stationService.getParam("coding_form");
                    if ("2".equals(codingForm)) {
                        if (StringUtils.isEmpty(plain_code_content)) {
                            //如果数据不存在，则无需进行打码，返回null
                            msg = "打码内容明码为空";
                            return null;
                        }
                    } else {
                        if (StringUtils.isEmpty(graph_code_content)) {
                            //如果数据不存在，则无需进行打码，返回null
                            msg = "打码内容二维码或条形码为空";
                            return null;
                        }
                    }

                    double code_x = StringUtils.getDoubleValue(codingInfoMap.get("code_x_part"));
                    double code_y = StringUtils.getDoubleValue(codingInfoMap.get("code_y_part"));

                    double left_top_x = StringUtils.getDoubleValue(codingInfoMap.get("left_top_x"));
                    double left_top_y = StringUtils.getDoubleValue(codingInfoMap.get("left_top_y"));
                    double codeSteelX = left_top_x + code_x;
                    double codeSteelY = left_top_y + code_y;
                    double[] codeSteelArray = coordConvert(codeSteelX, codeSteelY, steel_length, steel_width,
                            origin_position, x_offset, virtualPalletStopMode);
                    double code_steel_x = codeSteelArray[0];
                    double code_steel_y = codeSteelArray[1];

                    double code_length = StringUtils.getDoubleValue(codingInfoMap.get("length"));
                    double code_width = StringUtils.getDoubleValue(codingInfoMap.get("width"));
                    double code_height = StringUtils.getDoubleValue(codingInfoMap.get("part_thickness"));
                    double code_rotation_angle = StringUtils.getDoubleValue(codingInfoMap.get("rotation_angle"));
                    //    String qr_code = StringUtils.getStringValue(codingInfoMap.get("graph_code_content"));

                    //    if ("2".equals(codingForm)) {
                    //        qr_code = StringUtils.getStringValue(codingInfoMap.get("plain_code_content"));
                    //    }

                    LinkedHashMap returnCodingInfoJsonObject = new LinkedHashMap();
                    returnCodingInfoJsonObject.put("code_steel_x_px", 0);
                    returnCodingInfoJsonObject.put("code_steel_x_mm", code_steel_x);
                    returnCodingInfoJsonObject.put("code_steel_y_px", 0);
                    returnCodingInfoJsonObject.put("code_steel_y_mm", code_steel_y);
                    returnCodingInfoJsonObject.put("code_x_px", Math.round(code_x) + 10);
                    returnCodingInfoJsonObject.put("code_x_mm", code_x);
                    returnCodingInfoJsonObject.put("code_y_px", Math.round(code_y) + 10);
                    returnCodingInfoJsonObject.put("code_y_mm", code_y);
                    returnCodingInfoJsonObject.put("code_length", code_length);
                    returnCodingInfoJsonObject.put("code_width", code_width);
                    returnCodingInfoJsonObject.put("code_height", code_height);
                    returnCodingInfoJsonObject.put("code_rotation_angle", code_rotation_angle);
                    returnCodingInfoJsonObject.put("qr_code", graph_code_content);
                    returnCodingInfoJsonObject.put("plain_code_content", plain_code_content);
                    returnPalletInfos.add(returnCodingInfoJsonObject);
                }
                return returnPalletInfos;
            } else {
                msg = "codingStatus = [" + codingStatus + "]";
                return null;
            }
        }
        return null;
    }

    /**
     * 将基于钢板左上角的坐标转换成钢板其他坐标系的坐标
     *
     * @param x_coord         X坐标
     * @param y_coord         Y坐标
     * @param steel_length    钢板长度
     * @param steel_width     钢板宽度
     * @param origin_position 工位坐标原点位置
     * @param x_offset        X偏移量（只有撞线停时有值）
     * @return double[]  double[0](x坐标)，double[1](y坐标)
     */
    public double[] coordConvert(double x_coord, double y_coord, double steel_length, double steel_width,
                                 int origin_position, double x_offset, Integer virtual_pallet_stop_mode) {
        double[] returnDouble = new double[2];
        //如果入参码盘工位虚拟托盘停靠方式为1（固定距离停）或2（左撞线停）：
        if (virtual_pallet_stop_mode == null || virtual_pallet_stop_mode == 0 || virtual_pallet_stop_mode == 1 || virtual_pallet_stop_mode == 2) {
            if (origin_position == 4) { //4中心点
                returnDouble[0] = x_coord - steel_length / 2 + x_offset;
                returnDouble[1] = y_coord - steel_width / 2;
            } else if (origin_position == 1) { //1左下角
                returnDouble[0] = x_coord - x_offset;
                returnDouble[1] = steel_width - y_coord;
            } else if (origin_position == 2) {//2右上角
                returnDouble[0] = steel_length - x_coord + x_offset;
                returnDouble[1] = y_coord;
            } else if (origin_position == 3) { //3右下角
                returnDouble[0] = steel_length - x_coord + x_offset;
                returnDouble[1] = steel_width - y_coord;
            } else if (origin_position == 5) { //5左中
                returnDouble[0] = x_coord - x_offset;
                returnDouble[1] = y_coord - steel_width / 2;
            } else if (origin_position == 6) { //6右中
                returnDouble[0] = steel_length - x_coord - x_offset;
                returnDouble[1] = y_coord - steel_width / 2;
            } else {//左上角
                returnDouble[0] = x_coord - x_offset;
                returnDouble[1] = y_coord;
            }
        } else { // 如果入参码盘工位虚拟托盘停靠方式为1（固定距离停）或3（右撞线停）：
            if (origin_position == 4) { //4中心点
                returnDouble[0] = x_coord - steel_length / 2 + x_offset;
                returnDouble[1] = y_coord - steel_width / 2;
            } else if (origin_position == 1) { //1左下角
                returnDouble[0] = x_coord + x_offset;
                returnDouble[1] = steel_width - y_coord;
            } else if (origin_position == 2) {//2右上角
                returnDouble[0] = steel_length - x_coord - x_offset;
                returnDouble[1] = y_coord;
            } else if (origin_position == 3) { //3右下角
                returnDouble[0] = steel_length - x_coord - x_offset;
                returnDouble[1] = steel_width - y_coord;
            } else if (origin_position == 5) { //5左中
                returnDouble[0] = x_coord - x_offset;
                returnDouble[1] = y_coord - steel_width / 2;
            } else if (origin_position == 6) { //6右中
                returnDouble[0] = steel_length - x_coord - x_offset;
                returnDouble[1] = y_coord - steel_width / 2;
            } else {
                returnDouble[0] = x_coord + x_offset;
                returnDouble[1] = y_coord;
            }
        }
        return returnDouble;
    }


    /**
     * 将基于任意坐标系的坐标转换成钢板任意坐标系的坐标
     *
     * @param x_coord
     * @param y_coord
     * @param steel_length
     * @param steel_width
     * @param origin_position
     * @param vision_origin_position
     * @return
     */
    public double[] coordAnyPositionToAnyPosition(double x_coord, double y_coord, double steel_length, double steel_width,
                                                  int origin_position, int vision_origin_position, double x_offset, Integer virtual_pallet_stop_mode) {
        double[] returnDouble = new double[2];
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //(1)如果入参“工位坐标原点位置”与入参“视觉坐标原点位置”相同。将入参“X坐标”、“Y坐标”组装到数组中返回。
        if (origin_position == vision_origin_position) {
            returnDouble[0] = x_coord;
            returnDouble[1] = y_coord;
            return returnDouble;
        }

        //(2)如果“视觉坐标原点位置”为左上角。调用“任意角度转左上角”。
        returnDouble = coordAnyPositionToLeftTop(x_coord, y_coord, steel_length, steel_width, origin_position);
        if (vision_origin_position == 0) {
            return returnDouble;
        } else {
            //先把“工位坐标原点位置”转换成左上角
            double x = returnDouble[0];
            double y = returnDouble[1];
            returnDouble = coordConvert(x, y, steel_length, steel_width, vision_origin_position, x_offset, virtual_pallet_stop_mode);
        }
        // else if (origin_position == 0) {
        //     //(3)如果“工位坐标原点位置”是左上角。如果入参“工位坐标原点位置”为左上角并且入参“视觉坐标原点位置”为右上角。调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”，其中入参X偏移量为0。
        //     double[] doubles = coordConvert(x_coord, y_coord, steel_length, steel_width, vision_origin_position, x_offset, virtual_pallet_stop_mode);
        //     return doubles;
        // }

        return returnDouble;
    }

    /**
     * 任意角度转左上角
     *
     * @param x_coord
     * @param y_coord
     * @param steel_length
     * @param steel_width
     * @param origin_position
     * @return
     */
    public double[] coordAnyPositionToLeftTop(double x_coord, double y_coord, double steel_length, double steel_width,
                                              int origin_position) {
        double[] returnDouble = new double[2];

        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<>();
        //(1)如果“工位坐标原点位置”是右上角。
        if (origin_position == 0) {//左上角
            // X坐标 = 入参X坐标。
            // Y坐标 = 入参Y坐标。
            x_coord = x_coord;
            y_coord = y_coord;
        } else if (origin_position == 1) {//左下角
            // X坐标 = 入参X坐标。
            // Y坐标 = 钢板宽度 - 入参Y坐标。
            x_coord = x_coord;
            y_coord = steel_width - y_coord;
        } else if (origin_position == 2) {//右上角
            //X坐标 = 钢板长度 - 入参X坐标。
            //Y坐标 = 入参Y坐标。
            x_coord = steel_length - x_coord;
            y_coord = y_coord;

        } else if (origin_position == 3) {//右下角
            // X坐标 = 钢板长度 - 入参X坐标。
            // Y坐标 = 钢板宽度 - 入参Y坐标。
            x_coord = steel_length - x_coord;
            y_coord = steel_width - y_coord;

        } else if (origin_position == 4) {//中心点
            // X坐标 = 钢板长度 / 2 + 入参X坐标。
            // Y坐标 = 钢板宽度 / 2 + 入参Y坐标。
            x_coord = steel_length / 2 + x_coord;
            y_coord = steel_width / 2 + y_coord;

        } else if (origin_position == 5) {//左中
            // X坐标 = 入参X坐标。
            // Y坐标 = 钢板宽度 / 2 + 入参Y坐标
            x_coord = x_coord;
            y_coord = steel_width / 2 + y_coord;

        } else {//右中
            // X坐标 = 钢板长度 - 入参X坐标。
            // Y坐标 = 钢板宽度 / 2 + 入参Y坐标。
            x_coord = steel_length - x_coord;
            y_coord = steel_width / 2 + y_coord;
        }
        returnDouble[0] = x_coord;
        returnDouble[1] = y_coord;
        return returnDouble;


    }


    /**
     * 坐标转换至左上角
     * 0左上角 1左下角 2右上角 3右下角 4中心点 5左中 6右中
     *
     * @param x_coord         X坐标
     * @param y_coord         Y坐标
     * @param steel_length    钢板长度
     * @param steel_width     钢板宽度
     * @param origin_position 工位坐标原点位置
     * @return double[]  double[0](x坐标)，double[1](y坐标)
     */
    public double[] coordConvert2(double x_coord, double y_coord, double steel_length, double steel_width,
                                  int origin_position) {
        double[] returnDouble = new double[2];
        if (origin_position == 4) { //4中心点
            returnDouble[0] = x_coord + steel_length / 2;
            returnDouble[1] = y_coord + steel_width / 2;
        } else if (origin_position == 1) { //1左下角
            returnDouble[0] = x_coord;
            returnDouble[1] = steel_width - y_coord;
        } else if (origin_position == 2) { //2右上角
            returnDouble[0] = steel_length - x_coord;
            returnDouble[1] = y_coord;
        } else if (origin_position == 3) { //3右下角
            returnDouble[0] = steel_length - x_coord;
            returnDouble[1] = steel_width - y_coord;
        } else if (origin_position == 5) { //5左中
            returnDouble[0] = x_coord;
            returnDouble[1] = steel_width / 2 + y_coord;
        } else if (origin_position == 6) { //6右中
            returnDouble[0] = steel_length - x_coord;
            returnDouble[1] = steel_width / 2 + y_coord;
        } else {
            returnDouble[0] = x_coord;
            returnDouble[1] = y_coord;
        }
        return returnDouble;
    }

    /**
     * 拷贝图片
     *
     * @param image_path
     * @param sharePath
     * @param fileName
     */
    public boolean copeImageFile(String image_path, String sharePath, String fileName) {
        boolean flag = true;
        try {
            if (org.apache.commons.lang3.StringUtils.isNotEmpty(image_path)) {// 判断图片路径是否为空
                if (!sharePath.endsWith("\\")) {
                    sharePath = sharePath + "\\";
                }
                File fileSouce = new File(image_path);
                if (fileSouce.exists()) {// 判断源文件是否存在
                    File fileAimsPath = new File(sharePath);
                    if (!fileAimsPath.exists()) {// 判断目标文件路径是否存在，如果不存在创建目标文件路径
                        fileAimsPath.mkdirs();
                    }
                    File fileAims = new File(sharePath + fileName);
                    flag = FileUtil.customBufferBufferedStreamCopy(fileSouce, fileAims);// 从源文件拷贝到目标文件
                } else {
                    flag = false;
                }
            } else {
                flag = false;
            }
        } catch (Exception e) {
            e.printStackTrace();
            flag = false;
        }
        return flag;
    }

    /**
     * 给共享位置写入文件
     *
     * @param sharePath
     * @param fileName
     * @param writeJson
     */
    public boolean writFile(String sharePath, String fileName, JSONObject writeJson) {
        boolean isSuccess = true;
        try {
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
            return file.exists();
        } catch (IOException e) {
            isSuccess = false;
        }
        return isSuccess;
    }

    /**
     * 获取抓取虚拟钢板工件的三级工位
     *
     * @param virtualPalletParts 虚拟托盘工件实体
     * @param leftXCoord         工件左上角最左侧的X坐标
     * @param rightXCoord        工件右上角最右侧的X坐标（工件左上角+工件长度）
     * @return 三级工位实体
     */
    public Station getStation3OfVirtualPart(VirtualPalletParts virtualPalletParts, double leftXCoord, double rightXCoord) {
        //（1）声明变量Stations station,表示当前工件由哪个三级工位分拣。
        Station station = null;
        String station_no2 = virtualPalletParts.getStation_no2();
        Station stationLv2 = casingPartCodingsService.getStationByNo(station_no2);
        Integer virtualPalletStopMode1 = stationLv2.getVirtualPalletStopMode();
        //（2）获取三级工位信息。
        // 根据二级码盘工位作为parent_id调用“调取缓存数据通用方法”接口中的
        // getStation3sByParentId方法获得三级工位实体列表。

        List<Station> thirdStationsd = casingPartCodingsService.getStation3sByParentId(station_no2);
        if (thirdStationsd.isEmpty()) {
            return null;
        }
        //（3）如果入参虚拟托盘工件实体中的
        // “抓取工件类型”为2（双抓），
        // 将第（2）步中“是否双桁架”为true的工位实体赋值给station变量。
        // 判断station变量是否为空，如果为空返回null。如果不为空返回station变量。
        int grab_type = virtualPalletParts.getGrab_type();
        if (grab_type == 2) {
            for (int i = 0; i < thirdStationsd.size(); i++) {
                Station stationTemp = thirdStationsd.get(i);
                boolean isDoubleTruss = stationTemp.getIsDoubleTruss();
                if (isDoubleTruss) {
                    station = stationTemp;
                }
            }
            return station;
        }


        //（4）执行到此处为单抓，处理以下逻辑：
        //①　获取基于工件左上角的抓取点位置坐标。
        double left_top_x = virtualPalletParts.getLeft_top_x();
        double left_top_y = virtualPalletParts.getLeft_top_y();

        //②　获取“工位坐标原点位置”。从第（2）步中取用“工位坐标原点位置”。
        Station station1 = thirdStationsd.get(0);
        Station stationByNo = casingPartCodingsService.getStationByNo(station1.getStationNoL1());
        int originPosition = stationByNo.getOriginPosition();
        //③　获取钢板长宽。
        // 根据入参虚拟托盘工件实体中的虚拟托盘位置编号从“托盘位置配置表”、“托盘类型配置表”中获取当前虚拟托盘长宽。
        String pallet_position_no = virtualPalletParts.getPallet_position_no();
        PalletPosition palletPosition = palletPositionService.findByField("pallet_position_no", pallet_position_no);
        String pallet_type_id = palletPosition.getPallet_type_id();
        PalletType palletType = palletTypeService.findByID(pallet_type_id);
        Double length = palletType.getLength();
        Double width = palletType.getWidth();
        //④　获取X偏移量
        //A.如果虚拟钢板停靠方式为2（撞线停），
        int virtualPalletStopMode = stationByNo.getVirtualPalletStopMode();
        double xOffset = 0.0;
        // 获取第（3）步得到的工件列表中工件左上角最左侧的X坐标和工件右上角最右侧的X坐标（工件左上角+工件长度）。
        if (virtualPalletStopMode == 2) {
            if ("015".contains(StringUtils.getStringValue(originPosition))) {
                //左侧
                // 如果工位原点坐标在左侧，
                // X偏移量为工件左上角最左侧的X坐标。
                xOffset = leftXCoord;
            }

            if ("236".contains(StringUtils.getStringValue(originPosition))) {
                //右侧
                // 如果工位原点坐标在右侧，X偏移量为虚拟钢板长-工件右上角最右侧的X坐标（工件左上角+工件长度）。
                xOffset = rightXCoord;
            }

        }


        //B.获取当前工件基于工位原点的X、Y坐标。
        // 调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法获取工件抓取点X、Y坐标的数组。
        double[] doubles = coordConvert(left_top_x, left_top_y, length, width, originPosition, xOffset, virtualPalletStopMode1);
        //（5）获取抓取工件的三级码盘工位。
        // 遍历第（1）步获取的三级工位列表，如果“是否双桁架”为true，处理下一个工位。
        // “当前工件基于工位原点的X坐标”在[端拾器中心点可达左侧x坐标，端拾器中心点可达右侧x坐标）范围内并且
        // “当前工件基于工位原点的Y坐标”在[端拾器中心点可达上方y坐标，端拾器中心点可达下方y坐标）范围内
        // ，将工位实体赋值给station变量，返回当前station变量。
        for (int i = 0; i < thirdStationsd.size(); i++) {
            Station station2 = thirdStationsd.get(i);
            boolean isDoubleTruss = station2.getIsDoubleTruss();
            if (isDoubleTruss) {
                continue;
            }
            double centerReachLeft = station2.getCenterReachLeft();
            double centerReachRight = station2.getCenterReachRight();
            double centerReachTop = station2.getCenterReachTop();
            double centerReachBottom = station2.getCenterReachBottom();

            if (centerReachLeft <= doubles[0] && doubles[0] < centerReachRight && centerReachTop <= doubles[1] && doubles[1] <= centerReachBottom) {
                station = station2;
            }
        }
        if (station != null) {
            return station;
        } else {
            //TODO  记录日志
            return null;
        }
        //如果没有符合条件（所有三级工位范围都不包含当前工件基于工位原点的X、Y坐标）的三级工位，记录错误日志，直接返回null
    }

    /**
     * 接收视觉系统请求工件信息的数据接口
     *
     * @param jsonObject
     * @param atomicReference
     * @param keyFieldsMap
     */
    public Map<String,Object> visionRequestGetPart(JSONObject jsonObject, String fileName, AtomicReference<String> atomicReference, LinkedHashMap<String, Object> keyFieldsMap, Map<String, Object> temMap) throws Exception {
        String visionInterfaceType = stationService.getParam("vision_interface_type");
        Map<String,Object> returnMap = new HashMap<>();
        long reciveTime = (long) temMap.get("time");
        Date reciveDate = new Date(reciveTime);
        String request_log_id = jsonObject.getString("request_log_id");


        //如果不是HTTP交互
        if(!"1".equals(visionInterfaceType)) {
            keyFieldsMap.put("vision_interface_type","共享文件夹");
        }else {
            keyFieldsMap.put("vision_interface_type","HTTP");
        }


        String logStationNo = "XTJK";
        String jsonObjectString = JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue);
        String request_id = jsonObject.getString("request_id");
        keyFieldsMap.put("REQUEST_ID", request_log_id);
        String station = jsonObject.getString("station");
        String robot_station = jsonObject.getString("robot_station");
        long request_file_time = jsonObject.getLong("request_file_time");
        SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        keyFieldsMap.put("RECEIVE_FILE_TIME", sdfTemp.format(request_file_time));
        String logMsg = "从视觉子系统接收【请求工件信息】接收成功，正在组装ReturnPart报文返回视觉";

        Station stationLevel3 = null;

        //获取logstation----start
        if (StringUtils.isNotEmpty(robot_station)) {
            stationLevel3 = stationService.getStationByNo(robot_station);
            if (stationLevel3 != null) {
                logStationNo = stationLevel3.getStationNoL1();
            } else {
                if (StringUtils.isNotEmpty(station)) {
                    //如果三级工位为空，调用获取太重带有下划线的工位编号方法
                    String tzRobotStationNo = stationService.getTzRobotStationNo(station, robot_station);
                    stationLevel3 = stationService.getStationByNo(tzRobotStationNo);
                    if (stationLevel3 != null) {
                        logStationNo = stationLevel3.getStationNoL1();
                    }
                }
            }
        } else {
            if (StringUtils.isNotEmpty(station)) {
                Station stationLevel2 = stationService.getStationByNo(station);
                if (stationLevel2 != null) {
                    logStationNo = stationLevel2.getStationNoL1();
                }
            }
        }
        //获取logstation----end


        if (StringUtils.isEmpty(robot_station)) {
            logMsg = "从视觉子系统接收【请求工件信息】三级工位编号（robot_station）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        stationLevel3 = stationService.getStationByNo(robot_station);
        if (stationLevel3 == null) {
            //如果三级工位为空，调用获取太重带有下划线的工位编号方法
            String tzRobotStationNo = stationService.getTzRobotStationNo(station, robot_station);
            stationLevel3 = stationService.getStationByNo(tzRobotStationNo);
            if (stationLevel3 == null) {
                logMsg = "从视觉子系统接收【请求工件信息】三级工位编号（robot_station）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            robot_station = tzRobotStationNo;
        }

        // log.info(logService.formatMap("从视觉子系统接收【请求工件信息】开始处理", logStationNo, jsonObjectString, keyFieldsMap));
//        log.info(logService.formatMap("从视觉子系统接收【请求工件信息】接收成功，正在组装ReturnPart报文返回视觉", logStationNo, jsonObjectString, keyFieldsMap));

        String model = jsonObject.getString("model");
        String sort_no = jsonObject.getString("sort_no");
        String steel_no = jsonObject.getString("steel_no");

        JSONObject sendPartJsonObject = new JSONObject();
        sendPartJsonObject.put("sort_station", jsonObject.get("station"));
        sendPartJsonObject.put("station_sn", jsonObject.get("station_sn"));
        sendPartJsonObject.put("task_no", jsonObject.get("steel_no"));
        sendPartJsonObject.put("casing_model", jsonObject.get("model"));
        sendPartJsonObject.put("sort_number", jsonObject.get("sort_no"));
        sendPartJsonObject.put("robot_station", jsonObject.get("robot_station"));
        sendPartJsonObject.put("request_log_id", request_log_id);
        sendPartJsonObject.put("request_file_time", request_file_time);
        sendPartJsonObject.put("robot_station", robot_station);

        //监控中心关键字map
        atomicReference.set(logStationNo);
        // keyFieldsMap.put("REQUEST_ID",id);
        keyFieldsMap.put("TASK_NO", steel_no);
        keyFieldsMap.put("STATION_NO2", station);
        keyFieldsMap.put("STATION_NO3", robot_station);
        keyFieldsMap.put("SORT_NUMBER", sort_no);
        keyFieldsMap.put("FILE", fileName);
        keyFieldsMap.put("CASING_MODEL", model);


        //    （1）验证“工位编号”是否为空。如果为空，则提示“向视觉子系统发送【工件信息】工位编号（sort_station）不能为空”。

        //非空校验
        if (station == null || station.equals("")) {
            logMsg = "从视觉子系统接收【请求工件信息】二级工位编号（station）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        //（2）根据工位编号（二级工位），调用“调取缓存数据通用方法”接口中的getStationByNo方法，从缓存中获取二级工位信息。
        Station stationByNo = casingPartService.getStationByNo(station);
        //    （3）验证“工位编号”是否存在。在第（2）步中如果不存在，则提示“向视觉子系统发送【工件信息】工位编号（sort_station）不存在”。
        if (stationByNo == null) {
            logMsg = "从视觉子系统接收【请求工件信息】二级工位编号（station）不存在";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        logStationNo = stationByNo.getStationNoL1();
        keyFieldsMap.put("STATION_NO2", stationByNo.getStationNo() + ", " + stationByNo.getStationShortName());
        atomicReference.set(logStationNo);

        if (stationLevel3 != null) {
            keyFieldsMap.put("STATION_NO3", stationLevel3.getStationNo() + ", " + stationLevel3.getStationShortName());
        }

        if (StringUtils.isEmpty(model)) {
            logMsg = "从视觉子系统接收【请求工件信息】套料图型号（model）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (StringUtils.isEmpty(sort_no)) {
            logMsg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        if (StringUtils.isEmpty(steel_no)) {
            logMsg = "从视觉子系统接收【请求工件信息】任务编号（steel_no）不能为空";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }

        if (StringUtils.isEmpty(request_id)) {
            // String str = jsonObject.get("steel_no") + ", " + jsonObject.get("sort_no");
            String requestId = StringUtils.getRequestId(stationLevel3, steel_no, Integer.parseInt(sort_no), "");
            sendPartJsonObject.put("id", requestId);
            keyFieldsMap.put("REQUEST_ID", request_log_id);
        }

        boolean isSortingType = stationByNo.getIsSortingType();
        if (isSortingType) {
            Tasks task = receiveTaskService.findByID(steel_no);
            if (task == null) {
                logMsg = "从视觉子系统接收【请求工件信息】任务编号（steel_no）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            /*if(task.getTask_status() !=1 ){
                logMsg = "从视觉子系统接收【请求工件信息】任务编号（steel_no）不是正在执行中的任务";
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString, keyFieldsMap));
                return;
            }*/
            Casings casing = casingService.findByID(model);
            if (casing == null) {
                logMsg = "从视觉子系统接收【请求工件信息】套料图型号（model）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }

            try {
                int sortNo = Integer.parseInt(sort_no);
                CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(model, sortNo);
                if (casingPart == null) {
                    logMsg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）不存在";
                    returnMap.put("response_result","3");
                    returnMap.put("response_data",logMsg);
                    log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                    return returnMap;
                }
                keyFieldsMap.put("PART_MODEL", casingPart.getPart_model());

            } catch (NumberFormatException e) {
                e.printStackTrace();
                logMsg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）数据类型错误";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }

            //验证预分配实时表中是否有数据
            /*PalletPreAllocatePartRealtimes byParams = palletPreAllocatePartRealtimesService.findByParams(steel_no, sort_no, null);
            if (byParams == null) {
                log.error(logService.formatMap("从视觉子系统接收【请求工件信息】未获取到托盘预分配实时数据信息", stationByNo.getStationNoL1(), JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), null));
                return;
            }*/

        }
        boolean isStackType = stationByNo.getIsStackType();
        if (isStackType) {
            VirtualPallets task = virtualPalletsService.findByID(steel_no);
            if (task == null) {
                logMsg = "从视觉子系统接收【请求工件信息】任务编号（steel_no）不存在";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }
            /*if(task.getStatus() !=5 ){
                logMsg = "从视觉子系统接收【请求工件信息】任务编号（steel_no）不是正在执行中的任务";
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString, keyFieldsMap));
                return;
            }*/
            keyFieldsMap.put("TASK_NO", task.getTask_no());
            if (!stationByNo.getIsRobotLineType()) {
                keyFieldsMap.put("VIRTUAL_STEEL_NO", steel_no);
                keyFieldsMap.put("VIRTUAL_STEEL_PALLET_NO", sort_no);
            }
         /*   task = virtualPalletsService.findByID(model);
            if (task == null) {
                logMsg = "从视觉子系统接收【请求工件信息】套料图型号（model）不存在";
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString, keyFieldsMap));
                return;
            }*/
            try {
                int sortNo = Integer.parseInt(sort_no);
                VirtualPalletParts virtualPalletParts = virtualPalletPartsService.getByVirtualPalletIdAndNewSortNumber(steel_no, sortNo);
                /*if (virtualPalletParts == null) {
                    logMsg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）不存在";
                    log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString, keyFieldsMap));
                    return;
                }*/
                if (virtualPalletParts != null) {
                    int sort_number = virtualPalletParts.getSort_number();
                    sort_no = String.valueOf(sort_number);
                    steel_no = virtualPalletParts.getTask_no();
                    keyFieldsMap.put("SORT_NUMBER", sort_number);
                    keyFieldsMap.put("PART_MODEL", virtualPalletParts.getPart_model());
                }
            } catch (NumberFormatException e) {
                e.printStackTrace();
                logMsg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）数据类型错误";
                returnMap.put("response_result","3");
                returnMap.put("response_data",logMsg);
                log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
                return returnMap;
            }


        }

     /*   boolean isVirtualSteel = stationByNo.getIsVirtualSteel();
        String sql = "";
        if(isVirtualSteel){
            sql = "SELECT 1 FROM virtual_pallet_parts WHERE station_no3 = '" + robot_station + "' AND new_sort_number = " + sort_no;
        }else{
            sql = "SELECT 1 FROM pallet_pre_allocate_part_realtimes WHERE sort_station = '" + robot_station + "' AND sort_number = " + sort_no;
        }
        List<Map<String, Object>> mapList =  virtualPalletPartsService.findListBySql(sql, null);
        if(mapList.isEmpty()){
            logMsg = "从视觉子系统接收【请求工件信息】工件序号（sort_no）在三级工位（robot_station）下不存在";
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString, keyFieldsMap));
            return;
        }*/
        //正确性校验
        if (stationLevel3.getStatus() == 0) {
            logMsg = "从视觉子系统接收【请求工件信息】三级工位编号（robot_station）已禁用";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }


        //    （4）验证返回工件信息方式是否正确。如果第（2）步中获取的“返回工件信息方式”为2（分拣主动发送工件），则提示“向视觉子系统发送【工件信息】返回工件信息方式配置错误”。
        int returnPartInfoType = stationByNo.getReturnPartInfoType();
        if (returnPartInfoType == 2) {
            logMsg = "从视觉子系统接收【请求工件信息】返回工件信息方式配置错误";
            returnMap.put("response_result","3");
            returnMap.put("response_data",logMsg);
            log.error(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
            return returnMap;
        }
        returnMap.put("response_result","0");
        returnMap.put("response_data",logMsg);
        log.info(logService.formatMap(logMsg, logStationNo, jsonObjectString+JSONObject.toJSONString(returnMap), keyFieldsMap));
        //    调用“返回钢板的工件信息（发送一个工件）”方法。
        //一个三级工位有多个get时，顺序执行get
        try {
            // iicpLock.stationLock(station);
            //从redis中获取“工件信息”。key为“iicpWeb:{入参的“二级工位编号”}:returnPartInfo:{入参的“三级工位编号”}:{入参“钢板编号”}:{入参“工件序号”}”
            String key = "iicpWeb:" + station + ":returnPartInfo:" + robot_station +":"+steel_no+ ":" + sort_no;
            Map<Object,Object> map = redisService.hmget(key);
            //如果获取的“工件信息”不为空，从redis中取出相关参数，直接调用发送器，结束处理。
            if(map.size()>0){
                String visionShareFolder = (String) map.get("visionShareFolder");
                fileName=(String) map.get("fileName");
                JSONObject returnPartJsonObject = (JSONObject)map.get("returnPartJsonObject");
                String imagePath = (String) map.get("imagePath");
                String task_no = steel_no;
                keyFieldsMap = (LinkedHashMap<String, Object>)map.get("keyFieldsMap");
                Station thirdLayerStation = stationService.getStationByNo(robot_station);
                String visionSenderName = thirdLayerStation.getReturnPartBeanName();
                if (StringUtils.isNotEmpty(visionSenderName)) {
                    DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdLayerStation.getReturnPartBeanName(), ReturnPartVisionSenderService.class)
                            .send(thirdLayerStation, visionShareFolder, fileName, returnPartJsonObject, task_no, keyFieldsMap);
                }else{
                    DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(thirdLayerStation.getReturnPartBeanName(), ReturnPartVisionSenderService.class)
                            .send(thirdLayerStation, visionShareFolder, fileName, returnPartJsonObject, imagePath, task_no, keyFieldsMap);

                }
                if (!"1".equals(visionInterfaceType)){
                    String[] rootSplit = visionShareFolder.split("\\\\");
                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";
                    DefaultVisionSenderService.isCanInterviewMap.remove(rootPath);
                }
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】--已经返回过工件信息，从redis读取缓存数据进行返回工件信息,不进入steelWorkpieceDataInterface方法重新获取getPart的组织数据", thirdLayerStation.getStationNoL1(), JSON.toJSONString(returnPartJsonObject, SerializerFeature.WriteMapNullValue), null));
            }else{

                String newFileName = fileName;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        int status = steelWorkpieceDataInterface(sendPartJsonObject, reciveDate, newFileName);
                    }
                }).start();


            }
        } catch (Exception e) {
            throw e;
        } finally {
            //  iicpLock.unStationLock(station);
        }

        return returnMap;
    }


    /**
     * 获取X偏移量
     *
     * @param virtualPallerNo 虚拟托盘编号（虚拟托盘基础信息表ID）
     * @param station2        停靠位实体
     * @param steelLength     钢板长度
     * @return
     */
    public double getXOffest(String virtualPallerNo, Station station2, double steelLength) {
        double offsetX = 0d;
        // ①　获取入参二级工位实体中“码盘工位虚拟托盘停靠方式”。
        Integer virtualPalletStopMode = station2.getVirtualPalletStopMode();//码盘工位虚拟托盘停靠方式

        // 获取X偏移量。
        //如果“码盘工位虚拟托盘停靠方式”为空或为1（固定距离停），X偏移量为0。
        if (null == virtualPalletStopMode || virtualPalletStopMode == 0 || virtualPalletStopMode == 1) {
            return offsetX;
        }

        //获得工件左上角最左侧的X坐标和工件右上角最右侧的X坐标
        Double minLeftX = 999999d;
        Double maxRightX = 0d;
        List<Map<String, Object>> virtualPalletPartMapList = virtualPalletPartsService.getByVirtualPalletId(virtualPallerNo);
        if (virtualPalletPartMapList != null && virtualPalletPartMapList.size() > 0) {
            for (Map<String, Object> map : virtualPalletPartMapList) {
                Double leftTopX = StringUtils.getDoubleValue(map.get("left_top_x"));
                Double partLenght = StringUtils.getDoubleValue(map.get("part_length"));
                Double rightX = leftTopX + partLenght;
                if (leftTopX.compareTo(minLeftX) < 0) {
                    minLeftX = leftTopX;
                }
                if (maxRightX.compareTo(rightX) < 0) {
                    maxRightX = rightX;
                }
            }
        }

        if (virtualPalletStopMode == 2) {//左撞线停

            offsetX = minLeftX;
        } else if (virtualPalletStopMode == 3) {//右撞线停

            offsetX = steelLength - maxRightX;
        }
        return offsetX;

    }

    /**
     * 判断是否需要更换托盘
     *
     * @param palletPositionNo 托盘位置编号（父托盘）
     * @param station3         三级工位实体
     * @param taskNo           任务编号
     */
    public boolean estimateIsNeedChangePallet(String palletPositionNo, Station station3, String taskNo, Map<String, Object> keyFieldsMap) {
        boolean is_pulling = false;
        String stationNo3 = station3.getStationNo();
        String parentId = station3.getParentId();
        String stationNoL1 = station3.getStationNoL1();
//        Map<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("palletPositionNo", palletPositionNo);
        keyFieldsMap.put("stationNo2", parentId);
        keyFieldsMap.put("taskNo", taskNo);
        log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--开始", stationNoL1, null, keyFieldsMap));

        try {
            //一、获取托盘基础信息实体。根据入参托盘位置编号为托盘位置ID从“托盘基础信息表”中获取托盘基础信息实体。
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionNo);
            String s = null == palletBasic ? "为空" : "";
            log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取托盘基础信息实体" + s, stationNoL1, null, keyFieldsMap));
            //二、获取托盘类型信息。根据实体中托盘类型ID从“托盘类型配置表”中获取托盘类型信息。
            PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
            String s1 = palletType == null ? "为空" : "";
            log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取托盘类型信息实体" + s1, stationNoL1, null, keyFieldsMap));
            //三、如果托盘类型信息中，是否虚拟托盘为是，执行以下逻辑：
            if (palletType.getIs_virtual() == 1) {
                log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果是否虚拟托盘为是", stationNoL1, null, keyFieldsMap));
                //(1)	获取托盘就绪状态。根据入参托盘位置编号从“托盘基础信息表”中获取就绪状态。如果就绪状态是9步进中，直接退出当前逻辑。
                if (palletBasic.getStatus() == 9) {
                    return is_pulling;
                }
                keyFieldsMap.put("palletStatus", palletBasic.getStatus());
                // (2)获取参数“无可用托盘是否跳过工件”。
                // String notPalletIsSort = stationService.getParam("not_pallet_is_sort");
                int skipPartWhenNoPallet = station3.getSkipPartWhenNoPallet();

                log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取参数“无可用托盘是否跳过工件==" + skipPartWhenNoPallet, stationNoL1, null, keyFieldsMap));
                boolean is_exist_no_sort_part = false;//是否存在未分拣的工件
                boolean is_all_change = false;//是否全部需更换
                //    (2)如果“无可用托盘是否跳过工件”为0否，执行以下逻辑：
                if (skipPartWhenNoPallet == 0) {
                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果“无可用托盘是否跳过工件”为0否", stationNoL1, null, keyFieldsMap));
                    //①　更新当前三级工位下的子托盘的状态为5（需更换）。更新“托盘基础信息表”中托盘位置ID为（）
                    String updateSql = "update pallet_basic set status = 5 where pallet_position_id in (select pallet_position_id from station_pallet_relations where  station_id = '" + station3.getStationNo() + "' and is_sub_pallet = 1 and parent_pallet_position_id = '" + palletPositionNo + "')";
                    palletBasicService.batchUpdate(updateSql, null);
                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--更新当前三级工位下的子托盘的状态为5（需更换）", stationNoL1, updateSql, keyFieldsMap));
                    List<Station> stationNo3List = stationService.getStation3sByParentId(parentId);
                    if (station3.getIsDoubleTruss()) {
                        log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果是双抓工位", stationNoL1, null, keyFieldsMap));
                        List<Station> otherDoubleTrusss = new ArrayList<>(); //当前停靠位下除当前三级工位的其他所有双桁架集合
                        for (int i = 0; i < stationNo3List.size(); i++) {
                            Station station = stationNo3List.get(i);
                            if (station.getIsDoubleTruss() && !station.getStationNo().equals(station3.getStationNo())) {
                                otherDoubleTrusss.add(station);
                            }
                        }
                        if (!otherDoubleTrusss.isEmpty()) {
                            log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--当前停靠位下除当前三级工位的其他所有双桁架集合不是空", stationNoL1, null, keyFieldsMap));
                            int num = 0;
                            for (Station otherDoubleTruss : otherDoubleTrusss) {
                                List<Map<String, Object>> partList = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo3(taskNo, otherDoubleTruss.getStationNo());
                                if (partList.isEmpty()) {
                                    String updateSql2 = "update pallet_basic set status = 5 where pallet_position_id in (select pallet_position_id from station_pallet_relations where  station_id = '" + otherDoubleTruss.getStationNo() + "' and is_sub_pallet = 1 and parent_pallet_position_id = '" + palletPositionNo + "')";
                                    palletBasicService.batchUpdate(updateSql2, null);
                                    num++;
                                }
                            }
                            if (otherDoubleTrusss.size() == num) { //当前停靠位下除当前三级工位的其他所有双桁架都没有任务
                                changePalletService.changePallet(palletPositionNo, null, station3.getStationNoL1(), station3, false);
                                log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--当前停靠位下除当前三级工位的其他所有双桁架都没有任务时更换托盘", stationNoL1, null, keyFieldsMap));
                                is_pulling = true;
                                return is_pulling;
                            } else {
                                int num2 = 0;
                                for (Station otherDoubleTruss : otherDoubleTrusss) {
                                    String sql2 = "select 1 from pallet_basic where status = 5 and pallet_position_id in (select pallet_position_id from station_pallet_relations where  station_id = '" + otherDoubleTruss.getStationNo() + "' and is_sub_pallet = 1 and parent_pallet_position_id = '" + palletPositionNo + "')";
                                    List<Map<String, Object>> palletList = palletPreAllocatePartRealtimesService.findListBySql(sql2, null);
                                    if (!palletList.isEmpty()) {
                                        num2++;
                                    }
                                }
                                if (otherDoubleTrusss.size() == num2) { //当前停靠位下除当前三级工位的其他所有双桁架相关联的托盘都是需更换
                                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--当前停靠位下除当前三级工位的其他所有双桁架相关联的托盘都是需更换时更换托盘", stationNoL1, null, keyFieldsMap));
                                    changePalletService.changePallet(palletPositionNo, null, station3.getStationNoL1(), station3, false);
                                    is_pulling = true;
                                    return is_pulling;
                                }

                            }

                        } else {
                            // log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--当前停靠位下除当前三级工位的其他所有双桁架集合是空时更换托盘", stationNoL1, null, keyFieldsMap));
                            // List<Station> stationNo3List1 = stationService.geAllStation3sByParentId(parentId);
                            // int count = 0;
                            // for (int i = 0; i < stationNo3List1.size(); i++) {
                            //     Station station = stationNo3List1.get(i);
                            //     if (station.getIsDoubleTruss()) {
                            //         count++;
                            //     }
                            // }
                            // //如果当前二级工位下有多个三级双抓工位，那么直接更换
                            // if (count > 1) {
                            //     changePalletService.changePallet(palletPositionNo, null, station3.getStationNoL1(), station3, false);
                            //     is_pulling = true;
                            //     return is_pulling;
                            // }
                            Integer pre_qty = palletBasic.getPre_qty();
                            int palletized_qty = palletBasic.getPalletized_qty();
                            if (pre_qty == palletized_qty) {
                                changePalletService.changePallet(palletPositionNo, null, station3.getStationNoL1(), station3, false);
                                is_pulling = true;
                            }
                        }
                    }
                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果不是双抓工位", stationNoL1, null, keyFieldsMap));
                    // ②获取入参三级工位对应二级工位下除入参三级工位外的其他三级工位下无任务子托盘。
                    Set<String> palletneedSet = new HashSet<>();
                    Set<String> palletneedSetHasTask = new HashSet<>();
                    //遍历三级工位列表
                    for (int i = 0; i < stationNo3List.size(); i++) {
                        Station station = stationNo3List.get(i);
                        //如果与入参三级工位相同，剔除
                        if (station.getStationNo().equals(station3.getStationNo())) {
                            continue;
                        }
                        List<Map<String, Object>> mapList = stationPalletRelationService.queryByCondition(station.getStationNo(), 1);
                        // 根据三级工位和停靠位和任务编号从“托盘预分配工件实时表”获取数据，如果有数据，跳出遍历下一个三级工位，
                        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.queryByCondition(station.getStationNo(), station.getParentId(), taskNo);
                        if (palletPreAllocatePartRealtimes.size() > 0) {
                            for (Map<String, Object> mapTemp : mapList) {
                                String pallet_no = mapTemp.get("pallet_no").toString();
                                palletneedSetHasTask.add(pallet_no);
                            }
                            continue;
                        }
                        //// 如果没有数据，首先根据当前三级工位和“是否子托盘”为1（是）从“托盘托盘关系表”"和“托盘基础信息表”联表查询，获取“就绪状态”，
                        for (Map<String, Object> mapTemp : mapList) { // // 如果是“1（已就绪）”，则将托盘编号赋值为当前托盘编号。
                            String pallet_no = mapTemp.get("pallet_no").toString();
                            if (!palletneedSetHasTask.contains(pallet_no)) {
                                palletneedSet.add(pallet_no);
                            }
                        }
                    }

                    //    根据入参托盘位置编号为父托盘位置ID从“托盘位置配置表”中查询子托盘数据，获取所有子托盘的就绪状态。如果数据为空，标记is_all_change = true
                    // List<Map<String, Object>> sonPalletList = palletBasicService.findSonPallet(stationNo3);
                    String sql0 = "select * from pallet_positions where parent_position_id = '" + palletPositionNo + "' and pallet_state = 1";
                    List<Map<String, Object>> sonPalletList = palletBasicService.findListBySql(sql0, null);
                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取所有子托盘的就绪状态", stationNoL1, sql0, keyFieldsMap));
                    if (sonPalletList.isEmpty()) {
                        log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取所有子托盘的就绪状态。如果数据为空", stationNoL1, null, keyFieldsMap));
                        is_all_change = true;
                    } else {
                        log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取所有子托盘的就绪状态。如果数据不为空", stationNoL1, null, keyFieldsMap));
                        int count = 0;
                        //如果数据不为空，遍历子托盘数据列表，如果所有子托盘就绪状态都是5（需更换）”，标记is_all_change = true。
                        //获取入参托盘中除了入参三级工位下的子托盘的所有子托盘
                        String sql2 = "SELECT a.status,a.pallet_no  FROM pallet_basic a LEFT JOIN pallet_positions b ON a.pallet_position_id = b.id" +
                                "  WHERE b.parent_position_id = '" + palletPositionNo + "' and a.pallet_position_id not in (select pallet_position_id from station_pallet_relations where  station_id = '" + station3.getStationNo() + "' and is_sub_pallet = 1 and parent_pallet_position_id = '" + palletPositionNo + "') ";
                        List<Map<String, Object>> palletList = palletBasicService.findListBySql(sql2, null);
                        log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--获取入参托盘中除了入参三级工位下的子托盘的所有子托盘", stationNoL1, sql2, keyFieldsMap));
                        if (!palletList.isEmpty()) {
                            for (int i = 0; i < palletList.size(); i++) {
                                Integer status = StringUtils.getIntegerValue(palletList.get(i).get("status"));
                                if (status == 5) {
                                    count++;
                                }
                                if (palletneedSet.contains(palletList.get(i).get("pallet_no").toString())) {
                                    count++;
                                }
                            }
                            if (count == palletList.size()) {
                                keyFieldsMap.put("is_all_change", is_all_change);
                                is_all_change = true;
                                log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果所有子托盘就绪状态都是5（需更换）", stationNoL1, null, keyFieldsMap));
                            }
                        } else {//TODO:bug8842,由于双桁架工位下面也有两个子托盘，所以查询“除了入参三级工位下的子托盘的所有子托盘”为空，那么其实也表示这个工位下面的所有子托盘都没法用了，所以这里把是否全部需更换变成true
                            keyFieldsMap.put("is_all_change", is_all_change);
                            is_all_change = true;
                            log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果所有子托盘就绪状态都是5（需更换）", stationNoL1, null, keyFieldsMap));
                        }

                        //③　获取入参三级工位对应二级工位下除入参三级工位外的其他三级工位是否还有未分拣工件。

                        //根据入参三级工位实体中的parentID调用“调取缓存数据通用方法”中cloudStations方法获取所有三级工位列表，
                        List<Station> stations = stationService.cloudStations(-3, parentId, null, null);

                        for (Station station : stations) {
                            // 遍历三级工位列表，如果与入参三级工位相同，继续遍历
                            String stationNoL3 = station.getStationNo();
                            if (stationNoL3.equals(stationNo3)) {
                                continue;
                            } else {
                                //根据三级工位编号为工位编号和任务编号从“托盘预分配工件实时表”中获取分拣状态为0（未分拣）和1（分拣中）的工件，如果存在数据，将标志is_exist_no_sort_part改为true，结束循环
                                List<Map<String, Object>> partList = palletPreAllocatePartRealtimesService.findByTaskNoAndStationNo3(taskNo, stationNoL3);
                                if (!partList.isEmpty()) {
                                    keyFieldsMap.put("is_exist_no_sort_part", is_exist_no_sort_part);
                                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--根据三级工位编号为工位编号和任务编号从“托盘预分配工件实时表”中获取分拣状态为0（未分拣）和1（分拣中）的工件，如果存在数据", stationNoL1, null, keyFieldsMap));
                                    is_exist_no_sort_part = true;
                                    break;
                                }
                            }
                        }
                    }

                    //④　如果标志is_all_change（是否全部需更换）为true或标记is_exist_no_sort_part（是否存在未分拣的工件）为false，
                    // 根据入参托盘位置编号为“分配托盘位置编号”从“已请求工件信息（托盘位置）未返回码盘结果表”中获取数据，如果存在数据，
                    // 根据入参托盘位置编号更新为“托盘位置ID”更新“托盘基础信息表”中就绪状态改为5（需更换）。
                    // 如果不存在数据，调用“插入托盘待更换表的公共方法”。
                    log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--标志is_all_change（是否全部需更换）为" + is_all_change + "或标记is_exist_no_sort_part（是否存在未分拣的工件）为" + is_exist_no_sort_part, stationNoL1, null, keyFieldsMap));
                    if (is_all_change || !is_exist_no_sort_part) {
                        List<Map<String, Object>> byPalletPositionNo = gotPositionNotReturnResultService.findByPalletPositionNo(palletPositionNo, null);
                        if (byPalletPositionNo.isEmpty()) {
                            log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果已请求工件信息（托盘位置）未返回码盘结果表没有数据，更换托盘", stationNoL1, null, keyFieldsMap));
                            changePalletService.changePallet(palletPositionNo, null, station3.getStationNoL1(), station3, false);
                            is_pulling = true;
                        } else {
                            log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果已请求工件信息（托盘位置）未返回码盘结果表有数据，修改基础信息表状态为5需更换", stationNoL1, null, keyFieldsMap));
                            palletBasicService.updateStatus(palletPositionNo, 5);
                        }

                    }


                }


            } else {//四、如果托盘类型信息中，是否虚拟托盘为否，执行以下逻辑：
                //根据托盘基础信息实体中ID从“托盘已码放工件信息表”中获取已码放工件数量和、预码放工件数量和，
                // 如果已码放工件数量和=预码放工件数量和，调用“插入托盘待更换表的公共方法”。
                // 如果已码放工件数量和≠预码放工件数量和，更新托盘基础信息表中状态为5（需更换）。
                log.debug(logService.formatMap("【调试支持】判断是否需要更换托盘--如果是否虚拟托盘为否", stationNoL1, null, keyFieldsMap));
                if (palletBasic.getPre_qty() > 0) {//空托盘不拉走
                    changePalletService.changePallet(palletPositionNo, 3, null, keyFieldsMap);
                    is_pulling = true;
                } else {
                    is_pulling = false;
                }

            }
        } catch (Exception e) {
            log.error(logService.formatMap("【调试支持】判断是否需要更换托盘--异常", stationNoL1, e.getLocalizedMessage(), keyFieldsMap));
            e.printStackTrace();
        }
        return is_pulling;
    }

    /**
     * 8.2.3.1.1.	处理跳过工件
     * @param task_no 任务编号
     * @param virtualPalletNo 虚拟托盘编号
     * @param station_no2 二级工位编号
     * @param station_sn 顺序号
     * @param casing_model 套料图型号
     * @param sort_number 放置工件序号
     * @param steel_length 钢板长度
     * @param steel_width 钢板宽度
     * @param station3 三级工位实体
     * @return
     */
    /**
     * 为了组织关键字和查看报文的内容，因此新增加2个入参sendJsonObject和keyFieldsMap，并且修改返回值为jsonobject形式。
     */
    public JSONObject processSkipPart(String task_no, String virtualPalletNo, String station_no2, int station_sn, String casing_model, Integer sort_number, double steel_length, double steel_width, Station station3, JSONObject sendJsonObject, Map<String, Object> keyFieldsMap) {
        JSONObject returnJson = new JSONObject();
        Integer isVirtualSteel = null;//是否虚拟钢板
        /**
         * ①　判断该工件是否为跳过工件。
         * 如果入参“虚拟托盘编号”为空，则为实物钢板，根据任务编号和工件序号从“不分拣工件临时表”获取“不分拣工件实体”数据。如果数据不存在则为不跳过工件，结束处理，返回0。
         * 如果入参“虚拟托盘编号”不为空，则为虚拟钢板，根据入参“虚拟托盘编号”和工件序号通过“虚拟托盘基础信息表”和“虚拟托盘工件表”获取原始任务编号和原钢板工件序号，
         * 根据原任务编号和原钢板工件序号从“不分拣工件临时表”获取“不分拣工件实体”数据。如果数据不存在则为不跳过工件，结束处理，返回0。
         */
        UnSortPartsTemp unSortPartsTemp = null;
        if (virtualPalletNo == null) {
            isVirtualSteel = 0;
            unSortPartsTemp = unSortPartsTempService.queryTaskNoAndSortNumber(task_no, sort_number);
            if (unSortPartsTemp == null) {
                returnJson.put("sendJsonObject", sendJsonObject);
                returnJson.put("keyFieldsMap", keyFieldsMap);
                returnJson.put("code", 0);
                return returnJson;
            }
        } else {
            isVirtualSteel = 1;
            List<Map<String, Object>> mapList = virtualPalletPartsService.queryByVirtualPalletNoAndSortNumber(virtualPalletNo, sort_number);
            if (mapList.size() > 0) {
                Map<String, Object> map = mapList.get(0);
                String taskNo = StringUtils.getStringValue(map.get("task_no"));
                String sortNumber = StringUtils.getStringValue(map.get("sort_number"));
                unSortPartsTemp = unSortPartsTempService.queryTaskNoAndSortNumber(taskNo, StringUtils.getIntegerValue(sortNumber));
                if (unSortPartsTemp == null) {
                    returnJson.put("sendJsonObject", sendJsonObject);
                    returnJson.put("keyFieldsMap", keyFieldsMap);
                    returnJson.put("code", 0);
                    return returnJson;
                }
            } else {
                unSortPartsTemp = unSortPartsTempService.queryByVirtualIdAndSortNumber(virtualPalletNo, sort_number);
                if (unSortPartsTemp == null) {
                    returnJson.put("sendJsonObject", sendJsonObject);
                    returnJson.put("keyFieldsMap", keyFieldsMap);
                    returnJson.put("code", 0);
                    return returnJson;
                }
            }
        }
        //②　生成return的文件名。按照当前格式生成文件名，{yyyyMMddHHmmssSSS}_returnPart。
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String time = dateFormat.format(new Date());
        String fileName = time + "_returnPart.json";
        //③　根据接口文档组织报文。
        //A.	是否分拣为“0”。
        //B.	获取钢板信息。调用12.3.2.2钢板信息steel_info属性说明的方法。
        //C.	获取工件信息。工件信息只组织工件序号为入参的工件序号。
        //D.	其他的磁吸信息，特征点信息，托盘信息都不用组装到报文中。
        //根据上获取的信息组织报文。
        Map steelInfo = null;
        if (virtualPalletNo == null) {
            steelInfo = getSteelInfo(station_no2, station_sn, casing_model, steel_length, steel_width, task_no, 0);
        } else {
            steelInfo = getSteelInfo(station_no2, station_sn, casing_model, steel_length, steel_width, virtualPalletNo, 0);
        }
        //unSortPartsTemp = unSortPartsTempService.queryTaskNoAndSortNumber(task_no, sort_number);
        if (unSortPartsTemp != null) {
            String sortStation = unSortPartsTemp.getSort_station();
            int grabType = unSortPartsTemp.getGrab_type();
            if (grabType == 1) {
                steelInfo.put("girder_sync_flag", 0);
            } else if (grabType == 2) {
                Station station = stationService.getStationByNo(sortStation);
                if (station.getIsLRDoubleTruss() || station.getIsLMDoubleTruss()) {
                    steelInfo.put("girder_sync_flag", 1);
                } else if (station.getIsRMDoubleTruss()) {
                    steelInfo.put("girder_sync_flag", 2);
                }
            }
        }
        JSONObject sendJson = new JSONObject();
        sendJson.put("id", UUIDGenerator.getUUID());
        sendJson.put("status", 0);
        sendJson.put("message", "ok");
        JSONObject data = new JSONObject();
        data.put("is_sort", 0);
        data.put("steel", steelInfo);
        Station station = stationService.getStationByNo(station3.getStationNoL1());
        Map partInfos = new LinkedHashMap();
        if (isVirtualSteel == 0) {
            partInfos = getPartInfo(casing_model, task_no, sort_number, station3.getStationNo(), station.getStationType(), station3.getSortNumber(), station3.getOriginPosition(), steel_length, steel_width, 0, fileName, isVirtualSteel);
        } else if (isVirtualSteel == 1) {//虚拟钢板
            List<Map<String, Object>> partInfoMapList = casingPartService.getByCasintModelAndSortNumber(casing_model, sort_number);
            if (partInfoMapList.size() > 0) {
                Map<String, Object> partInfoMap = partInfoMapList.get(0);
                String imagePath = StringUtils.getStringValue(partInfoMap.get("image_path"));
                String imageFileName = imagePath.substring(imagePath.lastIndexOf("\\") + 1);
                String imageExtName = imageFileName.substring(imageFileName.lastIndexOf(".") + 1);
                String fileNameNoExt = fileName.substring(0, fileName.lastIndexOf("."));
                String bmp_path = fileNameNoExt + "." + imageExtName;
                partInfos.put("bmp_path", bmp_path);
                partInfos.put("image_path", imagePath);
            }
        }
//        JSONObject partInfo = new JSONObject();
//        partInfo.put("sort_no",sort_number);
//        String bmpPath = partInfos.getString("bmp_path");
//        keyFieldsMap.put("FILE", bmpPath.substring(0,bmpPath.lastIndexOf(".")) + ".json");
//        partInfo.put("bmp_path", bmpPath);
//        partInfo.put("image_path", partInfos.getString("image_path"));
//        data.put("part_info",partInfo);
        partInfos.put("sort_no", sort_number);
        String bmpPath = StringUtils.getStringValue(partInfos.get("bmp_path"));
        keyFieldsMap.put("FILE", bmpPath.substring(0, bmpPath.lastIndexOf(".")) + ".json");
        partInfos.put("bmp_path", bmpPath);
        partInfos.put("image_path", StringUtils.getStringValue(partInfos.get("image_path")));

        data.put("part_info", partInfos);
        sendJson.put("data", data);
        data.put("suckers", null);
        data.put("feature_points", null);
        data.put("pallet", null);
        data.put("code_info", null);
        sendJson.put("web_share_path", stationService.getParam("local_share_folder"));
        //④　获取工件信息。
        //如果入参“虚拟托盘编号”为空，则为实物钢板，根据工件序号和套料图型号从“套料图工件表”获取工件信息。
        //如果入参“虚拟托盘编号”不为空，则为虚拟钢板，根据“不分拣工件实体”中工件型号从“标准工件表”获取工件信息。
        JSONObject partJson = new JSONObject();//工件信息
        if (virtualPalletNo == null) {
            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casing_model, sort_number);
            partJson = JSONObject.parseObject(JSON.toJSONString(casingPart));
        } else {
            String partModel = unSortPartsTemp.getPart_model();
            StandardParts standardParts = standardPartsService.findByField("part_model", partModel);
            partJson = JSONObject.parseObject(JSON.toJSONString(standardParts));
        }
        //⑤　发送JSON报文和图片。
        //A.	获取钢板工件图文件路径。
        //获取“视觉报文共享文件夹根目录”。从上面获取的三级工位实体中获取“视觉报文共享文件夹根目录”。
        //从“工件信息”中获取工件的工件图路径，将工件图从图纸根目录+工件图路径位置以新的文件名（与json文件名相同）。
        //B.	调用“分拣向视觉发送的转换器”。入参为：三级工位实体，JSON报文（第③步），文件名称（第②步获取），本地图片路径（上一步获取）。
        String visionShareFolder = station3.getVisionShareFolder();
        if (visionShareFolder.contains("{STATION_SHORT_NAME3}")) {
            visionShareFolder = visionShareFolder.replace("{STATION_SHORT_NAME3}", station3.getStationShortName());
        }
        if (!visionShareFolder.endsWith("\\")) {
            visionShareFolder = visionShareFolder + "\\";
        }
        String drawingPath = casingService.getParam("drawing_dir") + File.separator;
        String bmp_path = partJson.getString("image_path");
        bmp_path = bmp_path.replace("/", "\\");
        String imagePath = drawingPath.substring(0, drawingPath.length() - 1) + bmp_path;
        String visionSenderBeanName = station3.getReturnPartBeanName();
        if (StringUtils.isNotEmpty(visionSenderBeanName)) {
            DefaultVisionSenderService visionSender = BeanUtil.getBeanByName(visionSenderBeanName);
            sendJsonObject = sendJson;
            visionSender.returnPart(station3, sendJson, fileName, imagePath, keyFieldsMap);
        } else {
            sendJsonObject = sendJson;
            /**
             *以下逻辑是由于当visionSenderBeanName为空时无法获得visionSender，导致无法进入return方法中的默认逻辑，因此直接参考return方法写其中的默认逻辑
             */
            //发送路径。“视觉报文共享文件夹根目录”。
            String sendPath = visionShareFolder;
            //(6)	发送图片和报文
            //发送的JSON报文的文件名与图片一致，都由入参获取。
            //①　发送图片，将入参本地图片路径拷贝到发送路径下。如果图片拷贝失败，提示错误日志，将发送JSON内容存入到异常重发表。
            //②　如果图片发送成功，将报文内容发送到发送路径下。如果json报文发送失败提示错误日志，将发送JSON内容存入到异常重发表。
            String imageFileName = "";
            if (fileName.contains(".json")) {
                imageFileName = fileName.substring(0, fileName.lastIndexOf(".json")) + ".png";
            } else {
                imageFileName = fileName;
            }
            String logStation = "XTJK";
            if (station3 != null) {
                logStation = station3.getStationNoL1();
            }
            String interfaceUrl = stationService.getInterfaceUrl("2102");
            boolean isCopyImage = returnPartService.copeImageFile(imagePath, sendPath, imageFileName);
            if (isCopyImage) {
                File file = new File(visionShareFolder + fileName);
                try {
                    FileUtils.writeStringToFile(file, JSON.toJSONString(sendJson), "UTF-8");
                } catch (Exception e) {
                    log.error(logService.formatMap("文件保存失败！", logStation, JSON.toJSONString(sendJson), keyFieldsMap));
                    sendFailureMessagesService.addFailuerMessage(21, JSON.toJSONString(sendJson), new Date(), interfaceUrl, "2102", 1, 0, null, null, logStation, keyFieldsMap);
                    throw new RuntimeException(e);
                }
            } else {
                log.error(logService.formatMap("图片拷贝失败！", logStation, JSON.toJSONString(sendJson), keyFieldsMap));
                sendFailureMessagesService.addFailuerMessage(21, JSON.toJSONString(sendJson), new Date(), interfaceUrl, "2102", 1, 0, null, null, logStation, keyFieldsMap);
            }
        }

        //A.	删除“分拣/码盘结果工件记录表”。根据任务编号和工件序号删除“分拣/码盘结果工件记录表”。
        sortingResultPartsService.deleteByTaskNoAndSortNumber(task_no, sort_number);

        //B.删除“打码结果工件表”。如果当前工位一级工位类型为“1601：钢板打码（分拣前）”，根据任务编号和工件序号删除“打码结果工件表”。
        int stationTypeL1 = station3.getStationTypeL1();
        if (stationTypeL1 == Global.stationType_1601) {
            codingResultPartsService.deleteByTaskNoAndSortNumber(task_no, sort_number);
        }
        /**
         * 2024/3/05 修改逻辑
         * B.	如果入参“虚拟托盘编号”为空，则为实物钢板，如果任务状态为“1（执行中）”，
         * 则调用“结束分拣处理公共方法”；如果入参“虚拟托盘编号”不为空，则为虚拟钢板，任务状态为“3（打码进行中）”或“5（码盘进行中）”。
         */
        Tasks tasks = receiveTaskService.findByField("task_no", task_no);
        if (virtualPalletNo == null) {
            if (tasks != null) {
                int taskStatus = tasks.getTask_status();
                if (taskStatus == 1) {
                    String stationNoL1 = station3.getStationNoL1();
                    Station station1 = stationService.getStationByNo(stationNoL1);
                    int stationType = station1.getStationType();
                    startSortTaskService.endSortingDispose(task_no, station_no2, stationType, 1, null, null, null);
                }
            } else {
                log.debug(logService.formatMap("任务号为'" + task_no + "'的任务不存在", "XTJK", null, keyFieldsMap));
            }
        } else {
            if (tasks != null) {
                int taskStatus = tasks.getTask_status();
                if (taskStatus == 3 || taskStatus == 5) {
                    String stationNoL1 = station3.getStationNoL1();
                    Station station1 = stationService.getStationByNo(stationNoL1);
                    int stationType = station1.getStationType();
                    startSortTaskService.endSortingDispose(task_no, station_no2, stationType, 1, null, null, null);
                }
            } else {
                log.debug(logService.formatMap("任务号为'" + task_no + "'的任务不存在", "XTJK", null, keyFieldsMap));
            }
        }
        returnJson.put("sendJsonObject", sendJsonObject);
        returnJson.put("keyFieldsMap", keyFieldsMap);
        returnJson.put("code", 1);
        return returnJson;
    }


    /**
     * 判断双桁架是否同时申请双抓件
     *
     * @param palletPreAllocatePartRealtimes
     * @param sortStation
     * @return
     */
    public boolean isDoubleTrussGetOnePart(PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes, String sortStation) {
        /**
         * (1)如果入参“托盘预分配工件实时表实体”的“抓取工件类型”为“1（单抓）”，返回true。
         */
        int grab_type = palletPreAllocatePartRealtimes.getGrab_type();
        if (grab_type == 1) {
            return true;
        }
        /**
         * 获取工位实体 如果分拣策略不是7 返回true
         */
        Station station = stationService.getStationByNo(sortStation);
        int sortingStrategy = station.getSortingStrategy();
        if (sortingStrategy != 7) {
            return true;
        }
        /**
         * (2)获取“另外一个单桁架准备分拣的工件”anotherPalletPreAllocatePartRealtimes。
         * 通过“托盘预分配工件实时表”查询第一条数据，查询条件：“二级工位编号”为入参“托盘预分配工件实时表实体”的“二级工位编号”，
         * “三级工位编号”不为入参“托盘预分配工件实时表实体”的“三级工位编号”，“分拣状态”为“0未分拣”或者“2分拣中”。按照“分拣顺序号”正序排序。
         */
        PalletPreAllocatePartRealtimes trussGetOnePart = palletPreAllocatePartRealtimesService.findTrussGetOnePart(palletPreAllocatePartRealtimes.getStation_no(), sortStation);
        if (palletPreAllocatePartRealtimes.getId().equals(trussGetOnePart.getId())) {
            return true;
        }
        return false;
    }


}
