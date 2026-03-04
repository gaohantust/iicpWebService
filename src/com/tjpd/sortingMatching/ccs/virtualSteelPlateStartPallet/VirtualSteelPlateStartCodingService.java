package com.tjpd.sortingMatching.ccs.virtualSteelPlateStartPallet;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.coding.codingResultParts.domain.CodingResultParts;
import com.tjpd.coding.codingResultParts.service.CodingResultPartsService;
import com.tjpd.coding.codingResults.domain.CodingResults;
import com.tjpd.coding.codingResults.service.CodingResultsService;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.drawing.casingPart.domain.CasingPart;
import com.tjpd.drawing.casingPart.service.CasingPartService;
import com.tjpd.drawing.standardParts.domain.StandardParts;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.extension.plugin.sortingStrategy.bean.Part;
import com.tjpd.extension.plugin.sortingStrategy.bean.PartsOfStation3;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationRunStatusService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.TaskParts;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskPartsService;
import com.tjpd.sortingMatching.virtualPalletParts.domain.VirtualPalletParts;
import com.tjpd.sortingMatching.virtualPalletParts.service.VirtualPalletPartsService;
import com.tjpd.sortingMatching.virtualPallets.domain.VirtualPallets;
import com.tjpd.sortingMatching.virtualPallets.service.VirtualPalletsService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import com.tjpd.sortingMatching.vision.startSorting.TaskAndParts;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class VirtualSteelPlateStartCodingService {
    private final static org.slf4j.Logger log = LoggerFactory.getLogger(VirtualSteelPlateStartCodingService.class);//新增
    private final LogService logService = new LogService();
    @Autowired
    private StationRunStatusService stationRunStatusService;
    @Autowired
    private VirtualPalletsService virtualPalletsService;
    @Autowired
    private VirtualPalletPartsService virtualPalletPartsService;
    @Autowired
    private StandardPartsService standardPartsService;
    @Autowired
    private VirtualSteelPlateStartPalletService virtualSteelPlateStartPalletService;
    @Autowired
    private CasingService casingService;
    @Autowired
    private CasingPartService casingPartService;
    @Autowired
    private StartSortingService startSortingService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private CodingResultsService codingResultsService;
    @Autowired
    private CodingResultPartsService codingResultPartsService;
    @Autowired
    private ReceiveTaskPartsService receiveTaskPartsService;

    /**
     * 虚拟钢板打码
     * @param jsonObject
     * @return
     */
    public IicpResponseBody process(JSONObject jsonObject){
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        iicpResponseBody.setResponse_result(0);
        //（1）修改“工位运行状态表”数据。根据停靠位修改“工位运行状态表”中“已接收安全标志”字段为0（清除）。
        String station_no = jsonObject.getString("station_no");//TODO 待确定
        Station stationByNo = standardPartsService.getStationByNo(station_no);
        stationRunStatusService.updateSafetyMarkByParentId(station_no, 0);
        //（2）获取工件数据列表。
        // 根据入参虚拟托盘编号从“虚拟托盘工件表”中获取所有工件数据。
        String virtualPalletNo = jsonObject.getString("sort_batch_no");//TODO 待确定
        // 根据入参分拣批次号从“虚拟托盘工件表”、“标准工件表”中获取，
        // 获取工件列表中工件左上角最左侧的X坐标和工件右上角最右侧的X坐标（工件左上角X坐标+标准工件长度）。。
        List<VirtualPalletParts> virtualPalletPartsList = virtualPalletPartsService.findListByField("virtual_pallet_id", virtualPalletNo);
        virtualPalletPartsList.sort(new Comparator<VirtualPalletParts>() {
            @Override
            public int compare(VirtualPalletParts o1, VirtualPalletParts o2) {
                double left_top_x1 = o1.getLeft_top_x();
                double left_top_x2 = o2.getLeft_top_x();
                return Double.compare(left_top_x1, left_top_x2);
            }
        });
        String part_model = virtualPalletPartsList.get(0).getPart_model();
        StandardParts standardParts = standardPartsService.findByField("part_model", part_model);
        Double leftTopX = virtualPalletPartsList.get(0).getLeft_top_x();//最左侧坐标
        Double rightTopX = virtualPalletPartsList.get(virtualPalletPartsList.size()-1).getLeft_top_x()+standardParts.getPart_width();
        //（3）修改“虚拟托盘基础信息表”数据。
        // 修改停靠位为当前工位，开始时间（当前时间），状态为3（打码进行中），“强制结束任务状态”为0，“强制报工状态”为0。
        VirtualPallets virtualPallets = virtualPalletsService.findByID(virtualPalletNo);
        virtualPallets.setStart_time(new Date());
        virtualPallets.setSort_station_no(station_no);
        virtualPallets.setForce_finish_status(0);
        virtualPallets.setStatus(3);
        virtualPallets.setReport_status(0);
        virtualPalletsService.save(virtualPallets);
        //（4）修改“虚拟托盘工件表”数据。修改当前批次下的所有工件的“二级打码工位编号”为入参二级工位号。
//        for (VirtualPalletParts virtualPalletParts : virtualPalletPartsList) {
////          TODO 为找到  二级打码工位编号 这个 字段
//
//            virtualPalletPartsService.save(virtualPalletParts);
//        }
        //（5）遍历工件数据列表，执行以下逻辑：
        for (VirtualPalletParts virtualPalletParts : virtualPalletPartsList) {
            //②　更新“虚拟托盘工件表”。
            // 根据工件数据中的“虚拟托盘工件表ID”更新“虚拟托盘工件表”中“二级码盘工位编号”为入参工位编号
            virtualPalletParts.setStation_no2(station_no);
            //①　获取三级码盘工位编号。调用“获取抓取虚拟钢板工件的三级工位”方法获取抓取工件的三级码盘工位编号。
//            Station station3OfVirtualPart = virtualSteelPlateStartPalletService.getStation3OfVirtualPart(virtualPalletParts, stationByNo.getStationNoL1());

//            // ，“三级码盘工位编号”为第①步获取的三级工位编号。
//            if (station3OfVirtualPart!=null){
//                virtualPalletParts.setStation_no3(station3OfVirtualPart.getStationNo());
//                virtualPalletPartsService.save(virtualPalletParts);
//            }
            //通过二级工位获取三级工位
            List<Station> stationList = casingPartService.cloudStations(null, station_no, null,null);
            if (!stationList.isEmpty()){
                virtualPalletParts.setStation_no3(stationList.get(0).getStationNo());
            }
            virtualPalletPartsService.save(virtualPalletParts);
        }


        //（6）获取工件列表。调用“获取虚拟钢板打码列表”的子方法,得到机器人/桁架工位排序后的工件列表。
        List<PartsOfStation3> virtualSteelCodeList = getVirtualSteelCodeList(stationByNo, virtualPalletNo);
        //（7）调用“下发startSorting文件公共方法”。根据第（1）步获取到的视觉报文共享文件夹根目录，调用“下发startSorting文件公共方法”。
        List<TaskAndParts> taskAndParts = new ArrayList<>();
        TaskAndParts taskAndParts1 = new TaskAndParts();
        taskAndParts1.setTaskNo(virtualPalletNo);
        taskAndParts1.setCasingModel(virtualPalletPartsList.get(0).getCasing_model());
        taskAndParts1.setPartsOfStation3List(virtualSteelCodeList);
        taskAndParts.add(taskAndParts1);

        boolean startSorting = startSortingService.startSorting(station_no, taskAndParts, stationByNo.getVisionShareFolder(),"");
        //入参说明：工位编号（二级工位），任务编号，套料图型号，工件列表，		视觉报文共享文件夹根目录。

        //（8）按照返回工件信息方式调用方法。
        // 根据上面获取的工位数据实体中返回工件信息方式，
        // 如果为2分拣主动发送工件且第（4）步返回值为true，调用“返回钢板的工件信息（发送下一个可分拣的工件）”。
        // 其中入参已分拣工件ID为空，任务编号为空。
        int returnPartInfoType = stationByNo.getReturnPartInfoType();
        if (returnPartInfoType==2&&startSorting){
            returnPartService.invokeReturnPart(stationByNo, null, null, virtualPalletNo, virtualPalletPartsList.get(0).getCasing_model(),null);

        }
        //（9）
        // 插入“打码结果基础表”、
        // “打码结果工件表”数据。

        //插入“打码结果基础表”说明：根据入参分拣虚拟托盘编号和工位编号存入“打码结果基础表”。
        //插入“打码结果工件表”说明：遍历第（1）步获取的工件数据列表，插入到此表。
        CodingResults codingResults = new CodingResults();
        codingResults.setTask_no(virtualPalletNo);
        codingResults.setStation_no(station_no);
        Date start_time = new Date();
        codingResults.setStart_time(start_time);
        codingResults.setCode_way(1);
        codingResults.setCasing_model(virtualPalletPartsList.get(0).getCasing_model());
        codingResults.setQty(virtualPalletPartsList.size());
        codingResults.setNeed_code_qty(virtualPalletPartsList.size());
        codingResultsService.save(codingResults);
        for (PartsOfStation3 partsOfStation3 : virtualSteelCodeList) {
            List<Part> parts = partsOfStation3.getParts();
            for (Part part : parts) {
                CodingResultParts codingResultParts = new CodingResultParts();
                codingResultParts.setCoding_result(-1);
                codingResultParts.setCoding_result_id(codingResults.getId());
                codingResultParts.setSort_number(part.getSortNumber());
                codingResultParts.setStart_time(start_time);
                codingResultParts.setPart_no(part.getPartNo());
                codingResultParts.setPart_model(part.getPartModel());
                codingResultParts.setGraph_code_content(part.getGraphCodeContent());
                codingResultParts.setPlain_code_content(part.getPlainCodeContent());
                codingResultParts.setStation_no(station_no);
                codingResultPartsService.save(codingResultParts);
            }
        }
//        for (VirtualPalletParts virtualPalletParts : virtualPalletPartsList) {
//            String casing_model = virtualPalletParts.getCasing_model();
//            int new_sort_number = virtualPalletParts.getNew_sort_number();
//            int sort_number = virtualPalletParts.getSort_number();
//            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(virtualPalletPartsList.get(0).getTask_no(), sort_number);
////            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casing_model, sort_number);
//            CodingResultParts codingResultParts = new CodingResultParts();
//            codingResultParts.setCoding_result(-1);
//            codingResultParts.setCoding_result_id(codingResults.getId());
//            codingResultParts.setSort_number(new_sort_number);
//            codingResultParts.setStart_time(start_time);
//            codingResultParts.setPart_no(taskParts.getPart_no());
//            codingResultParts.setPart_model(taskParts.getPart_model());
//            codingResultParts.setGraph_code_content(taskParts.getGraph_code_content());
//            codingResultParts.setPlain_code_content(taskParts.getPlain_code_content());
//            codingResultParts.setStation_no(station_no);
//            codingResultPartsService.save(codingResultParts);
//        }
        return iicpResponseBody;
    }


    /**
     * 获取虚拟钢板打码列表
     * @param station2
     * @param virtualPalletsNo
     * @return
     */
    public List<PartsOfStation3> getVirtualSteelCodeList(Station station2,String virtualPalletsNo){
        //(1)证明变量List<PartsOfStation3> partList,码盘停靠位下三级码盘工位需分拣工件列表。

        //(2)从缓存中获取“打码顺序”。

        int code_way = StringUtils.getIntegerValue(virtualPalletPartsService.getParam("code_order"));//TODO

        //(3)获取“需要打码的工件列表”。根据入参虚拟托盘编号从“虚拟托盘工件表”中获取工件数据。
        List<VirtualPalletParts> virtualPalletPartsList = virtualPalletPartsService.findListByField("virtual_pallet_id", virtualPalletsNo);
        //(4)根据“打码顺序”对“需要打码的工件列表”进行排序。遍历“需要打码的工件列表”执行以下逻辑：
        //①　如果“打码顺序”为1（从上到下并从左到右），
        // 则根据“基于虚拟托盘左上角的打码位置Y坐标”正序，“基于虚拟托盘左上角的打码位置X坐标”正序排列。
        if (code_way==1){
            virtualPalletPartsList.sort((o1, o2) -> {
                double code_rect_top_left_y_mm = o1.getCode_rect_top_left_y_mm();
                double code_rect_top_left_x_mm = o1.getCode_rect_top_left_x_mm();

                double code_rect_top_left_x_mm1 = o2.getCode_rect_top_left_x_mm();
                double code_rect_top_left_y_mm1 = o2.getCode_rect_top_left_y_mm();

                int compare = Double.compare(code_rect_top_left_y_mm, code_rect_top_left_y_mm1);
                if (compare == 0) {
                    compare = Double.compare(code_rect_top_left_x_mm, code_rect_top_left_x_mm1);
                }
                return compare;
            });
        }
        //②　如果“打码顺序”为2（从左到右并从上到下），
        // 则根据“基于虚拟托盘左上角的打码位置X坐标”正序，“基于虚拟托盘左上角的打码位置Y坐标”正序排列。
        if (code_way==2){
            virtualPalletPartsList.sort(new Comparator<VirtualPalletParts>() {
                @Override
                public int compare(VirtualPalletParts o1, VirtualPalletParts o2) {
                    double code_rect_top_left_y_mm = o1.getCode_rect_top_left_y_mm();
                    double code_rect_top_left_x_mm = o1.getCode_rect_top_left_x_mm();

                    double code_rect_top_left_x_mm1 = o2.getCode_rect_top_left_x_mm();
                    double code_rect_top_left_y_mm1 = o2.getCode_rect_top_left_y_mm();

                    int compare = Double.compare(code_rect_top_left_x_mm, code_rect_top_left_x_mm1);
                    if (compare == 0) {
                        compare = Double.compare(code_rect_top_left_y_mm, code_rect_top_left_y_mm1);
                    }
                    return compare;
                }
            });
        }
        //③　如果“打码顺序”为3（从下到上并从左到右），
        // 则根据“基于虚拟托盘左上角的打码位置Y坐标”倒序，“基于虚拟托盘左上角的打码位置X坐标”正序排列。
        if (code_way==3){
            virtualPalletPartsList.sort(new Comparator<VirtualPalletParts>() {
                @Override
                public int compare(VirtualPalletParts o1, VirtualPalletParts o2) {
                    double code_rect_top_left_y_mm = o1.getCode_rect_top_left_y_mm();
                    double code_rect_top_left_x_mm = o1.getCode_rect_top_left_x_mm();

                    double code_rect_top_left_x_mm1 = o2.getCode_rect_top_left_x_mm();
                    double code_rect_top_left_y_mm1 = o2.getCode_rect_top_left_y_mm();

                    int compare = Double.compare(code_rect_top_left_y_mm, code_rect_top_left_y_mm1);
                    if (compare == 0) {
                        compare = Double.compare(code_rect_top_left_x_mm, code_rect_top_left_x_mm1);
                    } else {
                        compare = -compare;
                    }
                    return compare;
                }
            });
        }
        //④　如果“打码顺序”为4（从左到右并从下到上），
        // 则根据“基于虚拟托盘左上角的打码位置X坐标”正序，“基于虚拟托盘左上角的打码位置Y坐标”倒序排列。
        if (code_way==4){
            virtualPalletPartsList.sort(new Comparator<VirtualPalletParts>() {
                @Override
                public int compare(VirtualPalletParts o1, VirtualPalletParts o2) {
                    double code_rect_top_left_y_mm = o1.getCode_rect_top_left_y_mm();
                    double code_rect_top_left_x_mm = o1.getCode_rect_top_left_x_mm();

                    double code_rect_top_left_x_mm1 = o2.getCode_rect_top_left_x_mm();
                    double code_rect_top_left_y_mm1 = o2.getCode_rect_top_left_y_mm();

                    int compare = Double.compare(code_rect_top_left_x_mm, code_rect_top_left_x_mm1);
                    if (compare == 0) {
                        compare = -Double.compare(code_rect_top_left_y_mm, code_rect_top_left_y_mm1);
                    }
                    return compare;
                }
            });
        }
        //⑤　如果“打码顺序”为5（从右到左并从上到下），
        // 则根据“基于虚拟托盘左上角的打码位置X坐标”倒序，“基于虚拟托盘左上角的打码位置Y坐标”正序排列。
        if (code_way==5){
            virtualPalletPartsList.sort(new Comparator<VirtualPalletParts>() {
                @Override
                public int compare(VirtualPalletParts o1, VirtualPalletParts o2) {
                    double code_rect_top_left_y_mm = o1.getCode_rect_top_left_y_mm();
                    double code_rect_top_left_x_mm = o1.getCode_rect_top_left_x_mm();

                    double code_rect_top_left_x_mm1 = o2.getCode_rect_top_left_x_mm();
                    double code_rect_top_left_y_mm1 = o2.getCode_rect_top_left_y_mm();

                    int compare = Double.compare(code_rect_top_left_x_mm, code_rect_top_left_x_mm1);
                    if (compare == 0) {
                        compare = Double.compare(code_rect_top_left_y_mm, code_rect_top_left_y_mm1);
                    }else {
                        compare = -compare;
                    }
                    return compare;
                }
            });
        }
        //⑥　如果“打码顺序”为6（从右到左并从下到上），
        // 则根据“基于虚拟托盘左上角的打码位置X坐标”倒序，“基于虚拟托盘左上角的打码位置Y坐标”倒序排列。
        if (code_way==6){
            virtualPalletPartsList.sort(new Comparator<VirtualPalletParts>() {
                @Override
                public int compare(VirtualPalletParts o1, VirtualPalletParts o2) {
                    double code_rect_top_left_y_mm = o1.getCode_rect_top_left_y_mm();
                    double code_rect_top_left_x_mm = o1.getCode_rect_top_left_x_mm();

                    double code_rect_top_left_x_mm1 = o2.getCode_rect_top_left_x_mm();
                    double code_rect_top_left_y_mm1 = o2.getCode_rect_top_left_y_mm();

                    int compare = Double.compare(code_rect_top_left_x_mm, code_rect_top_left_x_mm1);
                    if (compare == 0) {
                        compare = -Double.compare(code_rect_top_left_y_mm, code_rect_top_left_y_mm1);
                    }else {
                        compare = -compare;
                    }
                    return compare;
                }
            });
        }
        //⑤　如果“打码顺序”为9（寻找下一个最近的工件），
        // 则根据“基于虚拟托盘左上角的打码位置X坐标”的平方+“基于虚拟托盘左上角的打码位置Y坐标”的平方和正序排列。
        if (code_way==9){
            virtualPalletPartsList = getStayCodeSortParts(virtualPalletPartsList);
        }

        //(5)遍历“需要打码的工件列表”，组装实体Part，组装实体PartsOfStation3，将实体PartsOfStation3添加到变量partList中。
        ArrayList<PartsOfStation3> partsOfStation3s = new ArrayList<>();
        for (VirtualPalletParts virtualPalletParts : virtualPalletPartsList) {
            String casing_model = virtualPalletParts.getCasing_model();
//            String part_model = virtualPalletParts.getPart_model();
            String station_no3 = virtualPalletParts.getStation_no3();
            int new_sort_number = virtualPalletParts.getNew_sort_number();
//            int sort_number = virtualPalletParts.getSort_number();
            CasingPart casingPart = casingPartService.getByCasingIdAndSortNumber(casing_model, virtualPalletParts.getSort_number());
            TaskParts taskParts = receiveTaskPartsService.findByTaskIdAndSortNum(virtualPalletParts.getTask_no(), virtualPalletParts.getSort_number());
            StandardParts standardParts = standardPartsService.findByField("part_model", casingPart.getPart_model());
            int codingStatus = standardParts.getCoding_status();
//            int coding_status = casingPart.getCoding_status();
            if (codingStatus == 2 || codingStatus == 3) {
                Part part = new Part();
                //    private String id; //工件ID
                part.setId(casingPart.getId());
                part.setVirtualPalletPartId(virtualPalletsNo);
                part.setCasingId(casing_model);
                part.setPartModel(taskParts.getPart_model());
                part.setSortNumber(new_sort_number);
                part.setSizeTypeNo(casingPart.getSize_type_no());
                part.setPartNo(taskParts.getPart_no());
                part.setPartFlow(taskParts.getPart_flow());
                //    private String graphCodeContent; //图形码内容
                part.setGraphCodeContent(taskParts.getGraph_code_content());
                //    private String plainCodeContent; //明码内容
                part.setPlainCodeContent(taskParts.getPlain_code_content());
                //    private String sortStationNo3;//机器人/桁架分拣工位号
                part.setSortStationNo3(station_no3);
                //    private String stackStationNo3;//三级码盘工位编号
                //    private int grabType;//抓取工件类型（1：单抓，2：桁架双抓，0：无效值（非三级工位值）
                part.setGrabType(casingPart.getGrab_type());
                //    private int returnPartStatus;//发送工件信息状态（0：未发送。1：成功，2：失败）
                part.setReturnPartStatus(0);

                if (partsOfStation3s.isEmpty()) {
                    PartsOfStation3 partsOfStation3 = new PartsOfStation3();
                    partsOfStation3.setSortingStationNo3(station_no3);
                    List<Part> parts = new ArrayList<>();
                    parts.add(part);
                    partsOfStation3.setParts(parts);
                    partsOfStation3s.add(partsOfStation3);
                } else {
                    for (PartsOfStation3 partsOfStation3 : partsOfStation3s) {
                        List<Part> parts = partsOfStation3.getParts();
                        String sortingStationNo3 = partsOfStation3.getSortingStationNo3();
                        if (sortingStationNo3.equals(station_no3)) {
                            parts.add(part);
                        }
                    }
                }
            }

        }
        log.debug(logService.formatMap("【转换】向视觉子系统发送【开始打码信号】（无可打码的工件，原因：标准工件打码配置失败）发送成功", station2.getStationNoL1(), JSON.toJSONString(virtualPalletPartsList), null));

        //(6)返回变量partList。
        return partsOfStation3s;
    }

    /**
     * 按照从第一个工件开始，寻找下一个最近的工件开始打码
     */
    public  List<VirtualPalletParts> getStayCodeSortParts(List<VirtualPalletParts> stayCodingPartsList) {
        for (int i = 0; i < stayCodingPartsList.size()-1; i++) {
            Double core_xpos_mmi =0.0;
            Double core_ypos_mmi =0.0;
            if (i==0){
                core_xpos_mmi = 0.0;
                core_ypos_mmi = 0.0;
            }else {
                core_xpos_mmi = StringUtils.getDoubleValue(stayCodingPartsList.get(i-1).getCode_rect_top_left_x_mm());
                core_ypos_mmi =StringUtils.getDoubleValue(stayCodingPartsList.get(i-1).getCode_rect_top_left_y_mm());
            }
            Map<Double,Integer> map = new HashMap<Double, Integer>();
            for (int j = i; j < stayCodingPartsList.size(); j++) {
                Double core_xpos_mmj =StringUtils.getDoubleValue(stayCodingPartsList.get(j).getCode_rect_top_left_x_mm());
                Double core_ypos_mmj =StringUtils.getDoubleValue(stayCodingPartsList.get(j).getCode_rect_top_left_y_mm());
                Double distance = getDistance(core_xpos_mmj, core_ypos_mmj, core_xpos_mmi, core_ypos_mmi);
                map.put(distance,j);
            }
            List<Double> list = new ArrayList<Double>(map.keySet());
            Double min = Collections.min(list);
            Integer nearestIndex = map.get(min);
            Collections.swap(stayCodingPartsList,i,nearestIndex);
        }

        return stayCodingPartsList;
    }
    /**
     * 获取两个坐标之间距离的绝对值Y
     * @param core_xpos_mmi
     * @param core_ypos_mmi
     * @param core_xpos_mm
     * @param core_ypos_mm
     * @return
     */
    public Double getDistance(Double core_xpos_mmi,Double core_ypos_mmi,Double core_xpos_mm, Double core_ypos_mm) {

        return Math.sqrt((core_xpos_mm-core_xpos_mmi)*(core_xpos_mm-core_xpos_mmi)+(core_ypos_mm-core_ypos_mmi)*(core_ypos_mm-core_ypos_mmi));
    }

}
//class Person {
//    private String name;
//    private int age;
//
//    public Person(String name, int age) {
//        this.name = name;
//        this.age = age;
//    }
//
//    public String getName() {
//        return name;
//    }
//
//    public void setName(String name) {
//        this.name = name;
//    }
//
//    public int getAge() {
//        return age;
//    }
//
//    public void setAge(int age) {
//        this.age = age;
//    }
//    // 封装 getter 和 setter 方法...
//
//    public static void main(String[] args) {
//        // 创建包含Person对象的List
//        List<Person> personList = new ArrayList<>();
//        personList.add(new Person("Alice", 25));
//        personList.add(new Person("Bob", 20));
//        personList.add(new Person("Charlie", 30));
//
//        // 使用Comparator按照age属性进行排序
//        Collections.sort(personList, new Comparator<Person>() {
//            @Override
//            public int compare(Person person1, Person person2) {
//                return Integer.compare(person1.getAge(), person2.getAge());
//            }
//        });
//
//        // 打印排序后的结果
//        for (Person person : personList) {
//            System.out.println(person.getName() + " - " + person.getAge());
//        }
//    }
//}