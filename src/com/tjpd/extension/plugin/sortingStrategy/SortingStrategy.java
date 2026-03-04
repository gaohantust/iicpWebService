package com.tjpd.extension.plugin.sortingStrategy;


import com.alibaba.fastjson.JSON;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

//分拣策略调用类
@Service
public class SortingStrategy extends CommonMethod {
    protected final static Logger log = LoggerFactory.getLogger(SortingStrategy.class);

    private LogService logService = new LogService();
    @Autowired
    private SortingStrategy1 sortingStrategy1;
    @Autowired
    private SortingStrategy2 sortingStrategy2;
    @Autowired
    private SortingStrategy3 sortingStrategy3;
    @Autowired
    private SortingStrategy4 sortingStrategy4;
    @Autowired
    private SortingStrategy5 sortingStrategy5;
    @Autowired
    private SortingStrategy6 sortingStrategy6;
    @Autowired
    private SortingStrategy7 sortingStrategy7;
    @Autowired
    private SortingStrategy8 sortingStrategy8;
    @Autowired
    private SortingStrategy10 sortingStrategy10;
    @Autowired
    private SortingStrategy11 sortingStrategy11;
    @Autowired
    private SortingStrategy12 sortingStrategy12;
    @Autowired
    private SortingStrategy13 sortingStrategy13;
    @Autowired
    private SortingStrategy10ForSpecifiedPallet sortingStrategy10ForSpecifiedPallet;
    /**
     *  钢板就位时执行的分拣策略
     * @param requestId 请求id 传入 null
     * @param stationNo2 分拣停靠位工位编号
     * @param casingModel 套料图型号
     * @param taskNo 任务编号
     * @return 停靠位下三级分拣工位需分拣工件列表
     */
    public List<PartsOfStation3> execute(String requestId, String stationNo2, String casingModel, String taskNo,String request_log_id) throws Exception {
        Station stationByNo = getStationByNo(stationNo2);
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("请求id",requestId);
        linkedHashMap.put("分拣停靠位工位编号",stationNo2);
        linkedHashMap.put("套料图型号",casingModel);
        linkedHashMap.put("任务编号",taskNo);
        log.debug(logService.formatMap("钢板就位时执行的分拣策略-开始",stationByNo.getStationNoL1() ,
                JSON.toJSONString(linkedHashMap), null));
        //TODO:待实现
        //(1)取得分拣停靠位工位数据。
        // 根据入参“停靠位工位编号”调用云缓存数据接口“返回一个工位配置参数”获取停靠位工位数据。
        // 如果响应状态码不为“0”，记录相应错误日志，抛出该异常。

//        if (stationByNo==null){
//            throw new BusinessException("error","钢板就位时执行的分拣策略异常：获取停靠位配置信息异常!");
//        }
        int sortingStrategy = stationByNo.getSortingStrategy();//分拣策略
        if (sortingStrategy == 1){
            //(2)如果分拣停靠位工位数据中“分拣策略”属性值为“1:按工件排列顺序分拣”，
            // 调用“按工件排列顺序分拣（钢板/虚拟钢板就位）实现类
            // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy1.java”的实例对象的
            // “钢板就位时执行的分拣策略”方法
            // 得到返回值“三级分拣工位需分拣工件列表”，并返回。
            List<PartsOfStation3> parts = sortingStrategy1.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-按工件排列顺序分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        } else if (sortingStrategy == 2){
            //(3)如果分拣停靠位工位数据中“分拣策略”属性值为“2:按工件尺寸型号数量分拣”，
            // 调用“按工件尺寸型号数量分拣（钢板/虚拟钢板就位）实现类
            // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy2.java”的实例对象的
            // “钢板就位时执行的分拣策略”方法
            // ，得到返回值“三级分拣工位需分拣工件列表”，并返回。
            List<PartsOfStation3> parts = sortingStrategy2.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);

            log.debug(logService.formatMap("钢板就位时执行的分拣策略-按工件尺寸型号数量分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));

            return parts;
        } else if (sortingStrategy == 3){
            //如果分拣停靠位工位实体中“分拣策略”属性值为“3:双桁架均衡分拣”，调用“双桁架均衡分拣（钢板/虚拟钢板就位）实现类
            // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy3.java”的实例对象的“钢板就位时执行的分拣策略”方法，
            // 得到返回值“三级分拣工位需分拣工件列表”，并返回。
            List<PartsOfStation3> parts = sortingStrategy3.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);

            log.debug(logService.formatMap("钢板就位时执行的分拣策略-双桁架均衡分拣（钢板/虚拟钢板就位）",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));

            return parts;
        } else if (sortingStrategy == 50){
            //(4)如果分拣停靠位工位数据中“分拣策略”属性值为“10:按需分拣（按托盘工件型号流向，需分拣工件尺寸型号数量分拣）”，
            // 调用“按需分拣（钢板/虚拟钢板就位）实现类
            // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy3.java”的实例对象的
            // “钢板就位时执行的分拣策略”方法，
            // 得到返回值“三级分拣工位需分拣工件列表”，并返回。
            List<PartsOfStation3> parts = sortingStrategy10.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-按工件尺寸型号数量分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        } else if (sortingStrategy == 4){
            //(5)如果分拣停靠位工位数据中“分拣策略”属性值为“4:错序分拣”，
            // 调用“错序分拣（钢板/虚拟钢板就位）实现类
            // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy4.java”的实例对象的
            // “钢板就位时执行的分拣策略”方法，
            // 得到返回值“三级分拣工位需分拣工件列表”，并返回。
            List<PartsOfStation3> parts = sortingStrategy4.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-错序分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        }else if (sortingStrategy == 5){
            //(2)如果分拣停靠位工位数据中“分拣策略”属性值为“5:按工件排列顺序从右向左分拣。双抓优先。”，
            List<PartsOfStation3> parts = sortingStrategy5.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-按工件排列顺序从右向左分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        } else if (sortingStrategy == 6){
            //(2)如果分拣停靠位工位数据中“分拣策略”属性值为“6：机器人避免干涉分拣。”，
            List<PartsOfStation3> parts = sortingStrategy6.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-机器人避免干涉分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        }else if (sortingStrategy == 7){
            //(2)如果分拣停靠位工位数据中“分拣策略”属性值为“7：双桁架按托盘均衡分拣。”，
            List<PartsOfStation3> parts = sortingStrategy7.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-双桁架按托盘均衡分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        }else if (sortingStrategy == 8){
            //(2)如果分拣停靠位工位数据中“分拣策略”属性值为“8：预分配考虑托盘偏载的码盘信息。”，
            List<PartsOfStation3> parts = sortingStrategy8.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);

            log.debug(logService.formatMap("钢板就位时执行的分拣策略-预分配考虑托盘偏载的码盘信息",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));

            return parts;
        }else if (sortingStrategy == 11){
            List<PartsOfStation3> parts = sortingStrategy11.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);
            log.debug(logService.formatMap("钢板就位时执行的分拣策略-按联抓工件数量顺序分拣结束",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));
            return parts;
        }else if (sortingStrategy == 12){
            //(3)如果分拣停靠位工位数据中“分拣策略”属性值为“2:按工件尺寸型号数量分拣”，
            // 调用“按工件尺寸型号数量分拣（钢板/虚拟钢板就位）实现类
            // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy2.java”的实例对象的
            // “钢板就位时执行的分拣策略”方法
            // ，得到返回值“三级分拣工位需分拣工件列表”，并返回。
            List<PartsOfStation3> parts = sortingStrategy12.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);

            log.debug(logService.formatMap("钢板就位时执行的分拣策略-联抓多工件多次抓取多次码放",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));

            return parts;
        }else if (sortingStrategy == 13){
            /**
             * (11)如果分拣停靠位工位实体中“分拣策略”属性值为“13：联抓多工件同时抓取多次码放”，
             * 调用“联抓多工件同时抓取多次码放实现类com.tjpd.extension.plugin.sortingStrategy.SortingStrategy13.java”的
             * 实例对象的“钢板就位时执行的分拣策略”方法，得到返回值“三级分拣工位需分拣工件列表”，并返回。
             */
            List<PartsOfStation3> parts = sortingStrategy13.execute(requestId, stationByNo, casingModel, taskNo,request_log_id);

            log.debug(logService.formatMap("钢板就位时执行的分拣策略-联抓多工件同时抓取多次码放",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(parts), null));

            return parts;
        }
        else {
            //(6)如果为其他分拣策略值，记录错误日志“该分拣策略暂不支持”，抛出该异常。
            //TODO 日志添加
            log.error(logService.formatMap("钢板就位时执行的分拣策略-当前分拣策略暂不支持",stationByNo.getStationNoL1() ,
                    JSON.toJSONString(linkedHashMap), null));
            throw new BusinessException("error","钢板就位时执行的分拣策略异常：该分拣策略暂不支持!");
        }
    }

    /**
     *  托盘就位或托盘区域回退时执行的按需分拣策略
     * @param requestId 请求id 传入null
     * @param palletNo 内部托盘编号
     */
    public void execute(String requestId,String palletNo,String request_log_id){
        // 开启一个新的线程
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    sortingStrategy10ForSpecifiedPallet.execute(requestId,palletNo,request_log_id);
                }catch (Exception e){
                    throw new RuntimeException(e);
                }
            }
        }).start();
