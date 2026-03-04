package com.tjpd.sortingMatching.ccs.plc.steelThickness.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.DateUtils;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sortingMatching.ccs.plc.steelThickness.SteelThicknessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class SteelThicknessController{
    @Autowired
    private SteelThicknessService steelThicknessService;
    @Autowired
    private StationService stationService;

    /**
     * 向PLC发送钢板厚度信息
     * @param data
     * @return
     */
    @RequestMapping("/css/sendSteelThickness.do")
    @ResponseBody
    public IicpResponseBody steelThickness(@RequestBody IicpRequestBody data){
        //①　向中控发送钢板厚度。获取发送URL。传入“5204”，调用“调取缓存数据通用方法”获取URL,没有接口URL地址无需向中控发送，退出方法。
        //②　如果上面获取中控接口URL为空，执行以下逻辑：
        IicpResponseBody iicpResponseBody = new IicpResponseBody();
        JSONObject request_data = JSON.parseObject(JSON.toJSONString(data.getRequest_data()));
        /**
         * station_no 工位编号（二级工位）、thickness 钢板厚度、steel_material 钢板材质
         */
        String station_no = request_data.getString("station_no");
        String steel_material = request_data.getString("steel_material");
        double thickness = request_data.getDoubleValue("thickness");

        boolean sendSteelThickness = steelThicknessService.sendSteelThickness(station_no, thickness, steel_material);


        iicpResponseBody.setRequest_code(data.getRequest_code());
        iicpResponseBody.setResponse_result(sendSteelThickness?0:1);
        iicpResponseBody.setResponse_time(DateUtils.getDate2());
        String logMsg = "内部中控系统向PLC发送【钢板厚度】" + (sendSteelThickness ? "成功" : "失败");
        iicpResponseBody.setResponse_data(logMsg);

        return iicpResponseBody;
    }
}
