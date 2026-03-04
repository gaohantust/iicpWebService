package com.tjpd.sortingMatching.ccs.receiveTask.controller;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.system.service.DictionaryService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.domain.PalletPreAllocatePartHistories;
import com.tjpd.sortingMatching.PalletPreAllocatePartHistories.service.PalletPreAllocatePartHistoriesService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.domain.UnSortPartsTemp;
import com.tjpd.sortingMatching.ccs.unSortPartsTemp.service.UnSortPartsTempService;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.domain.GotPositionNotReturnResult;
import com.tjpd.sortingMatching.gotPositionNotReturnResult.service.GotPositionNotReturnResultService;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/receiveTaskPartsController")
public class ReceiveTaskPartsController extends BaseController<TaskParts> {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(ReceiveTaskPartsController.class);//新增
    private final LogService logService = new LogService();

    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;
    @Autowired
    private ReceiveTaskService receiveTaskService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private UnSortPartsTempService unSortPartsTempService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private PalletPreAllocatePartHistoriesService palletPreAllocatePartHistoriesService;
    @Autowired
    private StationService stationService;
    @Autowired
    private DictionaryService dictionaryService;
    @Autowired
    private GotPositionNotReturnResultService gotPositionNotReturnResultService;

    @Override
    public BaseService<TaskParts> getService() {
        return receiveTaskPartsService;
    }
    @RequestMapping("/findDetails.do")
    @ResponseBody
        public String findDetails(@RequestBody Map<String,Object> params) {
        return  JSONUtil.getJson(receiveTaskPartsService.findDetails(params));
    }

