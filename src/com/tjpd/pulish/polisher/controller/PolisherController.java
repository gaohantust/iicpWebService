package com.tjpd.pulish.polisher.controller;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.core.BaseController;
import com.tjpd.platform.core.BaseService;
import com.tjpd.platform.exception.BusinessException;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.json.JSONUtil;
import com.tjpd.pulish.PartPolishTemplate.service.PartPolishTemplateService;
import com.tjpd.pulish.polisher.domain.Polisher;
import com.tjpd.pulish.polisher.service.PolisherService;
import com.tjpd.setting.station.domain.Station;
import com.tjpd.setting.station.service.StationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.*;

@Controller
@RequestMapping("/polisher")
public class PolisherController extends BaseController<Polisher> {
    @Autowired
    private PolisherService polisherService;
    @Autowired
    private PartPolishTemplateService partPolishTemplateService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private StationService stationService;

    @Override
    public BaseService<Polisher> getService() {
        return polisherService;
    }

    /**
     * 保存磨具配置参数
     *
     * @param save_type 保存类型 0:禁用；1:启用；2：保存；3：修改；
     * @param entity    磨具配置参数实体
     * @return
     */
    @RequestMapping("/savePolisher/{save_type}.do")
    @ResponseBody
    public String save(@PathVariable("save_type") int save_type, @RequestBody Polisher entity) {
        String polisher_no = entity.getPolisher_no();
        if (polisher_no.contains(",") || polisher_no.contains("，")){
            throw new BusinessException("code", "磨具编号不能使用逗号字符。");
        }

        Polisher polisher = polisherService.findByField("polisher_no", polisher_no);

        if (polisher != null && !polisher.getId().equals(entity.getId())) {
            throw new BusinessException("code", "磨具编号已存在。");
        }


        if (save_type == 2) {
            entity.setStatus(0);
            if (entity.getPolisher_type() == 1) {
                if (entity.getTip_diameter() == null) {
                    entity.setTip_diameter(0.0);
                }
                if (entity.getFat_diameter() == null) {
                    entity.setFat_diameter(0.0);
                }
                if (entity.getThin_diameter() == null) {
                    entity.setThin_diameter(0.0);
                }
                if (entity.getMin_work_height() == null) {
                    entity.setMin_work_height(0.0);
                }
                if (entity.getPolish_depth() == null) {
                    entity.setPolish_depth(0.1);
                }
                if (entity.getMax_part_templates() == null) {
                    entity.setMax_part_templates(60);
                }
                if (entity.getService_life() == null) {
                    entity.setService_life(0);
                }
            }
        }

        entity.setId(entity.getPolisher_no());
        polisherService.save(entity);
        Map<String, Object> map = new HashMap<String, Object>();
        map.put("id", entity.getId());

        if (save_type == 3) {
            //修改页面进入点击按钮时，需要自动同步模板,调用“com.tjpd.polish.PartPolishTemplateService”类的“sendPartTemplate”推送工件模板方法，
            if (entity.getStatus() == 1) {
                partPolishTemplateService.pushPartTemplate("0", entity.getPolisher_no(), null, null, null);
            }

        }
        if (save_type == 1 || save_type == 0) {

            //启用、禁用时要保证同种类型的最多只有一个启用的
            Integer polisherType = entity.getPolisher_type();
            if (save_type == 1) {
                List<Polisher> polisherList = polisherService.getByTypeAndStatus(polisherType, 1);
                for (Polisher polisherTemp : polisherList) {
                    String polisherTempId = polisherTemp.getId();
                    if (polisherTempId.equals(entity.getId())) {
                        continue;
                    }
                    if (polisherType != 1){
                        polisherTemp.setStatus(0);
                        polisherService.save(polisherTemp);
                    }
                }
            }
            if (polisherType == 1) {

                //启用时“磨具类型”为“锥形”时，需要自动同步模板,调用“com.tjpd.polish.PartPolishTemplateService”类的“sendPartTemplate”推送工件模板方法，入参为：同步标志的值0（自动），磨具编号,需推送的工件型号列表为空，一级工位编号为空。
                partPolishTemplateService.pushPartTemplate("0", entity.getPolisher_no(), null, null, null);

            }

        }
        return JSONUtil.getJson(map);
    }

