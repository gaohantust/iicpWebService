package com.tjpd.setting.param.system.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.setting.param.cameraconfig.domain.CameraConfig;
import com.tjpd.setting.param.cameraconfig.service.CameraConfigService;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.setting.param.system.domain.Param;
import com.tjpd.setting.param.system.domain.Params;
import com.tjpd.setting.param.system.service.ParamsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.*;

/**
 * @ClassName ParamsController
 * @Version 1.0
 */
@Controller
@RequestMapping("/params")
public class ParamsController extends BaseController<Params> {

    @Autowired
    private ParamsService paramsService;
    @Autowired
    private DataInterfaceParamService dataInterfaceParamService;
    @Autowired
    private CameraConfigService cameraConfigService;
    @Autowired
    private SendFailureMessagesService sendFailureMessagesService;
    @Override
    public BaseService<Params> getService() {
        return paramsService;
    }

    /**
     * 获取视觉参数
     *
     * @return
     */
    @RequestMapping("/getSystemCode.do")
    @ResponseBody
    public String getSystemCode() {
        String systemCode = paramsService.getParam("sys_code");
        return JSONUtil.getJson(systemCode);
    }

    /**
     * 获取系统参数
     *
     * @return
     */
    @RequestMapping("/getParams/{type}.do")
    @ResponseBody
    public String getSystemParams(@PathVariable("type") String type) {
        List<Params> params = paramsService.getParams(type);
        params.forEach(param -> {
            Map<String, Object> map = new HashMap<String,Object>();
            String dictCode = param.getDictCode();
            String listSql = param.getListSql();
            List<Param> list = new ArrayList<Param>();
            if(StringUtils.isNotEmpty(dictCode)){
                listSql = "select code,name from pl_dictionary where parent = (select id from pl_dictionary where code = '"+dictCode+"')";
            }
            if(StringUtils.isNotEmpty(listSql)){
                List<Map<String, Object>> listData =  paramsService.findListBySql(listSql, null);
                listData.forEach(item -> {
                    Param temp = new Param();
                    temp.setCode(StringUtils.getStringValue(item.get("code")));
                    temp.setName(StringUtils.getStringValue(item.get("name")));
                    list.add(temp);
                });
                param.setListData(list);
            }
        });
        return JSONUtil.getJson(params);
    }

    /**
     * 获取磁吸配置参数
     *
     * @return
     */
    @RequestMapping("/getSuckerParam.do")
    @ResponseBody
    public String getSuckerParams() {
        List<Params> params = paramsService.getParams("sucker");
        paramsService.updateSuckerParams(params,true);
        return JSONUtil.getJson(params);
    }

    /**
     * 获取中控参数
     *
     * @return
     */
    @RequestMapping("/getCcsParam.do")
    @ResponseBody
    public String getCcsParam() {
        List<Params> params = paramsService.getParams("ccs");
        Map<String, Object> map = new HashMap<String,Object>();
        map.put("production_environment", paramsService.getParam("production_environment"));
        map.put("params",params);
        return JSONUtil.getJson(map);
    }
    /**
     * 获取打码参数
     *
     * @return
     */
    @RequestMapping("/getCodeParams.do")
    @ResponseBody
    public String getCodeParams() {
        List<Params> params = paramsService.getParams("code");
        return JSONUtil.getJson(params);
    }
    /**
     * 获取数据接口参数
     * @return
     */
    @RequestMapping("/getInterfaceParams.do")
    @ResponseBody
    public String getInterfaceParams() {
        List<DataInterfaceParam> groupParams = dataInterfaceParamService.getGroupParams();
        List<Map<String, Object>> mapList =  new ArrayList<>();
        for(int i = 0 ;i < groupParams.size() ; i++){
            DataInterfaceParam dataInterfaceParam = groupParams.get(i);
            List<DataInterfaceParam> params = dataInterfaceParamService.getParams(dataInterfaceParam.getId());
            Map<String, Object> map = new HashMap<String,Object>();
            map.put("group",dataInterfaceParam.getInterfaceName());
            map.put("params",params);
            map.put("id",dataInterfaceParam.getId());
            mapList.add(map);
        }
        Map<String, Object> map = new HashMap<String,Object>();
        map.put("params",mapList);
        map.put("production_environment", paramsService.getParam("production_environment"));
        return JSONUtil.getJson(map);
    }

