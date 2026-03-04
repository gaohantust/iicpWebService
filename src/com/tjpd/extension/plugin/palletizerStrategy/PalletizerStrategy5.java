package com.tjpd.extension.plugin.palletizerStrategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.CommonMethod;
import com.tjpd.platform.util.IicpLock;
import com.tjpd.setting.palletType.domain.PalletType;
import com.tjpd.setting.palletType.service.PalletTypeService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.palletBasic.domain.PalletBasic;
import com.tjpd.sortingMatching.palletBasic.service.PalletBasicService;
import com.tjpd.sortingMatching.palletPostStackPart.domain.PalletPostStackPart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 10.5.虚拟托盘码盘 虚拟托盘码盘实现类
 */
@Service
public class PalletizerStrategy5 extends CommonMethod {
    protected final static Logger log = LoggerFactory.getLogger(PalletizerStrategy5.class);

    private LogService logService = new LogService();
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletizerStrategy4 palletizerStrategy4;
    @Autowired
    private IicpLock iicpLock;

//    /**
//     * @param standardPart 标准工件实体
//     * @param palletBasic 托盘基础信息
//     * @param stationNo3 三级工位编号（托盘所在工位）
//     * @param casingPart 钢板工件实体
//     * @param predistributionOrVirtualBasicsId 预分配工件实时表或虚拟托盘基础信息表ID
//     * @param isVerifyCanStack 是否验证可码放
//     * @param requestId 请求ID
//     * @return
//     */
//    public PalletPostStackPart getNewPositionInPallet(StandardParts standardPart , PalletBasic palletBasic,
//                                                       Station stationNo3 , CasingPart casingPart ,
//                                                       String predistributionOrVirtualBasicsId ,
//                                                       boolean isVerifyCanStack, String requestId){
//        //(1)捕获异常。try捕获下列全部逻辑异常，异常块记录日志。
//        String log_station = "HJMP01";
//        LinkedHashMap<String, Object> keyFieldsMap = LogUtil.getHJMPKeyFieldsMap();
//        PalletPostStackPart palletPostStackPart = null;
//        String pallet_no = palletBasic.getPallet_no();
//        String pallet_position_id = palletBasic.getPallet_position_id();
//        ReentrantLock reentrantLock = GlobalLock.palletPositionLocks.get(pallet_no);
//        try {
//            reentrantLock.lock();
//            //(2)捕获异常。try捕获下列全部逻辑异常，异常块记录日志。
//            //(3)根据托盘位置编号获取托盘位置锁.从全局“托盘位置锁集合”变量中取得该托盘位置编号对应的锁对象GlobalLock.palletPositionLocks .get(String pallet_no)。通过代码“lock.lock();”取得托盘位置锁。
//            //(4)调用“判断是否请求同一工件位置”方法，如果返回值不是null，直接返回该值。
//            palletPostStackPart =  palletizerStrategySub.estimateExistingPosition(requestId);
//            if (palletPostStackPart!=null){
//                return palletPostStackPart;
//            }
//            //(5)获取托盘的网格占用情况。
//            // 如果入参托盘基础信息实体中父托盘ID有值，
//            // 那么根据父托盘ID从“托盘基础信息表”中获取父托盘基础信息实体。
//            // 调用“调取缓存数据通用方法”中getPalletGridData方法获取托盘网格占用情况。参数为托盘基础信息实体中托盘编号。
//            PalletPosition palletPosition = palletPositionService.findByID(pallet_position_id);
//            String parent_position_id = palletPosition.getParent_position_id();
//            PalletBasic parent_pallet_basic = null;
//            if (StringUtils.isNotEmpty(parent_position_id)) {
//                parent_pallet_basic = palletBasicService.findByField("pallet_position_id", parent_position_id);
//            }
//            if (parent_pallet_basic!=null){
//                pallet_no = parent_pallet_basic.getPallet_no();
//            }
//            JSONObject palletGridData = casingService.getPalletGridData(pallet_no);
//
//            //(6)获取托盘四角网格号。
//            // 根据入参托盘基础信息实体中在父托盘位置X、在父托盘位置Y、实物托盘工件间安全距离、托盘类型ID。
//            // 根据托盘类型ID从“托盘类型配置表”中获取
//            // 托盘长度、托盘宽度。
//            // 托盘上方在父托盘网格行号 = 父托盘位置Y / 实物托盘工件间安全距离，向上取整。
//            // 托盘下方在父托盘网格行号 = （父托盘位置Y + 托盘宽度） / 实物托盘工件间安全距离，向上取整。
//            // 托盘左方在父托盘网格列号 = 父托盘位置X / 实物托盘工件间安全距离，向上取整。
//            // 托盘右方在父托盘网格列号 = （父托盘位置X + 托盘长度） / 实物托盘工件间安全距离，向上取整。
//            String pallet_type_id = palletPosition.getPallet_type_id();
//            PalletType palletType = palletTypeService.findByID(pallet_type_id);
//            Double length = palletType.getLength();//托盘长度
//            Double width = palletType.getWidth();//托盘宽度
//            double x_on_parent_pallet = palletPosition.getX_on_parent_pallet();//父托盘位置X
//            double y_on_parent_pallet = palletPosition.getY_on_parent_pallet();//在父托盘位置Y
//            int part_interval = palletBasic.getPart_interval();//工件间安全距离
//            int y_top_parent_pallet_row = StringUtils.getIntegerValue(Math.ceil(y_on_parent_pallet / part_interval));
//            int y_bottom_parent_pallet_row = StringUtils.getIntegerValue(Math.ceil((y_on_parent_pallet+width) / part_interval));
//            int x_left_parent_pallet_col = StringUtils.getIntegerValue(Math.ceil(x_on_parent_pallet / part_interval));
//            int x_right_parent_pallet_col = StringUtils.getIntegerValue(Math.ceil((x_on_parent_pallet+length) / part_interval));
//
//            //(5)构造includeSuckerPK参数。套料图型号、工件顺序号、一级分拣工位编号，以逗号拼接出来的字符串。
//            int sort_number = casingPart.getSort_number();
//            String casing_id = casingPart.getCasing_id();
//            Casings casings = casingService.findByID(casing_id);
//            String casing_model = casings.getCasing_model();
//            Station stationByNo = palletBasicService.getStationByNo(stationNo3.getStationNo());
//            String stationNoL1 = stationByNo.getStationNoL1();
//            String includeSuckerPK = casing_model + "," + sort_number + "," + stationNoL1;
//            //(6)获取带端拾器工件网格占用情况。
//            // 调用“调取缓存数据通用方法”中getPartGridData方法获取。
//            // 工件安全距离网格等级为2。如果放置工件方式为2，端拾器安全距离网格数0；如果放置工件方式为3，端拾器安全距离网格数为2。使用0索引数据。
//            // 调用“调取缓存数据通用方法”中getPartGridData方法获取。
//            // 工件安全距离网格等级为2。
//            int safeDistanceGrids = 0;
//            // 如果放置工件方式为2，端拾器安全距离网格数0；
//            // 如果放置工件方式为3，端拾器安全距离网格数为2。
//            int put_in_air = palletBasic.getPut_in_air();
//            double sucker_fixed_height = palletBasic.getSucker_fixed_height();
//            double sucker_max_height = palletBasic.getSucker_max_height();
//            int put_way = palletBasicService.getStackPartWay(put_in_air, sucker_fixed_height, sucker_max_height);
//            int suckerSafeDistanceGrids = -1;
//            if (put_way == 2){
//                suckerSafeDistanceGrids = 0;
//            }
//            if (put_way == 3){
//                suckerSafeDistanceGrids = 2;
//            }
//            String part_model = casingPart.getPart_model();
//            JSONObject partGridData = palletBasicService.getPartGridData(part_model,   safeDistanceGrids, includeSuckerPK, suckerSafeDistanceGrids);
//            if (partGridData==null||partGridData.isEmpty()){
//                //TODO 记录日志
//                return null;
//            }
//            //带端拾器工件网格占用情况
//            JSONObject partGridDataJson = partGridData.getJSONArray("placeParams").getJSONObject(0);
//            //(7)根据放置工件方式执行对应逻辑。调用“根据放置工件方式寻找位置方法”。如果返回值为null，直接返回null。
//            Object[] returnPalletNewPosition = palletizerStrategySub.returnPalletNewPosition(standardPart, palletBasic, stationNo3.getStationNo(), casingPart, palletGridData, partGridDataJson,y_top_parent_pallet_row,y_bottom_parent_pallet_row,x_left_parent_pallet_col,x_right_parent_pallet_col);
//            if (returnPalletNewPosition == null){
//                return null;
//            }
//
//            //(8)将第（6）步获取的工件放置角度、放置工件时端拾器旋转角度存入第（7）步返回值数组中。
//            //(9)调用“计算码放坐标”方法。其中入参基于工件左上角的x坐标、 put_y 基于工件左上角的y坐标从以上步骤返回值中获取。
//            //(10)调用“更新预码放信息相关表”方法。根据以上步骤返回值等相关信息调用“更新预码放信息相关表”方法。
//            //(11)组装数据返回实体。组装托盘已码放工件信息表实体，直接返回。
//            //(12)释放托盘位置锁。在finally代码块中通过代码“lock.unlock();”释放托盘位置锁。
//            //(11)将第（9）步获取的工件放置角度和第（8）步获取的放置工件时端拾器旋转角度存入第（9）步返回值数组中。
//            List<Object> objects = Arrays.asList(returnPalletNewPosition);
//            objects.add(0);
//            objects.add(partGridDataJson.get("placeSuckerAngle"));
//            Integer firstGridRow = StringUtils.getIntegerValue(objects.get(0));
//            Integer firstGridColumn = StringUtils.getIntegerValue(objects.get(1));
//            double putX = partGridDataJson.getDoubleValue("putX");
//            double putY = partGridDataJson.getDoubleValue(" putY");
//            //(12)调用“计算码放坐标”方法。其中入参基于工件左上角的x坐标、 put_y 基于工件左上角的y坐标从以上步骤返回值中获取。
//            //入参：
//            // firstGridRow 工件第一个网格行号、
//            // firstGridColumn 工件第一个网格列号、
//            // standardPart   标准工件实体、
//            // put_x 基于工件左上角的x坐标、
//            // put_y 基于工件左上角的y坐标、
//            // palletBasic 托盘基础信息
//            double[] distributePalletLocation = palletizerStrategySub.distributePalletLocation(firstGridRow, firstGridColumn,standardPart,0,0,putX,putY,palletBasic);
//            //(13)获取X偏移量
//            double xOffset = 0.0;
//            //A.如果为实际钢板分拣工位（是否虚拟钢板为否），虚拟钢板停靠方式为1（固定距离停），X偏移量为0。
//            int originPosition = stationByNo.getOriginPosition();
//            boolean virtualSteel = stationByNo.getIsVirtualSteel();
//            int virtualPalletStopMode = stationByNo.getVirtualPalletStopMode();
//            if (virtualSteel&&virtualPalletStopMode == 2){
//                //B.如果虚拟钢板停靠方式为2（撞线停）
//                // 获取第（3）步得到的工件列表中工件左上角最左侧的X坐标和工件右上角最右侧的X坐标（工件左上角+工件长度）。
////                根据入参虚拟托盘基础信息表 ID 从“虚拟托盘工件表”中获取数据
//                String sql = "from VirtualPalletParts where pallet_position_no  = '"+palletBasic.getPallet_position_id()+"' order left_top_x asc";
//                List<VirtualPalletParts> virtualPalletPartsServiceAll = virtualPalletPartsService.findAll(sql);
//                if (virtualPalletPartsServiceAll.size()>0) {
//                    // 如果工位原点坐标在左侧，X偏移量为工件左上角最左侧的X坐标。
//                    if ("015".contains(StringUtils.getStringValue(originPosition))){
//                        //左侧
//                        // 如果工位原点坐标在左侧，
//                        // X偏移量为工件左上角最左侧的X坐标。
//                        xOffset = virtualPalletPartsServiceAll.get(0).getLeft_top_x();
//                    }
//
//                    if ("236".contains(StringUtils.getStringValue(originPosition))){
//                        //右侧
//                        // 如果工位原点坐标在右侧，X偏移量为虚拟钢板长-工件右上角最右侧的X坐标（工件左上角+工件长度）。
//                        VirtualPalletParts virtualPalletParts = virtualPalletPartsServiceAll.get(virtualPalletPartsServiceAll.size() - 1);
//                        double left_top_x = virtualPalletParts.getLeft_top_x();
//                        String part_model1 = virtualPalletParts.getPart_model();
//
//                        StandardParts standardParts = standardPartsService.findByField("part_model", part_model1);
//                        xOffset = standardParts.getPart_width()+left_top_x;
//                    }
//                }
//
//            }
//
//            //C.如果不符合上面两种情况，X偏移量为0。
//
//            //(14)调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法。
//            // 根据上一步返回值中“工件放置点X坐标”、“工件放置点Y坐标”，托盘长度，托盘宽度，工位坐标原点位置，X偏移量调用“将基于钢板左上角的坐标转换成钢板其他坐标系的坐标”方法。
//
//            double[] doubles = returnPartService.coordConvert(distributePalletLocation[2], distributePalletLocation[3], length, width, originPosition, xOffset);
//            //(15)调用“更新预码放信息相关表”方法。根据以上步骤返回值等相关信息调用“更新预码放信息相关表”方法。
//            Object[] data = objects.toArray();
//            // coordData （工件左上角X坐标,工件左上角Y坐标,工件放置点X坐标,工件放置点Y坐标）如果不是寻找新位置调用为空、
//            List<Double> collect = Arrays.stream(distributePalletLocation).boxed().collect(Collectors.toList());
//            collect.add(putX);
//            collect.add(putY);
//            List<Double> doubles_collect = Arrays.stream(doubles).boxed().collect(Collectors.toList());
//            collect.addAll(doubles_collect);
//            Object[] coordData = Arrays.asList(collect).toArray();
//            palletPostStackPart = palletizerStrategySub.updatePreStackInfo(standardPart,palletBasic,stationNo3.getStationNo(),casingPart,predistributionOrVirtualBasicsId,data,coordData,0);
//            //(16)将第（15）步返回值返回。组装数据返回实体。组装托盘已码放工件信息表实体，直接返回。
//            //(17)释放托盘位置锁。在finally代码块中通过代码“lock.unlock();”释放托盘位置锁。
//        }catch (Exception e){
//            Map<String, Object> map1 = new HashMap<>();
//            String stackTrace = ExceptionUtils.getMessage(e);
//            keyFieldsMap.put("ERROR",e.getMessage());
//            String jsonString1 = JSON.toJSONString(map1);
//            log.error(logService.formatMap("虚拟托盘处理异常", "log_station", jsonString1, map1));
//        }finally {
//            reentrantLock.unlock();
//        }
//        return palletPostStackPart;
//    }

