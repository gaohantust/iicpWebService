package com.tjpd.sortingMatching.vision.returnPart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.matching.ccs.pallet.service.PalletService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.PostUtil;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.pallet.PalletCommonService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.startSortTask.servive.StartSortTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.vision.returnPallet.ReturnPalletService;
import com.tjpd.sortingMatching.vision.returnPart.ogmp.PalletPreStackInfo;
import com.tjpd.sortingMatching.vision.returnPart.ogmp.PlanMixOGMPPalletService;
import com.tjpd.sortingMatching.vision.returnPart.ogmp.VirtualPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.*;

@Service
@Transactional
public class ReturnOGMPPartService {
    private final static Logger log = LoggerFactory.getLogger(ReturnOGMPPartService.class);

    private LogService logService = new LogService();
    @Autowired
    private RedisService redisService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private PalletService palletService;
    @Autowired
    private PlanMixOGMPPalletService planMixOGMPPalletService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletCommonService palletCommonService;
    @Autowired
    private StartSortTaskService startSortTaskService;



    /**
     * 8.2.3.1.3.处理同时抓取多次码放方式的工件信息
     * 方法名称：getOGMPPartInfo
     * 入参字段描述如下：
     * Station station2 二级工位实体
     * Station station3 三级工位实体
     * String taskGroupNo 任务组编号
     * String requestId请求报文ID
     * 返回值：
     * OGMPPartInfo partInfo同时抓取多次码放工件信息Bean
     */
    public OGMPPartInfo getOGMPPartInfo(Station station2, Station station3, String taskGroupNo,String task_no, String requestId,String requestDataStr,Map<String, Object> keyFieldsMap) {
        String logStationNo = station2.getParentId();
        //（一）尝试从缓存获取已成功规划托盘位置的联抓工件
        //(1)创建并实例化“同时抓取多次码放工件信息Bean”变量。
        OGMPPartInfo ogmpPartInfo = new OGMPPartInfo();

        //(1)(2)如果入参“三级工位实体”的“是否混码工件”属性为“false”，则记录错误日志“向视觉子系统发送【工件信息】暂不支持规划非混码多工件同时抓取多次码放托盘位置” ，
        // 设置“同时抓取多次码放工件信息Bean”变量的“返回值状态”为“1失败”，返回“同时抓取多次码放工件信息Bean”变量，结束处理。，
        boolean isMixedPart = station3.getIsMixedPart();
        // 则记录错误日志“向视觉子系统发送【工件信息】暂不支持规划非混码多工件同时抓取多次码放托盘位置” ，返回null。
        if (!isMixedPart) {
            log.error(logService.formatMap("向视觉子系统发送【工件信息】暂不支持规划非混码多工件同时抓取多次码放托盘位置", logStationNo, null, null));
            ogmpPartInfo.setStatus(1);
            return ogmpPartInfo;
        }


        //获取“三级工位下已就绪的托盘列表”。通过“工位托盘关系表”和“托盘基础信息表”内连接查询，联表条件：“工位托盘关系表”的“托盘位置ID”为“托盘基础信息表”的“托盘位置ID”。
        // 查询条件：“工位托盘关系表”的“三级工位ID”为入参“三级工位实体”的“工位编号”、“托盘位置状态”为“1已启用”、“是否子托盘”为“0否”、“是否备用工位”为“0否”，“托盘基础信息表
        // ”的“就绪状态”为“1已就绪”。按照“托盘基础信息表”的“托盘类型ID”正序、“工位托盘关系表”的“顺序号”正序排序。
        List<PalletBasic> palletBasicList = palletBasicService.findPalletBasicBeanList(station3.getStationNo());

        //如果“三级工位下已就绪的托盘列表”为空，则记录信息日志“向视觉子系统发送【工件信息】三级工位下没有就绪的托盘” ，
        // 然后设置“同时抓取多次码放工件信息Bean”变量的“返回值状态”为“1失败”，返回“同时抓取多次码放工件信息Bean”变量，结束处理。
        if (null == palletBasicList || palletBasicList.isEmpty()) {
            // log.error(logService.formatMap("向视觉子系统发送【工件信息】三级工位下没有就绪的托盘", logStationNo, requestDataStr, keyFieldsMap));
            String msg = "向视觉子系统发送【工件信息】无可用托盘。不拉走托盘";
            log.info(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
            ogmpPartInfo.setStatus(1);
            return ogmpPartInfo;
        }


        //(2)定义“联抓工件本次码放信息”（虚拟工件Bean）变量。
        VirtualPart multiGrabPart = null;
        //(3)定义“端拾器联抓工件信息”变量。
        JSONObject suckerJointGrapPartInfo = null;
        //(4)从redis中获取“上一个联抓编号”变量
        // ：key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:previousJointGrabNo”。
        String previousJointGrabNo = (String) redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:previousJointGrabNo");
        //(5)获取“联抓工件本次码放信息”。
        //从redis中获取“联抓工件多次码放信息列表当前索引”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutListIndex”。
        int jointGrabPutListIndex = 0;
        Object obj = redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:jointGrabPutListIndex");
        if (null != obj) {
            jointGrabPutListIndex = StringUtils.getIntegerValue(obj);
        }

        //从redis中获取“联抓工件多次码放次数”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutCount”。
        int jointGrabPutCount = 0;
        Object obj1 = redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:jointGrabPutCount");
        if (null != obj1) {
            jointGrabPutCount = StringUtils.getIntegerValue(obj1);
        }

        //如果“联抓工件多次码放信息列表当前索引”小于（“联抓工件多次码放次数” - 1）：
        if (jointGrabPutListIndex < jointGrabPutCount) {
            //①　从redis中获取“联抓工件本次码放信息”赋给“联抓工件本次码放信息”变量：
            // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutList:{联抓工件多次码放信息列表当前索引}”。
            Object object = redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:jointGrabPutList:" + jointGrabPutListIndex);
            if (null != object){
                multiGrabPart = JSONObject.parseObject(JSON.toJSONString( object), VirtualPart.class);
            }




            //③　如果“联抓工件本次码放信息”变量不为空，
            // 从redis中删除key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutList:{联抓工件多次码放信息列表当前索引}”。
            if (multiGrabPart != null) {
                redisService.del("iicpWeb:" + station2.getId() + ":jointGrab:2:jointGrabPutList:" + jointGrabPutListIndex);
            }
        }
        //(6)从redis中获取“端拾器联抓工件信息”赋给“端拾器联抓工件信息”变量。
        // 变量。如果“上一个联抓编号”变量不为空，从redis中获取“端拾器联抓工件信息”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{“上一个联抓编号”变量}:suckerJointGrapPartInfo”。
        suckerJointGrapPartInfo = (JSONObject) redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:" + previousJointGrabNo + ":suckerJointGrapPartInfo");


        //定义变量“是否存在已请求端拾器工件”，默认false。
        boolean isExistRequestedPart = false;

        //（二）尝试已请求但无托盘位置的联抓工件
        //如果“联抓工件本次码放信息”变量为空，
        if (multiGrabPart == null) {
            //(1)从redis中删除key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{入参“三级工位实体”的“工位编号”}:prePalletizedInfos”的数据。
            redisService.del( "iicpWeb:" + station2.getId() + ":jointGrab:2:" + station3.getId() + ":prePalletizedInfos");

            //从redis中获取“新就绪的托盘编号”变量，key为：“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:newReadyPalletNo”。
            String newReadyPalletNo = (String) redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:newReadyPalletNo");

            //如果“新就绪的托盘编号”变量不为（空或空字符串），执行以下逻辑：
            if (newReadyPalletNo != null && !newReadyPalletNo.isEmpty()) {
                //(1)获取“已请求未分拣的联抓编号列表”。
                // 从“托盘预分配工件实时表”查询去重后的“联抓编号”，
                // 查询条件：“机器人/桁架分拣工位编号”为入参的“三级工位编号”，“任务组编号”为入参“任务组编号”，“分拣状态”为“0 未分拣”，“分配状态”为“0 未分配”，“联抓编号”不包含“OLD_”。
                // 排序条件：“联抓编号”倒序排序。
                String sql = "SELECT " +
                        "  DISTINCT ppar.joint_grab_no as joint_grab_no " +
                        "FROM " +
                        "  pallet_pre_allocate_part_realtimes ppar " +
                        "WHERE " +
                        "  ppar.sort_station = '" + station3.getId() + "' " +
                        "  AND ppar.task_group_no = '" + taskGroupNo + "' " +
                        "  AND ppar.status = 0 " +
                        "  AND ppar.allocated = 0 " +
                        "  AND ppar.joint_grab_no NOT LIKE 'OLD_%' " +
                        "ORDER BY " +
                        "  ppar.joint_grab_no DESC ";
                List<Map<String, Object>> joint_grab_no_list = palletPreAllocatePartRealtimesService.findListBySql(sql, null);

                //(2)如果“已请求未分拣的联抓编号列表”不为空、且长度大于0，遍历该列表，对于每一个“已请求未分拣的联抓编号”，执行以下逻辑。
                if (joint_grab_no_list != null && !joint_grab_no_list.isEmpty()) {
                    for (Map<String, Object> joint_grab_no : joint_grab_no_list) {
                        //①　设置“是否存在已请求端拾器工件”为true。
                        isExistRequestedPart = true;

                        //①　从redis中获取“端拾器联抓工件信息”变量。
                        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{已请求未分拣的联抓编号}:jointGrapPartInfo”。
                         suckerJointGrapPartInfo = (JSONObject) redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:" + joint_grab_no.get("joint_grab_no") + ":suckerJointGrapPartInfo");

                        //②　调用“获取联抓工件本次码放信息”方法，将该方法返回值赋给“联抓工件本次码放信息”变量。方法入参：
                        //三级工位实体：入参“三级工位实体”
                        //端拾器联抓工件信息：“端拾器联抓工件信息”变量
                        multiGrabPart = this.getJointGrapPartPalletInfo(taskGroupNo, station3, suckerJointGrapPartInfo);
                        //③　如果“联抓工件本次码放信息”变量不为空，结束遍历。
                        if (multiGrabPart != null) {
                            break;
                        }
                    }
                }
                //(3)如果“联抓工件本次码放信息”变量为空，执行以下逻辑：
                if(multiGrabPart == null){
                    //①　如果“新就绪的托盘编号”变量与当前redis中的一致（说明该程序运行过程中没有新托盘就绪），
                    // 则从redis中删除key：“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:newReadyPalletNo”。
                    if (newReadyPalletNo.equals(redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:newReadyPalletNo"))) {
                        redisService.del("iicpWeb:" + station2.getId() + ":jointGrab:2:newReadyPalletNo");
                    }
                    //②　记录信息日志“向视觉子系统发送【工件信息】视觉识别出的工件目前无托盘可码放”。
                    // String msg = "向视觉子系统发送【工件信息】视觉识别出的工件目前无托盘可码放";
                    // log.info(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
                }

            }
        }

        //（三）尝试申请新的端拾器联抓工件
        //如果“联抓工件本次码放信息”变量为空，
        // 说明“尝试已请求但无托盘位置的联抓工件”没有找到可码放的托盘位置，则无限循环【while(1)】执行以下逻辑：
        if (multiGrabPart == null) {
            while (true) {
                //(1)调用“获取端拾器联抓工件信息”方法，取得新的“端拾器联抓工件信息”，赋给“端拾器联抓工件信息”变量。接口请求数据如下：
                //任务组编号：入参“生产任务实体”的“任务组编号”属性值
                //一级工位编号：入参“二级工位实体”的“一级工位编号”
                //请求数据类型：1 （返回新的端拾器抓取码放工件信息）
                //联抓编号：“上一个联抓编号”变量
                suckerJointGrapPartInfo = this.getSuckerJointGrapPartInfo(taskGroupNo, station2,station3 ,1, previousJointGrabNo);

                //(2)如果“端拾器联抓工件信息”变量为空，退出该无限循环。
                if(suckerJointGrapPartInfo == null && !isExistRequestedPart){
                    String sql = "SELECT " +
                            "  DISTINCT ppar.joint_grab_no as joint_grab_no " +
                            "FROM " +
                            "  pallet_pre_allocate_part_realtimes ppar " +
                            "WHERE " +
                            "  ppar.sort_station = '" + station3.getId() + "' " +
                            "  AND ppar.task_group_no = '" + taskGroupNo + "' " +
                            "  AND ppar.status = 0 " +
                            "  AND ppar.allocated = 0 " +
                            "  AND ppar.joint_grab_no NOT LIKE 'OLD_%' " +
                            "ORDER BY " +
                            "  ppar.joint_grab_no DESC ";
                    List<Map<String, Object>> joint_grab_no_list = palletPreAllocatePartRealtimesService.findListBySql(sql, null);
                    if (joint_grab_no_list != null && !joint_grab_no_list.isEmpty()) {
                        suckerJointGrapPartInfo = (JSONObject) redisService.get("iicpWeb:" + station2.getId() + ":jointGrab:2:" + joint_grab_no_list.get(0).get("joint_grab_no") + ":suckerJointGrapPartInfo");
                    }
                }


                if (suckerJointGrapPartInfo == null) {
                    break;
                }

                //③　设置“是否存在已请求端拾器工件”为true。
                isExistRequestedPart = true;

                //(3)如果“端拾器联抓工件信息”变量的“端拾器可抓取的工件信息列表”为空，退出该无限循环。
                // if (suckerJointGrapPartInfo.getJSONArray("parts") == null || suckerJointGrapPartInfo.getJSONArray("parts").isEmpty()) {
                //     break;
                // }

                previousJointGrabNo = suckerJointGrapPartInfo.getString("joint_grab_no");

                //(4) 调用“获取联抓工件本次码放信息”方法，将该方法的返回值赋给“联抓工件本次码放信息”变量。入参：
                //三级工位实体：入参“三级工位实体”
                //端拾器联抓工件信息：“端拾器联抓工件信息”变量
                multiGrabPart = this.getJointGrapPartPalletInfo(taskGroupNo, station3, suckerJointGrapPartInfo);

                //(5)如果“联抓工件本次码放信息”变量不为空，退出该无限循环。
                if (multiGrabPart != null) {
                    break;
                }
            }
        }

        //(2)如果“是否存在已请求端拾器工件”为true并且“联抓工件本次码放信息”变量为空，记录信息日志“向视觉子系统发送【工件信息】视觉识别出的工件目前无匹配规格的托盘或托盘已满无法码放”。
        if (isExistRequestedPart && null == multiGrabPart){
            String msg = "向视觉子系统发送【工件信息】视觉识别出的工件目前无匹配规格的托盘或托盘已满无法码放";
            log.info(logService.formatMap(msg, logStationNo, requestDataStr, keyFieldsMap));
        }


        //（四）设置“同时抓取多次码放工件信息Bean”的属性
        //(1)处理托盘预码放和更换信息。
        // 调用“处理托盘预码放和更换信息”方法。方法入参说明如下：
        //二级工位实体：入参“二级工位实体”
        //三级工位实体：入参“三级工位实体”
        //任务组编号：入参“任务组编号”
        //请求报文ID：入参“请求报文ID”
        this.prePalletizeAndChangePallet(station2, station3, taskGroupNo, multiGrabPart, requestId);
        //(2)如果“端拾器联抓工件信息”变量为空或“联抓工件本次码放信息”变量为空，
        if (suckerJointGrapPartInfo == null || multiGrabPart == null) {
            // 设置“同时抓取多次码放工件信息Bean”变量的“返回值状态”为“1失败”，返回“多次抓取多次码放工件信息Bean”变量，结束处理。
            ogmpPartInfo.setStatus(1);
            startSortTaskService.endSortingDispose(task_no,station2.getStationNo(),station2.getStationType(),1,requestId,null,null);
            return ogmpPartInfo;
        }

        //(3)调用“设置同时抓取多次码放工件信息Bean”的属性方法，入参为：
        //端拾器联抓工件信息：“端拾器联抓工件信息”变量
        //联抓工件本次码放信息：“联抓工件本次码放信息”变量
        //同时抓取多次码放工件信息Bean：“同时抓取多次码放工件信息Bean”变量
        this.setOGMPPartInfo(station2, station3, suckerJointGrapPartInfo, multiGrabPart, ogmpPartInfo);
        //(4)组装并向redis存储端拾器查看图片URL。
        //①　获取“真实工件列表”。从“联抓工件本次码放信息”变量中获取“真实工件列表”属性值。
        List<Object[]> realPartList = multiGrabPart.getPartList();
        //②　获取“真实生产任务编号”变量。“真实工件列表”变量的第一条记录的第一个数组元素。
        String realTaskNo = StringUtils.getStringValue(realPartList.get(0)[0]);
        //③　获取“真实工件序号字符串”变量。遍历“真实工件列表”，对于每一个真实工件，将其第三个数组元素用“,”拼接取得“真实工件序号字符串”。
        StringBuffer realPartNoBuffer = new StringBuffer();
        for (int i = 0; i < realPartList.size(); i++) {
            realPartNoBuffer.append(realPartList.get(i)[2] + ",");
        }
        String realPartNo = realPartNoBuffer.substring(0, realPartNoBuffer.length() - 1);
        //④　获取“端拾器查看图片URL”变量。
        // “DUMMY”+入参“任务组编号”+“/”+“联抓工件本次码放信息”变量的“联抓编号”属性值 +“/”+ 入参“二级工位实体”的“上级工位编号” + “/”+“真实生产任务编号”变量 + “:” + “真实工件序号字符串”变量+“?”+ “端拾器联抓工件信息”变量的“虚拟套料图最后更新的时间戳”属性值。
        String suckerImage = "DUMMY" + taskGroupNo + "/" + multiGrabPart.getJointGrabNo() + "/" + station2.getParentId() + "/" + realTaskNo + ":" + realPartNo + "?" + suckerJointGrapPartInfo.get("update_timestamp");
        //⑤　向redis中存储key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:suckerImage”，value为“端拾器查看图片URL”变量。
        String redisKey = "iicpWeb:" + station2.getId() + ":jointGrab:2:suckerImage";
        redisService.set(redisKey, suckerImage);
        redisService.set("iicpWeb:" + station2.getStationNo() + ":jointGrab:2:previousJointGrabNo", suckerJointGrapPartInfo.getString("joint_grab_no"));


        //(5)清理redis缓存
        //如果“同时抓取多次码放工件信息Bean”变量中“是否最后一个工件”为true，
        if (ogmpPartInfo.getIsLastPart() == 1) {
            // 从redis缓存中删除所有包含“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}”的key。
            redisService.delPrefix("iicpWeb:" + station2.getId() + ":jointGrab:2:");
        }

        ogmpPartInfo.setStatus(0);
        //(6)返回“多次抓取多次码放工件信息Bean”变量。
        return ogmpPartInfo;

    }


    /**
     * 8.2.3.1.3.1.“获取端拾器联抓工件信息”方法
     * 方法名称：getSuckerJointGrapPartInfo
     * 入参字段描述如下：
     * String task_group_no 任务组编号
     * Station station2 二级工位实体
     * Station station2 三级工位实体
     * int request_data_type 请求数据类型（1：返回新的端拾器抓取码放工件信息，2：返回该联抓编号的端拾器抓取码放工件信息）
     * int joint_grab_no 上一联抓编号（如果“请求数据类型”为1时，“联抓编号”为空则返回第一个联抓编号的数据，否则返回下一个联抓编号的数据。如果“请求数据类型”为2时，“联抓编号”不能为空。）
     * 返回值：
     * JsonObject suckerJointGrapPartInfo 端拾器联抓工件信息
     */
    public JSONObject getSuckerJointGrapPartInfo(String task_group_no, Station station2,Station station3, int request_data_type, String joint_grab_no) {
        //(1)获取“端拾器联抓工件信息”变量（JsonObject）。
        //http://localhost:9999/iicp/multiPart/onceGrabMultiPut/partInfos
        // 调用监控中心的“返回多工件同时抓取多次码放的工件信息”接口，将该接口的“响应参数”赋值给“端拾器联抓工件信息”变量。接口请求数据如下：
        String monitorCenterUrl = stationService.getParam("monitor_center_url");
        String url = monitorCenterUrl + "/iicp/multiPart/onceGrabMultiPut/partInfos";
        JSONObject jsonObject = new JSONObject();
        /**
         * casing_model	（虚拟）套料图型号 虚拟套料图型号规则为“DUMMY”+ 任务组编号	是	string
         * station_no	一级工位编号	是	string
         * request_data_type	请求数据类型 1：返回新的端拾器抓取码放工件信息，2：返回该联抓编号的端拾器抓取码放工件信息	是	int32
         * joint_grab_no	联抓编号 如果“请求数据类型”为1时，“联抓编号”为空则返回第一个联抓编号的数据，否则返回下一个联抓编号的数据。如果“请求数据类型”为2时，“联抓编号”不能为空。	否	string
         */
        jsonObject.put("casing_model", "DUMMY" + task_group_no);
        jsonObject.put("station_no", station2.getStationNoL1());
        jsonObject.put("request_data_type", request_data_type);
        jsonObject.put("joint_grab_no", joint_grab_no);
        Map<String, Object> returnMap = null;
        JSONObject response = null;
        Integer code = null;
        String message = null;
        //joint_grab_no	当前的联抓编号	是	string

        try {
            returnMap = PostUtil.sendPost("", url, JSON.toJSONString(jsonObject));
            Object responseObject = returnMap.get("response");
            response = JSONObject.parseObject(responseObject.toString());
            code = response.getInteger("code");
            message = response.getString("message");
        } catch (Exception e) {
            //(2)记录HTTP404通信异常日志。
            //如果接口返回HTTP404，则记录错误日志“向视觉子系统发送【工件信息】调用“返回多工件同时抓取多次码放的工件信息”出现错误”。错误关键字为“无法访问服务接口 。” + exception.getMessage()。
            LinkedHashMap<String, Object> hashMap = new LinkedHashMap<>();
            hashMap.put("ERROR", StringUtils.getExceptionInfo(e));
            log.error(logService.formatMap("完成调用“下发工件图接口,接口返回处理错误", "TZJX", JSON.toJSONString(jsonObject, SerializerFeature.WriteMapNullValue), hashMap));

        }
        if (response == null || response.isEmpty()) {
            return null;
        }
        //(3)处理“无法抓取的工件信息列表”。
        //如果“端拾器联抓工件信息”变量中“无法抓取的工件信息列表”不为空，
        JSONArray failedParts = response.getJSONArray("failed_parts");
        if (failedParts != null && !failedParts.isEmpty()) {
            // 遍历该“无法抓取的工件信息列表”，根据当前“无法抓取的工件信息”中的“任务编号”和“工件序号”属性值，
            for (int i = 0; i < failedParts.size(); i++) {
                JSONObject failedPart = failedParts.getJSONObject(i);

                // ①　更新“托盘预分配工件实时表”中相应记录的“分拣状态”为“3：无法分拣”、“联抓编号”为“端拾器联抓工件信息”变量中的“联抓编号”。
                // 更新条件：“生产任务编号”为当前“无法抓取的工件信息”中的“任务编号”属性值、“工件序号”为当前“无法抓取的工件信息”中的“工件序号”属性值。
                String task_no = failedPart.getString("task_no");
                int sort_no = failedPart.getInteger("sort_no");
                PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.getByTaskNoAndSortNo(task_no, sort_no);
                if (preAllocatePartRealtimes != null) {
                    preAllocatePartRealtimes.setStatus(3);
                    preAllocatePartRealtimes.setJoint_grab_no(StringUtils.getStringValue(joint_grab_no));
                    palletPreAllocatePartRealtimesService.save(preAllocatePartRealtimes);
                }
                //②　更新“分拣/码盘结果工件记录表”中相应记录的“数据类型”为“2：分拣+码盘记录”、“开始时间”为当前系统时间、结束时间”为当前系统时间、“分拣状态”为“4：无法分拣”。
                // 更新条件：“机器人/桁架”为入参“三级工位实体”的“工位编号”、
                // “生产任务编号”为当前“无法抓取的工件信息”中的“任务编号”属性值、
                // “工件序号”为当前“无法抓取的工件信息”中的“工件序号”属性值。
                String sql = "update SORTING_RESULT_PARTS set data_type = 2, start_time = NOW(), end_time = NOW(), sorted_state = 4 where station_no3 = '" + station3.getStationNo() + "' and task_no = '" + task_no + "' and sort_number = " + sort_no;
                palletPreAllocatePartRealtimesService.execteSql(sql, null);
            }
        }

        //(5)向redis中存储“上一个联抓编号”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:previousJointGrabNo”，
        // value为“端拾器联抓工件信息”中“当前的联抓编号”属性值。
        if(StringUtils.isNotEmpty(StringUtils.getStringValue(response.getString("joint_grab_no")))){
            redisService.set("iicpWeb:" + station2.getStationNo() + ":jointGrab:2:previousJointGrabNo", StringUtils.getStringValue(response.getString("joint_grab_no")));
        }
        //(4)如果“端拾器联抓工件信息”变量的“端拾器可抓取的工件信息列表”为空，返回空，并结束处理。
        JSONArray parts = response.getJSONArray("parts");
        if (parts == null || parts.isEmpty()) {
            return null;
        }
        //(6)向redis中存储“端拾器联抓工件信息”：key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{“端拾器联抓工件信息”中“当前的联抓编号”属性值}:suckerJointGrapPartInfo”，value为“端拾器联抓工件信息”。
        redisService.set("iicpWeb:" + station2.getStationNo() + ":jointGrab:2:" + StringUtils.getStringValue(response.getString("joint_grab_no")) + ":suckerJointGrapPartInfo", response);
        //(7)返回“端拾器联抓工件信息”变量。
        return response;
    }

    /**
     * 8.2.3.1.3.2.“获取联抓工件本次码放信息”方法
     * 方法名称：getJointGrapPartPalletInfo
     * 入参字段描述如下：
     * Station station3 三级工位实体
     * JsonObject suckerJointGrapPartInfo 端拾器联抓工件信息
     * 返回值：
     * 虚拟工件Bean VirtualPart 联抓工件本次码放托盘位置
     */
    public VirtualPart getJointGrapPartPalletInfo(String taskGroupNo, Station station3, JSONObject suckerJointGrapPartInfo) {

        //(2)从redis中删除“联抓工件多次码放信息列表当前索引”，
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutListIndex”。
        redisService.del("iicpWeb:" + station3.getParentId() + ":jointGrab:2:jointGrabPutListIndex");
        //(3)从redis中删除“联抓工件多次码放次数”，
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutCount”。
        redisService.del("iicpWeb:" + station3.getParentId() + ":jointGrab:2:jointGrabPutCount");

        //(4)定义并实例化变量“托盘预码放处理信息Bean列表”prePalletizedProcessInfos。
        List<PalletPreStackInfo> PalletPreStackInfoList = new ArrayList<PalletPreStackInfo>();
        //(5)获取“联抓工件多次码放托盘位置列表”变量（即，虚拟工件Bean列表）。
        List<VirtualPart> virtualParts = new ArrayList<VirtualPart>();
        // 调用“规划混码多工件同时抓取多次码放托盘位置”方法，将该方法的返回值赋给“联抓工件多次码放托盘位置列表” 变量。入参：
        //三级工位实体：入参“三级工位实体”
        //端拾器联抓工件信息：入参“端拾器联抓工件信息”
        //托盘预码放处理信息Bean列表：“托盘预码放处理信息Bean列表”变量
        virtualParts = planMixOGMPPalletService.planPallet(station3, taskGroupNo, suckerJointGrapPartInfo, PalletPreStackInfoList);

        //(6)如果“托盘预码放处理信息Bean列表”变量长度大于0：
        //向redis中存储“托盘预码放处理信息Bean列表”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{入参“三级工位实体”的“工位编号”}:prePalletizedInfos”，value为入参“托盘预码放处理信息Bean列表”。
        if (PalletPreStackInfoList.size() > 0) {
            String key = "iicpWeb:" + station3.getParentId() + ":jointGrab:2:" + station3.getId() + ":prePalletizedInfos";
            redisService.set(key, PalletPreStackInfoList);
        }

        //(7)如果“联抓工件多次码放托盘位置列表”变量为空或长度等于0，返回null，结束处理。
        if (virtualParts == null || virtualParts.size() == 0) {
            return null;
        }
        //(8)如果“联抓工件多次码放托盘位置列表”变量长度大于0，执行以下逻辑：
        for (int i = 0; i < virtualParts.size(); i++) {
            //遍历“联抓工件多次码放信息列表”，向redis中存储该列表中每个元素：key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutList:{列表当前索引}”，value为“列表当前索引元素”。
            redisService.set("iicpWeb:" + station3.getParentId() + ":jointGrab:2:jointGrabPutList:" + i, virtualParts.get(i));
        }
        //向redis中存储“联抓工件多次码放信息列表当前索引”：key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutListIndex”，value为0。
        redisService.set("iicpWeb:" + station3.getParentId() + ":jointGrab:2:jointGrabPutListIndex", 0);
        //向redis中存储“联抓工件多次码放次数”：key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutCount”，value为“联抓工件多次码放信息列表”的长度。
        redisService.set("iicpWeb:" + station3.getParentId() + ":jointGrab:2:jointGrabPutCount", PalletPreStackInfoList.size());
        //(9)返回“联抓工件多次码放信息列表”变量中第一个元素。
        return virtualParts.get(0);
    }



    /**
     * 8.2.3.1.3.3.“处理托盘预码放和更换信息”方法
     * ReturnOGMPPartService中业务处理方法名：
     * 方法名称：prePalletizeAndChangePallet
     * 入参字段描述如下：
     * String stationNo2 二级工位实体
     * String stationNo3 三级工位实体
     * String taskGroupNo 任务组编号
     * VirtualPart virtualPart 虚拟工件Bean
     * String requestId 请求报文ID
     * 返回值：无
     */
    public void prePalletizeAndChangePallet(Station stationNo2, Station stationNo3, String taskGroupNo,
                                            VirtualPart virtualPart, String requestId) {
        //(1)从redis中获取“托盘预码放处理信息Bean列表”变量：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{入参“三级工位实体”的“工位编号”}:prePalletizedInfos”。
        //(1)从redis中获取"托盘预码放处理信息Bean列表"变量
        String redisKey = "iicpWeb:" + stationNo2.getId() + ":jointGrab:2:" + stationNo3.getId() + ":prePalletizedInfos";
        Object object = redisService.get(redisKey);

        List<PalletPreStackInfo> palletPreStackInfoList = new ArrayList<>();

        // 添加空值检查和类型检查
        if (object != null) {
            try {
                String json2 = JSONUtil.getJson2(object);
                // 检查是否为有效的JSON数组格式
                if (json2 != null && json2.trim().startsWith("[") && json2.trim().endsWith("]")) {
                    palletPreStackInfoList = JSON.parseArray(json2, PalletPreStackInfo.class);
                } else if (json2 != null && !json2.trim().isEmpty()) {
                    // 如果是单个对象，尝试转换为单元素列表
                    PalletPreStackInfo info = JSON.parseObject(json2, PalletPreStackInfo.class);
                    if (info != null) {
                        palletPreStackInfoList.add(info);
                    }
                }
            } catch (Exception e) {
                // 记录异常但不中断流程
                log.warn("Failed to parse palletPreStackInfoList from redis, key: {}, value: {}", redisKey, object, e);
            }
        }

        //(2)从redis中获取“联抓工件多次码放信息列表当前索引”变量，
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutListIndex”。
        String redisKey2 = "iicpWeb:" + stationNo2.getId() + ":jointGrab:2:jointGrabPutListIndex";
        //如果没取到，将“联抓工件多次码放信息列表当前索引”变量值设为0。
        int jointGrabPutListIndex = redisService.get(redisKey2) == null ? 0 : StringUtils.getIntegerValue(redisService.get(redisKey2));
        //(3)如果“托盘预码放处理信息Bean列表”为空，结束处理。
        if (palletPreStackInfoList == null || palletPreStackInfoList.size() == 0) {
            return;
        }
        //(4)遍历“托盘预码放处理信息Bean列表”，对于每一个“托盘预码放处理信息Bean对象”，执行以下逻辑：
        for (int i = 0; i < palletPreStackInfoList.size(); i++) {
            PalletPreStackInfo palletPreStackInfo = palletPreStackInfoList.get(i);
            String partFlow = palletPreStackInfo.getPartFlow();

            //①　如果当前记录的“对应虚拟工件Bean列表索引”与“联抓工件多次码放信息列表当前索引”变量值不同，则跳过当前记录继续下一个循环。
            if (palletPreStackInfo.getVirtualPartIndex() != jointGrabPutListIndex) {
                continue;
            }
            //②　更新托盘预码放信息。如果当前记录的“处理方式”为“1更新托盘预码放信息”，执行以下逻辑：
            if (palletPreStackInfo.getHandleType() == 1) {
                //A.调用“预码放工件到托盘”公共方法（见文档《项目模块设计说明书(托盘处理)》）。入参从当前记录的属性获取。
                palletCommonService.prePalletizePart(palletPreStackInfo.getPalletNo(), palletPreStackInfo.getPartPositionNo(),
                        virtualPart.getPartList().size(), virtualPart.getVirtualPartHeight(), virtualPart.getVirtualPartWeight(),
                        palletPreStackInfo.getIsPreFull(),partFlow);
                //B.更新“托盘预分配工件实时表”，
                // 设置“分拣状态”为“2分拣中”、“请求报文ID”为入参“请求报文ID”。更新条件：“任务组编号”为入参“任务组编号”、“联抓编号”为当前记录的“联抓编号”。
//            List<Object[]> partList = virtualPart.getPartList();
//            for(Object[] o : partList){
//                String task_no = StringUtils.getStringValue(o[2]);
//                int sort_no = StringUtils.getIntegerValue(o[2]);
//                String saveRequestId = task_no+"_"+sort_no;
//                String sql = "update pallet_pre_allocate_part_realtimes set status = 2  , request_id = '" + saveRequestId
//                        + "',stack_station='"+stationNo3.getStationNo()+"' where task_no = '" + task_no
//                        + "' and sort_number = " + sort_no + "";
//                palletPreAllocatePartRealtimesService.execteSql(sql, null);
//            }
                String sql = "update pallet_pre_allocate_part_realtimes set status = 2  , request_id = CONCAT(task_no, '_', sort_number) ,stack_station='" +stationNo3.getStationNo()+
                        "' where task_group_no = '" + taskGroupNo + "' and joint_grab_no = '" + palletPreStackInfo.getJointGrabNo() + "'";
                palletPreAllocatePartRealtimesService.execteSql(sql, null);
            }
            //③　立即更换托盘。如果当前记录的“处理方式”为“2立即更换托盘”，
            if (palletPreStackInfo.getHandleType() == 2) {
                // 调用“插入托盘待更换表”公共方法，方法入参说明如下：
                //拉走托盘位置ID：当前记录的“托盘位置编号”属性值
                //需拉回托盘的工件型号：空
                //destination 目的地：空
                //三级工位实体：入参“三级工位实体”
                //是否拉回托盘：true
                //触发时机：0
                // changePalletService.changePallet(palletPreStackInfo.getPalletPositionNo(), null, stationNo3.getStationNoL1(), stationNo3, true, "0");
                palletCommonService.startToChangePallet(palletPreStackInfo.getPalletPositionNo(),"",stationNo3);
            }
        }
    }

    /**
     * 8.2.3.1.3.4.“设置同时抓取多次码放工件信息Bean”的属性方法
     * ReturnOGMPPartService中业务处理方法名：
     * 方法名称：setOGMPPartInfo
     * 入参字段描述如下：
     * JsonObject suckerJointGrapPartInfo 端拾器联抓工件信息
     * Map<String，Object> planedJointGrapPartPutInfo 联抓工件本次码放信息
     * OGMPPartInfo partInfo同时抓取多次码放工件信息Bean
     * 返回值：无
     */
    public void setOGMPPartInfo(Station stationNo2, Station stationNo3, JSONObject suckerJointGrapPartInfo, VirtualPart virtualPart, OGMPPartInfo partInfo) {
        //（一）获取“生产任务编号”、“套料图型号”、“工件序号”
        //(1)获取本次联抓“真实工件列表”。从入参“联抓工件本次码放信息”（虚拟工件Bean）中获取“真实工件列表”属性值。
        List<Object[]> realPartList = virtualPart.getPartList();
        //(2)获取“生产任务编号”变量：从“真实工件列表”第一条记录的第一个数组元素获取“生产任务编号”。
        String taskNo = (String) realPartList.get(0)[0];
        //(3)获取“套料图型号”变量：从“真实工件列表”第一条记录的第二个数组元素获取“套料图型号”。
        String casingModel = (String) realPartList.get(0)[1];
        //(4)获取“工件序号”变量：从“真实工件列表”第一条记录的第三个数组元素获取“工件序号”。
        int innerSortNumber = (int) realPartList.get(0)[2];
        //（二）设置“联抓编号、内部任务编号、内部套料图型号、内部工件序号、基于视觉基准点的包围多张钢板范围的横向长度、基于视觉基准点的包围多张钢板范围的纵向长度”。
        //(1)设置“联抓编号”：将入参“同时抓取多次码放工件信息Bean”的“联抓编号”设置为入参“联抓工件本次码放信息”中“联抓编号”属性值。
        partInfo.setJointGrabNo(suckerJointGrapPartInfo.getString("joint_grab_no"));
        //(2)设置“任务编号”：将入参“同时抓取多次码放工件信息Bean”的“内部任务编号”设置为“生产任务编号”变量。
        partInfo.setInnerTaskNo(taskNo);
        //(3)设置“套料图型号”：将入参“同时抓取多次码放工件信息Bean”的“内部套料图型号”设置为“套料图型号”变量。
        partInfo.setInnerCasingModel(casingModel);
        //(4)设置“工件序号”：将入参“同时抓取多次码放工件信息Bean”的“内部工件序号”设置为“工件序号”变量。
        partInfo.setInnerSortNumber(innerSortNumber);
        //(5)设置“真实工件列表”：将入参“同时抓取多次码放工件信息Bean”的“真实工件列表”设置为“真实工件列表”变量。
        partInfo.setPartList(realPartList);
        //(5)设置“基于视觉基准点的包围多张钢板范围的横向长度”：将“同时抓取多次码放工件信息Bean”的“基于视觉基准点的包围多张钢板范围的横向长度”设置为入参“端拾器联抓工件信息”中“钢板信息”的“基于视觉基准点的包围多张钢板范围的横向长度”。
        partInfo.setSteelWidth(suckerJointGrapPartInfo.getJSONObject("steel").getDouble("steel_width_mm"));
        //(6)设置“基于视觉基准点的包围多张钢板范围的纵向长度”：将“同时抓取多次码放工件信息Bean”的“基于视觉基准点的包围多张钢板范围的纵向长度”设置为入参“端拾器联抓工件信息”中“钢板信息”的“基于视觉基准点的包围多张钢板范围的纵向长度”。
        partInfo.setSteelHeight(suckerJointGrapPartInfo.getJSONObject("steel").getDouble("steel_height_mm"));

        //（三）设置“端拾器信息”
        //①　定义并获取“吸柱通电HEX值”变量。
        String suckerHex = null;
        //A.取得“端拾器可抓取的工件信息列表”变量。从入参“端拾器联抓工件信息”中获取“端拾器可抓取的工件信息列表”。
        JSONArray suckerPartList = suckerJointGrapPartInfo.getJSONArray("parts");
        //B.遍历“真实工件列表”变量，对于每一个“真实工件”执行以下逻辑：
        for (int i = 0; i < realPartList.size(); i++) {
            Object[] realPart = realPartList.get(i);
            //遍历入参“端拾器联抓工件信息”的“端拾器可抓取的工件信息列表”属性值，
            String taskNoT = (String) realPart[0];
            Integer sortNoT = (Integer) realPart[2];

            for (int j = 0; j < suckerPartList.size(); j++) {
                JSONObject suckerPartListJSONObject = suckerPartList.getJSONObject(j);
                JSONObject sucker_grab_info = suckerPartListJSONObject.getJSONObject("sucker_grab_info");
                String task_no = suckerPartListJSONObject.getString("task_no");
                JSONObject part_info = suckerPartListJSONObject.getJSONObject("part_info");
                Integer sort_no = part_info.getInteger("sort_no");
                // 如果当前“端拾器可抓取的工件信息”中“任务编号”和“工件序号”与“真实工件”对应属性值相同，则：
                if (task_no.equals(taskNoT) && sort_no.equals(sortNoT)) {
                    // a. 如果"吸柱通电HEX值"变量为null或空，则赋值为"端拾器可抓取的工件信息"的"抓取当前工件的吸柱通电情况HEX格式表示值"属性值。
                    if (StringUtils.isEmpty(suckerHex)) {
                        if (sucker_grab_info != null) {
                            suckerHex = sucker_grab_info.getString("cylinder_hex_values");
                        }
                    } else {
                        // b. 如果"吸柱通电HEEX值"变量不为null，
                        // 则将"端拾器可抓取的工件信息"的
                        // "抓取当前工件的吸柱通电情况HEX格式表示值"属性值与"吸柱通电HEX值"变量做"或运算"，
                        // 然后赋值给"吸柱通电HEX值"变量。
                        try {
                            if (sucker_grab_info != null) {
                                String cylinderHex = sucker_grab_info.getString("cylinder_hex_values");
                                if (!StringUtils.isEmpty(cylinderHex)) {
                                    // 确保两个hex字符串都有效且长度一致
                                    suckerHex = performHexOrOperation(suckerHex, cylinderHex);
                                }
                            }
                        } catch (NumberFormatException e) {
                            throw new NumberFormatException("HEX格式转换异常");
                            // 可以选择保留原值或抛出异常，根据业务需求决定
                        }
                    }

                }

            }
        }
        //②　给入参“同时抓取多次码放工件信息Bean”的“磁吸信息（LinkedHashMap<String,Object> sucker）”添加以下属性：
        /**
         * left_right	Int	是	左/右侧桁架端拾器,1左侧端拾器，2右侧端拾器，3中间端拾器
         * sucker_id	int	否	端拾器ID 取自sizeType字段
         * sucker_no	String	是	吸盘编号，用于调试
         * slide_no	Int	是	吸盘片编号，用于调试
         * grab_steel_x_px	Double	是	基于钢板原点的抓取点位置X坐标像素值
         * grab_steel_x_mm	Double	是	基于钢板原点的抓取点位置X坐标毫米值
         * grab_steel_y_px	Double	是	基于钢板原点的抓取点位置Y坐标像素值
         * grab_steel_y_mm	Double	是	基于钢板原点的抓取点位置Y坐标毫米值
         * grab_x_px	Double	是	基于钢板工件左上角的抓取点位置X坐标像素值
         * grab_x_mm	Double	是	基于钢板工件左上角的抓取点位置X坐标毫米值
         * grab_y_px	Double	是	基于钢板工件左上角的抓取点位置Y坐标像素值
         * grab_y_mm	Double	是	基于钢板工件左上角的抓取点位置Y坐标毫米值
         * magnetic_tool_type	Double	是	端拾器类型，用于调试
         * grab_height	Double	是	抓取工件前端拾器相对于钢板底部的高度，即工件的厚度mm值
         * grab_rotation_angle	Double	是	抓取工件前端拾器旋转角度。顺时针角度为正数，逆时针角度为负数，与钢板平行为0°
         * put_x_mm	Double	是	基于标准工件左上角的放置点位置X坐标毫米值 对于分拣到传送带时使用此放置属性（从套料图端拾器中获取）
         * put_y_mm	Double	是	基于标准工件左上角的放置点位置Y坐标毫米值 对于分拣到传送带时使用此放置属性（从套料图端拾器中获取）
         * put_rotation_angle	Double	是	放置工件时的旋转角度（从套料图端拾器中获取）
         * screw_config	Int	是	丝杠长度
         * cylinder_config	Array	是	吸柱通电情况，具体数据格式见表后“吸柱通电情况（cylinder_config）属性数据格式说明” 该字段仅支持最多256个吸柱通电情况，新项目不再建议使用，可兼容旧项目
         * cylinder_hex_values	String(1~254)	是	吸柱通电情况HEX格式表示值，具体数据格式见表后“吸柱通电情况HEX格式表示值数据格式说明” 该字段最大254个字符，可支持最多1016个吸柱通电情况，新项目使用该字段
         * magnetic_force_grade	Int	是	吸力挡位。共5档1~5，1最小，5最大。
         */
        LinkedHashMap<String, Object> sucker = new LinkedHashMap<>();
        //“左/右侧桁架端拾器”：1
        sucker.put("left_right", 1);
        //“端拾器ID”：0
        sucker.put("sucker_id", 0);
        //“吸盘编号”：空字符串。
        sucker.put("sucker_no", "");
        //“吸盘片编号”：空字符串。
        sucker.put("slide_no", "");
        //“基于钢板原点的抓取点位置X坐标像素值”：0。
        sucker.put("grab_steel_x_px", 0);
        //“基于钢板原点的抓取点位置X坐标毫米值”；入参“联抓工件本次码放信息”的“基于视觉基准点的抓取点位置x坐标”
        sucker.put("grab_steel_x_mm", virtualPart.getGrabSteelX());
        //“基于钢板原点的抓取点位置Y坐标像素值”；0。
        sucker.put("grab_steel_y_px", 0);
        //“基于钢板原点的抓取点位置Y坐标毫米值”；入参“联抓工件本次码放信息”的“基于视觉基准点的抓取点位置y坐标”。
        sucker.put("grab_steel_y_mm", virtualPart.getGrabSteelY());
        //“基于钢板工件左上角的抓取点位置X坐标像素值”；0。
        sucker.put("grab_x_px", 0);
        //“基于钢板工件左上角的抓取点位置X坐标毫米值”；0。
        sucker.put("grab_x_mm", 0);
        //“基于钢板工件左上角的抓取点位置Y坐标像素值”；0。
        sucker.put("grab_y_px", 0);
        //“基于钢板工件左上角的抓取点位置Y坐标毫米值”；0。
        sucker.put("grab_y_mm", 0);
        //“端拾器类型”：0。
        sucker.put("magnetic_tool_type", 0);
        //“抓取工件前端拾器相对于钢板底部的高度”：入参“联抓工件本次码放信息”的“抓取工件前端拾器相对于钢板底部的高度”。
        sucker.put("grab_height", virtualPart.getGrabHeight());
        //“抓取工件前端拾器旋转角度”：入参“联抓工件本次码放信息”的“抓取工件前端拾器旋转角度”。
        sucker.put("grab_rotation_angle", virtualPart.getGrabRotationAngle());
        //“基于标准工件左上角的放置点位置X坐标毫米值”：0。
        sucker.put("put_x_mm", 0);
        //“基于标准工件左上角的放置点位置Y坐标毫米值”：0。
        sucker.put("put_y_mm", 0);
        //“放置工件时的旋转角度”：入参“联抓工件本次码放信息”的“放置工件前端拾器旋转角度”。
        sucker.put("put_rotation_angle", virtualPart.getPutRotationAngle());
        //“丝杠长度”：0。
        sucker.put("screw_config", 0);
        //“吸柱通电情况HEX格式表示值”：“吸柱通电HEX值”变量。
        sucker.put("cylinder_hex_values", suckerHex);
        //“吸力挡位”：5。
        sucker.put("magnetic_force_grade", 5);
        partInfo.setSuckers(sucker);
        //（四）设置“托盘信息”
        //给入参“同时抓取多次码放工件信息Bean”的“托盘信息（LinkedHashMap<String,Object> pallet）”添加以下属性：
        LinkedHashMap<String, Object> pallet = new LinkedHashMap<>();
        /**
         * pallet	String	是	托盘位置编号，分拣系统内部托盘位置唯一标识，用于调试，即pallet_position_no
         * pallet_sn	Int	是	托盘顺序号
         * pallet_area_no	String	是	托盘已码放工件记录id
         * is_first_used	Int	是	托盘是否第一次使用，0不是第一次使用，1是第一次使用。如果是虚拟托盘，则该值为0
         * pallet_id	String	是	托盘编号，托盘唯一编号。如果是虚拟托盘，则该值为空，即pallet_no
         * put_rotation_angle	Double	是	放置工件前端拾器旋转角度，保证工件横向放平。顺时针角度为正数，逆时针角度为负数，与托盘平行为0°。
         * put_x_mm_old	Double	是	自动配置端拾器时计算的基于托盘左上角的放置点位置X坐标毫米值，用于调试
         * put_y_mm_old	Double	是	自动配置端拾器时计算的基于托盘左上角的放置点位置Y坐标毫米值，用于调试
         * put_x_mm	Double	是	基于托盘左上角的放置点位置X坐标毫米值
         * put_y_mm	Double	是	基于托盘左上角的放置点位置Y坐标毫米值
         * put_height_mm	Double	是	端拾器放置高度mm值，即当前已码放工件高度再加上一个工件的厚度
         */
        //“托盘编号”：入参“联抓工件本次码放信息”中“托盘编号”属性值。
        pallet.put("pallet_id", virtualPart.getPalletNo());
        //“托盘是否第一次使用”：入参“联抓工件本次码放信息”中“托盘是否第一次使用”属性值。
        pallet.put("is_first_used", virtualPart.getIsFirstUsed());
        //“托盘位置编号”：入参“联抓工件本次码放信息”中“托盘位置编号”属性值。
        pallet.put("pallet", virtualPart.getPalletPositionNo());
        //“托盘顺序号”：入参“联抓工件本次码放信息”中“托盘顺序号”属性值。
        pallet.put("pallet_sn", virtualPart.getPalletShortName());
        //“托盘已码放工件记录id”：入参“联抓工件本次码放信息”中“托盘已码放工件记录ID”属性值。
        pallet.put("pallet_area_no", virtualPart.getPalletPostStackPartId());
        pallet.put("palletPostStackPartId", virtualPart.getPalletPostStackPartId());
        //“放置工件前端拾器旋转角度”：入参“联抓工件本次码放信息”中“端拾器放置工件端拾器旋转角度”属性值。
        pallet.put("put_rotation_angle", virtualPart.getPutRotationAngle());
        //“自动配置端拾器时计算的基于托盘左上角的放置点位置X坐标毫米值”：0。
        pallet.put("put_x_mm_old", 0);
        //“自动配置端拾器时计算的基于托盘左上角的放置点位置Y坐标毫米值”：0。
        pallet.put("put_y_mm_old", 0);
        //“基于托盘左上角的放置点位置X坐标毫米值”：入参“联抓工件本次码放信息”中“基于托盘左上角的放置点位置X坐标毫米值”属性值。
        pallet.put("put_x_mm", virtualPart.getPutX());
        //“基于托盘左上角的放置点位置Y坐标毫米值”：入参“联抓工件本次码放信息”中“基于托盘左上角的放置点位置Y坐标毫米值”属性值。
        pallet.put("put_y_mm", virtualPart.getPutY());
        //“端拾器放置高度mm值”：入参“联抓工件本次码放信息”中“端拾器放置高度”属性值。
        pallet.put("put_height_mm", virtualPart.getPutHeight());
        partInfo.setPallet(pallet);
        //（五）设置“是否最后未分拣工件”
        //(1)将“同时抓取多次码放工件信息Bean”的“是否最后未分拣工件”属性值设置为1 （是最后未分拣工件）。
        partInfo.setIsLastPart(1);
        //(2)从“托盘预分配工件实时表”查询1条数据，查询条件：“机器人/桁架分拣工位编号”为入参的“三级工位编号”，“分拣状态”为“0 未分拣”。
        //如果查询结果列表长度大于0，将“同时抓取多次码放工件信息Bean”的“是否最后未分拣工件”属性值设置为0 （不是最后未分拣工件）。
        String sql = "select * from pallet_pre_allocate_part_realtimes where sort_station = '" + stationNo3.getStationNo() + "' and status = 0";
        List<Map<String, Object>> listBySql = palletPreAllocatePartRealtimesService.findListBySql(sql, null);
        if (listBySql.size() > 0) {
            partInfo.setIsLastPart(0);
        }

        //（六）设置“是否等待抓取下一个工件”
        //(1)从redis中获取“联抓工件多次码放信息列表当前索引”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutListIndex”。
        String key = "iicpWeb:" + stationNo2.getId() + ":jointGrab:2:jointGrabPutListIndex";
        Object jointGrabPutListIndexObject = redisService.get(key);
        Integer jointGrabPutListIndex = jointGrabPutListIndexObject == null ? -1 : StringUtils.getIntegerValue(jointGrabPutListIndexObject);
        //(2)从redis中获取“联抓工件多次码放次数”：key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutCount”。
        String key2 = "iicpWeb:" + stationNo2.getId() + ":jointGrab:2:jointGrabPutCount";
        Object jointGrabPutCountObject = redisService.get(key2);
        Integer jointGrabPutCount = jointGrabPutCountObject == null ? -1 : StringUtils.getIntegerValue(jointGrabPutCountObject) ;
        //(3)如果“联抓工件多次码放信息列表当前索引”与“联抓工件多次码放次数-1”相等，
        // 则将“同时抓取多次码放工件信息Bean”的“是否等待抓取下一个工件”属性值设置为0 （不等待，立即码放当前工件），否则设置为1（等待抓取下一个工件）。
        partInfo.setWaitNext(Objects.equals(jointGrabPutListIndex, jointGrabPutCount-1) ? 0 : 1);

        //(4)　更新“联抓工件多次码放信息列表当前索引”。
        // 向redis缓存中存储“联抓工件多次码放信息列表当前索引”：
        // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutListIndex”，value为（“联抓工件多次码放信息列表当前索引”变量 + 1）。
        redisService.set("iicpWeb:" + stationNo2.getId() + ":jointGrab:2:jointGrabPutListIndex", jointGrabPutListIndex + 1);



    }
    /**
     * 执行两个十六进制字符串之间的OR运算
     *
     * @param hex1 第一个HEX字符串
     * @param hex2 第二个HEX字符串
     * @return 运算结果的HEX字符串
     */
    private String performHexOrOperation(String hex1, String hex2) {
        // 参数校验
        if (hex1 == null || hex2 == null) {
            throw new IllegalArgumentException("输入参数不能为null");
        }

        // 去除可能的前缀并转换为大写
        hex1 = hex1.replace("0x", "").replace("0X", "").toUpperCase();
        hex2 = hex2.replace("0x", "").replace("0X", "").toUpperCase();

        // 空字符串检查
        if (hex1.isEmpty() || hex2.isEmpty()) {
            throw new IllegalArgumentException("输入的十六进制字符串不能为空");
        }

//        try {
//            // 验证是否为有效的十六进制字符串
//            Long.parseLong(hex1, 16);
//            Long.parseLong(hex2, 16);
//        } catch (NumberFormatException e) {
//            throw new IllegalArgumentException("输入的字符串不是有效的十六进制格式");
//        }

        // 计算较长字符串的长度，用于补齐
        int maxLength = Math.max(hex1.length(), hex2.length());

        // 补齐较短的字符串，使其长度一致
        while (hex1.length() < maxLength) {
            hex1 = "0" + hex1;
        }
        while (hex2.length() < maxLength) {
            hex2 = "0" + hex2;
        }

        StringBuilder result = new StringBuilder();

        // 逐位进行OR运算
        for (int i = 0; i < maxLength; i++) {
            char char1 = hex1.charAt(i);
            char char2 = hex2.charAt(i);

            int digit1 = Character.digit(char1, 16);
            int digit2 = Character.digit(char2, 16);

            int orResult = digit1 | digit2;
            result.append(Integer.toHexString(orResult).toUpperCase());
        }

        return result.toString();
    }




}
