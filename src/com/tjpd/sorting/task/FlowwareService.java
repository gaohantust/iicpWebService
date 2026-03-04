package com.tjpd.sorting.task;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.sortingResults.domain.SortingResultParts;
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class FlowwareService{
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(FlowwareService.class);
    private final LogService logService = new LogService();
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private StationService stationService;

    public void flowwareProcessing(){

        LinkedHashMap<String,Object> keyFieldsMap = new LinkedHashMap<>();
        //(2)声明“工位托盘位置关系列表”变量 List<StationPalletBean：String 分拣二级工位,String 一级码盘工位,String 二级码盘工位,String 三级码盘工位,String 托盘位置编号>
        List<StationPalletBean> stationPalletBeanList = new ArrayList<>();
        //①　获取“一级工位列表”。调用“BaseService”类中的“getFirstStations”。
        List<Station> station1List = sortingResultPartsService.getFirstStations();
        //②　遍历“一级工位列表”，对每个一级工位都如下处理：
        if(station1List == null || station1List.size() == 0){
            return;
        }
        Station station3 = stationService.findStation3(station1List.get(0));
        for(Station station1 : station1List){
            //a.如果“工位类型”步不为“1401（机器人运动传送带码盘）”且不为“1502（桁架运动链板线码盘）”，则遍历下一个一级工位。否则执行以下逻辑。
            int station1Type = station1.getStationType();
            if(Global.stationType_1401 != station1Type && Global.stationType_1502 != station1Type){
                continue;
            }
            //b.获取“一级码盘工位编号”。从当前工位实体获取“一级工位编号”。
            String stackStationNo1 = station1.getStationNo();
            //c.获取“二级码盘工位编号”、“三级码盘工位编号”、“异常料框位置编号”。
            // 根据“一级码盘工位编号”调用“BaseService”中的“返回工位下的托盘位置信息”方法，
            // 获取“是否异常料筐”为“1（是）”的“托盘位置编号”、“二级码盘工位编号”、“三级码盘工位编号”。
            JSONArray palletPositionJsonArray = sortingResultPartsService.getPalletPositionNos(stackStationNo1,
                    -2,1,false,false,null,false);
            if(palletPositionJsonArray == null || palletPositionJsonArray.isEmpty()){
                continue;
            }
            JSONArray lostPalletPositionJsonArray = new JSONArray();
            for(int i=0;i<palletPositionJsonArray.size();i++){
                JSONObject plletPositionJsonObject = palletPositionJsonArray.getJSONObject(i);
                boolean isLost = plletPositionJsonObject.getBoolean("isLost");
                if(isLost){
                    String stackStationNo3 = plletPositionJsonObject.getString("stationNo3");
                    Station stackStation3 = sortingResultPartsService.getStationByNo(stackStationNo3);
                    if(stackStation3 != null){
                        String stackStationNo2 = stackStation3.getParentId();
                        plletPositionJsonObject.put("stackStationNo3",stackStationNo3);
                        plletPositionJsonObject.put("stackStationNo2",stackStationNo2);
                        lostPalletPositionJsonArray.add(plletPositionJsonObject);
                    }
                }
            }
            //如果“异常料框位置编号”为空，则遍历下一个一级工位。
            if(lostPalletPositionJsonArray == null || lostPalletPositionJsonArray.isEmpty()){
                continue;
            }

            //d.获取“二级分拣工位数组”。获取当前一级工位实体的“码盘工位对应的二级分拣工位编号列表”属性，用逗号拆分为“二级分拣工位数组”。
            String sortingStationNo2Str = station1.getSortingStationNoL2s();
            String[] sortingStationNo2Array = null;
            if(StringUtils.isNotEmpty(sortingStationNo2Str)){
                sortingStationNo2Array = sortingStationNo2Str.split(",");
            }
            //遍历“二级分拣工位数组”，对每个二级分拣工位都按以下方式处理。
            if(sortingStationNo2Array == null || sortingStationNo2Array.length == 0){
                continue;
            }
            for(String sortingStationNo2 : sortingStationNo2Array){
                //将当前二级分拣工位添加到“工位托盘位置关系列表”第一个参数。
                //将“一级码盘工位编号”添加到“工位托盘位置关系列表”第二个参数。
                //将“二级码盘工位编号”添加到“工位托盘位置关系列表”第三个参数。
                //将“三级码盘工位编号”添加到“工位托盘位置关系列表”第四个参数。
                //将“异常料框位置编号”添加到“工位托盘位置关系列表”的第五个参数。
                for(int j=0;j<lostPalletPositionJsonArray.size();j++){
                    String stackStationNo2 = lostPalletPositionJsonArray.getJSONObject(j).getString("stackStationNo2");
                    String stackStationNo3 = lostPalletPositionJsonArray.getJSONObject(j).getString("stackStationNo3");
                    String lostPalletPositionNo = lostPalletPositionJsonArray.getJSONObject(j).getString("palletPositionNo");
                    StationPalletBean stationPalletBean = new StationPalletBean();
                    stationPalletBean.setSortingStatonNo2(sortingStationNo2);
                    stationPalletBean.setStackStationNo1(stackStationNo1);
                    stationPalletBean.setStackStationNo2(stackStationNo2);
                    stationPalletBean.setStackStationNo3(stackStationNo3);
                    stationPalletBean.setPalletPositionNo(lostPalletPositionNo);
                    //日志打印----start
                    Station stackStation3 = sortingResultPartsService.getStationByNo(stackStationNo3);
                    if(stackStation3.getStatus() == 0){
                        log.error(logService.formatMap("异常料框对应工位禁用", stackStationNo1, keyFieldsMap));
                        continue;
                    }
                    PalletPosition palletPosition = palletPositionService.findByID(lostPalletPositionNo);
                    if(palletPosition == null){
                        log.error(logService.formatMap("异常料框对应工位启用，但没有托盘", stackStationNo1, keyFieldsMap));
                        continue;
                    }
                    PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",lostPalletPositionNo);
                    if(palletPosition.getPallet_state() == 1){
                        if(palletBasic == null || palletBasic.getStatus() == 0){
                            log.error(logService.formatMap("异常料框对应工位启用，存在托盘（启用、未就绪）", stackStationNo1, keyFieldsMap));
                            continue;
                        }
                        if(palletBasic.getStatus() == 5){
                            log.error(logService.formatMap("异常料框对应工位启用，存在托盘（启用、需更换）", stackStationNo1, keyFieldsMap));
                            continue;
                        }
                        if(palletBasic.getStatus() == 6){
                            log.error(logService.formatMap("异常料框对应工位启用，存在托盘（启用、需初始化）", stackStationNo1, keyFieldsMap));
                            continue;
                        }
                    }else{
                        log.error(logService.formatMap("异常料框对应工位启用，存在托盘（禁用）", stackStationNo1, keyFieldsMap));
                        continue;
                    }
                    //日志打印----end
                    stationPalletBeanList.add(stationPalletBean);
                }
            }
        }

        //(3)声明“托盘位置编号列表”List<String>。
        Set<String> palletPositionNoList = new HashSet<>();
        Map<String,StationPalletBean> palletPositionMap = new HashMap<>();//调用更换托盘方法时需要传递logStationNo时使用
        //(4)处理数据。遍历“工位托盘位置关系列表列表”
        for(StationPalletBean spb : stationPalletBeanList){
            String sortingStationNo2 = spb.getSortingStatonNo2();
            String stackStationNo1 = spb.getStackStationNo1();
            String stackStataionNo2 = spb.getStackStationNo2();
            String stackStataionNo3 = spb.getStackStationNo3();
            Calendar calendar = Calendar.getInstance();
            Date now = new Date();
            calendar.setTime(now);
            calendar.set(Calendar.HOUR_OF_DAY,calendar.get(Calendar.HOUR_OF_DAY)-24);
            Date last24Hour = calendar.getTime();

            //①　获取“已分拣的工件列表”。
            // 从“分拣/码盘结果工件记录表”获取已分拣的工件数据
            // 查询条件：“数据类型”为“1（分拣记录）”，开始时间大于等于最近24小时，“是否已处理”为“0（否）”，停靠位为当前二级分拣工位，按照开始时间正序排序。
            List<SortingResultParts> sortingResultPartsList = sortingResultPartsService.getByParams(1,
                    last24Hour,0,null,sortingStationNo2,"5");
            //②　获取“已码盘的工件列表”。
            // 从“分拣/码盘结果工件记录表”获取码盘工位码盘数据，
            // 查询条件为：“数据类型”为“3（码盘记录）”，开始时间大于等于最近24小时，“是否已处理”为“0（否）”，分拣工位为当前一级码盘工位，按照开始时间正序排序。
            List<SortingResultParts> stackResultPartsList = sortingResultPartsService.getByParams(3,
                    last24Hour,0,stackStationNo1,null,null);
            //③　获取“托盘位置编号”。托盘位置编号为当前“工位托盘位置关系列表”中的托盘位置编号。
            String palletPositionNo = spb.getPalletPositionNo();
            //④　获取“托盘编号”和托盘类型id。根据托盘位置编号从“托盘基础信息表”获取托盘编号和托盘类型id。
            PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id",palletPositionNo);
            if(palletBasic == null){
                //如果“托盘编号”为空记录错误日志，继续处理下一个分拣工位。
                log.error(logService.formatMap("托盘编号为空", stackStationNo1, keyFieldsMap));
                continue;
            }
            //⑤　外层遍历“已分拣的工件列表”，内层遍历“已码盘的工件列表”。
            for(SortingResultParts sortingPart : sortingResultPartsList){
                //如果外层的工件型号等于内层第一个工件型号，按以下方式处理：
                String sortingPartModel = sortingPart.getPart_model();
                int sortingSortNo = sortingPart.getSort_number();
                for(SortingResultParts stackPart : stackResultPartsList){
                    String stackPartModel = stackPart.getPart_model();
                    Integer isProcessed = stackPart.getIs_processed();
                    int stackSortNo = stackPart.getSort_number();
                    if(isProcessed == null){
                        isProcessed = 0;
                    }
                    if(sortingPartModel.equals(stackPartModel) && 0 == isProcessed && sortingSortNo == stackSortNo){
                        //分别根据分拣工位数据id 和码盘工位数据id 修改“分拣/码盘结果工件记录表”的“是否已处理”为“1（是）”。
                        //将当前“已分拣的工件列表”的“是否已处理”设置为“1（是）”。
                        sortingPart.setIs_processed(1);
                        sortingResultPartsService.updateIsProcessedByID(sortingPart.getId(),1);
                        stackPart.setIs_processed(1);
                        sortingResultPartsService.updateIsProcessedByID(stackPart.getId(),1);
                        //跳出“已码盘的工件列表”循环，处理下一个“已分拣的工件列表”的工件。
                        break;
                    }
                }
            }

            //⑥　声明“同工件型号/数量列表”变量。Map<String,int>
            Map<String,Integer> partQtyMap = new HashMap<>();

            //⑦　插入异常流件数据。遍历“已分拣的工件列表”，对于分拣“是否已处理”为0的每个工件执行以下处理：
            for(SortingResultParts sortingPart : sortingResultPartsList){
                Integer isProcessed = sortingPart.getIs_processed();
                if(isProcessed == null){
                    isProcessed = 0;
                }
                if(1 == isProcessed){
                    continue;
                }
                //根据当前已分拣的工件记录id，修改“分拣/码盘结果工件记录表”中已分拣未码盘记录的“是否已处理”为“1（是）”。
                sortingPart.setIs_processed(1);
                sortingResultPartsService.updateIsProcessedByID(sortingPart.getId(),1);
                //如果当前的工件型号在“同工件型号/数量列表”的key不存在，则将工件型号当作key添加到“同工件型号/数量列表”，值为1。如果当前的工件型号在“同工件型号/数量列表”的key存在，则修改工件型号对于的数量+1。
                String sortingPartModel = sortingPart.getPart_model();
                int partQty = 0;
                if(partQtyMap.containsKey(sortingPartModel)){
                    partQty = partQtyMap.get(sortingPartModel);
                }
                partQtyMap.put(sortingPartModel,partQty+1);

                //插入“分拣/码盘结果工件记录表”:
                SortingResultParts saveResultPart = new SortingResultParts();
                //“分拣结果工位记录ID”：“STOCK”。
                saveResultPart.setSorting_result_station_id("STOCK");
                //“工位编号”：“一级码盘工位编号”。
                saveResultPart.setStation_no(stackStationNo1);
                //“停靠位”：“二级码盘工位编号”。
                saveResultPart.setStation_no2(stackStataionNo2);
                //“机器人/桁架”：“三级码盘工位编号”。
                saveResultPart.setStation_no3(stackStataionNo3);
                //开始时间：当前系统时间。
                saveResultPart.setStart_time(now);
                //结束时间：当前系统时间。
                saveResultPart.setEnd_time(now);
                //工件序号：当前工件顺序号。
                saveResultPart.setSort_number(sortingPart.getSort_number());
                //工件型号：当前工件型号。
                saveResultPart.setPart_model(sortingPart.getPart_model());
                //工件SN：当前工件SN。
                saveResultPart.setPart_no(sortingPart.getPart_no());
                //分拣状态：30流件。
                saveResultPart.setSorted_state(30);
                //托盘位置编号：当前托盘位置编号。
                saveResultPart.setPallet_position_no(palletPositionNo);
                //托盘编号：当前托盘编号。
                saveResultPart.setPallet_no(palletBasic.getPallet_no());
                //是否已处理：1（已处理）。
                saveResultPart.setIs_processed(1);
                saveResultPart.setSize_type_id(sortingPart.getSize_type_id());
                saveResultPart.setSize_type_no(sortingPart.getSize_type_no());
                saveResultPart.setTask_no(sortingPart.getTask_no());
                sortingResultPartsService.save(saveResultPart);
            }
            if(partQtyMap == null || partQtyMap.size() == 0){
                continue;
            }
            //⑧　处理“托盘基础信息表”和“托盘已码放工件信息表”。
            //声明“托盘已码放重量”变量。
            double palletizedWeight = palletBasic.getPalletized_weight();
            int palletizedQty = palletBasic.getPalletized_qty();
            //插入“托盘已码放工件信息表”。遍历“同工件型号/数量列表”，按每种工件型号处理：
            for(Map.Entry<String,Integer> map : partQtyMap.entrySet()){
                String partModel = map.getKey();
                int partModelQty = map.getValue();
                //a.获取“单工件重量”和“单工件厚度”。工件型号从“标准工件表”获取工件重量和工件厚度。
                StandardParts standardParts = standardPartsService.findByField("part_model",partModel);
                double standardPartWeight = standardParts.getPart_weight();
                double standardPartThickness = standardParts.getPart_thickness();
                //b.“同型号工件已码放重量”为“单工件重量”*当前型号的工件数量。
                double partModelWeight = standardPartWeight * partModelQty;
                //c.“托盘已码放数量”为托盘已有“已码放数量” + 当前“同型号工件已码放数量”。
                palletizedQty += partModelQty;
                //d.“托盘已码放重量”为托盘已有“已码放重量” + 当前“同型号工件已码放重量”。
                palletizedWeight +=  partModelWeight;
                //e.插入“托盘已码放工件信息表”，其中参入如下：
                PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
                //id为唯一ID。
                //托盘基础表id为上面的“托盘编号”。
                palletPostStackPart.setPallet_basic_id(palletBasic.getId());
                //放置工件型号为当前工件型号。
                palletPostStackPart.setPart_model(partModel);
                //已码放工件数量为当前型号对于的工件数量。
                palletPostStackPart.setPalletized_qty(partModelQty);
                //预码放工件数量为当前型号对于的工件数量。
                palletPostStackPart.setPre_palletized_qty(partModelQty);
                //已码放工件高度为当前型号数量*“单工件厚度”。
                palletPostStackPart.setPalletized_height(partModelQty * standardPartThickness);
                //预码放工件高度为当前型号数量*“单工件厚度”。
                palletPostStackPart.setPre_palletized_height(partModelQty * standardPartThickness);
                //预码放开始时间为当前系统时间。
                palletPostStackPart.setPre_start_time(now);
                //预码放结束时间为当前系统时间。
                palletPostStackPart.setPre_end_time(now);
                //已码放开始时间为当前系统时间。
                palletPostStackPart.setPalletized_start_time(now);
                //已码放结束时间为当前系统时间。
                palletPostStackPart.setPalletized_end_time(now);
                //单个工件厚度为“单工件厚度”。
                palletPostStackPart.setThickness(standardPartThickness);
                //单个工件重量为“单工件重量”。
                palletPostStackPart.setWeight(standardPartWeight);
                //码放状态为“1（码放成功）”。
                palletPostStackPart.setStatus(1);
                palletPostStackPartService.save(palletPostStackPart);
            }

            //修改“托盘基础信息表”。
            // 根据上面获取的“托盘编号”修改“托盘基础信息表”。
            // 其中已码放数量为“托盘已码放重量”，预码放数量为“托盘已码放重量”，已码放重量为“托盘已码放重量”，预码放重量为“托盘已码放重量”。
            palletBasic = palletBasicService.findByID(palletBasic.getId());
            palletBasic.setPalletized_qty(palletizedQty);
            palletBasic.setPre_qty(palletizedQty);
            palletBasic.setPalletized_weight(palletizedWeight);
            palletBasic.setPre_weight(palletizedWeight);
            palletBasic.setIs_full(1);
            palletBasicService.save(palletBasic);
            //⑨　将当前托盘位置编号添加到“托盘位置编号列表”
            palletPositionNoList.add(palletPositionNo);
            palletPositionMap.put(palletPositionNo,spb);
        }
        //(5)通知更换托盘。
        // 遍历“托盘位置编号列表”，对于每个异常料框位置，都调用“插入托盘待更换表的公共方法”方法，通知托盘更换。入参托盘位置编号为上面获取的“托盘位置编号”,工件型号为空。
        for(String s : palletPositionNoList){
            String logStationNo =  palletPositionMap.get(s).getStackStationNo1();
            log.info(logService.formatMap("定时处理流件", logStationNo, keyFieldsMap));
            changePalletService.changePallet(s, null,logStationNo,station3,true);
        }

    }
}