    /**
     * 8.5.1.执行码盘策略
     *
     * @param requestId                            请求id
     * @param standardParts                        标准工件实体（从链板线或传送带抓取工件码盘必填）
     * @param station3s                            托盘所属三级工位列表
     * @param casingPart                           钢板工件实体（从实际钢板或虚拟钢板抓取工件时必填）
     * @param predistributionOrVirtualPalletPartId 预分配工件实时表或虚拟托盘工件表id
     * @param isVerifyCanStack                     是否验证可码放
     * @return 托盘已码放工件信息表实体
     */
    public PalletPostStackPart execute(String requestId,
                                       StandardParts standardParts,
                                       List<Station> station3s,
                                       CasingPart casingPart,
                                       String predistributionOrVirtualPalletPartId,
                                       boolean isVerifyCanStack, String request_log_id) {
        int vitualPalletNoExistNum = 0;//虚拟托盘未就绪数量
        int findPalletNum = 0;//查找托盘数量
        //（1）定义变量“托盘已码放工件信息表实体”
        // PalletPostStackPartBasic palletPostStackPartBasic = null;
        PalletPostStackPart palletPostStackPart = new PalletPostStackPart();
        //（2）遍历“托盘所属三级工位列表”List<Station>，对于每一个“三级工位实体”：
        for (Station station : station3s) {

            log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略--开始", station.getStationNoL1(), null, null));
            //①　取得该三级工位下所有可用的“托盘位置编号列表”。
            // 根据当前“三级工位实体”的“工位编号”属性值调用云缓存数据接口“返回工位下所有可用的托盘位置编号”方法，
            JSONArray palletPositionNos = getPalletPositionNos(station.getStationNo(), null, null, null, null, null, false);
            // 取得“托盘位置编号列表”。如果“托盘位置编号列表”为空，继续处理下一个“三级工位实体”。
            for (int k = 0; k < palletPositionNos.size(); k++) {
                findPalletNum++;
                JSONObject jsonObject = palletPositionNos.getJSONObject(k);
                String pallet_position_no = jsonObject.getString("palletPositionNo");
                //获取托盘基础信息  根据托盘位置编号
                //A.“托盘基础信息表”和“托盘类型配置表”通过“托盘类型ID”关联查询“托盘基础信息列表”。
                // 查询条件：“托盘基础信息表”的“托盘位置编号”为当前“托盘位置编号”、“（就绪）状态”为“1已就绪”，“托盘类型配置表”的“是否虚拟托盘”为“1是”。
                PalletBasic palletBasic = palletBasicService.findByField("pallet_position_id", pallet_position_no);
                if (palletBasic == null) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略--未找到" + pallet_position_no + "的托盘基础信息数据", station.getStationNoL1(), null, null));
                    vitualPalletNoExistNum++;
                    continue;
                }
                if (palletBasic.getStatus() != 1) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略--" + pallet_position_no + "的托盘未就绪", station.getStationNoL1(), null, null));
                    continue;
                }
                //获取托盘类型信息
                PalletType palletType = palletTypeService.findByID(palletBasic.getPallet_type_id());
                //如果托盘类型为空或者托盘不是虚拟托盘
                if (palletType == null || palletType.getIs_virtual() == 0) {
                    log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略--" + pallet_position_no + "不是虚拟托盘或者类型为空", station.getStationNoL1(), null, null));
                    continue;
                }
                //C.调用“返回托盘新位置”方法，并将方法返回值赋给变量“托盘已码放工件信息表实体”。
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略--获取托盘新位置开始", station.getStationNoL1(), null, null));
                iicpLock.palletLock(palletBasic.getPallet_position_id());
                try {
                    palletPostStackPart = palletizerStrategy4.getNewPositionInPallet(standardParts, palletBasic, station, casingPart, predistributionOrVirtualPalletPartId, isVerifyCanStack, requestId, request_log_id);
                } finally {
                    iicpLock.unPalletLock(palletBasic.getPallet_position_id());
                }
                log.debug(logService.formatMap("【调试支持】向视觉子系统发送【工件信息】即时/随动码放到虚拟托盘执行的码盘策略--获取托盘新位置结束", station.getStationNoL1(), JSON.toJSONString(palletPostStackPart), null));

                //D.如果变量“托盘已码放工件信息表实体”不为空并且该实体中ID属性不为空，返回该变量并结束处理。
//                if (palletPostStackPart != null && !StringUtils.isEmpty(palletPostStackPart.getId())) {
//                    return palletPostStackPart;
//                }
                if (palletPostStackPart != null) {
                    return palletPostStackPart;
                }
            }
        }

        //如果虚拟托盘未就绪数量等于查找托盘数量，表示所有虚拟托盘都未就绪，
        if (vitualPalletNoExistNum == findPalletNum){
            Map<String, FindPalletPositionResultEnum> findResultMap = new HashMap<>();
            findResultMap.put("special_treatment",FindPalletPositionResultEnum.NOT_EXIST_PALLET);
            palletPostStackPart.setFindResultMap(findResultMap);
            return palletPostStackPart;
        }
        // 返回变量“托盘已码放工件信息表实体”
        return null;
    }
}