    @RequestMapping("/deletePart.do")
    @ResponseBody
    public int deletePart(@RequestBody JSONObject jsonObject) {
        String logStationNo = "TZJX";
        HashMap<String, Object> keyFieldsMap = new HashMap<>();
        String task_no = jsonObject.getString("task_no");
        String casing_model = jsonObject.getString("casing_model");
        Integer sortNumber = jsonObject.getInteger("sort_number");
        String part_model = jsonObject.getString("part_model");
        String size_type_name = jsonObject.getString("size_type_name");
        keyFieldsMap.put("MODULE", "套料图变更历史");
        keyFieldsMap.put("TASK_NO", task_no);
        keyFieldsMap.put("CASING_MODEL", casing_model);
        keyFieldsMap.put("SORT_NUMBER", sortNumber);
        keyFieldsMap.put("PART_MODEL", part_model);
        keyFieldsMap.put("SIZE_TYPE_NO", size_type_name);
        UnSortPartsTemp unSortPartsTemp = new UnSortPartsTemp();
        Tasks task = receiveTaskService.findByField("task_no", task_no);
        int taskStatus = task.getTask_status();
        PalletPreAllocatePartRealtimes palletPreAllocatePartRealtimes = null;
        if(taskStatus != -1){
            palletPreAllocatePartRealtimes = palletPreAllocatePartRealtimesService.queryByCasingAndSortNumber(casing_model, sortNumber);
            if (palletPreAllocatePartRealtimes != null) {
                int partStatus = palletPreAllocatePartRealtimes.getStatus();
                String palletPartStatus = dictionaryService.replace("pallet_part_status", StringUtils.getStringValue(partStatus));
                keyFieldsMap.put("SORTED_STATE", palletPartStatus);
                BeanUtils.copyProperties(palletPreAllocatePartRealtimes, unSortPartsTemp);
            }else {
                //实时表中没有的话去历史表找
                PalletPreAllocatePartHistories palletPreAllocatePartHistories = palletPreAllocatePartHistoriesService.findByTaskNoAndSortNumber(task_no, sortNumber);
                if (palletPreAllocatePartHistories != null){
                    PalletPreAllocatePartRealtimes allocatePartRealtimes = new PalletPreAllocatePartRealtimes();
                    BeanUtils.copyProperties(palletPreAllocatePartHistories,allocatePartRealtimes);
                    palletPreAllocatePartRealtimes = allocatePartRealtimes;
                    //其实我感觉不用存也可以
                    palletPreAllocatePartRealtimesService.save(palletPreAllocatePartRealtimes);
                    BeanUtils.copyProperties(palletPreAllocatePartHistories, unSortPartsTemp);
                }else {
//                    return 2;//高强钢项目，赵总提出无论预分配表是否存在这个工件都能删除任务工件，所以在2025-08-29注释掉此代码
                }
            }
        }

        try {
            //PalletPreAllocatePartRealtimes preAllocatePartRealtimes = palletPreAllocatePartRealtimesService.queryByTaskNoAndSortNumber(task_no, sortNumber);
            if (palletPreAllocatePartRealtimes != null){
                String requestId = palletPreAllocatePartRealtimes.getRequest_id();
                if (StringUtils.isNotEmpty(requestId)){
                    GotPositionNotReturnResult gotPositionNotReturnResult = gotPositionNotReturnResultService.findByID(requestId);
                    if (gotPositionNotReturnResult != null){
                        return 0;
                    }
                }
            }
            log.info(logService.formatMap("人工删除任务工件", logStationNo, null, keyFieldsMap));
            //①　声明“是否需要插入临时表”变量。Int(0 默认未设置，1实际钢板分拣有正在分拣中的任务，2 虚拟钢板有正在分拣中的任务)
            int isNeedInsertTempTable = 0;
            //②　判断要删除工件是否是正在分拣中的实物钢板或虚拟钢板。
            // 首先判断当前任务编号对应的“任务状态”是否为“1（执行中）”，如果是“1（执行中）”,则给“是否需要插入临时表”变量赋值为“1”，如果不是“1（执行中）”，
            // 则根据任务编号和工件序号通过“虚拟托盘基础信息表”和“虚拟托盘工件表”联表查询，获取“状态”，如果是“5（码盘进行中）”，则给“是否需要插入临时表”变量赋值为“2”。
            if (taskStatus == 1) {
                isNeedInsertTempTable = 1;
            } else {
                List<Map<String, Object>> mapList = virtualPalletsService.queryByTaskNoAndSortNumber(task_no, sortNumber);
                if (mapList.size() > 0) {
                    Map<String, Object> map = mapList.get(0);
                    int status = StringUtils.getIntegerValue(map.get("status"));
                    if (status == 5) {
                        isNeedInsertTempTable = 2;
                    }
                }
            }
            //③　插入“不分拣工件临时表”。
            // 如果“是否需要插入临时表”为“1”。则将任务编号、工件序号和工件型号插入到“不分拣工件临时表”。
            //如果“是否需要插入临时表”为“2”。则将任务编号、工件序号和工件型号,虚拟托盘基础表id和虚拟托盘放置工件序号，插入到“不分拣工件临时表”。
            List<Map<String, Object>> mapList = virtualPalletsService.queryByTaskNoAndSortNumber(task_no, sortNumber);
            if (isNeedInsertTempTable == 1) {
               /* unSortPartsTemp.setTask_no(task_no);
                unSortPartsTemp.setSort_number(sortNumber);
                unSortPartsTemp.setPart_model(part_model);
                unSortPartsTemp.setGrab_type(palletPreAllocatePartRealtimes.getGrab_type());
                unSortPartsTemp.setSort_station(palletPreAllocatePartRealtimes.getSort_station());*/
                unSortPartsTempService.save(unSortPartsTemp);
            } else if (isNeedInsertTempTable == 2) {
               /* unSortPartsTemp.setTask_no(task_no);
                unSortPartsTemp.setSort_number(sortNumber);
                unSortPartsTemp.setPart_model(part_model);
                unSortPartsTemp.setGrab_type(palletPreAllocatePartRealtimes.getGrab_type());
                unSortPartsTemp.setSort_station(palletPreAllocatePartRealtimes.getSort_station());*/
                if (mapList.size() > 0){
                    Map<String, Object> map = mapList.get(0);
                    unSortPartsTemp.setVirtual_pallet_id(StringUtils.getStringValue(map.get("virtual_pallet_id")));
                    unSortPartsTemp.setNew_sort_number(StringUtils.getIntegerValue(map.get("new_sort_number")));
                }
                unSortPartsTempService.save(unSortPartsTemp);
            }
            /**
             * 2024 03 05 调整
             * ④根据任务编号和原钢板上工件序号为当前工件序号，通过“虚拟托盘基础信息表”和“虚拟托盘工件表”联表查询，如果工件存在则从“虚拟托盘工件”删除对应数据。
             * 如果“虚拟托盘工件表”中当前托盘编号已没有任何工件，需要删除“虚拟托盘基础信息表”相关批次数据。
             */
            if (mapList.size() > 0){
                String id = StringUtils.getStringValue(mapList.get(0).get("vppid"));
                String virtual_pallet_id = StringUtils.getStringValue(mapList.get(0).get("virtual_pallet_id"));
                virtualPalletPartsService.delete(id);
                List<VirtualPalletParts> palletPartsList = virtualPalletPartsService.findListByField("virtual_pallet_id", virtual_pallet_id);
                if (palletPartsList.size() == 0){
                    virtualPalletsService.delete(virtual_pallet_id);
                }
            }else {
                log.debug(logService.formatMap("无法根据任务编号和工件序号从“虚拟托盘工件”中查询到数据", logStationNo, null, keyFieldsMap));
            }

            //⑤　处理托盘预分配工件实时表”和“生产任务子表”。首先根据任务编号和工件序号从“托盘预分配工件实时表”删除对应工件，其次从“生产任务子表”删除对应工件。
            palletPreAllocatePartRealtimesService.deleteByTaskNoAndSortNumber(task_no, sortNumber);
            receiveTaskPartsService.deleteByTaskNoAndSortNumber(task_no, sortNumber);
        } catch (Exception e) {
            keyFieldsMap.put("ERROR",e.getMessage());
            log.error(logService.formatMap("人工删除任务工件处理异常", logStationNo, null, keyFieldsMap));
            logException(logStationNo,e,"人工删除任务工件处理异常",1,keyFieldsMap, null,null);
        }
        return 1;
    }
    @RequestMapping("/deleteParts.do")
    @ResponseBody
    public void deletePart(@RequestBody JSONArray data) {
        for (int i = 0; i < data.size(); i++) {
            JSONObject object = data.getJSONObject(i);
            int status = deletePart(object);
        }

    }
}
