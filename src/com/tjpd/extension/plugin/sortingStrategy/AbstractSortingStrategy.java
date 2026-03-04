package com.tjpd.extension.plugin.sortingStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sun.xml.internal.bind.v2.model.core.ID;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy50;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy3;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartFlowAndSizeType;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartModelFlowSizeTypeQty;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseDao;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.system.domain.User;
import com.tjpd.platform.util.FileUtil;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.setting.stationPalletRelations.service.StationPalletRelationService;
import com.tjpd.sortingMatching.casingPartSucker.domain.CasingPartSucker;
import com.tjpd.sortingMatching.casingPartSucker.service.CasingPartSuckerService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.system.GlobalLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

// 分拣策略抽象基类
@Component
public abstract  class AbstractSortingStrategy extends CommonMethod{
    protected final static Logger log = LoggerFactory.getLogger(AbstractSortingStrategy.class);
    @Autowired
    private RedisService redisService;
    private LogService logService = new LogService();
    @Autowired
    private StationService stationService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletizerStrategy50 palletizerStrategy50;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private SortingStrategy3 sortingStrategy3;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private CasingPartSuckerService casingPartSuckerService;
    @Autowired
    private StationPalletRelationService stationPalletRelationService;

    /**
     *  钢板就位时执行的分拣策略
     * @param station2 分拣停靠位实体
     * @param casingModel 套料图型号
     * @param taskNo 任务编号
     * @return 三级分拣工位需分拣工件列表
     */
    public List<PartsOfStation3> execute(String requestId,Station station2, String casingModel, String taskNo,String request_log_id) throws Exception {
        List<PartsOfStation3> resultList = new ArrayList<>();//本方法返回值“三级分拣工位需分拣工件列表”
        String firstLayerStationNo = station2.getStationNoL1();//一级工位号
        String secondLayerStationNo = station2.getStationNo();//二级工位号

        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("请求id",requestId);
        linkedHashMap.put("分拣停靠位实体",station2);
        linkedHashMap.put("套料图型号",casingModel);
        linkedHashMap.put("任务编号",taskNo);
        log.debug(logService.formatMap("钢板就位时执行的分拣策略进行中",firstLayerStationNo,
                JSON.toJSONString(linkedHashMap), null));

        //获取该分拣工位对应的锁对象
        ReentrantLock sortingStrategyLock =  GlobalLock.getStationLocksOfSortingStrategy(firstLayerStationNo);
        try {
            //加锁
            sortingStrategyLock.lock();
            int sortingStrategy = station2.getSortingStrategy();
            //(4)如果“分拣停靠位实体”的“分拣策略”属性值等于3（双桁架均衡分拣）或7（双桁架按托盘均衡分拣），根据入参“分拣停靠位实体”和“任务编号”调用“均衡分配双桁架单抓工件数量”方法。
            if(3 == sortingStrategy || 7 == sortingStrategy){
                sortingStrategy3.balancePartQuantity(station2,taskNo);
            }

            //获取分拣停靠位下“三级分拣工位需分拣工件列表”
            resultList = getPartsOfStation3(station2,casingModel,taskNo);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-获取到排序后需分拣工件列表信息",station2.getStationNoL1(),
                    JSON.toJSONString(resultList), null));
            //如果“分拣停靠位实体”的“分拣策略”属性值等于10（按需分拣：按托盘工件型号流向，需分拣工件尺寸型号数量分拣）
            //深拷贝 resultList
            List<PartsOfStation3> resultListCopy = new ArrayList<>();
            for(PartsOfStation3 partsOfStation3 : resultList){
                partsOfStation3 = partsOfStation3.clone();
                List<Part> parts = partsOfStation3.getParts();
                List<Part> partsCopy = new ArrayList<>();
                for(Part part : parts){
                    part = part.clone();
                    partsCopy.add(part);
                }
                partsOfStation3.setParts(partsCopy);
                resultListCopy.add(partsOfStation3);
            }


