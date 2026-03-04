package com.tjpd.sortingMatching.ccs.simulation.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.station.service.StationService;
import org.apache.commons.io.FileUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 * 模拟中控测试类
 * */
@Controller
@RequestMapping("/simulation")
public class SimulationController {

    //模拟中控接收"反馈任务解析结果"
    @RequestMapping("/reportParsingResults.do")
    @ResponseBody
    public IicpResponseBody reportParsingResults(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收套料图解析结果");
        return responseBody;
    }

    @RequestMapping("/reportParsingResultsForJq.do")
    @ResponseBody
    public Map<String,Object> reportParsingResultsForJq(@RequestBody IicpRequestBody data) {
        //组织响应头
        Map<String,Object> result = new HashMap<>();
        result.put("code",200);
        result.put("msg", "success");
        return result;
    }

    @RequestMapping("/reportParsingResults1.do")
    @ResponseBody
    public IicpResponseBody reportParsingResults1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收套料图解析结果响应错误");
        return responseBody;
    }

    //模拟中控接收"反馈分拣工位分拣完成"
    @RequestMapping("/reportStationSortingFinish.do")
    @ResponseBody
    public Object reportStationSortingFinish(@RequestBody Object data) {
        StationService stationService = BeanUtil.getBean(StationService.class);
        String sysCode = stationService.getParam("sys_code");
        if ("jiaqiangfj".equals(sysCode)){
            Map<String, Object> map = new HashMap<>();
            map.put("code",200);
            map.put("msg","成功接收工位分拣完成");
            map.put("data",null);
            return map;
        }
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
//        String request_code = data.getRequest_code();
//        responseBody.setRequest_code(request_code);
        responseBody.setRequest_code("request_code");
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收工位分拣完成");
        return responseBody;

    }
    @RequestMapping("/reportStationSortingFinish1.do")
    @ResponseBody
    public IicpResponseBody reportStationSortingFinish1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收工位分拣完成响应错误");
        return responseBody;
    }

    //模拟中控接收"反馈分拣单工件报工"
    @RequestMapping("/reportSinglePartComplete/1.do")
    @ResponseBody
    public Object reportSinglePartComplete1(@RequestBody IicpRequestBody data){
        StationService stationService = BeanUtil.getBean(StationService.class);
        String sysCode = stationService.getParam("sys_code");
        if ("jiaqiangfj".equals(sysCode)){
            Map<String, Object> map = new HashMap<>();
            map.put("code",200);
            map.put("msg","向中控子系统发送【反馈分拣单工件报工】发送成功");
            map.put("data",null);
            return map;
        }
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        String response_data = "向中控子系统发送【反馈分拣单工件报工】发送成功";
        responseBody.setResponse_data(response_data);
        return responseBody;
    }
    @RequestMapping("/reportSinglePartComplete1/1.do")
    @ResponseBody
    public IicpResponseBody reportSinglePartComplete11(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        String response_data = "向中控子系统发送【反馈分拣单工件报工】响应错误";
        responseBody.setResponse_data(response_data);
        return responseBody;
    }

    //模拟中控接收"反馈工件码盘结果"
    @RequestMapping("/reportSinglePartComplete/2.do")
    @ResponseBody
    public IicpResponseBody reportSinglePartComplete2(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        String response_data = "向中控子系统发送【反馈工件码盘结果】发送成功";
        responseBody.setResponse_data(response_data);
        return responseBody;
    }
    @RequestMapping("/reportSinglePartComplete1/2.do")
    @ResponseBody
    public IicpResponseBody reportSinglePartComplete21(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        String response_data = "向中控子系统发送【反馈工件码盘结果】响应错误";
        responseBody.setResponse_data(response_data);
        return responseBody;
    }

    //模拟中控接收“反馈打码工位打码完成”
    @RequestMapping("/reportStationCodingFinish.do")
    @ResponseBody
    public IicpResponseBody reportStationCodingFinish(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收工位打码完成");
        return responseBody;
    }
    @RequestMapping("/reportStationCodingFinish1.do")
    @ResponseBody
    public IicpResponseBody reportStationCodingFinish1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收工位打码完成响应错误");
        return responseBody;
    }

    //模拟中控接收分拣系统更换/呼叫托盘
    @RequestMapping("/reportReplacePallet.do")
    @ResponseBody
    public Object reportReplacePallet(@RequestBody IicpRequestBody data){
        StationService stationService = BeanUtil.getBean(StationService.class);
        String sysCode = stationService.getParam("sys_code");
        if ("jiaqiangfj".equals(sysCode)){
            Map<String, Object> map = new HashMap<>();
            map.put("code",200);
            map.put("msg","成功接收分拣系统更换/呼叫托盘");
            map.put("data",null);
            return map;
        }
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setStationNo1(data.getStationNo1());
        responseBody.setResponse_data("成功接收分拣系统更换/呼叫托盘");
        return responseBody;
    }
    @RequestMapping("/reportReplacePalletForJq.do")
    @ResponseBody
    public Map<String,Object> reportReplacePalletForJq(@RequestBody IicpRequestBody data){
        //组织响应头
        Map<String,Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("msg", "success");
        result.put("data", null);
        return result;
    }

    @RequestMapping("/reportReplacePallet1.do")
    @ResponseBody
    public Object reportReplacePallet1(@RequestBody IicpRequestBody data){
        StationService stationService = BeanUtil.getBean(StationService.class);
        String sysCode = stationService.getParam("sys_code");
        if ("jiaqiangfj".equals(sysCode)){
            Map<String, Object> map = new HashMap<>();
            map.put("code",400);
            map.put("msg","接收分拣系统更换/呼叫托盘响应错误");
            map.put("data",null);
            return map;
        }
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setStationNo1(data.getStationNo1());
        responseBody.setResponse_data("接收分拣系统更换/呼叫托盘响应错误");
        return responseBody;
    }

    //模拟中控接收“反馈钢板格栅托盘和虚拟托盘同时步进”
    @RequestMapping("/trayBothStep.do")
    @ResponseBody
    public IicpResponseBody trayBothStep(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收钢板格栅托盘和虚拟托盘同时步进报工");
        return responseBody;
    }
    @RequestMapping("/trayBothStep1.do")
    @ResponseBody
    public IicpResponseBody trayBothStep1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收钢板格栅托盘和虚拟托盘同时步进报工响应错误");
        return responseBody;
    }

    //模拟中控接收"反馈已使用打码内容"
    @RequestMapping("/reportUsedCodingContent.do")
    @ResponseBody
    public IicpResponseBody reportUsedCodingContent(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收分拣系统已使用打码内容");
        return responseBody;
    }
    @RequestMapping("/reportUsedCodingContent1.do")
    @ResponseBody
    public IicpResponseBody reportUsedCodingContent1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收分拣系统已使用打码内容响应错误");
        return responseBody;
    }

    //模拟中控接收分拣系统心跳信号
    @RequestMapping("/reportHeartbeat.do")
    @ResponseBody
    public IicpResponseBody reportHeartbeat(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收分拣系统心跳信号");
        return responseBody;
    }
    @RequestMapping("/reportHeartbeat1.do")
    @ResponseBody
    public IicpResponseBody reportHeartbeat1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收分拣系统心跳信号响应错误");
        return responseBody;
    }

    //模拟中控接收分拣系统故障反馈
    @RequestMapping("/reportFault.do")
    @ResponseBody
    public IicpResponseBody reportFault(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收分拣系统故障反馈");
        return responseBody;
    }
    @RequestMapping("/reportFault1.do")
    @ResponseBody
    public IicpResponseBody reportFault1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收分拣系统故障反馈响应错误");
        return responseBody;
    }

    //模拟中控接收托盘倒跺信号
    @RequestMapping("/reportPalletOverturning.do")
    @ResponseBody
    public IicpResponseBody reportPalletOverturning(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收分拣系统托盘倒跺信号");
        return responseBody;
    }
    @RequestMapping("/reportPalletOverturning1.do")
    @ResponseBody
    public IicpResponseBody reportPalletOverturning1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收分拣系统托盘倒跺信号响应错误");
        return responseBody;
    }

    //模拟中控接收行程受限异常信号
    @RequestMapping("/reportTravelLimited.do")
    @ResponseBody
    public IicpResponseBody reportTravelLimited(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收分拣系统行程受限异常信号");
        return responseBody;
    }
    @RequestMapping("/reportTravelLimited1.do")
    @ResponseBody
    public IicpResponseBody reportTravelLimited1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收分拣系统行程受限异常信号响应错误");
        return responseBody;
    }

    //模拟中控接收单张钢板码盘完成报工
    @RequestMapping("/reportSingleTaskPalletizingComplete.do")
    @ResponseBody
    public IicpResponseBody reportSingleTaskPalletizingComplete(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收单张钢板码盘完成报工信号");
        return responseBody;
    }
    @RequestMapping("/reportSingleTaskPalletizingComplete1.do")
    @ResponseBody
    public IicpResponseBody reportSingleTaskPalletizingComplete1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("成功接收单张钢板码盘完成报工信号响应错误");
        return responseBody;
    }

    //模拟中控接收分拣系统反馈工件流件异常信息
    @RequestMapping("/reportPartFlowComponentException.do")
    @ResponseBody
    public IicpResponseBody reportPartFlowComponentException(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收分拣系统工件流件异常信息");
        return responseBody;
    }
    @RequestMapping("/reportPartFlowComponentException1.do")
    @ResponseBody
    public IicpResponseBody reportPartFlowComponentException1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收分拣系统工件流件异常信息响应错误");
        return responseBody;
    }

    //模拟发送虚拟托盘步进
    @RequestMapping("/virtualTrayStep.do")
    @ResponseBody
    public IicpResponseBody virtualTrayStep(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收虚拟托盘步进信号");
        return responseBody;
    }
    @RequestMapping("/virtualTrayStep1.do")
    @ResponseBody
    public IicpResponseBody virtualTrayStep1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收虚拟托盘步进信号响应错误");
        return responseBody;
    }

    //模拟宁乡AGV接口接收"AGV接口发送托盘更换请求"请求
    @RequestMapping("/agvReceivePalletReady.do")
    @ResponseBody
    public JSONObject agvReceivePalletReady(@RequestBody String data){
        JSONObject dataObject = JSONObject.parseObject(data);
        Object reqCode = dataObject.get("reqCode");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code","0");
        jsonObject.put("data",dataObject.get("taskCode"));
        jsonObject.put("message","成功");
        jsonObject.put("reqCode",reqCode);
        return jsonObject;
    }
    @RequestMapping("/agvReceivePalletReady1.do")
    @ResponseBody
    public JSONObject agvReceivePalletReady1(@RequestBody String data){
        JSONObject dataObject = JSONObject.parseObject(data);
        Object reqCode = dataObject.get("reqCode");
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("code","1");
        jsonObject.put("data",dataObject.get("taskCode"));
        jsonObject.put("message","响应错误");
        jsonObject.put("reqCode",reqCode);
        return jsonObject;
    }

    //中控系统接收获取已人工分拣列表
    @RequestMapping(value = "simulationSortedPartList.do", method = RequestMethod.POST)
    @ResponseBody
    public IicpResponseBody simulationSortedPartList(@RequestBody IicpRequestBody data) {
        IicpResponseBody responseBody = new IicpResponseBody();
        String json = JSONObject.toJSONString(data);
        JSONObject jsonObjectBody = JSON.parseObject(json);
        JSONObject jsonObject = jsonObjectBody.getJSONObject("request_data");
        String mission_no = jsonObject.getString("mission_no");//任务编号
        File scanFile = new File("D:\\website\\shareFiles\\tz_fj\\css\\simulationSortedPartList.json");
        JSONArray jsonArray = new JSONArray();
        if (scanFile.exists()){
            if (!scanFile.isDirectory()){
                try {
                    String jsonString = FileUtils.readFileToString(scanFile);
                    JSONObject parseObject = JSONObject.parseObject(jsonString);
                    jsonArray = parseObject.getJSONArray("part_list");
                } catch (IOException e) {
                    e.printStackTrace();
                }

            }
        }
        JSONObject map = new JSONObject();
        map.put("mission_no",mission_no);
        map.put("part_list",jsonArray);
        responseBody.setRequest_code(data.getRequest_code());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        responseBody.setResponse_time(sdf.format(new Date()));
        responseBody.setResponse_result(0);
        responseBody.setResponse_data(map);
        return responseBody;
    }
    @RequestMapping(value = "simulationSortedPartList1.do", method = RequestMethod.POST)
    @ResponseBody
    public IicpResponseBody simulationSortedPartList1(@RequestBody IicpRequestBody data) {
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setRequest_code(data.getRequest_code());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        responseBody.setResponse_time(sdf.format(new Date()));
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收获取已人工分拣列表响应错误");
        return responseBody;
    }

    //模拟 中控系统接收获取已人工分拣列表
    @RequestMapping(value = "isCanTogetherStep.do", method = RequestMethod.POST)
    @ResponseBody
    public IicpResponseBody isCanTogetherStep(@RequestBody IicpRequestBody data) {
        IicpResponseBody responseBody = new IicpResponseBody();
        String json = JSONObject.toJSONString(data);
        JSONObject jsonObjectBody = JSON.parseObject(json);
        JSONObject jsonObject = jsonObjectBody.getJSONObject("request_data");
        boolean can_step = true;
        File scanFile = new File("D:\\website\\shareFiles\\tz_fj\\css\\isCanTogetherStep.json");
        if (scanFile.exists()){
            if (!scanFile.isDirectory()){
                try {
                    String jsonString = FileUtils.readFileToString(scanFile);
                    JSONObject parseObject = JSONObject.parseObject(jsonString);
                    can_step = parseObject.getBoolean("can_step");
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        JSONObject map = new JSONObject();
        map.put("can_step",can_step);
        responseBody.setRequest_code(data.getRequest_code());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        responseBody.setResponse_time(sdf.format(new Date()));
        responseBody.setResponse_result(0);
//        responseBody.setResponse_data(JSON.toJSONString(map));
        responseBody.setResponse_data(map);
        return responseBody;
    }
    @RequestMapping(value = "isCanTogetherStep1.do", method = RequestMethod.POST)
    @ResponseBody
    public IicpResponseBody isCanTogetherStep1(@RequestBody IicpRequestBody data) {
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setRequest_code(data.getRequest_code());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        responseBody.setResponse_time(sdf.format(new Date()));
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收获取已人工分拣列表响应错误");
        return responseBody;
    }

    /**
     * 模拟 Json 坐标数据
     *
     * @return
     * hexj
     */
    @RequestMapping(value = "processDrawingFiles.do", method = RequestMethod.GET)
    @ResponseBody
    public JSONObject processDrawingFiles(@RequestParam(value = "NestID") String NestID,@RequestParam(value = "Encryption") Boolean Encryption) {
        String nestID = NestID;

        File scanFile = new File("D:\\website\\shareFiles\\synx_fj\\ccs\\"+nestID+".json");

        if (scanFile.exists()){
            if (!scanFile.isDirectory()){
                try {
                    String jsonString = FileUtils.readFileToString(scanFile);
                    JSONObject parseObject = JSONObject.parseObject(jsonString);
                    return parseObject;
                } catch (IOException e) {
                    e.printStackTrace();
                }

            }
        }

        return new JSONObject();

    }

    /**
     * 模拟 LES接收请求来料托盘清单
     * @param data
     * @return
     * zhangyong
     */
    @RequestMapping(value = "requestSourcePalletListService.do")
    @ResponseBody
    public IicpResponseBody requestSourcePalletListService(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收请求来料托盘清单");
        return responseBody;
    }

    @RequestMapping(value = "requestSourcePalletListService1.do")
    @ResponseBody
    public IicpResponseBody requestSourcePalletListService1(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收请求来料托盘清单响应错误");
        return responseBody;
    }

    /**
     * 模拟 LES接收呼叫托盘
     * @param data
     * @return
     * zhangyong
     */
    @RequestMapping(value = "requestPalletService.do")
    @ResponseBody
    public IicpResponseBody requestPalletService(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("成功接收呼叫托盘");
        return responseBody;
    }

    @RequestMapping(value = "requestPalletService1.do")
    @ResponseBody
    public IicpResponseBody requestPalletService1(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("接收呼叫托盘响应错误");
        return responseBody;
    }

    /**
     * 模拟 LES接收申请拉走托盘
     * @param data
     * @return
     * zhangyong
     */
    @RequestMapping(value = "requestTakeAwayPallet.do")
    @ResponseBody
    public IicpResponseBody requestTakeAwayPallet(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【ATS向LES申请拉走托盘】发送成功");
        return responseBody;
    }
    @RequestMapping(value = "requestTakeAwayPallet1.do")
    @ResponseBody
    public IicpResponseBody requestTakeAwayPallet1(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("【ATS向LES申请拉走托盘】响应错误");
        return responseBody;
    }

    /**
     * 模拟 LES接收上报异常信息
     * @param data
     * @return
     * zhangyong
     */
    @RequestMapping(value = "reportAbnormal.do")
    @ResponseBody
    public IicpResponseBody reportAbnormal(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("从视觉子系统接收【异常信息】成功");
        return responseBody;
    }

    @RequestMapping(value = "reportAbnormal1.do")
    @ResponseBody
    public IicpResponseBody reportAbnormal1(@RequestBody IicpRequestBody data) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("从视觉子系统接收【异常信息】响应错误");
        return responseBody;
    }

    /**
     * 模拟HTTP协议通讯 打码机系统接受开始打码
     * @param data
     * @return
     */
    @RequestMapping(value = "/startCode.do")
    @ResponseBody
    public LinkedHashMap<String, Object> startCode(@RequestBody String data) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("timestamp", System.currentTimeMillis());
        linkedHashMap.put("code", "0");
        linkedHashMap.put("message", "成功接收开始打码请求");
        linkedHashMap.put("success", "true");
        linkedHashMap.put("data", "成功接收开始打码请求");
        return linkedHashMap;
    }
    @RequestMapping(value = "/startCode1.do")
    @ResponseBody
    public LinkedHashMap<String, Object> startCode1(@RequestBody IicpRequestBody data) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("timestamp", System.currentTimeMillis());
        linkedHashMap.put("code", "1");
        linkedHashMap.put("message", "接收开始打码请求响应错误");
        linkedHashMap.put("success", "true");
        linkedHashMap.put("data", "接收开始打码请求响应错误");
        return linkedHashMap;
    }

    //模拟中控接收ATS向LES上报来料托盘使用情况
    @RequestMapping("/reportSourcePalletUsage.do")
    @ResponseBody
    public IicpResponseBody reportSourcePalletUsage(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【ATS向LES上报来料托盘使用情况】发送成功");
        return responseBody;
    }
    @RequestMapping("/reportSourcePalletUsage1.do")
    @ResponseBody
    public IicpResponseBody reportSourcePalletUsage1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("【ATS向LES上报来料托盘使用情况】响应错误");
        return responseBody;
    }

    //模拟中控接收ATS向LES上报来料托盘使用情况
    @RequestMapping("/synchronizeStandardPart.do")
    @ResponseBody
    public IicpResponseBody synchronizeStandardPart(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【ATS向LES同步标准工件】发送成功");
        return responseBody;
    }
    @RequestMapping("/synchronizeStandardPart1.do")
    @ResponseBody
    public IicpResponseBody synchronizeStandardPart1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("【ATS向LES同步标准工件】响应错误");
        return responseBody;
    }

    //模拟中控接收ATS向LES取消托盘转运
    @RequestMapping("/cancelPalletTransport.do")
    @ResponseBody
    public IicpResponseBody cancelPalletTransport(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【ATS向LES取消托盘转运】发送成功");
        return responseBody;
    }

    @RequestMapping("/applicationPalletTransport.do")
    @ResponseBody
    public IicpResponseBody applicationPalletTransport(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("【ATS向LES申请托盘转运】发送成功");
        return responseBody;
    }

    @RequestMapping("/cancelPalletTransport1.do")
    @ResponseBody
    public IicpResponseBody cancelPalletTransport1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("【ATS向LES取消托盘转运】响应错误");
        return responseBody;
    }

    @RequestMapping("/synPalletType.do")
    @ResponseBody
    public IicpResponseBody synPalletType(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("从视觉子系统接收【同步托盘类型配置数据】成功");
        return responseBody;
    }
    @RequestMapping("/synPalletType1.do")
    @ResponseBody
    public IicpResponseBody synPalletType1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("从视觉子系统接收【同步托盘类型配置数据】响应错误");
        return responseBody;
    }

    @RequestMapping("/synPalletPositions.do")
    @ResponseBody
    public IicpResponseBody synPalletPositions(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("从视觉子系统接收【同步托盘位置配置数据】成功");
        return responseBody;
    }
    @RequestMapping("/synPalletPositions1.do")
    @ResponseBody
    public IicpResponseBody synPalletPositions1(@RequestBody IicpRequestBody data) {
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("从视觉子系统接收【同步托盘位置配置数据】响应错误");
        return responseBody;
    }

    //模拟反馈工件开始分拣
    @RequestMapping("/reportPartStartSorting.do")
    @ResponseBody
    public IicpResponseBody reportPartStartSorting(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(0);
        responseBody.setResponse_data("向中控子系统发送【反馈工件开始分拣】发送成功");
        return responseBody;
    }
    //模拟反馈工件开始分拣(响应错误)
    @RequestMapping("/reportPartStartSorting1.do")
    @ResponseBody
    public IicpResponseBody reportPartStartSorting1(@RequestBody IicpRequestBody data){
        //组织响应头
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        IicpResponseBody responseBody = new IicpResponseBody();
        responseBody.setResponse_time(sdf.format(new Date()));
        String request_code = data.getRequest_code();
        responseBody.setRequest_code(request_code);
        responseBody.setResponse_result(1);
        responseBody.setResponse_data("向中控子系统发送【反馈工件开始分拣】响应错误");
        return responseBody;
    }

    //模拟视觉子系统接收--------------------------------------------start---------------------------------------------------
    @RequestMapping("/vision/{type}.do")
    @ResponseBody
    public JSONObject simulationVision(@RequestBody String data,@PathVariable("type") String type){
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("response_result","0");
        String msg = "成功接收";
        //根据type的不同值，设置msg的值
        switch (type){
            case "startSorting":    //模拟视觉子系统接收-钢板就位
                msg = "成功接收【钢板就位】";
                break;
            case "returnPart":  //模拟视觉子系统接收-钢板的工件信息
                msg = "成功接收【钢板的工件信息】";
                break;
            case "partTemplate":   //模拟视觉子系统接收-工件匹配模板
                msg = "成功接收【工件匹配模板】";
                break;
            case "deletePartTemplate": //模拟视觉子系统接收-删除工件模板
                msg = "成功接收【删除工件模板】";
                break;
            case "codeContent": //模拟视觉子系统接收-工件打码内容
                msg = "成功接收【工件打码内容】";
                break;
            case "finishSorting": //模拟视觉子系统接收-结束分拣钢板信号
                msg = "成功接收【结束分拣钢板信号】";
                break;
            case "returnPallet": //模拟视觉子系统接收-工件托盘位置
                msg = "成功接收【工件托盘位置】";
                break;
            case "pushError":   //模拟视觉子系统接收-分拣过程异常信息
                msg = "成功接收【分拣过程异常信息】";
                break;
            case "polish": //模拟视觉子系统接收-开始打磨工件
                msg = "成功接收【开始打磨工件】";
                break;
            default:
                msg = "成功接收";
        }
        jsonObject.put("response_data",msg);
        return jsonObject;
    }
    @RequestMapping("/vision/error/{type}.do")
    @ResponseBody
    public JSONObject simulationErrorVisionStartSorting(@RequestBody String data,@PathVariable("type") String type){
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("response_result","1");
        String msg = "接收失败";
        //根据type的不同值，设置msg的值
        switch (type){
            case "startSorting":    //模拟视觉子系统接收-钢板就位
                msg = "【钢板就位】接收失败";
                break;
            case "returnPart":  //模拟视觉子系统接收-钢板的工件信息
                msg = "【钢板的工件信息】接收失败";
                break;
            case "partTemplate":   //模拟视觉子系统接收-工件匹配模板
                msg = "【工件匹配模板】接收失败";
                break;
            case "deletePartTemplate": //模拟视觉子系统接收-删除工件模板
                msg = "【删除工件模板】接收失败";
                break;
            case "codeContent": //模拟视觉子系统接收-工件打码内容
                msg = "【工件打码内容】接收失败";
                break;
            case "finishSorting": //模拟视觉子系统接收-结束分拣钢板信号
                msg = "【结束分拣钢板信号】接收失败";
                break;
            case "returnPallet": //模拟视觉子系统接收-工件托盘位置
                msg = "【工件托盘位置】接收失败";
                break;
            case "pushError":   //模拟视觉子系统接收-分拣过程异常信息
                msg = "【分拣过程异常信息】接收失败";
                break;
            case "polish": //模拟视觉子系统接收-开始打磨工件
                msg = "【开始打磨工件】接收失败";
                break;
            default:
                msg = "接收失败";
        }
        jsonObject.put("response_data",msg);
        return jsonObject;
    }
    //模拟视觉子系统接收--------------------------------------------end---------------------------------------------------

}
