package com.tjpd.sortingMatching.vision.returnPart;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tjpd.drawing.casing.domain.Casings;
import com.tjpd.extension.plugin.sortingStrategy.SortingStrategy12;
import com.tjpd.extension.plugin.sortingStrategy.bean.MultiGrabPart;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.palletPosition.service.PalletPositionService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.domain.PalletPreAllocatePartRealtimes;
import com.tjpd.sortingMatching.palletPreAllocatePartRealtimes.service.PalletPreAllocatePartRealtimesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.io.IOException;
import java.util.*;

/**
 * @创建人 hexj
 * @创建时间 2025/7/15
 * @描述
 */
@Service
@Transactional
public class ReturnMGMPPartService {
    private final static Logger log = LoggerFactory.getLogger(ReturnMGMPPartService.class);

    private LogService logService = new LogService();
    @Autowired
    private PalletPreAllocatePartRealtimesService palletPreAllocatePartRealtimesService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ReturnPartService returnPartService;
    @Autowired
    private PalletPositionService palletPositionService;
    /**
     * 处理多次抓取多次码放信息
     * @param station2  二级工位实体
     * @param task  任务实体
     * @param casing 套料图实体
     * @param station3 三级工位实体
     * @param x_offset X偏移量
     * @param fileName 文件名称
     * @return
     */
    public MGMPPartInfo getMGMPPartInfo(Station station2,Station station3, Tasks task, Casings casing,  double x_offset, String fileName,String request_log_id,Map<String,Object> logMap) {
        MGMPPartInfo rgppib = new MGMPPartInfo();
        rgppib.setStatus(0);
        //获取“待抓取工件列表”。从“托盘预分配工件实时表”查询工件信息列表，查询条件：“机器人/桁架分拣工位编号”为入参的“三级工位编号”，“任务编号”为入参“任务编号”，“分拣状态”为“0 未分拣”。排序条件：“分配状态”倒序、“联抓编号”正序排序，“分拣顺序号”正序排序。查询条数：2条
        //获取工件信息
        List<Map<String, Object>> grabPart = palletPreAllocatePartRealtimesService.getGrabPalletPreAllocatePartRealtimes(station3.getStationNo(),task.getTask_no());
        //如果“待抓取工件列表”长度为0，记录警告日志“当前三级工位已分拣完成所有工件，无需再次请求工件”，结束处理
        if (grabPart.size()==0){
            log.warn(logService.formatMap("当前三级工位已分拣完成所有工件，无需再次请求工件！",station2.getStationNoL1(), "", logMap));
            rgppib.setStatus(1);
            return rgppib;
        }
        //如果“待抓取工件列表”长度为1，并且第1条记录的“分配状态”为“0未分配”，表示只有1个未分配未分拣工件；如果“待抓取工件列表”长度为2，并且第2条记录的“分配状态”为“0未分配”，表示只剩1个已分配未分拣工件且还有未分配工件，这两种情况执行以下处理
        if((grabPart.size() == 1 && 0== StringUtils.getIntegerValue(grabPart.get(0).get("allocated"))) || (grabPart.size() == 2 && 0== StringUtils.getIntegerValue(grabPart.get(1).get("allocated")))){
            //异步调用“预分配多工件多次抓取多次码放联抓信息”方法
            new Thread(new Runnable() {
                @Override
                public void run() {
                    SortingStrategy12 sortingStrategy12 = BeanUtil.getBean(SortingStrategy12.class);
                    sortingStrategy12.preAssignParts(task.getTask_no(),station3,null,null,null);
                }
            }).start();
            //当前第一条数据如果为未分配需要退出
            if(0==StringUtils.getIntegerValue(grabPart.get(0).get("allocated"))){
                //记录提示日志“还未分配工件抓取码放信息，请等待分配完成后再次请求工件信息”----start
                String msg = "还未分配工件抓取码放信息，请等待分配完成后再次请求工件信息";
                try{
                    String[] palletDetailStr = palletPositionService.getPalletDetail(null, station3.getStationNo(), null);
                    logMap.put("PALLET_DETAIL", palletDetailStr);
                    boolean isHaveReadyPallet = false;
                    if (palletDetailStr != null && palletDetailStr.length > 0) {
                        for (String palletDetail : palletDetailStr) {
                            String status = StringUtils.substringBetween(palletDetail, ", 状态[", "]");
                            String readyStatus = StringUtils.substringBetween(palletDetail, ", 就绪状态[", "]");
                            if ("已启用".equals(status) && "已就绪".equals(readyStatus)) {
                                isHaveReadyPallet = true;
                                break;
                            }
                        }
                    }
                    if(!isHaveReadyPallet){
                        msg = "向视觉子系统发送【工件信息】无可用托盘";
                    }
                }catch (Exception e){
                    //此处为获取日志关键字内容，用try｛｝catch(){}防止异常影响主流程
                }
                log.info(logService.formatMap(msg, station2.getStationNoL1(), "", logMap));
                //记录提示日志“还未分配工件抓取码放信息，请等待分配完成后再次请求工件信息”----end
                rgppib.setStatus(1);
                return rgppib;
            }
        }
        //获取“待抓取工件预分配实体”。如果“待抓取工件列表”第1条的“分配状态”为“1已分配”，则赋值给“待抓取工件预分配实体”
        PalletPreAllocatePartRealtimes ppapr = JSON.parseObject(JSON.toJSONString(grabPart.get(0)),PalletPreAllocatePartRealtimes.class);
        //存在已分配的工件信息，设置“多次抓取多次码放工件信息Bean”的属性，执行以下逻辑：
        rgppib.setSort_number(ppapr.getSort_number());//工件序号
        rgppib.setPart_model(ppapr.getPart_model());//工件型号
        rgppib.setJoint_grab_no(ppapr.getJoint_grab_no());//联抓编号

        //获取“工件基本信息”。调用“工件信息part_info属性说明”方法
        Map partInfoJsonObject = returnPartService.getPartInfo(task.getCasing_model(), task.getTask_no(), ppapr.getSort_number(), station3.getStationNo(),
                station3.getStationType(), Integer.parseInt(station3.getStationShortName()), station2.getOriginPosition(), casing.getSteel_length(),
                casing.getSteel_width(), x_offset, fileName, 0);
        rgppib.setPart_info(partInfoJsonObject);//工件信息

        //“获取已规划抓工件信息”。从redis中获取key为“iicpWeb:{入参“三级工位实体”的“工位编号”}:jointGrab:{入参任务编号}#{“可抓工件预分配实体”的“工件序号”}”
        List<Map<String, String>> mapArrayList = new ArrayList<>();//按条件查出来的
//        String key = "iicpWeb:" + station3.getParentId() + ":jointGrab:" + station3.getStationNo()+":"+task.getTask_no()+":"+ppapr.getSort_number();
        String grabPutTypes = station3.getGrabPutTypes();
        if(grabPutTypes.contains(","))grabPutTypes=grabPutTypes.substring(1,grabPutTypes.length()-1);
        String key = "iicpWeb:" + station3.getParentId() + ":jointGrab:"+grabPutTypes+":" + station3.getStationNo()+":"+task.getTask_no()+":"+ppapr.getSort_number();
        try {
            ObjectMapper mapper = new ObjectMapper();
            Object redisObject = redisService.get(key);
            MultiGrabPart multiGrabPart = null;
            if (redisObject != null){
                Map<String, Object> redisMap = mapper.readValue(StringUtils.getStringValue(redisService.get(key)), Map.class);
                if (redisMap != null) {
                    multiGrabPart = JSON.parseObject(JSON.toJSONString(redisMap),MultiGrabPart.class);
                }
            }
            //如果为空，记录错误日志“在缓存中未找到工件的预分配抓取码放数据”
            if(null == multiGrabPart){
                Map<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
                keyFieldsMap.put("REQUEST_ID", request_log_id);
                keyFieldsMap.put("TASK_NO", ppapr.getTask_no());
                keyFieldsMap.put("CASING_MODEL", ppapr.getCasing_model());
                keyFieldsMap.put("SORT_NUMBER",ppapr.getSort_number());
                log.error(logService.formatMap("在缓存中未找到工件的预分配抓取码放数据", station2.getStationNoL1(), "", keyFieldsMap));
                rgppib.setStatus(1);
                return rgppib;
            }

            //设置端拾器信息
            //获取“基于钢板原点的工件抓取点X,Y”
            double[] grabSteelArray = returnPartService.coordConvert(multiGrabPart.getGrabXSteel(), multiGrabPart.getGrabYSteel(), casing.getSteel_length(), casing.getSteel_width(),station3.getOriginPosition(), x_offset, 0);
            //⑩将“配磁信息”变量赋值给“多次抓取多次码放返回工件信息Bean”的“磁吸信息”。
            LinkedHashMap<String,Object> sucker = new LinkedHashMap<>();
            sucker.put("left_right",1);//左/右侧桁架端拾器,1左侧端拾器，2右侧端拾器，3中间端拾器
            sucker.put("sucker_id",0);//端拾器ID 取自sizeType字段
            sucker.put("sucker_no","");//吸盘编号，用于调试
            sucker.put("slide_no","");//吸盘片编号，用于调试
            sucker.put("grab_steel_x_px",0);//基于钢板原点的抓取点位置X坐标像素值
            sucker.put("grab_steel_x_mm",grabSteelArray[0]);//基于钢板原点的抓取点位置X坐标毫米值
            sucker.put("grab_steel_y_px",0);//基于钢板原点的抓取点位置Y坐标像素值
            sucker.put("grab_steel_y_mm",grabSteelArray[1]);//基于钢板原点的抓取点位置Y坐标毫米值
            sucker.put("grab_x_px",0);//基于钢板工件左上角的抓取点位置X坐标像素值
            sucker.put("grab_x_mm",0);//基于钢板工件左上角的抓取点位置X坐标毫米值
            sucker.put("grab_y_px",0);//基于钢板工件左上角的抓取点位置Y坐标像素值
            sucker.put("grab_y_mm",0);//基于钢板工件左上角的抓取点位置Y坐标毫米值
            sucker.put("magnetic_tool_type",0);//端拾器类型，用于调试
            sucker.put("grab_height",casing.getSteel_thickness());//抓取工件前端拾器相对于钢板底部的高度，即工件的厚度mm值
            sucker.put("grab_rotation_angle",multiGrabPart.getGrabRotationAngle());//抓取工件前端拾器旋转角度。顺时针角度为正数，逆时针角度为负数，与钢板平行为0°
            sucker.put("put_x_mm",multiGrabPart.getPutX());//基于标准工件左上角的放置点位置X坐标毫米值 对于分拣到传送带时使用此放置属性（从套料图端拾器中获取）
            sucker.put("put_y_mm",multiGrabPart.getPutY());//基于标准工件左上角的放置点位置Y坐标毫米值 对于分拣到传送带时使用此放置属性（从套料图端拾器中获取）
            sucker.put("put_rotation_angle",multiGrabPart.getPlaceSuckerAngle());//放置工件时的旋转角度（从套料图端拾器中获取）
            sucker.put("screw_config",0);//丝杠长度
            sucker.put("cylinder_config",new JSONArray());//吸柱通电情况，
            sucker.put("cylinder_hex_values",multiGrabPart.getCylinderHexValues());//吸柱通电情况HEX格式表示值
            sucker.put("magnetic_force_grade",5);//吸力挡位
            rgppib.setSuckers(sucker);

            //设置“托盘信息”信息
            //将“托盘信息”变量添加到JSONArray后，赋值给“多次抓取多次码放返回工件信息Bean”的“托盘信息”属性
            LinkedHashMap<String,Object> pallet = new LinkedHashMap<>();
            pallet.put("pallet",multiGrabPart.getPalletPositionNo());//托盘位置编号
            pallet.put("pallet_sn",StringUtils.getIntegerValue(multiGrabPart.getPalletSn()));//托盘顺序号
            pallet.put("pallet_area_no",multiGrabPart.getPalletPostStackPartId());//托盘已码放工件记录id
            pallet.put("palletPostStackPartId",multiGrabPart.getPalletPostStackPartId());//托盘已码放工件记录id
            pallet.put("is_first_used",multiGrabPart.getPreQty()==1?1:0);//托盘是否第一次使用
            pallet.put("pallet_id",multiGrabPart.getPalletNo());//托盘编号
            pallet.put("put_rotation_angle",multiGrabPart.getPlaceSuckerAngle());//放置工件前端拾器旋转角度
            pallet.put("put_x_mm_old",0);//自动配置端拾器时计算的基于托盘左上角的放置点位置X坐标毫米值，用于调试
            pallet.put("put_y_mm_old",0);//自动配置端拾器时计算的基于托盘左上角的放置点位置Y坐标毫米值，用于调试
            pallet.put("put_x_mm",multiGrabPart.getPalletPutX());//基于托盘左上角的放置点位置X坐标毫米值
            pallet.put("put_y_mm",multiGrabPart.getPalletPutY());//基于托盘左上角的放置点位置Y坐标毫米值
            pallet.put("put_height_mm",multiGrabPart.getPrePalletizedHeight());//端拾器放置高度mm值，即当前已码放工件高度再加上一个工件的厚度
            rgppib.setPallet(pallet);
            List<Map<String, Object>> laseGrabPart = palletPreAllocatePartRealtimesService.getNotGrabPalletPreAllocatePartRealtimes(station3.getStationNo(),task.getTask_no(),ppapr.getJoint_grab_no(),(ppapr.getSort_order_num()+1));
            rgppib.setWait_next(laseGrabPart.size()>0?1:0);
        } catch (IOException e) {
            rgppib.setStatus(1);
        }
        return rgppib;
    }
}
