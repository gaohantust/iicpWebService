package com.tjpd.extension.synxfj.vision;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.drawing.casing.service.CasingService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.vision.ReturnPartVisionSenderService;
import com.tjpd.sortingMatching.vision.returnPart.ReturnPartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;

@Service("SynxfjRobotReturnPartVisionSenderService")
public class SynxfjRobotReturnPartVisionSenderService extends ReturnPartVisionSenderService {

    @Autowired
    private StationService stationService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private RedisService redisService;

    @Override
    protected JSONObject convertJsonContent(JSONObject content) {
        JSONObject nxReturnObject = new JSONObject();
        //根据下面表格转换成对应报文，并赋值给入参的报文内容。
        //属性名称	宁乡报文属性	产品报文属性	备注
        //状态	status	status
        nxReturnObject.put("status",content.get("status"));
        //消息	message	message
        nxReturnObject.put("message",content.get("message"));
        //数据	data	data
        JSONObject odlData = content.getJSONObject("data");
        JSONObject nxData = new JSONObject();
        nxReturnObject.put("data",nxData);
        //是否分拣	data/无	data/is_sort
        //钢板信息	data/steel	data/steel
        JSONObject oldSteel = odlData.getJSONObject("steel");
        JSONObject nxSteel = new JSONObject();
        nxData.put("steel",nxSteel);
        //钢板工位号，停靠位	data/steel/station	data/steel/station
        nxSteel.put("station",oldSteel.get("station"));
        //从1开始编号的钢板工位顺序号，
        // 用于视觉分辨是哪个钢板位置	data/steel/station_sn	data/steel/station_sn
        nxSteel.put("station_sn",oldSteel.get("station_sn"));
        //钢板编号，同任务编号（task_no）	data/steel/无	data/steel/steel_no
        //套料图型号	data/steel/model	data/steel/model
        nxSteel.put("model",oldSteel.get("model"));
        //钢板横向长度像素值	data/steel/steel_width_px	data/steel/steel_width_px
        nxSteel.put("steel_width_px",oldSteel.get("steel_width_px"));
        //钢板横向长度毫米值	data/steel/steel_width_mm	data/steel/steel_width_mm
        Object steelWidthMm = oldSteel.get("steel_width_mm");
        Double steel_width_mm = StringUtils.getDoubleValue(steelWidthMm);
        nxSteel.put("steel_width_mm", steelWidthMm);
        //钢板纵向宽度像素值	data/steel/steel_height_px	data/steel/steel_height_px
        nxSteel.put("steel_height_px",oldSteel.get("steel_height_px"));
        //钢板纵向宽度毫米值	data/steel/steel_height_mm	data/steel/steel_height_mm
        Object steelHeightMm = oldSteel.get("steel_height_mm");
        Double steel_height_mm = StringUtils.getDoubleValue(steelHeightMm);
        nxSteel.put("steel_height_mm", steelHeightMm);
        //桁架同步标志，0表示不同步，1表示两个桁架同步。如果同步，则左右两个桁架必须同时完成工件放置。
        // data/steel/girder_sync_flag	data/steel/girder_sync_flag
        nxSteel.put("girder_sync_flag",oldSteel.get("girder_sync_flag"));
        //返回结果数量	data/steel/return_result_num	data/steel/无	默认1
        nxSteel.put("return_result_num",1);
        //先返回抓取结果的方向。1左侧，2右侧。桁架同步时，默认右侧先返回
        // data/steel/ahead_direction	data/steel/无	默认1
        nxSteel.put("ahead_direction",1);
        //基于右下角的坐标
        JSONObject right_bottom_position = new JSONObject();
//        JSONObject left_bottom_position = new JSONObject();
        nxData.put("right_bottom_position",right_bottom_position);
//        nxData.put("left_bottom_position",left_bottom_position);
        // data/right_bottom_position/	data/无
        //工件基本信息
        // data/right_bottom_position/part_info	data/steel/part_info
        JSONObject oldPartInfo = odlData.getJSONObject("part_info");
        JSONObject nxPartInfo = new JSONObject();
//        JSONObject nxPartInfo2 = new JSONObject();
        right_bottom_position.put("part_info",nxPartInfo);
//        left_bottom_position.put("part_info",nxPartInfo2);
        //工件序号	data/right_bottom_position/part_info/sort_no	data/steel/part_info/sort_no
        nxPartInfo.put("sort_no",oldPartInfo.get("sort_no"));
//        nxPartInfo2.put("sort_no",oldPartInfo.get("sort_no"));
        //工件型号	data/right_bottom_position/part_info/part_model	data/steel/part_info/part_model
        nxPartInfo.put("part_model",oldPartInfo.get("part_model"));
//        nxPartInfo2.put("part_model",oldPartInfo.get("part_model"));
        //工件重量（单位kg）放大10倍后的整数	data/right_bottom_position/part_info/part_weight	data/steel/part_info/part_weight
        nxPartInfo.put("part_weight",oldPartInfo.get("part_weight"));
//        nxPartInfo2.put("part_weight",oldPartInfo.get("part_weight"));
        //工件厚度，单位毫米	data/right_bottom_position/part_info/part_thickness	data/steel/part_info/part_thickness
        nxPartInfo.put("part_thickness",oldPartInfo.get("part_thickness"));
//        nxPartInfo2.put("part_thickness",oldPartInfo.get("part_thickness"));
        //工件尺寸类型：-1极小件、1小件，2中件，3大件，4超大件	data/right_bottom_position/part_info/size_type	data/steel/part_info/size_type
        nxPartInfo.put("size_type",oldPartInfo.get("size_type"));
//        nxPartInfo2.put("size_type",oldPartInfo.get("size_type"));
        //工艺路线,即process_route	data/right_bottom_position/part_info/craft_routing	data/steel/part_info/craft_routing
        nxPartInfo.put("craft_routing",oldPartInfo.get("craft_routing"));
//        nxPartInfo2.put("craft_routing",oldPartInfo.get("craft_routing"));
        //在钢板上的具有一定旋转角度的工件图，工件图名称与JSON报文相同	data/right_bottom_position/part_info/bmp_path	data/steel/part_info/bmp_path
        nxPartInfo.put("bmp_path",oldPartInfo.get("bmp_path"));
//        nxPartInfo2.put("bmp_path",oldPartInfo.get("bmp_path"));
        //工件图的缩放系数，固定为1	data/right_bottom_position/part_info/scaling_factor	data/steel/part_info/scaling_factor
        nxPartInfo.put("scaling_factor",oldPartInfo.get("scaling_factor"));
//        nxPartInfo2.put("scaling_factor",oldPartInfo.get("scaling_factor"));
        //位置标记均为：1左侧1/2，2右侧1/2，联抬工件3.	data/right_bottom_position/part_info/part_position	data/steel/part_info/part_position
        nxPartInfo.put("part_position",oldPartInfo.get("part_position"));
//        nxPartInfo2.put("part_position",oldPartInfo.get("part_position"));
        //机器人（或桁架）工位号，分拣系统内部唯一标识，用于调试	data/right_bottom_position/part_info/robot_station	data/steel/part_info/robot_station

        String robotStation = oldPartInfo.getString("robot_station");
        if (robotStation.contains("_")){
            int index = robotStation.lastIndexOf("_");
            robotStation = robotStation.substring(0,index);
        }

        String bmpPath = oldPartInfo.getString("bmp_path");//工件图路径

        String drawingPath = stationService.getParam("drawing_dir") + File.separator;
        String bmp_path = oldPartInfo.getString("image_path");
        bmp_path = bmp_path.replace("/", "\\");
        String imagePath = drawingPath.substring(0, drawingPath.length() - 1) + bmp_path;
//        localImagePath = imagePath;
//        filename = bmpPath;

        nxPartInfo.put("robot_station", robotStation);
//        nxPartInfo2.put("robot_station", robotStation);
        //从1开始编号的机器人（或桁架）工位顺序号，用于视觉分辨是哪个机器人位置，用于调试	data/right_bottom_position/part_info/robot_station_sn	data/steel/part_info/robot_station_sn
        nxPartInfo.put("robot_station_sn",oldPartInfo.get("robot_station_sn"));
//        nxPartInfo2.put("robot_station_sn",oldPartInfo.get("robot_station_sn"));
        //基于钢板原点的工件外接矩形左上角的X坐标像素值	data/right_bottom_position/part_info/rect_top_left_x_px	data/steel/part_info/rect_top_left_x_px
        nxPartInfo.put("rect_top_left_x_px",oldPartInfo.get("rect_top_left_x_px"));
//        nxPartInfo2.put("rect_top_left_x_px",oldPartInfo.get("rect_top_left_x_px"));
        //基于钢板原点的工件外接矩形左上角的X坐标毫米值	data/right_bottom_position/part_info/rect_top_left_x_mm	data/steel/part_info/rect_top_left_x_mm
        nxPartInfo.put("rect_top_left_x_mm",oldPartInfo.get("rect_top_left_x_mm"));
//        nxPartInfo2.put("rect_top_left_x_mm",oldPartInfo.get("rect_top_left_x_mm"));
        //基于钢板原点的工件外接矩形左上角的Y坐标像素值	data/right_bottom_position/part_info/rect_top_left_y_px	data/steel/part_info/rect_top_left_y_px
        nxPartInfo.put("rect_top_left_y_px",oldPartInfo.get("rect_top_left_y_px"));
//        nxPartInfo2.put("rect_top_left_y_px",oldPartInfo.get("rect_top_left_y_px"));
        //基于钢板原点的工件外接矩形左上角的Y坐标毫米值	data/right_bottom_position/part_info/rect_top_left_y_mm	data/steel/part_info/rect_top_left_y_mm
        nxPartInfo.put("rect_top_left_y_mm",oldPartInfo.get("rect_top_left_y_mm"));
//        nxPartInfo2.put("rect_top_left_y_mm",oldPartInfo.get("rect_top_left_y_mm"));
        //钢板工件外接矩形横向长度像素值	data/right_bottom_position/part_info/rect_width_px	data/steel/part_info/rect_width_px
        nxPartInfo.put("rect_width_px",oldPartInfo.get("rect_width_px"));
//        nxPartInfo2.put("rect_width_px",oldPartInfo.get("rect_width_px"));
        //钢板工件外接矩形横向长度毫米值	data/right_bottom_position/part_info/rect_width_mm	data/steel/part_info/rect_width_mm
        nxPartInfo.put("rect_width_mm",oldPartInfo.get("rect_width_mm"));
//        nxPartInfo2.put("rect_width_mm",oldPartInfo.get("rect_width_mm"));
        //钢板工件外接矩形纵向宽度像素值	data/right_bottom_position/part_info/rect_height_px	data/steel/part_info/rect_height_px
        nxPartInfo.put("rect_height_px",oldPartInfo.get("rect_height_px"));
//        nxPartInfo2.put("rect_height_px",oldPartInfo.get("rect_height_px"));
        //钢板工件外接矩形纵向宽度毫米值	data/right_bottom_position/part_info/rect_height_mm	data/steel/part_info/rect_height_mm
        nxPartInfo.put("rect_height_mm",oldPartInfo.get("rect_height_mm"));
//        nxPartInfo2.put("rect_height_mm",oldPartInfo.get("rect_height_mm"));
        //基于钢板原点的工件重心X坐标像素值	data/right_bottom_position/part_info/core_steel_x_px	data/steel/part_info/core_steel_x_px
        nxPartInfo.put("core_steel_x_px",oldPartInfo.get("core_steel_x_px"));
//        nxPartInfo2.put("core_steel_x_px",oldPartInfo.get("core_steel_x_px"));
        //基于钢板原点的工件重心X坐标毫米值	data/right_bottom_position/part_info/core_steel_x_mm	data/steel/part_info/core_steel_x_mm
        nxPartInfo.put("core_steel_x_mm",oldPartInfo.get("core_steel_x_mm"));
//        nxPartInfo2.put("core_steel_x_mm",oldPartInfo.get("core_steel_x_mm"));
        //基于钢板原点的工件重心Y坐标像素值	data/right_bottom_position/part_info/core_steel_y_px	data/steel/part_info/core_steel_y_px
        nxPartInfo.put("core_steel_y_px",oldPartInfo.get("core_steel_y_px"));
//        nxPartInfo2.put("core_steel_y_px",oldPartInfo.get("core_steel_y_px"));
        //基于钢板原点的工件重心Y坐标毫米值	data/right_bottom_position/part_info/core_steel_y_mm	data/steel/part_info/core_steel_y_mm
        nxPartInfo.put("core_steel_y_mm",oldPartInfo.get("core_steel_y_mm"));
//        nxPartInfo2.put("core_steel_y_mm",oldPartInfo.get("core_steel_y_mm"));
        //基于钢板工件外接矩形左上角的工件重心X坐标像素值	data/right_bottom_position/part_info/core_x_px	data/steel/part_info/core_x_px
        nxPartInfo.put("core_x_px",oldPartInfo.get("core_x_px"));
//        nxPartInfo2.put("core_x_px",oldPartInfo.get("core_x_px"));
        //基于钢板工件外接矩形左上角的工件重心X坐标毫米值	data/right_bottom_position/part_info/core_x_mm	data/steel/part_info/core_x_mm
        nxPartInfo.put("core_x_mm",oldPartInfo.get("core_x_mm"));
//        nxPartInfo2.put("core_x_mm",oldPartInfo.get("core_x_mm"));
        //基于钢板工件外接矩形左上角的工件重心Y坐标像素值	data/right_bottom_position/part_info/core_y_px	data/steel/part_info/core_y_px
        nxPartInfo.put("core_y_px",oldPartInfo.get("core_y_px"));
//        nxPartInfo2.put("core_y_px",oldPartInfo.get("core_y_px"));
        //基于钢板工件外接矩形左上角的工件重心Y坐标毫米值	data/right_bottom_position/part_info/core_y_mm	data/steel/part_info/core_y_mm
        nxPartInfo.put("core_y_mm",oldPartInfo.get("core_y_mm"));
//        nxPartInfo2.put("core_y_mm",oldPartInfo.get("core_y_mm"));
        //工件旋转角度	data/right_bottom_position/part_info/rotation_angle	data/steel/part_info/rotation_angle
        nxPartInfo.put("rotation_angle",oldPartInfo.get("rotation_angle"));
//        nxPartInfo2.put("rotation_angle",oldPartInfo.get("rotation_angle"));
        //标准工件外接矩形横向长度像素值	data/right_bottom_position/part_info/standard_rect_width_px	data/steel/part_info/standard_rect_width_px
        nxPartInfo.put("standard_rect_width_px",oldPartInfo.get("standard_rect_width_px"));
//        nxPartInfo2.put("standard_rect_width_px",oldPartInfo.get("standard_rect_width_px"));
        //标准工件外接矩形横向长度毫米值	data/right_bottom_position/part_info/standard_rect_width_mm	data/steel/part_info/standard_rect_width_mm
        nxPartInfo.put("standard_rect_width_mm",oldPartInfo.get("standard_rect_width_mm"));
//        nxPartInfo2.put("standard_rect_width_mm",oldPartInfo.get("standard_rect_width_mm"));
        //标准工件外接矩形纵向宽度像素值	data/right_bottom_position/part_info/standard_rect_height_px	data/steel/part_info/standard_rect_height_px
        nxPartInfo.put("standard_rect_height_px",oldPartInfo.get("standard_rect_height_px"));
//        nxPartInfo2.put("standard_rect_height_px",oldPartInfo.get("standard_rect_height_px"));
        //标准工件外接矩形纵向宽度毫米值	data/right_bottom_position/part_info/standard_rect_height_mm	data/steel/part_info/standard_rect_height_mm
        nxPartInfo.put("standard_rect_height_mm",oldPartInfo.get("standard_rect_height_mm"));
//        nxPartInfo2.put("standard_rect_height_mm",oldPartInfo.get("standard_rect_height_mm"));
        //基于标准工件外接矩形左上角的工件重心X坐标像素值	data/right_bottom_position/part_info/standard_core_x_px	data/steel/part_info/standard_core_x_px
        nxPartInfo.put("standard_core_x_px",oldPartInfo.get("standard_core_x_px"));
//        nxPartInfo2.put("standard_core_x_px",oldPartInfo.get("standard_core_x_px"));
        //基于标准工件外接矩形左上角的工件重心X坐标毫米值	data/right_bottom_position/part_info/standard_core_x_mm	data/steel/part_info/standard_core_x_mm
        nxPartInfo.put("standard_core_x_mm",oldPartInfo.get("standard_core_x_mm"));
//        nxPartInfo2.put("standard_core_x_mm",oldPartInfo.get("standard_core_x_mm"));
        //基于标准工件外接矩形左上角的工件重心Y坐标像素值	data/right_bottom_position/part_info/standard_core_y_px	data/steel/part_info/standard_core_y_px
        nxPartInfo.put("standard_core_y_px",oldPartInfo.get("standard_core_y_px"));
//        nxPartInfo2.put("standard_core_y_px",oldPartInfo.get("standard_core_y_px"));
        //基于标准工件外接矩形左上角的工件重心Y坐标毫米值
        // data/right_bottom_position/part_info/standard_core_y_mm	data/steel/part_info/standard_core_y_mm
        nxPartInfo.put("standard_core_y_mm",oldPartInfo.get("standard_core_y_mm"));
//        nxPartInfo2.put("standard_core_y_mm",oldPartInfo.get("standard_core_y_mm"));
        String key = "iicpWeb:synxfj:steelPlateCornerResult"+oldSteel.get("station")+"-"+oldSteel.get("steel_no");
        JSONObject o = (JSONObject) redisService.get(key);
        if(o!=null){
            String jsonString = JSON.toJSONString(o);
            nxPartInfo.putAll(JSON.parseObject(jsonString));
//            nxPartInfo2.putAll(JSON.parseObject(jsonString));
        }
        //寻边结果X	data/right_bottom_position/part_info/corner_x	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果Y	data/right_bottom_position/part_info/corner_y	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果Z	data/right_bottom_position/part_info/corner_z	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果A	data/right_bottom_position/part_info/corner_a	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果B	data/right_bottom_position/part_info/corner_b	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果C	data/right_bottom_position/part_info/corner_c	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
        //寻边结果D	data/right_bottom_position/part_info/corner_d	data/steel/part_info/无	任务编号+“-”+停靠位，从redis中获取key为“iicpWeb:synxfj:steelPlateCornerResult”中获取
//        nxPartInfo.putAll(o);
//        nxPartInfo2.putAll(o);


        //磁吸信息	data/right_bottom_position/suckers	data/steel/suckers	从发从报文数据组去除第一条
        JSONObject nxSuckers = new JSONObject();
//        JSONObject nxSuckers2 = new JSONObject();
        JSONArray suckersOld = odlData.getJSONArray("suckers");
        if(suckersOld!=null && suckersOld.size()>0){
            JSONObject suckers = suckersOld.getJSONObject(0);
            //左/右侧桁架端拾器,1左侧端拾器，2右侧端拾器，3中间端拾器	data/right_bottom_position/suckers/无	data/steel/suckers/left_right
            right_bottom_position.put("suckers",nxSuckers);
//        left_bottom_position.put("suckers",nxSuckers2);
            //吸盘编号，用于调试	data/right_bottom_position/suckers/sucker_no	data/steel/suckers/sucker_no
            nxSuckers.put("sucker_no",suckers.get("sucker_no"));
//        nxSuckers2.put("sucker_no",suckers.get("sucker_no"));

            //吸盘片编号，用于调试	data/right_bottom_position/suckers/slide_no	data/steel/suckers/slide_no
            nxSuckers.put("slide_no",suckers.get("slide_no"));
//        nxSuckers2.put("slide_no",suckers.get("slide_no"));
            //基于钢板原点的抓取点位置X坐标像素值	data/right_bottom_position/suckers/grab_steel_x_px	data/steel/suckers/grab_steel_x_px
            Object grabSteelXMm = suckers.get("grab_steel_x_mm");
            Double grab_steel_x_mm = StringUtils.getDoubleValue(grabSteelXMm);




            //基于钢板原点的抓取点位置Y坐标像素值	data/right_bottom_position/suckers/grab_steel_y_px	data/steel/suckers/grab_steel_y_px
            Object grabSteelYMm = suckers.get("grab_steel_y_mm");
            Double grab_steel_y_mm = StringUtils.getDoubleValue(grabSteelYMm);
            double[] doubles0 = returnPartService.coordConvert2(grab_steel_x_mm,grab_steel_y_mm, steel_width_mm, steel_height_mm, 3);
            double[] doubles1 = returnPartService.coordConvert(doubles0[0],  doubles0[1], steel_width_mm, steel_height_mm, 1, 0,null);

            nxSuckers.put("grab_steel_x_px", grab_steel_x_mm);
//        nxSuckers2.put("grab_steel_x_px", doubles1[0]);//TODO 需要把右下坐标转换为左上坐标，然后转换为左下坐标
            //基于钢板原点的抓取点位置X坐标毫米值	data/right_bottom_position/suckers/grab_steel_x_mm	data/steel/suckers/grab_steel_x_mm
            nxSuckers.put("grab_steel_x_mm", grab_steel_x_mm);
//        nxSuckers2.put("grab_steel_x_mm", doubles1[0]);
            nxSuckers.put("grab_steel_y_px", grab_steel_y_mm);
//        nxSuckers2.put("grab_steel_y_px", doubles1[1]);
            //基于钢板原点的抓取点位置Y坐标毫米值	data/right_bottom_position/suckers/grab_steel_y_mm	data/steel/suckers/grab_steel_y_mm
            nxSuckers.put("grab_steel_y_mm", grab_steel_y_mm);
//        nxSuckers2.put("grab_steel_y_mm", doubles1[1]);
            //基于钢板工件左上角的抓取点位置X坐标像素值	data/right_bottom_position/suckers/grab_x_px	data/steel/suckers/grab_x_px
            nxSuckers.put("grab_x_px",suckers.get("grab_x_mm"));
//        nxSuckers2.put("grab_x_px",suckers.get("grab_x_mm"));
            //基于钢板工件左上角的抓取点位置X坐标毫米值	data/right_bottom_position/suckers/grab_x_mm	data/steel/suckers/grab_x_mm
            nxSuckers.put("grab_x_mm",suckers.get("grab_x_mm"));
//        nxSuckers2.put("grab_x_mm",suckers.get("grab_x_mm"));
            //基于钢板工件左上角的抓取点位置Y坐标像素值	data/right_bottom_position/suckers/grab_y_px	data/steel/suckers/grab_y_px
            nxSuckers.put("grab_y_px",suckers.get("grab_y_mm"));
//        nxSuckers2.put("grab_y_px",suckers.get("grab_y_mm"));
            //基于钢板工件左上角的抓取点位置Y坐标毫米值	data/right_bottom_position/suckers/grab_y_mm	data/steel/suckers/grab_y_mm
            nxSuckers.put("grab_y_mm",suckers.get("grab_y_mm"));
//        nxSuckers2.put("grab_y_mm",suckers.get("grab_y_mm"));

            //端拾器类型，用于调试	data/right_bottom_position/suckers/magnetic_tool_type	data/steel/suckers/magnetic_tool_type
            nxSuckers.put("magnetic_tool_type",suckers.get("magnetic_tool_type"));
//        nxSuckers2.put("magnetic_tool_type",suckers.get("magnetic_tool_type"));
            //抓取工件前端拾器相对于钢板底部的高度，即工件的厚度mm值	data/right_bottom_position/suckers/grab_height	data/steel/suckers/grab_height
            nxSuckers.put("grab_height",suckers.get("grab_height"));
//        nxSuckers2.put("grab_height",suckers.get("grab_height"));
            //抓取工件前端拾器旋转角度。顺时针角度为正数，逆时针角度为负数，与钢板平行为0°	data/right_bottom_position/suckers/grab_rotation_angle	data/steel/suckers/grab_rotation_angle
            nxSuckers.put("grab_rotation_angle",suckers.get("grab_rotation_angle"));
//        nxSuckers2.put("grab_rotation_angle",suckers.get("grab_rotation_angle"));
            //基于标准工件左上角的放置点位置X坐标毫米值 对于分拣到传送带时使用此放置属性	data/right_bottom_position/suckers/无	data/steel/suckers/put_x_mm
            //基于标准工件左上角的放置点位置Y坐标毫米值 对于分拣到传送带时使用此放置属性	data/right_bottom_position/suckers/无	data/steel/suckers/put_y_mm
            //放置工件时的旋转角度	data/right_bottom_position/suckers/put_rotation_angle	data/steel/suckers/put_rotation_angle
            nxSuckers.put("put_rotation_angle",suckers.get("put_rotation_angle"));
//        nxSuckers2.put("put_rotation_angle",suckers.get("put_rotation_angle"));
            //丝杠长度	data/right_bottom_position/suckers/screw_config	data/steel/suckers/screw_config
            String productionLine = SysConfig.getString("production_line");
            Object screwConfig = suckers.get("screw_config");
            if ("B".equals(productionLine)){
                if (screwConfig != null) {
                    if (screwConfig instanceof Integer){
                        int number =(Integer) screwConfig+900;
                        nxSuckers.put("screw_config", number);
                    }else {
                        nxSuckers.put("screw_config", screwConfig);
                    }

                }
            }else {
                nxSuckers.put("screw_config", screwConfig);
            }



//        nxSuckers2.put("screw_config",suckers.get("screw_config"));
            //吸柱通电情况，具体数据格式见表后“吸柱通电情况数据格式说明”	data/right_bottom_position/suckers/cylinder_config	data/steel/suckers/cylinder_config
            nxSuckers.put("cylinder_config",suckers.get("cylinder_config"));
//        nxSuckers2.put("cylinder_config",suckers.get("cylinder_config"));
            //吸力挡位。共5档1~5，1最小，5最大。	data/right_bottom_position/suckers/magnetic_force_grade	data/steel/suckers/magnetic_force_grade
            nxSuckers.put("magnetic_force_grade",suckers.get("magnetic_force_grade"));
//        nxSuckers2.put("magnetic_force_grade",suckers.get("magnetic_force_grade"));
        }

        //特征点	data/right_bottom_position/feature_points	data/steel/feature_points
        JSONArray nxFeaturePoints = new JSONArray();
//        JSONArray nxFeaturePoints2 = new JSONArray();
        right_bottom_position.put("feature_points",nxFeaturePoints);
//        left_bottom_position.put("feature_points",nxFeaturePoints2);
        JSONArray oldFeaturePoints = odlData.getJSONArray("feature_points");

        if (oldFeaturePoints!=null){
            String jsonString = JSON.toJSONString(oldFeaturePoints);
            nxFeaturePoints.addAll(JSON.parseArray(jsonString));
//            nxFeaturePoints2.addAll(JSON.parseArray(jsonString));
        }else {
            right_bottom_position.put("feature_points",null);
//            left_bottom_position.put("feature_points",null);
        }

        //基于钢板原点的局部识别特征点位置X坐标像素值
        // data/right_bottom_position/feature_points/feature_steel_x_px	data/steel/feature_points/feature_steel_x_px
        //基于钢板原点的局部识别特征点位置X坐标毫米值
        // data/right_bottom_position/feature_points/feature_steel_x_mm	data/steel/feature_points/feature_steel_x_mm
        //基于钢板原点的局部识别特征点位置Y坐标像素值
        // data/right_bottom_position/feature_points/feature_steel_y_px	data/steel/feature_points/feature_steel_y_px
        //基于钢板原点的局部识别特征点位置Y坐标毫米值
        // data/right_bottom_position/feature_points/feature_steel_y_mm	data/steel/feature_points/feature_steel_y_mm
        //基于工件左上角的局部识别特征点位置X坐标像素值
        // data/right_bottom_position/feature_points/feature_x_px	data/steel/feature_points/feature_x_px
        //基于工件左上角的局部识别特征点位置X坐标毫米值
        // data/right_bottom_position/feature_points/feature_x_mm	data/steel/feature_points/feature_x_mm
        //基于工件左上角的局部识别特征点位置Y坐标像素值
        // data/right_bottom_position/feature_points/feature_y_px	data/steel/feature_points/feature_y_px
        //基于工件左上角的局部识别特征点位置Y坐标毫米值
        // data/right_bottom_position/feature_points/feature_y_mm	data/steel/feature_points/feature_y_mm
        //托盘信息	data/pallet	data/steel/pallet	默认null
        nxData.put("pallet",null);
        return nxReturnObject;
    }
}