            if(50 == sortingStrategy){
//                调用“规划需分拣工件的托盘位置”方法，规划需分拣工件的托盘位置
                //从接收钢板就位方法中调用到此为止，由于更新托盘预码放数据方法新启动线程，在跟新托盘预码放方法中无法查找到实时表中的数据，所以新启动现场执行
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        String redisKey = Global.redis_planPalletPosition + station2.getStationNo();
                        try {
                            redisService.synchronizedSetKey(redisKey,"start");
                            Thread.sleep(5000);
                            palletizerStrategy50.planPalletPositionOfSortingParts(requestId,station2,resultListCopy,null,null,request_log_id);
                        } catch (InterruptedException e) {
                            throw new RuntimeException(e);
                        }finally {
                            redisService.del(redisKey);
                        }
                    }
                }).start();

            }
        }catch (Exception e){
            LinkedHashMap<String, Object> logMap = new LinkedHashMap<>();
            linkedHashMap.put("error", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("钢板就位时执行的分拣策略处理异常", firstLayerStationNo,
                    JSON.toJSONString(linkedHashMap), linkedHashMap));
            throw e;
        }finally {
            //释放锁
            sortingStrategyLock.unlock();
            //返回“三级分拣工位需分拣工件列表”
//            return resultList;
        }
        return resultList;
    }

    /**
     *  获取分拣停靠位下三级分拣工位需分拣工件列表
     * @param station2 分拣停靠位工位实体
     * @param casingModel 套料图型号
     * @param taskNo 任务编号
     * @return 分拣停靠位下三级分拣工位需分拣工件列表
     */
    public List<PartsOfStation3> getPartsOfStation3(Station station2, String casingModel,String taskNo) throws Exception{
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("分拣停靠位实体",station2);
        linkedHashMap.put("套料图型号",casingModel);
        linkedHashMap.put("任务编号",taskNo);
        log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-开始-当前分拣策略为："+station2.getSortingStrategy(),station2.getStationNoL1(),
                JSON.toJSONString(linkedHashMap), null));

        //定义变量“分拣停靠位下三级分拣工位需分拣工件列表”
        List<PartsOfStation3>  partsOfSortingStation3List = new ArrayList<>();

        //判断套料图数据是否正常
        Casings casings =  casingService.findByField("casing_model",casingModel);

        if(casings == null){
            throw new Exception("套料图不存在");
        }
        int casingsStatus = casings.getStatus();
        if(0 == casingsStatus){
            throw new Exception("套料图解析中");
        }else if(-1 == casingsStatus){
            throw new Exception("套料图待解析");
        }else if(1 == casingsStatus){
            throw new Exception("套料图解析失败");
        }

        //判断生产任务数据是否正常
        Tasks tasks = receiveTaskService.getByTaskNoAndCasingModel(taskNo,casingModel);
        if(tasks == null){
            throw new Exception("生产任务数据不存在");
        }
        int taskStatus = tasks.getTask_status();
        if(1 != taskStatus){
            throw new Exception("生产任务数据状态不为'1执行中'");
        }
        int sortingStrategy = station2.getSortingStrategy();

        //取得“分拣停靠位需分拣工件列表”List<Part>
        List<Map<String,Object>> partList = palletPreAllocatePartRealtimesService.findNeedSortParts(taskNo,casingModel,station2.getStationNo(),sortingStrategy,station2.getIsMixedPart());

        //如果列表为空，记录相应info级日志，返回变量“分拣停靠位下三级分拣工位需分拣工件列表”（当前为空列表），结束处理
        if(partList == null || partList.size() == 0){
            //TODO 记录相应info级日志
            log.info(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-未获取到需分拣工件列表",station2.getStationNoL1(),
                    JSON.toJSONString(linkedHashMap), null));
            return partsOfSortingStation3List;
        }
        String lastSortingStationNo3 = null;//定义变量“上一个三级分拣工位编号”
        List<Part> curParts = null;//定义变量“当前三级分拣工位需分拣工件列表”
        for (Map<String,Object> p: partList) {
            String thirdLayerStation = StringUtils.getStringValue(p.get("sort_station"));
            if(StringUtils.isEmpty(thirdLayerStation)){
                continue;
            }
            //如果该需分拣工件的“机器人/桁架分拣工位号”属性值与“上一个三级分拣工位编号”不同
            if(!thirdLayerStation.equals(lastSortingStationNo3)){
                curParts = new ArrayList<> ();
                //组装成PartsOfSortingStation3对象,添加到变量“分拣停靠位下三级分拣工位需分拣工件列表”
                PartsOfStation3 partsOfSortingStation3 = new PartsOfStation3();
                partsOfSortingStation3.setSortingStationNo3(thirdLayerStation);
                partsOfSortingStation3.setParts(curParts);
                partsOfSortingStation3List.add(partsOfSortingStation3);
            }
            String id = StringUtils.getStringValue(p.get("id"));

            /**
             * 这里分拣策略7双桁架按托盘均衡分拣策略用
             */
            double grab_x_steel =0;
            double grab_y_steel =0;
            //获取抓取坐标。根据套料图工件ID从“套料图工件配置端拾器表”中获取基于钢板左上角的抓取点位置x坐标，基于钢板左上角的抓取点位置y坐标
            List<CasingPartSucker> casingPartSuckers = casingPartSuckerService.findListByField("casing_part_id", id);
            if (!casingPartSuckers.isEmpty()){
                grab_x_steel = casingPartSuckers.get(0).getGrab_x_steel();
                grab_y_steel = casingPartSuckers.get(0).getGrab_y_steel();
            }

            Part part = new Part();
            part.setId(id);
            part.setPalletPreAllocatePartRealtimesId(StringUtils.getStringValue(p.get("pallet_pre_allocate_part_realtimes_id")));
            part.setPartFlow(StringUtils.getStringValue(p.get("part_flow")));
            part.setCasingId(StringUtils.getStringValue(p.get("casing_id")));
            part.setPartModel(StringUtils.getStringValue(p.get("part_model")));
            part.setPartNo(StringUtils.getStringValue(p.get("part_no")));
            part.setPlainCodeContent(StringUtils.getStringValue(p.get("plain_code_content")));
            part.setGraphCodeContent(StringUtils.getStringValue(p.get("graph_code_content")));
            part.setSortStationNo3(StringUtils.getStringValue(p.get("sort_station")));
            part.setSizeTypeNo(StringUtils.getIntegerValue(p.get("size_type_no")));
            part.setSortNumber(StringUtils.getIntegerValue(p.get("sort_number")));
            // 如果分拣策略是7双桁架按托盘均衡分拣
            if (7 == sortingStrategy){
                part.setGrabXSteel(grab_x_steel);
                part.setGrabYSteel(grab_y_steel);
            }else {
                part.setGrabXSteel(StringUtils.getDoubleValue(p.get("grab_x_steel")));
                part.setGrabYSteel(StringUtils.getDoubleValue(p.get("grab_y_steel")));
            }
            part.setGrabType(StringUtils.getIntegerValue(p.get("grab_type")));
            curParts.add(part);
            lastSortingStationNo3 = thirdLayerStation;
        }
        if(partsOfSortingStation3List.isEmpty()){
            log.warn(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-分拣停靠位下三级分拣工位需分拣工件列表为空！",station2.getStationNoL1(),
                    "", null));
        }else{
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-获取到需分拣工件列表基础信息",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
        }
        //如果“分拣停靠位工位数据”中“分拣策略”属性为“1:按工件排列顺序分拣”，返回变量“分拣停靠位下三级分拣工位需分拣工件列表”


        //取得“分拣停靠位下三级分拣工位列表”。
        // 根据入参“分拣停靠位工位编号”、“分拣停靠位下三级分拣工位需分拣工件列表”（此处传null）调用“获取分拣停靠位下三级分拣工位列表”方法
        List<Station> thirdLayerStationList = getSortingStation3sOfSortingStation2(station2.getStationNo(), null);

        //得到新的“分拣停靠位下三级分拣工位需分拣工件列表”
        //根据变量“分拣停靠位下三级分拣工位需分拣工件列表”和“三级分拣工位列表”调用“获取分拣策略2的需分拣工件列表”方法
        List<PartsOfStation3> newPartsOfSortingStation3List = new ArrayList<>();
        if(1 == sortingStrategy){
            newPartsOfSortingStation3List.addAll(partsOfSortingStation3List);
        } else if(2 == sortingStrategy){
            //如果“分拣停靠位工位数据”中“分拣策略”属性为“2:按工件尺寸型号数量分拣”，
            // 调用“获取分拣策略2的需分拣工件列表”方法
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-获取按工件尺寸型号数量分拣-工件列表基础信息开始",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List = getPartsOfSortingStrategy2(partsOfSortingStation3List,
                    thirdLayerStationList,station2);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-获取按工件尺寸型号数量分拣-工件列表基础信息结束",station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        } else if(3 == sortingStrategy){
           //如果“分拣停靠位工位实体”中“分拣策略”属性为“3:双桁架均衡分拣”，将变量“分拣停靠位下三级分拣工位需分拣工件列表”赋给变量“新的分拣停靠位下三级分拣工位需分拣工件列表”。
            newPartsOfSortingStation3List.addAll(partsOfSortingStation3List);
        }else if(11 == sortingStrategy){
            //(11)如果“分拣停靠位工位实体”中“分拣策略”属性为“11:按联抓工件数量顺序分拣”，
            // 将变量“分拣停靠位下三级分拣工位需分拣工件列表”赋给变量“新的分拣停靠位下三级分拣工位需分拣工件列表”。
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-按联抓工件数量顺序分拣 工件列表开始", station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List = getPartsOfSortingStrategy11(partsOfSortingStation3List,
                    thirdLayerStationList, false,taskNo,station2);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-按联抓工件数量顺序分拣 工件列表结束", station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));

        }
        else if(4 == sortingStrategy){
            //如果分拣停靠位工位数据中“分拣策略”属性为“4:错序分拣”，调用“获取分拣策略4的需分拣工件列表”方法
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-获取分拣策略4的需分拣工件列表开始",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List = getPartsOfSortingStrategy4(partsOfSortingStation3List,
                    thirdLayerStationList,station2.getIsVirtualSteel());
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-获取分拣策略4的需分拣工件列表开始",station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        }else if(50 == sortingStrategy){
            //如果分拣停靠位工位实体中“分拣策略”属性为“50:按需分拣（按托盘工件型号流向，需分拣工件尺寸型号数量分拣）”
            //调用“获取分拣策略50的需分拣工件列表”方法
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-按需分拣（按托盘工件型号流向，需分拣工件尺寸型号数量分拣）工件列表开始",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List = getPartsOfSortingStrategy50(partsOfSortingStation3List,
                    thirdLayerStationList,station2);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-按需分拣（按托盘工件型号流向，需分拣工件尺寸型号数量分拣）工件列表结束",station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        } else if(5 == sortingStrategy){
            newPartsOfSortingStation3List.addAll(partsOfSortingStation3List);
        }else if (6 == sortingStrategy) {
            //6机器人避免干涉分拣
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-机器人避免干涉分拣 工件列表开始", station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List = getPartsOfSortingStrategy6(partsOfSortingStation3List,
                    thirdLayerStationList, station2);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-机器人避免干涉分拣 工件列表结束", station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        } else if (7 == sortingStrategy) {
            //6机器人避免干涉分拣
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-双桁架按托盘均衡分拣 工件列表开始", station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List = getPartsOfSortingStrategy7(partsOfSortingStation3List,
                    thirdLayerStationList, station2);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-双桁架按托盘均衡分拣 工件列表结束", station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        } else if(8 == sortingStrategy){
            //如果“分拣停靠位工位数据”中“分拣策略”属性为“8:预分配考虑托盘偏载的码盘信息”，
            // 调用“获取分拣策略2的需分拣工件列表”方法
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-预分配考虑托盘偏载的码盘信息-工件列表基础信息开始",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List.addAll(partsOfSortingStation3List);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-预分配考虑托盘偏载的码盘信息-工件列表基础信息结束",station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        }else if(12 == sortingStrategy){
            //如果“分拣停靠位工位数据”中“分拣策略”属性为“2:按工件尺寸型号数量分拣”，
            // 调用“获取分拣策略2的需分拣工件列表”方法
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-联抓多工件多次抓取多次码放-工件列表基础信息开始",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List.addAll(partsOfSortingStation3List);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-联抓多工件多次抓取多次码放-工件列表基础信息结束",station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        } else if(13 == sortingStrategy){
            /**
             * (17)如果分拣停靠位工位实体中“分拣策略”属性为“13：联抓多工件同时抓取多次码放”，根据变量“分拣停靠位下三级分拣工位需分拣工件列表”、
             * “三级分拣工位列表”和“分拣停靠位工位实体”中“是否虚拟钢板”属性调用“获取分拣策略13的需分拣工件列表”方法，方法返回值赋给变量“新的分拣停靠位下三级分拣工位需分拣工件列表”。
             */
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-联抓多工件同时抓取多次码放-工件列表基础信息开始",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            newPartsOfSortingStation3List.addAll(partsOfSortingStation3List);
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-联抓多工件同时抓取多次码放-工件列表基础信息结束",station2.getStationNoL1(),
                    JSON.toJSONString(newPartsOfSortingStation3List), null));
        }
        else {
            //如果分拣停靠位工位数据中“分拣策略”属性为其他值，记录错误日志“该分拣策略暂不支持”，抛出该异常
            log.debug(logService.formatMap("获取分拣停靠位下三级分拣工位需分拣工件列表-该分拣策略暂不支持",station2.getStationNoL1(),
                    JSON.toJSONString(partsOfSortingStation3List), null));
            throw new Exception("该分拣策略暂不支持");
        }

        //不是按需分拣情况，更新托盘预分配工件实时表的分拣顺序号。如果分拣停靠位工位实体中“分拣策略”属性值小于“10:按需分拣
        if(sortingStrategy < 50){
            List<Station> sortingStation3sOfDoubleGrab = null;//“双抓三级分拣工位列表”List<Station> sortingStation3sOfDoubleGrab
            List<Station> sortingStation3sOfSingleGrab;//“单抓三级分拣工位列表”List<Station> sortingStation3sOfSingleGrab
            int stationType = station2.getStationType();
            //如果“分拣停靠位工位数据”的“工位类型”属性为“1101机器人分拣到运动传送带 或 1102机器人分拣到托盘”
            if(station2.getIsRobotLineType()){
                //“双抓三级分拣工位列表”为空
                //“分拣停靠位下三级分拣工位列表”即为“单抓三级分拣工位列表”
                sortingStation3sOfSingleGrab = thirdLayerStationList;
            }else{
                //根据上面取得的“分拣停靠位下三级分拣工位列表”调用“获取双抓三级分拣工位列表”方法
                sortingStation3sOfDoubleGrab = getStation3sOfDoubleGrab(thirdLayerStationList);
                //根据上面取得的“分拣停靠位下三级分拣工位列表”调用“获取单抓三级分拣工位列表”方法
                sortingStation3sOfSingleGrab = getStation3sOfSingleGrab(thirdLayerStationList);
            }
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】更新分拣顺序号--双抓列表", station2.getStationNoL1(), JSONUtil.getJson(sortingStation3sOfDoubleGrab),null));
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】更新分拣顺序号--单抓列表", station2.getStationNoL1(), JSONUtil.getJson(sortingStation3sOfSingleGrab),null));
            log.debug(logService.formatMap("从中控子系统【接收分拣任务开始信号】更新分拣顺序号--分拣停靠位下三级分拣工位需分拣工件列表", station2.getStationNoL1(), JSONUtil.getJson(newPartsOfSortingStation3List),null));

            //如果“双抓三级分拣工位列表”不为空
            //根据新的“分拣停靠位下三级分拣工位需分拣工件列表”、“双抓三级分拣工位列表”、“任务编号”调用“更新托盘预分配工件实时表的分拣顺序号”方法
            //TODO:这里不考虑分拣策略7，原因是分拣策略7在排序时已经更新分拣顺序号了
            if(sortingStation3sOfDoubleGrab != null && sortingStation3sOfDoubleGrab.size() > 0 && 7 != sortingStrategy){
                String logMsg = "从中控子系统【接收分拣任务开始信号】更新分拣顺序号--开始";
                log.debug(logService.formatMap(logMsg, station2.getStationNoL1(),null,null));
                updatePartSortOrderNum(newPartsOfSortingStation3List,sortingStation3sOfDoubleGrab,taskNo);
                logMsg = "从中控子系统【接收分拣任务开始信号】更新分拣顺序号--结束";
                log.debug(logService.formatMap(logMsg, station2.getStationNoL1(),null,null));
            }
            //如果“单抓三级分拣工位列表”不为空
            //根据新的“三级分拣工位需分拣工件列表”、“单抓三级分拣工位列表”、“任务编号”调用“更新托盘预分配工件实时表的分拣顺序号”方法
            //TODO:这里不考虑分拣策略7，原因是分拣策略7在排序时已经更新分拣顺序号了
            if(sortingStation3sOfSingleGrab != null && sortingStation3sOfSingleGrab.size() > 0  && 7 != sortingStrategy){
                String logMsg = "从中控子系统【接收分拣任务开始信号】更新分拣顺序号--开始";
                log.debug(logService.formatMap(logMsg, station2.getStationNoL1(),null,null));
                updatePartSortOrderNum(newPartsOfSortingStation3List,sortingStation3sOfSingleGrab,taskNo);
                logMsg = "从中控子系统【接收分拣任务开始信号】更新分拣顺序号--结束";
                log.debug(logService.formatMap(logMsg, station2.getStationNoL1(),null,null));
            }
        }
        //返回新的“三级分拣工位需分拣工件列表”
        return newPartsOfSortingStation3List;
    }

    /**
     * 获取分拣策略7的需分拣工件列表
     * @param partsOfSortingStation3List   停靠位下三级工位需分拣工件列表
     * @param thirdLayerStationList        停靠位下三级工位列表
     * @param station2                     二级工位实体
     * @return                             分拣策略7对应的三级工位需分拣工件列表
     */
    private List<PartsOfStation3> getPartsOfSortingStrategy7(List<PartsOfStation3> partsOfSortingStation3List, List<Station> thirdLayerStationList, Station station2) {
        /**
         * partsOfSortingStation3List 判断列表中是否有双抓工位 如果有将双抓工位的工件按照 双抓在前的方式放到两个单爪列表中
         */
        List<PartsOfStation3> partsOfSortingStation3ListNew = new ArrayList<>();
        /**
         * 第一步把原始列表中的数据复制到新的列表中，只移动双桁架工位的数据，并拆分为对应单桁架列表
         */
        for (PartsOfStation3 partsOfStation3 : partsOfSortingStation3List) {
            String sortingStationNo3 = partsOfStation3.getSortingStationNo3();
            Station stationByNo = stationService.getStationByNo(sortingStationNo3);

            // 空指针检查
            if (stationByNo != null && stationByNo.getIsDoubleTruss()) {
                String singleTrussStationNos = stationByNo.getSingleTrussStationNos();

                // 处理空字符串
                if (singleTrussStationNos == null || singleTrussStationNos.trim().isEmpty()) {
                    continue;
                }

                // 逗号分隔出单桁架工位
                String[] singleTrussStationNoArray = singleTrussStationNos.split(",");
                for (String singleTrussStationNo : singleTrussStationNoArray) {
                    if (singleTrussStationNo.trim().isEmpty()) {
                        continue;
                    }
                    boolean found = false;
                    List<Part> parts = partsOfStation3.getParts();
                    if (parts == null) {
                        parts = Collections.emptyList(); // 或者创建一个新的空集合
                    }
                    for (PartsOfStation3 partsOfStation3New : partsOfSortingStation3ListNew) {
                        if (partsOfStation3New.getSortingStationNo3().equals(singleTrussStationNo)) {
                            partsOfStation3New.getParts().addAll(new ArrayList<>(parts));
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        PartsOfStation3 partsOfStation3New = new PartsOfStation3();
                        partsOfStation3New.setSortingStationNo3(singleTrussStationNo);
                        partsOfStation3New.setParts(new ArrayList<>(parts));
                        partsOfSortingStation3ListNew.add(partsOfStation3New);
                    }
                }
            }
        }
        /**
         * 第二步将原始数据的单桁架列表移动到新的 对应的单桁架列表中
         */
        // 使用 Map 存储 sortingStationNo3 和 PartsOfStation3 的对应关系
        Map<String, PartsOfStation3> partsOfStation3NewMap = new HashMap<>();
        for (PartsOfStation3 partsOfStation3New : partsOfSortingStation3ListNew) {
            partsOfStation3NewMap.put(partsOfStation3New.getSortingStationNo3(), partsOfStation3New);
        }

        for (PartsOfStation3 partsOfStation3 : partsOfSortingStation3List) {
            String sortingStationNo3 = partsOfStation3.getSortingStationNo3();
            Station stationByNo = stationService.getStationByNo(sortingStationNo3);
            if (stationByNo.getIsSingleTruss()) {
                // 确保 parts 不为 null
                List<Part> parts = partsOfStation3.getParts();
                if (parts == null) {
                    parts = Collections.emptyList(); // 或者创建一个新的空集合
                }

                // 从 Map 中获取对应的 PartsOfStation3 对象
                PartsOfStation3 partsOfStation3New = partsOfStation3NewMap.get(sortingStationNo3);
                if (partsOfStation3New != null) {
                    // 确保 parts 新对象不为 null
                    List<Part> newParts = partsOfStation3New.getParts();
                    if (newParts == null) {
                        newParts = new ArrayList<>(); // 创建一个新的空集合
                        partsOfStation3New.setParts(newParts); // 更新新对象的 parts 属性
                    }
                    newParts.addAll(parts);
                }
            }
        }

        /**
         * 这里表示没有找到双抓工位的数据，直接返回原始列表
         */
        if (partsOfSortingStation3ListNew.isEmpty()){
            partsOfSortingStation3ListNew = partsOfSortingStation3List;
        }

        for (PartsOfStation3 partsOfStation3 : partsOfSortingStation3ListNew) {
            //①　获取“三级工位编号”、“三级工位需分拣工件列表”。
            String sortingStationNo3 = partsOfStation3.getSortingStationNo3();
            List<Part> parts = partsOfStation3.getParts();
            Station stationByNo = stationService.getStationByNo(sortingStationNo3);
            if (stationByNo.getIsDoubleTruss()) {
                continue;
            }

            int pallet_strategy = 0;//码盘策略
            //③　获取“码盘策略”。根据“三级工位编号”从“工位托盘关系表”、“托盘位置配置表”中获取“码盘策略”。查询条件：当前三级工位编号，状态是已启用，根据托盘位置编号正序排序。
            List<Map<String, Object>> palletStrategys = palletPositionService.findPalletStrategy(sortingStationNo3);
            if (!palletStrategys.isEmpty()){
                pallet_strategy = StringUtils.getIntegerValue(palletStrategys.get(0).get("pallet_strategy"));
            }

            //②　获取所有“已就绪托盘的可放置工件尺寸类型列表”。
            // 根据三级工位号从“工位托盘关系表”、“托盘基础信息表”联表去重查询，查询字段：可放置工件尺寸类型，托盘编号。
            // 查询条件：三级工位ID为“三级工位编号”、是否子托盘为否、托盘位置状态为已启用、就绪状态为已就绪。
            List<Map<String, Object>> partTypeList = palletBasicService.findPartTypeByStation(sortingStationNo3);

            //③　获取“就绪托盘可放置工件尺寸类型”变量，初始值为空字符串。
            // 遍历“已就绪托盘的可放置工件尺寸类型列表”，给“就绪托盘可放置工件尺寸类型”变量追加“,”+“已就绪托盘的可放置工件尺寸类型列表”中当前“可放置工件尺寸类型”。
            // 在遍历结束之后，再给“就绪托盘可放置工件尺寸类型”变量追加“,”。
            String readyPalletPartTypes = "";
            String palletBasicIds = "";
            if (!partTypeList.isEmpty()) {
                for (Map<String, Object> map : partTypeList) {
                    String part_types = StringUtils.getStringValue(map.get("part_types"));
                    String id = StringUtils.getStringValue(map.get("id"));
                    readyPalletPartTypes += "," + part_types;
                    palletBasicIds += "'" + id + "',";
                }
                readyPalletPartTypes += ",";
                palletBasicIds = palletBasicIds.substring(0, palletBasicIds.length() - 1);
            }

            //④　获取三级工位下“托盘工件型号列表”。
            // 根据三级工位号从“托盘已码放工件信息表”、“标准工件表”联表去重查询，查询字段：工件型号、工件尺寸类型编号、抓取工件类型。
            // 查询条件：托盘基础信息表id在“已就绪托盘的可放置工件尺寸类型列表”的“托盘编号”范围内。
            List<Map<String, Object>> partList = new ArrayList<>();
            if (StringUtils.isNotEmpty(palletBasicIds)) {
                partList = palletPostStackPartService.findByPalletPositionids(palletBasicIds);
            }

            //1)如果“码盘策略”是4（按工件流向码盘），执行以下逻辑：
            if (pallet_strategy == 4){
                //A.将“三级工位需分拣工件列表”中“工件流向”相同的排在一起，按“工件流向”正序排序。
                Collections.sort(parts, ((o1, o2) -> o1.getPartFlow().compareTo(o2.getPartFlow())));
                for (int i = 0; i < parts.size(); i++) {
                    boolean is_identical_part = false;//当前工件流向是否在“托盘工件型号列表”中
                    Part part = parts.get(i);
                    String partFlow = part.getPartFlow();
                    int grabType = part.getGrabType();//1：单抓，2：桁架双抓，3：人工抓取
                    int sizeTypeNo = part.getSizeTypeNo();
                    //a.如果当前工件型号在“托盘工件型号列表”中：
                    for (Map<String, Object> map : partList) {
                        String part_flow = StringUtils.getStringValue(map.get("part_flow"));
                        if (partFlow.equals(part_flow)) {
                            is_identical_part = true;
                            break;
                        }
                    }

                    if (is_identical_part) {
                        //如果抓取工件类型是单抓，那么工件在列表中索引=3*10000。如果抓取工件类型是双抓，那么工件在列表中索引=4*10000+当前索引。
                        if (grabType == 2) {
                            part.setPartIndex(4 * 10000+i);
                        } else {
                            // 如果抓取工件类型是单抓，那么工件在列表中索引=2*10000+当前索引。
                            part.setPartIndex(3 * 10000 );
                        }
                    } else {

                        //如果抓取工件类型是双抓，那么工件在列表中索引=5*10000+当前索引。如果抓取工件类型是单抓，那么工件在列表中索引=6*10000。
                        if (grabType == 1) {
                            part.setPartIndex(6 * 10000);
                        } else {
                            // 如果抓取工件类型是双抓，那么工件在列表中索引=4*10000+当前索引。
                            part.setPartIndex(5 * 10000+i);
                        }

                    }
                }

                //C.按照排序优先级执行排序。
                // 将“三级工位需分拣工件列表”根据“工件在列表中索引”进行正序排序，
                // 然后根据“工件流向”进行正序排序。
                // 如果当前三级工位是左单桁架，那么将“三级工位需分拣工件列表”按照“单抓工件的基于钢板左上角的抓取点位置”的x坐标正序、y坐标正序进行排序。
                // 如果当前三级工位是右单桁架，那么将“三级工位需分拣工件列表”按照“单抓工件的基于钢板左上角的抓取点位置”的x坐标倒序、y坐标正序进行排序。
                if (stationByNo.getIsLeftTruss()) {
                    parts.sort(Comparator.comparing(Part::getPartIndex).thenComparing(Part::getPartFlow).thenComparing(Part::getGrabXSteel).thenComparing(Part::getGrabYSteel));
                }else {
                    parts.sort(Comparator.comparing(Part::getPartIndex).thenComparing(Part::getPartFlow).thenComparing((Part o1,Part o2)->Double.compare(o2.getGrabXSteel(),o1.getGrabXSteel())).thenComparing(Part::getGrabYSteel));
                }

            }else {
                //2)如果“码盘策略”不是4（按工件流向码盘），执行以下逻辑：
                //⑤　为“工件在列表中索引”赋值。遍历“三级工位需分拣工件列表”，执行以下逻辑：
                for (int i = 0; i < parts.size(); i++) {
                    boolean is_identical_part = false;//当前工件型号是否在“托盘工件型号列表”中
                    Part part = parts.get(i);
                    String partModel = part.getPartModel();
                    int grabType = part.getGrabType();//1：单抓，2：桁架双抓，3：人工抓取
                    int sizeTypeNo = part.getSizeTypeNo();
                    //a.如果当前工件型号在“托盘工件型号列表”中：
                    for (Map<String, Object> map : partList) {
                        String part_model = StringUtils.getStringValue(map.get("part_model"));
                        if (partModel.equals(part_model)) {
                            is_identical_part = true;
                            break;
                        }
                    }

                    if (is_identical_part) {
                        //如果当前工件的抓取工件类型是双抓，那么工件在列表中索引=1*10000+当前索引。
                        if (grabType == 2) {
                            part.setPartIndex(1 * 10000 + i);
                        } else {
                            // 如果抓取工件类型是单抓，那么工件在列表中索引=2*10000+当前索引。
                            part.setPartIndex(2 * 10000);
                        }
                    } else {
                        //b.否则如果当前工件尺寸类型在“就绪托盘可放置工件尺寸类型”中：
                        if (readyPalletPartTypes.contains("," + sizeTypeNo + ",")) {
                            //如果抓取工件类型是单抓，那么工件在列表中索引=3*10000+当前索引。
                            if (grabType == 1) {
                                part.setPartIndex(3 * 10000);
                            } else {
                                // 如果抓取工件类型是双抓，那么工件在列表中索引=4*10000+当前索引。
                                part.setPartIndex(4 * 10000 + i);
                            }
                        } else {
                            //c.否则：如果抓取工件类型是双抓，那么工件在列表中索引=5*10000+当前索引。
                            if (grabType == 2) {
                                part.setPartIndex(5 * 10000 + i);
                            } else {
                                // 如果抓取工件类型是单抓，那么工件在列表中索引=6*10000+当前索引。
                                part.setPartIndex(6 * 10000);
                            }
                        }
                    }
                }

                //B.按照排序优先级执行排序。将“三级工位需分拣工件列表”根据“工件在列表中索引”进行正序排序，
                // 如果当前三级工位是左单桁架，那么将“三级工位需分拣工件列表”按照“单抓工件的基于钢板左上角的抓取点位置”的x坐标正序、y坐标正序进行排序。
                // 如果当前三级工位是右单桁架，那么将“三级工位需分拣工件列表”按照“单抓工件的基于钢板左上角的抓取点位置”的x坐标倒序、y坐标正序进行排序。
                if (stationByNo.getIsLeftTruss()) {
                    parts.sort(Comparator.comparing(Part::getPartIndex).thenComparing(Part::getGrabXSteel).thenComparing(Part::getGrabYSteel));
                }else {
                    parts.sort(Comparator.comparing(Part::getPartIndex).thenComparing((Part o1,Part o2)->Double.compare(o2.getGrabXSteel(),o1.getGrabXSteel())).thenComparing(Part::getGrabYSteel));
                }

                //⑥　将工件列表根据“工件在列表中索引”进行正序排序。
                // Collections.sort(parts, ((o1, o2) -> o1.getPartIndex() - o2.getPartIndex()));
            }
        }

        //二、创建变量“工件列表中是否有双抓件”boolean left_is_exsit_doubleTruss = false;
        boolean left_is_exsit_doubleTruss = false;
        //二、如果两个桁架工位都有需要分拣的工件执行以下逻辑：
        if (partsOfSortingStation3ListNew.size()>1) {
            //①　获取“左侧桁架需分拣工件列表”。
            PartsOfStation3 firstPartsOfStation3 = partsOfSortingStation3ListNew.get(0);
            List<Part> firstParts = firstPartsOfStation3.getParts();
            //②　获取“右侧桁架需分拣工件列表”。
            PartsOfStation3 secondPartsOfStation3 = partsOfSortingStation3ListNew.get(1);
            List<Part> secondParts = secondPartsOfStation3.getParts();
            List<Part> newArrayList = new ArrayList<>();
            newArrayList.addAll(secondParts);

            //③　创建数组List<Part> arrayList = new ArrayList<>();
            List<Part> arrayList = new ArrayList<>();
            //④　遍历“左侧桁架需分拣工件列表”，如果当前工件是单抓工件，将工件数据添加到新数组arrayList中，如果当前工件是双抓工件，执行以下逻辑：
            for (Part firstPart : firstParts) {
                int grabType = firstPart.getGrabType();
                if (grabType==2){
                    left_is_exsit_doubleTruss = true;
                    //遍历“右侧桁架需分拣工件列表”，将工件数据添加到新数组arrayList中，从“右侧桁架需分拣工件列表”中删除当前索引工件数据，如果当前工件是双抓工件，结束循环。
                    for (int i = 0; i < newArrayList.size(); i++) {
                        Part part = newArrayList.get(i);
                        int grabType1 = part.getGrabType();
                        arrayList.add(part);
                        newArrayList.remove(i);
                        i--;
                        if (grabType1==2){
                            break;
                        }
                    }
                    boolean is_all_truss = true;//剩下的是否都是单抓件
                    for (Part part : newArrayList) {
                        int grabType1 = part.getGrabType();
                        if (grabType1 == 2){
                            is_all_truss = false;
                            break;
                        }
                    }
                    if (is_all_truss){
                        arrayList.addAll(newArrayList);
                    }

                }else {
                    arrayList.add(firstPart);
                }
            }

            //⑤　如果变量“工件列表中是否有双抓件”为false，将“右侧桁架需分拣工件列表”添加到新列表arrayList中。
            if (!left_is_exsit_doubleTruss){
                arrayList.addAll(newArrayList);
            }

            //⑤　更新分拣顺序号。遍历新数组arrayList。更新“托盘预分配工件实时表”中分拣顺序号为索引+1。
            for (int i = 0; i < arrayList.size(); i++) {
                Part part = arrayList.get(i);
                String palletPreAllocatePartRealtimesId = part.getPalletPreAllocatePartRealtimesId();
                palletPreAllocatePartRealtimesService.updateSortOrderNum(palletPreAllocatePartRealtimesId,i+1);
            }
        }else {
            //三、如果只有一个桁架有需要分拣的工件列表，获取排序后0索引列表，直接更新分拣顺序号。遍历排序后0索引列表。更新“托盘预分配工件实时表”中分拣顺序号为索引+1。
            PartsOfStation3 firstPartsOfStation3 = partsOfSortingStation3ListNew.get(0);
            List<Part> firstParts = firstPartsOfStation3.getParts();
            for (int i = 0; i < firstParts.size(); i++) {
                Part part = firstParts.get(i);
                String palletPreAllocatePartRealtimesId = part.getPalletPreAllocatePartRealtimesId();
                palletPreAllocatePartRealtimesService.updateSortOrderNum(palletPreAllocatePartRealtimesId,i+1);
            }
        }

        //二、返回“停靠位下三级工位需分拣工件列表”。
        return partsOfSortingStation3ListNew;
    }


    /**
     * 获取分拣策略6的需分拣工件列表
     *
     * @param partsOfSortingStation3List 停靠位下三级工位需分拣工件列表（按抓取点y坐标正序，抓取点x坐标正序）：
     * @param thirdLayerStationList      停靠位下三级工位列表
     * @param station2                   是否虚拟钢板
     * @return 分拣策略6对应的三级工位需分拣工件列表
     */
    private List<PartsOfStation3> getPartsOfSortingStrategy6(List<PartsOfStation3> partsOfSortingStation3List,
                                                             List<Station> thirdLayerStationList, Station station2) {
        //(1)遍历入参停靠位下三级工位需分拣工件列表执行以下逻辑：
        for (PartsOfStation3 partsOfStation3 : partsOfSortingStation3List) {
            //    ①　获取三级工位实体。获取三级工位编号，根据三级工位编号调用“调取缓存数据通用方法”中getStationByNo方法获取三级工位实体，
            // 从三级工位实体中获取“机器人安装位置”、“端拾器中心点可达左侧x坐标”、“端拾器中心点可达右侧x坐标”。
            String sortingStationNo3 = partsOfStation3.getSortingStationNo3();
            List<Part> parts = partsOfStation3.getParts();
            Station stationByNo = stationService.getStationByNo(sortingStationNo3);
            int originPosition = stationByNo.getOriginPosition();//工位坐标原点位置
            Integer robotPosition = stationByNo.getRobotPosition();//机器人安装位置 0：钢板上方，1：钢板下方
            double centerReachLeft = stationByNo.getCenterReachLeft();//端拾器中心点可达左侧x坐标(基于现场坐标系)
            double centerReachRight = stationByNo.getCenterReachRight();//端拾器中心点可达右侧x坐标(基于现场坐标系)

            //②　对钢板下发机器人需分拣工件列表重新排序。如果“机器人安装位置”为1（钢板下方），并且“三级工位的工件列表”不是空,执行以下逻辑：
            if (1 == robotPosition && !parts.isEmpty()) {
                //获取当前三级工位一半可达范围基于现场工位原点的坐标（半坐标x）。
                // “半坐标x”= “端拾器中心点可达右侧x坐标”-“端拾器中心点可达左侧x坐标”）/2+“端拾器中心点可达左侧x坐标”。
                double halfCoordinate = (centerReachRight - centerReachLeft) / 2 + centerReachLeft;

                //    2)获取钢板长度。根据“三级工位的工件列表”中任意一个实体中套料图型号从“套料图表”中获取钢板长度。
                String casingId = partsOfStation3.getParts().get(0).getCasingId();//套料图型号
                Casings casings = casingService.findByID(casingId);
                double steel_length = casings.getSteel_length();//钢板长度

                //    2)将“半坐标x”转换为基于钢板左上角的坐标。调用“任意角度转左上角”方法，转换坐标。
                double[] doubles = returnPartService.coordAnyPositionToLeftTop(halfCoordinate, 0, steel_length, 0, originPosition);
                halfCoordinate = doubles[0];

                //    4)创建变量“下方机器人左半部分工件列表”
                List<Part> belowRobotLeftHalfPartList = new ArrayList<>();

                //   5)创建变量“下方机器人右半部分工件列表”
                List<Part> belowRobotRightHalfPartList = new ArrayList<>();

                //    6)重新组装“三级工位的工件列表”（将下方机器人“半坐标x”左侧的工件放到右侧工件的后面），遍历入参中“三级工位的工件列表”。
                for (Part part : parts) {
                    double grabXSteel = part.getGrabXSteel();//单抓工件的基于钢板左上角的抓取点位置x坐标
                    //    如果“三级工位的工件列表”中当前工件的抓取点x坐标小于“半坐标x”，将工件添加到变量“下方机器人左半部分工件列表”中。
                    if (grabXSteel <= halfCoordinate) {
                        belowRobotLeftHalfPartList.add(part);
                    } else {
                        // 否则添加到“下方机器人右半部分工件列表”中。
                        belowRobotRightHalfPartList.add(part);
                    }
                }

                //    7)清空“三级工位的工件列表”，向“三级工位的工件列表”中添加“下方机器人右半部分工件列表”，再添加“下方机器人左半部分工件列表”。
                parts =  new ArrayList<>();
                parts.addAll(belowRobotRightHalfPartList);
                parts.addAll(belowRobotLeftHalfPartList);
                partsOfStation3.setParts(parts);
            }
        }

        //(2)返回排好序的“停靠位下三级工位需分拣工件列表”。
        return partsOfSortingStation3List;
    }

    /**
     * 获取分拣停靠位下三级分拣工位列表
     * @param stationNo2 停靠位工位编号
     * @param partsOfSortingStation3List 停靠位下三级工位需分拣工件列表
     * @return 停靠位下三级分拣工位列表
     */
    public List<Station> getSortingStation3sOfSortingStation2(String stationNo2, List<PartsOfStation3> partsOfSortingStation3List){
        //调用云缓存数据接口“返回所有工位的配置参数”
        //获取“上级工位ID”等于入参“停靠位工位编号”的“三级工位列表”List<Station>
        List<Station> thirdLayerStationList = stationService.getStation3sByParentId(stationNo2);
        //如果未提供入参“停靠位下三级分拣工位需分拣工件列表”，返回上一步取得的“三级工位列表”
        if(partsOfSortingStation3List == null || partsOfSortingStation3List.size() == 0){
            return thirdLayerStationList;
        }

        //遍历入参“停靠位下三级分拣工位需分拣工件列表”List<PartsOfSortingStation3>
        //将列表中每个PartsOfSortingStation3对象的“三级工位编号”属性值加入“三级工位编号集合”HashSet<String>
        Set<String> paramThirdLayerStationSet = new HashSet<>();
        for(PartsOfStation3 poss : partsOfSortingStation3List){
            String sortingStationNo3 = poss.getSortingStationNo3();
            paramThirdLayerStationSet.add(sortingStationNo3);
        }
        //按索引倒序遍历第（1）步取得的“三级工位列表”
        ListIterator<Station> iterator = thirdLayerStationList.listIterator(thirdLayerStationList.size());
        while (iterator.hasPrevious()) {
            Station element = iterator.previous();
            String stationNo = element.getStationNo();
            //如果当前“三级工位”的“工位编号”属性值不在“三级工位编号集合”HashSet<String>中，从“三级工位列表”中删除该工位
            if(!paramThirdLayerStationSet.contains(stationNo)){
                iterator.remove();
            }
        }
        //返回“三级工位列表”
        return thirdLayerStationList;
    }

    /**
     *  获取分拣策略2的需分拣工件列表
     * @param partsOfSortingStation3List 停靠位下三级工位需分拣工件列表（按工件序号正序排序）
     * @param sortingStation3s 停靠位下三级工位列表
     * @param isVirtualSteel 是否虚拟钢板
     * @return 分拣策略2对应的三级工位需分拣工件列表
     */
    public List<PartsOfStation3> getPartsOfSortingStrategy2(List<PartsOfStation3>  partsOfSortingStation3List,
                                                            List<Station> sortingStation3s,Station station2){
        boolean isVirtualSteel = station2.getIsVirtualSteel();
        String stationNo2 = station2.getStationNo();

        //(3)获取托盘“码盘策略”。根据入参三级工位编号从“工位托盘关系表”、“托盘基础信息表”获取码盘策略。
        Station station3 = sortingStation3s.get(0);
        String stationNo3 = station3.getStationNo();
        List<Map<String, Object>> list = stationPalletRelationService.findPalletStrategy(stationNo3);
        List<String> palletStrategyList = new ArrayList<>();
        for (Map<String, Object> stringObjectMap : list) {
            String palletStrategy = StringUtils.getStringValue(stringObjectMap.get("pallet_strategy"));
            palletStrategyList.add(palletStrategy);
        }


        //取得“码盘工位预码放工件型号列表”
        // Map<String,List<PartModelFlowSizeTypeQty>> key:stackStationNo1//码盘工位编号， value: partModels//预码放工件型号列表
        // 根据“停靠位下三级工位列表”调用“获取码盘工位预码放工件型号列表”方法
        Map<String,List<PartModelFlowSizeTypeQty>> prePartModelMap = getStackPartModels(sortingStation3s,isVirtualSteel);

//        //取得“分拣停靠位需分拣工件型号数量集合”
//        // Map<String,int> key:partModel//工件型号， value: qty//工件型号数量
//        // 根据入参“停靠位下三级工位需分拣工件列表”调用“获取停靠位需分拣工件型号数量集合”方法。
//        Map<String,Integer> partModelCountMap = getPartModelAndQtyOfStation2(partsOfSortingStation3List);

        //将入参“分拣停靠位下三级分拣工位列表”List转成Map<String,Station> key：工位编号，value：工位实体
        Map<String,Station> sortingStation3Map = new HashMap<>();
        for(Station s : sortingStation3s){
            String stationNo = s.getStationNo();
            sortingStation3Map.put(stationNo,s);
        }

        //对每个三级工位的需分拣工件列表按分拣策略2排序
        for (PartsOfStation3 poss : partsOfSortingStation3List) {
            String sortingStationNo3 = poss.getSortingStationNo3();
            List<Part> parts = poss.getParts();

            //取得当前“三级工位”实体
            Station sortingStation3 = sortingStation3Map.get(sortingStationNo3);

            //取得“码盘工位编号”。
            String stackStationNoL1 = null;
            if(isVirtualSteel){
                // 如果入参“是否虚拟钢板”为“是”，“码盘工位编号”为“三级工位”的“一级工位编号”属性值
                stackStationNoL1 = sortingStation3.getParentId();
            }else{
                // 如果入参“是否虚拟钢板”为“否”，“码盘工位编号”为“三级工位”的“码盘工位编号”属性值；
                stackStationNoL1 = sortingStation3.getStackStationNo();
            }

            //取得码盘工位“预码放工件型号列表”
            List<PartModelFlowSizeTypeQty> partModels = prePartModelMap.get(stackStationNoL1);

            //将“三级分拣工位编号”对应的码盘工位“预码放工件型号列表”List转成Map<String,Integer> key:partModel工件型号 value:qty工件数量
            Map<String,Integer> partModelMap = new HashMap<>();
            if (partModels!=null){
                for(PartModelFlowSizeTypeQty pm : partModels){
                    String partModel = pm.getPartModel();
                    int qty = pm.getQty();
                    partModelMap.put(partModel,qty);
                }
            }

            //将“三级分拣工位编号”对应的码盘工位“预码放工件型号列表”List转成Map<String,Integer> key:partFlow工件流向
            Map<String, Integer> partFlowMap = new HashMap<>();
            if (partModels != null) {
                for (PartModelFlowSizeTypeQty pm : partModels) {
                    String partFlow = pm.getPartFlow();
                    int qty = pm.getQty();
                    partFlowMap.put(partFlow, qty);
                }
            }

            Map<String,Integer> partModelCountMap = getPartModelAndQtyOfStation3(parts);

            Map<String, Integer> partFlowCountMap = getPartFlowAndQtyOfStation3(parts);

            //对“需分拣工件列表”List<Part>按分拣策略2排序
            parts.sort((o1, o2) -> {
                //排序优先级1：托盘已有工件型号及数量
                String o1PartModel = o1.getPartModel();
                String o2PartModel = o2.getPartModel();
                boolean isContainsO1 = partModelMap.containsKey(o1PartModel);
                boolean isContainsO2 = partModelMap.containsKey(o2PartModel);
                if (isContainsO1 && !isContainsO2) {
                    return -1;
                }
                if (!isContainsO1 && isContainsO2) {
                    return 1;
                }
                if (isContainsO1 && isContainsO2) {
                    int o1Qty = partModelMap.get(o1PartModel);
                    int o2Qty = partModelMap.get(o2PartModel);
                    if (o1Qty > o2Qty) {
                        return -1;
                    } else if (o1Qty < o2Qty) {
                        return 1;
                    } else {
                        return o1PartModel.hashCode()-o2PartModel.hashCode();
                    }
                }

                //排序优先级2：托盘已有工件流向在前，没有在后，在每个组按工件流向正序排序如果“码盘策略”为4按工件流向码盘时执行
                if (palletStrategyList.contains("4") || palletStrategyList.contains("11") || palletStrategyList.contains("12") || palletStrategyList.contains("14")) {
                    String o1PartFlow = o1.getPartFlow();
                    String o2PartFlow = o2.getPartFlow();
                    boolean isContainsO1PartFlow = partFlowMap.containsKey(o1PartFlow);
                    boolean isContainsO2PartFlow = partFlowMap.containsKey(o2PartFlow);
                    if (isContainsO1PartFlow && !isContainsO2PartFlow) {
                        return -1;
                    }
                    if (!isContainsO1PartFlow && isContainsO2PartFlow) {
                        return 1;
                    }
                    if ((isContainsO1PartFlow && isContainsO2PartFlow) || (!isContainsO1PartFlow && !isContainsO2PartFlow)) {
                        int o1Count = partFlowCountMap.get(o1PartFlow);
                        int o2Count = partFlowCountMap.get(o2PartFlow);
                        if (o1Count > o2Count) {
                            return -1;
                        } else if (o1Count < o2Count) {
                            return 1;
                        }

                        // 流向相同时继续后续比较
                    }

                }

                //排序优先级3：尺寸类型大
                int o1SizeTypeNo = o1.getSizeTypeNo();
                int o2SizeTypeNo = o2.getSizeTypeNo();
                if (o1SizeTypeNo > o2SizeTypeNo) {
                    return -1;
                } else if (o1SizeTypeNo < o2SizeTypeNo) {
                    return 1;
                }
                //排序优先级4：型号数量多
                int o1Count = partModelCountMap.get(o1PartModel);
                int o2Count = partModelCountMap.get(o2PartModel);
                if (o1Count > o2Count) {
                    return -1;
                } else if (o1Count < o2Count) {
                    return 1;
                }

                //排序优先级5：工件顺序号排序
                Integer o1SortNumber = o1.getSortNumber();
                Integer o2SortNumber = o2.getSortNumber();
                if (o1SortNumber > o2SortNumber) {
                    return 1;
                } else if (o1SortNumber < o2SortNumber) {
                    return -1;
                }else {
                    //排序优先级6：工件型号
                    return o1PartModel.compareTo(o2PartModel);
                }

//                return 0;
            });
        }
        //返回入参“停靠位下三级工位需分拣工件列表”
        return partsOfSortingStation3List;
    }

    /**
     * 获取码盘工位预码放工件型号列表
     * @param station3s 停靠位下三级工位列表
     * @param isVirtualSteel 是否虚拟钢板
     * @return 码盘工位预码放工件型号列表
     */
     public Map<String, List<PartModelFlowSizeTypeQty>> getStackPartModels(List<Station> station3s,boolean isVirtualSteel){

         Map<String, List<PartModelFlowSizeTypeQty>> resultMap = new HashMap<>();
         //取得“码盘工位编号列表”
         HashSet<String> stackStationNos = new HashSet<>();
         for(Station s : station3s){
             if(isVirtualSteel){
                 //如果入参“是否虚拟钢板”为“是ture”，将每一个“三级工位”的“码盘工位编号”属性值加入到“码盘工位编号列表”中
                 String stackStationNo = s.getParentId(); // 停靠位
                 stackStationNos.add(stackStationNo);
             }else{
                //如果入参“是否虚拟钢板”为“否false”，将每一个“三级工位”的“码盘工位编号”属性值加入到“码盘工位编号列表”中；
                 String stackStationNo = s.getStackStationNo();
                 stackStationNos.add(stackStationNo);
             }
         }
         //取得“码盘工位预码放工件型号列表”
         //码盘工位编号
         for (String stackStationNo : stackStationNos) {
             //取得“可用的托盘位置编号列表”Set<String> palletPositionNos
             JSONArray palletPositionNoList = stationService.getPalletPositionNos(stackStationNo,null,null,null,null,null,false);
//             Set<String> palletPositionNos = new HashSet<>(palletPositionNoList);

             //取得“预码放工件型号列表”List<PartModelFlowSizeTypeQty>
             List<PartModelFlowSizeTypeQty> partModelFlowSizeTypeQtyList = new ArrayList<>();

             //通过“托盘基础信息表、托盘已码放工件信息表”关联查询预码放工件型号和数量
             List<Map<String, Object>> dbPrePartCountList =
                     palletPostStackPartService.getByPalletPositionIds(palletPositionNoList);

             //如果查询结果列表不为空，遍历查询结果列表
             if (dbPrePartCountList != null && dbPrePartCountList.size() > 0) {
                 for (Map<String, Object> map : dbPrePartCountList) {
                     String partModel = StringUtils.getStringValue(map.get("part_model"));
                     String part_flow = StringUtils.getStringValue(map.get("part_flow"));
                     int qty = StringUtils.getIntegerValue(map.get("pre_palletized_qty"));
                     PartModelFlowSizeTypeQty partModelFlowSizeTypeQty = new PartModelFlowSizeTypeQty();
                     partModelFlowSizeTypeQty.setPartModel(partModel);
                     partModelFlowSizeTypeQty.setQty(qty);
                     StandardParts standardParts = standardPartsService.findByField("part_model",partModel);
                     if(standardParts != null){
//                         partModelFlowSizeTypeQty.setPartFlow(standardParts.getPart_flow());//20240218 修改
                         partModelFlowSizeTypeQty.setPartFlow(part_flow);
                         partModelFlowSizeTypeQty.setSizeTypeNo(standardParts.getSize_type_no());
                     }
                     partModelFlowSizeTypeQtyList.add(partModelFlowSizeTypeQty);
                 }
             }
             //如果“预码放工件型号列表”不为空
             if (partModelFlowSizeTypeQtyList.size() > 0) {
                 //将“码盘工位编号”（作为key）和“预码放工件型号列表”（作为value）放到变量“码盘工位预码放工件型号列表”中
                 resultMap.put(stackStationNo, partModelFlowSizeTypeQtyList);
             }
         }

         //返回变量“码盘工位预码放工件型号列表”
         return resultMap;
     }

    /**
     *  获取分拣停靠位需分拣工件型号数量集合
     * @param partsOfSortingStation3List 停靠位下三级工位需分拣工件列表
     * @return 停靠位需分拣工件型号数量集合
     */
     public Map<String, Integer> getPartModelAndQtyOfStation2(List<PartsOfStation3> partsOfSortingStation3List){
         Map<String, Integer> resultMap = new HashMap<>();

         //遍历入参“停靠位下三级工位需分拣工件列表”
         for(PartsOfStation3 poss : partsOfSortingStation3List){
             //取得“需分拣工件列表”List<Part>
             List<Part> partList = poss.getParts();
             //遍历“需分拣工件列表”List<Part>
             for(Part p : partList){
                 String partModel = p.getPartModel();
                 int qty = 0;
                 //如果该工件的工件型号在“需分拣工件型号数量集合”中不存在，将该“工件型号”和“数值1”放到集合“需分拣工件型号数量集合”中
                 //如果存在，将集合中该“工件型号”的数量（qty）加1
                 if(resultMap.containsKey(partModel)){
                     qty = resultMap.get(partModel);
                 }
                 qty += 1;
                 resultMap.put(partModel,qty);
             }
         }
         return resultMap;
     }


    public Map<String, Integer> getPartModelAndQtyOfStation3(List<Part> partList){
        Map<String, Integer> resultMap = new HashMap<>();

//        //遍历入参“停靠位下三级工位需分拣工件列表”
//        for(PartsOfStation3 poss : partsOfSortingStation3List){
//
//        }
        //取得“需分拣工件列表”List<Part>
//        List<Part> partList = poss.getParts();
        //遍历“需分拣工件列表”List<Part>
        for(Part p : partList){
            String partModel = p.getPartModel();
            int qty = 0;
            //如果该工件的工件型号在“需分拣工件型号数量集合”中不存在，将该“工件型号”和“数值1”放到集合“需分拣工件型号数量集合”中
            //如果存在，将集合中该“工件型号”的数量（qty）加1
            if(resultMap.containsKey(partModel)){
                qty = resultMap.get(partModel);
            }
            qty += 1;
            resultMap.put(partModel,qty);
        }
        return resultMap;
    }

    private Map<String, Integer> getPartFlowAndQtyOfStation3(List<Part> partList) {
        Map<String, Integer> resultMap = new HashMap<>();

        for (Part p : partList) {
            String partFlow = p.getPartFlow();
            int qty = 0;
            //如果该工件的工件型号在“需分拣工件型号数量集合”中不存在，将该“工件型号”和“数值1”放到集合“需分拣工件型号数量集合”中
            //如果存在，将集合中该“工件型号”的数量（qty）加1
            if (resultMap.containsKey(partFlow)) {
                qty = resultMap.get(partFlow);
            }
            qty += 1;
            resultMap.put(partFlow, qty);
        }
        return resultMap;
    }


    /**
     *  获取分拣策略4的需分拣工件列表
     * @param partsOfStation3List 停靠位下三级工位需分拣工件列表（按工件序号正序排序）
     * @param station3s 停靠位下三级工位列表
     * @param isVirtualSteel 是否虚拟钢板
     * @return 分拣策略4对应的三级工位需分拣工件列表
     */
    public List<PartsOfStation3> getPartsOfSortingStrategy4(List<PartsOfStation3>  partsOfStation3List,
                                                            List<Station> station3s,boolean isVirtualSteel){
        //TODO:实现逻辑后续完善
        return partsOfStation3List;
    }

    /**
     *  获取分拣策略50的需分拣工件列表
     * @param partsOfStation3List 停靠位下三级工位需分拣工件列表（按工件序号正序排序）
     * @param station3s 停靠位下三级工位列表
     * @param isVirtualSteel 是否虚拟钢板
     * @return 分拣策略3对应的三级分拣工位需分拣工件列表
     */
    public List<PartsOfStation3> getPartsOfSortingStrategy50(List<PartsOfStation3> partsOfStation3List,
                                                             List<Station> station3s,Station station2){
        boolean isVirtualSteel = station2.getIsVirtualSteel();
   //     String stationNo2 = station2.getStationNo();
        //取得“码盘工位预码放工件型号列表”
        //Map<String,List<PartModelFlowSizeTypeQty>> key:stackStationNo1//码盘工位编号， value: partModels//预码放工件型号列表
        //根据“分拣停靠位下三级分拣工位列表”调用“获取码盘工位预码放工件型号列表”方法
        Map<String,List<PartModelFlowSizeTypeQty>> prePartModelMap = getStackPartModels(station3s,isVirtualSteel);

        //取得“码盘工位预码放工件流向列表”
        //Map<String， List<PartFlowAndSizeType>> key: stackStationNo1//码盘工位编号 value: partFlowAndSizeTypes//预码放工件流向和尺寸类型列表
        //调用“获取码盘工位预码放工件流向列表”方法。
        Map<String,List<PartFlowAndSizeType>> partFlowAndSizeTypeMap = getStackPartFlows(station3s,isVirtualSteel);

        //取得“停靠位需分拣工件型号数量集合”
        //Map<String,int> key:partModel//工件型号， value: qty//工件型号数量
        //根据入参“分拣停靠位下三级分拣工位需分拣工件列表”调用“获取分拣停靠位需分拣工件型号数量集合”方法。
        Map<String,Integer> partModelCountMap = getPartModelAndQtyOfStation2(partsOfStation3List);

        //将入参“分拣停靠位下三级分拣工位列表”List转成Map<String,Station> key：工位编号，value：工位实体
        Map<String,Station> sortingStation3Map = new HashMap<>();
        for(Station s : station3s){
            String stationNo = s.getStationNo();
            sortingStation3Map.put(stationNo,s);
        }

        //对每个三级工位的需分拣工件列表按分拣策略10排序
        for (PartsOfStation3 poss : partsOfStation3List) {
            String sortingStationNo3 = poss.getSortingStationNo3();
            List<Part> parts = poss.getParts();

            //取得当前“三级工位”实体
            Station sortingStation3 = sortingStation3Map.get(sortingStationNo3);

            //取得“三级工位编号”对应的码盘工位“预码放工件型号列表”
            //根据“三级分拣工位”的（一级）“码盘工位编号”属性从“码盘工位预码放工件型号列表”中获取
            String stackStationNo = sortingStation3.getStackStationNo();
            List<PartModelFlowSizeTypeQty> partModels = prePartModelMap.get(stackStationNo);

            //取得“三级工位编号”对应的码盘工位“预码放工件流向列表”
            //根据“三级分拣工位”的（一级）“码盘工位编号”属性从“码盘工位预码放工件流向列表”中获取
            List<PartFlowAndSizeType> partFlows = partFlowAndSizeTypeMap.get(stackStationNo);

            //将“三级分拣工位编号”对应的码盘工位“预码放工件型号列表”List转成Map<String,Integer> key:partModel工件型号 value:qty工件数量
            Map<String,Integer> partModelMap = new HashMap<>();
            if (partModels!=null){
                for(PartModelFlowSizeTypeQty pm : partModels){
                    String partModel = pm.getPartModel();
                    int qty = pm.getQty();
                    partModelMap.put(partModel,qty);
                }
            }

            //将“预码放工件流向列表”List转成Map<String,Set<Integer>> key:partFlow工件流向 value:Set<Integer>可放置工件尺寸类型Set
            Map<String,Set<Integer>> partFlowsMap = new HashMap<>();
            if (partFlows!=null){
                for(PartFlowAndSizeType pf : partFlows){
                    String partFlow = pf.getPartFlow();

                    String partSizeTypes = pf.getPartSizeTypes();
                    String[] strArray = partSizeTypes.split(",");

                    Set<Integer> set = new HashSet<>();
                    for (String s : strArray) {
                        int num = Integer.parseInt(s);
                        set.add(num);
                    }
                    partFlowsMap.put(partFlow,set);
                }
            }


            //对“需分拣工件列表”List<Part>按分拣策略3排序
            parts.sort((o1, o2) -> {
                String o1PartModel = o1.getPartModel();
                String o2PartModel = o2.getPartModel();
                String o1PartFlow = o1.getPartFlow();
                String o2PartFlow = o2.getPartFlow();
                int o1SizeTypeNo = o1.getSizeTypeNo();
                int o2SizeTypeNo = o2.getSizeTypeNo();


                //排序优先级1：托盘已有工件型号及数量
                boolean isContainsO1 = partModelMap.containsKey(o1PartModel);
                boolean isContainsO2 = partModelMap.containsKey(o2PartModel);
                if (isContainsO1 && !isContainsO2) {
                    return -1;
                }
                if (!isContainsO1 && isContainsO2) {
                    return 1;
                }
                if (isContainsO1 && isContainsO2) {
                    int o1Qty = partModelMap.get(o1PartModel);
                    int o2Qty = partModelMap.get(o2PartModel);
                    if (o1Qty > o2Qty) {
                        return -1;
                    } else if (o1Qty < o2Qty) {
                        return 1;
                    }else {
                        return o1PartModel.compareTo(o2PartModel);
                    }
                }

                //排序优先级2：托盘已有工件流向
                boolean isContainsO1Flow = false;
                boolean isContainsO2Flow = false;
                //将“预码放工件流向列表”List转成Map<String,Set<Integer>> key:partFlow工件流向 value:Set<Integer>可放置工件尺寸类型Set
                if (partFlowsMap.containsKey(o1PartFlow) && partFlowsMap.get(o1PartFlow).contains(o1SizeTypeNo)) {
                    isContainsO1Flow = true;
                }
                if (partFlowsMap.containsKey(o2PartFlow) && partFlowsMap.get(o2PartFlow).contains(o2SizeTypeNo)) {
                    isContainsO2Flow = true;
                }
                if (isContainsO1Flow && !isContainsO2Flow) {
                    return -1;
                }
                if (!isContainsO1Flow && isContainsO2Flow) {
                    return 1;
                }

                if (isContainsO1Flow&&isContainsO2Flow){
                    AtomicReference<String> atomicReference1 = new AtomicReference<>();
                    AtomicReference<String> atomicReference2 = new AtomicReference<>();
                    partFlows.forEach(item->{
                        String partFlow = item.getPartFlow();
                        String partSizeTypes = item.getPartSizeTypes();
                        if (partFlow.equals(o1PartFlow)){
                            atomicReference1.set(partSizeTypes);
                        }
                        if (partFlow.equals(o2PartFlow)){
                            atomicReference2.set(partSizeTypes);
                        }
                    });
                    int compareTo = atomicReference1.get().compareTo(atomicReference2.get());
                    if (compareTo==0){
                        return o1PartModel.compareTo(o2PartModel);
                    }else {
                        return compareTo ;
                    }

                }

                //排序优先级3：尺寸类型大
                if (o1SizeTypeNo > o2SizeTypeNo) {
                    return -1;
                } else if (o1SizeTypeNo < o2SizeTypeNo) {
                    return 1;
                }

                //排序优先级4：型号数量多 如果数量相同按照工件型号正序
                int o1Count = partModelCountMap.get(o1PartModel);
                int o2Count = partModelCountMap.get(o2PartModel);
                if (o1Count > o2Count) {
                    return -1;
                } else if (o1Count < o2Count) {
                    return 1;
                }else {
                    return o1PartModel.compareTo(o2PartModel);
                }

            });
        }
        //返回入参“停靠位下三级工位需分拣工件列表”
        return partsOfStation3List;
    }

    /**
     * 获取码盘工位预码放工件流向列表
     * @param station3s 分拣停靠位下三级分拣工位列表
     * @param isVirtualSteel 是否虚拟钢板
     * @return 码盘工位预码放工件流向列表
     */
    public Map<String, List<PartFlowAndSizeType>> getStackPartFlows(List<Station> station3s,boolean isVirtualSteel){

        //定义变量“码盘工位预码放工件流向列表”
        Map<String, List<PartFlowAndSizeType>> resultMap = new HashMap<>();
        //取得“码盘工位编号列表”
        HashSet<String> stackStationNo1s = new HashSet<>();
        for(Station s : station3s){
            if(isVirtualSteel){
                String stackStationNo = s.getStationNoL1();
                stackStationNo1s.add(stackStationNo);
            }else{
                String stackStationNo = s.getStackStationNo();
                stackStationNo1s.add(stackStationNo);
            }
        }
        //取得“码盘工位预码放工件流向列表”
        //码盘工位编号
        for (String stackStationNo : stackStationNo1s) {
            //取得“可用的托盘位置编号列表”Set<String> palletPositionNos
            JSONArray palletPositionNoList = stationService.getPalletPositionNos(stackStationNo,null,null,null,null,null,false);
//            Set<String> palletPositionNos = new HashSet<>(palletPositionNoList);

            //取得“预码放工件流向和尺寸类型列表”List<PartFlowAndSizeType>
            List<PartFlowAndSizeType> partFlowAndSizeTypesList = new ArrayList<>();

            //通过“托盘基础信息表、托盘已码放工件信息表”关联查询预码放工件型号和数量
            List<Map<String, Object>> dbPartFlowAndSizeTypesList =
                    palletPostStackPartService.getPartFlowAndSizeTypesByPalletPositionIds(palletPositionNoList);

            //如果查询结果列表不为空，遍历查询结果列表
            if (dbPartFlowAndSizeTypesList != null && dbPartFlowAndSizeTypesList.size() > 0) {
                for (Map<String, Object> map : dbPartFlowAndSizeTypesList) {
                    String part_flow = StringUtils.getStringValue(map.get("part_flow"));
                    String part_types = StringUtils.getStringValue(map.get("part_types"));
                    PartFlowAndSizeType partFlowAndSizeType = new PartFlowAndSizeType();
                    partFlowAndSizeType.setPartFlow(part_flow);
                    partFlowAndSizeType.setPartSizeTypes(part_types);
                    partFlowAndSizeTypesList.add(partFlowAndSizeType);
                }
            }
            //如果“预码放工件流向和尺寸类型列表”不为空
            if (partFlowAndSizeTypesList.size() > 0) {
                //将“码盘工位编号”（作为key）和“预码放工件型号列表”（作为value）放到变量“码盘工位预码放工件型号列表”中
                resultMap.put(stackStationNo, partFlowAndSizeTypesList);
            }
        }

        //返回变量“码盘工位预码放工件流向和尺寸类型列表”
        return resultMap;
    }



    /**
     * 更新托盘预分配工件实时表的分拣顺序号
     * @param partsOfSortingStation3List 三级分拣工位需分拣工件列表
     * @param station3s 三级分拣工位需分拣工件列表
     * @param taskNo 任务编号
     */
    public void updatePartSortOrderNum(List<PartsOfStation3> partsOfSortingStation3List,List<Station> station3s,String taskNo){
        //整理入参partsOfSortingStation3List为Map<String,List<Part>> key:sortingStationNo3; //三级分拣工位编号,value:parts; //工件列表
        Map<String,List<Part>> partsOfSortingStation3Map = new HashMap<>();
        if(partsOfSortingStation3List != null && partsOfSortingStation3List.size() > 0){
            for(PartsOfStation3 poss : partsOfSortingStation3List){
                String sortingStationNo3 = poss.getSortingStationNo3();
                List<Part> partList = poss.getParts();
                List<Part> mapValueList = new ArrayList<>();
                if(partsOfSortingStation3Map.containsKey(sortingStationNo3)){
                    mapValueList = partsOfSortingStation3Map.get(sortingStationNo3);
                }
                mapValueList.addAll(partList);
                partsOfSortingStation3Map.put(sortingStationNo3,mapValueList);
            }
        }
        //如果入参“三级分拣工位列表”不为空，遍历“三级分拣工位列表”中每一个“三级分拣工位”
        if(station3s != null && station3s.size() > 0){
            for(Station station : station3s){
                int sortOrderNo = 0;//定义并初始化变量“当前分拣顺序号”
                String thirdLayerStationNo = station.getStationNo();
                String secondLayerStationNo = station.getParentId();
                List<Part> partList = partsOfSortingStation3Map.get(thirdLayerStationNo);
                //取得当前“三级分拣工位”的“最大分拣顺序号”
                List<Map<String, Object>> palletPreAllocatePartRealtimesList =
                        palletPreAllocatePartRealtimesService.getBytaskNoAndStationNo(taskNo,
                        secondLayerStationNo, thirdLayerStationNo,null,null);
                if(palletPreAllocatePartRealtimesList != null && palletPreAllocatePartRealtimesList.size() > 0){
                    Map<String, Object> palletPreAllocatePartRealtimesMap =
                            palletPreAllocatePartRealtimesList.get(palletPreAllocatePartRealtimesList.size()-1);
                    sortOrderNo = StringUtils.getIntegerValue(palletPreAllocatePartRealtimesMap.get("sort_order_num"));
                }
                //遍历“工件列表”中每一个工件
                if(partList != null && partList.size() > 0){
                    for(Part p : partList){
                        //“当前分拣顺序号” = “当前分拣顺序号” + 1
                        sortOrderNo = sortOrderNo + 1;
                        String palletPreAllocatePartRealtimesId = p.getPalletPreAllocatePartRealtimesId();
                        //根据工件的“托盘预分配工件实时表id”属性更新“托盘预分配工件实时表”的“分拣顺序号”为“当前分拣顺序号”
                        palletPreAllocatePartRealtimesService.updateSortOrderNum(palletPreAllocatePartRealtimesId,sortOrderNo);
                    }
                }
            }
        }
    }

    /**
     * 获取单抓三级分拣工位列表
     * @param station3s 三级工位列表
     * @return 单抓三级分拣工位列表
     */
    public List<Station> getStation3sOfSingleGrab(List<Station> station3s){
        //定义变量“单抓三级工位列表”
        List<Station> sortingStation3sOfSingleGrab = new ArrayList<>();
        //取得“单抓三级工位列表”
        //遍历入参“三级工位列表”List<Station>
        if(station3s != null && station3s.size() > 0){
            for(Station station : station3s){
                //如果当前“三级工位”的“是否机器人小件输送线工位”属性值为“是”，返回入参“三级工位列表”
                boolean isRobotLineType = station.getIsRobotLineType();
                if(isRobotLineType){
                    return station3s;
                }
                //如果当前“三级工位”的“是否桁架中大件输送线”属性值为“是”，
                //并且“工位类型”属性值为“3202：双桁架”，继续处理下一个“三级工位”
                boolean isTrussLineType = station.getIsTrussLineType();
                int stationType = station.getStationType();
                if(isTrussLineType && station.getIsDoubleTruss()){
                    continue;
                }
                //将当前“三级工位”加入变量“单抓三级工位列表”
                sortingStation3sOfSingleGrab.add(station);
            }
        }
        //返回变量“单抓三级工位列表”
        return sortingStation3sOfSingleGrab;
    }

    /**
     * 获取双抓三级工位列表
     * @param station3s 三级工位列表
     * @return 双抓三级工位列表
     */
    public List<Station> getStation3sOfDoubleGrab(List<Station> station3s){
        //定义变量“双抓三级工位列表”
        List<Station> sortingStation3sOfDoubleGrab = new ArrayList<>();
        //取得“双抓三级工位列表”
        //遍历入参“三级工位列表”List<Station>
        if(station3s != null && station3s.size() > 0){
            for(Station station : station3s){
                //如果当前“三级工位”的“是否桁架中大件输送线”属性值为“是”，并且“工位类型”属性值为“3202：双桁架”
                //将当前“三级工位”加入变量“双抓三级工位列表”
                boolean isTrussLineType = station.getIsTrussLineType();
                if(isTrussLineType && station.getIsDoubleTruss()){
                    sortingStation3sOfDoubleGrab.add(station);
                }
            }
        }
        //返回变量“双抓三级分拣工位列表”
        return sortingStation3sOfDoubleGrab;
    }

    /**
     * 虚拟钢板就位时执行的分拣策略
     * @param station2 码盘停靠位实体
     * @param virtualPalletsNo 虚拟托盘编号
     * @return 三级工位需分拣工件列表
     * */
    public List<PartsOfStation3> execute(Station station2,String virtualPalletsNo){
        List<PartsOfStation3> resultList = new ArrayList<>();//本方法返回值“三级分拣工位需分拣工件列表”
        String firstLayerStationNo = station2.getStationNoL1();//一级工位号
        String secondLayerStationNo = station2.getStationNo();//二级工位号
        //获取该分拣工位对应的锁对象
        ReentrantLock sortingStrategyLock =  GlobalLock.getStationLocksOfSortingStrategy(firstLayerStationNo);
        try {
            //加锁
            sortingStrategyLock.lock();
            //获取码盘停靠位下“三级工位需分拣工件列表”，调用“获取码盘停靠位下三级码盘工位需分拣工件列表”方法
            resultList = getPartsOfStation3(station2,virtualPalletsNo);
        }catch (Exception e){
            e.printStackTrace();

        }finally {
            //释放锁
            sortingStrategyLock.unlock();
            //返回“三级分拣工位需分拣工件列表”
            return resultList;
        }
    }

    /**
     * 获取码盘停靠位下三级码盘工位需分拣工件列表
     * @param station2 码盘停靠位实体
     * @param virtualPalletsNo 虚拟托盘编号
     * @return 码盘停靠位下三级码盘工位需分拣工件列表
     * */
    public List<PartsOfStation3> getPartsOfStation3(Station station2,String virtualPalletsNo) throws Exception {
        //定义变量“码盘停靠位下三级码盘工位需分拣工件列表”
        List<PartsOfStation3>  partsOfStation3List = new ArrayList<>();
        //取得“虚拟托盘基础信息”。
        //根据输入参数“虚拟托盘编号”、“码盘停靠位工位编号”从“虚拟托盘基础信息表”查询相应数据。
        //如果数据不存在 或 状态不为“5码盘进行中”，记录相应错误日志，抛出该异常。
        VirtualPallets virtualPallets = virtualPalletsService.getVirtualPalletsStack(null,station2.getStationNo(),
                virtualPalletsNo,5);
        if(virtualPallets == null){
            //TODO 记录相应错误日志，抛出该异常
            throw new Exception("获取虚拟托盘基础信息失败");
        }
        //获取“码盘停靠位需分拣工件列表”List<Part>
        String sql = "SELECT" +
                " s.part_model AS id,s.part_model," +
                " s.id AS virtual_pallet_part_id," +
                " s.casing_model AS casing_id," +
                " s.new_sort_number sort_number," +
                " s.size_type_no," +
                " s.part_flow," +
                " s.graph_code_content," +
                " s.plain_code_content," +
                " s.station_no3 stackStationNo3" +
                " FROM" +
                " virtual_pallet_parts s left join VIRTUAL_PALLETS p  on s.virtual_pallet_id = p.id " +
                " WHERE" +
                " p.pallet_position_no = '" + virtualPalletsNo + "' " +
                " AND s.station_no2 = '" + station2.getStationNo() + "' " +
                " AND s.stack_status = 0 " +
                " ORDER BY s.grab_type DESC, s.station_no3 ASC, s.new_sort_number ASC;";
        List<Part> partList = virtualPalletsService.findBeanListBySql(Part.class, sql);
        //如果列表为空，记录相应info级日志，返回变量“分拣停靠位下三级分拣工位需分拣工件列表”（当前为空列表），结束处理
        if(partList == null || partList.size() == 0){
            //TODO 记录相应info级日志
            return partsOfStation3List;
        }

        //定义变量“上一个三级码盘工位编号”
        String lastStackStationNo3 = null;
        //定义变量“当前三级码盘工位需分拣工件列表”
        List<Part> curParts = null;

        //取得“码盘停靠位下三级码盘工位需分拣工件列表”
        for (Part p: partList) {
            String thirdLayerStation = p.getStackStationNo3();
            //如果该需分拣工件的“三级码盘工位编号”属性值与“上一个三级码盘工位编号”不同
            if(StringUtils.isNotEmpty(thirdLayerStation) && !thirdLayerStation.equals(lastStackStationNo3)){
                curParts = new ArrayList<> ();
                //组装成PartsOfStation3对象,添加到变量“码盘停靠位下三级码盘工位需分拣工件列表”
                PartsOfStation3 partsOfSortingStation3 = new PartsOfStation3();
                partsOfSortingStation3.setSortingStationNo3(thirdLayerStation);
                partsOfSortingStation3.setParts(curParts);
                partsOfStation3List.add(partsOfSortingStation3);
            }
            curParts.add(p);
            lastStackStationNo3 = thirdLayerStation;
        }

        //如果“分拣停靠位工位数据”中“分拣策略”属性为“1:按工件排列顺序分拣”，返回变量“分拣停靠位下三级分拣工位需分拣工件列表”
        int sortingStrategy = station2.getSortingStrategy();
        if(1 == sortingStrategy){
            return partsOfStation3List;
        }
        //取得“码盘停靠位下三级码盘工位列表”
        List<Station> thirdLayerStationList = getSortingStation3sOfSortingStation2(station2.getStationNo(), null);

        //得到新的“码盘停靠位下三级码盘工位需分拣工件列表”
        List<PartsOfStation3> newPartsOfStation3List;
        if(2 == sortingStrategy){
            //如果“码盘停靠位工位实体”中“分拣策略”属性为“2:按工件尺寸型号数量分拣”，调用“获取分拣策略2的需分拣工件列表”方法
            newPartsOfStation3List = getPartsOfSortingStrategy2(partsOfStation3List,
                    thirdLayerStationList,station2);
        }else if(3 == sortingStrategy){
            //如果“分拣停靠位工位实体”中“分拣策略”属性为“3:双桁架均衡分拣”，将变量“分拣停靠位下三级分拣工位需分拣工件列表”赋给变量“新的分拣停靠位下三级分拣工位需分拣工件列表”。
            newPartsOfStation3List = partsOfStation3List;
        }else if(4 == sortingStrategy){
            //如果码盘停靠位工位实体中“分拣策略”属性为“4:错序分拣”，调用“获取分拣策略4的需分拣工件列表”方法
            newPartsOfStation3List = getPartsOfSortingStrategy4(partsOfStation3List,
                    thirdLayerStationList,station2.getIsVirtualSteel());
        }else if(50 == sortingStrategy){
            //如果码盘停靠位工位实体中“分拣策略”属性为“10:按需分拣（按托盘工件型号流向，需分拣工件尺寸型号数量分拣）”
            //调用“获取分拣策略10的需分拣工件列表”方法
            newPartsOfStation3List = getPartsOfSortingStrategy50(partsOfStation3List,
                    thirdLayerStationList,station2);
        }else {
            //如果分拣停靠位工位数据中“分拣策略”属性为其他值，记录错误日志“该分拣策略暂不支持”，抛出该异常
            throw new Exception("该分拣策略暂不支持");
        }
        //更新虚拟托盘工件表的抓取工件序号。
        //如果分拣停靠位工位实体中“分拣策略”属性值小于“10:按需分拣
        if(sortingStrategy < 50){
            List<Station> station3sOfDoubleGrab = null;//“双抓三级码盘工位列表”List<Station> station3sOfDoubleGrab
            List<Station> station3sOfSingleGrab;//“单抓三级码盘工位列表”List<Station> station3sOfSingleGrab

            if(station2.getIsRobotLineType()){
                //如果“码盘停靠位工位实体”的“是否机器人小件输送线工位”属性为true
                //“双抓三级码盘工位列表”为空
                //“停靠位下三级码盘工位列表”即为“单抓三级分拣工位列表”
                station3sOfSingleGrab = thirdLayerStationList;
            }else{
                //根据上面取得的“双抓三级码盘工位列表”调用“获取双抓三级工位列表”方法
                station3sOfDoubleGrab = getStation3sOfDoubleGrab(thirdLayerStationList);
                //根据上面取得的“停靠位下三级码盘工位列表”调用“获取单抓三级工位列表”方法
                station3sOfSingleGrab = getStation3sOfSingleGrab(thirdLayerStationList);
            }
            //如果“双抓三级码盘工位列表”不为空
            //根据新的“码盘停靠位下三级码盘工位需分拣工件列表”、“双抓三级码盘工位列表”、“虚拟托盘编号”调用“更新虚拟托盘工件表的抓取工件序号”方法
            if(station3sOfDoubleGrab != null && station3sOfDoubleGrab.size() > 0){
                updateVirtualPalletPartGrabOrderNum(newPartsOfStation3List,station3sOfDoubleGrab,virtualPalletsNo);
            }
            //如果“单抓三级码盘工位列表”不为空
            //根据新的“码盘停靠位下三级码盘工位需分拣工件列表”、“单抓三级码盘工位列表”、“虚拟托盘编号”调用“更新虚拟托盘工件表的抓取工件序号”方法
            if(station3sOfSingleGrab != null && station3sOfSingleGrab.size() > 0){
                updateVirtualPalletPartGrabOrderNum(newPartsOfStation3List,station3sOfSingleGrab,virtualPalletsNo);
            }
        }

        return newPartsOfStation3List;
    }

    /**
     * 更新虚拟托盘工件表的抓取工件序号
     * @param partsOfStation3List 三级码盘工位需分拣工件列表
     * @param stackStation3s 三级码盘工位列表
     * @param virtualPalletNo 虚拟托盘编号
     * @return 码盘停靠位下三级码盘工位需分拣工件列表
     * */
    public void updateVirtualPalletPartGrabOrderNum(List<PartsOfStation3> partsOfStation3List,
                                                    List<Station> stackStation3s,String virtualPalletNo){


        //整理入参partsOfStation3List为Map<String,List<Part>> key:sortingStationNo3; //三级分拣工位编号,value:parts; //工件列表
        Map<String,List<Part>> partsOfSortingStation3Map = new HashMap<>();
        if(partsOfStation3List != null && partsOfStation3List.size() > 0){
            for(PartsOfStation3 poss : partsOfStation3List){
                String sortingStationNo3 = poss.getSortingStationNo3();
                List<Part> partList = poss.getParts();
                List<Part> mapValueList = new ArrayList<>();
                if(partsOfSortingStation3Map.containsKey(sortingStationNo3)){
                    mapValueList = partsOfSortingStation3Map.get(sortingStationNo3);
                }
                mapValueList.addAll(partList);
                partsOfSortingStation3Map.put(sortingStationNo3,mapValueList);
            }
        }
        //如果入参“三级分拣工位列表”不为空，遍历“三级分拣工位列表”中每一个“三级分拣工位”
        if(stackStation3s != null && stackStation3s.size() > 0){
            for(Station station : stackStation3s){
                int grabOrderNo  = 0;//定义并初始化变量“当前抓取工件序号”
                String thirdLayerStationNo = station.getStationNo();
                String secondLayerStationNo = station.getParentId();
                List<Part> partList = partsOfSortingStation3Map.get(thirdLayerStationNo);
                //取得当前“三级码盘工位”的“最大抓取工件序号”
                List<Map<String, Object>> virtualPalletPartsList =
                        virtualPalletPartsService.getByVirtualPalletNoAndStationL3No(virtualPalletNo,thirdLayerStationNo);
                if(virtualPalletPartsList != null && virtualPalletPartsList.size() > 0){
                    Map<String, Object> palletPreAllocatePartRealtimesMap =
                            virtualPalletPartsList.get(0);
                    grabOrderNo = StringUtils.getIntegerValue(palletPreAllocatePartRealtimesMap.get("sort_order_num"));
                }
                //遍历“工件列表”中每一个工件
                if(partList != null && partList.size() > 0){
                    for(Part p : partList){
                        //“当前抓取工件序号” = “当前抓取工件序号” + 1
                        grabOrderNo = grabOrderNo + 1;
                        String virtualPalletPartId = p.getVirtualPalletPartId();
                        //根据工件的“虚拟托盘工件表id”属性更新“虚拟托盘工件表”的“抓取工件序号”为“当前抓取工件序号”
                        virtualPalletPartsService.updateSortOrderNum(virtualPalletPartId,grabOrderNo);
                    }
                }
            }
        }
    }


    /**
     * 3.1.1.9.获取分拣策略11的需分拣工件列表
     * 分拣策略11：按联抓工件数量顺序分拣。联抓工件数量多的优先分拣，如果联抓工件数量相同时按工件在钢板上排列顺序从左到右从上到下分拣。
     * 方法名称：getPartsOfSortingStrategy11
     * 输入参数：
     * 停靠位下三级工位需分拣工件列表（按工件序号正序排序）：
     * List<PartsOfStation3>  PartsOfStation3List
     * 【Bean：PartsOfStation3，包含属性：String stationNo3//三级工位编号, List<Part> parts//工件列表】
     * 停靠位下三级工位列表：List<Station> station3s
     * 是否虚拟钢板：boolean isVirtualSteel
     * 生产任务编号：String taskNo
     * 二级工位实体：Station station2
     * 返回值：
     * 分拣策略11对应的三级工位需分拣工件列表
     * List<PartsOfStation3>
     */
    public List<PartsOfStation3> getPartsOfSortingStrategy11( List<PartsOfStation3> PartsOfStation3List,List<Station> station3s ,boolean isVirtualSteel,String taskNo,Station station2 ){
        //(1)获取“联抓工件编号集合”。Map<int,String> jointPartNoMap,key为“工件序号”，value为“联抓编号”。
        /**
         * 改为 key为连抓编号，value 为工件序号集合
         */
        Map<String,List<String>> jointPartNoMap = new HashMap<>();
            //①　获取“任务工件信息列表”taskPartList。
        // 从“生产任务子表”和“托盘预分配工件实时表”联查：
        // “生产任务子表”的“工件序号”和“联抓编号”，
        // 联查条件：“任务编号”和“工件序号”。
        // 查询条件：“任务编号”为入参“生产任务编号”、“工位编号”为入参“二级工位实体”的工位编号。
        String sql = "SELECT\n" +
                "\ttp.sort_number,\n" +
                "\ttp.joint_grab_no\n" +
                "FROM\n" +
                "\t`task_parts` tp\n" +
                "\tINNER JOIN pallet_pre_allocate_part_realtimes pp ON tp.sort_number = pp.sort_number \n" +
                "\tAND tp.task_id = pp.task_no \n" +
                "WHERE\n" +
                "\ttp.task_id = '"+taskNo+"' \n" +
                "\tAND pp.station_no = '"+station2.getStationNo()+"'";
            //②　遍历“任务工件信息列表”（taskPartList），
        List<Map<String, Object>> taskPartList = standardPartsService.findListBySql(sql,null);
        // 将每条“任务工件信息”按照“联抓工件编号集合”（jointPartNoMap）的key和value要求添加到“联抓工件编号集合”（jointPartNoMap）中。
        if(taskPartList != null && taskPartList.size() > 0){
            for(Map<String, Object> taskPartMap : taskPartList){
                String jointGrabNo = StringUtils.getStringValue(taskPartMap.get("joint_grab_no"));
                String sort_number = StringUtils.getStringValue(taskPartMap.get("sort_number"));
                if (jointPartNoMap.containsKey(jointGrabNo)){
                    jointPartNoMap.get(jointGrabNo).add(sort_number);
                }else {
                    ArrayList<String> arrayList = new ArrayList<>();
                    arrayList.add(sort_number);
                    jointPartNoMap.put(jointGrabNo,arrayList);
                }

            }
        }
        /**
         * 目的是为了将PartsOfStation3List的集合中一个俩抓编号只保留一个工件
         */
        //(2)定义变量“已使用联抓编号集合”Set<String> usedJointPartSet。
        //(3)遍历入参“停靠位下三级工位需分拣工件列表”，对于每条“停靠位下三级工位需分拣工件”执行以下逻辑：
            //①　清空变量“已使用联抓编号集合”。
            //②　遍历当前“停靠位下三级工位需分拣工件”的“工件列表”，对于每条“工件信息”执行以下逻辑：
                //A.获取“联抓编号”，通过当前“工件信息”的工件编号从“联抓工件编号集合”获取。
                //B.如果“已使用联抓编号集合”包含获取的“联抓编号”，跳过当前“工件信息”。
                //C.将当前“工件信息”的“联抓编号”设置为获取的“联抓编号”。
                //D.将“联抓编号”添加到“已使用联抓编号集合”中。
            //③　对当前“停靠位下三级工位需分拣工件”的“工件列表”按照“联抓编号”倒序排序。
            //④　用lambda表达式取出当前“停靠位下三级工位需分拣工件”的“工件列表”中“联抓编号”非空的实体列表，替换当前列表。
        //(4)返回入参“停靠位下三级工位需分拣工件列表”。
        /**
         *
         */
        //遍历jointPartNoMap 将 连抓编号赋值给 PartsOfStation3List 中的part 属性
        for(String key : jointPartNoMap.keySet()){
            List<String> list = jointPartNoMap.get(key);
            //遍历PartsOfStation3List
            for(PartsOfStation3 partsOfStation3 : PartsOfStation3List){
                List<Part> partList = partsOfStation3.getParts();
                for(Part part : partList){
                    Integer sortNumber = part.getSortNumber();
                    if (list.contains(sortNumber.toString())){
                        part.setJoint_grab_no(key);
                    }
                }
            }
        }
        //PartsOfStation3List 去重 按照 part 中的连抓编号去重
        //遍历PartsOfStation3List
        for(PartsOfStation3 partsOfStation3 : PartsOfStation3List) {
            List<Part> partList = partsOfStation3.getParts();

            // 空值检查
            if (partList == null || partList.isEmpty()) {
                continue;
            }

            // 对 partList 去重并按照连抓编号倒叙排序
//            partList = partList.stream()
//                    .filter(distinctByKey(Part::getJoint_grab_no))
//                    .sorted(Comparator.comparing(Part::getJoint_grab_no).reversed())
//                    .collect(Collectors.toList());

            partList = partList.stream()
                    .filter(part -> part.getJoint_grab_no() != null || StringUtils.isNotEmpty(part.getJoint_grab_no())) // 先过滤掉 getJoint_grab_no 为 null 的元素
                    .filter(distinctByKey(Part::getJoint_grab_no))   // 再进行去重
                    .sorted(Comparator.comparing(Part::getJoint_grab_no).reversed()) // 排序
                    .collect(Collectors.toList());                   // 收集结果

            partsOfStation3.setParts(partList);
        }
        return PartsOfStation3List;
    }

    /**
     * 泛型定义：接受任何类型T的对象和ID类型的键。
     * 通过给定的keyExtractor函数提取对象的键值。
     * 使用并发安全的ConcurrentHashMap.newKeySet()创建一个线程安全的集合来存储已见过的键。
     * 返回一个谓词（Predicate<T>），用于判断传入的对象T是否具有一个之前未出现过的键值，如果是新键，则添加到集合中并返回true，否则返回false
     * @param keyExtractor
     * @return
     * @param <T>
     * @param <ID>
     */
    public static <T, ID> Predicate<T> distinctByKey(Function<? super T, ? extends ID> keyExtractor) {
        Set<ID> seen = ConcurrentHashMap.newKeySet();
        return t -> {
            ID key = keyExtractor.apply(t);
            // 如果 key 为 null，使用一个新的唯一标识符
            if (key == null) {
                key = (ID) new Object(); // 每次生成一个新的对象
            }
            return seen.add(key);
        };
    }

}
