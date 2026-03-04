package com.tjpd.sortingMatching.ccs.pallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.palletPosition.domain.PalletPosition;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.changePallet.ChangePalletService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import com.tjpd.sortingMatching.palletPostStackPart.service.PalletPostStackPartService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.palletPreStackPart.domain.PalletPreStackPart;
import com.tjpd.sortingMatching.palletPreStackPart.service.PalletPreStackPartService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.FinishSortingVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnOGMPPartService;
import com.tjpd.sortingMatching.vision.returnPart.ogmp.PalletPreStackInfo;
import com.tjpd.sortingMatching.vision.returnPart.ogmp.VirtualPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class PalletCommonService {
    private final static Logger log = LoggerFactory.getLogger(ReturnOGMPPartService.class);
    private final LogService logService = new LogService();

    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletPreStackPartService palletPreStackPartService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private ChangePalletService changePalletService;
    @Autowired
    private ReceiveTaskService receiveTaskService;

    /**
     * 1.创建托盘工件摞
     *
     * @param palletBasicId     托盘基础信息表id
     * @param areaNo            区域编号
     * @param partPositionNo    工件位置号
     * @param firstGridRow      工件第一个网格行号
     * @param firstGridColumn   工件第一个网格列号
     * @param partModel         工件型号
     * @param placeAngle        放置工件角度
     * @param palletLength      托盘长度
     * @param palletWidth       托盘宽度
     * @param areaRows          工件水平方向跨区域数
     * @param areaCols          工件垂直方向跨区域数
     * @param isOverRow         工件是否横向超出
     * @param isOverCol         工件是否纵向超出
     * @param firstGridX        工件第一个网格左上角X坐标
     * @param firstGridY        工件第一个网格左上角Y坐标
     * @param leftTopX          工件左上角X坐标
     * @param leftTopY          工件左上角Y坐标
     * @param putX              工件放置点X坐标
     * @param putY              工件放置点Y坐标
     * @param putRotationAngle  放置工件端拾器旋转角度
     * @param putX2             工件放置点X坐标2
     * @param putY2             工件放置点Y坐标2
     * @param putRotationAngle2 放置工件端拾器旋转角度2
     * @param thickness         单个工件厚度
     * @param weight            单个工件重量
     * @return
     */
    public PalletPostStackPart createPalletPartPile(String palletBasicId, String areaNo, int partPositionNo, int firstGridRow, int firstGridColumn, String partModel,
                                                    double placeAngle, double palletLength, double palletWidth, int areaRows, int areaCols, int isOverRow, int isOverCol,
                                                    double firstGridX, double firstGridY, double leftTopX, double leftTopY, double putX, double putY, double putRotationAngle,
                                                    double putX2, double putY2, double putRotationAngle2, double thickness, double weight) {

        //(1)组织“托盘预码放工件信息实体”和“托盘已码放工件信息实体”，并添加到数据库中。属性说明：
        //ID：两个实体的ID要一致
        // 托盘基础信息表id：入参中相应数据
        // 区域编号：入参中相应数据
        // 工件位置号：入参中相应数据
        // 工件第一个网格行号：入参中相应数据
        // 工件第一个网格列号：入参中相应数据
        // 工件型号：入参中相应数据
        // 放置工件角度：入参中相应数据
        // 托盘长度：入参中相应数据
        // 托盘宽度：入参中相应数据
        // 工件水平方向跨区域数：入参中相应数据
        // 工件垂直方向跨区域数：入参中相应数据
        // 工件是否横向超出：入参中相应数据
        // 工件是否纵向超出：入参中相应数据
        // 工件第一个网格左上角X坐标：入参中相应数据
        // 工件第一个网格左上角Y坐标：入参中相应数据
        // 工件左上角X坐标：入参中相应数据
        // 工件左上角Y坐标：入参中相应数据
        // 工件放置点X坐标：入参中相应数据
        // 工件放置点Y坐标：入参中相应数据
        // 放置工件端拾器旋转角度：入参中相应数据
        // 工件放置点X坐标2：入参中相应数据
        // 工件放置点Y坐标2：入参中相应数据
        // 放置工件端拾器旋转角度2：入参中相应数据
        // 单个工件厚度：入参中相应数据
        // 单个工件重量：入参中相应数据
        // 工件放置高度：0
        // 已码放工件数量：0
        // 已码放工件高度：0
        // 预码放工件数量：0
        // 预码放工件高度：0
        // 预码放开始时间：空
        // 预码放结束时间：空
        // 已码放开始时间：空
        // 已码放结束时间：空
        // 码放状态：0未码放
        // 是否预码满：0否
        // 是否已码满：0否
        String uuid = UUIDGenerator.getUUID();

        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        palletPostStackPart.setId(uuid);
        palletPostStackPart.setPallet_basic_id(palletBasicId);
        palletPostStackPart.setArea_no(areaNo);
        palletPostStackPart.setPart_position_no(partPositionNo);
        palletPostStackPart.setFirst_grid_row(firstGridRow);
        palletPostStackPart.setFirst_grid_column(firstGridColumn);
        palletPostStackPart.setPart_model(partModel);
        palletPostStackPart.setPlace_angle(placeAngle);
        palletPostStackPart.setThickness(thickness);
        palletPostStackPart.setWeight(weight);
        palletPostStackPart.setPalletized_qty(0);
        palletPostStackPart.setPalletized_height(0.0);
        palletPostStackPart.setPre_palletized_qty(0);
        palletPostStackPart.setPre_palletized_height(0.0);
        // palletPostStackPart.setPre_start_time();
        // palletPostStackPart.setPre_end_time();
        // palletPostStackPart.setPalletized_start_time();
        // palletPostStackPart.setPalletized_end_time();
        palletPostStackPart.setStatus(0);
        palletPostStackPart.setIs_pre_full(0);
        palletPostStackPart.setIs_full(0);
        palletPostStackPartService.save(palletPostStackPart);

        PalletPreStackPart palletPreStackPart = new PalletPreStackPart();
        palletPreStackPart.setId(uuid);
        palletPreStackPart.setPallet_basic_id(palletBasicId);
        palletPreStackPart.setArea_no(areaNo);
        palletPreStackPart.setPart_position_no(partPositionNo);
        palletPreStackPart.setFirst_grid_row(firstGridRow);
        palletPreStackPart.setFirst_grid_column(firstGridColumn);
        palletPreStackPart.setPart_model(partModel);
        palletPreStackPart.setPlace_angle(placeAngle);
        palletPreStackPart.setPallet_length(palletLength);
        palletPreStackPart.setPallet_width(palletWidth);
        palletPreStackPart.setArea_rows(areaRows);
        palletPreStackPart.setArea_cols(areaCols);
        palletPreStackPart.setIs_over_row(isOverRow);
        palletPreStackPart.setIs_over_col(isOverCol);
        palletPreStackPart.setFirst_grid_x(firstGridX);
        palletPreStackPart.setFirst_grid_y(firstGridY);
        palletPreStackPart.setLeft_top_x(leftTopX);
        palletPreStackPart.setLeft_top_y(leftTopY);
        palletPreStackPart.setPut_x(putX);
        palletPreStackPart.setPut_y(putY);
        palletPreStackPart.setPut_rotation_angle(putRotationAngle);
        palletPreStackPart.setPut_x2(putX2);
        palletPreStackPart.setPut_y2(putY2);
        palletPreStackPart.setPut_rotation_angle2(putRotationAngle2);
        palletPreStackPart.setPut_height(0.0);
        palletPreStackPartService.save(palletPreStackPart);

        //(2)返回“托盘已码放工件实体”。
        return palletPostStackPart;
    }


    /**
     * 按托盘回退工件
     *
     * @param palletPositionNo 托盘位置编号
     * @param stations3        三级工位实体
     */
    public void rollbackPartByPallet(String palletPositionNo, Station stations3) {
        int sortingStrategy = stations3.getSortingStrategy();//分拣策略


        //1)如果入参“三级工位实体”的“分拣策略”为“12 联抓多工件多次抓取多次码放”，则执行以下逻辑：
        if (sortingStrategy == 12) {
            //更新“托盘预分配工件实时表”的“分配码盘机器人”为空字符、“分配托盘位置编号”为空字符、“分配托盘id”为空字符、“托盘预码放工件信息表ID”为空字符、
            // “分配状态”为0，“中控托盘编号”为空字符，“联抓编号”为空字符，更新条件：“分配托盘位置编号”为入参的“托盘位置编号”，“分拣状态”为“0 未分拣”，“分配状态”为“1 已分配”。
            palletPreAllocatePartRealtimesService.updatePalletAndStatus(palletPositionNo);
        }

        //如果入参“三级工位实体”的“分拣策略”为“13 联抓多工件同时抓取多次码放”，则执行以下逻辑：
        if (sortingStrategy == 13) {
            //(1)回退“托盘预分配工件实时表”已分配托盘工件信息。
            //更新“托盘预分配工件实时表”的“分配托盘位置编号”、“分配托盘id”、“托盘预码放工件信息表ID”、“分配状态”、“码盘工位码盘状态”，更新条件：“分配托盘位置编号”为入参的“托盘位置编号”。
            palletPreAllocatePartRealtimesService.updateDataByPalletPositionNo(palletPositionNo);

            //(2)回退redis中已分配工件的托盘信息。
            //1)创建“联抓工件多次码放次数”，初始值为从Redis获取“联抓工件多次码放次数”。
            // key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutCount”。
            int jointGrabPutCount = 0;
            Object obj1 = redisService.get("iicpWeb:" + stations3.getParentId() + ":jointGrab:2:jointGrabPutCount");
            if (null != obj1) {
                jointGrabPutCount = StringUtils.getIntegerValue(obj1);
            }

            //2)创建“删除虚拟工件数量”，初始值为0。
            int delVirtualPartCount = 0;

            //3)创建“虚拟工件新索引数组”int[“联抓工件多次码放次数”]。
            int[] virtualPartIndexArray = new int[jointGrabPutCount];

            //4)从redis中“联抓工件多次码放信息列表当前索引”。key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:jointGrab:2:jointGrabPutListIndex”。
            int jointGrabPutListIndex = 0;
            Object obj = redisService.get("iicpWeb:" + stations3.getParentId() + ":jointGrab:2:jointGrabPutListIndex");
            if (null != obj) {
                jointGrabPutListIndex = StringUtils.getIntegerValue(obj);
            }


            //4)循环从“联抓工件多次码放信息列表当前索引”到“联抓工件多次码放次数” - 1）：
            for (int i = jointGrabPutListIndex; i <= jointGrabPutCount - 1; i++) {
                VirtualPart virtualPart = null;
                //①　获取当前记录的托盘编号。从redis缓存中获取当前索引的“联抓工件本次码放信息”，提取“托盘位置编号”。key为“iicpWeb:{入参“二级工位实体”的“工位编号”}
                // :jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:jointGrabPutList:{联抓工件多次码放信息列表当前索引}”。
                Object object = redisService.get("iicpWeb:" + stations3.getParentId() + ":jointGrab:2:jointGrabPutList:" + jointGrabPutListIndex);
                if (null == object) continue;

                virtualPart = JSONObject.parseObject(JSON.toJSONString(object), VirtualPart.class);
                String pallet = virtualPart.getPalletPositionNo();

                //②　如果“联抓工件本次码放信息”中“托盘位置编号”为入参的“托盘位置编号”，则“删除虚拟工件数量”自增1。
                if (palletPositionNo.equals(pallet)) {
                    delVirtualPartCount++;
                }

                //③　设置“虚拟工件新索引数组”当前索引位置的值为当前索引减去“删除虚拟工件数量”。
                virtualPartIndexArray[i] = i - delVirtualPartCount;

                //④　如果“联抓工件本次码放信息”中“托盘位置编号”为入参的“托盘位置编号”，则结束当前循环处理，继续下一循环处理。
                if (palletPositionNo.equals(pallet)) continue;

                //⑤　如果“删除虚拟工件数量”大于0，则更新Redis Key 新索引位置的值为当前的“联抓工件本次码放信息”。
                if (delVirtualPartCount > 0) {
                    redisService.set("iicpWeb:" + stations3.getParentId() + ":jointGrab:2:jointGrabPutList:" + virtualPartIndexArray[i], virtualPart);
                }
            }

            //6)如果“删除虚拟工件数量”大于0，更新Redis中的“联抓工件多次码放次数”为“联抓工件多次码放次数”-“删除虚拟工件数量”。
            if (delVirtualPartCount > 0) {
                redisService.set("iicpWeb:" + stations3.getParentId() + ":jointGrab:2:jointGrabPutCount", jointGrabPutCount - delVirtualPartCount);
            }

            //7)如果“删除虚拟工件数量”大于0，从Redis获取“托盘预码放处理信息Bean列表”变量，key为“iicpWeb:{入参“二级工位实体”的“工位编号”}:
            // jointGrab:{抓取码放类型“2：多工件同时抓取多次码放”}:{入参“三级工位实体”的“工位编号”}:prePalletizedInfos”。
            // 遍历“托盘预码放处理信息Bean列表”，对于每条托盘预码放处理信息Bean执行以下处理：
            if (delVirtualPartCount > 0) {
                String redisKey = "iicpWeb:" + stations3.getParentId() + ":jointGrab:2:" + stations3.getId() + ":prePalletizedInfos";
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

                for (PalletPreStackInfo palletPreStackInfo : palletPreStackInfoList) {
                    int virtualPartIndex = palletPreStackInfo.getVirtualPartIndex();//对应虚拟工件Bean列表索引
                    String pallet = palletPreStackInfo.getPalletPositionNo();

                    //①　如果当前“托盘预码放处理信息Bean”中虚拟工件索引小于“联抓工件多次码放信息列表当前索引”，则continue。
                    if (virtualPartIndex < jointGrabPutListIndex) continue;

                    //②　如果当前“托盘预码放处理信息Bean”中托盘编号为当前托盘，则设置当前“托盘预码放处理信息Bean”中虚拟工件索引为-1，continue。
                    if (pallet.equals(palletPositionNo)) {
                        palletPreStackInfo.setVirtualPartIndex(-1);
                        continue;
                    }

                    //③　获取“虚拟工件新索引”。从“虚拟工件新索引数组”中获取索引为当前“托盘预码放处理信息Bean”中虚拟工件索引的值。
                    int virtualPartNewIndex = virtualPartIndexArray[virtualPartIndex];

                    //④　设置当前“托盘预码放处理信息Bean”中虚拟工件索引为“虚拟工件新索引”。
                    palletPreStackInfo.setVirtualPartIndex(virtualPartNewIndex);
                }


                redisService.set("iicpWeb:" + stations3.getParentId() + ":jointGrab:2:" + stations3.getId() + ":prePalletizedInfos", palletPreStackInfoList);

            }
        }

        //三、如果入参“三级工位实体”的“分拣策略”为“8 考虑托盘偏载的分拣码盘”，则执行以下逻辑：
        if (sortingStrategy == 8) {
            //(1)获取“需清理缓存的工件列表”。从“托盘预分配工件实时表”查询，查询条件：“分配托盘位置编号”为入参的“托盘位置编号”，“分拣状态”为“0 未分拣”，“分配状态”为“1 已分配”
            List<Map<String,Object>> needClearCachePartList = palletPreAllocatePartRealtimesService.findByPalletAndStatusAndAllocated(palletPositionNo);

            //(2)遍历“需清理缓存的工件列表”，执行以下逻辑：
            for (Map<String, Object> map : needClearCachePartList) {
                String palletPreAllocatePartRealtimesId = StringUtils.getStringValue(map.get("id"));
                String taskNo = StringUtils.getStringValue(map.get("task_no"));
                Integer sortNumber = StringUtils.getIntegerValue(map.get("sort_number"));

                //①　回退“托盘预分配工件实时表”已分配托盘工件信息。
                //更新“托盘预分配工件实时表”的“分配码盘机器人”为空字符、“分配托盘位置编号”为空字符、“分配托盘id”为空字符、
                // “托盘预码放工件信息表ID”为空字符、“分配状态”为0，“中控托盘编号”为空字符，“联抓编号”为空字符，更新条件：“id”为当前工件的“id”。
                palletPreAllocatePartRealtimesService.updateDataById(palletPreAllocatePartRealtimesId);

                //②　回退“托盘预分配工件实时表”已分配托盘工件信息。
                //a.从redis中删除“预码放工件到托盘相关数据”，key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{当前工件的“生产任务编号”}:{当前工件的“工件序号”}:prePalletizeData”
                redisService.del("iicpWeb:" + stations3.getParentId() + ":partialLoad:"+taskNo+":"+sortNumber+":prePalletizeData");

                //b.从redis中删除“returnPart托盘信息”，key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:partialLoad:{当前工件的“生产任务编号”}:{当前工件的“工件序号”}:returnPartPalletData”
                redisService.del("iicpWeb:" + stations3.getParentId() + ":partialLoad:"+taskNo+":"+sortNumber+":returnPartPalletData");
            }
            /**
             * (3)给视觉发送结束信号，清理当前托盘startsorting任务。
             * ①　获取“当前托盘位置对应的startSorting文件名称”。
             * 从redis中获取key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:{入参“三级工位实体”的“工位编号”}:startSortingFile:{入参“托盘位置编号”}”的值。
             */
            String key = "iicpWeb:" + stations3.getParentId() + ":" + stations3.getId() + ":startSortingFile:" + palletPositionNo;
            String StartSoringFileName = StringUtils.getStringValue(redisService.get(key));
            /**
             * ②　获取“生产任务实体”。调用“ReceiveTaskService”的“findByStationNo3AndStatus”。入参为三级工位编号，状态为“1执行中”。
             */
            Tasks tasks = receiveTaskService.findByStationNoAndStatus(stations3.getParentId(), 1);
            if (tasks == null){
                return;
            }
            /**
             * 2)获取“新托盘位置对应的startSorting文件名称”。初始值为空。
             */
            String newStartSoringFileName = "";
            /**
             * ③　如果“当前托盘位置对应的startSorting文件名称”和“生产任务实体”的“钢板就位报文文件名”相同，则执行以下逻辑：
             */
            if (tasks.getStart_soring_filename().equals(StartSoringFileName)) {
                /**
                 * 1)如果“生产任务实体”的“结束任务状态”不为0或者“暂停任务状态”不为0，不发托盘的结束信号，结束处理。
                 */
                if (tasks.getForce_finish_status() != 0 || tasks.getPause_status() != 0) {
                    /**
                     * ⑤　从redis中删除key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:{入参“三级工位实体”的“工位编号”}:startSortingFile:{入参“托盘位置编号”}”的数据。
                     */
                    redisService.del("iicpWeb:" + stations3.getParentId() + ":" + stations3.getId() + ":startSortingFile:" + palletPositionNo);
                    return;
                }
                /**
                 * 获取“未更换托盘的startsorting文件名列表”。从redis中获取所有key前缀为“iicpWeb:{入参“二级工位编号”}:{当前三级工位编号}:startSortingFile:*”的数据。
                 */
                String key2 = "iicpWeb:" + stations3.getParentId() + ":" + stations3.getId() + ":startSortingFile:";
                Set<String> byPrefix = redisService.getByPrefix(key2);
//                List<String> newStartSoringFileNameList = (List<String>) redisService.get(key2);
                /**
                 * 从“未更换托盘的startsorting文件名列表”中取出值不为“当前托盘位置对应的startSorting文件名称”的第一个记录，赋值给“新托盘位置对应的startSorting文件名称”。
                 */
                for (String key3 : byPrefix) {
                    if (!key3.equals(key)) {
                        newStartSoringFileName = StringUtils.getStringValue(redisService.get(key3));
                    }
                }
                /**
                 * 3)如果“新托盘位置对应的startSorting文件名称”不为空，则更新“生产任务表”的“钢板就位报文文件名”为“新托盘位置对应的startSorting文件名称”，更新条件：“生产任务编号”为“生产任务实体”的“ID”。
                 */
                if (!newStartSoringFileName.equals("")) {
                    tasks.setStart_soring_filename(newStartSoringFileName);
                    receiveTaskService.update(tasks);
                }
            }
            /**
             * ④　组织报文， 并给视觉发送结束信号。
             * 1)根据“当前托盘位置对应的startSorting文件名称”，“是否给PLC发送结束信号”为“0不发送”，按照《分拣子系统数据接口（与视觉系统）》的“发送结束分拣钢板信号”接口格式组织报文。
             */
            JSONObject data = new JSONObject();
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("notify_complete", 0);
            jsonObject.put("start_sorting_filename", StartSoringFileName);
            jsonObject.put("sort_success_qty", 0);
            data.put("data", jsonObject);
            data.put("status", 0);
            data.put("message", "OK");

            /**
             * 2)文件夹路径：入参“三级工位实体”的“视觉报文共享文件夹根目录”+入参“三级工位实体”的“三级工位简称。
             */
            String visionShareFolder = stations3.getVisionShareFolder() + stations3.getStationShortName();
            Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
            keyFieldsMap.put("STATION_NO3",stations3.getStationNo()+","+stations3.getStationShortName());
            keyFieldsMap.put("STATION_NO2",stations3.getParentId());
            keyFieldsMap.put("TASK_NO",tasks.getTask_no());
            keyFieldsMap.put("CASING_MODEL", tasks.getCasing_model());
            SimpleDateFormat sdfTemp = new SimpleDateFormat("yyyyMMddHHmmssSSS");
            String finishFileName = sdfTemp.format(new Date()) + "_finishSorting.json";
            keyFieldsMap.put("FILE", finishFileName);
            /**
             * 3)调用发送结束发送器。
             */
            DefaultVisionSenderService.OperationResult isSend = DefaultVisionSenderService.getSender(stations3.getFinishSortingBeanName(), FinishSortingVisionSenderService.class)
                    .send(stations3,visionShareFolder,finishFileName,data,tasks.getTask_no(),keyFieldsMap);
            /**
             * ⑤　从redis中删除key为“iicpWeb:{入参“三级工位实体”的“上级工位编号”}:{入参“三级工位实体”的“工位编号”}:startSortingFile:{入参“托盘位置编号”}”的数据。
             */
            redisService.del("iicpWeb:" + stations3.getParentId() + ":" + stations3.getId() + ":startSortingFile:" + palletPositionNo);
        }
    }


    /**
     * 启动更换托盘（简化参数）
     * @param palletPositionNo        拉走托盘位置编号
     * @param partModel               需拉回托盘的工件型号
     * @param stations3               三级工位实体
     */
    public void startToChangePallet(String palletPositionNo,String partModel,Station stations3){
        //调用“启动更换托盘（最全参数）”。入参“是否拉回托盘”为“true”，入参“拉走托盘目的地”为0。
        startToChangePallet(palletPositionNo,partModel,stations3,true,"0");
    }


    /**
     * 4.2.启动更换托盘（最全参数）
     * @param palletPositionNo    拉走托盘位置编号
     * @param partModel           需拉回托盘的工件型号
     * @param stations3           三级工位实体
     * @param isBackPallet        是否拉回托盘
     * @param destination         拉走托盘目的地 0：立库（默认），1：半托缓冲区
     */
    public void startToChangePallet(String palletPositionNo,String partModel,Station stations3,boolean isBackPallet,String destination){
        String logStationNo = stations3.getStationNoL1();

        PalletPosition palletPosition = palletPositionService.findByID(palletPositionNo);

        //(1)获取托盘信息。调用“PalletBasicService”类的“findByPalletPositionId”方法，调用方法入参为：入参“托盘位置编号”。
        PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", palletPositionNo);
        Integer pre_qty = palletBasic.getPre_qty();
        int palletized_qty = palletBasic.getPalletized_qty();
        // Map<String, Object> palletMap = palletBasicService.findByPalletPositionId(palletPositionNo);
        // Integer preQty = StringUtils.getIntegerValue(palletMap.get("pre_qty"));//预码放数量
        // Integer palletizedQty = StringUtils.getIntegerValue(palletMap.get("palletized_qty"));//已码放数量

        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();
        String logMsg = "";
        keyFieldsMap.put("MODULE", "托盘记录");
        keyFieldsMap.put("STATION_NO2", stations3.getParentId());
        keyFieldsMap.put("pallet_basic_id",palletBasic.getId());
        keyFieldsMap.put("pallet_position_no",palletPositionNo+","+palletPosition.getPallet_short_name());
        //(2)如果预码放数量大于已码放数量则将该托盘的“就绪状态”修改为“5（需更换）”，
        // 记录日志“托盘已码放数量不等于预码放数量，无法立即拉走托盘！请耐心等待，工件码放完成后将会自动更换托盘。<br/>若长时间未完成更换，
        // 请进入当前工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。”，最后结束整个方法处理。
        if (pre_qty>palletized_qty){
            palletBasic.setStatus(5);
            logMsg = "托盘已码放数量不等于预码放数量，无法立即拉走托盘！";
            keyFieldsMap.put("DETAIL", "请耐心等待，工件码放完成后将会自动更换托盘。若长时间未完成更换，请进入当前工位的【自动分拣】页面中人工确认工件分拣结果以排除问题。");
            log.info(logService.formatMap(logMsg, logStationNo, keyFieldsMap));
            return;
        }

        //(3)调用“ChangePalletService”的“changePallet”方法。入参为：“托盘位置编号”为入参“拉走托盘位置编号”，
        // “工件型号”为入参“需拉回托盘的工件型号”，“目的地”为入参“拉走托盘目的地”，入参三级工位实体、“是否拉回托盘”为入参“是否拉回托盘”。
        changePalletService.changePallet(palletPositionNo,partModel,logStationNo,stations3,isBackPallet,destination);
    }

    public PalletPostStackPart prePalletizePart(String palletNo, int partPositionNo, int partQty, double partHeightParam, double partWeightParma, int isPreFull,String partFlow){
        //调用“预码放工件到托盘（多参数）”方法，Double partTopLeftX,Double partTopLeftY, Double putXMm,Double putYMm
        return prePalletizePart(palletNo, partPositionNo, partQty, partHeightParam, partWeightParma, isPreFull, partFlow,null,null,null,null);
    }

    /**
     * 2.预码放工件到托盘（多参数）
     * 方法名称：prePalletizePart
     * 输入参数：
     * String palletNo托盘编号
     * int partPositionNo工件位置号
     * int partQty工件数量（虚拟工件为一次放置的工件数量，单抓工件为1）
     * double partHeight工件厚度（虚拟工件为一次放置工件的最大厚度）
     * double partWeight工件重量（虚拟工件为一次放置工件的总重量）
     * int isPreFull是否预码满
     * double leftTopX 工件左上角X坐标
     * double leftTopY 工件左上角Y坐标
     * double putX 工件放置点X坐标
     * double putY 工件放置点Y坐标
     * 返回值：
     * 无
     */
    public PalletPostStackPart prePalletizePart(String palletNo, int partPositionNo, int partQty, double partHeightParam, double partWeightParma, int isPreFull,String partFlow,
           Double partTopLeftX,Double partTopLeftY, Double putXMm,Double putYMm) {

        //高度和重量保留两位小数
        BigDecimal partHeightB = new BigDecimal(partHeightParam);
        double partHeight = partHeightB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();
        BigDecimal partWeightB = new BigDecimal(partWeightParma);
        double partWeight = partWeightB.setScale(2, BigDecimal.ROUND_HALF_UP).doubleValue();

        PalletBasic palletBasic = palletBasicService.findByField("pallet_no", palletNo);
        palletBasic.setPre_weight(palletBasic.getPre_weight()+partWeight);
        palletBasic.setPre_qty(palletBasic.getPre_qty()+partQty);
        palletBasic.setIs_pre_palletized(1);
        if (StringUtils.isNotEmpty(partFlow)) {
            palletBasic.setPart_flow(partFlow);
        }
        palletBasicService.save(palletBasic);
        palletPostStackPartService.flush();
        PalletPostStackPart palletPostStackPartInfo = palletPostStackPartService.findByPartPositionNo(partPositionNo, palletNo);
        if (palletPostStackPartInfo != null) {
            palletPostStackPartInfo.setPre_palletized_qty(palletPostStackPartInfo.getPre_palletized_qty() + partQty);
            palletPostStackPartInfo.setPre_palletized_height(palletPostStackPartInfo.getPre_palletized_height() + partHeight);
            Date time = new Date();
            palletPostStackPartInfo.setPre_start_time(palletPostStackPartInfo.getPre_start_time()==null?time:palletPostStackPartInfo.getPre_start_time());
            palletPostStackPartInfo.setPre_end_time(time);
            palletPostStackPartInfo.setThickness(partHeight);
            palletPostStackPartInfo.setWeight(partWeight);
            palletPostStackPartInfo.setIs_pre_full(isPreFull);
            palletPostStackPartService.save(palletPostStackPartInfo);
        }

        palletPreStackPartService.flush();
        List<PalletPreStackPart> palletPreStackPartInfos = palletPreStackPartService.getPalletPostStackPartInfo(palletNo, partPositionNo);

        for (PalletPreStackPart palletPreStackPartInfo : palletPreStackPartInfos) {
            if (palletPostStackPartInfo!=null){
                palletPreStackPartInfo.setPut_height(palletPostStackPartInfo.getPre_palletized_height());
                palletPreStackPartInfo.setLeft_top_x(partTopLeftX);
                palletPreStackPartInfo.setLeft_top_y(partTopLeftY);
                palletPreStackPartInfo.setPut_x(putXMm);
                palletPreStackPartInfo.setPut_y(putYMm);
                palletPreStackPartService.save(palletPreStackPartInfo);
            }

        }


        return palletPostStackPartInfo;

    }

}
