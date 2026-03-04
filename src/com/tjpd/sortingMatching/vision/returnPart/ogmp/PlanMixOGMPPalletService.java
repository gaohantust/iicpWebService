package com.tjpd.sortingMatching.vision.returnPart.ogmp;


import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.extension.plugin.palletizerStrategy.PalletizerStrategy14;
import com.tjpd.setting.partSizeType.domain.PartSizeType;
import com.tjpd.setting.partSizeType.service.PartSizeTypeService;
import com.tjpd.sortingMatching.ccs.pallet.PalletCommonService;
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
import com.tjpd.sortingMatching.sortingResults.service.SortingResultPartsService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@Transactional
public class PlanMixOGMPPalletService {

    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletBasicService palletBasicService;
    @Autowired
    private PalletPositionService palletPositionService;
    @Autowired
    private PalletTypeService palletTypeService;
    @Autowired
    private PalletPostStackPartService palletPostStackPartService;
    @Autowired
    private PalletCommonService palletCommonService;
    @Autowired
    private PalletizerStrategy14 palletizerStrategy14;
    @Autowired
    private SortingResultPartsService sortingResultPartsService;
    @Autowired
    private PartSizeTypeService partSizeTypeService;

    /**
     * 规划混码多工件同时抓取多次码放托盘位置
     *
     * @param station3         三级工位实体
     * @param taskGroupNo      任务组编号
     * @param partInfo         端拾器联抓工件信息（工件信息）
     * @param preStackInfoList 托盘预码放处理信息Bean列表
     * @return
     */
    public List<VirtualPart> planPallet(Station station3, String taskGroupNo, JSONObject partInfo, List<PalletPreStackInfo> preStackInfoList) {
        String stationNo = station3.getStationNo();//三级工位编号

        //(1)获取“联抓编号”、“可抓取工件信息列表”，通过入参“端拾器联抓工件信息”获取。
        String jointGrabNo = partInfo.getString("joint_grab_no");//联抓编号
        JSONArray parts = partInfo.getJSONArray("parts");//可抓取工件信息列表
        JSONObject object = parts.getJSONObject(0);
        JSONObject part_info = object.getJSONObject("part_info");
        String partModel = part_info.getString("part_model");

        //(2)根据端拾器配置信息更新联抓编号。
        // 遍历“可抓取工件信息列表”，更新“托盘预分配工件实时表”的“联抓编号”为“联抓编号”变量，
        // 更新条件：“生产任务编号”为当前可抓取工件的“生产任务编号”，“工件序号”为当前可抓取工件的“工件序号”，“分配状态”为“0未分配”。
        for (int i = 0; i < parts.size(); i++) {
            JSONObject jsonObject = parts.getJSONObject(i);
            String taskNo = jsonObject.getString("task_no");//任务编号
            JSONObject jsonObject1 = jsonObject.getJSONObject("part_info");
            Integer sortNo = jsonObject1.getInteger("sort_no");//工件序号

            palletPreAllocatePartRealtimesService.updateByTaskNoAndSortNo(jointGrabNo, taskNo, sortNo);
        }

        //(3)定义并获取“联抓编号组工件列表”List<托盘预分配工件实时实体>。通过“托盘预分配工件实时表”查询。
        // 查询条件：“任务组编号”为入参“任务组编号”，“联抓编号”以“联抓编号”变量开头。排序条件：按照“联抓编号”倒序排序。
        List<PalletPreAllocatePartRealtimes> palletPreAllocatePartRealtimesList = palletPreAllocatePartRealtimesService.findByTaskGroupNoAndJoinGrabNo(taskGroupNo, jointGrabNo);

        //(4)定义变量“未分配托盘工件列表”List<JSONObject>。
        List<JSONObject> unassignedPartList = new ArrayList<>();

        //(5)定义变量“虚拟工件Bean列表”。
        List<VirtualPart> partArrayList = new ArrayList<>();

        //(6)定义变量“联抓编号后缀顺序号”，默认值为1。
        int jointGrabNoSuffixSortNo = 1;

        //(7)初始化“未分配托盘工件列表”和“联抓编号后缀顺序号”。遍历“联抓编号组工件列表”，对于每条工件信息，执行以下逻辑：
        for (PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes : palletPreAllocatePartRealtimesList) {
            int allocated = palletPreAllocatePartRealtimes.getAllocated();//分配状态
            String taskNo = palletPreAllocatePartRealtimes.getTask_no();//生产任务编号
            int sortNumber = palletPreAllocatePartRealtimes.getSort_number();//工件序号
            String joint_grab_no = palletPreAllocatePartRealtimes.getJoint_grab_no();//联抓编号
            String sortStationNo = palletPreAllocatePartRealtimes.getSort_station();//分拣工位号
            //如果当前工件的分拣工位不为入参“三级工位实体”的“工位编号”，跳过当前工件
            if(!stationNo.equals(sortStationNo)){
                continue;
            }

            //①　如果当前记录的“分配状态”为“0未分配”，通过“可抓取工件信息列表”筛选数据，
            // 筛选条件：“生产任务编号”为当前记录的“生产任务编号”，“工件序号”为当前记录的“工件序号”。将筛选结果添加到“未分配托盘工件列表”中。
            if (allocated == 0) {
                for (int i = 0; i < parts.size(); i++) {
                    JSONObject jsonObject = parts.getJSONObject(i);
                    String task_no = jsonObject.getString("task_no");//任务编号
                    JSONObject jsonObject1 = jsonObject.getJSONObject("part_info");
                    Integer sortNo = jsonObject1.getInteger("sort_no");//工件序号

                    if (task_no.equals(taskNo) && sortNumber == sortNo) {
                        unassignedPartList.add(jsonObject);
                    }
                }
            }

            //②　如果当前记录的“分配状态”不为“0未分配”、并且当前记录的“联抓编号”包含“_”字符，
            // 并且“联抓编号后缀顺序号”为1（表示还未设置过顺序号），设置“联抓编号后缀顺序号”为当前记录的“联抓编号”中“_”字符后的值+1。
            if (allocated != 0 && joint_grab_no.contains("_") && jointGrabNoSuffixSortNo == 1) {
                Integer suffixSortNo = StringUtils.getIntegerValue(joint_grab_no.split("_")[1]);
                jointGrabNoSuffixSortNo = (suffixSortNo + 1);
            }
        }

        //(8)如果“未分配托盘工件列表”为空，返回“虚拟工件Bean列表”变量。
        if (null == unassignedPartList || unassignedPartList.size() <= 0) {
            return partArrayList;
        }

        //(9)定义变量“已分配工件列表”List<JSONObject> assignedPartInfoList。
        List<JSONObject> assignedPartInfoList = new ArrayList<>();

        //(10)定义变量“托盘预码放处理信息Bean列表长度”，设置为入参“托盘预码放处理信息Bean列表”的长度。
        int preStackInfoListLenght = preStackInfoList.size();

        //(11)定义变量“更换托盘数量”，默认值为0。
        int changePalletCount = 0;

        //(12)定义变量“码放受限工件集合”Map<String,int[2]>(key为“生产任务编号$$工件序号”，value为int[0]尝试次数，int[1]受限次数)
        Map<String, int[]> restrictedPartMap = new HashMap<>();

        //(14)获取“托盘基础信息实体列表”。
        // 通过“工位托盘关系表”和“托盘基础信息表”内连接查询，
        // 联表条件：“工位托盘关系表”的“托盘位置ID”为“托盘基础信息表”的“托盘位置ID”。
        // 查询条件：“工位托盘关系表”的“三级工位ID”为入参“三级工位实体”的“工位编号”、“托盘位置状态”为“1已启用”、“是否子托盘”为“0否”、
        // “是否备用工位”为“0否”，“托盘基础信息表”的“就绪状态”为“1已就绪”。
        // 按照“托盘基础信息表”的“托盘类型ID”正序、“工位托盘关系表”的“顺序号”正序排序。
        List<PalletBasic> palletBasicList = palletBasicService.findPalletBasicBeanList(stationNo);
        /**
         * 20260204 新设计
         */
        //(14)获取“工件尺寸类型配置列表”。通过“工件尺寸类型配置表”查询所有工件尺寸类型。
        List<PartSizeType> sizeTypeList = partSizeTypeService.findAll();
        HashMap<String, Integer> hashMap = new HashMap<>();
        for (PartSizeType partSizeType : sizeTypeList) {
            hashMap.put(String.valueOf(partSizeType.getSizeTypeNo()), partSizeType.getSortNumber());
        }
        //(15)对“托盘基础信息实体列表”进行排序。排序逻辑如下：

        palletBasicList.sort(new Comparator<PalletBasic>() {
            @Override
            public int compare(PalletBasic o1, PalletBasic o2) {
                //首先获取排序号
                int sortNumber1 = getSortNumber(o1,hashMap);
                int sortNumber2 = getSortNumber(o2,hashMap);
                //①　获取“托盘最小工件尺寸类型顺序号”。通过“工件尺寸类型配置列表”筛选出托盘基础信息实体的“可放置工件尺寸类型”对应的最小“工件尺寸类型顺序号”。
                //②　定义变量“托盘顺序号”。设置为“托盘最小工件尺寸类型顺序号”*100000+托盘基础信息实体的“托盘类型ID”。
                int palletOrderNo1 = sortNumber1 * 100000 + StringUtils.getIntegerValue(o1.getPallet_type_id());
                int palletOrderNo2 = sortNumber2 * 100000 + StringUtils.getIntegerValue(o2.getPallet_type_id());
                //③　按照“托盘顺序号”正序排序。
                return palletOrderNo1 - palletOrderNo2;
            }

            private int getSortNumber(PalletBasic o1, HashMap<String, Integer> hashMap) {
                String[] split = o1.getPart_types().split(",");
                // 获取最小工件尺寸类型
                int sort = Integer.MAX_VALUE;
                for (String string : split) {
                    int sortNumber = hashMap.get(string);
                    if (sortNumber < sort) {
                        sort = sortNumber;
                    }
                }
                return sort;
            }
        });




        //定义变量“托盘初始预码放高度集合”。
        Map<String,Double> palletInitialPreStackHeightMap = new HashMap<>();
        Map<String,PalletType> palletTypeMap = new HashMap<>();

        //(16)获取“存在未就绪的托盘类型ID列表”。通过“工位托盘关系表”、“托盘位置配置表”和“托盘基础信息表”联表查询“托盘位置配置表”的“托盘类型ID”，
        // 联表条件：“工位托盘关系表”的“托盘位置ID”为“托盘位置配置表”的ID，“托盘位置配置表”的ID为“托盘基础信息表”的“托盘位置ID”。
        // 查询条件：“工位托盘关系表”的“三级工位ID”为入参“三级工位实体”的“工位编号”、“托盘位置状态”为“1已启用”、“是否子托盘”为“0否”、
        // “是否备用工位”为“0否”，（“托盘基础信息表”的ID为空或者“托盘基础信息表”的“就绪状态”不为“1已就绪”）。
        List<String> existPalletTypeIdList = palletPositionService.findByStationNo(stationNo);

        //(17)定义变量“按托盘类型更换托盘的托盘类型ID列表”。
        List<String> palletTypeChangePalletIdList = new ArrayList<>();

        //(15)为每个托盘分配虚拟工件。遍历“托盘基础信息实体列表”，对于每条托盘基础信息实体，执行以下逻辑：
        palletBasicLoop:
        for (PalletBasic palletBasic : palletBasicList) {
            String partTypes = palletBasic.getPart_types();
            Integer palletStrategy = palletBasic.getPallet_strategy();//码盘策略
            String partFlow =null == palletBasic.getPart_flow()?"":palletBasic.getPart_flow();//工件流向
            String palletPositionId = palletBasic.getPallet_position_id();//托盘位置配置表ID
            String palletTypeId = palletBasic.getPallet_type_id();//托盘类型表ID
            String palletBasicId = palletBasic.getId();//托盘基础信息表ID

            //①　如果“未分配托盘工件列表”为空，跳出遍历。
            if (null == unassignedPartList || unassignedPartList.size() <= 0) break;

            //②　获取“当前托盘可分配工件列表”。遍历“未分配托盘工件列表”，对于每条未分配工件信息，执行以下逻辑：
            List<JSONObject> allocablePartList = new ArrayList<>();

            for (int i = 0; i < unassignedPartList.size(); i++) {
                JSONObject unassignedPart = unassignedPartList.get(i);
                Integer sizeTypeNo = unassignedPart.getInteger("size_type_no");//工件尺寸类型
                String part_flow = unassignedPart.getString("part_flow");//工件流向

                //A.如果当前未分配工件信息的“工件尺寸”不在当前托盘的“可放置工件尺寸类型”中，跳过当前未分配工件信息。
                if (!partTypes.contains(sizeTypeNo.toString())) continue;

                //B.如果当前托盘的“托盘类型ID”不在“存在未就绪的托盘类型ID列表”中并且当前托盘的“托盘类型ID”不在“按托盘类型更换托盘的托盘类型ID列表”中
                // ，将当前托盘的“托盘类型ID”添加到“按托盘类型更换托盘的托盘类型ID列表”中。
                if (!existPalletTypeIdList.contains(palletTypeId) && !palletTypeChangePalletIdList.contains(palletTypeId)){
                    palletTypeChangePalletIdList.add(palletTypeId);
                }

                //B.如果当前托盘的“码盘策略”为(“11按工件流向混码可超出单区域”或者“12按工件流向混码不可超出单区域”或者“16按工件流向混码端拾器居中码盘”)，
                // 并且当前托盘的“工件流向”不为当前未分配工件信息的“工件流向”，跳过当前未分配工件信息。
                if ((palletStrategy == 11 || palletStrategy == 12 || palletStrategy == 16) && !palletizerStrategy14.isCanStack(palletBasic,null,part_flow)) continue;

                //C.将当前未分配工件信息添加到“当前托盘可分配工件列表”中。
                JSONObject jsonObject = JSONObject.parseObject(unassignedPart.toJSONString());
                allocablePartList.add(jsonObject);
            }

            //③　如果“当前托盘可分配工件列表”为空，跳过当前托盘，继续遍历下一个托盘。
            if (null == allocablePartList || allocablePartList.size() <= 0) continue;

            //④　获取“托盘位置实体”，调用“托盘位置Service”的findById方法获取，入参为当前托盘的“托盘位置ID”。
            PalletPosition palletPosition = palletPositionService.findByID(palletPositionId);

            //⑤　获取“托盘类型实体”，调用“托盘类型Service”的findById方法获取，入参为当前托盘的“托盘类型ID”。
            PalletType palletType = palletTypeService.findByID(palletTypeId);
            Double palletLength = palletType.getLength();//托盘长度
            Double palletWidth = palletType.getWidth();//托盘宽度
            palletTypeMap.put(palletBasicId,palletType);

            //⑥　获取“托盘已码放工件信息实体”，通过“托盘已码放工件信息表”查询第一条，查询条件：“托盘基础信息表ID”为当前托盘的ID。
            PalletPostStackPart palletPostStackPart = null;
            List<PalletPostStackPart> palletPostStackPartsList = palletPostStackPartService.findListByField("pallet_basic_id", palletBasicId);
            if (null != palletPostStackPartsList && palletPostStackPartsList.size() > 0) {
                palletPostStackPart = palletPostStackPartsList.get(0);
            }
            //如果“托盘已码放工件信息实体”为空，调用“项目模块设计说明书(托盘处理)”文档的“创建托盘工件摞”方法。入参说明：
            //ID：两个表添加数据的ID要一致
            // 托盘基础信息表id：入参“托盘基础信息实体”的ID
            // 区域编号：空字符串
            // 工件位置号：1
            // 工件第一个网格行号：2
            // 工件第一个网格列号：2
            // 工件型号：入参“工件信息列表”第一条数据的“工件型号”
            // 放置工件角度：入参“端拾器放置角度”
            // 托盘长度：“托盘长度”
            // 托盘宽度：“托盘宽度”
            // 工件水平方向跨区域数：0
            // 工件垂直方向跨区域数：0
            // 工件是否横向超出：0否
            // 工件是否纵向超出：0否
            // 工件第一个网格左上角X坐标：0
            // 工件第一个网格左上角Y坐标：0
            // 工件左上角X坐标：0
            // 工件左上角Y坐标：0
            // 工件放置点X坐标：0
            // 工件放置点Y坐标：0
            // 放置工件端拾器旋转角度：0
            // 工件放置点X坐标2：0
            // 工件放置点Y坐标2：0
            // 放置工件端拾器旋转角度2：0
            // 单个工件厚度：0
            // 单个工件重量：0
            if (null == palletPostStackPart) {
                palletPostStackPart =  palletCommonService.createPalletPartPile(palletBasicId, "", 1, 2, 2, partModel, 0, palletLength, palletWidth,
                        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
            }
            PalletPostStackPart postStackPart = new PalletPostStackPart();
            BeanUtils.copyProperties(palletPostStackPart, postStackPart);

            palletInitialPreStackHeightMap.put(palletBasicId,postStackPart.getPre_palletized_height());
            int count = 4;//端拾器旋转总尝试次数
            //⑦　对于端拾器进行4个角度的尝试。创建端拾器旋转角度遍历，遍历索引从0开始，遍历索引的最大值为3，共遍历4次。在遍历中执行以下逻辑：
            angleLoop:
            for (int i = 0; i < count; i++) {
                //1)定义变量“端拾器放置角度”，设置为当前索引*90。
                int put_rotation_angle = i * 90;
                //2)如果当前托盘的“码盘策略”为(“15混码端拾器居中码盘”或者“16按工件流向混码端拾器居中码盘”)，并且“端拾器放置角度”大于0，跳出“端拾器旋转角度遍历”。
                if ((palletStrategy == 15 || palletStrategy == 16) && put_rotation_angle > 0) break;

                //2)如果“端拾器放置角度”大于0，转换“当前托盘可分配工件列表”的所有工件坐标数据。基于0°端拾器中心坐标和长度宽度每旋转90度需要计算基于当前角度端拾器中心的对应数据。
                if (put_rotation_angle > 0) {
                    for (int j = 0; j < allocablePartList.size(); j++) {
                        JSONObject jsonObject = allocablePartList.get(j);

                        JSONObject suckerPutInfo = jsonObject.getJSONObject("sucker_put_info");
                        Double put_part_left = suckerPutInfo.getDouble("put_part_left");//基于0°端拾器中心工件左侧X坐标 单位mm 在中心右侧为正
                        Double put_part_right = suckerPutInfo.getDouble("put_part_right");//基于0°端拾器中心工件右侧X坐标 单位mm 在中心右侧为正
                        Double put_part_top = suckerPutInfo.getDouble("put_part_top");//基于0°端拾器中心工件上方Y坐标 单位mm 在中心下方为正
                        Double put_part_bottom = suckerPutInfo.getDouble("put_part_bottom");//基于0°端拾器中心工件下方Y坐标 单位mm 在中心下方为正
                        double sucker_length = suckerPutInfo.getDoubleValue("sucker_length");//0°端拾器吸盘和主体长度 单位mm
                        double sucker_width = suckerPutInfo.getDoubleValue("sucker_width");//0°端拾器吸盘和主体宽度 单位mm

                        //设置“基于当前角度端拾器中心工件左侧X坐标”为原“基于0°端拾器中心工件下方Y坐标”。
                        suckerPutInfo.put("put_part_left", put_part_bottom);

                        //设置“基于当前角度端拾器中心工件上方Y坐标”为负的原“基于0°端拾器中心工件左侧X坐标”。
                        suckerPutInfo.put("put_part_top", -put_part_left);

                        //设置“基于当前角度端拾器中心工件右侧X坐标”为原“基于0°端拾器中心工件上方Y坐标”。
                        suckerPutInfo.put("put_part_right", put_part_top);

                        //设置“基于当前角度端拾器中心工件下方Y坐标”为负的原“基于0°端拾器中心工件右侧X坐标”。
                        suckerPutInfo.put("put_part_bottom", -put_part_right);

                        //设置“基于当前角度端拾器吸盘和主体长度”为“原“0°端拾器吸盘和主体宽度”。
                        suckerPutInfo.put("sucker_length", sucker_width);

                        //设置“基于当前角度端拾器吸盘和主体宽度”为“原“0°端拾器吸盘和主体长度”。
                        suckerPutInfo.put("sucker_width", sucker_length);
                    }
                }

                //3)对“当前托盘可分配工件列表”进行排序，按照“基于0°端拾器中心工件左侧X坐标”升序、“基于0°端拾器中心工件上方Y坐标”升序。
                allocablePartList.sort(Comparator
                        .comparing((JSONObject obj) -> obj.getDoubleValue("put_part_left"))
                        .thenComparing(Comparator
                                .comparing((JSONObject obj) -> obj.getDoubleValue("put_part_top"))
                        )
                );

                //4)一个端拾器角度在一个托盘中可能有多个虚拟工件。创建多个虚拟工件循环while（true）循环，在循环中执行以下逻辑：

                while (true) {
                    //A.获取“虚拟工件”，
                    VirtualPart virtualPart = null;
                    // 如果当前托盘的“码盘策略”为(“15混码端拾器居中码盘”或者“16按工件流向混码端拾器居中码盘”)，调用“端拾器居中码盘尝试组装虚拟工件”。
                    if (palletStrategy == 15 || palletStrategy == 16) {
                        virtualPart = suckerCenterTryAssemblyVirtualPart(palletBasic, palletPosition, palletType, postStackPart, assignedPartInfoList, allocablePartList, restrictedPartMap, partArrayList,
                                preStackInfoList, jointGrabNo, jointGrabNoSuffixSortNo, put_rotation_angle, taskGroupNo, count - i - 1);
                    }else {
                        // 否则，调用“尝试组装虚拟工件”方法。参数说明：
                        virtualPart = tryAssemblyVirtualPart(palletBasic, palletPosition, palletType, postStackPart, assignedPartInfoList, allocablePartList, restrictedPartMap, partArrayList,
                                preStackInfoList, jointGrabNo, jointGrabNoSuffixSortNo, put_rotation_angle, taskGroupNo, count - i - 1);
                    }

                    String partJointGrabNo = virtualPart.getJointGrabNo();
                    List<Object[]> partList = virtualPart.getPartList();//真实工件列表

                    //B.如果所获取“虚拟工件”的“联抓编号”不为空，说明找到一个虚拟工件，执行以下逻辑：
                    if (StringUtils.isNotEmpty(partJointGrabNo)){
                        //a.“联抓编号后缀顺序号”自加1。
                        jointGrabNoSuffixSortNo = jointGrabNoSuffixSortNo+1;

                        //b.清理“未分配托盘工件列表”。倒序遍历“未分配托盘工件列表”，如果未分配托盘工件的“生产任务编号”和“工件序号”与所获取“虚拟工件”的“真实工件列表”中数据匹配，将相应未分配托盘工件删除。
                        for (int j = 0; j < unassignedPartList.size(); j++) {
                            JSONObject jsonObject = unassignedPartList.get(j);
                            String task_no = jsonObject.getString("task_no");//任务编号
                            JSONObject jsonObject1 = jsonObject.getJSONObject("part_info");//任务编号
                            Integer sortNo = jsonObject1.getInteger("sort_no");//工件序号
                            for (Object[] objects : partList) {
                                String taskNo = StringUtils.getStringValue(objects[0]);
                                String casingModel = StringUtils.getStringValue(objects[1]);
                                String sortNumber = StringUtils.getStringValue(objects[2]);

                                if (task_no.equals(taskNo) && sortNumber.equals(sortNo+"")){
                                    unassignedPartList.remove(j);
                                    j--;
                                }
                            }
                        }

                        //c.清理“当前托盘可分配工件列表”。倒序遍历“当前托盘可分配工件列表”，如果当前托盘可分配工件的“生产任务编号”和“工件序号”与所获取“虚拟工件”的“真实工件列表”中数据匹配，将相应当前托盘可分配工件删除。
                        for (int j = 0; j < allocablePartList.size(); j++) {
                            JSONObject jsonObject = allocablePartList.get(j);
                            String task_no = jsonObject.getString("task_no");//任务编号
                            JSONObject jsonObject1 = jsonObject.getJSONObject("part_info");//任务编号
                            Integer sortNo = jsonObject1.getInteger("sort_no");//工件序号
                            for (Object[] objects : partList) {
                                String taskNo = StringUtils.getStringValue(objects[0]);
                                String casingModel = StringUtils.getStringValue(objects[1]);
                                String sortNumber = StringUtils.getStringValue(objects[2]);

                                if (task_no.equals(taskNo) && sortNumber.equals(sortNo+"")){
                                    allocablePartList.remove(j);
                                    j--;
                                }
                            }
                        }
                    }

                    //C.获取“托盘预码放处理信息Bean”。如果入参“托盘预码放处理信息Bean列表”的长度大于“托盘预码放处理信息Bean列表长度”变量，
                    // 则取“托盘预码放处理信息Bean列表”的索引位置为“托盘预码放处理信息Bean列表长度”的元素。否则为空。
                    PalletPreStackInfo palletPreStackInfo = null;
                    if (preStackInfoList.size()>preStackInfoListLenght){
                        palletPreStackInfo = preStackInfoList.get(preStackInfoListLenght);
                    }

                    //D.设置“托盘预码放处理信息Bean列表长度”变量为入参“托盘预码放处理信息Bean列表”的长度
                    preStackInfoListLenght = preStackInfoList.size();

                    //E.如果“托盘预码放处理信息Bean”不为空，并且“托盘预码放处理信息Bean”的“处理方式”为“2立即更换托盘”，执行以下逻辑：
                    if (null != palletPreStackInfo && palletPreStackInfo.getHandleType() == 2){
                        //a.设置“更换托盘数量”累加1。
                        changePalletCount = changePalletCount+1;

                        // c.跳过当前托盘，继续尝试下一个托盘。
                        continue palletBasicLoop;
                    }

                    //F.如果“当前托盘可分配工件列表”长度为0，说明当前托盘已分配完，跳过当前托盘，继续尝试下一个托盘。
                    if (allocablePartList.size() == 0) continue palletBasicLoop;

                    //G.如果“虚拟工件”的“联抓编号”为空，跳出“多个虚拟工件循环”。
                    if (StringUtils.isEmpty(virtualPart.getJointGrabNo()))break;
                }
            }
        }

        //(16)调用“更新无法码放工件信息”方法。
        updatelimitPutPartMap(restrictedPartMap,station3);

        //(18)如果“虚拟工件Bean列表”不为空，执行以下逻辑：
        if(partArrayList != null && !partArrayList.isEmpty()){
            //①　对“虚拟工件Bean列表”进行排序，排序条件：按照“联抓编号”从大到小排序。
            partArrayList.sort(Comparator.comparing(VirtualPart::getJointGrabNo));
            //②　设置“虚拟工件Bean列表”中每个虚拟工件的“端拾器放置高度”。遍历“虚拟工件Bean列表”，执行以下逻辑：
            for (VirtualPart virtualPart : partArrayList) {
                //1)获取“当前托盘预码放高度”，通过“托盘初始预码放高度集合”获取key为当前虚拟工件Bean的“托盘编号”的数据。
                String palletBasicId = virtualPart.getPalletNo();
                Double currentPalletPreStackHeight = palletInitialPreStackHeightMap.get(palletBasicId);
                double virtualPartThickness = virtualPart.getVirtualPartHeight();
                //2)设置当前虚拟工件Bean的“端拾器放置高度”为“当前托盘预码放高度”+当前虚拟工件Bean的“虚拟工件厚度”。
                PalletType palletType = palletTypeMap.get(palletBasicId);
                double putHeight = currentPalletPreStackHeight + virtualPartThickness;
                virtualPart.setPutHeight(Math.max(putHeight, palletType.getHeight()));
                //3)将当前虚拟工件Bean的“端拾器放置高度”添加到“托盘初始预码放高度集合”中，key为当前虚拟工件Bean的“托盘编号”。
                palletInitialPreStackHeightMap.put(palletBasicId,putHeight);
            }
            //③　更新“托盘预码放处理信息Bean列表”的“对应虚拟工件Bean列表索引”，遍历“托盘预码放处理信息Bean列表”，执行以下逻辑：
            for (PalletPreStackInfo palletPreStackInfo : preStackInfoList) {
                //1)获取“原对应虚拟工件Bean列表索引”，设置为当前托盘预码放处理信息的“对应虚拟工件Bean列表索引”。
                int originalIndex = palletPreStackInfo.getVirtualPartIndex();
                //2)定义变量“新对应虚拟工件Bean列表索引”，设置为“虚拟工件Bean列表”的长度-1-“原对应虚拟工件Bean列表索引”。
                int newIndex = partArrayList.size() - 1 - originalIndex;
                //3)如果当前托盘预码放处理信息的“处理方式”为“2立即更换托盘”，设置“新对应虚拟工件Bean列表索引”为“虚拟工件Bean列表”的长度-1。
                if(palletPreStackInfo.getHandleType() == 2){
                    newIndex = partArrayList.size() - 1;
                    //4)设置当前托盘预码放处理信息的“对应虚拟工件Bean列表索引”为“新对应虚拟工件Bean列表索引”。
                    palletPreStackInfo.setVirtualPartIndex(newIndex);
                }
            }
            //④　对“托盘预码放处理信息Bean列表”进行排序，排序条件：按照“处理方式”正序排序。
            preStackInfoList.sort(Comparator.comparing(PalletPreStackInfo::getHandleType));
        }

        //(21)按托盘类型更换托盘处理。
        //①　获取“需要更换的托盘类型ID列表”。通过“按托盘类型更换托盘的托盘类型ID列表”筛选，筛选条件：托盘类型ID不在“托盘预码放处理信息Bean列表”的托盘类型ID内。
        List<String> needChangePalletTypeIDList = new ArrayList<>();
        for (String palletTypeID : palletTypeChangePalletIdList) {
            boolean isExist = false;//是否存在
            for (PalletPreStackInfo palletPreStackInfo : preStackInfoList) {
                String typeID = palletPreStackInfo.getPalletTypeID();
                if (palletTypeID.equals(typeID)){
                    isExist = true;
                    break;
                }
            }
            if (!isExist){
                needChangePalletTypeIDList.add(palletTypeID);
            }
        }

        //②　遍历“需要更换的托盘类型ID列表”，对于每条托盘类型执行以下逻辑：
        for (String palletTypeId : needChangePalletTypeIDList) {
            //1)获取“需要更换的托盘基础信息实体列表”，通过“托盘基础信息实体列表”筛选，筛选条件：“托盘基础信息实体列表”的“托盘类型ID”为当前托盘类型ID。
            List<PalletBasic> needChangePalletBasicList = new ArrayList<>();
            for (PalletBasic palletBasic : palletBasicList) {
                String typeId = palletBasic.getPallet_type_id();
                if (palletTypeId.equals(typeId)){
                    needChangePalletBasicList.add(palletBasic);
                }
            }

            //2)对“需要更换的托盘基础信息实体列表”进行排序，按照“已码放重量”倒序排序。
            needChangePalletBasicList.sort(Comparator.comparing(PalletBasic::getPalletized_weight).reversed());

            //3)调用“添加托盘预码放处理信息Bean列表”方法，方法参数说明：
            //托盘预码放处理信息Bean列表：“托盘预码放处理信息Bean列表”变量
            // 虚拟工件bean：创建空的“虚拟工件bean”实例
            // 虚拟工件bean列表：“虚拟工件Bean列表”变量
            // 托盘基础信息实体：“需要更换的托盘基础信息实体列表”的第一条数据
            // 托盘已码放工件实体：null
            // 是否需要更换托盘：true
            addPalletPreStackHandleInfo(preStackInfoList,new VirtualPart(),partArrayList,needChangePalletBasicList.get(0),null,true);
        }

        //(17)返回“虚拟工件Bean列表”。
        return partArrayList;
    }

    /**
     * 8.2.4.1.4.5.2.端拾器居中码盘尝试组装虚拟工件
     * 类路径：com.tjpd.sortingMatching.vision.returnPart.ogmp.PlanMixOGMPPalletService.java
     * 方法名称：suckerCenterTryAssemblyVirtualPart
     * 输入参数：
     * PalletBasic palletBasic //托盘基础信息实体
     * PalletPosition palletPosition //托盘位置实体
     * PalletType palletType //托盘类型实体
     * PalletPsotStackPart palletPsotStackPart //托盘已码放工件记录实体
     * List<JSONObject> assignedPartInfoList //已分配工件列表
     * List<JSONObject> needGrabPartInfoList //当前托盘可分配工件列表
     * Map<String,int[2]> limitPutPartMap //码放受限工件集合
     * List<虚拟工件Bean>//虚拟工件Bean列表
     * List<托盘预码放处理信息Bean> //托盘预码放处理信息Bean列表
     * String jointGrabNo //联抓编号
     * int virtualNum //当前联抓编号后缀顺序号
     * double putAngle //端拾器放置角度
     * String taskGroupNo //任务组编号
     * int tryCount //当前托盘端拾器旋转剩余尝试次数
     * 返回值：
     * 虚拟工件bean
     */
    public VirtualPart suckerCenterTryAssemblyVirtualPart(PalletBasic palletBasic, PalletPosition palletPosition, PalletType palletType, PalletPostStackPart palletPostStackPart,
                                                          List<JSONObject> assignedPartInfoList,List<JSONObject> needGrabPartInfoList,Map<String,int[]> limitPutPartMap,
                                                          List<VirtualPart> virtualPartList,List<PalletPreStackInfo> palletPreStackInfoList,String jointGrabNo,int virtualNum,double putAngle,String taskGroupNo,int tryCount
                                                          ){
        //(1)获取“虚拟工件Bean”。调用“尝试组装虚拟工件”方法。
        //(2)如果“虚拟工件Bean”不为空，并且“虚拟工件Bean”的“真实工件列表”不为空且数量大于0，设置“虚拟工件Bean”的“基于托盘左上角的放置点位置X坐标毫米值”和“基于托盘左上角的放置点位置Y坐标毫米值”。
        //		“基于托盘左上角的放置点位置X坐标毫米值”设置为入参“托盘类型实体”的“托盘长度”/2。
        //		“基于托盘左上角的放置点位置Y坐标毫米值”设置为入参“托盘类型实体”的“托盘宽度”/2。
        //(3)返回“虚拟工件Bean”。
        VirtualPart virtualPart = tryAssemblyVirtualPart(palletBasic,palletPosition,palletType,palletPostStackPart,assignedPartInfoList,needGrabPartInfoList,limitPutPartMap,virtualPartList,palletPreStackInfoList,jointGrabNo,virtualNum,putAngle,taskGroupNo,tryCount);
        if (virtualPart != null && virtualPart.getPartList() != null && !virtualPart.getPartList().isEmpty()){
            virtualPart.setPutX(palletType.getLength()/2);
            virtualPart.setPutY(palletType.getWidth()/2);
        }
        return virtualPart;
    }
    /**
     * 尝试组装虚拟工件
     *
     * @param palletBasic            托盘基础信息实体
     * @param palletPosition         托盘位置实体
     * @param palletType             托盘类型实体
     * @param palletPostStackPart    托盘已码放工件记录实体
     * @param assignedPartInfoList   已分配工件列表
     * @param needGrabPartInfoList   当前托盘可分配工件列表
     * @param limitPutPartMap        码放受限工件集合Map<String,int[2]>(key为“生产任务编号$$工件序号”，value为int[0]尝试次数，int[1]受限次数)
     * @param virtualPartList        虚拟工件Bean列表
     * @param palletPreStackInfoList 托盘预码放处理信息Bean列表
     * @param jointGrabNo            联抓编号
     * @param virtualNum             当前联抓编号后缀顺序号
     * @param putAngle               端拾器放置角度
     * @param taskGroupNo            任务组编号
     * @param tryCount               当前托盘端拾器旋转剩余尝试次数
     * @return
     */
    public VirtualPart tryAssemblyVirtualPart(PalletBasic palletBasic, PalletPosition palletPosition, PalletType palletType, PalletPostStackPart palletPostStackPart,
                                              List<JSONObject> assignedPartInfoList, List<JSONObject> needGrabPartInfoList, Map<String, int[]> limitPutPartMap, List<VirtualPart> virtualPartList,
                                              List<PalletPreStackInfo> palletPreStackInfoList, String jointGrabNo, int virtualNum, double putAngle, String taskGroupNo, int tryCount) {
        //(1)定义变量“虚拟工件Bean”。
        VirtualPart virtualPart = new VirtualPart();

        //(2)定义变量“是否需要更换托盘”，默认值为false。
        boolean isNeedChangePallet = false;

        //(3)获取“安全距离”，设置为入参“托盘基础信息实体”的“工件间安全距离”。
        int partInterval = palletBasic.getPart_interval();

        //(4)定义变量“虚拟工件的上方坐标”（默认值为-999999）、“虚拟工件的左侧坐标”（默认值99999）、“虚拟工件的下方坐标”（默认值为999999）、“虚拟工件的右侧坐标”（默认值为-999999）。
        double virtualPartTop = -999999;
        double virtualPartLeft = 999999;
        double virtualPartbottom = 999999;
        double virtualPartRight = -999999;

        //(5)定义变量“码放受限工件列表”List<String //生产任务编号$$工件序号>。
        List<String> restrictedPartList = new ArrayList<>();

        Double palletLength = palletType.getLength();
        Double palletWidth = palletType.getWidth();

        //(6)遍历入参“当前托盘可分配工件列表”，对于每条工件信息执行以下逻辑：
        for (int i = 0; i < needGrabPartInfoList.size(); i++) {
            JSONObject jsonObject = needGrabPartInfoList.get(i);
            Double part_thickness = jsonObject.getDouble("part_thickness");//工件厚度
            String part_flow = jsonObject.getString("part_flow");//工件流向

            JSONObject suckerPutInfo = jsonObject.getJSONObject("sucker_put_info");
            Double put_part_left = suckerPutInfo.getDouble("put_part_left");//基于0°端拾器中心工件左侧X坐标 单位mm 在中心右侧为正
            Double put_part_right = suckerPutInfo.getDouble("put_part_right");//基于0°端拾器中心工件右侧X坐标 单位mm 在中心右侧为正
            Double put_part_top = suckerPutInfo.getDouble("put_part_top");//基于0°端拾器中心工件上方Y坐标 单位mm 在中心下方为正
            Double put_part_bottom = suckerPutInfo.getDouble("put_part_bottom");//基于0°端拾器中心工件下方Y坐标 单位mm 在中心下方为正

            String task_no = jsonObject.getString("task_no");//任务编号

            JSONObject part_info = jsonObject.getJSONObject("part_info");//任务编号
            Integer sortNo = part_info.getInteger("sort_no");//工件序号
            String partModel = part_info.getString("part_model");//工件型号
            Double part_weight = jsonObject.getDouble("part_weight");//工件重量
            String casing_model = jsonObject.getString("casing_model");//套料图型号

            //①　获取“托盘剩余可预码放高度”，设置为入参“托盘类型实体”的“最大码放高度”-（入参“托盘预码放处理信息”的“预码放高度”+当前工件的“工件厚度”）。
            double palletSurplusPreStackHeight = Double.MAX_VALUE;
            if(palletType.getMax_height() != 0){
                //当最大高度不是0时再限制高度
                 palletSurplusPreStackHeight = palletType.getMax_height() - (palletPostStackPart.getPre_palletized_height() + part_thickness);
            }
            //判断是否超高：如果“托盘剩余可预码放高度”小于0，设置“托盘已码放工件实体”的“是否预码满”为“1是”，“是否需要更换托盘”为true，结束遍历。
            if (palletSurplusPreStackHeight < 0) {
                palletPostStackPart.setIs_pre_full(1);
                isNeedChangePallet = true;
                break;
            }

            //②　如果当前托盘的“码盘策略”为(“11按工件流向混码可超出单区域”或者“12按工件流向混码不可超出单区域”或者“16按工件流向混码端拾器居中码盘”)，并且当前托盘的“工件流向”不为当前工件的“工件流向”，跳过当前工件，继续尝试下一个工件
            if ((palletPosition.getPallet_strategy() == 11 || palletPosition.getPallet_strategy() == 12 || palletPosition.getPallet_strategy() == 16) && !palletizerStrategy14.isCanStack(palletBasic,null,part_flow))
                continue;

            //③　判断工件是否大于托盘，如果大于托盘跳过当前工件。
            //1)水平方向：如果当前工件的“基于端拾器中心工件左侧X坐标”减去“基于端拾器中心工件右侧X坐标”的绝对值加上2倍
            // 的“安全距离”大于托盘的长度，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            if ((Math.abs(put_part_left - put_part_right) + 2 * partInterval) > palletLength) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //2)垂直方向：如果“基于端拾器中心工件上方Y坐标”减去“基于端拾器中心工件下方Y坐标”的绝对值加上2倍的“安全距离”大于托盘的宽度，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            if ((Math.abs(put_part_top - put_part_bottom) + 2 * partInterval) > palletWidth) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //④　判断新添加实体工件后是否超出原来的虚拟工件的大小，如果超出原来的虚拟工件大小，扩大原来的虚拟工件四个方向坐标。
            // 扩大虚拟工件后（即新增加实体工件后的新虚拟工件）如果超出受限，跳过当前工件。扩大虚拟工件后（即新增加实体工件后的新虚拟工件）如果超出托盘，跳过当前实体工件。
            //1)定义并获取变量“基于端拾器中心点托盘上方最远坐标”、“基于端拾器中心点托盘右侧最远坐标”、“基于端拾器中心点托盘下方最远坐标”、“基于端拾器中心点托盘左侧最远坐标”。调用“获取托盘受限坐标”方法。
            double[] palletLimitPositions = getPalletLimitPositions(palletPosition, palletType, assignedPartInfoList, jsonObject);
            double topFarthest = palletLimitPositions[0];
            double rightFarthest = palletLimitPositions[1];
            double bottomFarthest = palletLimitPositions[2];
            double leftFarthest = palletLimitPositions[3];

            //2)判断是否右侧受限。定义变量“临时虚拟工件左侧坐标”，设置为当前工件的“基于端拾器中心工件左侧X坐标”和“虚拟工件的左侧坐标”的较小值。
            // 如果“临时虚拟工件左侧坐标”减去“安全距离”小于“基于端拾器中心点托盘左侧最远坐标”，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            double temporaryVirtualPartLeft = Math.min(put_part_left, virtualPartLeft);
            if (temporaryVirtualPartLeft - partInterval < leftFarthest) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //3)判断是否左侧受限。定义变量“临时虚拟工件右侧坐标”，设置为当前工件的“基于端拾器中心工件右侧X坐标”和“虚拟工件的右侧坐标”的较大值。
            // 如果“临时虚拟工件右侧坐标”加上“安全距离”大于“基于端拾器中心点托盘右侧最远坐标”，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            double temporaryVirtualPartRight = Math.max(put_part_right, virtualPartRight);
            if (temporaryVirtualPartRight + partInterval > rightFarthest) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //4)判断是否下方受限。定义变量“临时虚拟工件上方坐标”，设置为当前工件的“基于端拾器中心工件上方Y坐标”和“虚拟工件的上方坐标”的较大值。
            // 如果“临时虚拟工件上方坐标”加上“安全距离”大于“基于端拾器中心点托盘上方最远坐标”，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            double temporaryVirtualPartTop = Math.max(put_part_top, virtualPartTop);
            if (temporaryVirtualPartTop + partInterval > topFarthest) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //5)判断是否上方受限。定义变量“临时虚拟工件下方坐标”，设置为当前工件的“基于端拾器中心工件下方Y坐标”和“虚拟工件的下方坐标”的较小值。
            // 如果“临时虚拟工件下方坐标”减去“安全距离”小于“基于端拾器中心点托盘下方最远坐标”，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            double temporaryVirtualPartBottom = Math.min(put_part_bottom, virtualPartbottom);
            if (temporaryVirtualPartBottom - partInterval < bottomFarthest) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //6)判断临时虚拟工件横向是否超出托盘：如果“临时虚拟工件右侧坐标”减去“临时虚拟工件左侧坐标”加上2倍的“安全距离”大于托盘的长度，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            if (temporaryVirtualPartRight - temporaryVirtualPartLeft + 2 * partInterval > palletLength) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //7)判断临时虚拟工件纵向是否超出托盘：如果“临时虚拟工件上方坐标”减去“临时虚拟工件下方坐标”加上2倍的“安全距离”大于托盘的宽度，将当前工件添加到“码放受限工件列表”中，跳过当前工件，继续尝试下一个工件。
            if (temporaryVirtualPartTop - temporaryVirtualPartBottom + 2 * partInterval > palletWidth) {
                restrictedPartList.add(task_no + "$$" + sortNo);
                continue;
            }

            //⑤　更新工件历史受限信息的尝试次数。获取“工件受限信息”，通过“码放受限工件集合”获取，key为“生产任务编号”+“$$”+“工件序号”。如果“工件受限信息”存在，尝试次数+1，保存到“码放受限工件集合”中。
            limitPutPartMap.forEach((key, value) -> {
                if (key.equals(task_no + "$$" + sortNo)) {
                    value[0] = value[0] + 1;
                }
            });

            //⑥　判断托盘超数量、超高、超重。如果超限制条件，设置“是否预码满”、“是否需要更换托盘”变量。
            //1)获取“托盘剩余可预码放数量”，设置为入参“托盘类型实体”的“最大码放数量”-（入参“托盘已码放工件实体”的“预码放数量”+“虚拟工件Bean”的“真实工件列表”长度+1）。
            int palletSurplusPreStackCount = Integer.MAX_VALUE;
            if(palletType.getMax_qty() != 0){
                //当最大码放数量不是0时再限制数量
                palletSurplusPreStackCount = palletType.getMax_qty() - (palletPostStackPart.getPre_palletized_qty() + virtualPart.getPartList().size() + 1);
            }

            //2)获取“托盘剩余可预码放重量”，设置为入参“托盘类型实体”的“最大码放重量”-（入参“托盘基础信息实体”的“预码放重量”+“虚拟工件”的“虚拟工件重量”+当前工件的“工件重量”）。
            double palletSurplusPreStackWeight = Double.MAX_VALUE;
            if(palletType.getMax_weight() != 0){
                //当最大重量不是0时再限制重量
                palletSurplusPreStackWeight = palletType.getMax_weight() - (palletBasic.getPre_weight()  + part_weight);
            }

            //3)判断是否超数量、超重：
            //如果“托盘剩余可预码放数量”小于0，设置“托盘已码放工件实体”的“是否预码满”为“1是”，设置“是否需要更换托盘”为true，结束遍历。
            if (palletSurplusPreStackCount < 0) {
                palletPostStackPart.setIs_pre_full(1);
                isNeedChangePallet = true;
                break;
            }

            //如果“托盘剩余可预码放重量”小于0，设置“托盘已码放工件实体”的“是否预码满”为“1是”，设置“是否需要更换托盘”为true，跳过当前工件，继续尝试下一个工件。
            if (palletSurplusPreStackWeight < 0) {
                palletPostStackPart.setIs_pre_full(1);
                isNeedChangePallet = true;
                continue;
            }

            //所有验证已经完成，当前工件为托盘可码放的最后一个工件。如果“托盘剩余可预码放高度”等于0，或者“托盘剩余可预码放数量”等于0，
            // 或者“托盘剩余可预码放重量”等于0，设置“托盘已码放工件实体”的“是否预码满”为“1是”，“是否需要更换托盘”为true。
            if (palletSurplusPreStackHeight == 0 || palletSurplusPreStackCount == 0 || palletSurplusPreStackWeight == 0) {
                palletPostStackPart.setIs_pre_full(1);
                isNeedChangePallet = true;
            }

            //⑦　设置“虚拟工件的上方坐标、左侧坐标、下方坐标、右侧坐标”变量为“临时虚拟工件的上方坐标、左侧坐标、下方坐标、右侧坐标”。
            virtualPartTop = temporaryVirtualPartTop;
            virtualPartLeft = temporaryVirtualPartLeft;
            virtualPartbottom = temporaryVirtualPartBottom;
            virtualPartRight = temporaryVirtualPartRight;

            //⑧　设置“虚拟工件Bean”的相关属性，属性说明：
            //联抓编号：如果为空，设置为入参“联抓编号”+“_”+入参“联抓编号顺序号”。
            if (StringUtils.isEmpty(virtualPart.getJointGrabNo())) {
                virtualPart.setJointGrabNo(jointGrabNo + "_" + virtualNum);
            }

            //虚拟工件重量：累加当前工件的“工件重量”
            virtualPart.setVirtualPartWeight(virtualPart.getVirtualPartWeight() + part_weight);

            //虚拟工件厚度：如果为空，设置为当前工件的“工件厚度”
            if (virtualPart.getVirtualPartHeight() == 0) {
                virtualPart.setVirtualPartHeight(part_thickness);
            }

            //真实工件列表：添加当前工件的“生产任务编号”、“套料图型号”和“工件序号”

            Object[] realPartObj = new Object[5];
            realPartObj[0] = task_no;
            realPartObj[1] = casing_model;
            realPartObj[2] = sortNo;
            realPartObj[3] = partModel;
            virtualPart.getPartList().add(realPartObj);

            //⑨　将当前工件插入到“已分配工件列表”中。
            assignedPartInfoList.add(jsonObject);

            //⑩　更新联抓编号和分配状态。更新“托盘预分配工件实时表”的“联抓编号”为“虚拟工件Bean”的“联抓编号”、“分配状态”为“1已分配”、
            // “分配托盘位置编号”为入参“托盘位置实体”的ID、“分配托盘id”为入参“托盘基础信息实体”的ID、“托盘预码放工件信息表ID”为入参“托盘已码放工件信息ID”，
            // 更新条件：“生产任务编号”为当前工件的“生产任务编号”，“工件序号”为当前工件的“工件序号”。
            String ccsPalletNo = StringUtils.isEmpty(palletBasic.getCcs_pallet_no()) ? "" : palletBasic.getCcs_pallet_no();
            palletPreAllocatePartRealtimesService.updateJointGrabNoAndAllocated(ccsPalletNo,virtualPart.getJointGrabNo(), palletPosition.getId(), palletBasic.getId(), palletPostStackPart.getId(), task_no, sortNo);

            //⑪　更新入参“托盘基础信息实体”。更新属性说明：
            //预码放重量：累加当前工件“工件重量”
            // 预码放数量：累加1
            // 工件流向：当前工件的“工件流向”
            double value = BigDecimal.valueOf(palletBasic.getPre_weight()).add(BigDecimal.valueOf(part_weight)).setScale(2, RoundingMode.HALF_UP).doubleValue();
            palletBasic.setPre_weight(value);
            palletBasic.setPre_qty(palletBasic.getPre_qty() + 1);
            palletBasic.setPart_flow(part_flow);

            //⑫　从入参“码放受限工件集合”中删除当前工件。
            limitPutPartMap.remove(task_no + "$$" + sortNo);
        }

        //(7)调用“添加本次码放受限工件”方法。
        addLimitParts(limitPutPartMap, restrictedPartList, tryCount, isNeedChangePallet);

        //(8)更新“托盘已码放工件信息实体”。更新属性说明：
        //预码放工件数量：累加“虚拟工件Bean”的“真实工件列表”长度
        // 预码放工件高度：累加“虚拟工件Bean”的“虚拟工件厚度”
        palletPostStackPart.setPre_palletized_qty(palletPostStackPart.getPre_palletized_qty() + virtualPart.getPartList().size());
        palletPostStackPart.setPre_palletized_height(palletPostStackPart.getPre_palletized_height() + virtualPart.getVirtualPartHeight());

        //(9)如果“虚拟工件Bean”的“真实工件列表”存在数据，将“虚拟工件Bean”添加到入参“虚拟工件Bean列表”中。
        if (null != virtualPart.getPartList() && virtualPart.getPartList().size() > 0) {
            virtualPartList.add(virtualPart);
        }

        //(10)调用“添加托盘预码放处理信息Bean列表”方法。
        addPalletPreStackHandleInfo(palletPreStackInfoList, virtualPart, virtualPartList, palletBasic, palletPostStackPart, isNeedChangePallet);

        //(11)如果“虚拟工件Bean”的“真实工件列表”为空，返回“虚拟工件Bean”，结束处理。
        if (virtualPart.getPartList().isEmpty()) return virtualPart;

        //(12)计算虚拟工件在托盘中的码放位置。
        //①　计算“虚拟工件的长和宽”
        //虚拟工件的长度=“虚拟工件右侧坐标”-“虚拟工件左侧坐标”
        // 虚拟工件的宽度=“虚拟工件上方坐标”-“虚拟工件下方坐标”
        double virtualPartLenght = virtualPartRight - virtualPartLeft;
        double virtualPartwidth = virtualPartTop - virtualPartbottom;

        //②　计算“虚拟工件的中心点X，Y坐标”，
        //虚拟工件的中心点X坐标=“虚拟工件右侧坐标”-（“虚拟工件的长度”除以2）
        // 虚拟工件的中心点Y坐标=“虚拟工件上方坐标”-（“虚拟工件的宽度”除以2）
        double virtualPartCenterPointX = virtualPartRight - (virtualPartLenght / 2);
        double virtualPartCenterPointY = virtualPartTop - (virtualPartwidth / 2);

        //③　当虚拟工件的中心点放置在托盘中心点时，计算托盘的上、下、左、右坐标。
        //托盘上边坐标=“虚拟工件的中心点Y坐标”+（“托盘宽度”/2）
        // 托盘下边坐标=“虚拟工件的中心点Y坐标”-（“托盘宽度”/2）
        // 托盘左边坐标=“虚拟工件的中心点X坐标”-（“托盘长度”/2）
        // 托盘右边坐标=“虚拟工件的中心点X坐标”+（“托盘长度”/2）
        double palletTop = virtualPartCenterPointY + (palletWidth / 2);
        double palletBottom = virtualPartCenterPointY - (palletWidth / 2);
        double palletLeft = virtualPartCenterPointX - (palletLength / 2);
        double palletRight = virtualPartCenterPointX - (palletLength / 2);

        //④　计算“托盘上、下、左、右超出距离”。
        double[] palletLimitPositions = getPalletLimitPositions(palletPosition, palletType, assignedPartInfoList, null);
        double topFarthest = palletLimitPositions[0];
        double rightFarthest = palletLimitPositions[1];
        double bottomFarthest = palletLimitPositions[2];
        double leftFarthest = palletLimitPositions[3];

        //托盘上边超出距离，如果“托盘上边坐标”大于“基于端拾器中心点托盘上方最远坐标”，设置为“托盘上边坐标”减去“基于端拾器中心点托盘上方最远坐标”。否则，设置为0。
        double palletTopExceedDistance = 0.0;
        if (palletTop > topFarthest) {
            palletTopExceedDistance = palletTop - topFarthest;
        }

        //托盘下边超出距离，如果“托盘下边坐标”小于“基于端拾器中心点托盘下方最远坐标”，设置为“基于端拾器中心点托盘下方最远坐标”减去“托盘下边坐标”。否则，设置为0。
        double palletBottomExceedDistance = 0.0;
        if (palletBottom < bottomFarthest) {
            palletBottomExceedDistance = bottomFarthest - palletBottom;
        }

        //托盘左边超出距离，如果“托盘左边坐标”小于“基于端拾器中心点托盘左侧最远坐标”，设置为“基于端拾器中心点托盘左侧最远坐标”减去“托盘左边坐标”。否则，设置为0。
        double palletLeftExceedDistance = 0.0;
        if (palletLeft < leftFarthest) {
            palletLeftExceedDistance = leftFarthest - palletBottom;
        }

        //托盘右边超出距离，如果“托盘右边坐标”大于“基于端拾器中心点托盘右侧最远坐标”，设置为“托盘右边坐标”减去“基于端拾器中心点托盘右侧最远坐标”。否则，设置为0。
        double palletRightExceedDistance = 0.0;
        if (palletRight > rightFarthest) {
            palletRightExceedDistance = palletRight - rightFarthest;
        }

        //⑤　根据“托盘上、下、左、右超出距离”，计算托盘的上、下、左、右坐标。
        //托盘上边坐标=“托盘上边坐标”-“托盘上边超出距离”+“托盘下边超出距离”
        // 托盘左边坐标=“托盘左边坐标”+“托盘左边超出距离”-“托盘右边超出距离”
        palletTop = palletTop - palletTopExceedDistance + palletBottomExceedDistance;
        palletLeft = palletLeft + palletLeftExceedDistance - palletRightExceedDistance;

        //(13)设置“虚拟工件”的属性，具体说明如下：
        //任务组编号：入参“任务组编号”
        // 基于视觉基准点的抓取点位置x坐标：入参“当前托盘可分配工件列表”第一条数据的“基于视觉基准点的抓取点位置X坐标”
        // 基于视觉基准点的抓取点位置y坐标：入参“当前托盘可分配工件列表”第一条数据的“基于视觉基准点的抓取点位置Y坐标”
        // 抓取工件前端拾器旋转角度：入参“当前托盘可分配工件列表”第一条数据的“抓取工件前端拾器顺时针旋转角度”
        // 抓取工件前端拾器相对于钢板底部的高度：入参“当前托盘可分配工件列表”第一条数据的“抓取工件前端拾器相对于钢板底部的高度”
        // 托盘位置编号：入参“托盘基础信息实体”的“托盘位置ID”
        // 托盘顺序号：入参“托盘位置实体”的“托盘位置简称”
        // 托盘已码放工件记录id：入参“托盘已码放工件记录id”
        // 托盘是否第一次使用：如果入参“托盘基础信息实体”的“预码放数量”等于“虚拟工件bean”的“真实工件列表”长度，设置为“1是”。否则，设置为“0否”。
        // 托盘编号：入参“托盘基础信息实体”的“托盘编号”
        // 放置工件前端拾器旋转角度：入参“端拾器放置角度”
        // 基于托盘左上角的放置点位置X坐标毫米值：负的“托盘左侧坐标”
        // 基于托盘左上角的放置点位置Y坐标毫米值：“托盘上方坐标”
        // 端拾器放置高度：max（入参“托盘预码放处理信息Bean”的“预码放高度”，“托盘类型实体”的“托盘边框高度”）
        JSONObject jsonObject = needGrabPartInfoList.get(0).getJSONObject("sucker_grab_info");
        Double grabSteelXMm = jsonObject.getDouble("grab_steel_x_mm");//基于视觉基准点的抓取点位置X坐标 单位mm
        Double grabSteelYMm = jsonObject.getDouble("grab_steel_y_mm");//基于视觉基准点的抓取点位置Y坐标 单位mm
        Double grabRotationAngle = jsonObject.getDouble("grab_rotation_angle");//抓取工件前端拾器顺时针旋转角度
        Double grabHeight = jsonObject.getDouble("grab_height");//抓取工件前端拾器相对于钢板底部的高度，即工件的厚度mm值

        virtualPart.setTaskGroupNo(taskGroupNo);
        virtualPart.setGrabSteelX(grabSteelXMm);
        virtualPart.setGrabSteelY(grabSteelYMm);
        virtualPart.setGrabRotationAngle(grabRotationAngle);
        virtualPart.setGrabHeight(grabHeight);
        virtualPart.setPalletPositionNo(palletBasic.getPallet_position_id());
        virtualPart.setPalletShortName(Integer.parseInt(palletPosition.getPallet_short_name()));
        virtualPart.setPalletPostStackPartId(palletPostStackPart.getId());
        if (palletBasic.getPre_qty() == virtualPart.getPartList().size()) {
            virtualPart.setIsFirstUsed(1);
        } else {
            virtualPart.setIsFirstUsed(0);
        }
        virtualPart.setPalletNo(palletBasic.getPallet_no());
        virtualPart.setPutRotationAngle(putAngle);
        virtualPart.setPutX(-palletLeft);
        virtualPart.setPutY(palletTop);
        virtualPart.setPutHeight(Math.max(palletPostStackPart.getPre_palletized_height(), palletType.getHeight()));

        //(14)返回“虚拟工件Bean”。
        return virtualPart;
    }


    /**
     * 获取托盘受限位置
     *
     * @param palletPosition       托盘位置配置实体
     * @param palletType           托盘类型实体
     * @param assignedPartInfoList 已分配工件列表
     * @param assignPartInfo       当前尝试的工件信息
     * @return
     */
    public double[] getPalletLimitPositions(PalletPosition palletPosition, PalletType palletType, List<JSONObject> assignedPartInfoList, JSONObject assignPartInfo) {
        if (null == assignPartInfo) {
            assignPartInfo = assignedPartInfoList.get(0);
        }

        //(1)获取“端拾器的长度”和“端拾器的宽度”，设置为入参“当前尝试的工件信息”的“端拾器吸盘和主体长度”和“端拾器吸盘和主体宽度”。
        JSONObject suckerPutInfo = assignPartInfo.getJSONObject("sucker_put_info");
        Double suckerLength = suckerPutInfo.getDouble("sucker_length");//0°端拾器吸盘和主体长度 单位mm
        Double suckerWidth = suckerPutInfo.getDouble("sucker_width");//0°端拾器吸盘和主体宽度 单位mm

        //(2)获取基于端拾器中心的“端拾器和工件上方、下方、左侧、右侧坐标”，基础值为：
        //端拾器和工件上方坐标=“端拾器的宽度”/2
        double putPartTop = suckerWidth / 2;

        //端拾器和工件下方坐标=取负的“端拾器和工件上方坐标”
        double putPartBottom = -putPartTop;

        //端拾器和工件右侧坐标=“端拾器的长度”/2
        double putPartRight = suckerLength / 2;

        //端拾器和工件左侧坐标=取负的“端拾器和工件右侧坐标”
        double putPartLeft = -putPartRight;

        //(3)定义变量“影响端拾器外形的工件信息列表”，将入参“已分配工件列表”按项全部添加到“影响端拾器外形的工件信息列表”中，然后将入参“当前尝试的工件信息”添加到“影响端拾器外形的工件信息列表”中。
        List<JSONObject> effectToolingAppearancePartList = new ArrayList<>();
        effectToolingAppearancePartList.addAll(assignedPartInfoList);
        effectToolingAppearancePartList.add(assignPartInfo);

        //(4)根据工件信息调整“端拾器和工件上方、下方、左侧、右侧坐标”。遍历入参“影响端拾器外形的工件信息列表”，对于每条工件信息执行以下逻辑：
        for (int i = 0; i < effectToolingAppearancePartList.size(); i++) {
            JSONObject jsonObject = effectToolingAppearancePartList.get(i).getJSONObject("sucker_put_info");

            Double put_part_left = jsonObject.getDouble("put_part_left");//基于0°端拾器中心工件左侧X坐标 单位mm 在中心右侧为正
            Double put_part_right = jsonObject.getDouble("put_part_right");//基于0°端拾器中心工件右侧X坐标 单位mm 在中心右侧为正
            Double put_part_top = jsonObject.getDouble("put_part_top");//基于0°端拾器中心工件上方Y坐标 单位mm 在中心下方为正
            Double put_part_bottom = jsonObject.getDouble("put_part_bottom");//基于0°端拾器中心工件下方Y坐标 单位mm 在中心下方为正

            //①　如果当前工件的“基于端拾器中心工件左侧X坐标”小于“端拾器和工件左侧坐标”，设置“端拾器和工件左侧坐标”为当前工件的“基于端拾器中心工件左侧X坐标”。
            if (put_part_left < putPartLeft) {
                putPartLeft = put_part_left;
            }

            //②　如果当前工件的“基于端拾器中心工件右侧X坐标”大于“端拾器和工件右侧坐标”，设置“端拾器和工件右侧坐标”为当前工件的“基于端拾器中心工件右侧X坐标”。
            if (put_part_right > putPartRight) {
                putPartRight = put_part_right;
            }

            //③　如果当前工件的“基于端拾器中心工件上方Y坐标”大于“端拾器和工件上方坐标”，设置“端拾器和工件上方坐标”为当前工件的“基于端拾器中心工件上方Y坐标”。
            if (put_part_top > putPartTop) {
                putPartTop = put_part_top;
            }

            //④　如果当前工件的“基于端拾器中心工件下方Y坐标”小于“端拾器和工件下方坐标”，设置“端拾器和工件下方坐标”为当前工件的“基于端拾器中心工件下方Y坐标”。
            if (put_part_bottom < putPartBottom) {
                putPartBottom = put_part_bottom;
            }
        }

        //(5)获取“托盘长度”和“托盘宽度”，通过入参“托盘类型实体”获取。
        Double palletLength = palletType.getLength();
        Double palletWidth = palletType.getWidth();

        //(6)定义返回变量“基于端拾器中心点托盘上方最远坐标”（默认值为999999）、“基于端拾器中心点托盘左侧最远坐标”（默认值为-999999）、
        // “基于端拾器中心点托盘下方最远坐标”（默认值为-999999）、“基于端拾器中心点托盘右侧最远坐标”（默认值为999999）。
        double topFarthest = 999999;
        double leftFarthest = -999999;
        double bottomFarthest = -999999;
        double rightFarthest = 999999;

        //(7)根据中心点受限，计算相对于端拾器中心点托盘边缘坐标。通过入参“托盘位置实体”获取基于托盘原点的“端拾器中心点可达左侧x坐标”、
        // “端拾器中心点可达右侧x坐标”、“端拾器中心点可达上方y坐标”、“端拾器中心点可达下方y坐标”。
        Double centerReachLeft = palletPosition.getCenter_reach_left();
        Double centerReachRight = palletPosition.getCenter_reach_right();
        Double centerReachTop = palletPosition.getCenter_reach_top();
        Double centerReachBottom = palletPosition.getCenter_reach_bottom();

        //①　如果“端拾器中心点可达左侧x坐标”不为0或者“端拾器中心点可达右侧x坐标”不为0，说明端拾器中心点横向受限，需要计算“基于端拾器中心点托盘左侧最远坐标”和“基于端拾器中心点托盘右侧最远坐标”。
        if (centerReachLeft != 0 || centerReachRight != 0) {
            //如果“端拾器中心点可达右侧x坐标”+“基于端拾器中心点托盘左侧最远坐标”小于0，更新“基于端拾器中心点托盘左侧最远坐标”为取负的“端拾器中心点可达右侧x坐标”
            if (centerReachRight + leftFarthest < 0) {
                leftFarthest = -centerReachRight;
            }

            //如果“托盘长度”-“端拾器中心点可达左侧x坐标”小于“基于端拾器中心点托盘右侧最远坐标”，更新“基于端拾器中心点托盘右侧最远坐标”为“托盘长度”-“端拾器中心点可达左侧x坐标”。
            if (palletLength - centerReachLeft < rightFarthest) {
                rightFarthest = palletLength - centerReachLeft;
            }
        }

        //②　如果“端拾器中心点可达上方y坐标”不为0或者“端拾器中心点可达下方y坐标”不为0，说明端拾器中心点纵向受限，需要计算“基于端拾器中心点托盘上方最远坐标”和“基于端拾器中心点托盘下方最远坐标”。
        if (centerReachTop != 0 || centerReachBottom != 0) {
            //如果（“端拾器中心点可达上方y坐标”-“托盘宽度”）大于“基于端拾器中心点托盘下方最远坐标”，更新“基于端拾器中心点托盘下方最远坐标”为“端拾器中心点可达上方y坐标”-“托盘宽度”
            if (centerReachTop - palletWidth > bottomFarthest) {
                bottomFarthest = centerReachTop - palletWidth;
            }

            //如果“端拾器中心点可达下方y坐标”小于“基于端拾器中心点托盘上方最远坐标”，更新“基于端拾器中心点托盘上方最远坐标”为“端拾器中心点可达下方y坐标”。
            if (centerReachBottom < topFarthest) {
                topFarthest = centerReachBottom;
            }
        }

        //(8)根据边缘受限，计算相对于端拾器中心点托盘边缘坐标。通过入参“托盘位置实体”获取基于托盘原点的“端拾器边缘可达左侧x坐标”、“端拾器边缘可达右侧x坐标”、“端拾器边缘可达上方y坐标”、“端拾器边缘可达下方y坐标”。
        double edgeReachLeft = palletPosition.getEdge_reach_left();
        double edgeReachRight = palletPosition.getEdge_reach_right();
        double edgeReachTop = palletPosition.getEdge_reach_top();
        double edgeReachBottom = palletPosition.getEdge_reach_bottom();

        //①　如果“端拾器边缘可达左侧x坐标”不为0或者“端拾器边缘可达右侧x坐标”不为0，说明端拾器边缘横向受限，需要计算“基于端拾器中心点托盘左侧最远坐标”和“基于端拾器中心点托盘右侧最远坐标”。
        if (edgeReachLeft != 0 || edgeReachRight != 0) {
            //如果“端拾器和工件右侧坐标”-“端拾器边缘可达右侧x坐标”大于“基于端拾器中心点托盘左侧最远坐标”，更新“基于端拾器中心点托盘左侧最远坐标”为“端拾器和工件右侧坐标”-“端拾器边缘可达右侧x坐标”。
            if (putPartRight - edgeReachRight > leftFarthest) {
                leftFarthest = putPartRight - edgeReachRight;
            }

            //如果“托盘长度”-“端拾器边缘可达左侧x坐标”+“端拾器和工件左侧坐标”小于“基于端拾器中心点托盘右侧最远坐标”，
            // 更新“基于端拾器中心点托盘右侧最远坐标”为“托盘长度”-“端拾器边缘可达左侧x坐标”+“端拾器和工件左侧坐标”。
            if (palletLength - edgeReachLeft + putPartLeft < rightFarthest) {
                rightFarthest = palletLength - edgeReachLeft + putPartLeft;
            }
        }

        //②　如果“端拾器边缘可达上方y坐标”不为0或者“端拾器边缘可达下方y坐标”不为0，说明端拾器边缘纵向受限，计算“基于端拾器中心点托盘上方最远坐标”和“基于端拾器中心点托盘下方最远坐标”。
        if (edgeReachTop != 0 || edgeReachBottom != 0) {
            //计算“基于端拾器中心点托盘上方最远坐标”。如果“端拾器边缘可达下方y坐标”+“端拾器和工件下方坐标”小于“基于端拾器中心点托盘上方最远坐标”，
            // 更新“基于端拾器中心点托盘上方最远坐标”为“端拾器边缘可达下方y坐标”+“端拾器和工件下方坐标”。
            if (edgeReachBottom + putPartBottom < topFarthest) {
                topFarthest = edgeReachBottom + putPartBottom;
            }

            //计算“基于端拾器中心点托盘下方最远坐标”。如果“端拾器和工件上方坐标”+“端拾器边缘可达上方y坐标”-“托盘宽度”大于“基于端拾器中心点托盘下方最远坐标”，
            // 更新“基于端拾器中心点托盘下方最远坐标”为“端拾器和工件上方坐标”+“端拾器边缘可达上方y坐标”-“托盘宽度”。
            if (putPartTop + edgeReachTop - palletWidth > bottomFarthest) {
                bottomFarthest = putPartTop + edgeReachTop - palletWidth;
            }
        }

        //(9)将“基于端拾器中心点托盘上方最远坐标”、“基于端拾器中心点托盘右侧最远坐标”、“基于端拾器中心点托盘下方最远坐标”、“基于端拾器中心点托盘左侧最远坐标”添加到返回值中，并返回。
        double[] returnData = new double[4];
        returnData[0] = topFarthest;
        returnData[1] = rightFarthest;
        returnData[2] = bottomFarthest;
        returnData[3] = leftFarthest;

        return returnData;
    }


    /**
     * 添加本次码放受限工件
     *
     * @param limitPartMap   码放受限工件集合
     * @param limitPartList  本次码放受限工件列表
     * @param tryCount       端拾器旋转剩余尝试次数
     * @param isChangePallet 是否需要更换托盘
     */
    public void addLimitParts(Map<String, int[]> limitPartMap, List<String> limitPartList, int tryCount, boolean isChangePallet) {
        //(1)遍历入参“本次码放受限工件列表”，执行以下逻辑：
        for (String limitPart : limitPartList) {
            //①　定义变量“码放受限工件value”int[2]，默认值为{0,0}。如果入参“码放受限工件集合”的key包含当前工件，设置“码放受限工件value”变量为对应的value值。
            int[] stackRestrictedPartValue = new int[2];

            if (limitPartMap.containsKey(limitPart)) {
                stackRestrictedPartValue = limitPartMap.get(limitPart);
            }

            //②　设置“码放受限工件value”变量的int[0]和int[1]都累加1。
            stackRestrictedPartValue[0] = stackRestrictedPartValue[0] + 1;
            stackRestrictedPartValue[1] = stackRestrictedPartValue[1] + 1;

            //③　如果入参“是否需要更换托盘”为true，设置“码放受限工件value”变量的int[0]累加入参“端拾器旋转剩余尝试次数”。
            if (isChangePallet) {
                stackRestrictedPartValue[0] = stackRestrictedPartValue[0] + tryCount;
            }

            //④　将当前工件的“码放受限工件value”添加到入参“码放受限工件集合”中。
            limitPartMap.put(limitPart, stackRestrictedPartValue);
        }
    }


    /**
     * 添加托盘预码放处理信息Bean列表
     *
     * @param palletPreStackInfoList 托盘预码放处理信息Bean列表
     * @param virtualPart            虚拟工件bean
     * @param virtualPartList        虚拟工件bean列表
     * @param palletBasic            托盘基础信息实体
     * @param palletPostStackPart    托盘已码放工件实体
     * @param isChangePallet         是否需要更换托盘
     */
    public void addPalletPreStackHandleInfo(List<PalletPreStackInfo> palletPreStackInfoList, VirtualPart virtualPart, List<VirtualPart> virtualPartList,
                                            PalletBasic palletBasic, PalletPostStackPart palletPostStackPart, boolean isChangePallet) {
        //(1)如果入参“虚拟工件bean”的“真实工件列表”存在数据，执行以下逻辑：
        if (null != virtualPart.getPartList() && virtualPart.getPartList().size() > 0) {
            //①　创建用于更新托盘预码放信息的“托盘预码放处理信息Bean”实体，设置属性说明：
            //对应虚拟工件Bean列表索引：设置为“虚拟工件bean列表”的长度-1
            // 联抓编号：入参“虚拟工件bean”的“联抓编号”
            // 托盘编号：入参“托盘基础信息实体”的“托盘编号”
            // 托盘位置编号：入参“托盘基础信息实体”的“托盘位置ID”
            // 托盘类型ID：入参“托盘基础信息实体”的“托盘类型ID”
            // 工件位置号：1
            // 预码放高度：入参“托盘已码放工件实体”的“预码放工件高度”
            // 预码放数量：入参“托盘基础信息实体”的“预码放数量”
            // 预码放重量：入参“托盘基础信息实体”的“预码放重量”
            // 是否预码满：入参“托盘已码放工件实体”的“是否预码满”
            // 处理方式：1更新托盘预码放信息
            //工件流向：如果入参“托盘基础信息实体”的“码盘策略”为(“11按工件流向混码可超出单区域”或者“12按工件流向混码不可超出单区域”或者“16按工件流向混码端拾器居中码盘”)，设置为入参“虚拟工件bean”的“真实工件列表”第一条数据的“工件流向”。否则，设置为null。
            PalletPreStackInfo palletPreStackInfo = new PalletPreStackInfo();
            palletPreStackInfo.setVirtualPartIndex(virtualPartList.size() - 1);
            palletPreStackInfo.setJointGrabNo(virtualPart.getJointGrabNo());
            palletPreStackInfo.setPalletNo(palletBasic.getPallet_no());
            palletPreStackInfo.setPalletPositionNo(palletBasic.getPallet_position_id());
            palletPreStackInfo.setPalletTypeID(palletBasic.getPallet_type_id());
            palletPreStackInfo.setPartPositionNo(1);
            palletPreStackInfo.setIsPreFull(palletPostStackPart.getIs_pre_full());
            palletPreStackInfo.setHandleType(1);
            if (palletBasic.getPallet_strategy() == 11 || palletBasic.getPallet_strategy() == 12 || palletBasic.getPallet_strategy() == 16) {
                // List<Object[]> partList = virtualPart.getPartList();
                // Object[] objects = partList.get(0);
                palletPreStackInfo.setPartFlow(palletBasic.getPart_flow());

            }else {
                palletPreStackInfo.setPartFlow(null);
            }

            //②　将用于更新托盘预码放信息的“托盘预码放处理信息Bean”实体添加到入参“托盘预码放处理信息Bean列表”中。
            palletPreStackInfoList.add(palletPreStackInfo);
        }
        //(2)如果入参“是否需要更换托盘”为“true”，执行以下逻辑：
        if (isChangePallet) {
            //①　创建变量“托盘预码放处理信息Bean”。属性值说明：
            //对应虚拟工件Bean列表索引：如果入参“虚拟工件bean列表”不为空，设置为“虚拟工件bean列表”的长度-1。否则，设置为0。
            // 托盘位置编号：入参“托盘基础信息实体”的“托盘位置ID”
            // 托盘类型ID：入参“托盘基础信息实体”的“托盘类型ID”
            // 处理方式：2立即更换托盘
            PalletPreStackInfo newPalletPreStackInfo = new PalletPreStackInfo();
            if (!virtualPartList.isEmpty()) {
                newPalletPreStackInfo.setVirtualPartIndex(virtualPartList.size() - 1);
            } else {
                newPalletPreStackInfo.setVirtualPartIndex(0);
            }

            newPalletPreStackInfo.setPalletPositionNo(palletBasic.getPallet_position_id());
            newPalletPreStackInfo.setPalletTypeID(palletBasic.getPallet_type_id());
            newPalletPreStackInfo.setHandleType(2);

            //②　将“托盘预码放处理信息Bean”变量，添加到入参“托盘预码放处理信息Bean列表”中。
            palletPreStackInfoList.add(newPalletPreStackInfo);
        }
    }

    /**
     * 更新无法码放工件信息
     * @param limitPutPartMap  码放受限工件集合
     * @param station3         三级工位实体
     */
    public void updatelimitPutPartMap(Map<String,int[]> limitPutPartMap,Station station3){
        String stationNo = station3.getId();

        //(1)如果入参“码放受限工件集合”为空，结束处理。
        if (null == limitPutPartMap)return;

        //(2)遍历“码放受限工件集合”，对于每条工件执行以下逻辑：
        limitPutPartMap.forEach((key,value)->{
            String[] split = key.split("\\$\\$");
            String taskNo = split[0];
            String sortNo = split[1];


           //①　如果当前记录value中的int[1]受限次数与int[0]尝试次数不相同，跳过当前工件，继续遍历下一个工件。
            if (value[1] != value[0])return;

            //②　更新“托盘预分配工件实时表”的“分配状态”为“2无法分配”、“分拣状态”为“3无法分拣”，更新条件：“生产任务编号”为当前记录key中的“生产任务编号”，
            // “工件序号”为当前记录key中的“工件序号”。key的规则为“生产任务编号”+“$$”+“工件序号”
            palletPreAllocatePartRealtimesService.updateAllocatedAndStatus(taskNo,sortNo);

            //③　更新“分拣/码盘结果工件记录表”的“分拣状态”为“7行程受限无法抓取”、“结束时间”为当前系统时间，更新条件：“机器人/桁架”为入参“三级工位实体”的“工位编号”、
            // “数据类型”为“2分拣+码盘记录”、“分拣状态”为“-1未分拣”、“生产任务编号”为当前记录key中的“生产任务编号”、“工件序号”为当前记录key中的“工件序号”。
            sortingResultPartsService.updateData(stationNo,taskNo,sortNo);
        });
    }

}
