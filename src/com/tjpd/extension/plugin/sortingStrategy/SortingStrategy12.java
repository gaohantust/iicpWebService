package com.tjpd.extension.plugin.sortingStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.palletPullingStrategy.PalletPullAwayStrategy;
import com.tjpd.extension.plugin.palletizerStrategy.*;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.standardPartSucker.domain.StandardPartSucker;
import com.tjpd.sortingMatching.standardPartSucker.service.StandardPartSuckerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.LinkedHashMap;

@Service
public class SortingStrategy12 extends AbstractSortingStrategy{
    private final static Logger log = LoggerFactory.getLogger(SortingStrategy12.class);
    private LogService logService = new LogService();
    @Autowired
    private  IicpLock iicpLock;

    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPullAwayStrategy palletPullAwayStrategy;
    @Autowired
    private RedisService redisService;
    @Autowired
    private PalletBasicService  palletBasicService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletTypeService  palletTypeService;
    @Autowired
    private StandardPartSuckerService standardPartSuckerService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletizerStrategySub palletizerStrategySub;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private CasingPartService casingPartService;
    /**
     * 方法名称：preAssignParts
     * 输入参数：
     * 生产任务编号 String taskNo
     * 三级工位实体 Station station3
     * 打印日志关键字Map logFieldMap
     * 请求Bean requestBean
     * 响应Bean responseBean
     * 返回值：
     * 无
     */
    public void preAssignParts(String taskNo, Station station3, Map<String, Object> logFieldMap,
                               IicpRequestBody requestBean, IicpResponseBody responseBean) {
        String logStationNo = station3.getStationNoL1();
        if(logFieldMap == null) {
            logFieldMap = new LinkedHashMap<>();
        }
        if(requestBean == null) {
            requestBean = new IicpRequestBody();
        }
        if(responseBean == null) {
            responseBean = new IicpResponseBody();
        }
        logFieldMap.put("stationNo3",station3.getStationNo());
        logFieldMap.put("taskNo",taskNo);
        //日志中需要的关键字，与逻辑无关----start
        String casingModel = "";
        String stationNo2 = station3.getParentId();
        Station station2 = palletPostStackPartService.getStationByNo(stationNo2);
        //日志中需要的关键字，与逻辑无关----end

        /**
         * 2.整体用try,catch包围。
         *   在try内部第一行代码添加三级工位锁。调用IicpLock的stationLock方法，入参为“三级工位实体”的ID。
         *   在catch捕获中将错误信息e.getMessage()存储到responseBean中。
         *   在finally中调用IicpLock的unStationLock方法，入参为“三级工位实体”的ID。
         *
         */

        try {
            iicpLock.stationLock(station3.getId());

            //1.定义变量“联抓编号”，按照“yyyyMMddHHmmss”格式赋值。
            String grabNo = DateUtils.getCurrentYYYYMMDDHHMMSSNew();
            logFieldMap.put("grabNo",grabNo);
            //（一）获取“三级工位待抓取的工件列表”List<托盘预分配工件实体>。
            //调用“获取三级工位待抓取的工件列表”方法获取。如果“三级工位待抓取的工件列表”为空，结束处理。
            List<PalletPreAllocatePartRealtimes> waitToSortParts = getWaitToSortParts(taskNo, station3);
            if (waitToSortParts == null || waitToSortParts.size() == 0) {
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】三级工位下没有待抓取的工件",logStationNo,logFieldMap));
                return;
            }

            //日志中需要的关键字，与逻辑无关----start
            casingModel = waitToSortParts.get(0).getCasing_model();
            //日志中需要的关键字，与逻辑无关----end

            //（二）获取“可码放的托盘已有工件摞列表”。List<多次抓取工件信息Bean>
            //1.声明“可抓取码放工件列表”变量List<多次抓取工件信息Bean>。
            List<MultiGrabPart> multiGrabParts = new ArrayList<>();
            //声明“型号未满摞或无托盘位置的工件型号流向集合”变量，Set<String>。
            Set<String> modelNotFullStackSet = new HashSet<>();
            //2.获取“托盘工件摞列表”List<托盘已码放工件实体>。
            //获取“三级工位待抓取的工件列表”中的part_model,去重后组成List<String>。
            List<String> partModelList = new ArrayList<>(waitToSortParts.stream().map(PalletPreAllocatePartRealtimes::getPart_model).collect(java.util.stream.Collectors.toSet()));
            List<PalletPostStackPart> stackedParts = palletPostStackPartService.getStackedPartsList(station3,partModelList);
            //3.声明“端拾器区域掩码”变量，设置为0。
            int endSuckerAreaMask = 0;
            //4.声明“托盘信息Map”变量Map<String,Object>。
            Map<String, Object> palletInfoMap = new HashMap<>();
            //2.获取“三级工位下的托盘基础信息实体列表”。
            List<PalletBasic> palletBasicList = palletBasicService.getByStationNo3(station3.getId());
            if (palletBasicList == null || palletBasicList.size() == 0) {
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】三级工位下没有可以使用的托盘",logStationNo,logFieldMap));
                return;
            }
            //将“三级工位下的托盘基础信息实体列表”添加到“托盘信息Map”中，key为托盘基础信息实体的ID，value为托盘基础信息实体
            palletBasicList.forEach(palletBasic -> {
                palletInfoMap.put(palletBasic.getId(), palletBasic);
            });
            //5.遍历“托盘工件摞列表”，对于每个工件摞执行以下逻辑：
            for (PalletPostStackPart stackedPart : stackedParts) {
                logFieldMap.put("palletPostStackPartID",stackedPart.getId());
                logFieldMap.put("partModel",stackedPart.getPart_model());
                logFieldMap.put("suckerAreaMask",endSuckerAreaMask);
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】开始向已有工件摞分配工件",logStationNo,logFieldMap));

                //(1)调用“尝试往托盘已有工件摞码放工件”方法。将方法返回值赋值给“端拾器区域掩码”变量。
                //(2)如果“端拾器区域掩码”变量为15，跳出循环。
                endSuckerAreaMask = tryToPutPartOnPile(station3,stackedPart,waitToSortParts , multiGrabParts, modelNotFullStackSet, palletInfoMap,endSuckerAreaMask);

                logFieldMap.put("suckerAreaMask",endSuckerAreaMask);
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】结束向已有工件摞分配工件",logStationNo,logFieldMap));
                if (endSuckerAreaMask == 15) {
                    break;
                }
            }
            logFieldMap.remove("partModel");
            logFieldMap.remove("palletPostStackPartID");
            //（三）判断是否需要新工件型号的托盘码放位置，如果需要则查找并码放到新托盘位置。
            //1.声明“拉走托盘策略的工件列表”List<Part>。
            List<Part> pullAwayParts = new java.util.ArrayList<>();
            //3.如果“端拾器区域掩码”变量小于15，说明需要新工件型号的托盘码放位置。创建while无限循环，执行以下逻辑：
            while (endSuckerAreaMask < 15) {
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】已码放工件摞分配工件没有填满端拾器，需要查找托盘新位置",logStationNo,logFieldMap));
                //(1)调用“规划多工件多次抓取多次码放新托盘工件型号位置”方法，获取“新位置托盘已码放工件实体”。
                // 如果“新位置托盘已码放工件实体”为空，表示所有待抓取工件无法在所有托盘找到码放位置，跳出循环。
                PalletPostStackPart newLocationStackedPart = planNewPartIntoPallet(waitToSortParts,palletBasicList,stackedParts,modelNotFullStackSet,
                        pullAwayParts,palletInfoMap,station3,logFieldMap,requestBean,responseBean);
                if (newLocationStackedPart == null) {
                    log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】所有待抓取工件都无法在托盘中找到新位置",logStationNo,logFieldMap));
                    break;
                }

                //(2)将“新位置托盘已码放工件实体”添加到“托盘工件摞列表”中。
                stackedParts.add(newLocationStackedPart);

                logFieldMap.put("palletPostStackPartID",newLocationStackedPart.getId());
                logFieldMap.put("partModel",newLocationStackedPart.getPart_model());
                logFieldMap.put("suckerAreaMask",endSuckerAreaMask);
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】开始向新工件摞分配工件",logStationNo,logFieldMap));

                //(3)调用“尝试往托盘已有工件摞码放工件”方法。将方法返回值赋值给“端拾器区域掩码”变量。
                endSuckerAreaMask = tryToPutPartOnPile(station3,newLocationStackedPart,waitToSortParts,multiGrabParts,
                        modelNotFullStackSet,palletInfoMap,endSuckerAreaMask);

                logFieldMap.put("suckerAreaMask",endSuckerAreaMask);
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】结束向新工件摞分配工件",logStationNo,logFieldMap));
                //(4)如果“端拾器区域掩码”变量为15，跳出循环。
                if (endSuckerAreaMask == 15) break;
            }

            logFieldMap.remove("partModel");
            logFieldMap.remove("palletPostStackPartID");

            //（四）异步扩工件摞。如果“托盘工件摞列表”的长度小于“最小工件摞数量”常量，需要异步扩工件摞。
            // 在新线程中创建循环，循环次数为“最小工件摞数量”常量-“托盘工件摞列表”的长度，执行以下逻辑：
            if (stackedParts.size() < Global.MIN_PART_PILE_QTY) {
                logFieldMap.put("stackPartQty",stackedParts.size());
                logFieldMap.put("minPartPileQty",Global.MIN_PART_PILE_QTY);
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】已有工件摞数量小于最小工件摞数量要求，异步增加工件摞",logStationNo,logFieldMap));
                Map<String, Object> finalLogFieldMap = logFieldMap;
                IicpRequestBody finalRequestBean = requestBean;
                IicpResponseBody finalResponseBean = responseBean;
                new Thread(() -> {
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    int addPilesLoopEndIndex = Global.MIN_PART_PILE_QTY - stackedParts.size();
                    for (int i = 0; i < addPilesLoopEndIndex;  i++) {
                        //1.调用“规划多工件多次抓取多次码放新托盘工件型号位置”方法，获取“新位置托盘已码放工件实体”。
                        PalletPostStackPart newLocationStackedPart = planNewPartIntoPallet(waitToSortParts,palletBasicList,stackedParts,
                                modelNotFullStackSet,pullAwayParts,palletInfoMap,station3, finalLogFieldMap, finalRequestBean, finalResponseBean);
                        //2.如果“新位置托盘已码放工件实体”为空，跳出循环。
                        if (newLocationStackedPart == null) break;
                        stackedParts.add(newLocationStackedPart);
                    }
                }).start();
                logFieldMap.remove("stackPartQty");
                logFieldMap.remove("minPartPileQty");
            }
            //（五）如果“可抓取码放工件列表”的数量为0，调用拉走托盘主类的更换托盘方法，结束处理。
            if (multiGrabParts.isEmpty()) {
                log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】所有待抓取工件都无法预分配，调用拉走托盘策略",logStationNo,logFieldMap));
                palletPullAwayStrategy.getPallets(pullAwayParts, null, logFieldMap);
                return;
            }
            //（六）获取工件抓取和码放信息
            //1.调用监控中心的“返回多工件多次抓取多次码放的工件信息”接口，获取“工件抓取信息”。接口请求数据如下：
            //工位编号：入参“三级工位实体”的“一级工位编号”
            //套料图型号：“三级工位待抓取的工件列表”第一条数据的“套料图型号”
            //可码放工件列表：“可抓取码放工件列表”
            JSONObject respnseObject = palletPostStackPartService.multiGrabMultiPutPartInfos(station3.getStationNoL1(),
                    waitToSortParts.get(0).getCasing_model(),multiGrabParts,station3.getStationNoL1());
            //2.获取“工件抓取码放数据列表”。如果接口方法返回值的“code”不为0，打印错误日志，日志信息为方法返回值的“message”，结束处理。否则，将“工件抓取码放数据列表”变量设置为方法返回值的“parts”属性值。
            Integer code = respnseObject.getInteger("code");
            if (code != 0) return;
            JSONArray parts = respnseObject.getJSONArray("parts");
            //3.更新“可抓取码放工件列表”变量中抓取和码放信息属性。遍历“工件抓取码放数据列表”变量，执行以下逻辑：
            for (int i = 0; i < parts.size(); i++) {
                JSONObject part = parts.getJSONObject(i);
                //(1)获取当前“可抓取码放工件信息”。从“可抓取码放工件列表”中获取索引为当前工件抓取码放数据列表的index值的数据。
                int index = part.getInteger("index");
                MultiGrabPart multiGrabPart = multiGrabParts.get(index);
                //(2)将当前工件抓取码放数据的所有属性值赋值给“可抓取码放工件信息”的对应属性。
                //    private Double grabXSteel; //基于钢板左上角的抓取点位置x坐标
                //    private Double grabYSteel; //基于钢板左上角的抓取点位置y坐标
                //    private Double grabRotationAngle; //抓取工件端拾器旋转角度
                //    private String cylinderHexValues; //抓取当前工件的吸柱通电情况HEX格式表示值
                //    private Double putX; //端拾器基于工件左上角的放置点坐标X
                //    private Double putY; //端拾器基于工件左上角的放置点坐标Y
                //    private Double placeSuckerAngle; //端拾器放置工件端拾器旋转角度
                //    private Double suckerPutLeft; //工件放置时基于工件左上角的端拾器左侧x坐标
                //    private Double suckerPutRight; //工件放置时基于工件左上角的端拾器右侧x坐标
                //    private Double suckerPutTop; //工件放置时基于工件左上角的端拾器上方y坐标
                //    private Double suckerPutBottom; //工件放置时基于工件左上角的端拾器下方y坐标
                multiGrabPart.setGrabXSteel(part.getDouble("grabXSteel"));
                multiGrabPart.setGrabYSteel(part.getDouble("grabYSteel"));
                multiGrabPart.setGrabRotationAngle(part.getDouble("grabRotationAngle"));
                multiGrabPart.setCylinderHexValues(part.getString("cylinderHexValues"));
                multiGrabPart.setPutX(part.getDouble("putX"));
                multiGrabPart.setPutY(part.getDouble("putY"));
                multiGrabPart.setPlaceSuckerAngle(part.getDouble("placeSuckerAngle"));
                multiGrabPart.setSuckerPutLeft(part.getDouble("suckerPutLeft"));
                multiGrabPart.setSuckerPutRight(part.getDouble("suckerPutRight"));
                multiGrabPart.setSuckerPutTop(part.getDouble("suckerPutTop"));
                multiGrabPart.setSuckerPutBottom(part.getDouble("suckerPutBottom"));
                //(3)设置“可抓取码放工件信息”的“分拣顺序号”为当前循环索引+1。注意分拣顺序号从1开始。
                multiGrabPart.setSortOrderNum(i + 1);
                //(4)设置“可抓取码放工件信息”的“基于托盘左上角工件放置点X坐标”为“工件左上角X坐标”+“端拾器基于工件左上角的放置点坐标X”，“基于托盘左上角工件放置点Y坐标”为“工件左上角Y坐标”+“端拾器基于工件左上角的放置点坐标Y”。
                multiGrabPart.setPalletPutX(multiGrabPart.getLeftTopX() + multiGrabPart.getPutX());
                multiGrabPart.setPalletPutY(multiGrabPart.getLeftTopY() + multiGrabPart.getPutY());
            }

           //（七）将“可抓取码放工件列表”保存到Redis中，并更新托盘预分配工件实时表信息、托盘基础信息、托盘预码放工件信息、托盘已码放工件信息。
           //定义变量“工件顺序号列表”
           List<Integer> indexListForLog = new ArrayList<>();
           //定义变量“工件型号列表”
           List<String> partModelListForLog = new ArrayList<>();
           //定义变量“端拾器区域编号列表”
           List<Integer> suckerAreaNoListForLog = new ArrayList<>();
           //2.遍历“可抓取码放工件列表”，执行以下逻辑：
           Set<String> savePalletInfoId = new HashSet<>();
           for (MultiGrabPart multiGrabPart : multiGrabParts) {
               //①　如果“分拣顺序号”小于0，跳过当前可抓取码放工件。
               if (multiGrabPart.getSortOrderNum() < 0) continue;

               //向“工件顺序号列表”、“工件型号列表”、“端拾器区域编号列表”中添加数据
               indexListForLog.add(multiGrabPart.getSortNumber());
               partModelListForLog.add(multiGrabPart.getPartModel());
               suckerAreaNoListForLog.add(multiGrabPart.getSuckerAreaNo());
               //②　将当前可抓取码放工件保存到redis中，key为“iicpWeb:{二级工位编号}:jointGrab:{入参“三级工位实体”的“工位编号”}:
               // {入参生产任务编号}:{当前可抓取码放工件的工件序号}”。
//               String redisKey = "iicpWeb:" + station3.getParentId() + ":jointGrab:" + station3.getStationNo() + ":" + taskNo + ":" + multiGrabPart.getSortNumber();
               String grabPutTypes = station3.getGrabPutTypes();
               if(grabPutTypes.contains(","))grabPutTypes=grabPutTypes.substring(1,grabPutTypes.length()-1);
               String redisKey = "iicpWeb:" + station3.getParentId() + ":jointGrab:" +grabPutTypes+":"+ station3.getStationNo() + ":" + taskNo + ":" + multiGrabPart.getSortNumber();
               redisService.set(redisKey, JSON.toJSONString(multiGrabPart, SerializerFeature.WriteMapNullValue));
               logFieldMap.put("redisKey",redisKey);
               log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】已在缓存中增加工件信息",logStationNo,logFieldMap));
               //④　更新“托盘预分配工件实时表”。更新“托盘预分配工件实时表”的“分配状态”为“1已分配”、“联抓编号”为“联抓编号”变量、“分拣顺序号”为当前可抓取码放工件的“分拣顺序号”，更新条件：“任务编号”为入参“生产任务编号”，“工件序号”为当前可抓取码放工件的“工件序号”。
               palletPreAllocatePartRealtimesService.updateJointGrabNo(grabNo,multiGrabPart.getSortOrderNum(),taskNo,multiGrabPart);

               //预规划到托盘中的日志----start
               PalletBasic palletBasic = (PalletBasic)palletInfoMap.get(multiGrabPart.getPalletNo());
               PalletPosition palletPosition = (PalletPosition)palletInfoMap.get(multiGrabPart.getPalletPositionNo());
               PalletPostStackPart palletPostStackPart = (PalletPostStackPart)palletInfoMap.get(multiGrabPart.getPalletPostStackPartId());
               Map<String, Object> keyFieldMap = new LinkedHashMap<String, Object>();
               String detail = palletPositionService.getPalletDetailPreForMultiGrabPart(palletPosition,palletBasic);
               String palletDetailStr = palletPositionService.getPalletDetailForMultiGrabPart(palletPosition,palletBasic,keyFieldMap,detail);
               String palletPartStr = palletPositionService.getPalletPartForMultiGrabPart(palletPosition, palletPostStackPart,
                       multiGrabPart,grabNo + "_" + multiGrabPart.getSortOrderNum(), 0);
               keyFieldMap.put("MODULE", "托盘记录");//托盘记录（仅“信息”级别显示模块，有托盘信息时才需要记录）
               keyFieldMap.put("PART_MODEL", palletPostStackPart.getPart_model());
               keyFieldMap.put("PALLET_NO", palletBasic.getPallet_no());
               keyFieldMap.put("STATION_NO3", station3.getStationNo()+","+station3.getStationShortName());
               keyFieldMap.put("PALLET_DETAIL", palletDetailStr);
               keyFieldMap.put("PALLET_PART", palletPartStr);
//               keyFieldMap.put("ACTION_VIEW_PALLET_PART", 1);
               log.debug(logService.formatMap("【预分配多工件多次抓取多次码放联抓信息】预规划工件到托盘中", station3.getStationNoL1(), null, keyFieldMap));
               //预规划到托盘中的日志----end

               //⑤　更新“托盘基础信息表”。
               //1)获取“托盘基础信息实体”。通过“托盘信息Map”获取，key为当前可抓取码放工件的“托盘编号”。
//               PalletBasic palletBasic = (PalletBasic) palletInfoMap.get(multiGrabPart.getPalletNo());
               //2)如果“托盘基础信息实体”不为空，
               // 更新“托盘基础信息表”的“预码放重量”为“托盘基础信息实体”的“预码放重量”、
               // “预码放数量”为“托盘基础信息实体”的“预码放数量”，
               // 更新条件：id为“托盘基础信息实体”的ID。更新完成后，在“托盘信息Map”中删除当前数据，保证每个托盘只更新一次。
               if (!savePalletInfoId.contains(palletBasic.getId())) {
                   palletBasicService.save(palletBasic);
                   savePalletInfoId.add(palletBasic.getId());
                   logFieldMap.put("palletBasicId",palletBasic.getId());
                   logFieldMap.put("palletPositionNo",palletBasic.getPallet_position_id());
                   log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】保存托盘基础信息",logStationNo,logFieldMap));
               }
               //⑥　更新“托盘预码放工件信息表”、“托盘已码放工件信息表”。
               //1)获取“托盘已码放工件信息实体”。通过“托盘信息Map”获取，key为当前可抓取码放工件的“托盘已码放工件信息ID”。
//               PalletPostStackPart palletPostStackPart = (PalletPostStackPart) palletInfoMap.get(multiGrabPart.getPalletPostStackPartId());
               //2)如果“托盘已码放工件信息实体”不为空，执行以下逻辑：
               if (!savePalletInfoId.contains(palletPostStackPart.getId())) {
                   //A.更新“托盘已码放工件信息表”的“预码放工件数量”为“托盘已码放工件信息实体”的“预码放数量”、
                   // “预码放工件高度”为“托盘已码放工件信息实体”的“预码放高度”、
                   // “是否预码满”为“托盘已码放工件信息实体”的“是否预码满”，
                   // 更新条件：id为“托盘已码放工件信息实体”的ID。
                   palletPostStackPartService.save(palletPostStackPart);
                   //B.更新“托盘预码放工件信息表”的“工件放置点X坐标”为当前可抓取码放工件的“基于托盘左上角工件放置点X坐标”、
                   // “工件放置点Y坐标”为当前可抓取码放工件的“基于托盘左上角工件放置点Y坐标”、
                   // “工件放置高度”为“托盘已码放工件信息实体”的“预码放高度”、
                   // “放置工件端拾器旋转角度”为当前可抓取码放工件的“放置工件端拾器旋转角度”，
                   // 更新条件：id为“托盘已码放工件信息实体”的ID。
                   palletPreStackPartService.updatePutXYByid( multiGrabPart.getPalletPutX(), multiGrabPart.getPalletPutY(),
                           multiGrabPart.getPrePalletizedHeight(),multiGrabPart.getPlaceSuckerAngle(), palletPostStackPart.getId());
                   //在“托盘信息Map”中删除当前数据，保证每个托盘只更新一次。
                   savePalletInfoId.add(palletPostStackPart.getId());

                   logFieldMap.put("stackPartId",palletPostStackPart.getId());
                   logFieldMap.put("partModel",palletPostStackPart.getPart_model());
                   log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】保存托盘预码放和已码放数据",logStationNo,logFieldMap));
               }
           }
           //将“工件顺序号列表”、“工件型号列表”、“端拾器区域编号列表”组装成“工件顺序号1,工件顺序号2,...;工件型号1,工件型号2,...;端拾器区域编号1,端拾器区域编号2,...”
            String indexListStr = String.join(",", indexListForLog.stream().map(String::valueOf).toArray(String[]::new));
            String partModelListStr = String.join(",", partModelListForLog);
            String suckerAreaNoListStr = String.join(",", suckerAreaNoListForLog.stream().map(String::valueOf).toArray(String[]::new));
            String assembledResult = indexListStr + ";" + partModelListStr + ";" + suckerAreaNoListStr;
            //③　向redis中保存记录联抓日志的信息，key为“iicpWeb:{二级工位编号}:jointGrab:{入参“三级工位实体”的“工位编号”}:{联抓编号}”，值为“工件顺序号1,工件顺序号2,...;工件型号1,工件型号2,...;端拾器区域编号1,端拾器区域编号2,...”。
            // Save the joint grab log information into Redis
//            String redisKeyForLog = "iicpWeb:" + station3.getParentId() + ":jointGrab:" + station3.getStationNo() + ":" + grabNo;
            String grabPutTypes = station3.getGrabPutTypes();
            if(grabPutTypes.contains(","))grabPutTypes=grabPutTypes.substring(1,grabPutTypes.length()-1);
            String redisKeyForLog = "iicpWeb:" + station3.getParentId() + ":jointGrab:" +grabPutTypes+":"+ station3.getStationNo() + ":" + grabNo;
            redisService.set(redisKeyForLog, assembledResult);
            logFieldMap.put("redisKey",redisKeyForLog);
            log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】已在缓存中增加联抓工件日志需要的信息",logStationNo,logFieldMap));
            log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】完成预分配",logStationNo,logFieldMap));

            LinkedHashMap<String, Object> map = new LinkedHashMap<>();
            String stationNo3ForKeyMap = station3.getStationNo() + ", " + station3.getStationShortName();
            String stationNo2ForKeyMap = station2.getStationNo() + ", " + station2.getStationShortName();
            //请求报文ID、模块、二级工位、三级工位、任务编号、套料图型号、“多工件抓取日志信息”的“工件型号”、“多工件抓取日志信息”的“工件序号”、详情信息为“端拾器区域编号[{多工件抓取日志信息中的区域编号}]”、ACTION_VIEW_IMAGE为“{监控中心网址前缀}/iicp/cloud/image/53/{一级工位编号}/{多工件抓取日志信息中的工件型号}/{多工件抓取日志信息中的端拾器区域编号}”、ACTION_VIEW_NAME为“查看端拾器”
            map.put("DETAIL","端拾器区域编号["+suckerAreaNoListStr+"]");
            map.put("SORT_NUMBER",indexListStr);
            map.put("PART_MODEL",partModelListStr);
            map.put("ACTION_VIEW_IMAGE",palletPreStackPartService.getParam("monitor_center_url")+"/iicp/cloud/image/53/"+station3.getStationNoL1()+"/"+partModelListStr+"/"+suckerAreaNoListStr);
            map.put("ACTION_VIEW_NAME","查看端拾器");
            map.put("STATION_NO3",stationNo3ForKeyMap);
            map.put("TASK_NO",taskNo);
            map.put("STATION_NO2",stationNo2ForKeyMap);
            map.put("CASING_MODEL", casingModel);
            log.info(logService.formatMap("多个工件多次抓取配置端拾器结果", logStationNo, "", map));

        } catch (Exception e) {
            logFieldMap.put("ERROR",e.getStackTrace());
            log.error(logService.formatMap("调用【预分配多工件多次抓取多次码放联抓信息】异常",logStationNo,logFieldMap));
        } finally {
            iicpLock.unStationLock(station3.getId());
        }
    }

