package com.tjpd.partTemplate;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.UUIDGenerator;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.ccs.halfPallet.service.HalfPalletPullToHousewareService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.ReturnTemplateVisionSenderService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Controller
@RequestMapping("/standardPartTemplate")
public class StandardPartTemplateController {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TemplateService.class);
    private final LogService logService = new LogService();

    @Autowired
    private StationService stationService;
    @Autowired
    private TemplateService templateService;
    @Autowired
    private StationPartTemplateRealtimesService stationPartTemplateRealtimesService;

    @RequestMapping(value = "/pushPartTemplate.do")
    @ResponseBody
    public boolean processTemplate(@RequestBody JSONObject jsonObject){
        String partModelStr = jsonObject.getString("partModels");
        String stationNo1 = jsonObject.getString("stationNo1");
        List<Station> stations = stationService.cloudStations(1, stationNo1, stationNo1, 2);
        String[] partModels = partModelStr.split(",");
        List<String> list = new ArrayList<>();
        for (String partModel : partModels) {
            list.add(partModel);
        }
        return pushPartTemplate(stations.get(0),list);
    }


    /**
     * 生成工件模板工位打磨
     *
     * @param station2 二级工位实体
     * @param parts    需推送的工件型号列表
     * @return 0成功，1失败
     */
    public boolean pushPartTemplate(Station station2, List<String> parts) {

        //(1)获取“视觉模板共享文件夹根目录”。获取“二级工位实体下的第一个三级工位实体”。从“三级工位实体”获取“视觉模板共享文件夹根目录”。
        List<Station> station3List = stationService.getStation3sByParentId(station2.getId());
        Station station3 = station3List.get(0);
        String visionTemplatesShareFolders = station3.getVisionTemplatesShareFolders();//视觉模板共享文件夹根目录

        //监控中心关键字map
        Map<String, Object> keyFieldsMap = new LinkedHashMap<>();

        keyFieldsMap.put("STATION_NO2", station2.getId());
        if (station2 != null) {
            keyFieldsMap.put("STATION_NO2", station2.getId() + "," + station2.getStationShortNameL2());
        }
        keyFieldsMap.put("REQUEST_ID", UUIDGenerator.getUUID());
        keyFieldsMap.put("MODULE", "发送工件模板");

        AtomicBoolean isSuccess = new AtomicBoolean(true);

        if (!StringUtils.isEmpty(visionTemplatesShareFolders)) {
            //(2)获取“拆分后的路径数组”。通过“,”拆分“视觉模板共享文件夹根目录”。
            String[] splitPathArray = visionTemplatesShareFolders.split(",");

            //(3)异步推送工件模板。遍历“拆分后的路径数组”，执行以下逻辑：
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }


                    int successNum = 0;     //发送成功模板数量
                    int failNum = 0;        //发送失败模板数量
                    int noNeedNum = 0;      //无需发送模板数量
                    int needSendNum = 0;      //需发送模板数量
                    //①遍历“需推送的工件型号列表”，执行以下逻辑：
                    for (String path : splitPathArray) {
                        //如果是http形式删除原有工件模板
                        String visionInterfaceType = stationService.getParam("vision_interface_type");
                        if("1".equals(visionInterfaceType)){
                            JSONObject deleteTemplateJson = new JSONObject();
                            deleteTemplateJson.put("part_models", parts);
                            if(parts != null && !parts.isEmpty()){
                                String visionTargetUrl = path.split("=")[1];
                                DefaultVisionSenderService.OperationResult isSendJson = DefaultVisionSenderService.getSender(station2.getReturnTemplateBeanName(), ReturnTemplateVisionSenderService.class)
                                        .sendVisionReportPost("2113",visionTargetUrl,deleteTemplateJson,station2,"",keyFieldsMap);
                            }
                        }
                        //1)获取“需发送路径”，即“拆分后的路径数组”的当前元素。格式为“用途类型1=目录1”。
                        for (String partModel : parts) {
                            //2)调用“TemplateService”类的“returnPartTemplate”方法组织报文发送模板。入参为：“任务编号”为空，
                            // “工位编号”为入参工位编号，“工件型号”为当前工件型号，“视觉共享文件夹路径”为：“需发送路径”，“是否手动同步标志”为false。
                            Integer templateStatus = templateService.returnPartTemplate("", station2.getId(), partModel, "", path, false);
                            if (0 == templateStatus) {
                                noNeedNum++;
                            } else if (1 == templateStatus) {
                                successNum++;
                            } else if (2 == templateStatus) {
                                failNum++;
                            }
                            needSendNum++;
                            isSuccess.set(2 != templateStatus);

                            //3)当模板发送后结果不等于“3：标准工件不存在”，则执行以下逻辑：
                            if (3 != templateStatus){
                                //A.删除“工位工件模板实时表”。根据工位编号和工件型号从“工位工件模板实时表”中删除。
                                stationPartTemplateRealtimesService.deleteByStationIdAndPartModel(station2.getParentId(),partModel);

                                //B.插入“工位工件模板实时表”。
                                //工位编号：入参的“工位编号”。
                                // 工件型号：当前工件型号
                                // 发送URL：“需发送路径”
                                // 发送状态：方法返回的发送结果。
                                StationPartTemplateRealtimes stationPartTemplateRealtimes = new StationPartTemplateRealtimes();
                                stationPartTemplateRealtimes.setId(UUIDGenerator.getUUID());
                                stationPartTemplateRealtimes.setPart_model(partModel);
                                stationPartTemplateRealtimes.setSend_status(isSuccess.get() ? 1 : 0);
                                stationPartTemplateRealtimes.setSend_url(path);
                                stationPartTemplateRealtimes.setStation_id(station2.getParentId());
                                stationPartTemplateRealtimes.setStation_no2(station2.getId());
                                stationPartTemplateRealtimesService.save(stationPartTemplateRealtimes);

                            }
                        }
                    }
                    String detail = "";
                    if (failNum > 0) {
                        String[] details = new String[2];
                        details[0] = "共需发送[" + needSendNum + "]个模板文件，已存在无需发送[" + noNeedNum + "]个，" +
                                "发送成功[" + successNum + "]个，发送失败[" + failNum + "]个";
                        details[1] = "排除问题方案：先“暂停任务”排查网络通讯问题，确认通讯成功后再通过“继续任务”重新";
                        keyFieldsMap.put("DETAIL", details);
                        log.error(logService.formatMap("存在工件模板未发送成功，尝试重发中...", station2.getStationNoL1(), "", keyFieldsMap));
                        isSuccess.set(false);
                    } else {
                        detail = "共需发送[" + needSendNum + "]个模板文件，已存在无需发送[" + noNeedNum + "]个，" +
                                "发送成功[" + successNum + "]个";
                        keyFieldsMap.put("DETAIL", detail);
                        log.info(logService.formatMap("向视觉子系统发送【工件匹配模板】发送成功", station2.getStationNoL1(), "", keyFieldsMap));
                    }



                }
            }).start();

        } else {

            keyFieldsMap.put("DETAIL", "该工位的“视觉模板共享文件夹根目录”参数配置为null，无需发送模板");
            log.debug(logService.formatMap("无需发送工件模板", station2.getStationNoL1(), "", keyFieldsMap));
            return isSuccess.get();
        }
        return isSuccess.get();
    }
}