//        (1)调用“按需分拣（托盘就位或托盘区域回退）
//         com.tjpd.extension.plugin.sortingStrategy.SortingStrategy3ForSpecifiedPallet.java”类的实例对象的重载父类execute方法：
//         托盘就位或托盘区域回退时执行的按需分拣策略。
    }

    /**
     * 三级码盘工位由禁用变为启用时执行的按需分拣策略(设计调整)
     * @param requestId
     * @param enabledStackStation3
     */
    public void execute(String requestId,
                        List<Station> enabledStackStation3,String request_log_id){
        //TODO:待实现
        //(1)调用“按需分拣（三级码盘工位由禁用变为启用）
        // com.tjpd.extension.plugin.sortingStrategy.SortingStrategy3ForEnableStackStation3.java”类的实例对象的重载父类execute方法：
        // 三级码盘工位由禁用变为启用时执行的按需分拣策略。
        new Thread( new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000);
                    sortingStrategy10ForSpecifiedPallet.execute(requestId,enabledStackStation3,request_log_id);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();


    }

    /**
     *  虚拟钢板就位时执行的分拣策略
     *  @param station2：码盘停靠位工位实体
     *         virtualPalletsNo： 虚拟托盘编号
     */
    public List<PartsOfStation3> execute(Station station2,String virtualPalletsNo) {
        int sortingStrategy = station2.getSortingStrategy();
        //(1)如果码盘停靠位工位实体中“分拣策略”属性值为“1:按工件排列顺序分拣”，调用“按工件排列顺序分拣（钢板/虚拟钢板就位）实现类com.tjpd.extension.plugin.sortingStrategy.SortingStrategy1.java”的实例对象的“虚拟钢板就位时执行的分拣策略”方法，得到返回值“三级工位需分拣工件列表”，并返回。
        //(2)如果码盘停靠位工位实体中“分拣策略”属性值为“2:按工件尺寸型号数量分拣”，调用“按工件尺寸型号数量分拣（钢板/虚拟钢板就位）实现类com.tjpd.extension.plugin.sortingStrategy.SortingStrategy2.java”的实例对象的“虚拟钢板就位时执行的分拣策略”方法，得到返回值“三级工位需分拣工件列表”，并返回。
        //如果分拣停靠位工位实体中“分拣策略”属性值为“3:双桁架均衡分拣”，调用“双桁架均衡分拣（钢板/虚拟钢板就位）实现类com.tjpd.extension.plugin.sortingStrategy.SortingStrategy3.java”的实例对象的“钢板就位时执行的分拣策略”方法，得到返回值“三级分拣工位需分拣工件列表”，并返回。
        //(3)如果码盘停靠位工位实体中“分拣策略”属性值为“10:按需分拣（按托盘工件型号流向，需分拣工件尺寸型号数量分拣）”，调用“按需分拣（钢板/虚拟钢板就位）实现类com.tjpd.extension.plugin.sortingStrategy.SortingStrategy10.java”的实例对象的“虚拟钢板就位时执行的分拣策略”方法，得到返回值“三级工位需分拣工件列表”，并返回。
        //(4)如果码盘停靠位工位实体中“分拣策略”属性值为“4:错序分拣”，调用“错序分拣（钢板/虚拟钢板就位）实现类com.tjpd.extension.plugin.sortingStrategy.SortingStrategy4.java”的实例对象的“虚拟钢板就位时执行的分拣策略”方法，得到返回值“三级工位需分拣工件列表”，并返回。
        //(5)如果为其他分拣策略值，记录错误日志“该分拣策略暂不支持”，抛出该异常。
        switch (sortingStrategy){
            case 1:
                return sortingStrategy1.execute(station2,virtualPalletsNo);
            case 2:
                return  sortingStrategy2.execute(station2,virtualPalletsNo);
            case 3:
                return  sortingStrategy3.execute(station2,virtualPalletsNo);
            case 10:
                return  sortingStrategy10.execute(station2,virtualPalletsNo);
            case 4:
                return  sortingStrategy4.execute(station2,virtualPalletsNo);
            default:
                //TODO 记录日志
                String logMsg = "【虚拟钢板就位时执行的分拣策略】该分拣策略暂不支持";
                LinkedHashMap<String, Object> keyFieldsMap =  new LinkedHashMap<String, Object>();
                keyFieldsMap.put("DETAIL","当前工位["+station2.getStationNo()+"]选择的分拣策略为："+sortingStrategy);
                log.info(logService.formatMap(logMsg, station2.getStationNoL1(),null, keyFieldsMap));
                return new ArrayList<>();
        }

    }
}
