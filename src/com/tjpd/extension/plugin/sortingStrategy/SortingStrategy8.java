package com.tjpd.extension.plugin.sortingStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.FindPalletPositionResultEnum;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy4;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategySub;
import com.tjpd.extension.plugin.palletizerStrategy.PartInPallet;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.extension.plugin.sortingStrategy.sortingStrategy8.*;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.ccs.pallet.PalletCommonService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletDelivered.service.PalletDeliveredService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import com.tjpd.sortingMatching.vision.startSorting.TaskAndParts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 钢板就位时：考虑托盘偏载的分拣码盘
 */
@Service
public class SortingStrategy8 extends AbstractSortingStrategy {
    private final static Logger log = LoggerFactory.getLogger(SortingStrategy8.class);
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;
    @Autowired
    private PalletDeliveredService palletDeliveredService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletCommonService palletCommonService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StartSortingService startSortingService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private IicpLock iicpLock;

    @Override
    public List<PartsOfStation3> execute(String requestId, Station station2, String casingModel, String taskNo, String request_log_id) throws Exception {
        return super.execute(requestId, station2, casingModel, taskNo, request_log_id);
    }


    /**
     * 3.3.1.预分配考虑托盘偏载的码盘信息
     * 方法名称：planPartIntoNewPallet
     * 输入参数：
     * PalletBasic palletBasic //托盘基础信息实体
     * Station station3 //三级工位实体
     * String taskNo //生产任务编号
     * 响应Bean responseBean
     * 返回值：
     * 无
     */
    public void planPartIntoNewPallet(PalletBasic palletBasic, Station station3, String taskNo, IicpResponseBody responseBean) {
        String logStationNo = "XTJK";
        Map<String, Object> keyFieldsMap = new HashMap<>();
        keyFieldsMap.put("taskNo", taskNo);
        //先获取三级工位，然后对三级工位加锁
        String stationNo3 = null;
        if (station3 != null) {
            stationNo3 = station3.getStationNo();
            keyFieldsMap.put("stationNo3", station3.getStationNo());
            keyFieldsMap.put("stationNo2", station3.getParentId());
        } else {
            String palletPositionId = palletBasic.getPallet_position_id();
            JSONArray palletPositionNos = stationService.getPalletPositionNos(null, null, palletPositionId, 1, false, false, null, true);
            // trayFullInfoBeanList = 调用监控中心接口获取数据并筛选
            for (int i = 0; i < palletPositionNos.size(); i++) {
                JSONObject jsonObject = palletPositionNos.getJSONObject(i);
                Pallet pallet = JSONObject.parseObject(jsonObject.toJSONString(), Pallet.class);
                if (pallet.getPreQty() == 0 && pallet.getStatus() == 1) {
                    stationNo3 = pallet.getStationNo3();
                }
            }
            station3 = stationService.getStationByNo(stationNo3);
            keyFieldsMap.put("stationNo3", station3.getStationNo());
            keyFieldsMap.put("stationNo2", station3.getParentId());
        }


        String redisLockKey = "CPL" + stationNo3;
        try {
            iicpLock.lock(redisLockKey, 60 * 10);//锁10分钟
            //1.定义变量"托盘完整信息Bean列表"。
            List<Pallet> trayFullInfoBeanList = new ArrayList<>();
            //(1)如果入参"托盘基础信息实体"为空，根据入参"三级工位实体"的"工位编号"和"是否返回托盘基础信息"为"true是"
            //调用监控中心的"返回工位下的托盘位置信息"方法，从方法返回值中筛选出"预码放数量"为0，
            //并且"（就绪）状态"为"1已就绪"的"托盘完整信息Bean列表"。
            if (palletBasic == null) {
                JSONArray palletPositionNos = stationService.getPalletPositionNos(station3.getId(), 1, 1, false, false, null, true);
                // trayFullInfoBeanList = 调用监控中心接口获取数据并筛选
                for (int i = 0; i < palletPositionNos.size(); i++) {
                    JSONObject jsonObject = palletPositionNos.getJSONObject(i);
                    Pallet pallet = JSONObject.parseObject(jsonObject.toJSONString(), Pallet.class);
                    if (pallet.getPreQty() == 0 && pallet.getStatus() == 1) {
                        trayFullInfoBeanList.add(pallet);
                    }

                }
            }
            //否则，根据入参"托盘基础信息实体"组织"托盘完整信息Bean"并添加到"托盘完整信息Bean列表"中。
            else {
                String palletPositionId = palletBasic.getPallet_position_id();
                JSONArray palletPositionNos = stationService.getPalletPositionNos(null, null, palletPositionId, 1, false, false, null, true);
                // trayFullInfoBeanList = 调用监控中心接口获取数据并筛选
                for (int i = 0; i < palletPositionNos.size(); i++) {
                    JSONObject jsonObject = palletPositionNos.getJSONObject(i);
                    Pallet pallet = JSONObject.parseObject(jsonObject.toJSONString(), Pallet.class);
                    if (pallet.getPreQty() == 0 && pallet.getStatus() == 1) {
                        trayFullInfoBeanList.add(pallet);
                    }

                }
            }

            //(2)如果"托盘完整信息Bean列表"为空，记录日志"当前三级工位下无空托盘，无法分配工件"，
            //设置ResponseBean的错误信息为"当前三级工位下无空托盘，无法分配工件"。返回错误报文，结束处理。
            if (trayFullInfoBeanList.isEmpty()) {
                // 记录日志
                // 设置responseBean错误信息
                responseBean.setResponse_result(99);
                responseBean.setResponse_data("当前三级工位下无空托盘，无法分配工件");
                log.error(logService.formatMap("当前三级工位下无空托盘，无法分配工件", logStationNo, keyFieldsMap));
                return;
            }

            //2.如果入参"三级工位实体"为空，通过"托盘完整信息Bean列表"第一条数据的"三级工位编号"获取三级工位实体。
            if (station3 == null) {
                // 根据托盘信息获取三级工位实体
                station3 = stationService.getStationByNo(trayFullInfoBeanList.get(0).getStationNo3());
            }
            redisService.synchronizedCount("iicpWeb:"+station3.getParentId()+":underPlanningCount",1,1);
            logStationNo = station3.getStationNoL1();
            log.debug(logService.formatMap("开始预规划托盘可码放的工件", logStationNo, keyFieldsMap));
            //3.获取当前三级工位执行中的生产任务编号。
            //获取"执行中生产任务实体"，调用ReceiveTaskService的"getStationL1Tasks"方法获取。
            //如果"执行中生产任务实体"不为空，设置入参"生产任务编号"为"执行中生产任务实体"的"生产任务编号"。
            //否则，记录debug日志"当前工位下无执行中的生产任务，无需分配工件"，结束处理
            if (taskNo == null || taskNo.isEmpty()) {
                // taskNo = 调用ReceiveTaskService.getStationL1Tasks获取任务编号
                List<Tasks> tasksList = receiveTaskService.getStationL1Tasks(station3.getParentId(), 1);
                if (!tasksList.isEmpty()) {
                    taskNo = tasksList.get(0).getTask_no();
                }
                if (StringUtils.isEmpty(taskNo)) {
                    log.debug(logService.formatMap("当前工位下无执行中的生产任务，无需分配工件", logStationNo, keyFieldsMap));
                    return;
                }
            }

            //4.定义变量“三级工位待抓取的工件列表”。
            List<PalletPreAllocatePartRealtimes> waitToStackParts = new ArrayList<>();

            //(1)获取"三级工位待抓取的工件列表"，通过"托盘预分配工件实时表"查询，
            //查询条件："托盘预分配工件实时表"的"机器人/桁架分拣工位编号"为入参"三级工位实体"的"工位编号"、
            //"任务编号"为入参"生产任务编号"、"分配状态"为"0未分配"。
            waitToStackParts = palletPreAllocatePartRealtimesService.findByTaskNoAndStationL3(taskNo, station3.getId(), 0, 0);
            //(2)如果"三级工位待抓取的工件列表"为空，记录debug日志"当前三级工位下没有需要分配的工件"，结束处理。
            if (waitToStackParts.isEmpty()) {
                // 记录日志"当前三级工位下没有需要分配的工件"
                log.debug(logService.formatMap("当前三级工位下没有需要分配的工件", logStationNo, keyFieldsMap));
                return;
            }

            //5.对"托盘完整信息Bean列表"进行排序，按照"托盘类型ID"正序、"顺序号"正序排序。
            trayFullInfoBeanList.sort(Comparator.comparing(Pallet::getPalletTypeNo).thenComparing(Pallet::getSortNumber));

            //6.遍历"托盘完整信息Bean列表"，对于每个托盘，执行以下逻辑：
            for (Pallet trayFullInfoBean : trayFullInfoBeanList) {
                keyFieldsMap.remove("detail");
                log.debug(logService.formatMap("开始预规划单个托盘可码放的工件", logStationNo, keyFieldsMap));
                StringBuilder detail = new StringBuilder();
                detail.append("【");
                //(1)获取"预分配型号摞列表"，调用"向空托盘规划工件方法"获取。
                List<CPLWaitToStackModelPile> preAllocatedModelPiles = planModelPiles(waitToStackParts, trayFullInfoBean, station3);
                keyFieldsMap.put("palletPositionNo", trayFullInfoBean.getPalletPositionNo());
                keyFieldsMap.put("palletNo", trayFullInfoBean.getPalletNo());
                //(2)如果"预分配型号摞列表"为空，继续遍历下一个托盘。
                if (preAllocatedModelPiles == null || preAllocatedModelPiles.isEmpty()) {
                    continue;
                }

                //（一）给startSorting组织工件列表数据，组织"工件预码放数据Bean"并添加到redis中，
                //组织"returnPartPalletData"并添加到redis中。
                PartsOfStation3 partsOfStation3 = new PartsOfStation3();
                //(2)启动for循环（层号循环），循环变量"当前层号"，从0开始，每次循环累加1，执行无限循环。
                //在循环中执行以下逻辑：
                int currentLayerNo = 0;
                while (true) {
                    //①　定义变量"当前层工件数量"，默认值为0。
                    int currentLayerPartQty = 0;

                    //②　遍历"预分配型号摞列表"，对于每摞执行以下逻辑：
                    for (CPLWaitToStackModelPile modelPile : preAllocatedModelPiles) {
                        //1)如果"当前层号"大于等于当前型号摞的"工件信息列表"长度，跳过当前型号摞。
                        if (currentLayerNo >= modelPile.getPartInfoList().size()) {
                            continue;
                        }
                        //2)"当前层工件数量"累加1。
                        currentLayerPartQty++;
                        //3)创建托盘工件摞。如果当前型号摞的“托盘已码放工件记录id”为空，
                        // 调用“项目模块设计说明书(托盘处理)”文档的“创建托盘工件摞”方法。将方法返回值实体的ID赋值给当前型号摞的“托盘已码放工件记录id”。入参说明：
                        if (modelPile.getPalletPostStackPartId() == null || modelPile.getPalletPostStackPartId().isEmpty()) {
                            // 调用创建托盘工件摞方法
                            //托盘基础信息表id：当前托盘的“托盘编号”
                            String palletNo = trayFullInfoBean.getPalletNo();
                            //区域编号：空字符串
                            String areaNo = "";
                            //工件位置号：当前型号摞的“工件位置号”
                            int partPositionNo = modelPile.getPartPositionNo();
                            //工件第一个网格行号：0
                            int firstGridRow = 0;
                            //工件第一个网格列号：0
                            int firstGridColumn = 0;
                            //工件型号：当前型号摞的“工件型号”
                            String partModel = modelPile.getPartModel();
                            //放置工件角度：当前型号摞的“放置角度”
                            double partRotationAngle = modelPile.getPutAngle();
                            //托盘长度：当前托盘的“托盘长度”
                            double palletLength = trayFullInfoBean.getPalletLength();
                            //托盘宽度：“当前托盘的“托盘宽度”
                            double palletWidth = trayFullInfoBean.getPalletWidth();
                            //工件水平方向跨区域数：当前型号摞的“标准工件跨列数”
                            int partCols = modelPile.getPartCols();
                            //工件垂直方向跨区域数：当前型号摞的“标准工件跨行数”
                            int partRows = modelPile.getPartRows();
                            //工件是否横向超出：0否
                            int isHorizontalOver = 0;
                            //工件是否纵向超出：0否
                            int isVerticalOver = 0;
                            //工件第一个网格左上角X坐标：0
                            double firstGridX = 0;
                            //工件第一个网格左上角Y坐标：0
                            double firstGridY = 0;
                            //工件左上角X坐标：0
                            double leftTopX = 0;
                            //工件左上角Y坐标：0
                            double leftTopY = 0;
                            //工件放置点X坐标：0
                            double putX = 0;
                            //工件放置点Y坐标：0
                            double putY = 0;
                            //放置工件端拾器旋转角度：0
                            double putRotationAngle = 0;
                            //工件放置点X坐标2：0
                            double putX2 = 0;
                            //工件放置点Y坐标2：0
                            double putY2 = 0;
                            //放置工件端拾器旋转角度2：0
                            double putRotationAngle2 = 0;
                            //单个工件厚度：当前型号摞的“单工件厚度”
                            double partThickness = modelPile.getPartThickness();
                            //单个工件重量：当前型号摞的“单工件重量”
                            double partWeight = modelPile.getPartWeight();
                            PalletPostStackPart palletPostStackPart = palletCommonService.createPalletPartPile(
                                    palletNo,           // 托盘基础信息表id
                                    areaNo,             // 区域编号
                                    partPositionNo,     // 工件位置号
                                    firstGridRow,       // 工件第一个网格行号
                                    firstGridColumn,    // 工件第一个网格列号
                                    partModel,          // 工件型号
                                    partRotationAngle,  // 放置工件角度
                                    palletLength,       // 托盘长度
                                    palletWidth,        // 托盘宽度
                                    partCols,           // 工件水平方向跨区域数(标准工件跨列数)
                                    partRows,           // 工件垂直方向跨区域数(标准工件跨行数)
                                    isHorizontalOver,   // 工件是否横向超出
                                    isVerticalOver,     // 工件是否纵向超出
                                    firstGridX,         // 工件第一个网格左上角X坐标
                                    firstGridY,         // 工件第一个网格左上角Y坐标
                                    leftTopX,           // 工件左上角X坐标
                                    leftTopY,           // 工件左上角Y坐标
                                    putX,               // 工件放置点X坐标
                                    putY,               // 工件放置点Y坐标
                                    putRotationAngle,   // 放置工件端拾器旋转角度
                                    putX2,              // 工件放置点X坐标2
                                    putY2,              // 工件放置点Y坐标2
                                    putRotationAngle2,  // 放置工件端拾器旋转角度2
                                    partThickness,      // 单个工件厚度
                                    partWeight          // 单个工件重量
                            );

                            // 将方法返回值实体的ID赋值给当前型号摞的"托盘已码放工件记录id"
                            modelPile.setPalletPostStackPartId(palletPostStackPart.getId());
                        }

                        //4)获取"工件信息"，设置为当前型号摞"工件信息列表"索引为"当前层号"的数据。
                        ModelPilePart partInfo = modelPile.getPartInfoList().get(currentLayerNo);
                        /**
                         * 5)更新分配状态。20251110设计新增
                         * 更新“托盘预分配工件实时表”的“分配状态”为“1已分配”、
                         * “分配托盘位置编号”为当前“托盘完整信息Bean”的“托盘位置编号”、
                         * “分配托盘id”为当前“托盘完整信息Bean”的“托盘编号”、
                         * “托盘预码放工件信息表ID”为当前型号摞的“托盘已码放工件信息ID”，
                         * 更新条件：“生产任务编号”为“工件信息”的“生产任务编号”，“工件序号”为“工件信息”的“工件序号”。
                         */


                        String sql = "update pallet_pre_allocate_part_realtimes set allocated = 1, " +
                                " pallet_position_no = '" + trayFullInfoBean.getPalletPositionNo() + "', " +
                                " pallet_no = '" + trayFullInfoBean.getPalletNo() + "', " +
                                " ccs_pallet_no = '" + trayFullInfoBean.getCcsPalletNo() + "', " +
                                " pallet_pre_stack_part_id = '" + modelPile.getPalletPostStackPartId() + "' ," +
                                " stack_station = '" + station3.getStationNo() + "' ," +
                                " insert_time = now() ," +
                                " request_id = '" + partInfo.getTask_no() + "_" + partInfo.getSort_number() + "' " +
                                " where task_no = '" + partInfo.getTask_no() + "' and sort_number = '" + partInfo.getSort_number() + "'";
                        palletPreAllocatePartRealtimesService.execteSql(sql, null);

                        //5)根据"工件信息"组织"工件实体"（PartsOfStation3），并将"工件实体"添加到"工件实体列表"中。
                        Part part = new Part();
                        // 根据partInfo设置part的属性
                        part.setId(partInfo.getId());
                        part.setPalletPreAllocatePartRealtimesId(partInfo.getId());
                        part.setCasingId(partInfo.getCasing_model());
                        part.setPartModel(partInfo.getPart_model());
                        part.setSortNumber(partInfo.getSort_number());
                        part.setSizeTypeNo(partInfo.getSize_type_no() != null ? partInfo.getSize_type_no() : 0);
                        part.setPartNo(partInfo.getPart_no());
                        part.setPartFlow(partInfo.getPart_flow());
                        part.setGraphCodeContent(partInfo.getGraph_code_content());
                        part.setPlainCodeContent(partInfo.getPlain_code_content());
                        part.setSortStationNo3(partInfo.getSort_station());
                        part.setGrabType(partInfo.getGrab_type());
                        part.setGrabXSteel(partInfo.getGrab_x_steel() != null ? partInfo.getGrab_x_steel() : 0);
                        part.setGrabYSteel(partInfo.getGrab_y_steel() != null ? partInfo.getGrab_y_steel() : 0);
                        part.setJoint_grab_no(partInfo.getJoint_grab_no());
                        // 创建PartsOfStation3并添加part
                        detail.append("工件型号：").append(partInfo.getPart_model()).append("、").append("工件序号：").append(partInfo.getSort_number()).append(";");
                        partsOfStation3.setSortingStationNo3(station3.getId());
                        partsOfStation3.getParts().add(part);


                        //6)组织"工件预码放数据Bean"，属性说明：
                        CPLPrePalletizeData prePalletizeData = new CPLPrePalletizeData();
                        // 设置prePalletizeData的属性:
                        // 托盘编号: trayFullInfoBean.getPalletNo()
                        prePalletizeData.setPalletNo(trayFullInfoBean.getPalletNo());
                        // 托盘位置编号: trayFullInfoBean.getPalletPositionNo()
                        prePalletizeData.setPalletPositionNo(trayFullInfoBean.getPalletPositionNo());
                        // 工件位置号: modelPile.getPartPositionNo()
                        prePalletizeData.setPartPositionNo(modelPile.getPartPositionNo());
                        // 工件数量: 1
                        prePalletizeData.setPartQty(1);
                        // 工件厚度: modelPile.getPartThickness()
                        prePalletizeData.setPartThickness(modelPile.getPartThickness());
                        // 工件重量: modelPile.getPartWeight()
                        prePalletizeData.setPartWeight(modelPile.getPartWeight());
                        // 工件流向：如果入参“托盘完整信息Bean”的“码盘策略”为“4按工件流向码盘”，设置为当前型号摞的“工件流向”
                        if (trayFullInfoBean.getPalletStrategy() == 4) {
                            prePalletizeData.setPalletFlow(partInfo.getPart_flow());
                        }

                        // 是否预码满: 如果(currentLayerNo+1)等于modelPile.getPartInfoList().size()，设置为"1是"，否则为"0否"
                        prePalletizeData.setIsPreFull(currentLayerNo + 1 == modelPile.getPartInfoList().size() ? 1 : 0);
                        // 最小码放高度:
                        prePalletizeData.setMinPreHeight(modelPile.getPartInfoList().get(currentLayerNo).getMinPutHeight());

                        //)7)将“工件预码放数据Bean”添加到redis中，key为iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{“工件信息”变量的“生产任务编号”}:{“工件信息”变量的“工件序号”}:prePalletizeData
                        String key = "iicpWeb:" + station3.getParentId() + ":partialLoad:" + partInfo.getTask_no() + ":" + partInfo.getSort_number() + ":prePalletizeData";
                        redisService.set(key, prePalletizeData);

                        //8)组织returnPartPalletData数据Map<String,Object>。具体属性说明：
                        Map<String, Object> returnPartPalletData = new HashMap<>();
                        // Map<String, Object> returnPartPalletData = new HashMap<>();
                        // 设置returnPartPalletData的属性:
                        // 托盘位置编号（pallet）: trayFullInfoBean.getPalletPositionNo()
                        returnPartPalletData.put("pallet", trayFullInfoBean.getPalletPositionNo());
                        // 托盘顺序号（pallet_sn）: trayFullInfoBean.getSortNumber()
                        returnPartPalletData.put("pallet_sn", trayFullInfoBean.getSortNumber());
                        // 托盘已码放工件记录id（pallet_area_no）: modelPile.getPalletPostStackPartId()
                        returnPartPalletData.put("pallet_area_no", modelPile.getPalletPostStackPartId());
                        // 托盘是否第一次使用（is_first_used）: "0否"
                        returnPartPalletData.put("is_first_used", trayFullInfoBean.getIsFirstUse());
                        // 托盘编号（pallet_id）: trayFullInfoBean.getPalletNo()
                        returnPartPalletData.put("pallet_id", trayFullInfoBean.getPalletNo());
                        // 放置工件前端拾器旋转角度（put_rotation_angle）: partInfo.getPutRotationAngle()
                        returnPartPalletData.put("put_rotation_angle", partInfo.getPutRotationAngle());
                        // 放置点位置X坐标（put_x_mm_old）: partInfo.getPutX()
                        returnPartPalletData.put("put_x_mm_old", partInfo.getPutX());
                        // 放置点位置Y坐标（put_y_mm_old）: partInfo.getPutY()
                        returnPartPalletData.put("put_y_mm_old", partInfo.getPutY());
                        // 放置点位置X坐标（put_x_mm）: partInfo.getPutX()
                        returnPartPalletData.put("put_x_mm", partInfo.getPutX());
                        // 放置点位置Y坐标（put_y_mm）: partInfo.getPutY()
                        returnPartPalletData.put("put_y_mm", partInfo.getPutY());
                        // 端拾器放置高度（put_height_mm）: 0
                        returnPartPalletData.put("put_height_mm", 0);
                        returnPartPalletData.put("palletPostStackPartId", modelPile.getPalletPostStackPartId());
                        // 工件在托盘中左上角的X坐标
                        returnPartPalletData.put("partTopLeftX", partInfo.getPartTopLeftX());
                        // 工件在托盘中左上角的Y坐标
                        returnPartPalletData.put("partTopLeftY", partInfo.getPartTopLeftY());

                        //9)将returnPartPalletData数据添加到redis中，key为iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{“工件信息”变量的“生产任务编号”}:{“工件信息”变量的“工件序号”}:returnPartPalletData
                        String key2 = "iicpWeb:" + station3.getParentId() + ":partialLoad:" + partInfo.getTask_no() + ":" + partInfo.getSort_number() + ":returnPartPalletData";
                        redisService.set(key2, returnPartPalletData);
                    }

                    //③　如果"当前层工件数量"为0，结束循环（层号循环）。
                    if (currentLayerPartQty == 0) {
                        break;
                    }

                    currentLayerNo++;
                }

                //(3)更新"是否更换托盘"属性。
                //①　获取"需更换托盘工件序号"。设置为"工件实体列表"List<PartsOfStation3>最后一条数据的"工件序号"。
                List<Part> parts = partsOfStation3.getParts();
//                        .get(0).getPartNo()
                String needChangePalletPartNo = String.valueOf(parts.get(parts.size() - 1).getSortNumber());
                //②　获取"工件预码放数据Bean"。从redis获取key为
                CPLPrePalletizeData cplPrePalletizeDataNeedChangePallet = new CPLPrePalletizeData();
                //"iicpWeb:{入参"三级工位实体"的"上级工位编号"}:partialLoad:{入参"生产任务编号"}:{"需更换托盘工件序号"}:prePalletizeData"的数据。
                String key = "iicpWeb:" + station3.getParentId() + ":partialLoad:" + taskNo + ":" + needChangePalletPartNo + ":prePalletizeData";
                Object cplPrePalletizeDataNeedChangePalletObject = redisService.get(key);
                if (null != cplPrePalletizeDataNeedChangePalletObject) {
                    cplPrePalletizeDataNeedChangePallet = JSONObject.parseObject(JSON.toJSONString(cplPrePalletizeDataNeedChangePalletObject), CPLPrePalletizeData.class);
                    //③　更新"工件预码放数据Bean"的"是否更换托盘"为"1更换"，并存储到Redis中，
                    cplPrePalletizeDataNeedChangePallet.setIsChangePallet(1);
                    //key为"iicpWeb:{入参"三级工位实体"的"上级工位编号"}:partialLoad:{入参"生产任务编号"}:{"需更换托盘工件序号"}:prePalletizeData"。
                    redisService.set(key, cplPrePalletizeDataNeedChangePallet);
                }

                //(4)组织StartSorting参数，下发StartSorting报文。
                //(1)定义变量"工件实体列表"List<PartsOfStation3>。
                List<PartsOfStation3> partsOfStation3List = new ArrayList<>();
                // 根据partInfo设置partsOfStation3的属性
                partsOfStation3List.add(partsOfStation3);
                //①　定义变量"钢板就位任务工件Bean"，属性说明：
                TaskAndParts steelArrivalTaskPartBean = new TaskAndParts();
                // 设置属性:
                // 生产任务编号: taskNo
                // 套料图型号: preAllocatedModelPiles.get(0).getPartInfoList().get(0).getCasing_model()
                // 工件实体列表: partsOfStation3List
                steelArrivalTaskPartBean.setTaskNo(taskNo);
                steelArrivalTaskPartBean.setCasingModel(preAllocatedModelPiles.get(0).getPartInfoList().get(0).getCasing_model());
                steelArrivalTaskPartBean.setPartsOfStation3List(partsOfStation3List);

                //②　定义变量"钢板就位任务工件列表"，将"钢板就位任务工件Bean"添加到"钢板就位任务工件列表"中。
                List<TaskAndParts> steelArrivalTaskPartList = new ArrayList<>();
                steelArrivalTaskPartList.add(steelArrivalTaskPartBean);

                //③　调用与视觉系统接口"发送钢板就位信号"方法。方法参数说明：
                // 调用接口发送信号:
                // 工位编号（二级工位）: station3.getParentStationNo()
                // 钢板就位任务工件列表: steelArrivalTaskPartList
                startSortingService.startSorting(station3.getParentId(), steelArrivalTaskPartList, trayFullInfoBean.getPalletPositionNo());
                detail.append("】");
                keyFieldsMap.put("detail", detail.toString());
                log.debug(logService.formatMap("完成预规划托盘可码放的工件", logStationNo, keyFieldsMap));
            }

        } catch (Exception e) {
            keyFieldsMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("预分配考虑托盘偏载的码盘信息异常", logStationNo, keyFieldsMap));
        } finally {
            iicpLock.unLock(redisLockKey);
            redisService.synchronizedCount("iicpWeb:"+station3.getParentId()+":underPlanningCount",1,0);
        }
    }

    /**
     * 3.3.1.1.向空托盘规划工件方法
     * 方法名称：planModelPiles
     * 输入参数：
     * 待抓取工件列表 List<托盘预分配工件实时实体>
     * 托盘完整信息Bean
     * 返回值：
     * 预分配型号摞列表 List<CPLWaitToStackModelPile //考虑偏载的待码放型号摞Bean>
     */
    public List<CPLWaitToStackModelPile> planModelPiles(List<PalletPreAllocatePartRealtimes> waitToStackParts,
                                                        Pallet trayFullInfoBean, Station station3) {

        //(1)创建"预规划托盘Bean"变量。
        CPLPrePlanPallet prePlanPallet = new CPLPrePlanPallet();
        prePlanPallet.setPalletBasicId(trayFullInfoBean.getPalletNo());
        prePlanPallet.setMaxPalletizedWeight(trayFullInfoBean.getMaxWeight());
        prePlanPallet.setPalletPositionNo(trayFullInfoBean.getPalletPositionNo());
        prePlanPallet.setPalletStrategy(trayFullInfoBean.getPalletStrategy());
        prePlanPallet.setPalletRows(trayFullInfoBean.getPalletGridRows());
        prePlanPallet.setPalletCols(trayFullInfoBean.getPalletGridColumns());
        prePlanPallet.setPalletLength(trayFullInfoBean.getPalletLength());
        prePlanPallet.setPalletWidth(trayFullInfoBean.getPalletWidth());
        prePlanPallet.setAllowHorizontalOffsetLoad(trayFullInfoBean.getAllowHorizontalOffsetLoad());
        prePlanPallet.setAllowVerticalOffsetLoad(trayFullInfoBean.getAllowVerticalOffsetLoad());

        //(2)获取"待码放型号摞列表"，调用"获取待码放型号摞列表"方法获取。
        List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles = getWaitToStackModelPiles(waitToStackParts, trayFullInfoBean);
        //如果"待码放型号摞列表"为空，返回null，结束处理。
        if (CPLWaitToStackModelPiles == null || CPLWaitToStackModelPiles.isEmpty()) {
            return null;
        }

        //打印日志相关--------------start
        String logStationNo = station3.getStationNoL1();
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        keyFieldsMap.put("STATION_NO2", station3.getParentId());
        keyFieldsMap.put("STATION_NO3", station3.getStationNo());
        keyFieldsMap.put("TASK_NO", waitToStackParts.get(0).getTask_no());
        keyFieldsMap.put("PALLET_POSITION_NO", prePlanPallet.getPalletPositionNo());
        keyFieldsMap.put("PALLET_NO", prePlanPallet.getPalletBasicId());
        keyFieldsMap.put("ALLOW_HORIZONTAL_OFFSETLOAD", prePlanPallet.getAllowHorizontalOffsetLoad());
        keyFieldsMap.put("ALLOW_VERTICAL_OFFSETLOAD", prePlanPallet.getAllowVerticalOffsetLoad());
        keyFieldsMap.put("PALLET_TORQUE_X", "");
        keyFieldsMap.put("PALLET_TORQUE_Y", "");

        keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(CPLWaitToStackModelPiles));
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【1.准备尝试】的工件摞", logStationNo, keyFieldsMap));
        //打印日志相关--------------end

        //(3)定义用于返回的变量"预分配型号摞列表"List<WaitToStackModelPile>
        List<CPLWaitToStackModelPile> preAllocatedModelPiles = new ArrayList<>();

        //(4)获取基准工件摞索引并码放到托盘中央。定义变量"基准工件摞索引"，调用"获取基准工件摞索引"方法，
        //将方法返回值赋值给"基准工件摞索引"变量，并通过"基准工件摞索引"从"待码放型号摞列表"获取"基准工件摞"，
        //然后添加到"预分配型号摞列表"中。
        int baseModelPileIndex = getBaseModelPileIndex(CPLWaitToStackModelPiles, prePlanPallet);
        CPLWaitToStackModelPile baseModelPile = CPLWaitToStackModelPiles.get(baseModelPileIndex);
        baseModelPile.setLeftOrRightAndCenter("2");
        preAllocatedModelPiles.add(baseModelPile);

        //(5)向托盘中码放其他工件摞。创建码放其他工件摞while循环，循环中条件为：
        //"预规划托盘Bean"的"左上序列是否码满"为false或者"右下序列是否码满"为false。在循环中执行以下逻辑：
        while (!prePlanPallet.isFullLeftTop() || !prePlanPallet.isFullRightBottom()) {
            //①　获取"尝试工件索引"。
            int tryIndex;
            //如果"预规划托盘Bean"的"尝试位置"为"左上"，设置为"预规划托盘Bean"的"左上序列最后工件索引"。
            if (prePlanPallet.getTryStartPosition() == 0) {
                tryIndex = prePlanPallet.getTryIndexLeftTop();
            }
            //如果"预规划托盘Bean"的"尝试位置"为"右下"，设置为"预规划托盘Bean"的"右下序列最后工件索引"。
            else {
                tryIndex = prePlanPallet.getTryIndexRightBottom();
            }

            //②　从"尝试工件索引"+1 开始遍历入参"待码放型号摞列表"，对于每个型号摞执行以下逻辑：
            boolean foundPile = false;
            for (int i = tryIndex + 1; i < CPLWaitToStackModelPiles.size(); i++) {
                CPLWaitToStackModelPile currentPile = CPLWaitToStackModelPiles.get(i);
                //1)如果"预规划托盘Bean"的"尝试位置"为"左上"，设置"预规划托盘Bean"的"左上序列最后工件索引"为当前型号摞索引。
                if (prePlanPallet.getTryStartPosition() == 0) {
                    prePlanPallet.setTryIndexLeftTop(i);
                }
                //2)如果"预规划托盘Bean"的"尝试位置"为"右下"，设置"预规划托盘Bean"的"右下序列最后工件索引"为当前型号摞索引。
                else {
                    prePlanPallet.setTryIndexRightBottom(i);
                }

                //3)如果当前型号摞的"工件位置号"大于0，跳过当前工件型号摞。
                if (currentPile.getPartPositionNo() > 0) {
                    continue;
                }
                /**
                 * 20251110设计新增
                 * 4)如果“预规划托盘Bean”的“码盘策略”为“4按工件流向码盘”，并且当前型号摞的“工件流向”不为“预规划托盘Bean”的“工件流向”，跳过当前工件型号摞。
                 */
                if (prePlanPallet.getPalletStrategy() == 4 && !currentPile.getPartFlow().equals(prePlanPallet.getPartFlow())) {
                    continue;
                }

                //4)尝试0度和90度放置。创建放置角度for循环，循环变量为"放置角度"，初始值为0，步进值为90，最大值为90（<=）。
                for (int angle = 0; angle <= 90; angle += 90) {
                    //A.如果"预规划托盘Bean"的"尝试位置"为"左上"，调用"尝试左上码放工件摞"方法。
                    //如果方法返回值为true（表示尝试成功），将"待码放型号摞列表"当前型号摞索引的值添加到"预分配型号摞列表"中，
                    //设置入参"预规划托盘Bean"的"尝试位置"为"右下"，继续执行"码放其他工件摞while循环"。
                    //     * @param cplPrePlanPallet            预规划托盘Bean
                    //     * @param cplWaitToStackModelPileList 待码放型号摞列表
                    //     * @param index                       尝试型号摞索引
                    //     * @param putAngle                    尝试型号摞放置角度
                    if (prePlanPallet.getTryStartPosition() == 0) {
                        if (tryPlanLeftTopModelPile(prePlanPallet, CPLWaitToStackModelPiles, i, angle)) {
                            currentPile.setPutAngle(angle);
                            preAllocatedModelPiles.add(currentPile);
                            if (!prePlanPallet.isFullRightBottom()) {
                                prePlanPallet.setTryStartPosition(1); // 设置为右下
                            }
                            foundPile = true;
                            break;
                        }
                    }
                    //B.如果"预规划托盘Bean"的"尝试位置"为"右下"，调用"尝试右下码放工件摞"方法。
                    //如果方法返回值为true（表示尝试成功），将"待码放型号摞列表"当前型号摞索引的值添加到"预分配型号摞列表"中，
                    //设置入参"预规划托盘Bean"的"尝试位置"为"左上"，继续执行"码放其他工件摞while循环"。
                    else {
                        if (tryPlanRightBottomModelPile(prePlanPallet, CPLWaitToStackModelPiles, i, angle)) {
                            currentPile.setPutAngle(angle);
                            preAllocatedModelPiles.add(currentPile);
                            if (!prePlanPallet.isFullLeftTop()) {
                                prePlanPallet.setTryStartPosition(0); // 设置为左上
                            }
                            foundPile = true;
                            break;
                        }
                    }
                }

                if (foundPile) {
                    break;
                }
            }

            //如果没有找到合适的工件摞放置
            if (!foundPile) {
                //③　如果"预规划托盘Bean"的"尝试位置"为"左上"，设置入参"预规划托盘Bean"的"左上序列是否码满"为true，
                //设置入参"预规划托盘Bean"的"尝试位置"为"右下"。
                if (prePlanPallet.getTryStartPosition() == 0) {
                    prePlanPallet.setFullLeftTop(true);
                    prePlanPallet.setTryStartPosition(1);
                }
                //④　如果"预规划托盘Bean"的"尝试位置"为"右下"，设置入参"预规划托盘Bean"的"右下序列是否码满"为true，
                //设置入参"预规划托盘Bean"的"尝试位置"为"左上"。
                else {
                    prePlanPallet.setFullRightBottom(true);
                    prePlanPallet.setTryStartPosition(0);
                }
            }

            //检查是否两个方向都已码满，如果是则退出循环
            if (prePlanPallet.isFullLeftTop() && prePlanPallet.isFullRightBottom()) {
                break;
            }
        }
        keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(preAllocatedModelPiles));
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【2.尝试码放】后的工件摞", logStationNo, keyFieldsMap));
        //(6)对托盘进行调平衡，执行以下方法：
        //①　调用"移动托盘调平衡"方法。
        movePalletToBalance(preAllocatedModelPiles, prePlanPallet);

        keyFieldsMap.put("PALLET_TORQUE_X", prePlanPallet.getPalletTorqueX());
        keyFieldsMap.put("PALLET_TORQUE_Y", prePlanPallet.getPalletTorqueY());
        keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(preAllocatedModelPiles));
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【3.对托盘进行调平衡】后的工件摞", logStationNo, keyFieldsMap));

        //②　调用"移动工件摞调平衡"方法。
        moveModelPilesToBalance(preAllocatedModelPiles, prePlanPallet);

        keyFieldsMap.put("PALLET_TORQUE_X", prePlanPallet.getPalletTorqueX());
        keyFieldsMap.put("PALLET_TORQUE_Y", prePlanPallet.getPalletTorqueY());
        keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(preAllocatedModelPiles));
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【4.移动工件摞调平衡】后的工件摞", logStationNo, keyFieldsMap));

        //③　调用"为工件摞分配工件"方法。
        assignPart(waitToStackParts, preAllocatedModelPiles, prePlanPallet, station3);

        keyFieldsMap.put("PALLET_TORQUE_X", prePlanPallet.getPalletTorqueX());
        keyFieldsMap.put("PALLET_TORQUE_Y", prePlanPallet.getPalletTorqueY());
        keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(preAllocatedModelPiles));
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【5.为工件摞分配工件】后的工件摞", logStationNo, keyFieldsMap));

        //④　调用"减少工件调平衡"方法。
        reducePartToBalance(preAllocatedModelPiles, prePlanPallet, waitToStackParts);

        keyFieldsMap.put("PALLET_TORQUE_X", prePlanPallet.getPalletTorqueX());
        keyFieldsMap.put("PALLET_TORQUE_Y", prePlanPallet.getPalletTorqueY());
        keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(preAllocatedModelPiles));
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【6.减少工件调平衡】后的工件摞", logStationNo, keyFieldsMap));

        //⑤　如果入参“预规划托盘Bean”的“已码盘重量”大于入参“预规划托盘Bean”的“最大码放重量”，调用“减少工件调重量”方法。
        if (prePlanPallet.getPalletizedWeight() > prePlanPallet.getMaxPalletizedWeight()) {
            reducePartToMatchWeight(preAllocatedModelPiles, prePlanPallet, waitToStackParts);

            keyFieldsMap.put("PALLET_TORQUE_X", prePlanPallet.getPalletTorqueX());
            keyFieldsMap.put("PALLET_TORQUE_Y", prePlanPallet.getPalletTorqueY());
            keyFieldsMap.put("MODEL_PILES", getLogForModelPiles(preAllocatedModelPiles));
            log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘【7.减少工件调重量】后的工件摞", logStationNo, keyFieldsMap));
        }
        //(7)返回"预分配型号摞列表"。
        if (preAllocatedModelPiles == null || preAllocatedModelPiles.isEmpty()) {
            //通过入参“待抓取工件列表”获取“分配状态”为“0未分配”的工件数量
            long unAllocatedPartCount = waitToStackParts.stream().filter(part -> part.getAllocated() == 0).count();
            keyFieldsMap.put("DETAIL", "当前托盘已尝试[" + unAllocatedPartCount + "]个工件，由于端拾器在托盘上的行程和边缘受限，所有工件都无法码放");
            log.info(logService.formatMap("托盘没有规划成功任何匹配规格的工件", logStationNo, keyFieldsMap));
        }
        log.debug(logService.formatMap("【调试】空托盘规划工件，当前托盘已规划的工件摞", logStationNo, keyFieldsMap));

        return preAllocatedModelPiles;
    }

    /**
     * 3.3.1.1.1获取待码放型号摞列表
     * 方法名称：getWaitToStackModelPiles
     * 输入参数：
     * 待抓取工件列表 List<托盘预分配工件实时实体>
     * 托盘完整信息Bean
     * 返回值：
     * 待码放型号摞列表 List<CPLWaitToStackModelPile>
     */
    public List<CPLWaitToStackModelPile> getWaitToStackModelPiles(List<PalletPreAllocatePartRealtimes> waitToStackParts, Pallet trayFullInfoBean) {
        Integer part_interval = StringUtils.getIntegerValue(stationService.getParam("part_interval"));//实物托盘工件间安全距离

        //(1)定义返回变量"待码放型号摞列表"。
        List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles = new ArrayList<>();

        //(2)将"待抓取工件列表"按照规则分摞，将摞数据填充到"待码放型号摞列表"中。
        //遍历入参"待抓取工件列表"，对于每条待抓取工件执行以下逻辑：
        for (PalletPreAllocatePartRealtimes part : waitToStackParts) {
            //①　如果待抓取工件的"分配状态"不为"0未分配"，跳过当前待抓取工件。
            if (part.getAllocated() != 0) {
                continue;
            }

            //②　如果待抓取工件的"工件尺寸类型"不在入参"托盘完整信息Bean"的"可放置工件尺寸类型"范围内，跳过当前待抓取工件。
            if (!StringUtils.isEmpty(trayFullInfoBean.getPartTypes()) && !Arrays.asList(trayFullInfoBean.getPartTypes().split(",")).contains(String.valueOf(part.getSize_type_no()))) {
                continue;
            }

            //③　如果待抓取工件的"工件长度"加上两个安全距离后大于"托盘完整信息Bean"的"托盘长度"或则"工件宽度"加上两个安全距离后大于"托盘完整信息Bean"的"托盘宽度"，执行以下逻辑：
            double lengthWithSafety = part.getPart_length() + 2 * trayFullInfoBean.getPartInterval();
            double widthWithSafety = part.getPart_width() + 2 * trayFullInfoBean.getPartInterval();

            if (lengthWithSafety > trayFullInfoBean.getPalletLength() ||
                    widthWithSafety > trayFullInfoBean.getPalletWidth()) {
                //1)设置当前工件的"分配状态"为"2无法分配"、"分拣状态"为"3无法分拣"。
                part.setAllocated(2);
                part.setStack_status(3);

                //2)更新"托盘预分配工件实时表"的"分配状态"为"2无法分配"、"分拣状态"为"3无法分拣"，更新条件：ID为当前工件的ID。
                // 注意：这部分更新数据库的操作应该在服务层完成，这里仅设置实体属性

                //3)跳过当前待抓取工件。
                continue;
            }

            //④　获取"待码放型号摞"。通过"待码放型号摞列表"筛选，
            // 筛选条件，
            // "工件型号"为待抓取工件"工件型号"、
            // "摞高度"+当前工件的"工件厚度"小于等于"托盘完整信息Bean"的"最大码放高度"，
            // "工件数量"+1小于等于"托盘完整信息Bean"的"最大码放数量"。
            /**
             * 20251110 设计新增筛选
             * ④　如果入参“托盘完整信息Bean”的“码盘策略”为“4按工件流向码盘”，“工件流向”为待抓取工件的“工件流向”。
             */
            CPLWaitToStackModelPile targetModelPile = null;
            for (CPLWaitToStackModelPile modelPile : CPLWaitToStackModelPiles) {
                if (modelPile.getPartModel().equals(part.getPart_model()) &&
                        (modelPile.getPileHeight() + part.getPart_thickness()) <= trayFullInfoBean.getMaxHeight() &&
                        (modelPile.getPartQty() + 1) <= trayFullInfoBean.getMaxQty()) {
                    if (trayFullInfoBean.getPalletStrategy() == 4) {
                        if (modelPile.getPartFlow().equals(part.getPart_flow())) {
                            targetModelPile = modelPile;
                            break;
                        }
                    } else {
                        targetModelPile = modelPile;
                        break;
                    }
//                    targetModelPile = modelPile;
//                    break;
                }
            }

            //⑤　如果"待码放型号摞"不为空，说明当前工件型号已存在未满的工件型号摞数据，更新获取到的"待码放型号摞"数据。更新"待码放型号摞"的"工件数量"自加1、"摞高度"增加"单个工件厚度"、"摞重量"增加"单个工件重量"。
            if (targetModelPile != null) {
                targetModelPile.setPartQty(targetModelPile.getPartQty() + 1);
                targetModelPile.setPileHeight(targetModelPile.getPileHeight() + part.getPart_thickness());
                targetModelPile.setPileWeight(targetModelPile.getPileWeight() + part.getPart_weight());
            }
            //⑥　如果"待码放型号摞"为空，说明当前工件型号不存在未满的工件型号摞数据，需要新增加一摞数据。
            // 创建"待码放型号摞"实例，根据当前工件信息为"工件数量"、"单工件厚度"、"单工件重量"、"摞高度"、"摞重量"、"标准工件长"、"标准工件宽"、
            // "标准工件占用网格数"、"标准工件跨行数"、"标准工件跨列数"、"重心相对于工件左上角的X坐标"、"重心相对于工件左上角的Y坐标"属性赋值。并将"待码放型号摞"添加到"待码放型号摞列表"中。
            /**
             * 20251110 设计新增属性赋值
             * “工件流向”属性赋值
             */
            else {
                CPLWaitToStackModelPile newModelPile = new CPLWaitToStackModelPile();
                newModelPile.setPartModel(part.getPart_model());
                newModelPile.setPartFlow(part.getPart_flow());
                newModelPile.setPartQty(1);
                newModelPile.setPartThickness(part.getPart_thickness());
                newModelPile.setPartWeight(part.getPart_weight());
                newModelPile.setPileHeight(part.getPart_thickness());
                newModelPile.setPileWeight(part.getPart_weight());
                newModelPile.setPartLength(part.getPart_length());
                newModelPile.setPartWidth(part.getPart_width());
                newModelPile.setPartInfoList(new ArrayList<>());
                double palletWidth = trayFullInfoBean.getPalletWidth();
                double palletLength = trayFullInfoBean.getPalletLength();
                int palletGridColumns = trayFullInfoBean.getPalletGridColumns();
                int palletGridRows = trayFullInfoBean.getPalletGridRows();

                int partRows = (int) Math.ceil(part.getPart_width() / part_interval);
                int partCols = (int) Math.ceil(part.getPart_length() / part_interval);

                newModelPile.setPartGridQty(partRows * partCols);

                newModelPile.setPartRows(partRows);
                newModelPile.setPartCols(partCols);


                newModelPile.setCoreX(part.getCore_x_base_part());
                newModelPile.setCoreY(part.getCore_y_base_part());
                newModelPile.setPalletBasicId(trayFullInfoBean.getPalletNo());

                CPLWaitToStackModelPiles.add(newModelPile);
            }
        }

        //(3)如果"待码放型号摞列表"不为空，对"待码放型号摞列表"进行排序，排序规则：型号摞重量倒序、工件流向正序排序。
        if (!CPLWaitToStackModelPiles.isEmpty()) {
            CPLWaitToStackModelPiles.sort((pile1, pile2) -> {
                // 按重量倒序排序
                int weightCompare = Double.compare(pile2.getPileWeight(), pile1.getPileWeight());
                if (weightCompare != 0) {
                    return weightCompare;
                }
                int partFlowCompare = pile1.getPartFlow().compareTo(pile2.getPartFlow());
                if (partFlowCompare != 0) {
                    return partFlowCompare;
                }
                // 按工件流向正序排序
                return pile1.getPartModel().compareTo(pile2.getPartModel());
            });
        }

        //(4)返回"待码放型号摞列表"。
        return CPLWaitToStackModelPiles;
    }

    /**
     * 3.3.1.1.2获取基准工件摞索引
     * 方法名称：getBaseModelPileIndex
     * 输入参数：
     * 待码放型号摞列表 List<CPLWaitToStackModelPile>
     * 预规划托盘Bean CPLPrePlanPallet prePlanPallet
     * 返回值：
     * int baseModelPileIndex//基准工件摞索引
     */
    public int getBaseModelPileIndex(List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles, CPLPrePlanPallet prePlanPallet) {
        //(1)获取“基准工件摞索引”，设置为0，即取第一条。
        int baseModelPileIndex = 0;
        //(2)将“待码放型号摞列表”中“基准工件摞索引”的型号摞码放到当前托盘中。执行以下逻辑：
        if (!CPLWaitToStackModelPiles.isEmpty() && prePlanPallet != null) {
            CPLWaitToStackModelPile baseModelPile = CPLWaitToStackModelPiles.get(baseModelPileIndex);

            //①　更新“待码放型号摞列表”中“基准工件摞索引”的型号摞的相关属性，更新说明：
            //工件位置号：1
            baseModelPile.setPartPositionNo(1);

            //开始行号：向上取整（（“预规划托盘”的“托盘宽度”/2-重心相对于工件左上角的Y坐标）/“系统参数工件间安全距离”）

            double safetyDistance = StringUtils.getDoubleValue(stationService.getParam("part_interval"));
            ; // 系统参数工件间安全距离
            int startRow = (int) Math.ceil((prePlanPallet.getPalletWidth() / 2.0 - baseModelPile.getCoreY()) / safetyDistance);
            baseModelPile.setStartRow(startRow);

            //开始列号：向上取整（（“预规划托盘”的“托盘长度”/2-重心相对于工件左上角的X坐标）/“系统参数工件间安全距离”）
            int startCol = (int) Math.ceil((prePlanPallet.getPalletLength() / 2.0 - baseModelPile.getCoreX()) / safetyDistance);
            baseModelPile.setStartCol(startCol);

            //结束行号：开始行号 + 标准工件跨行数
            baseModelPile.setEndRow(startRow + baseModelPile.getPartRows());

            //结束列号：开始列号 + 标准工件跨列数
            baseModelPile.setEndCol(startCol + baseModelPile.getPartCols());

            //放置角度：0
            baseModelPile.setPutAngle(0);

            //②　“预规划托盘Bean”的相关属性，更新说明：
            //工件流向：“基准工件摞”的“工件流向”
            prePlanPallet.setPartFlow(baseModelPile.getPartFlow());
            //左侧剩余列数：“基准工件摞”的“开始列号”-1
            prePlanPallet.setLeftRemainingCols(startCol - 2);

            //右侧剩余列数：“托盘列数”-“基准工件摞”的“结束列号”
            prePlanPallet.setRightRemainingCols(prePlanPallet.getPalletCols() - baseModelPile.getEndCol() - 1);

            //上方剩余行数：“基准工件摞”的“开始行号”-1
            prePlanPallet.setTopRemainingRows(startRow - 2);

            //下方剩余行数：“托盘行数”-“基准工件摞”的“结束行号”
            prePlanPallet.setBottomRemainingRows(prePlanPallet.getPalletRows() - baseModelPile.getEndRow() - 1);
            //最大工件位置号：1
            prePlanPallet.setMaxPartPositionNo(1);
        }
        //(3)返回“基准工件摞索引”。
        return baseModelPileIndex;
    }


    /**
     * 3.3.1.1.5移动托盘调平衡
     * 方法名称：movePalletToBalance
     * 输入参数：
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * 无
     */
    public void movePalletToBalance(List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles, CPLPrePlanPallet prePlanPallet) {
        //(1)定义变量"X方向是否移动完成"、"Y方向是否移动完成"，默认值为false。
        boolean isXMoveFinished = false;
        boolean isYMoveFinished = false;

        //(2)创建while循环，循环条件："X方向是否移动完成"为false或者"Y方向是否移动完成"为false。在循环中执行以下逻辑：
        while (!isXMoveFinished || !isYMoveFinished) {
            //①　如果"X方向是否移动完成"为false，执行以下逻辑：
            if (!isXMoveFinished) {
                //1)调用"计算托盘力矩"方法获取，更新入参"预规划托盘Bean"的"X方向力矩"。
                this.calculatePalletTorque(CPLWaitToStackModelPiles, prePlanPallet, 'X');

                //2)如果绝对值（入参"预规划托盘Bean"的"X方向力矩"）小于等于入参"预规划托盘Bean"的"允许水平偏载扭矩"，
                //说明不需要在水平方向调整托盘，设置"X方向是否移动完成"为true。否则，说明需要在水平方向调整托盘。执行以下逻辑：
                if (Math.abs(prePlanPallet.getPalletTorqueX()) <= prePlanPallet.getAllowHorizontalOffsetLoad()) {
                    isXMoveFinished = true;
                } else {
                    //A.托盘右半部分重，需要托盘整体向右移动：
                    //如果"托盘的X方向力矩"大于0，并且入参"预规划托盘Bean"的"右侧剩余列数"大于等于2，
                    //设置入参"预规划托盘Bean"的"托盘向右移动的列数"为1。
                    if (prePlanPallet.getPalletTorqueX() > 0 && prePlanPallet.getRightRemainingCols() >= 2) {
                        prePlanPallet.setPalletMoveToRightCols(1);
                    }
                    //B.托盘左半部分重，需要托盘整体向左移动：
                    //否则如果"托盘的X方向力矩"小于0，并且入参"预规划托盘Bean"的"左侧剩余列数"大于等于2，
                    //设置入参"预规划托盘Bean"的"托盘向右移动的列数"为-1。
                    else if (prePlanPallet.getPalletTorqueX() < 0 && prePlanPallet.getLeftRemainingCols() >= 2) {
                        prePlanPallet.setPalletMoveToRightCols(-1);
                    }
                    //C.否则，说明无法移动托盘，设置"X方向是否移动完成"为true。
                    else {
                        isXMoveFinished = true;
                    }
                }
            }

            //②　如果"Y方向是否移动完成"为false，执行以下逻辑：
            if (!isYMoveFinished) {
                //1)调用"计算托盘力矩"方法获取，更新入参"预规划托盘Bean"的"Y方向力矩"。
                this.calculatePalletTorque(CPLWaitToStackModelPiles, prePlanPallet, 'Y');

                //2)如果绝对值（入参"预规划托盘Bean"的"Y方向力矩"）小于等于入参"预规划托盘Bean"的"允许垂直偏载扭矩"，
                //说明不需要在垂直方向调整托盘，设置"Y方向是否移动完成"为true。否则，说明需要在垂直方向调整托盘。执行以下逻辑：
                if (Math.abs(prePlanPallet.getPalletTorqueY()) <= prePlanPallet.getAllowVerticalOffsetLoad()) {
                    isYMoveFinished = true;
                } else {
                    //A.托盘下半部分重，需要托盘整体向下移动：
                    //如果"托盘的Y方向力矩"小于0，并且入参"预规划托盘Bean"的"下侧剩余行数"大于等于2，
                    //设置入参"预规划托盘Bean"的"托盘向上移动的行数"为-1。
                    if (prePlanPallet.getPalletTorqueY() < 0 && prePlanPallet.getBottomRemainingRows() >= 2) {
                        prePlanPallet.setPalletMoveToTopRows(-1);
                    }
                    //B.托盘上半部分重，需要托盘整体向上移动：
                    //否则如果"托盘的Y方向力矩"大于0，并且入参"预规划托盘Bean"的"上侧剩余行数"大于等于2，
                    //设置入参"预规划托盘Bean"的"托盘向上移动的行数"为1。
                    else if (prePlanPallet.getPalletTorqueY() > 0 && prePlanPallet.getTopRemainingRows() >= 2) {
                        prePlanPallet.setPalletMoveToTopRows(1);
                    }
                    //C.否则，说明无法移动托盘，设置"Y方向是否移动完成"为true。
                    else {
                        isYMoveFinished = true;
                    }
                }
            }

            //③　如果入参"预规划托盘Bean"的"托盘向上移动的行数"或者"托盘向右移动的列数"不为0，调用"移动托盘更新托盘和型号摞位置数据"方法。
            if (prePlanPallet.getPalletMoveToTopRows() != 0 || prePlanPallet.getPalletMoveToRightCols() != 0) {
                movePalletAndUpdatePosition(CPLWaitToStackModelPiles, prePlanPallet);
            }
        }
    }

    /**
     * 3.3.1.1.5.1移动托盘更新托盘和型号摞位置数据
     * 方法名称：movePalletAndUpdatePosition
     * 输入参数：
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * 无
     */
    public void movePalletAndUpdatePosition(List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles, CPLPrePlanPallet prePlanPallet) {
        //(1)定义变量"托盘向上移动的行数"、"托盘向右移动的列数"，设置为入参"预规划托盘Bean"的"托盘向上移动的行数"和"托盘向右移动的列数"。
        int moveRows = prePlanPallet.getPalletMoveToTopRows();
        int moveCols = prePlanPallet.getPalletMoveToRightCols();

        //(2)更新托盘中型号摞位置。遍历入参"预分配型号摞列表"，对每个型号摞更新以下信息：
        for (CPLWaitToStackModelPile pile : CPLWaitToStackModelPiles) {
            //开始行号：开始行号+托盘向上移动的行数
            pile.setStartRow(pile.getStartRow() + moveRows);
            //开始列号：开始列号-托盘向右移动的列数
            pile.setStartCol(pile.getStartCol() - moveCols);
            //结束行号：结束行号+托盘向上移动的行数
            pile.setEndRow(pile.getEndRow() + moveRows);
            //结束列号：结束列号-托盘向右移动的列数
            pile.setEndCol(pile.getEndCol() - moveCols);
        }

        //(3)更新入参"预规划托盘Bean"的相关属性，更新属性说明：
        //托盘向上移动的行数：0
        prePlanPallet.setPalletMoveToTopRows(0);
        //托盘向右移动的列数：0
        prePlanPallet.setPalletMoveToRightCols(0);
        //左侧剩余列数：左侧剩余列数-托盘向右移动的列数
        prePlanPallet.setLeftRemainingCols(prePlanPallet.getLeftRemainingCols() - moveCols);
        //右侧剩余列数：右侧剩余列数+托盘向右移动的列数
        prePlanPallet.setRightRemainingCols(prePlanPallet.getRightRemainingCols() + moveCols);
        //上方剩余行数：上方剩余行数+托盘向上移动的行数
        prePlanPallet.setTopRemainingRows(prePlanPallet.getTopRemainingRows() + moveRows);
        //下方剩余行数：下方剩余行数-托盘向上移动的行数
        prePlanPallet.setBottomRemainingRows(prePlanPallet.getBottomRemainingRows() - moveRows);
    }


    /**
     * 3.3.1.1.6移动工件摞调平衡
     * 输入参数：
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * 无
     */
    /**
     * 3.3.1.1.6移动工件摞调平衡
     * 输入参数：
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * 无
     */
    public void moveModelPilesToBalance(List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles, CPLPrePlanPallet prePlanPallet) {
        //(1)定义变量"X方向是否移动完成"、"Y方向是否移动完成"，默认值为false。
        boolean isXMoveFinished = false;
        boolean isYMoveFinished = false;

        //(2)定义变量"X方向型号摞索引列表"、"Y方向型号摞索引列表"，默认值为null。
        List<Integer[]> xDirectionPileIndexList = null;
        List<Integer[]> yDirectionPileIndexList = null;

        //(3)创建while循环，循环条件："X方向是否移动完成"为false或者"Y方向是否移动完成"为false。在循环中执行以下逻辑：
        while (!isXMoveFinished || !isYMoveFinished) {
            //①　如果"X方向是否移动完成"为false，执行以下逻辑：
            if (!isXMoveFinished) {
                //1)调用"计算托盘力矩"方法，用以更新入参"预规划托盘Bean"的"X方向力矩"。
                calculatePalletTorque(CPLWaitToStackModelPiles, prePlanPallet, 'X');

                //2)如果绝对值（入参"预规划托盘Bean"的"X方向力矩"）小于等于入参"预规划托盘Bean"的"允许水平偏载扭矩"，
                //说明不需要在水平方向调整工件，设置"X方向是否移动完成"为true。否则，说明需要在水平方向调整工件。执行以下逻辑：
                if (Math.abs(prePlanPallet.getPalletTorqueX()) <= prePlanPallet.getAllowHorizontalOffsetLoad()) {
                    isXMoveFinished = true;
                } else {
                    //A.如果"X方向型号摞索引列表"为空，通过lambda表达式从入参"预分配型号摞列表"取出当前索引和"开始列号"
                    //组织成int[2]{当前索引，开始列号}数组，添加到"X方向型号摞索引列表"中。
                    //对"X方向型号摞索引列表"按照"开始列号"正序排序。
                    if (xDirectionPileIndexList == null) {
                        xDirectionPileIndexList = new ArrayList<>();
                        for (int i = 0; i < CPLWaitToStackModelPiles.size(); i++) {
                            CPLWaitToStackModelPile pile = CPLWaitToStackModelPiles.get(i);
                            xDirectionPileIndexList.add(new Integer[]{i, pile.getStartCol()});
                        }
                        // 按照开始列号正序排序
                        xDirectionPileIndexList.sort(Comparator.comparingInt(arr -> arr[1]));
                    }

                    //B.托盘右半部分重，需要向左移动工件：如果"托盘的X方向力矩"大于0，
                    //调用"移动工件"方法，向左移动工件，使用"X方向型号摞索引列表"。
                    //如果返回值为false，设置"X方向是否移动完成"为true。
                    if (prePlanPallet.getPalletTorqueX() > 0) {
                        if (!movePartPile(4, xDirectionPileIndexList, CPLWaitToStackModelPiles, prePlanPallet)) {
                            isXMoveFinished = true;
                        }
                    }
                    //C.托盘左半部分重，需要向右移动工件：否则如果"托盘的X方向力矩"小于0，
                    //调用"移动工件"方法，向右移动工件，使用"X方向型号摞索引列表"。
                    //如果返回值为false，设置"X方向是否移动完成"为true。
                    else if (prePlanPallet.getPalletTorqueX() < 0) {
                        if (!movePartPile(2, xDirectionPileIndexList, CPLWaitToStackModelPiles, prePlanPallet)) {
                            isXMoveFinished = true;
                        }
                    }
                }
            }

            //②　如果"Y方向是否移动完成"为false，执行以下逻辑：
            if (!isYMoveFinished) {
                //1)调用"计算托盘力矩"方法，更新入参"预规划托盘Bean"的"Y方向力矩"。
                this.calculatePalletTorque(CPLWaitToStackModelPiles, prePlanPallet, 'Y');

                //2)如果绝对值（入参"预规划托盘Bean"的"Y方向力矩"）小于等于入参"预规划托盘Bean"的"允许垂直偏载扭矩"，
                //说明不需要在垂直方向调整托盘，设置"Y方向是否移动完成"为true。否则，说明需要在垂直方向调整托盘。执行以下逻辑：
                if (Math.abs(prePlanPallet.getPalletTorqueY()) <= prePlanPallet.getAllowVerticalOffsetLoad()) {
                    isYMoveFinished = true;
                } else {
                    //A.如果"Y方向型号摞索引列表"为空，通过lambda表达式从入参"预分配型号摞列表"取出当前索引和"开始行号"
                    //组织成int[2]{当前索引，开始行号}数组，添加到"Y方向型号摞索引列表"中。
                    //对"Y方向型号摞索引列表"按照"开始行号"正序排序。
                    if (yDirectionPileIndexList == null) {
                        yDirectionPileIndexList = new ArrayList<>();
                        for (int i = 0; i < CPLWaitToStackModelPiles.size(); i++) {
                            CPLWaitToStackModelPile pile = CPLWaitToStackModelPiles.get(i);
                            yDirectionPileIndexList.add(new Integer[]{i, pile.getStartRow()});
                        }
                        // 按照开始行号正序排序
                        yDirectionPileIndexList.sort(Comparator.comparingInt(arr -> arr[1]));
                    }

                    //B.托盘下半部分重，需要向上移动工件：如果"托盘的Y方向力矩"小于0，
                    //调用"移动工件"方法，向上移动工件，使用"Y方向型号摞索引列表"。
                    //如果返回值为false，设置"Y方向是否移动完成"为true。
                    if (prePlanPallet.getPalletTorqueY() < 0) {
                        if (!movePartPile(1, yDirectionPileIndexList, CPLWaitToStackModelPiles, prePlanPallet)) {
                            isYMoveFinished = true;
                        }
                    }
                    //C.托盘上半部分重，需要向下移动工件：如果"托盘的Y方向力矩"大于0，
                    //调用"移动工件"方法，向下移动工件，使用"Y方向型号摞索引列表"。
                    //如果返回值为false，设置"Y方向是否移动完成"为true。
                    else if (prePlanPallet.getPalletTorqueY() > 0) {
                        if (!movePartPile(3, yDirectionPileIndexList, CPLWaitToStackModelPiles, prePlanPallet)) {
                            isYMoveFinished = true;
                        }
                    }
                }
            }
        }
    }

    /**
     * 3.3.1.1.6.1移动工件摞
     * 方法名称：movePartPile
     * 输入参数：
     * 移动方向 int direction 1向上，2向右，3向下，4向左
     * 预分配型号摞索引列表List<int[2]{型号摞索引，型号摞开始行号/列号}> preModlePileIndexList（按照行号/列号从小到大的型号摞索引列表）
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * boolean 是否移动成功
     */
    public boolean movePartPile(int direction, List<Integer[]> preModlePileIndexList, List<CPLWaitToStackModelPile> CPLWaitToStackModelPiles, CPLPrePlanPallet prePlanPallet) {
        //(1)遍历入参"预分配型号摞索引列表"，循环变量为"当前记录索引"。
        //循环初始值：如果入参"移动方向"为"2向右"或者"3向下"，需要列表从后向前遍历，设置为入参"预分配型号摞索引列表"的长度-1。否则，设置为0。
        //循环结束值：如果入参"移动方向"为"2向右"或者"3向下"，需要列表从后向前遍历，设置为0。否则，设置为入参"预分配型号摞索引列表"的长度-1。
        //循环步进值：如果入参"移动方向"为"2向右"或者"3向下"，需要列表从后向前遍历，设置为-1。否则，设置为1。
        //对于每个型号摞索引执行以下逻辑：
        int startIndex = (direction == 2 || direction == 3) ? preModlePileIndexList.size() - 1 : 0;
        int endIndex = (direction == 2 || direction == 3) ? 0 : preModlePileIndexList.size() - 1;
        int step = (direction == 2 || direction == 3) ? -1 : 1;

        for (int i = startIndex; (step > 0) ? i <= endIndex : i >= endIndex; i += step) {
            //①　获取"型号摞索引"，当前记录数组的第一项。
            Integer[] currentIndexArray = preModlePileIndexList.get(i);
            int pileIndex = currentIndexArray[0];

            //②　获取"预分配型号摞"，通过入参"预分配型号摞列表"取索引为"型号摞索引"的值。
            CPLWaitToStackModelPile currentPile = CPLWaitToStackModelPiles.get(pileIndex);
            int partRows = currentPile.getPartRows();
            int partCols = currentPile.getPartCols();

            //③　临时移动"预分配型号摞"。
            //定义变量"开始行号"、"开始列号"、"结束行号"、"结束列号"，默认设置为"预分配型号摞"的"开始行号"、"开始列号"、"结束行号"、"结束列号"。
            int tempStartRow = currentPile.getStartRow();
            int tempStartCol = currentPile.getStartCol();
            int tempEndRow = currentPile.getEndRow();
            int tempEndCol = currentPile.getEndCol();

            //如果入参"移动方向"为1向上，设置"开始行号"和"结束行号"自减1。
            if (direction == 1) {
                tempStartRow--;
                tempEndRow--;
            }
            //如果入参"移动方向"为2向右，设置"开始列号"和"结束列号"自加1。
            else if (direction == 2) {
                tempStartCol++;
                tempEndCol++;
            }
            //如果入参"移动方向"为3向下，设置"开始行号"和"结束行号"自加1。
            else if (direction == 3) {
                tempStartRow++;
                tempEndRow++;
            }
            //如果入参"移动方向"为4向左，设置"开始列号"和"结束列号"自减1。
            else if (direction == 4) {
                tempStartCol--;
                tempEndCol--;
            }

            //④　判断是否可以移动，调用"判断工件网格是否可以使用"方法。如果返回数组索引0的值不为0，说明不可以移动当前"预分配型号摞"，跳过当前型号摞，继续尝试下一型号摞。
            int[] checkPartGridUsable = this.checkPartGridUsable(CPLWaitToStackModelPiles, pileIndex, prePlanPallet, tempStartRow, tempStartCol,
                    tempEndRow, tempEndCol, partRows, partCols);
            if (checkPartGridUsable[0] != 0) {
                continue;
            }


            //⑤　更新"预分配型号摞"的"开始行号"、"开始列号"、"结束行号"、"结束列号"为"开始行号"变量、"开始列号"变量、"结束行号"变量、"结束列号"变量。
            currentPile.setStartRow(tempStartRow);
            currentPile.setStartCol(tempStartCol);
            currentPile.setEndRow(tempEndRow);
            currentPile.setEndCol(tempEndCol);

            //⑥　返回true，结束处理。
            return true;
        }

        //(2)返回false。
        return false;
    }


    /**
     * 为工件摞分配工件
     *
     * @param palletPreAllocatePartRealtimesList 三级工位待抓取的工件列表
     * @param cplWaitToStackModelPileList        预分配型号摞列表
     * @param cplPrePlanPallet                   预规划托盘
     */
    public void assignPart(List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList, List<CPLWaitToStackModelPile> cplWaitToStackModelPileList
            , CPLPrePlanPallet cplPrePlanPallet, Station station3) {
        String taskNo = palletPreAllocatePartRealtimesList.get(0).getTask_no();
        Tasks tasks = receiveTaskService.findByID(taskNo);
        double steelLength = tasks.getSteel_length();//钢板长度
        double steelWidth = tasks.getSteel_width();//钢板宽度

        //(1)对入参“三级工位待抓取的工件列表”排序，按照抓取点到达钢板边缘距离正序排序。
        //其中“抓取点到达钢板边缘距离”为抓取点X坐标、抓取点Y坐标、钢板长度-抓取点X坐标、钢板宽度-抓取点Y坐标四个值中的最小值。
        palletPreAllocatePartRealtimesList.sort((part1, part2) -> {
            double distance1 = calculateGrabEdgeDistance(part1, steelLength, steelWidth);
            double distance2 = calculateGrabEdgeDistance(part2, steelLength, steelWidth);
            return Double.compare(distance1, distance2);
        });

        int palletRows = cplPrePlanPallet.getPalletRows();//托盘行数
        int palletCols = cplPrePlanPallet.getPalletCols();//托盘列数
        int palletStrategy = cplPrePlanPallet.getPalletStrategy();//码盘策略

        //(2)对入参“预分配型号摞列表”排序，按照工件到托盘边缘距离正序排序。
        //其中“工件到托盘边缘距离”为，开始行号、开始列号、托盘行数-结束行号、托盘列数-结束列数四个值中的最小值。
        cplWaitToStackModelPileList.sort((part1, part2) -> {
            double distance1 = calculatePartEdgeDistance(part1, palletRows, palletCols);
            double distance2 = calculatePartEdgeDistance(part2, palletRows, palletCols);
            return Double.compare(distance1, distance2);
        });

        //(3)遍历入参“预分配型号摞列表”，对于每条型号摞执行以下逻辑：
        loop:
        for (CPLWaitToStackModelPile cplWaitToStackModelPile : cplWaitToStackModelPileList) {
            String stackPartModel = cplWaitToStackModelPile.getPartModel();//当前型号摞的“工件型号”
            String stackPartFlow = cplWaitToStackModelPile.getPartFlow();//当前型号摞的“工件流向”
            String palletPostStackPartId = cplWaitToStackModelPile.getPalletPostStackPartId();//托盘已码放工件记录id
            String palletBasicId = cplWaitToStackModelPile.getPalletBasicId();//托盘基础信息实体ID
            List<ModelPilePart> partInfoList = cplWaitToStackModelPile.getPartInfoList();//工件信息列表
            double partThickness = cplWaitToStackModelPile.getPartThickness();//单工件厚度
            double partWeight = cplWaitToStackModelPile.getPartWeight();//单工件重量
            double putAngle = cplWaitToStackModelPile.getPutAngle();//放置角度
            int startRow = cplWaitToStackModelPile.getStartRow();//开始行号
            int startCol = cplWaitToStackModelPile.getStartCol();//开始行号

            PalletBasic palletBasic = palletBasicService.findByID(palletBasicId);

            //①　定义变量“托盘已码放工件信息表实体”，属性设置说明：
            //放置工件角度：当前型号摞的“放置角度”
            // 工件第一个网格行号：当前型号摞的“开始行号”
            // 工件第一个网格列号：当前型号摞的“开始列号”
            PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
            palletPostStackPart.setPlace_angle(putAngle);
            palletPostStackPart.setFirst_grid_row(startRow);
            palletPostStackPart.setFirst_grid_column(startCol);
            palletPostStackPart.setPre_palletized_height(0.0);
            palletPostStackPart.setPalletized_height(0.0);
            StandardParts standardParts = standardPartsService.findByField("part_model", stackPartModel);
            //②　遍历“三级工位待抓取的工件列表”，对于每条待抓取工件执行以下逻辑：
            for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : palletPreAllocatePartRealtimesList) {
                String partModel = palletPreAllocatePartRealtimes.getPart_model();//工件型号
                int allocated = palletPreAllocatePartRealtimes.getAllocated();//分配状态
                String partFlow = palletPreAllocatePartRealtimes.getPart_flow();//工件流向
                String casingPartId = palletPreAllocatePartRealtimes.getCasing_part_id();//套料图工件ID
                String sortStation = palletPreAllocatePartRealtimes.getSort_station();//三级分拣工位编号

                CasingPart casingPart = casingPartService.findByID(casingPartId);

                //1)如果当前待抓取工件的“工件型号”与当前型号摞的“工件型号”不相同，跳过当前待抓取工件。
                if (!stackPartModel.equals(partModel)) continue;

                //2)如果当前待抓取工件的“分配状态”不为“0未分配”，跳过当前待抓取工件。
                if (allocated != 0) continue;

                //3)如果入参“预规划托盘Bean”的“码盘策略”为“4按工件流向码盘”，并且当前待抓取工件的“工件流向”不为当前型号摞的“工件流向”，跳过当前待抓取工件。
                if (palletStrategy == 4 && !partFlow.equals(stackPartFlow)) continue;

                //4)获取“托盘中工件位置”，通过调用“验证托盘工件位置是否可码放”方法获取。如果“托盘中工件位置”的“端拾器放置高度”小于等于0，说明不可以码放，跳过当前待抓取工件。
                PartInPallet partInPallet = palletizerStrategy4.verifyPositionUsable(standardParts, palletPostStackPart, palletBasic, casingPart, station3);
                double suckerPutHeight = partInPallet.getSuckerPutHeight();//端拾器放置高度
                int firstGridRow = cplWaitToStackModelPile.getStartRow();//托盘中工件占用网格第一行行号
                int firstGridColumn = cplWaitToStackModelPile.getStartCol();//托盘中工件占用网格第一列列号
                JSONObject partGridDataJson = partInPallet.getPartGridDataJson();
                FindPalletPositionResultEnum findPalletPositionResultEnum = partInPallet.getFindResult();//查找托盘位置结果
                double palletBorderHeight = partInPallet.getPalletBorderHeight();//托盘边框高度

                double putX = partGridDataJson.getDoubleValue("putX");//端拾器1基于工件左上角的放置点坐标X 工件存在旋转时需要内部进行坐标转换
                double putY = partGridDataJson.getDoubleValue("putY");//端拾器1基于工件左上角的放置点坐标Y
                double placeAngle = partGridDataJson.getDoubleValue("placeAngle");//0°工件顺时针放置角度 标准工件为0°、90°、180°或270°，对于联抬工件，第一个角度可能不是0°。
                double placeSuckerAngle = partGridDataJson.getDoubleValue("placeSuckerAngle");//端拾器1放置工件端拾器旋转角度


                if (suckerPutHeight <= 0) continue;

                //5)设置当前待抓取工件的码放信息，执行以下逻辑：
                //A.获取“工件码放坐标数组”，通过调用“计算码放坐标”方法获取。
                double[] partStackcoordinates = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn, putX, putY, 0, 0, placeAngle, palletBasic);

                //B.在当前待抓取工件中添加“放置点x”、“放置点y”、“放置工件端拾器旋转角度”和“最小放置高度”属性。并将当前待抓取工件添加到“工件信息列表”中。当前待抓取工件增加属性说明：
                //放置点x：“工件码放坐标数组”的第三个元素
                // 放置点y：“工件码放坐标数组”的第四个元素
                // 放置工件端拾器旋转角度：“托盘中工件位置”中“工件放置参数（partGridDataJson）”属性的“端拾器1放置工件端拾器旋转角度”
                // 最小放置高度：如果“托盘中工件位置”的“查找托盘位置结果”为“端拾器碰边框”设置为“托盘中工件位置”的“托盘边框高度”。否则，设置为0
                ModelPilePart modelPilePart = new ModelPilePart();
                BeanUtils.copyProperties(palletPreAllocatePartRealtimes, modelPilePart);
                modelPilePart.setPartTopLeftX(partStackcoordinates[0]);
                modelPilePart.setPartTopLeftY(partStackcoordinates[1]);
                modelPilePart.setPutX(partStackcoordinates[2]);
                modelPilePart.setPutY(partStackcoordinates[3]);
                modelPilePart.setPutRotationAngle(placeSuckerAngle);
                if (findPalletPositionResultEnum == FindPalletPositionResultEnum.SUCKER_HIT_BORDER) {
                    modelPilePart.setMinPutHeight(palletBorderHeight);
                } else {
                    modelPilePart.setMinPutHeight(0);
                }

                //6)设置当前待抓取工件的“分配状态”为“1已分配”。
                modelPilePart.setAllocated(1);
                palletPreAllocatePartRealtimes.setAllocated(1);

                //7)将当前待抓取工件添加到当前型号摞的“工件列表”中。
                partInfoList.add(modelPilePart);

                //8)如果当前型号摞的“工件列表”长度为当前型号摞的“工件数量”，跳出“三级工位待抓取的工件列表”的遍历。
                if (partInfoList.size() == cplWaitToStackModelPile.getPartQty()) continue loop;
            }

            //③　设置当前型号摞的“工件数量”为“工件列表”长度，“摞高度”为“工件数量”*“单工件厚度”，“摞重量”为“工件数量”*“单工件重量”。
            cplWaitToStackModelPile.setPartQty(partInfoList.size());
            cplWaitToStackModelPile.setPileHeight(cplWaitToStackModelPile.getPartQty() * partThickness);
            cplWaitToStackModelPile.setPileWeight(cplWaitToStackModelPile.getPartQty() * partWeight);

            //④　如果当前型号摞的“工件数量”为0，设置当前型号摞的“托盘基础信息实体ID”为空，“工件位置号”为0。
            if (cplWaitToStackModelPile.getPartQty() == 0) {
                cplWaitToStackModelPile.setPalletBasicId("");
                cplWaitToStackModelPile.setPartPositionNo(0);
            }
        }

        //(4)对入参“预分配型号摞列表”倒序轮询，删除所有“工件位置号”为0的型号摞。
        for (int i = 0; i < cplWaitToStackModelPileList.size(); i++) {
            CPLWaitToStackModelPile cplWaitToStackModelPile = cplWaitToStackModelPileList.get(i);
            if (cplWaitToStackModelPile.getPartPositionNo() == 0) {
                cplWaitToStackModelPileList.remove(i);
                i--;
            }
        }
    }

    //计算“抓取点到达钢板边缘距离”
    private static double calculateGrabEdgeDistance(PalletPreAllocatePartRealtimes part, double steelLength, double steelWidth) {
        double grabPointX = part.getGrab_x_steel();
        double grabPointY = part.getGrab_y_steel();

        return Math.min(Math.min(grabPointX, grabPointY),
                Math.min(steelLength - grabPointX, steelWidth - grabPointY));
    }

    //计算“工件到托盘边缘距离”
    private static int calculatePartEdgeDistance(CPLWaitToStackModelPile part, int palletRows, int palletCols) {
        int startRow = part.getStartRow();
        int startCol = part.getStartCol();
        int endRow = part.getEndRow();
        int endCol = part.getEndCol();

        return Math.min(Math.min(startRow, startCol),
                Math.min(palletRows - endRow, palletCols - endCol));
    }


    /**
     * 计算托盘力矩
     *
     * @param cplWaitToStackModelPileList 预分配型号摞列表
     * @param cplPrePlanPallet            预规划托盘Bean
     * @param computeTorqueDirection      计算力矩方向char（X方向，Y方向，A两个方向）
     */
    public void calculatePalletTorque(List<CPLWaitToStackModelPile> cplWaitToStackModelPileList, CPLPrePlanPallet cplPrePlanPallet, char computeTorqueDirection) {
        int part_interval = StringUtils.getIntegerValue(stationService.getParam("part_interval"));//工件间安全距离

        String palletBasicId = cplPrePlanPallet.getPalletBasicId();
        PalletBasic palletBasic = palletBasicService.findByID(palletBasicId);
        String palletTypeId = palletBasic.getPallet_type_id();
        PalletType palletType = palletTypeService.findByID(palletTypeId);
        Double length = palletType.getLength();//托盘长度
        Double width = palletType.getWidth();//托盘宽度

        //(1)定义变量“X方向力矩”、“Y方向力矩”，默认值为0。
        double xDirectionTorque = 0.0;
        double yDirectionTorque = 0.0;
        double palletizedWeight = 0.0; //已码盘重量
        //(2)计算每个工件的力矩，同时更新托盘的X、Y方向力矩。遍历入参“预分配型号摞列表”，对于每个型号摞执行以下逻辑：
        for (CPLWaitToStackModelPile cplWaitToStackModelPile : cplWaitToStackModelPileList) {
            int partPositionNo = cplWaitToStackModelPile.getPartPositionNo();//工件位置号
            String stackPalletBasicId = cplWaitToStackModelPile.getPalletBasicId();//托盘基础信息实体ID
            int startCol = cplWaitToStackModelPile.getStartCol();//开始列号
            int startRow = cplWaitToStackModelPile.getStartRow();//开始行号
            double coreX = cplWaitToStackModelPile.getCoreX();//重心相对于工件左上角的X坐标
            double coreY = cplWaitToStackModelPile.getCoreY();//重心相对于工件左上角的Y坐标
            double pileWeight = cplWaitToStackModelPile.getPileWeight();//摞重量

            //①　如果当前型号摞的“工件位置号”为0，跳过当前数据。
            if (partPositionNo == 0) continue;

            //②　如果当前型号摞的“托盘基础信息实体ID”不为入参“预规划托盘Bean”的“托盘基础信息实体ID”，跳过当前数据。
            if (!palletBasicId.equals(stackPalletBasicId)) continue;
            //计算托盘的所有工件重量总和
            palletizedWeight += pileWeight;
            //③　如果入参“计算力矩方向”为“X方向”或者“A两个方向”，执行以下逻辑：
            if (computeTorqueDirection == 'X' || computeTorqueDirection == 'A') {
                //1)当前型号摞X方向力矩 = （（“开始列号”-1）*“系统参数工件间安全距离”-“托盘长度”/2 +“重心相对于工件左上角的X坐标”）*摞重量
                double stackXDirectionTorque = ((startCol - 1) * part_interval - length / 2 + coreX) * pileWeight;

                //2)将当前型号摞的“X方向力矩”设置为“当前型号摞X方向力矩”。
                cplWaitToStackModelPile.setPileTorqueX(stackXDirectionTorque);

                //3)“X方向力矩”变量累加“当前型号摞X方向力矩”。
                xDirectionTorque += stackXDirectionTorque;
            }

            //④　如果入参“计算力矩方向”为“Y方向”或者“A两个方向”，执行以下逻辑：
            if (computeTorqueDirection == 'Y' || computeTorqueDirection == 'A') {
                //1)当前型号摞Y方向力矩 = （“托盘宽度”/2 -（“开始行号”-1）*“系统参数工件间安全距离”-“重心相对于工件左上角的Y坐标”）*摞重量
                double stackYDirectionTorque = (width / 2 - (startRow - 1) * part_interval - coreY) * pileWeight;

                //将当前型号摞的“Y方向力矩”设置为“当前型号摞Y方向力矩”
                cplWaitToStackModelPile.setPileTorqueY(stackYDirectionTorque);

                //3)“Y方向力矩”变量累加“当前型号摞Y方向力矩”
                yDirectionTorque += stackYDirectionTorque;
            }
        }

        cplPrePlanPallet.setPalletizedWeight(palletizedWeight);
        //(3)如果入参“计算力矩方向”为“X方向”或者“A两个方向”，将入参“预规划托盘Bean”的“X方向力矩”设置为“X方向力矩”变量。
        if (computeTorqueDirection == 'X' || computeTorqueDirection == 'A') {
            cplPrePlanPallet.setPalletTorqueX(xDirectionTorque);
        }

        //(4)如果入参“计算力矩方向”为“Y方向”或者“A两个方向”，将入参“预规划托盘Bean”的“Y方向力矩”设置为“Y方向力矩”变量。
        if (computeTorqueDirection == 'Y' || computeTorqueDirection == 'A') {
            cplPrePlanPallet.setPalletTorqueY(yDirectionTorque);
        }
    }


    /**
     * 判断工件网格是否可以使用
     *
     * @param cplWaitToStackModelPileList 待码放型号摞列表
     * @param index                       待码放型号摞Bean的索引
     * @param cplPrePlanPallet            预规划托盘Bean
     * @param startRow                    开始行号
     * @param startCol                    开始列号
     * @param endRow                      结束行号
     * @param endCol                      结束列号
     * @return int[0]占用工件的开始行号，int[1]占用工件的开始列号，int[2]占用工件的结束行号，int[3]占用工件的结束列号
     */
    public int[] checkPartGridUsable(List<CPLWaitToStackModelPile> cplWaitToStackModelPileList, int index, CPLPrePlanPallet cplPrePlanPallet,
                                     int startRow, int startCol, int endRow, int endCol, int partRows, int partCols) {
        //(1)将工件向外扩一圈，保证留出安全距离。设置入参“开始行号”自减1、“开始列号”自减1、“结束行号”自加1、“结束列号”自加1。
        startRow = startRow - 1;
        startCol = startCol - 1;
        endRow = endRow + 1;
        endCol = endCol + 1;

        int palletCols = cplPrePlanPallet.getPalletCols();//托盘列数
        int palletRows = cplPrePlanPallet.getPalletRows();//托盘行数
        String basicId = cplPrePlanPallet.getPalletBasicId();//托盘基础信息实体ID

        //(1)获取“待码放型号摞Bean”，从入参“待码放型号摞列表”中取索引为入参“待码放型号摞Bean的索引”的记录。
        CPLWaitToStackModelPile cplWaitToStackModelPile = cplWaitToStackModelPileList.get(index);

        int[] returnInt = new int[4];

        //(2)判断是否超出托盘。
        //①　判断上方是否超出托盘。如果入参“开始行号”小于2，返回托盘的开始行列和结束行列。结束处理。
        if (startRow < 1) {
            returnInt[0] = 1;
            returnInt[1] = 1;
            returnInt[2] = palletRows;
            returnInt[3] = palletCols;
            return returnInt;
        }

        //②　判断右侧是否超出托盘。如果入参“结束列号”大于等于“预规划托盘Bean”的“托盘列数”，返回托盘的开始行列和结束行列。结束处理。
        if (endCol >= palletCols) {
            returnInt[0] = 1;
            returnInt[1] = 1;
            returnInt[2] = palletRows;
            returnInt[3] = palletCols;
            return returnInt;
        }

        //③　判断下方是否超出托盘，如果入参“结束行号”大于等于“预规划托盘Bean”的“托盘行数”，返回托盘的开始行列和结束行列。结束处理。
        if (endRow >= palletRows) {
            returnInt[0] = 1;
            returnInt[1] = 1;
            returnInt[2] = palletRows;
            returnInt[3] = palletCols;
            return returnInt;
        }

        //④　判断左侧是否超出托盘，如果入参“开始列号”小于2，返回托盘的开始行列和结束行列。结束处理。
        if (startCol < 1) {
            returnInt[0] = 1;
            returnInt[1] = 1;
            returnInt[2] = palletRows;
            returnInt[3] = palletCols;
            return returnInt;
        }

        //(3)判断是否与托盘中工件摞重合。遍历入参“待码放型号摞列表”，执行以下逻辑：

        for (int i = 0; i < cplWaitToStackModelPileList.size(); i++) {
            CPLWaitToStackModelPile waitToStackModelPile = cplWaitToStackModelPileList.get(i);
            int partPositionNo = waitToStackModelPile.getPartPositionNo();//工件位置号
            String palletBasicId = waitToStackModelPile.getPalletBasicId();//托盘基础信息实体ID
            int stackStartRow = waitToStackModelPile.getStartRow();//开始行号
            int stackStartCol = waitToStackModelPile.getStartCol();//开始列号
            int stackEndRow = waitToStackModelPile.getEndRow();//结束行号
            int stackEndCol = waitToStackModelPile.getEndCol();//结束列号

            //①　如果当前型号摞的“工件位置号”为0，跳过当前数据。
            if (partPositionNo == 0) continue;

            //②　如果当前型号摞的“托盘基础信息实体ID”不为入参“预规划托盘Bean”的“托盘基础信息实体ID”，跳过当前数据。
            if (!basicId.equals(palletBasicId)) continue;

            //③　如果入参“待码放型号摞Bean的索引”为当前型号摞索引，跳过当前数据。
            if (index == i) continue;

            // 检查行方向是否重叠
            boolean rowOverlap = (startRow <= stackEndRow) && (stackStartRow <= endRow);
            // 检查列方向是否重叠
            boolean colOverlap = (startCol <= stackEndCol) && (stackStartCol <= endCol);
            if(rowOverlap && colOverlap){
                returnInt[0] = stackStartRow;
                returnInt[1] = stackStartCol;
                returnInt[2] = stackEndRow;
                returnInt[3] = stackEndCol;
                return returnInt;
            }
        }

        //(4)返回开始行列和结束行列都为0。
        returnInt[0] = 0;
        returnInt[1] = 0;
        returnInt[2] = 0;
        returnInt[3] = 0;
        return returnInt;
    }


    /**
     * 尝试左上码放工件摞
     *
     * @param cplPrePlanPallet            预规划托盘Bean
     * @param cplWaitToStackModelPileList 待码放型号摞列表
     * @param index                       尝试型号摞索引
     * @param putAngle                    尝试型号摞放置角度
     * @return 尝试结果 true尝试成功，false尝试失败
     */
    public boolean tryPlanLeftTopModelPile(CPLPrePlanPallet cplPrePlanPallet, List<CPLWaitToStackModelPile> cplWaitToStackModelPileList, int index, double putAngle) {
        int palletCols = cplPrePlanPallet.getPalletCols();//托盘列数
        int palletRows = cplPrePlanPallet.getPalletRows();//托盘行数
        // int leftRemainingCols = cplPrePlanPallet.getLeftRemainingCols();//左侧剩余列数
        // int bottomRemainingRows = cplPrePlanPallet.getBottomRemainingRows();//下方剩余行数
        // int rightRemainingCols = cplPrePlanPallet.getRightRemainingCols();//右侧剩余列数
        // int topRemainingRows = cplPrePlanPallet.getTopRemainingRows();//上方剩余行数
        String palletBasicId = cplPrePlanPallet.getPalletBasicId();//托盘基础信息实体ID

        //(1)定义变量“托盘向上移动行数”、“托盘向右移动列数”，默认值为0。
        int palletUpMoveRow = 0;
        int palletRightMovecol = 0;

        //(2)获取“当前尝试工件摞”，通过入参“待码放型号摞列表”获取索引为入参“尝试型号摞索引”数据。
        CPLWaitToStackModelPile cplWaitToStackModelPile = cplWaitToStackModelPileList.get(index);
        int partRows = cplWaitToStackModelPile.getPartRows();//标准工件跨行数
        int partCols = cplWaitToStackModelPile.getPartCols();//标准工件跨列数

        //(3)定义变量“工件摞跨行数”、“工件摞跨列数”。
        int partStackRow = 0;
        int partStackcol = 0;

        //如果入参“尝试型号摞放置角度”为0度或180度，设置“工件摞跨行数”为“当前尝试工件摞”的“标准工件跨行数”、“工件摞跨列数”为“当前尝试工件摞”的“标准工件跨列数”。
        if (putAngle == 0 || putAngle == 180) {
            partStackRow = partRows;
            partStackcol = partCols;
        } else {
            //否则，设置“工件摞跨行数”为“当前尝试工件摞”的“标准工件跨列数”、“工件摞跨列数”为“当前尝试工件摞”的“标准工件跨行数”。
            partStackRow = partCols;
            partStackcol = partRows;
        }

        //(4)获取“基准工件摞”，通过入参“待码放型号摞列表”获取第一条数据。
        CPLWaitToStackModelPile firstCplWaitToStackModelPile = cplWaitToStackModelPileList.get(0);


        //(5)创建向外扩展查找摞循环，循环变量为“扩展圈数”，初始值为2，步进值为1。循环条件为：“基准工件摞”开始行号 -
        // “扩展圈数”大于等于0或者“基准工件摞”结束列号+“扩展圈数”小于入参“预规划托盘Bean”的“托盘列数”。在循环中执行以下逻辑：
        int expandCount = 2;//扩展圈数
        while (true) {
            int startRow = firstCplWaitToStackModelPile.getStartRow();//开始行号
            int startCol = firstCplWaitToStackModelPile.getStartCol();//开始列号
            int endRow = firstCplWaitToStackModelPile.getEndRow();
            int endCol = firstCplWaitToStackModelPile.getEndCol();

            if (!((startRow - expandCount >= 0) || (endCol + expandCount < palletCols))) {
                break;
            }

            //①　获取“循环开始行号”、“循环结束行号”、“循环开始列号”、“循环结束列号”。
            //循环开始行号= “基准工件摞”的“开始行号”-“扩展圈数”-“工件摞跨行数”+1
            int loopStartRow = startRow - expandCount - partStackRow + 1;

            //循环结束行号=循环开始行号
            int loopEndRow = loopStartRow;

            //循环开始列号 = “基准工件摞”的“开始列号”
            int loopStartCol = startCol;

            //循环结束列号 = “基准工件摞”的“结束列号” + “扩展圈数”
            int loopEndCol = endCol + expandCount;

            //②　创建行循环，从循环开始行号到循环结束行号，“行步进值”为1
            for (int i = loopStartRow; i <= loopEndRow; i++) {
                //1)创建列循环，从循环开始列号到循环结束列号，“列步进值”为1
                for (int j = loopStartCol; j <= loopEndCol; j++) {
                    //A.判断工件是否超出托盘右侧。设置“托盘向右移动列数”变量为当前列号+“工件跨列数”-入参“预规划托盘Bean”的“托盘列数”。
                    int palletRightMoveCol = j + partStackcol - palletCols;

                    //如果“托盘向右移动列数”大于0且大于“预规划托盘Bean”的“左方剩余列数”，跳出列循环。
                    if (palletRightMoveCol > 0 && palletRightMoveCol > cplPrePlanPallet.getLeftRemainingCols()) break;

                    //如果“托盘向右移动列数”变量值小于0，设置为0
                    if (palletRightMoveCol < 0) {
                        palletRightMoveCol = 0;
                    }

                    //B.判断工件是否超出托盘上方。设置“托盘向上移动行数”变量为（2-“当前行号”）。
                    int palletTopMoveRow = 2 - i;

                    //如果“托盘向上移动行数”大于0且大于“预规划托盘Bean”的“下方剩余行数”，跳出列循环。
                    if (palletTopMoveRow > 0 && palletTopMoveRow > cplPrePlanPallet.getBottomRemainingRows()) break;

                    //如果“托盘向上移动行数”变量值小于0，设置为0。
                    if (palletTopMoveRow < 0) {
                        palletTopMoveRow = 0;
                    }

                    //C.如果“托盘向右移动列数”大于0，或者“托盘向上移动行数”大于0，
                    // 设置“预规划托盘Bean”的“托盘向上移动行数”和“托盘向右移动列数”为“托盘向上移动行数”和“托盘向右移动列数”变量，调用“移动托盘更新托盘和型号摞数据”方法。
                    if (palletRightMoveCol > 0 || palletTopMoveRow > 0) {
                        cplPrePlanPallet.setPalletMoveToTopRows(palletTopMoveRow);
                        cplPrePlanPallet.setPalletMoveToRightCols(palletRightMoveCol);

                        movePalletAndUpdatePosition(cplWaitToStackModelPileList, cplPrePlanPallet);
                    }

                    //D.临时将待码放型号摞放到此位置。定义变量“开始行号”、“开始列号”、“结束行号”、“结束列号”。
                    //开始行号 = 当前行号 + “托盘向上移动行数” 
                    // 结束行号 = “开始行号” + “工件摞跨行数”-1
                    // 开始列号 = 当前列号 - “托盘向右移动列数”
                    // 结束列号 = “开始列号” + “工件摞跨列数”-1
                    int temporaryStartRow = i + palletTopMoveRow;
                    int temporaryEndRow = temporaryStartRow + partStackRow - 1;
                    int temporaryStartCol = j - palletRightMoveCol;
                    int temporaryEndCol = temporaryStartCol + partStackcol - 1;

                    //F.判断工件摞是否可以放置，调用“判断工件网格是否可以使用”方法。
                    int[] ints = checkPartGridUsable(cplWaitToStackModelPileList, index, cplPrePlanPallet, temporaryStartRow, temporaryStartCol, temporaryEndRow, temporaryEndCol, partStackRow, partStackcol);
                    int occupyPartStartRow = ints[0];//占用工件的开始行号
                    int occupyPartEndRow = ints[2];//占用工件的结束行号
                    int occupyPartEndCol = ints[3];//占用工件的结束列号

                    //a.处理位置可以使用的情况。如果方法返回值的“占用工件的开始行号”为0，设置入参“预规划托盘Bean”和当前“待码放型号摞Bean”的相关属性。返回true（尝试成功），结束处理。
                    if (occupyPartStartRow == 0) {
                        //“预规划托盘Bean”更新属性说明：
                        //最大工件位置号：累加1
                        // 左侧剩余列数（开始列号从1开始）：如果（“开始列号” - 1）小于“预规划托盘Bean”的“左侧剩余列数”，设置为（“开始列号”-1）
                        // 右侧剩余列数：如果（“预规划托盘Bean”的“托盘列数” - “结束列号”）小于“预规划托盘Bean”的“右侧剩余列数”，设置为（“预规划托盘Bean”的“托盘列数” - “结束列号”）
                        // 上方剩余行数（开始行号从1开始）：如果（“开始行号” - 1）小于“预规划托盘Bean”的“上方剩余行数”，设置为（“开始行号”-1）
                        // 下方剩余行数：如果（“预规划托盘Bean”的“托盘行数” - “结束行号”）小于“预规划托盘Bean”的“下方剩余行数”，设置为（“预规划托盘Bean”的“托盘行数” - “结束行号”）
                        cplPrePlanPallet.setMaxPartPositionNo(cplPrePlanPallet.getMaxPartPositionNo() + 1);
                        if (temporaryStartCol - 2 < cplPrePlanPallet.getLeftRemainingCols()) {
                            cplPrePlanPallet.setLeftRemainingCols(temporaryStartCol - 2);
                        }
                        if (palletCols - temporaryEndCol - 1 < cplPrePlanPallet.getRightRemainingCols()) {
                            cplPrePlanPallet.setRightRemainingCols(palletCols - temporaryEndCol - 1);
                        }
                        if (temporaryStartRow - 2 < cplPrePlanPallet.getTopRemainingRows()) {
                            cplPrePlanPallet.setTopRemainingRows(temporaryStartRow - 2);
                        }
                        if (palletRows - temporaryEndRow - 1 < cplPrePlanPallet.getBottomRemainingRows()) {
                            cplPrePlanPallet.setBottomRemainingRows(palletRows - temporaryEndRow - 1);
                        }

                        //“待码放型号摞Bean”更新属性说明：
                        //工件位置号：入参“预规划托盘Bean”的“最大工件位置号”
                        // 托盘基础信息实体ID：入参“预规划托盘Bean”的“托盘基础信息实体ID”
                        // 放置角度：入参“尝试型号摞放置角度”
                        // 开始行号：“开始行号”变量
                        // 结束行号：“结束行号”变量
                        // 开始列号：“开始列号”变量
                        // 结束列号：“结束列号”变量
                        cplWaitToStackModelPile.setPartPositionNo(cplPrePlanPallet.getMaxPartPositionNo());
                        cplWaitToStackModelPile.setPalletBasicId(palletBasicId);
                        cplWaitToStackModelPile.setPutAngle(putAngle);
                        cplWaitToStackModelPile.setStartRow(temporaryStartRow);
                        cplWaitToStackModelPile.setEndRow(temporaryEndRow);
                        cplWaitToStackModelPile.setStartCol(temporaryStartCol);
                        cplWaitToStackModelPile.setEndCol(temporaryEndCol);
                        cplWaitToStackModelPile.setLeftOrRightAndCenter("0");

                        return true;
                    }

                    //b.当前尝试位置不可以使用，跳过当前尝试工件位置的处理。如果“循环开始列号”不等于“循环结束列号”，说明当前是列循环，
                    // 设置“当前列号”为方法返回值的“占用工件的结束列号”+ 2。否则，说明当前是行循环，设置“当前行号”为方法返回值的“占用工件的结束行号”+ 1
                    // （说明：此处只需加1，因为外部行循环中，用行步进值会再次+1）。
                    if (loopStartCol != loopEndCol) {
                        j = occupyPartEndCol + 2;
                    } else {
                        i = occupyPartEndRow + 1;
                    }
                }

                //2)如果“循环开始列号”不等于“循环结束列号”，说明当前列循环完成需要转为执行行循环，设置行列循环的起始和结束值。
                if (loopStartCol != loopEndCol) {
                    //循环开始行号=当前行号
                    // 循环结束行号=预规划托盘Bean的托盘行数-工件摞跨行数-1
                    // 循环开始列号=循环结束列号
                    // 行步进值=1
                    // 列步进值=1
                    loopStartRow = i;
                    loopEndRow = palletRows - partStackRow - 1;
                    loopStartCol = loopEndCol;

                }
            }

            expandCount++;
        }

        //(6)返回false（尝试失败）。
        return false;
    }


    /**
     * 尝试右下码放工件摞
     *
     * @param cplPrePlanPallet            预规划托盘Bean
     * @param cplWaitToStackModelPileList 待码放型号摞列表
     * @param index                       尝试型号摞索引
     * @param putAngle                    尝试型号摞放置角度
     * @return 尝试结果 true尝试成功，false尝试失败
     */
    public boolean tryPlanRightBottomModelPile(CPLPrePlanPallet cplPrePlanPallet, List<CPLWaitToStackModelPile> cplWaitToStackModelPileList, int index, double putAngle) {
        int palletCols = cplPrePlanPallet.getPalletCols();//托盘列数
        int palletRows = cplPrePlanPallet.getPalletRows();//托盘行数
        // int leftRemainingCols = cplPrePlanPallet.getLeftRemainingCols();//左侧剩余列数
        // int bottomRemainingRows = cplPrePlanPallet.getBottomRemainingRows();//下方剩余行数
        // int rightRemainingCols = cplPrePlanPallet.getRightRemainingCols();//右侧剩余列数
        // int topRemainingRows = cplPrePlanPallet.getTopRemainingRows();//上方剩余行数

        String palletBasicId = cplPrePlanPallet.getPalletBasicId();//托盘基础信息实体ID

        //(1)定义变量“托盘向上移动行数”、“托盘向右移动列数”，默认值为0。
        int palletUpMoveRow = 0;
        int palletRightMovecol = 0;

        //(2)获取“当前尝试工件摞”，通过入参“待码放型号摞列表”获取索引为入参“尝试型号摞索引”数据。
        CPLWaitToStackModelPile cplWaitToStackModelPile = cplWaitToStackModelPileList.get(index);
        int partRows = cplWaitToStackModelPile.getPartRows();//标准工件跨行数
        int partCols = cplWaitToStackModelPile.getPartCols();//标准工件跨列数

        //(3)定义变量“工件摞跨行数”、“工件摞跨列数”。
        int partStackRow = 0;
        int partStackcol = 0;

        //如果入参“尝试型号摞放置角度”为0度或180度，设置“工件摞跨行数”为“当前尝试工件摞”的“标准工件跨行数”、“工件摞跨列数”为“当前尝试工件摞”的“标准工件跨列数”。
        if (putAngle == 0 || putAngle == 180) {
            partStackRow = partRows;
            partStackcol = partCols;
        } else {
            //否则，设置“工件摞跨行数”为“当前尝试工件摞”的“标准工件跨列数”、“工件摞跨列数”为“当前尝试工件摞”的“标准工件跨行数”。
            partStackRow = partCols;
            partStackcol = partRows;
        }
        //(4)获取“基准工件摞”，通过入参“待码放型号摞列表”获取第一条数据。
        CPLWaitToStackModelPile firstCplWaitToStackModelPile = cplWaitToStackModelPileList.get(0);


        //(5)创建向外扩展查找摞循环，循环变量为“扩展圈数”，初始值为2，步进值为1。
        // 循环条件为：“基准工件摞”结束行号 + “扩展圈数”小于等于入参“预规划托盘Bean”的“托盘行数”或者“基准工件摞”开始列号-“扩展圈数”大于等于1。在循环中执行以下逻辑：
        int expandCount = 2;//扩展圈数
        while (true) {

            int startRow = firstCplWaitToStackModelPile.getStartRow();//开始行号
            int startCol = firstCplWaitToStackModelPile.getStartCol();//开始列号
            int endRow = firstCplWaitToStackModelPile.getEndRow();
            int endCol = firstCplWaitToStackModelPile.getEndCol();

            if (!((endRow + expandCount <= palletRows) || (startCol - expandCount >= 1))) {
                break;
            }

            //①　获取“循环开始行号”、“循环结束行号”、“循环开始列号”、“循环结束列号”。
            //循环开始行号= “基准工件摞”的“结束行号”+“扩展圈数”
            int loopStartRow = endRow + expandCount;

            //循环结束行号=循环开始行号
            int loopEndRow = loopStartRow;

            //循环开始列号 = 入参“基准工件摞”的“结束列号”- “工件摞跨列数”-1
            int loopStartCol = endCol - partStackcol - 1;

            //循环结束列号 = 入参“基准工件摞”的“开始列号”-“扩展圈数”
            int loopEndCol = startCol - expandCount;

            //②　创建行循环，从循环开始行号到循环结束行号，“行步进值”为-1
            for (int i = loopStartRow; i >= loopEndRow; i--) {
                //1)创建列循环，从循环开始列号到循环结束列号，“列步进值”为-1
                for (int j = loopStartCol; j >= loopEndCol; j--) {
                    //A.判断工件是否超出托盘左侧。设置“托盘向右移动列数”变量为（当前列号-2）。
                    int palletRightMoveCol = j - 2;

                    //如果“托盘向右移动列数”小于0且绝对值（“托盘向右移动列数”）大于“预规划托盘Bean”的“右方剩余列数”，跳出列循环。
                    if (palletRightMoveCol < 0 && Math.abs(palletRightMoveCol) > cplPrePlanPallet.getRightRemainingCols())
                        break;

                    //如果“托盘向右移动列数”变量值大于0，设置为0。
                    if (palletRightMoveCol > 0) {
                        palletRightMoveCol = 0;
                    }

                    //B.判断工件是否超出托盘下方。设置“托盘向上移动行数”变量入参“预规划托盘Bean”的“托盘行数” - （当前行数 + “工件跨行数”- 1）。
                    int palletTopMoveRow = palletRows - (i + partStackRow);

                    //如果“托盘向上移动行数”小于0且绝对值（“托盘向上移动行数”）大于“预规划托盘Bean”的“上方剩余行数”，跳出列循环。
                    if (palletTopMoveRow < 0 && Math.abs(palletTopMoveRow) > cplPrePlanPallet.getTopRemainingRows())
                        break;

                    //如果“托盘向上移动行数”变量值大于0，设置为0。
                    if (palletTopMoveRow > 0) {
                        palletTopMoveRow = 0;
                    }

                    //C.如果“托盘向右移动列数”小于0，或者“托盘向上移动行数”小于0，设置“预规划托盘Bean”的“托盘向上移动行数”和“托盘向右移动列数”
                    // 为“托盘向上移动行数”和“托盘向右移动列数”变量，调用“移动托盘更新托盘和型号摞数据”方法。
                    if (palletRightMoveCol < 0 || palletTopMoveRow < 0) {
                        cplPrePlanPallet.setPalletMoveToTopRows(palletTopMoveRow);
                        cplPrePlanPallet.setPalletMoveToRightCols(palletRightMoveCol);

                        movePalletAndUpdatePosition(cplWaitToStackModelPileList, cplPrePlanPallet);
                    }

                    //D.临时将待码放型号摞放到此位置。定义变量“开始行号”、“开始列号”、“结束行号”、“结束列号”。
                    //开始行号 = 当前行号 + “托盘向上移动行数”
                    // 结束行号 = “开始行号” + “工件摞跨行数”-1
                    // 开始列号 = 当前列号 - “托盘向右移动列数”
                    // 结束列号 = “开始列号” + “工件摞跨列数”-1
                    int temporaryStartRow = i + palletTopMoveRow;
                    int temporaryEndRow = temporaryStartRow + partStackRow - 1;
                    int temporaryStartCol = j - palletRightMoveCol;
                    int temporaryEndCol = temporaryStartCol + partStackcol - 1;

                    //F.判断工件摞是否可以放置，调用“判断工件网格是否可以使用”方法。
                    int[] ints = checkPartGridUsable(cplWaitToStackModelPileList, index, cplPrePlanPallet, temporaryStartRow, temporaryStartCol, temporaryEndRow, temporaryEndCol, partStackRow, partStackcol);
                    int occupyPartStartRow = ints[0];//占用工件的开始行号
                    int occupyPartStartCol = ints[1];//占用工件的开始列号
                    int occupyPartEndRow = ints[2];//占用工件的结束行号
                    int occupyPartEndCol = ints[3];//占用工件的结束列号

                    //a.处理位置可以使用的情况。如果方法返回值的“占用工件的开始行号”为0，设置入参“预规划托盘Bean”和当前“待码放型号摞Bean”的相关属性。返回true（尝试成功），结束处理。
                    if (occupyPartStartRow == 0) {
                        //“预规划托盘Bean”更新属性说明：
                        //最大工件位置号：累加1
                        // 左侧剩余列数（开始列号从1开始）：如果（“开始列号” - 1）小于“预规划托盘Bean”的“左侧剩余列数”，设置为（“开始列号”-1）
                        // 右侧剩余列数：如果（“预规划托盘Bean”的“托盘列数” - “结束列号”）小于“预规划托盘Bean”的“右侧剩余列数”，设置为（“预规划托盘Bean”的“托盘列数” - “结束列号”）
                        // 上方剩余行数（开始行号从1开始）：如果（“开始行号” - 1）小于“预规划托盘Bean”的“上方剩余行数”，设置为（“开始行号”-1）
                        // 下方剩余行数：如果（“预规划托盘Bean”的“托盘行数” - “结束行号”）小于“预规划托盘Bean”的“下方剩余行数”，设置为（“预规划托盘Bean”的“托盘行数” - “结束行号”）
                        cplPrePlanPallet.setMaxPartPositionNo(cplPrePlanPallet.getMaxPartPositionNo() + 1);
                        if (temporaryStartCol - 2 < cplPrePlanPallet.getLeftRemainingCols()) {
                            cplPrePlanPallet.setLeftRemainingCols(temporaryStartCol - 2);
                        }
                        if (palletCols - temporaryEndCol - 1 < cplPrePlanPallet.getRightRemainingCols()) {
                            cplPrePlanPallet.setRightRemainingCols(palletCols - temporaryEndCol - 1);
                        }
                        if (temporaryStartRow - 2 < cplPrePlanPallet.getTopRemainingRows()) {
                            cplPrePlanPallet.setTopRemainingRows(temporaryStartRow - 2);
                        }
                        if (palletRows - temporaryEndRow - 1 < cplPrePlanPallet.getBottomRemainingRows()) {
                            cplPrePlanPallet.setBottomRemainingRows(palletRows - temporaryEndRow - 1);
                        }

                        //“待码放型号摞Bean”更新属性说明：
                        //工件位置号：入参“预规划托盘Bean”的“最大工件位置号”
                        // 托盘基础信息实体ID：入参“预规划托盘Bean”的“托盘基础信息实体ID”
                        // 放置角度：入参“尝试型号摞放置角度”
                        // 开始行号：“开始行号”变量
                        // 结束行号：“结束行号”变量
                        // 开始列号：“开始列号”变量
                        // 结束列号：“结束列号”变量
                        cplWaitToStackModelPile.setPartPositionNo(cplPrePlanPallet.getMaxPartPositionNo());
                        cplWaitToStackModelPile.setPalletBasicId(palletBasicId);
                        cplWaitToStackModelPile.setPutAngle(putAngle);
                        cplWaitToStackModelPile.setStartRow(temporaryStartRow);
                        cplWaitToStackModelPile.setEndRow(temporaryEndRow);
                        cplWaitToStackModelPile.setStartCol(temporaryStartCol);
                        cplWaitToStackModelPile.setEndCol(temporaryEndCol);
                        cplWaitToStackModelPile.setLeftOrRightAndCenter("1");
                        return true;
                    }

                    //b.当前尝试位置不可以使用，跳过当前尝试工件位置的处理。如果“循环开始列号”不等于“循环结束列号”，说明当前是列循环，
                    // 设置“当前列号”为方法返回值的“占用工件的开始列号”-1-“工件跨列数”。否则，说明当前是行循环，设置“当前行号”为方法返回值的“占用工件的开始行号”-1-“工件跨行数”。
                    if (loopStartCol != loopEndCol) {
                        j = occupyPartStartCol - 1 - partStackcol;
                    } else {
                        i = occupyPartStartRow - 1 - partStackRow;
                    }
                }

                //2)如果“循环开始列号”不等于“循环结束列号”，说明当前列循环完成需要转为执行行循环，设置行列循环的起始和结束值。
                if (loopStartCol != loopEndCol) {
                    //循环开始行号 = 当前行号
                    // 循环结束行号 = 2
                    // 循环开始列号 = 循环结束列号
                    // 行步进值=-1
                    // 列步进值=-1
                    loopStartRow = i;
                    loopEndRow = 2;
                    loopStartCol = loopEndCol;

                }
            }

            expandCount++;
        }

        //(6)返回false（尝试失败）。
        return false;
    }

    /**
     * 3.3.1.1.8减少工件调平衡
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy8.java
     * 方法名称：reducePartToBalance
     * 输入参数：
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * 无
     */
    public void reducePartToBalance(List<CPLWaitToStackModelPile> waitToStackModelPileList, CPLPrePlanPallet prePlanPallet,
                                    List<PalletPreAllocatePartRealtimes> waitToStackParts) {
        //初始化日志相关内容-------------start
        String logStationNo = "XTJK";//日志工位编号
        Map<String, Object> keyFieldsMap = new HashMap<>();//日志关键字段集合
        String stationNo3 = "";
        for (CPLWaitToStackModelPile pile : waitToStackModelPileList) {
            if (pile == null) continue;
            if (pile.getPartPositionNo() == 0) continue;
            List<ModelPilePart> partInfo = pile.getPartInfoList();
            if (partInfo == null || partInfo.isEmpty()) continue;
            stationNo3 = partInfo.get(0).getSort_station();
            break;
        }
        if (StringUtils.isNotEmpty(stationNo3)) {
            Station station3 = stationService.getStationByNo(stationNo3);
            logStationNo = station3.getStationNoL1();
            keyFieldsMap.put("STATION_NO3", station3.getStationNo() + "," + station3.getStationShortName());
            PalletBasic palletBasic = palletBasicService.findByID(prePlanPallet.getPalletBasicId());
            keyFieldsMap.put("PALLET_POSITION_NO", palletBasic.getPallet_position_id());
        }
        //初始化日志相关内容-------------end

        //(1)定义变量“已无法减少工件的工件位置号列表”。
        List<Integer> noReducePartPositionNoList = new ArrayList<>();
        //(2)定义变量“实际尝试次数”，默认值为0。用于记录日志。
        int actualTryCount = 0;
        //(3)定义变量“最大尝试次数”，设置为10000。
        int maxTryCount = 10000;
        //(4)创建while无限循环，在循环中执行以下逻辑：
        while (true) {
            //①　如果“实际尝试次数”大于“最大尝试次数”，
            // 则记录警告日志“托盘调整平衡，超过最大尝试次数”，
            // 详情关键字中添加“实际尝试次数[2]，X方向的力矩[2]KGmm，Y方向的力矩[2]KGmm，允许水平偏载扭矩[2]KGmm，允许垂直偏载扭矩[2]KGmm”。
            // 跳出循环，结束处理。
            if (actualTryCount > maxTryCount) {
                String detailMsg = getDetailForReducePart(actualTryCount, prePlanPallet);
                keyFieldsMap.put("DETAIL", detailMsg);
                log.warn(logService.formatMap("托盘调整平衡，超过最大尝试次数", logStationNo, keyFieldsMap));
                break;
            }
            //②　调用“计算托盘力矩”方法计算托盘和工件摞的力矩。
            calculatePalletTorque(waitToStackModelPileList, prePlanPallet, 'A');
            //③　如果绝对值（入参“预规划托盘Bean”的“X方向力矩”）小于等于入参“预规划托盘Bean”的“允许水平偏载扭矩”
            // 且绝对值（入参“预规划托盘Bean”的“Y方向力矩”）小于等于入参“预规划托盘Bean”的“允许垂直偏载扭矩”，
            // 说明托盘满足不偏载要求，
            // 记录info日志“托盘调整平衡，已经平衡，无需再次调整”，详情关键字中添加“实际尝试次数[2]，X方向的力矩[2]KGmm，Y方向的力矩[2]KGmm，允许水平偏载扭矩[2]KGmm，允许垂直偏载扭矩[2]KGmm”。跳出循环，结束处理。
            if (Math.abs(prePlanPallet.getPalletTorqueX()) <= prePlanPallet.getAllowHorizontalOffsetLoad()
                    && Math.abs(prePlanPallet.getPalletTorqueY()) <= prePlanPallet.getAllowVerticalOffsetLoad()
                    && prePlanPallet.getPalletizedWeight() <= prePlanPallet.getMaxPalletizedWeight()) {
                String detailMsg = getDetailForReducePart(actualTryCount, prePlanPallet);
                keyFieldsMap.put("DETAIL", detailMsg);
                log.info(logService.formatMap("托盘调整平衡，已经平衡，无需再次调整", logStationNo, keyFieldsMap));
                break;
            }
            //④　获取“需要减件工件摞列表”。
            //遍历入参“预分配型号摞列表”，执行以下逻辑：
            List<CPLWaitToStackModelPile> needReducePartStackList = new ArrayList<>();
            for (CPLWaitToStackModelPile waitToStackModelPile : waitToStackModelPileList) {
                //1)如果当前型号摞的“工件位置号”为0，跳过当前型号摞。
                if (waitToStackModelPile.getPartPositionNo() == 0) {
                    continue;
                }
                //2)如果当前型号摞的“工件位置号”在“已无法减少工件的工件位置号列表”中，跳过当前型号摞。
                if (noReducePartPositionNoList.contains(waitToStackModelPile.getPartPositionNo())) {
                    continue;
                }
                //3)如果入参“预规划托盘Bean”的“X方向力矩”与当前型号摞的“X方向力矩”符号不相同(调用“预规划托盘Bean”的“计算符号函数”判断函数返回值是否相等)，跳过当前型号摞。
                if (CPLPrePlanPallet.sign(prePlanPallet.getPalletTorqueX()) !=
                        CPLPrePlanPallet.sign(waitToStackModelPile.getPileTorqueX())) {
                    continue;
                }
                //4)如果入参“预规划托盘Bean”的“Y方向力矩”与当前型号摞的“Y方向力矩”符号不相同(调用“预规划托盘Bean”的“计算符号函数”判断函数返回值是否相等)，跳过当前型号摞。
                if (CPLPrePlanPallet.sign(prePlanPallet.getPalletTorqueY()) !=
                        CPLPrePlanPallet.sign(waitToStackModelPile.getPileTorqueY())) {
                    continue;
                }
                //5)将当前型号摞添加到“需要减件工件摞列表”中。
                needReducePartStackList.add(waitToStackModelPile);
            }
            //⑤　如果“需要减件工件摞列表”为空，
            // 记录info日志“托盘调整平衡，没有可减少工件摞，无法通过减少工件调整平衡”，
            // 详情关键字中添加“实际尝试次数[2]，X方向的力矩[2]KGmm，Y方向的力矩[2]KGmm，允许水平偏载扭矩[2]KGmm，允许垂直偏载扭矩[2]KGmm”。跳出循环，结束处理。
            if (needReducePartStackList.isEmpty()) {
                String detailMsg = getDetailForReducePart(actualTryCount, prePlanPallet);
                keyFieldsMap.put("DETAIL", detailMsg);
                log.info(logService.formatMap("托盘调整平衡，没有可减少工件摞，无法通过减少工件调整平衡", logStationNo, keyFieldsMap));
                break;
            }
            //⑥　对“需要减件工件摞列表”进行排序。
            //1)记录调试日志“托盘调整平衡，托盘暂时未达到平衡”，详情关键字中添加“实际尝试次数[2]，X方向的力矩[2]KGmm，Y方向的力矩[2]KGmm，允许水平偏载扭矩[2]KGmm，允许垂直偏载扭矩[2]KGmm”。
            String detailMsg = getDetailForReducePart(actualTryCount, prePlanPallet);
            keyFieldsMap.put("DETAIL", detailMsg);
            log.debug(logService.formatMap("托盘调整平衡，托盘暂时未达到平衡", logStationNo, keyFieldsMap));
            //2)调用“计算工件摞力矩贡献得分”方法。
            calculateModlePileTorqueSorce(needReducePartStackList, prePlanPallet);
            //3)对“需要减件工件摞列表”按照“力矩贡献得分”倒序排序。
            needReducePartStackList.sort(Comparator.comparing(CPLWaitToStackModelPile::getScore).reversed());
            //⑦　尝试减少工件调整平衡。
            //1)遍历“需要减件工件摞列表”，对于每条工件摞执行以下逻辑：
            for (CPLWaitToStackModelPile needReducePartStack : needReducePartStackList) {
                //A.定义变量“X方向单工件力矩”，“Y方向单工件力矩”。
                //X方向单工件力矩 = 当前摞的“X方向力矩”/当前摞的“工件数量”
                //Y方向单工件力矩 = 当前摞的“Y方向力矩”/当前摞的“工件数量”
                double xSinglePartTorque = needReducePartStack.getPileTorqueX() / needReducePartStack.getPartQty();
                double ySinglePartTorque = needReducePartStack.getPileTorqueY() / needReducePartStack.getPartQty();
                //B.获得“X方向最小减少工件数量”、“X方向最大减少工件数量”。
                //a.定义变量“X方向最小减少工件数量”、“X方向最大减少工件数量”。
                int xMinReducePartQty = 0;
                int xMaxReducePartQty = 0;
                if (xSinglePartTorque == 0) {
                    //如果“X方向单工件力矩”等于0，设置“X方向最小减少工件数量”为0、“X方向最大减少工件数量”为当前摞的“工件数量”。
                    xMinReducePartQty = 0;
                    xMaxReducePartQty = needReducePartStack.getPartQty();
                } else {
                    //否则，使用以下公式计算：
                    //X方向最小减少工件数量 = 向上取整（（绝对值（入参“预规划托盘Bean”的“X方向力矩”）-“允许水平偏载扭矩”） / 绝对值（X方向单工件力矩））
                    //X方向最大减少工件数量 = 向下取整（（（绝对值（入参“预规划托盘Bean”的“X方向力矩”）+“允许水平偏载扭矩”） /绝对值（ X方向单工件力矩））
                    xMinReducePartQty = (int) Math.ceil((Math.abs(prePlanPallet.getPalletTorqueX()) - prePlanPallet.getAllowHorizontalOffsetLoad()) / Math.abs(xSinglePartTorque));
                    xMaxReducePartQty = (int) Math.floor((Math.abs(prePlanPallet.getPalletTorqueX()) + prePlanPallet.getAllowHorizontalOffsetLoad()) / Math.abs(xSinglePartTorque));
                }
                //b.如果“X方向最大减少工件数量”小于等于0，将当前型号摞的“工件位置号”添加到“已无法减少工件的工件位置号列表”中，跳过当前型号摞。
                if (xMaxReducePartQty <= 0) {
                    noReducePartPositionNoList.add(needReducePartStack.getPartPositionNo());
                    continue;
                }
                //c.如果“X方向最小减少工件数量”小于0，设置为0。
                if (xMinReducePartQty < 0) {
                    xMinReducePartQty = 0;
                }

                //C.获取“Y方向最小减少工件数量”、“Y方向最大减少工件数量”。
                //a.定义变量“Y方向最小减少工件数量”、“Y方向最大减少工件数量”。
                int yMinReducePartQty = 0;
                int yMaxReducePartQty = 0;
                if (ySinglePartTorque == 0) {
                    //如果“Y方向单工件力矩”等于0，设置“Y方向最小减少工件数量”为0、“Y方向最大减少工件数量”为当前摞的“工件数量”。
                    yMinReducePartQty = 0;
                    yMaxReducePartQty = needReducePartStack.getPartQty();
                } else {
                    //否则，使用以下公式计算：
                    //Y方向最小减少工件数量 = 向上取整（（绝对值（入参“预规划托盘Bean”的“Y方向力矩”）-“允许垂直偏载扭矩”） / 绝对值（Y方向单工件力矩））
                    //Y方向最大减少工件数量 = 向下取整（（（绝对值（入参“预规划托盘Bean”的“Y方向力矩”）+“允许垂直偏载扭矩”） /绝对值（ Y方向单工件力矩））
                    yMinReducePartQty = (int) Math.ceil((Math.abs(prePlanPallet.getPalletTorqueY()) - prePlanPallet.getAllowVerticalOffsetLoad()) / Math.abs(ySinglePartTorque));
                    yMaxReducePartQty = (int) Math.floor((Math.abs(prePlanPallet.getPalletTorqueY()) + prePlanPallet.getAllowVerticalOffsetLoad()) / Math.abs(ySinglePartTorque));
                }
                //b.如果“Y方向最大减少工件数量”小于等于0，将当前型号摞的“工件位置号”添加到“已无法减少工件的工件位置号列表”中，跳过当前型号摞。
                if (yMaxReducePartQty <= 0) {
                    noReducePartPositionNoList.add(needReducePartStack.getPartPositionNo());
                    continue;
                }
                //c.如果“Y方向最小减少工件数量”小于0，设置为0。
                if (yMinReducePartQty < 0) {
                    yMinReducePartQty = 0;
                }
                //D.获取“当前摞实际减少的工件数量”，设置为min（max（“X方向最小减少工件数量”，“Y方向最小减少工件数量”），min（“X方向最大减少工件数量”，“Y方向最大减少工件数量”），当前摞的“工件数量”）
                int actualReducePartQty = Math.min(Math.max(xMinReducePartQty, yMinReducePartQty),
                        Math.min(xMaxReducePartQty, yMaxReducePartQty));
                actualReducePartQty = Math.min(actualReducePartQty, needReducePartStack.getPartQty());

                //E.调用“从工件摞减少工件”方法减少“当前摞实际减少的工件数量”的工件。
                int partPositionNo = needReducePartStack.getPartPositionNo();
                reducePartFromModelPiles(waitToStackParts, needReducePartStack, actualReducePartQty);

                //F.如果“当前摞实际减少的工件数量”为当前摞的“工件数量”，需要整摞删除处理。根据当前型号摞的“工件位置号”，从“预分配型号摞列表”删除“工件位置号”相同的数据。
                if(actualReducePartQty == needReducePartStack.getPartQty()){
                    waitToStackModelPileList.removeIf(pile -> pile.getPartPositionNo() == partPositionNo);
                }
                //G.设置入参“预规划托盘Bean”的“X方向力矩”、“Y方向力矩”、“预码放重量”。
                //X方向力矩：自减（“X方向单工件力矩”*“当前摞实际减少的工件数量”）
                //Y方向力矩：自减（“Y方向单工件力矩”*“当前摞实际减少的工件数量”）
                //已码放重量：自减（“单工件重量”*“当前摞实际减少的工件数量”）
                prePlanPallet.setPalletTorqueX(prePlanPallet.getPalletTorqueX() - (xSinglePartTorque * actualReducePartQty));
                prePlanPallet.setPalletTorqueY(prePlanPallet.getPalletTorqueY() - (ySinglePartTorque * actualReducePartQty));
                prePlanPallet.setPalletizedWeight(prePlanPallet.getPalletizedWeight() - (needReducePartStack.getPartWeight() * actualReducePartQty));
                //H.将当前型号摞的“工件位置号”添加到“已无法减少工件的工件位置号列表”中。
                noReducePartPositionNoList.add(needReducePartStack.getPartPositionNo());
                //I.“实际尝试次数”自加1。
                actualTryCount++;
                //如果绝对值（入参“预规划托盘Bean”的“X方向力矩”）小于等于入参“预规划托盘Bean”的“允许水平偏载扭矩”且绝对值（入参“预规划托盘Bean”的“Y方向力矩”）小于等于入参“预规划托盘Bean”的“允许垂直偏载扭矩”，说明托盘满足不偏载要求，记录info日志“托盘调整平衡，已经平衡”，详情关键字中添加“实际尝试次数[2]，X方向的力矩[2]KGmm，Y方向的力矩[2]KGmm，允许水平偏载扭矩[2]KGmm，允许垂直偏载扭矩[2]KGmm”。跳出所有循环，结束处理。
                if (Math.abs(prePlanPallet.getPalletTorqueX()) <= prePlanPallet.getAllowHorizontalOffsetLoad()
                        && Math.abs(prePlanPallet.getPalletTorqueY()) <= prePlanPallet.getAllowVerticalOffsetLoad()
                        && prePlanPallet.getPalletizedWeight() <= prePlanPallet.getMaxPalletizedWeight()) {
                    String detailMsg2 = getDetailForReducePart(actualTryCount, prePlanPallet);
                    keyFieldsMap.put("DETAIL", detailMsg2);
                    log.info(logService.formatMap("托盘调整平衡，已经平衡", logStationNo, keyFieldsMap));
                    break;
                }
            }
        }
    }

    //组织实际Detail日志内容的方法
    private String getDetailForReducePart(int actualTryCount, CPLPrePlanPallet prePlanPallet) {
        return String.format("实际尝试次数[%d]，X方向的力矩[%.2f]KGmm，Y方向的力矩[%.2f]KGmm，" +
                        "允许水平偏载扭矩[%.2f]KGmm，允许垂直偏载扭矩[%.2f]KGmm",
                actualTryCount,
                prePlanPallet.getPalletTorqueX(),
                prePlanPallet.getPalletTorqueY(),
                prePlanPallet.getAllowHorizontalOffsetLoad(),
                prePlanPallet.getAllowVerticalOffsetLoad());
    }

    /**
     * 计算工件摞力矩贡献得分
     *
     * @param cplWaitToStackModelPileList 需要减件工件摞列表
     * @param cplPrePlanPallet            预规划托盘Bean
     */
    public void calculateModlePileTorqueSorce(List<CPLWaitToStackModelPile> cplWaitToStackModelPileList, CPLPrePlanPallet cplPrePlanPallet) {
        String part_interval = stationService.getParam("part_interval");//实物托盘工件间安全距离

        double palletTorqueX = cplPrePlanPallet.getPalletTorqueX();//X方向扭矩
        double palletTorqueY = cplPrePlanPallet.getPalletTorqueY();//Y方向扭矩
        double allowHorizontalOffsetLoad = cplPrePlanPallet.getAllowHorizontalOffsetLoad();//允许水平偏载扭矩
        double allowVerticalOffsetLoad = cplPrePlanPallet.getAllowVerticalOffsetLoad();//允许垂直偏载扭矩
        int palletCols = cplPrePlanPallet.getPalletCols();//托盘列数

        double palletLenght = StringUtils.getIntegerValue(part_interval) * palletCols;//托盘长度

        //(1)定义变量“距离力矩比例直线近权重”，设置为0.55。“距离托盘中心远权重”设置为0.45。
        double distanceTorqueStraightLineNearWeight = 0.55;
        double distancePalletCenterFarWeight = 0.45;

        //(2)获取托盘的“X方向力矩差值”= 绝对值（入参“预规划托盘Bean”的“X方向力矩”）-入参“预规划托盘Bean”的“允许水平偏载扭矩”。如果“X方向力矩差值”小于0，设置为0。
        double xDirectionTorqueDifference = Math.abs(palletTorqueX) - allowHorizontalOffsetLoad;
        if (xDirectionTorqueDifference < 0) {
            xDirectionTorqueDifference = 0;
        }

        //(3)获取托盘的“Y方向力矩差值”=绝对值（入参“预规划托盘Bean”的“Y方向力矩”）-入参“预规划托盘Bean”的“允许垂直偏载扭矩”。如果“Y方向力矩差值”小于0，设置为0。
        double yDirectionTorqueDifference = Math.abs(palletTorqueY) - allowVerticalOffsetLoad;
        if (yDirectionTorqueDifference < 0) {
            yDirectionTorqueDifference = 0;
        }

        //(4)获取“距离力矩比例直线最小值”“距离力矩比例直线最大值”、“距离托盘中心最小值”、“距离托盘中心最大值”。默认值说明：
        //距离力矩比例直线最小值：设置为入参“预规划托盘Bean”的“托盘长度”。
        // 距离力矩比例直线最大值：设置为0。
        // 距离托盘中心最小值：设置为入参“预规划托盘Bean”的“托盘长度”。
        // 距离托盘中心最大值：设置为0
        double distanceTorqueStraightLineMin = palletLenght;
        double distanceTorqueStraightLineMax = 0;
        double distancePalletCenterMin = palletLenght;
        double distancePalletCenterMax = 0;

        //(5)遍历入参“需要减件工件摞列表”，执行以下逻辑：
        for (CPLWaitToStackModelPile cplWaitToStackModelPile : cplWaitToStackModelPileList) {
            double pileTorqueX = cplWaitToStackModelPile.getPileTorqueX();//X方向扭矩
            double pileTorqueY = cplWaitToStackModelPile.getPileTorqueY();//Y方向扭矩
            double pileWeight = cplWaitToStackModelPile.getPileWeight();//摞重量

            //①　获取当前摞“重心X坐标”，设置为“X方向力矩”/“摞重量”
            double coreX = pileTorqueX / pileWeight;

            //②　获取当前摞“重心Y坐标”，设置为“Y方向力矩”/“摞重量”
            double coreY = pileTorqueY / pileWeight;

            //③　计算当前摞与力矩比例直线相关数据。
            //1)设置当前摞的“与力矩比例直线距离”属性值为绝对值（“Y方向力矩差值”*绝对值（“重心X坐标”）-“X方向力矩差值”*绝对值（“重心Y坐标”））/开平方（“重心X坐标”的平方+“重心Y坐标”的平方）。
            cplWaitToStackModelPile.setToTorqueLine(Math.abs(yDirectionTorqueDifference * Math.abs(coreX) - xDirectionTorqueDifference * Math.abs(coreY)) / Math.sqrt(coreX * coreX + coreY * coreY));

            double toTorqueLine = cplWaitToStackModelPile.getToTorqueLine();//与力矩比例直线距离

            //2)如果当前摞的“与力矩比例直线距离”属性值大于“距离力矩比例直线最大值”，设置“距离力矩比例直线最大值”为当前摞的“与力矩比例直线距离”属性值。
            if (toTorqueLine > distanceTorqueStraightLineMax) {
                distanceTorqueStraightLineMax = toTorqueLine;
            }

            //3)如果当前摞的“与力矩比例直线距离”属性值小于“距离力矩比例直线最小值”，设置“距离力矩比例直线最小值”为当前摞的“与力矩比例直线距离”属性值。
            if (toTorqueLine < distanceTorqueStraightLineMin) {
                distanceTorqueStraightLineMin = toTorqueLine;
            }

            //④　计算当前摞与托盘中心相关数据。
            //1)设置当前摞的“与托盘中心距离”属性值为开平方（“重心X坐标”的平方+“重心Y坐标”的平方）。
            cplWaitToStackModelPile.setToPalletCenter(Math.sqrt(coreX * coreX + coreY * coreY));

            double toPalletCenter = cplWaitToStackModelPile.getToPalletCenter();//与托盘中心距离

            //2)如果当前摞的“与托盘中心距离”属性值大于“距离托盘中心最大值”，设置“距离托盘中心最大值”为当前摞的“与托盘中心距离”属性值。
            if (toPalletCenter > distancePalletCenterMax) {
                distancePalletCenterMax = toPalletCenter;
            }

            //3)如果当前摞的“与托盘中心距离”属性值小于“距离托盘中心最小值”，设置“距离托盘中心最小值”为当前摞的“与托盘中心距离”属性值。
            if (toPalletCenter < distancePalletCenterMin) {
                distancePalletCenterMin = toPalletCenter;
            }
        }

        //(6)计算力矩贡献得分。遍历入参“需要减件工件摞列表”，执行以下逻辑：
        for (CPLWaitToStackModelPile cplWaitToStackModelPile : cplWaitToStackModelPileList) {
            double toTorqueLine = cplWaitToStackModelPile.getToTorqueLine();//与力矩比例直线距离
            double toPalletCenter = cplWaitToStackModelPile.getToPalletCenter();//与托盘中心距离

            //①　计算“与力矩比例直线近标准化指标”。
            //与力矩比例直线近标准化指标 = 1 - （当前摞的“与力矩比例直线距离”-“距离力矩比例直线最小值”）/（“距离力矩比例直线最大值”-“距离力矩比例直线最小值”）
            double torqueProportionStraightLineNearStandardization = 1 - (toTorqueLine - distanceTorqueStraightLineMin) / (distanceTorqueStraightLineMax - distanceTorqueStraightLineMin);

            //②　计算“与托盘中心远标准化指标”。
            //与托盘中心远标准化指标 = （当前摞的“与托盘中心距离”-“距离托盘中心最小值”）/（“距离托盘中心最大值”-“距离托盘中心最小值”）
            double torqueProportionStraightLineFarStandardization = (toPalletCenter - distancePalletCenterMin) / (distancePalletCenterMax - distancePalletCenterMin);

            //③　设置当前摞的“力矩贡献得分”为“距离力矩比例直线近权重”*“与力矩比例直线近标准化指标”+“距离托盘中心远权重”*“与托盘中心远标准化指标”。
            cplWaitToStackModelPile.setScore(distanceTorqueStraightLineNearWeight * torqueProportionStraightLineNearStandardization + distancePalletCenterFarWeight * torqueProportionStraightLineFarStandardization);
        }
    }

    /**
     *3.3.1.1.9减少工件调重量
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy8.java
     * 方法名称：reducePartToMatchWeight
     * 输入参数：
     * 待抓取工件列表List<PalletPreAllocatePartRealtimes>
     * 预分配型号摞列表 List<WaitToStackModelPile>
     * 预规划托盘Bean PrePlanPallet prePlanPallet
     * 返回值：
     * 无
     * */
    public void reducePartToMatchWeight(List<CPLWaitToStackModelPile> waitToStackModelPileList, CPLPrePlanPallet prePlanPallet,
                                        List<PalletPreAllocatePartRealtimes> waitToStackParts){
        //(1)创建while循环，循环条件：入参“预规划托盘Bean”的“已码盘重量”大于入参“预规划托盘Bean”的“最大码放重量”。在循环中执行以下逻辑：
        while (prePlanPallet.getPalletizedWeight() > prePlanPallet.getMaxPalletizedWeight()) {
            // //①　倒序遍历入参“预分配型号摞列表”，对于每个型号摞执行以下逻辑：
            for (int i = waitToStackModelPileList.size() - 1; i >= 0; i--) {
                CPLWaitToStackModelPile waitToStackModelPile = waitToStackModelPileList.get(i);
                //1)如果当前型号摞的“工件位置号”为0，跳过当前型号摞。
                if (waitToStackModelPile.getPartPositionNo() == 0) {
                    continue;
                }
                //2)如果当前型号摞的“托盘基础信息实体ID”不为入参“预规划托盘Bean”的“托盘基础信息实体ID”，跳过当前型号摞。
                if (!waitToStackModelPile.getPalletBasicId().equals(prePlanPallet.getPalletBasicId())) {
                    continue;
                }
                //3)调用“从工件摞减少工件”方法减少1个工件。
                reducePartFromModelPiles(waitToStackParts, waitToStackModelPile, 1);
                //4)如果当前摞“工件位置号”为0，则从入参“预分配型号摞列表”中删除当前摞。
                if (waitToStackModelPile.getPartPositionNo() == 0) {
                    waitToStackModelPileList.remove(i);
                }
            }
            //②　调用“计算托盘力矩”方法，计算托盘的力矩和已码放重量。
            calculatePalletTorque(waitToStackModelPileList, prePlanPallet,'A');
        }

    }

    /**
     * 3.3.1.1.9.1从工件摞减少工件
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy8.java
     * 方法名称：reducePartFromModelPiles
     * 输入参数：
     * 待抓取工件列表List<PalletPreAllocatePartRealtimes>
     * 预分配型号摞Bean WaitToStackModelPile waitToStackModelPile
     * 减少工件数量 int reduceQty
     * 返回值：
     * boolean
     * */
    public boolean reducePartFromModelPiles(List<PalletPreAllocatePartRealtimes> waitToStackParts,
                                           CPLWaitToStackModelPile waitToStackModelPile,
                                           int reduceQty) {
        if (waitToStackModelPile == null) {
            return false;
        }
        if (reduceQty <= 0) {
            return false;
        }
        List<ModelPilePart> partInfoList = waitToStackModelPile.getPartInfoList();
        if (partInfoList == null || partInfoList.isEmpty()) {
            return false;
        }
        //(1)如果入参“减少工件数量”大于入参“预分配型号摞Bean”的“工件数量”，返回false，结束处理。
        int availableQty = partInfoList.size();
        if (availableQty < reduceQty) {
            return false;
        }
        //(2)处理“工件信息列表”。
        // 从后向前遍历“工件信息列表”，遍历起始值为“工件信息列表”的长度-1，遍历结束值为“工件信息列表”的长度-入参“减少工件数量”，步进值为-1。对每条记录执行以下逻辑：
        for (int i = availableQty - 1; i >= availableQty - reduceQty; i--) {
            ModelPilePart part = partInfoList.get(i);
            //1)获取“待抓取工件”，通过入参“待抓取工件列表”筛选，筛选条件：“生产任务编号”为当前记录的“生产任务编号”，“工件序号”为当前记录的“工件序号”。
            //2)设置“待抓取工件”的“分配状态”为“0未分配”，保证从“待抓取工件列表”中清空“分配状态”。
            for (PalletPreAllocatePartRealtimes p : waitToStackParts) {
                if (p.getSort_number() == part.getSort_number()
                        && p.getTask_no().equals(part.getTask_no())) {
                    p.setAllocated(0);
                    break;
                }
            }
            //3)从“工件信息列表”中删除当前记录。
            partInfoList.remove(i);
        }
        //(3)处理“预分配型号摞Bean”。
        //①　定义变量“X方向单工件力矩”，设置为入参“预分配型号摞Bean”的“X方向扭矩”/入参“预分配型号摞Bean”的“工件数量”。
        //②　定义变量“Y方向单工件力矩”，设置为入参“预分配型号摞Bean”的“Y方向扭矩”/入参“预分配型号摞Bean”的“工件数量”。
        double xSinglePartTorque = waitToStackModelPile.getPileTorqueX() / waitToStackModelPile.getPartQty();
        double ySinglePartTorque = waitToStackModelPile.getPileTorqueY() / waitToStackModelPile.getPartQty();
        //③　设置入参“预分配型号摞Bean”的相关属性，说明如下：
        //工件数量：自减入参“减少工件数量”
        //摞重量：“工件数量”*“单工件重量”
        //摞高度：“工件数量”*“单工件厚度”
        //X方向扭矩：“工件数量”*“X方向单工件力矩”
        //Y方向扭矩：“工件数量”*“Y方向单工件力矩”
        waitToStackModelPile.setPartQty(waitToStackModelPile.getPartQty() - reduceQty);
        waitToStackModelPile.setPileWeight(waitToStackModelPile.getPartQty() * waitToStackModelPile.getPartWeight());
        waitToStackModelPile.setPileHeight(waitToStackModelPile.getPartQty() * waitToStackModelPile.getPartThickness());
        waitToStackModelPile.setPileTorqueX(waitToStackModelPile.getPartQty() * xSinglePartTorque);
        waitToStackModelPile.setPileTorqueY(waitToStackModelPile.getPartQty() * ySinglePartTorque);
        waitToStackModelPile.setPartInfoList(partInfoList);
        //(4)如果当前摞的“工件数量”为0，需要整摞删除处理。设置当前型号摞的“托盘基础信息实体ID”为空、“工件位置号”、“开始行号”、“开始列号”、“开始列号”、“结束行号”、“结束列号”、“放置角度”、“X方向扭矩”、“Y方向扭矩”都为0。
        if (waitToStackModelPile.getPartQty() == 0) {
            waitToStackModelPile.setPalletBasicId("");
            waitToStackModelPile.setPartPositionNo(0);
            waitToStackModelPile.setStartRow(0);
            waitToStackModelPile.setEndRow(0);
            waitToStackModelPile.setStartCol(0);
            waitToStackModelPile.setEndCol(0);
            waitToStackModelPile.setPutAngle(0);
            waitToStackModelPile.setPileTorqueX(0);
            waitToStackModelPile.setPileTorqueY(0);
        }
        //(5)返回true。
        return true;
    }

    private String[] getLogForModelPiles(List<CPLWaitToStackModelPile> modelPileList) {
        List<String> logList = new ArrayList<>();
        for (CPLWaitToStackModelPile mp : modelPileList) {
            String msg = String.format("位置编号[%d]，工件型号[%s]，放置角度[%.0f]，工件数量[%d]，行号[%d，%d]，" +
                            "列号[%d，%d]，X方向力矩[%.2f]KGmm，Y方向力矩[%.2f]KGmm",
                    mp.getPartPositionNo(),
                    mp.getPartModel(),
                    mp.getPutAngle(),
                    mp.getPartQty(),
                    mp.getStartRow(),
                    mp.getEndRow(),
                    mp.getStartCol(),
                    mp.getEndCol(),
                    mp.getPileTorqueX(),
                    mp.getPileTorqueY());
            String sortNoStr = "";
            List<ModelPilePart> partInfoList = mp.getPartInfoList();
            if (partInfoList != null && !partInfoList.isEmpty()) {
                for (ModelPilePart part : partInfoList) {
                    sortNoStr += part.getSort_number() + ",";
                }
                sortNoStr = sortNoStr.substring(0, sortNoStr.length() - 1);
            }
            if (StringUtils.isNotEmpty(sortNoStr)) {
                msg += "，工件序号[" + sortNoStr + "]";
            }
            logList.add(msg);
        }
        return logList.toArray(new String[logList.size()]);
    }

}