    /**
     * 保存数据接口参数
     * @param dataInterfaceParam
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    @RequestMapping("/saveInterfaceParams.do")
    @ResponseBody
    public String saveInterfaceParams(@RequestBody List<DataInterfaceParam> dataInterfaceParam) {
        dataInterfaceParamService.updateDataInterfaceParams(dataInterfaceParam);
        return "";
    }

    /**
     * 变更数据接口参数状态
     * @param DataInterfaceParam
     * @return
     */
    @RequestMapping("/updateStatus.do")
    @ResponseBody
    public String updateStatus(@RequestBody DataInterfaceParam params) {
        dataInterfaceParamService.updateStatus(params);
        return "";
    }

    /**
     * 保存图纸解析信息（不保存dxf信息）
     *
     * @param dxf
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    @RequestMapping("/saveDrawing.do")
    @ResponseBody
    public String saveDrawing(@RequestBody List<Params> params) {
        paramsService.updateDrawingParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        return JSONUtil.getJson(map);
    }

    /**
     * 保存系统参数信息
     *
     * @param params
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    @RequestMapping("/saveSystem.do")
    @ResponseBody
    public String saveSystem(@RequestBody List<Params> params) {
        paramsService.updateSystemParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        map.put("monitor_center_url", paramsService.getParam("monitor_center_url"));
        return JSONUtil.getJson(map);
    }

    /**
     * 系统参数界面图片上传
     * @param file
     * @param request
     * @param type 1 系统图标  2 产线图
     * @return
     */
    @RequestMapping("/fileUpload/{type}.do")
    @ResponseBody
    public String fileUpload(@RequestParam("file") MultipartFile file, HttpServletRequest request, @PathVariable("type") int type) {
        // 上传文件的默认路径
        String upload_url = SysConfig.getString("uploadPath");//
        // 返回的结果集
        Map<String, String> result = new HashMap<>();
        result.put("result", "failed");
        // 文件名称
        String name = request.getParameter("name");
        // 当前上传片段（从 0 开始）
        Integer chunk = Integer.parseInt(request.getParameter("chunk") == null ? "0" : request.getParameter("chunk"));
        // 文件总片段数（从 1 开始）
        Integer chunks = Integer
                .parseInt(request.getParameter("chunks") == null ? "1" : request.getParameter("chunks"));
        if (!file.isEmpty()) {
            try {
                // 判断存储路径是否存在
                File dirFile = new File(upload_url + (type==1?"/logo/":"/prod_line_image/"));
                if (!dirFile.exists()) {
                    dirFile.mkdirs();
                }

                //生成3位随机数
                int i = (int) (Math.random() * 900 + 100);
                String ranNum = Integer.toString(i);  //3位随机数
                String name1 = "logo"; //文件名称
                String name2 = ".jpg"; //文件后缀名

                String filePath = "";  //文件保存完整路径
                String filePath_Rel = (type==1?"/logo/":"/prod_line_image/") + name1 + ranNum + name2;  //相对路径
                String fileJsPath = name1 + ranNum + name2;
                String logoPath = upload_url + filePath_Rel;
                result.put("logoPath", fileJsPath);
                if (chunks.intValue() == 1) { // 总共1片
                    filePath = upload_url + filePath_Rel;
                    file.transferTo(new File(filePath));
                }
                // 分片上传最后一片时执行(不分片的也执行)
                if (chunk.intValue() + 1 == chunks.intValue()) {
                  /*  // 转存数据库,增加新文件
                    DFile dFile = new DFile();
                    dFile.setEntity_id(entityId);
                    dFile.setEntity_key("logo");
                    dFile.setExt(name.substring(name.lastIndexOf(".") + 1));
                    dFile.setFile_size(new File(filePath).length());
                    dFile.setName(name);
                    dFile.setPath(filePath_Rel);
                    dFile.setType(name.substring(name.lastIndexOf(".") + 1));
                    dFile.setLast_modified_date(new Date());*/
                    result.put("result", "success");
                  //  result.put("id", dFile.getId());
                    result.put("url", filePath);
                    return JSONUtil.getJson(result);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return JSONUtil.getJson(result);
    }

    /**
     * 保存磁吸参数信息
     *
     * @param params
     * @return
     */
    @Transactional(rollbackFor = Exception.class)
    @RequestMapping("/saveSucker.do")
    @ResponseBody
    public String saveSucker(@RequestBody List<Params> params) {
        paramsService.updateSuckerParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        return JSONUtil.getJson(map);
    }

    /**
     * 保存中控参数信息
     *
     * @param params
     * @return
     */
    @RequestMapping("/saveCcsParam.do")
    @ResponseBody
    public String saveCcsParam(@RequestBody List<Params> params) {
        paramsService.updateCcsParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        return JSONUtil.getJson(map);
    }

    /**
     * 保存视觉参数信息
     * @param params
     * @return
     */
    @RequestMapping("/saveVisionParam.do")
    @ResponseBody
    public String saveVisionParam(@RequestBody List<Params> params) {
        paramsService.updateVisionParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        return JSONUtil.getJson(map);
    }

    /**
     * 保存打码参数信息
     *
     * @param params
     * @return
     */
    @RequestMapping("/saveCodeParam.do")
    @ResponseBody
    public String saveCodeParam(@RequestBody List<Params> params) {
        paramsService.updateCodeParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        return JSONUtil.getJson(map);
    }
    /**
     * 保存分拣流程参数参数信息
     *
     * @param params
     * @return
     */
    @RequestMapping("/saveFlowParam.do")
    @ResponseBody
    public String saveFlowParam(@RequestBody List<Params> params) {
        paramsService.updateDrawingParams(params,true);
        Map<String, String> map = new HashMap();
        map.put("code", "success");
        return JSONUtil.getJson(map);
    }

    /**
     * 获取工件palletStrategy数据字典
     * @return
     */
    @RequestMapping("/getPalletStrategy.do")
    @ResponseBody
    public String getPalletStrategy(@RequestBody List<String> obj) {
        String sql = "";
        if(obj.size() == 0){
            sql = "select c.name,c.code,CASE WHEN c.code in  (10000000 ) " +
                    "THEN 1 else 0 END as type from pl_dictionary c where c.parent in " +
                    "(select d.id from pl_dictionary d where d.code = 'pallet_strategy') ORDER BY code";
        }else {
            StringBuffer sb = new StringBuffer();
            sb.append("(");
            for (int i = 0; i < obj.size(); i++) {
                if("" == obj.get(i)){
                    continue;
                }
                sb.append("'"+obj.get(i) + "',");
            }
            sb.deleteCharAt(sb.length() - 1);
            sb.append(")");
            sql = "select c.name,c.code,CASE WHEN c.code in " + sb + " THEN 1 else 0 END as type from pl_dictionary c " +
                    "where c.parent in (select d.id from pl_dictionary d where d.code = 'pallet_strategy') ORDER BY sort_no";
        }

        List<Map<String, Object>> listBySql = paramsService.findListBySql(sql, null);
        return JSONUtil.getJson(listBySql);
    }
    /**
     * 获取工件palletLimit数据字典
     * @return
     */
    @RequestMapping("/getPalletLimit.do")
    @ResponseBody
    public String getPalletLimit(@RequestBody List<String> obj) {
        String sql = "";
        if(obj.size() == 0){
            sql = "select c.name,c.code,CASE WHEN c.code in  (10000000 ) " +
                    "THEN 1 else 0 END as type from pl_dictionary c where c.parent in " +
                    "(select d.id from pl_dictionary d where d.code = 'pallet_limit') ORDER BY code";
        }else {
            StringBuffer sb = new StringBuffer();
            sb.append("(");
            for (int i = 0; i < obj.size(); i++) {
                if("" == obj.get(i)){
                    continue;
                }
                sb.append(obj.get(i) + ",");
            }
            sb.deleteCharAt(sb.length() - 1);
            sb.append(")");
            sql = "select c.name,c.code,CASE WHEN c.code in " + sb + " THEN 1 else 0 END as type from pl_dictionary c " +
                    "where c.parent in (select d.id from pl_dictionary d where d.code = 'pallet_limit') ORDER BY code";
        }

        List<Map<String, Object>> listBySql = paramsService.findListBySql(sql, null);
        return JSONUtil.getJson(listBySql);
    }

    /**
     * 保存分拣错序抓取策略的优先级
     * @return
     */
    @RequestMapping("/sortDisorderingGrab.do")
    @ResponseBody
    public void sortDisorderingGrab(@RequestBody List<String> obj) {
       paramsService.sortDisorderingGrab(obj);
    }

    /**
     * 保存码盘策略的优先级
     * @return
     */
    @RequestMapping("/palletStrategyPriority.do")
    @ResponseBody
    public void palletStrategyPriority(@RequestBody List<String> obj) {
        paramsService.palletStrategyPriority(obj);
    }

    /**
     * 获取中控接口调试接口名称下拉列表
     * @return
     */
    @RequestMapping("/getInterfaceNames.do")
    @ResponseBody
    public String getInterfaceNames() {
        return JSONUtil.getJson(dataInterfaceParamService.getParamsByGroup("11"));
    }

    /**
     * 获取中控接口调试接口名称下拉列表
     * @return
     */
    @RequestMapping("/getPlcInterfaceNames.do")
    @ResponseBody
    public String getPlcInterfaceNames() {
        return JSONUtil.getJson(dataInterfaceParamService.getParamsByGroup("51"));
    }

    /**
     * 查询视觉参数
     * @return
     */
    @RequestMapping("/getVisionParams.do")
    @ResponseBody
    public List getVisionParams() {
        List<CameraConfig> cameraConfigList = cameraConfigService.findAllByTime();
        return cameraConfigList;
    }

    /**
     * 保存视觉相机参数
     * @return
     */
    @RequestMapping("/saveVisionCameraParams.do")
    @ResponseBody
    public JSONObject saveVisionCameraParams(@RequestBody CameraConfig cameraConfig) {
        JSONObject resultJson = new JSONObject();
        if (cameraConfig != null){
            if (StringUtils.isNotEmpty(cameraConfig.getSteel_material())){
                cameraConfigService.save(cameraConfig);
                resultJson.put("code",0);//成功
                resultJson.put("mes","保存成功");
                return resultJson;
            }
            else {
                resultJson.put("code",1);//失败
                resultJson.put("mes","钢板材质不能为空，请重新输入。");
                return resultJson;
            }
        }else {
            resultJson.put("code",1);//失败
            resultJson.put("mes","参数绑定错误！");
            return resultJson;
        }
    }

    /**
     * 删除视觉参数
     * @return
     */
    @RequestMapping("/deleteVisionParams.do")
    @ResponseBody
    public void deleteVisionParams(@RequestBody CameraConfig cameraConfig) {
        cameraConfigService.delete(cameraConfig.getId());
    }

    @RequestMapping("/deleteByGroupId.do")
    @ResponseBody
    public void deleteByGroupId(@RequestBody String id) {
        String sql = "delete from send_failure_messages where interface_id = '"+id+"'";
        sendFailureMessagesService.batchUpdate(sql,null);
    }


    /*
    @RequestMapping("/getExampleJson.do")
    @ResponseBody
    public String getExampleJson(@RequestBody JSONObject requestJson) {
        String id = requestJson.getString("id");
        JSONObject resultJsonObj = new JSONObject();
        // 指定JSON文件路径
        String path = "http://localhost/app/plcInterface/example/message.json";
        try {
            Map<String, Object> map = PostUtil.sendPost(path, "");
            String responseStr = StringUtils.getStringValue(map.get("response"));
            JSONArray response = JSONArray.parseArray(responseStr);
            for (int i = 0; i < response.size(); i++) {
                JSONObject jsonObject = JSONObject.parseObject(JSON.toJSONString(response.get(i)));
                String urlId = jsonObject.getString("id");
                if (id.equals(urlId)){
                    JSONObject message = jsonObject.getJSONObject("message");
                    resultJsonObj = message;
                }
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JSONUtil.getJson(resultJsonObj);

    }*/


}