    /**
     * 3.2.1.1.获取三级工位待抓取的工件列表
     * 方法名称：getWaitToSortParts
     * 输入参数：
     * 生产任务编号 String taskNo
     * 三级工位实体 Station station3
     * 返回值：
     * 三级工位待抓取的工件列表 List<托盘预分配工件实体>
     */
    public List<PalletPreAllocatePartRealtimes> getWaitToSortParts(String taskNo, Station station3) {
        //通过“托盘预分配工件实时表”、“套料图工件表”、“标准工件表”内连接查询。
        //联表条件：“托盘预分配工件实时表”的“套料图工件ID”为“套料图工件表”的ID，“托盘预分配工件实时表”的“工件型号”为“标准工件表”的“工件型号”。
        //查询条件：“托盘预分配工件实时表”的“机器人/桁架分拣工位编号”为入参“三级工位实体”的“工位编号”、“任务编号”为入参“生产任务编号”、“联抓编号”为空字符串。
        //排序条件：按照“标准工件表”的“工件长度”倒序、“工件宽度”倒序，“套料图工件表”的“工件重心X坐标”正序、“工件重心Y坐标”正序。
        String sql = "SELECT" +
                " ppapr.* " +
                "FROM" +
                " pallet_pre_allocate_part_realtimes ppapr" +
                " INNER JOIN casing_parts cp ON ppapr.casing_part_id = cp.id" +
                " INNER JOIN standard_parts sp ON ppapr.part_model = sp.part_model " +
                "WHERE" +
                " ppapr.sort_station = '" + station3.getStationNo() + "' " +
                " AND ppapr.task_no = '" + taskNo + "' " +
                " AND ppapr.joint_grab_no = '' " +
                "ORDER BY" +
                " sp.part_length DESC," +
                " sp.part_width DESC," +
                " cp.core_x ASC," +
                " cp.core_y ASC";
        List<PalletPreAllocatePartRealtimes> resultList = palletPreAllocatePartRealtimesService.findBeanListBySql(PalletPreAllocatePartRealtimes.class,sql);
        return resultList;
    }
    /**
     * 3.2.1.2.尝试往托盘已有工件摞码放工件
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12.java
     * 方法名称：tryToPutPartOnPile
     * 输入参数：
     *    三级工位实体 Station station3
     *    托盘已码放工件实体 PalletPostStackPart stackedPart
     *    三级工位待抓取的工件列表 List<PalletPreAllocatePartRealtimes> waitToSortParts
     *    可抓取码放工件列表 List<MultiGrabPart> multiGrabParts
     *    型号未满摞或无托盘位置的工件型号流向集合 Set<String> modelNotFullStackSet
     *    托盘信息Map Map<String, Object> palletInfoMap
     *    端拾器区域掩码 int endSuckerAreaMask
     * 返回值：
     *    端拾器区域掩码 int returnSuckerAreaMask
     */
    private int tryToPutPartOnPile(Station station3,PalletPostStackPart stackedPart, List<PalletPreAllocatePartRealtimes> waitToSortParts,
                                   List<MultiGrabPart> multiGrabParts,Set<String> modelNotFullStackSet,
                                   Map<String, Object> palletInfoMap,int endSuckerAreaMask) {
        //（一）定义返回值变量“新端拾器区域掩码”，设置为入参“端拾器区域掩码”。
        int returnSuckerAreaMask = endSuckerAreaMask;
        //（二）获取托盘数据。
        //1.获取“托盘基础信息实体”。
        //(1)通过入参“托盘信息”获取，key为“托盘已码放工件实体”的“托盘基础信息表ID”。
        PalletBasic palletBasic = (PalletBasic) palletInfoMap.get(stackedPart.getPallet_basic_id());
        //2.获取“托盘类型实体”。
        //(1)通过入参“托盘信息”获取，key为“托盘基础信息实体”的“托盘类型ID”。
        PalletType palletType = (PalletType) palletInfoMap.get(palletBasic.getPallet_type_id());
        //(2)如果“托盘类型实体”为空，执行以下逻辑：
        //	通过托盘类型Service的findById方法获取，入参为“托盘基础信息实体”的“托盘类型ID”。
        //	将“托盘类型实体”添加到入参“托盘信息”中，key为“托盘类型实体”的ID。
        if (palletType == null) {
            palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
            palletInfoMap.put(palletType.getId(), palletType);
        }
        //3.将入参“托盘已码放工件实体”添加到入参“托盘信息”中，key为“托盘已码放工件实体”的ID。
        palletInfoMap.put(stackedPart.getId(), stackedPart);
        //（三）遍历“三级工位待抓取的工件列表”，对于每条待抓取工件执行以下逻辑：
        for (PalletPreAllocatePartRealtimes waitToSortPart : waitToSortParts) {
            if(waitToSortPart.getAllocated() == 1){
                continue;
            }
          //1.如果入参“托盘已码放工件实体”的“预码放高度”+入参“托盘已码放工件实体”的“单个工件厚度”大于“托盘类型实体”的“最大码放高度”，或者入参“托盘已码放工件实体”的“预码放数量”+1大于“托盘类型实体”的“最大码放数量”：
            //设置入参“托盘已码放工件实体”的“是否预码满”为“1是”。
            //在入参“型号未满摞或无托盘位置的工件型号流向集合”删除“托盘已码放工件实体”的“工件型号”+“$$”+“托盘基础信息实体”的“工件流向”。
            //返回“新端拾器区域掩码”，结束处理。
            if (stackedPart.getPre_palletized_height() + stackedPart.getThickness() > palletType.getMax_height() ||
                    stackedPart.getPre_palletized_qty() + 1 > palletType.getMax_qty()) {
                stackedPart.setIs_pre_full(1);
                modelNotFullStackSet.remove(stackedPart.getPart_model() + "$$" + palletBasic.getPart_flow());
                return returnSuckerAreaMask;
            }
            //2.如果“托盘基础信息实体”的“预码放重量”+入参“托盘已码放工件实体”的“单个工件重量”大于“托盘类型实体”的“最大码放重量”，返回“新端拾器区域掩码”，结束处理。
            if (palletBasic.getPre_weight() + stackedPart.getWeight() > palletType.getMax_weight()) {
                return returnSuckerAreaMask;
            }
            //3.获取“托盘工件流向”变量，初始值为null。
            // 如果“托盘基础信息实体”的“码盘策略”为“4按工件流向码盘”、“11按工件流向混码可超出单区域”、“12按工件流向混码不可超出单区域”或者“14按工件流向平铺混码”，设置“托盘工件流向”变量为“托盘基础信息实体”的“工件流向”。
            String palletPartFlow = null;
            if (palletBasic.getPallet_strategy() == 4 || palletBasic.getPallet_strategy() == 11 ||
                    palletBasic.getPallet_strategy() == 12 || palletBasic.getPallet_strategy() == 14) {
                palletPartFlow = palletBasic.getPart_flow();
            }
            //4.获取“工件摞工件型号”，通过入参“托盘已码放工件实体”获取“放置工件型号”。
            String stackedPartModel = stackedPart.getPart_model();
            //5.获取“待抓取工件型号”，“待抓取工件流向”，通过当前三级工位待抓取的工件获取。
            String waitToSortPartModel = waitToSortPart.getPart_model();
            String waitToSortPartFlow = waitToSortPart.getPart_flow();
            //6.如果“工件摞工件型号”不为“待抓取工件型号”，跳过当前待抓取工件。
            if (!stackedPartModel.equals(waitToSortPartModel)) continue;
            //7.如果“托盘工件流向”变量不为空，并且“托盘工件流向”不为“待抓取工件流向”，跳过当前待抓取工件。
            if (StringUtils.isNotEmpty(palletPartFlow) && !palletPartFlow.equals(waitToSortPartFlow)) continue;
            //8.获取“标准工件配置端拾器列表”，通过“标准工件配置端拾器表”查询，查询条件：“工位编号”为入参“三级工位实体”的“一级工位编号”，“标准工件ID”为“待抓取工件型号”。
            List<StandardPartSucker> standardPartSuckerList = standardPartSuckerService.getByPartIdAndStationNo(waitToSortPart.getPart_model(),station3.getStationNoL1());
            //9.定义变量“使用端拾器区域编号”，设置为-1。
            int suckerAreaNo = -1;
            //10.遍历“标准工件配置端拾器列表”，对于每条端拾器信息执行以下逻辑
            for (StandardPartSucker standardPartSucker : standardPartSuckerList) {
                //(1)获取当前端拾器的“区域编号掩码值”。使用当前端拾器信息的“子端拾器序号”从“端拾器区域编号与掩码对照表”采用查表法获取。
                int suckerAreaMask = getMaskBySuckerAreaNo(standardPartSucker.getSub_sucker_sort_number());
                //(2)如果“区域编号掩码值”与“新端拾器区域掩码”进行“逻辑与运算”后不为0，表示占用位置冲突，则跳过当前端拾器信息，继续遍历下一条端拾器信息。
                if ((returnSuckerAreaMask & suckerAreaMask) != 0) continue;
                //(3)设置“使用端拾器区域编号”为当前端拾器信息的“子端拾器序号”。
                suckerAreaNo = standardPartSucker.getSub_sucker_sort_number();
                //(4)设置“新端拾器区域掩码”为“区域编号掩码值”与“新端拾器区域掩码”进行“逻辑或运算”的结果。
                returnSuckerAreaMask |= suckerAreaMask;
                //(5)跳出“标准工件配置端拾器列表”循环。
                break;
            }
            //11.如果“使用端拾器区域编号”为-1，表示该工件型号无法抓取，返回“新端拾器区域掩码”，结束处理。
            if (suckerAreaNo == -1) return returnSuckerAreaMask;

            //12.更新当前待抓取工件的“分配状态”为“1已分配”。
            waitToSortPart.setAllocated(1);
            //13.更新托盘相关信息。
            //托盘基础信息实体：“预码放重量”增加“托盘已码放工件信息实体”的“单个工件重量”，“预码放数量”增加1。
            palletBasic.setPre_weight(palletBasic.getPre_weight() + stackedPart.getWeight());
            palletBasic.setPre_qty(palletBasic.getPre_qty()+1);
            palletBasic.setIs_pre_palletized(1);
            if(palletBasic.getPre_qty() == 1){
                palletBasic.setPart_flow(waitToSortPartFlow);
            }
            //托盘已码放工件信息实体：“工件摞预码放高度”增加“单个工件厚度”，“工件摞预码放数量”增加1。
            stackedPart.setPre_palletized_height(stackedPart.getPre_palletized_height() + stackedPart.getThickness());
            stackedPart.setPre_palletized_qty(stackedPart.getPre_palletized_qty() + 1);
            //码放完当前工件后，看看能否再码放工件，如果不能码放（超高了）设置为已经预码满了
            if (stackedPart.getPre_palletized_height() + stackedPart.getThickness() > palletType.getMax_height()) {
                stackedPart.setIs_pre_full(1);
                modelNotFullStackSet.remove(stackedPart.getPart_model() + "$$" + palletBasic.getPart_flow());
            }

            //14.按照多次抓取工件信息Bean组织数据，并添加到入参“可抓取码放工件列表”。
            //注意：
            //①　“多次抓取工件信息Bean”中index属性值为入参“可抓取码放工件列表”添加当前数据前的列表长度。
            //②　目前不需要为“与IICP交互响应字段”赋值。

            PalletPreStackPart palletPreStackPart = (PalletPreStackPart) palletInfoMap.get("pre"+stackedPart.getId());
            if (palletPreStackPart == null) {
                palletPreStackPart = palletPreStackPartService.findByID(stackedPart.getId());
                palletInfoMap.put("pre"+stackedPart.getId(), palletPreStackPart);
            }

            PalletPosition palletPosition = (PalletPosition) palletInfoMap.get(palletBasic.getPallet_position_id());
            if (palletPosition == null) {
                palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
                palletInfoMap.put(palletPosition.getId(), palletPosition);
            }

            MultiGrabPart multiGrabPart = new MultiGrabPart();
            //    ////与IICP交互请求“可码放工件列表”需要字段
            //    private Integer index; //该工件在调用程序中的索引
            //    private int sortOrderNum = -1; //分拣顺序号（默认为-1）
            //    private String partModel; //工件型号
            //    private Integer sortNumber; //工件序号
            //    private Integer suckerAreaNo; //端拾器区域编号
            //    private Double placeAngle; //工件顺时针放置角度
            multiGrabPart.setIndex(multiGrabParts.size());
            multiGrabPart.setPartModel(waitToSortPart.getPart_model());
            multiGrabPart.setSortNumber(waitToSortPart.getSort_number());
            multiGrabPart.setSuckerAreaNo(suckerAreaNo);
            multiGrabPart.setPlaceAngle(stackedPart.getPlace_angle());
            //   //托盘工件摞相关字段
            //    private Double weight; //单个工件重量
            //    private Double thickness; //单个工件厚度
            //    private String palletPostStackPartId;  //托盘已码放工件记录ID
            //    private Double leftTopX; //工件左上角X坐标
            //    private Double leftTopY; //工件左上角Y坐标
            //    private Double palletPutX;  //基于托盘左上角工件放置点X坐标(等待返回值后再填充)
            //    private Double palletPutY; //基于托盘左上角工件放置点Y坐标(等待返回值后再填充)
            //    private Integer prePalletizedQty;  //工件摞预码放数量
            //    private Double prePalletizedHeight;  //工件摞预码放高度
            multiGrabPart.setWeight(stackedPart.getWeight());
            multiGrabPart.setThickness(stackedPart.getThickness());
            multiGrabPart.setPalletPostStackPartId(stackedPart.getId());
            multiGrabPart.setLeftTopX(palletPreStackPart.getLeft_top_x());
            multiGrabPart.setLeftTopY(palletPreStackPart.getLeft_top_y());
            multiGrabPart.setPrePalletizedQty(stackedPart.getPre_palletized_qty());
            multiGrabPart.setPrePalletizedHeight(stackedPart.getPre_palletized_height());
            //    //托盘相关字段
            //    private String palletNo;  //托盘编号
            //    private String palletPositionNo;  //托盘位置编号
            //    private String palletSn;  //托盘顺序号
            //    private Double preWeight;  //预码放重量
            //    private Integer preQty;  //预码放数量
            //    private Double maxWeight;  //最大码放重量
            //    private Double maxQty;  //最大码放数量
            //    private Double maxHeight;  //最大码放高度
            multiGrabPart.setPalletNo(palletBasic.getPallet_no());
            multiGrabPart.setPalletPositionNo(palletBasic.getPallet_position_id());
            multiGrabPart.setPalletSn(palletPosition.getPallet_short_name());
            multiGrabPart.setPreWeight(palletBasic.getPre_weight());
            multiGrabPart.setPreQty(palletBasic.getPre_qty());
            multiGrabPart.setMaxWeight(palletType.getMax_weight());
            multiGrabPart.setMaxQty(palletType.getMax_qty());
            multiGrabPart.setMaxHeight(palletType.getMax_height());

            multiGrabParts.add(multiGrabPart);

            //15.如果“新端拾器区域掩码”为15，返回“新端拾器区域掩码”，结束处理。
            if (returnSuckerAreaMask == 15) return returnSuckerAreaMask;
        }
        //（四）返回“新端拾器区域掩码”。
        return returnSuckerAreaMask;
    }