    /**
     * 获取首页磨具下拉框内容
     *
     * @param polisher_type 磨具类型 1：锥形（用于工件边缘打磨） 2：砂纸（用于工件上表面打磨）
     * @param station_no_l1 一级工位编号
     * @return
     */
    @RequestMapping("/getPolishers/{polisher_type}.do")
    @ResponseBody
    public String getPolishers(@PathVariable("polisher_type") int polisher_type, @RequestBody String station_no_l1) {
        String sql = "select id,concat(polisher_name,'(',polisher_no,')') name, " +
                " DATEDIFF(DATE_add( start_use_date, INTERVAL service_life DAY ) ,NOW()) days ," +
                " TIMESTAMPDIFF(HOUR,NOW(),DATE_add(start_use_date, INTERVAL service_life HOUR )) hours, " +
                " start_use_date,vision_dirs," +
                " DATE_FORMAT(last_update_time, '%Y-%m-%d') last_update_time,polisher_length,polisher_width,polisher_no,max_part_templates " +
                " from polishers where polisher_type = " + polisher_type + " and status = 1 order by polisher_name asc"; /*,DATEDIFF(start_use_date,NOW()) days2 */
        List<Map<String, Object>> polishers = polisherService.findListBySql(sql, null);
        for (Map<String, Object> polisher : polishers) {
            String visionDirsStr = StringUtils.getStringValue(polisher.get("vision_dirs"));
            String name = StringUtils.getStringValue(polisher.get("name"));
            Object daysOrHours = polisher.get("days");
            if (polisher_type == 2) {
                daysOrHours = polisher.get("hours");
            }
            if (daysOrHours != null) {
             /*   Integer days2 = StringUtils.getIntegerValue(polisher.get("days2"));
                if(days2>0){
                    String start_use_date = StringUtils.getStringValue(polisher.get("start_use_date"));
                    polisher.put("warn_str",String.format("该磨具%s可开始使用",start_use_date));
                }else{*/
                Integer days = StringUtils.getIntegerValue(polisher.get("days"));
                String unit = "天";
                if (polisher_type == 2) {
                    unit = "小时";
                    days = StringUtils.getIntegerValue(polisher.get("hours"));
                }
                if (days >= 0) {
                    polisher.put("warn_str", String.format("磨具"+name+"还可使用%s" + unit+";", days));
                } else {
                    polisher.put("warn_str", String.format("磨具"+name+"已超过使用寿命%s" + unit + "，请立即更换;", days * -1));
                }
                // }

            }
            String[] visionDirs = visionDirsStr.split(",");
            for (String visionDir : visionDirs) {
                if (visionDir.indexOf(station_no_l1) != -1) {
                    polisher.put("vision_dir", visionDir);
                    break;
                }
            }
        }
        return JSONUtil.getJson(polishers);
    }

    @Override
    @RequestMapping("/delete.do")
    @ResponseBody
    public String delete(@RequestBody String id) {
        Polisher byID = polisherService.findByID(id);
        if (byID != null) {
            byID.setStatus(-1);
            polisherService.save(byID);
        }
        return "";
    }

    @RequestMapping(value = "/savePartThickness.do")
    @ResponseBody
    public void savePartThickness(@RequestBody JSONObject jsonObject) {
        String stationNo1 = StringUtils.getStringValue(jsonObject.get("stationNo1"));
        String partThickness = StringUtils.getStringValue(jsonObject.get("partThickness"));
        String key = Global.redis_polishThicknessPolisherNo + stationNo1;
        redisService.set(key, partThickness, 24 * 60 * 60);
    }

    @RequestMapping("/initStationTree.do")
    @ResponseBody
    public String initStationTree() {
        ArrayList<Map<String, Object>> sort_stationL2 = new ArrayList<>();
        List<Station> stationsList1 = stationService.cloudStations(-3, null, null, 1);
        for (Station station1 : stationsList1) {
            String stationNo1 = station1.getStationNo();
            String stationName1 = station1.getStationName();
            int stationType = station1.getStationType();
            LinkedHashMap<String, Object> hashMap1 = new LinkedHashMap<>();
            hashMap1.put("stationNo", stationNo1);
            hashMap1.put("stationName", stationName1 + "(" + stationNo1 + ")");
            hashMap1.put("level", 1);
            hashMap1.put("stationType", stationType);
            sort_stationL2.add(hashMap1);

        }
        return JSONUtil.getJson(sort_stationL2);
    }

    @RequestMapping(value = "/saveRedisData.do")
    @ResponseBody
    public void saveRedisData(@RequestBody JSONObject jsonObject) {
        String polisher_select_value1 = StringUtils.getStringValue(jsonObject.get("polisher_select_value1"));
        String polisher_select_value2 = StringUtils.getStringValue(jsonObject.get("polisher_select_value2"));
        String station_no = StringUtils.getStringValue(jsonObject.get("station_no"));

        redisService.set(Global.redis_polishPolisherNo+station_no,polisher_select_value1+","+polisher_select_value2,0);
    }
}