    /**
     *3.2.2.规划多工件多次抓取多次码放新托盘工件型号位置
     * 方法名称：planNewPartIntoPallet
     * 输入参数：
     * 三级工位待抓取的工件列表 List<PalletPreAllocatePartRealtimes> waitToSortParts
     * 三级工位下的托盘基础信息实体列表 List<PalletBasic> palletBasics
     * 托盘工件摞列表 List<PalletPostStackPart> stackedParts
     * 型号未满摞或无托盘位置的工件型号流向集合  Set<String> modelNotFullStackSet
     * 拉走托盘策略的工件列表 List<Part> pullAwayParts
     * 托盘信息Map  Map<String, Object> palletInfoMap
     * 三级工位实体 Station station3
     * 打印日志关键字Map logFieldMap
     * 请求Bean requestBean
     * 响应Bean responseBean
     * 返回值：
     * 托盘已码放工件实体 PalletPostStackPart palletPostStackPart
     * */
    public PalletPostStackPart planNewPartIntoPallet(List<PalletPreAllocatePartRealtimes> waitToSortParts,List<PalletBasic> palletBasics,
                                                     List<PalletPostStackPart> stackedParts,Set<String> modelNotFullStackSet,
                                                     List<Part> pullAwayParts, Map<String, Object> palletInfoMap,Station station3,
                                                     Map<String, Object> logFieldMap, IicpRequestBody requestBean, IicpResponseBody responseBean){
        //1.如果入参“三级工位待抓取的工件列表”为空，返回null。
        if (waitToSortParts == null || waitToSortParts.size() == 0) return null;
        String logStationNo = station3.getStationNoL1();
        //（一）查找托盘新位置。遍历“三级工位待抓取的工件列表”，对于每个待抓取工件执行以下逻辑：
        waitToSortPartLoop:
        for (PalletPreAllocatePartRealtimes waitToSortPart : waitToSortParts) {
            //1.如果当前待抓取工件的“分配状态”为“1已分配”，跳过当前待抓取工件。
            if (waitToSortPart.getAllocated() == 1) continue;
            //2.获取“待抓取工件型号”，“待抓取工件流向”，通过当前三级工位待抓取的工件获取。
            //3.如果入参“型号未满摞或无托盘位置的工件型号流向集合”包含“待抓取工件型号”+“$$”+“待抓取工件流向”，跳过当前待抓取工件。
            String waitToSortPartModel = waitToSortPart.getPart_model();
            String waitToSortPartFlow = waitToSortPart.getPart_flow();
            if (modelNotFullStackSet.contains(waitToSortPartModel + "$$" + waitToSortPartFlow)) continue;
            //4.更新“型号未满摞或无托盘位置的工件型号流向集合”中的工件型号是否未满摞信息。遍历“托盘工件摞列表”，对于每条托盘工件摞执行以下逻辑：
            stackedPartLoop:
            for (PalletPostStackPart stackedPart : stackedParts) {
                //(1)如果当前托盘工件摞的“是否预码满”为“1是”，跳过当前托盘工件摞。
                if (stackedPart.getIs_pre_full() == 1) continue;
                //(2)获取“托盘基础信息实体”。通过入参“托盘信息Map”获取，key为当前托盘工件摞的“托盘基础信息表ID”。
                PalletBasic palletBasic = (PalletBasic) palletInfoMap.get(stackedPart.getPallet_basic_id());
                if(palletBasic == null){
                    palletBasic = palletBasicService.findByID(stackedPart.getPallet_basic_id());
                    palletInfoMap.put(palletBasic.getId(), palletBasic);
                }
                //(4)获取“托盘工件流向”变量，初始值为null。如果“托盘基础信息实体”的“码盘策略”为“4按工件流向码盘”、“11按工件流向混码可超出单区域”、“12按工件流向混码不可超出单区域”或者“14按工件流向平铺混码”，设置“托盘工件流向”变量为“托盘基础信息实体”的“工件流向”。
                String palletPartFlow = null;
                if (palletBasic.getPallet_strategy() == 4 || palletBasic.getPallet_strategy() == 11 ||
                        palletBasic.getPallet_strategy() == 12 || palletBasic.getPallet_strategy() == 14) {
                    palletPartFlow = palletBasic.getPart_flow();
                }
                //(5)获取“工件摞工件型号”，设置为当前托盘工件摞的“放置工件型号”。
                String stackedPartModel = stackedPart.getPart_model();
                //(6)如果“工件摞工件型号”为“待抓取工件型号”，并且（“托盘工件流向”为空或者“托盘工件流向”为“待抓取工件流向”），将“待抓取工件型号”+“$$”+“待抓取工件流向”添加到“型号未满摞或无托盘位置的工件型号流向集合”中，跳过当前待抓取工件。
                if (stackedPartModel.equals(waitToSortPartModel) && (palletPartFlow == null || palletPartFlow.equals(waitToSortPartFlow))) {
                    modelNotFullStackSet.add(waitToSortPartModel + "$$" + waitToSortPartFlow);
                    continue waitToSortPartLoop;
                }
            }
            //5.遍历“三级工位下的托盘基础信息实体列表”，对于每个托盘基础信息实体执行以下逻辑：
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            StandardParts standardPart = standardPartsService.findByID(waitToSortPart.getPart_model());
            CasingPart casingPart = casingPartService.findByID(waitToSortPart.getCasing_part_id());
            //(1)获取“查找托盘无法码放结果”。从Redis中获取，
            // key为“iicpWeb:jointGrab:partNotPutPallets:托盘编号:工件型号:工件流向”。如果“查找托盘无法码放结果”不为空，将当前托盘基础信息实体中的“托盘位置编号”为key、“查找托盘无法码放结果”为value添加到返回值“托盘已码放工件信息实体”的“查找托盘位置结果集合”中。跳过当前托盘数据，继续遍历下一托盘。
            palletBasicLoop:
            for (PalletBasic palletBasic : palletBasics) {
                String palletNo = palletBasic.getPallet_no();
                String palletPositionNo = palletBasic.getPallet_position_id();
                String palletPartModel = waitToSortPart.getPart_model();
                String palletPartFlow = waitToSortPart.getPart_flow();
                String key = "iicpWeb:jointGrab:partNotPutPallets:" + palletNo + ":" + palletPartModel + ":" + palletPartFlow;
                String value = (String) redisService.get(key);
                if (value != null) {
                    findResultMap.put(palletPositionNo, FindPalletPositionResultEnum.valueOf(value));
                    continue;
                }
                // (2)分配托盘新位置，获取“托盘中工件位置Bean”。根据托盘的码盘策略调用对应的分配托盘新位置方法获取。
                PartInPallet partInPallet = new PartInPallet();

                if(palletBasic.getPallet_strategy() == 1){
                    partInPallet = planNewPosition1(station3,standardPart,casingPart,waitToSortPart,palletBasic,palletInfoMap,logFieldMap,requestBean,responseBean);
                } else if (palletBasic.getPallet_strategy() == 4){
                    partInPallet = planNewPosition4(station3,standardPart,casingPart,waitToSortPart,palletBasic,palletInfoMap,logFieldMap,requestBean,responseBean);
                }else{
                    partInPallet.setFindResult(FindPalletPositionResultEnum.NO_AVAILABLE_POSITION);
                }
                //将当前托盘基础信息实体中的“托盘位置编号”为key、“托盘中工件位置Bean”的“查找托盘位置结果”为value添加到返回值“托盘已码放工件信息实体”的“查找托盘位置结果集合”中。
                findResultMap.put(palletPositionNo, partInPallet.getFindResult());
                //如果“托盘中工件位置Bean”的“查找托盘位置结果”不为“找到可用位置”，向redis中存储“查找托盘无法码放结果”，key为“iicpWeb:jointGrab:partNotPutPallets:托盘编号:工件型号:工件流向”，value为“托盘中工件位置Bean”的“查找托盘位置结果”。
                if (partInPallet.getFindResult() != FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION) {
                    redisService.set(key, partInPallet.getFindResult().name());
                }else{
                    //(3)如果“托盘中工件位置Bean”的“查找托盘位置结果”为“找到可用位置”，执行以下逻辑：
                    PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
                    Object[] returnPalletNewPosition = new Object[6];
                    returnPalletNewPosition[0] = partInPallet.getFirstGridRow();
                    returnPalletNewPosition[1] = partInPallet.getFirstGridColumn();
                    returnPalletNewPosition[2] = partInPallet.getSuckerPutHeight();
                    returnPalletNewPosition[3] = partInPallet.getAreaRows();
                    returnPalletNewPosition[4] = partInPallet.getAreaCols();
                    returnPalletNewPosition[5] = 0;
                    List<Object> objects = new ArrayList<>(Arrays.asList(returnPalletNewPosition));
                    List<Object> coordDataList = new ArrayList<>();
                    PalletType palletType = (PalletType) palletInfoMap.get(palletBasic.getPallet_type_id());
                    if (palletType == null) {
                        palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
                        palletInfoMap.put(palletType.getId(), palletType);
                    }
                    PalletPosition palletPosition = (PalletPosition) palletInfoMap.get(palletBasic.getPallet_position_id());
                    if (palletPosition == null) {
                        palletPosition = palletPositionService.findByID(palletBasic.getPallet_position_id());
                        palletInfoMap.put(palletPosition.getId(), palletPosition);
                    }
                    palletizerStrategy4.prepareParamsForUpdatePreStackInfos(objects, coordDataList, partInPallet.getPartGridDataJson(), palletBasic, station3, palletType,
                            palletPosition, partInPallet.getOffsetX(), partInPallet.getOffsetY(), station3.getStationNoL1());
                    Object[] data = objects.toArray();
                    Object[] coordData = coordDataList.toArray();
                    int part_position_no = 0;
                    palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart, palletBasic, station3.getStationNo(),
                            casingPart, waitToSortPart.getId(), data, coordData, part_position_no, null, null, null,null);

                    //①　获取“托盘已码放工件实体”，调用“添加托盘预码放信息”方法获取。
                    //②　返回“托盘已码放工件实体”，结束处理。
                    if(StringUtils.isNotEmpty(palletPostStackPart.getId())){
                        palletPostStackPart.setFindResultMap(findResultMap);
                        return palletPostStackPart;
                    }
                }
            }
            //6.记录调试日志“当前工件型号分配托盘位置失败”，日志关键字增加“工件型号”、“工件流向”、根据“查找托盘位置结果集合”组织托盘位置未分配成功的原因。
            logFieldMap.put("partModel",waitToSortPart.getPart_model());
            String[] palletDetailStr = palletPositionService.getPalletDetail(null, station3.getStationNo(),findResultMap);
            logFieldMap.put("PALLET_DETAIL", palletDetailStr);
            log.debug(logService.formatMap("调试【预分配多工件多次抓取多次码放联抓信息】当前工件无法在托盘中找到新位置",logStationNo,logFieldMap));
            //7.如果“拉走托盘策略的工件列表”为空，使用当前待抓取工件组装“拉走托盘策略的工件列表”。
            if (pullAwayParts == null || pullAwayParts.size() == 0) {
                Part part = new Part();
                // private String id; //工件ID
                //    private String palletPreAllocatePartRealtimesId; //托盘预分配工件实时表id
                //    private String virtualPalletPartId;//虚拟托盘工件表id
                //    private String casingId; //套料图型号
                //    private String partModel; //工件型号
                //    private Integer sortNumber; //工件序号
                //    private int sizeTypeNo; //工件尺寸类型编号
                //    private String partNo; //工件编号或工件SN
                //    private String partFlow; //工件流向
                //    private String graphCodeContent; //图形码内容
                //    private String plainCodeContent; //明码内容
                //    private String sortStationNo3;//机器人/桁架分拣工位号
                //    private String stackStationNo3;//三级码盘工位编号
                //    private int grabType;//抓取工件类型（1：单抓，2：桁架双抓，0：无效值（非三级工位值）
                //    private int returnPartStatus;//发送工件信息状态（0：未发送。1：成功，2：失败）
                //    private double grabXSteel;//单抓工件的基于钢板左上角的抓取点位置x坐标
                //    private double grabYSteel;//单抓工件的基于钢板左上角的抓取点位置y坐标
                //    private int partIndex;//工件在列表中索引
                //
                //    private String joint_grab_no; //连抓编号
                part.setId(standardPart.getId());
                part.setPalletPreAllocatePartRealtimesId(waitToSortPart.getId());
                part.setPartModel(standardPart.getPart_model());
                part.setPartFlow(waitToSortPart.getPart_flow());
                part.setSizeTypeNo(waitToSortPart.getSize_type_no());
                part.setSortNumber(waitToSortPart.getSort_number());
                part.setGrabType(waitToSortPart.getGrab_type());
                part.setReturnPartStatus(2);
                part.setGraphCodeContent(waitToSortPart.getGraph_code_content());
                part.setPartNo(casingPart.getPart_no());
                part.setSortStationNo3(station3.getStationNo());
                part.setStackStationNo3(station3.getStationNo());
                part.setCasingId(waitToSortPart.getCasing_model());
                pullAwayParts.add(part);

            }
        }
        //（二）返回null。
        return null;
    }

    /**
     * 3.2.2.1.分配托盘新位置前验证
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12.java
     * 方法名称：beforePlanNewPosition
     * 输入参数：
     * 标准工件实体 StandardParts standardPart
     * 钢板工件实体 CasingPart casingPart
     * 三级工位实体 Station station3
     * 托盘预分配工件实体PalletPreAllocatePartRealtimes preAllocatePartRealtimes
     * 托盘基础信息实体 PalletBasic palletBasic
     * 托盘信息Map<String,Object>
     * 打印日志关键字Map logFieldMap
     * 请求Bean requestBean
     * 响应Bean responseBean
     * 返回值：
     * 托盘中工件位置Bean PartInPallet partInPallet
     * */
    public PartInPallet beforePlanNewPosition(Station station3,StandardParts standardPart,
                                             PalletPreAllocatePartRealtimes preAllocatePartRealtimes, PalletBasic palletBasic,Map<String, Object> palletInfoMap,
                                             Map<String, Object> logFieldMap, IicpRequestBody requestBean, IicpResponseBody responseBean) {
        //1.定义返回值变量“托盘中工件位置Bean”，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“找到可用位置”。
        PartInPallet  partInPallet = new PartInPallet();
        //2.判断是否超重。如果超重，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“超重”，返回“托盘中工件位置Bean”变量，结束处理。
        PalletType palletType = (PalletType) palletInfoMap.get(palletBasic.getPallet_type_id());
        if (palletType == null) {
            palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
            palletInfoMap.put(palletType.getId(), palletType);
        }
        if (palletType.getMax_weight()>0 && standardPart.getPart_weight() + palletBasic.getPre_weight()  > palletType.getMax_weight()) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.OVER_WEIGHT);
            return partInPallet;
        }
        //3.判断托盘可放置工件尺寸类型是否包含当前工件尺寸类型，如果不包含，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“托盘无法放置当前尺寸类型工件”，返回“托盘中工件位置Bean”变量，结束处理。
        String part_types = palletBasic.getPart_types();//可放置工件尺寸类型
        int size_type_no = standardPart.getSize_type_no();//工件尺寸类型编号
        if (!part_types.contains(size_type_no + "")) {
            partInPallet.setFindResult(FindPalletPositionResultEnum.PALLET_UNABLE_PLACE_SIZE_PART);
            return partInPallet;
        }
        return partInPallet;
    }

    /**
     * 3.2.2.4.分配托盘新位置
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12.java
     * 方法名称：planNewPosition
     * 输入参数：
     * 标准工件实体 StandardParts standardPart
     * 钢板工件实体 CasingPart casingPart
     * 三级工位实体 Station station3
     * 托盘预分配工件实体PalletPreAllocatePartRealtimes preAllocatePartRealtimes
     * 托盘基础信息实体 PalletBasic palletBasic
     * 打印日志关键字Map logFieldMap
     * 请求Bean requestBean
     * 响应Bean responseBean
     * 返回值：
     * 托盘中工件位置Bean PartInPallet partInPallet
     * */
    public PartInPallet planNewPosition(Station station3,StandardParts standardPart,CasingPart casingPart,
                                        PalletPreAllocatePartRealtimes preAllocatePartRealtimes, PalletBasic palletBasic,Map<String, Object> palletInfoMap,
                                        Map<String, Object> logFieldMap, IicpRequestBody requestBean, IicpResponseBody responseBean) {
        String stationNoL1 = station3.getStationNoL1();
        String msg = "";
        //1.定义返回值变量“托盘中工件位置Bean”，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“找到可用位置”。
        PartInPallet partInPallet = beforePlanNewPosition(station3,standardPart,preAllocatePartRealtimes,palletBasic,palletInfoMap,logFieldMap,requestBean,responseBean);
        if (partInPallet.getFindResult() != FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION){
            return partInPallet;
        }
        //3.获取“工件网格占用”。端拾器安全距离为0。
        String part_model = preAllocatePartRealtimes.getPart_model();
        int safeDistanceGrids = 1;
        if (station3.getStationTypeL1() == Global.stationType_1201) {
            safeDistanceGrids = 2;
        }
        String includeSuckerPK = stationNoL1;
//        if (station3.getIsSortingType()) {
//            String casing_model = preAllocatePartRealtimes.getCasing_model();
//            int sort_number = preAllocatePartRealtimes.getSort_number();
//            includeSuckerPK = casing_model + "," + sort_number + "," + stationNoL1;
//        }
        //TODO 暂时磁吸安全距离设置为0固定值
        int suckerSafeDistanceGrids = 0;
        JSONObject partGridData = palletBasicService.getPartGridData(part_model, safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids, stationNoL1);
        if (partGridData == null || partGridData.isEmpty()) {
            msg = "调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取数据失败，返回数据为空";
            log.error(logService.formatMap(msg, stationNoL1, logFieldMap));
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_GRID_ERROR);
            return partInPallet;
        }
        Integer code = partGridData.getInteger("code");
        if (code != 0) {
            msg = "调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取数据失败," + partGridData.getString("message");
            log.error(logService.formatMap(msg , stationNoL1, logFieldMap));
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_GRID_ERROR);
            return partInPallet;
        }
        JSONArray placeParamsList = partGridData.getJSONArray("placeParams");
        if(placeParamsList == null || placeParamsList.isEmpty()){
            msg = "调用【返回工件占用网格、周围安全距离、端拾器占用网格情况】数据接口获取placeParams数据失败";
            log.error(logService.formatMap(msg, stationNoL1, logFieldMap));
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_GRID_ERROR);
            return partInPallet;
        }
        Boolean available = placeParamsList.getJSONObject(0).getBoolean("available");//该工件放置角度的相关参数是否可用
        if(available == null || !available){
            msg = "【返回托盘新位置】请求工件网格占用情况第一个角度的工件不可用";
            log.error(logService.formatMap(msg, stationNoL1, logFieldMap));
            partInPallet.setFindResult(FindPalletPositionResultEnum.PART_GRID_ERROR);
            return partInPallet;
        }

        //2.获取“托盘四角网格列表”。
        List<Map<String, Object>> rowAndColMapList =  palletizerStrategySub.getFourAnglesGridding(standardPart, casingPart,
                palletBasic, station3, preAllocatePartRealtimes.getId());


        //4.获取“托盘网格占用”。
        String pallet_no = palletBasic.getPallet_no();
        JSONObject palletGridData = palletBasicService.getPalletGridData(pallet_no, null, stationNoL1);
        if (palletGridData == null || palletGridData.size() <= 0) {
            msg = "调用返回托盘网格占用情况size为0";
            log.debug(logService.formatMap(msg, stationNoL1, logFieldMap));
            partInPallet.setFindResult(FindPalletPositionResultEnum.PALLET_GRID_ERROR);
            return partInPallet;
        }
        //5.遍历“托盘四角网格列表”，内层遍历“工件网格占用”的“工件放置参数列表”，执行以下逻辑：
        String subPalletPositionNo = "";


        int[][] partGridDataByte = JSON.parseObject(JSON.toJSONString(partGridData.getJSONArray("gridData")), int[][].class);
        int[][] palletMatrix = JSON.parseObject(JSON.toJSONString(palletGridData.getJSONArray("gridData")), int[][].class);
        int partInterval = StringUtils.getIntegerValue(palletPreStackPartService.getParam("part_interval"));
        int useSafeDistanceGrids = palletBasic.getPart_interval() / partInterval;
        boolean isDoubleGrab = partGridData.getBoolean("isDoubleGrab");
        int isMixed = palletBasic.getIs_mixed();
        int palletStrategy = palletBasic.getPallet_strategy();
        //计算offsetX和offsetY
        int areaRows = placeParamsList.getJSONObject(0).getInteger("areaRows");
        int areaCols = placeParamsList.getJSONObject(0).getInteger("areaCols");
        double partLandscape = placeParamsList.getJSONObject(0).getDouble("partLandscape");//工件横向长度
        double partPortrait = placeParamsList.getJSONObject(0).getDouble("partPortrait");//工件纵向长度
        double offsetX = areaCols * partInterval - partLandscape;
        double offsetY = areaRows * partInterval - partPortrait;

        for (Map<String, Object> map : rowAndColMapList) {
            int y_top_parent_pallet_row = StringUtils.getIntegerValue(map.get("y_top_parent_pallet_row"));
            int y_bottom_parent_pallet_row = StringUtils.getIntegerValue(map.get("y_bottom_parent_pallet_row"));
            int x_left_parent_pallet_col = StringUtils.getIntegerValue(map.get("x_left_parent_pallet_col"));
            int x_right_parent_pallet_col = StringUtils.getIntegerValue(map.get("x_right_parent_pallet_col"));

            msg = "【返回托盘新位置】请求托盘的四角网格号为【" + x_left_parent_pallet_col + "】,【" + x_right_parent_pallet_col + "】," +
                    "【" + y_top_parent_pallet_row + "】,【" + y_bottom_parent_pallet_row + "】";
            log.debug(logService.formatMap(msg, stationNoL1, logFieldMap));

            subPalletPositionNo = map.get("sub_pallet_no") == null ? "" : StringUtils.getStringValue(map.get("sub_pallet_no"));
            for (int i = 0; i < placeParamsList.size(); i++) {
                JSONObject partGridDataJson = placeParamsList.getJSONObject(i);
                Double partAngle =  (double) (i * 90);;//查找工件位置使用的旋转角度
                Boolean currentPartGridAvailable = partGridDataJson.getBoolean("available");//该工件放置角度的相关参数是否可用
                partGridData.put("placeParams", partGridDataJson);
                // 如果第一个索引的数据“该工件放置角度的相关参数是否可用”为否，生成错误日志，直接返回null。
                if (!currentPartGridAvailable) continue;
                int[][] partGridDataByteTemp = palletizerStrategySub.transitionArray(partGridDataByte, partAngle, stationNoL1);
                //TODO 暂时不考虑受限问题
//                Map<String, Object> rowAndColMap = palletizerStrategySub.getRangeIntersection(palletBasic, map, partInterval,
//                        partGridDataJson, partGridDataByteTemp, isDoubleGrab, safeDistanceGrids, suckerSafeDistanceGrids);
                Map<String, Object> rowAndColMap = map;
                if(rowAndColMap != null ){
                    String partGridDataJsonStr = JSONObject.toJSONString(partGridDataJson);
                    msg = "【返回托盘新位置】IICP返回的工件信息报文";
                    log.debug(logService.formatMap(msg, stationNoL1,partGridDataJsonStr, logFieldMap));
                    String rowAndColMapJsonStr = JSONObject.toJSONString(rowAndColMap);
                    msg = "【返回托盘新位置】请求托盘可使用的四角网格号为报文内容";
                    log.debug(logService.formatMap(msg, stationNoL1,rowAndColMapJsonStr, logFieldMap));
                }
                if (1 == isMixed && palletStrategy != 13 && palletStrategy != 14) {
                    PalletType palletType = (PalletType) palletInfoMap.get(palletBasic.getPallet_type_id());
                    if (palletType == null) {
                        palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
                        palletInfoMap.put(palletType.getId(), palletType);
                    }
                    int firstGridRow = StringUtils.getIntegerValue(partGridDataJson.get("firstGridRow"));
                    int firstGridColumn = StringUtils.getIntegerValue(partGridDataJson.get("firstGridColumn"));
                    areaRows = StringUtils.getIntegerValue(partGridDataJson.get("areaRows"));
                    areaCols = StringUtils.getIntegerValue(partGridDataJson.get("areaCols"));
                    partInPallet = palletizerStrategy4.mixMatching(palletMatrix, partGridDataByteTemp, firstGridRow, firstGridColumn,
                            areaRows, areaCols, y_top_parent_pallet_row, y_bottom_parent_pallet_row, x_left_parent_pallet_col,
                            x_right_parent_pallet_col, palletType.getHeight(), palletType.getMax_height(),palletType.getMax_qty(),
                            useSafeDistanceGrids, standardPart.getPart_thickness(), palletBasic.getPallet_no(), subPalletPositionNo, rowAndColMap);
                } else {
                    //(9)根据放置工件方式执行对应逻辑。
                    // 根据以上步骤调用“根据放置工件方式寻找位置方法”。
                    partGridData.put("gridData", partGridDataByteTemp);
                    partInPallet = palletizerStrategySub.returnPalletNewPosition(standardPart, palletBasic,
                            station3.getStationNo(), casingPart, palletGridData, partGridData, y_top_parent_pallet_row,
                            y_bottom_parent_pallet_row, x_left_parent_pallet_col, x_right_parent_pallet_col, preAllocatePartRealtimes.getId(), rowAndColMap);

                }
                //(5)记录调试日志“当前托盘为找到托盘位置”，日志关键字“托盘位置编号”、“托盘编号”、“工件型号”、“工件序号”、“查找托盘位置结果”。
                msg = "【返回托盘新位置】当前托盘查找托盘位置结果";
                logFieldMap.put("pallet_position_no",palletBasic.getPallet_position_id());
                logFieldMap.put("pallet_no",palletBasic.getId());
                logFieldMap.put("part_model",preAllocatePartRealtimes.getPart_model());
                logFieldMap.put("sort_model",preAllocatePartRealtimes.getSort_number());
                logFieldMap.put("find_result",partInPallet.getFindResult().getDescription());
                log.debug(logService.formatMap(msg, stationNoL1, logFieldMap));
                //(4)如果“托盘中工件位置Bean”的“查找托盘位置结果”为“找到可用位置”，返回“托盘中工件位置Bean”，结束处理。
                if (partInPallet.getFindResult() == FindPalletPositionResultEnum.FIND_AVAILABLE_POSITION){
                    partInPallet.setOffsetX(offsetX);
                    partInPallet.setOffsetY(offsetY);
                    partInPallet.setPartGridDataJson(partGridDataJson);
                    break;
                }
            }
        }
        return partInPallet;
    }

    /**
     * 3.2.2.2.【按型号码垛】分配托盘新位置
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12.java
     * 方法名称：planNewPosition1
     * 输入参数：
     * 标准工件实体 StandardParts standardPart
     * 钢板工件实体 CasingPart casingPart
     * 三级工位实体 Station station3
     * 托盘预分配工件实体PalletPreAllocatePartRealtimes preAllocatePartRealtimes
     * 托盘基础信息实体 PalletBasic palletBasic
     * 打印日志关键字Map logFieldMap
     * 请求Bean requestBean
     * 响应Bean responseBean
     * 返回值：
     * 托盘中工件位置Bean PartInPallet partInPallet
     * 方法实现逻辑：
     * 1.定义返回值变量“托盘中工件位置Bean”，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“找到可用位置”。
     * 2.调用“分配托盘新位置前验证”。如果方法返回值的“查找托盘位置结果”不为“找到可用位置”，返回方法返回值。
     * 3.调用“分配托盘新位置”方法，将方法返回值赋值给变量“托盘中工件位置Bean”。
     * 4.返回“托盘中工件位置Bean”。
     * */
    public PartInPallet planNewPosition1(Station station3,StandardParts standardPart,CasingPart casingPart,
                                         PalletPreAllocatePartRealtimes preAllocatePartRealtimes,PalletBasic palletBasic,
                                         Map<String, Object> palletInfoMap,Map<String, Object> logFieldMap,
                                         IicpRequestBody requestBean, IicpResponseBody responseBean)  {
        return planNewPosition(station3,standardPart,casingPart, preAllocatePartRealtimes, palletBasic, palletInfoMap,
                logFieldMap, requestBean, responseBean);
    }

    /**
     * 3.2.2.3.【按工件流向码盘】分配托盘新位置
     * 类路径：com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12.java
     * 方法名称：planNewPosition4
     * 输入参数：
     * 标准工件实体 StandardParts standardPart
     * 钢板工件实体 CasingPart casingPart
     * 三级工位实体 Station station3
     * 托盘预分配工件实体PalletPreAllocatePartRealtimes preAllocatePartRealtimes
     * 托盘基础信息实体 PalletBasic palletBasic
     * 打印日志关键字Map logFieldMap
     * 请求Bean requestBean
     * 响应Bean responseBean
     * 返回值：
     * 托盘中工件位置Bean PartInPallet partInPallet
     * */
    public PartInPallet planNewPosition4(Station station3,StandardParts standardPart,CasingPart casingPart,
                                         PalletPreAllocatePartRealtimes preAllocatePartRealtimes,PalletBasic palletBasic,
                                         Map<String, Object> palletInfoMap,Map<String, Object> logFieldMap,
                                         IicpRequestBody requestBean, IicpResponseBody responseBean)  {
        //1.定义返回值变量“托盘中工件位置Bean”，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“找到可用位置”。
        PartInPallet partInPallet = new PartInPallet();
        //3.获取“托盘工件流向”，通过入参“托盘基础信息实体”获取“工件流向”。
        String palletPartFlow = palletBasic.getPart_flow();
        //4.获取“工件流向”，通过入参“托盘预分配工件实体”获取“工件流向”。
        String  partFlow = preAllocatePartRealtimes.getPart_flow();
        //5.如果“托盘工件流向”不为“工件流向”变量，设置“托盘中工件位置Bean”的“查找托盘位置结果”为“无此工件流向的实际托盘”，返回“托盘中工件位置Bean”，结束处理。
        if(StringUtils.isNotEmpty(palletPartFlow)&&!palletPartFlow.equals(partFlow)){
            partInPallet.setFindResult(FindPalletPositionResultEnum.PALLET_WITHOUT_PART_FLOW);
            return partInPallet;
        }
        return planNewPosition(station3,standardPart,casingPart, preAllocatePartRealtimes, palletBasic, palletInfoMap,
                logFieldMap, requestBean, responseBean);
    }


    public int getMaskBySuckerAreaNo(int suckerAreaNo) {
        //端拾器区域编号	掩码值	二进制表示
        //0	15	1111
        //1	12	1100
        //2	3	0011
        //3	8	1000
        //4	4	0100
        //5	2	0010
        //6	1	0001
        //switch case
        switch (suckerAreaNo) {
            case 0:
                return 15;
            case 1:
                return 12;
            case 2:
                return 3;
            case 3:
                return 8;
            case 4:
                return 4;
            case 5:
                return 2;
            case 6:
                return 1;
            default:
                return 0;
        }
    }

}
