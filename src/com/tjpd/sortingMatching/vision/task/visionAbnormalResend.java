package com.tjpd.sortingMatching.vision.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.tjpd.common.visionAbnormalResend.domain.SendFailureMessages;
import com.tjpd.common.visionAbnormalResend.service.SendFailureMessagesService;
import com.tjpd.drawing.standardParts.service.StandardPartsService;
import com.tjpd.iicp.log.LogService;
import com.tjpd.platform.core.IicpRequestBody;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.platform.redis.service.RedisService;
import com.tjpd.platform.util.Global;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.system.BeanUtil;
import com.tjpd.setting.param.data_interface.domain.DataInterfaceParam;
import com.tjpd.setting.param.data_interface.service.DataInterfaceParamService;
import com.tjpd.sorting.stationPartTemplateRealtimes.damain.StationPartTemplateRealtimes;
import com.tjpd.sorting.stationPartTemplateRealtimes.service.StationPartTemplateRealtimesService;
import com.tjpd.sortingMatching.ccs.receiveTask.domain.Tasks;
import com.tjpd.sortingMatching.ccs.receiveTask.service.ReceiveTaskService;
import com.tjpd.sortingMatching.vision.DefaultVisionSenderService;
import com.tjpd.sortingMatching.vision.startSorting.StartSortingService;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.support.WebApplicationObjectSupport;

import java.util.*;

@Component
public class visionAbnormalResend extends WebApplicationObjectSupport implements Job {

    private final static org.slf4j.Logger logger = LoggerFactory.getLogger(visionAbnormalResend.class);
    private LogService logService = new LogService();

    private static boolean isRunning = false;

    public static boolean isIsRunning() {
        return isRunning;
    }

    public static synchronized void setIsRunning(boolean isRunning) {
        visionAbnormalResend.isRunning = isRunning;
    }

    //（1）全局声明“共享根目录Map”。Map<String 共享根目录,Boolean 是否能访问> isAnewCanInterviewMap。
    private static Map<String, Boolean> isAnewCanInterviewMap = new LinkedHashMap<>();

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        abnormalResend();
    }

    /**
     * 定时处理发送失败报文记录表
     */
    public void abnormalResend() {
        if (isIsRunning()) {
            return;
        }
        setIsRunning(true);
        try {
            SendFailureMessagesService sendFailureMessagesService = BeanUtil.getBean(SendFailureMessagesService.class);
            StartSortingService startSortingService = BeanUtil.getBean(StartSortingService.class);
            ReceiveTaskService receiveTaskService = BeanUtil.getBean(ReceiveTaskService.class);
            RedisService redisService = BeanUtil.getBean(RedisService.class);
            //（1）获取“发送失败报文记录表”中数据。
            // 获取
            // “发送失败报文记录表”、
            // “数据接口参数表”中
            // 已重发次数小于重发次数且是否需要重发为1是的数据，根据首次发送时间正序排序。进行下列逻辑：
            /**
             * （1）获取“发送失败报文记录列表”数据。查询“发送失败报文记录表”和“数据接口参数表”，
             * 已重发次数小于重试次数或重试次数为-1，且是否需要重发为1是的数据，
             * 根据“一级工位编号”、“数据接口编号”、“首次发送时间”正序排序。进行下列逻辑：
             *
             * */
            List<Map<String, Object>> sendFailureInfoList = sendFailureMessagesService.getSendFailureInfo();
            //（2）声明变量Map(被触发数据接口编号+“，”+业务主键，int[源数据接口总数量，源数据接口发送成功数量]。
            /**
             *（2）声明“发送数量统计Map”变量(被触发数据接口编号+“，”+业务主键+“，”+一级工位编号，int[源数据接口总数量，源数据接口发送成功数量]）。
             * */
            LinkedHashMap<String, int[]> linkedHashMap = new LinkedHashMap<>();
            /**
             *（3）声明“上一次主键”变量。
             * */
            String lastKey = "";
            /**
             *（4）声明“上一次待发送数据”。
             * */
            Map<String, Object> lastWaitingSendDataMap = new HashMap<>();
            /**
             *（5）声明“上一次调用结果”。
             * */
            DefaultVisionSenderService.OperationResult lastOperationResult = new DefaultVisionSenderService.OperationResult();

            /**
             *（6）如果“发送失败报文记录列表”不为空，则给“发送失败报文记录列表”插入一条空数据。
             * */

            if (sendFailureInfoList != null && sendFailureInfoList.size() > 0) {
                sendFailureInfoList.add(new HashMap<>());
            }

            //（8）声明“中控心跳是否正常”变量。从redis中获取key为“iicpWeb:systemMoniter:ccsHeartBeatOK”的属性值并赋值给该变量。
            String redis_systemMoniterCcsHeartBeatOK = StringUtils.getStringValue(redisService.get(Global.redis_systemMoniterCcsHeartBeatOK));

            for (Map<String, Object> map : sendFailureInfoList) {

                String business_key = StringUtils.getStringValue(map.get("business_key"));
                String interface_id = StringUtils.getStringValue(map.get("interface_id"));
                String station_no1 = StringUtils.getStringValue(map.get("station_no1"));
                String provider = StringUtils.getStringValue(map.get("provider")); //1:分拣系统，2：中控系统，3：打码系统
                /**
                 *1)创建“当前主键”变量，并赋值为【数据接口编号+“，”+业务主键+“，”+一级工位编号】。
                 * */
                String currentKey = "";
                if (StringUtils.isNotEmpty(interface_id) || StringUtils.isNotEmpty(business_key) || StringUtils.isNotEmpty(station_no1)) {
                    currentKey = interface_id + "," + business_key + "," + station_no1;
                }
                Integer send_to_system = -1;
                /**
                 *2)如果“上一次主键”和“当前主键”不同时:
                 * */

                if (!currentKey.equals(lastKey)) {

                    send_to_system = StringUtils.getIntegerValue(lastWaitingSendDataMap.get("send_to_system"));
                    /**
                     *⑤　如果“上一次主键”不为空时，并且“对方系统”字段为1视觉，调用“记录发送视觉日志”。入参为：
                     * 发送失败数据:上面获取的“上一次待发送数据”。
                     * 处理类实体：上面获取的“上一次调用结果”。
                     * 发送信息Map：上面获取的“发送数量统计Map”变量。
                     * */
                    /**
                     *②　如果“上一次主键”不为空时，并且“对方系统”字段为2中控，则调用“记录发送中控日志”。
                     * */
                    if (StringUtils.isNotEmpty(lastKey)) {
                        if (21 == send_to_system) {
                            writeVisionLog(lastWaitingSendDataMap, lastOperationResult, linkedHashMap, null);
                        } else {
                            String pending_url = StringUtils.getStringValue(map.get("pending_url"));
                            writeCcsLog(lastWaitingSendDataMap, lastOperationResult, pending_url);
                        }
                    }
                    /**
                     *③　如果“当前主键”为空时，说明为最后一行空记录，结束当前循环。
                     * */
                    if (StringUtils.isEmpty(currentKey)) {
                        break;
                    }
//
//                    //①　获取“当前目标目录根目录”。获取“发送地址”的上一级目录，即为当前目标目录根目录。
//                    //②　声明“是否已经访问过根目录”。默认false。
//                    boolean isVisited = false;
//                    //③　获取Map中的数据值。将“当前目标目录根目录”作为key，从“共享根目录Map”中获取Map中的数据。
//                    //④　如果Map中的数据值不为空，则将给“是否已经访问过根目录”赋值为true。
//
//                    String pendingUrlAll = StringUtils.getStringValue(map.get("pending_url"));
//                    String pendingUrl = "";
//                    if (pendingUrlAll.contains(".")) {
//                        pendingUrl = pendingUrlAll.substring(0, pendingUrlAll.lastIndexOf("\\") + 1);
//                    }else{
//                        pendingUrl = pendingUrlAll;
//                    }
//
//                    if (21== send_to_system){
//                        //②　获取Map中的数据值。将“当前目标目录根目录”作为key，从“共享根目录Map”中获取Map中的数据。
//                        String[] rootSplit = pendingUrl.split("\\\\");
//                        String rootPath = rootSplit[0]+"\\"+rootSplit[1]+"\\"+rootSplit[2]+"\\"+rootSplit[3]+"\\";
//                        Boolean aBoolean = isAnewCanInterviewMap.get(rootPath);
//                        if (aBoolean != null){
//                            isVisited = true;
//                        }
//                    }


                }

                //（3）调用“处理发送失败报文”子方法。遍历第（1）步中的列表，调用“处理发送失败报文”公共方法。调用完成后
                Date now = new Date();
                Date last_sent_time = map.get("last_sent_time") == null ? now : (Date) map.get("last_sent_time");
                int retry_duration = StringUtils.getIntegerValue(map.get("retry_duration"));//重试周期
                int retryTimes = StringUtils.getIntegerValue(map.get("retry_times"));//重试次数
                long timeDifference = now.getTime() - last_sent_time.getTime();//上传发送到现在的时间间隔
                if (!(map.get("last_sent_time") == null || timeDifference > retry_duration)) {
                    continue;
                }

                // 1)如果“接口提供方”属性值为“2 中控系统”，并且“中控心跳是否正常”变量为“false”，表示与中控系统无法连通，暂不重试发送，继续下一条记录从的处理。
                if (("2".equals(provider) && "false".equals(redis_systemMoniterCcsHeartBeatOK)) || StringUtils.isEmpty(currentKey)) {
                    continue;
                }

                /**
                 *3)调用“处理发送失败报文”公共方法。将返回值赋值给“上一次调用结果”变量。
                 * */
                lastOperationResult = resend(map, sendFailureInfoList);
//                boolean isSuccess = sendErrorMessage(sendFailureMessagesService,map);
                /**
                 * 4)如果触发数据接口编号不为空，拼接被触发数据接口编号+业务主键+一级工位编号，将拼接后的数据作为key。将源数据接口总数量+1。如果返回值的code为0，将源数据接口发送成功数量+1。
                 * */
                String trigger_interface_id = StringUtils.getStringValue(map.get("trigger_interface_id"));
                // 执行以下逻辑：
                //如果触发数据接口编号不为空，
                if (!StringUtils.isEmpty(trigger_interface_id)) {
                    // 拼接被触发数据接口编号+业务主键，将拼接后的数据作为key。
                    // 将源数据接口总数量+1。如果返回值为true，将源数据接口发送成功数量+1。
                    String key = interface_id + "," + business_key + "," + station_no1 + "," + trigger_interface_id;
                    if (linkedHashMap.containsKey(key)) {
                        int[] countArr = linkedHashMap.get(key);
                        int source_interface = countArr[0];
                        int source_interface_success = countArr[1];
                        countArr[0] = source_interface + 1;
                        if (lastOperationResult.getCode() == 0) {
                            countArr[1] = source_interface_success + 1;
                        }
                        linkedHashMap.put(key, countArr);
                    } else {
                        int source_interface = 0;
                        int source_interface_success = 0;
                        int[] countArr = new int[2];
                        countArr[0] = source_interface + 1;
                        if (lastOperationResult.getCode() == 0) {
                            countArr[1] = source_interface_success + 1;
                        }
                        linkedHashMap.put(key, countArr);
                    }
                }
                /**
                 *5)将“当前主键”赋值给“上一次主键”。
                 * */
                lastKey = currentKey;
                /**
                 *6)将当前需要发送报文信息赋值给“上一次待发送数据”。
                 * */
                lastWaitingSendDataMap = map;
            }
            //等本次定时任务重发完毕再清理
            isAnewCanInterviewMap.clear();
            //（4）第（3）步循环结束，遍历Map。如果源数据接口总数量=源数据接口发送成功数量。那么调用触发数据接口编号的逻辑。
            linkedHashMap.forEach((key, value) -> {
                int source_count = value[0];
                int source_count_success = value[1];
                if (source_count == source_count_success) {
                    //例如：如果触发数据接口编号为startSorting，调用“调用startSorting方法”。
                    String[] split = key.split(",");
                    String trigger_interface_id = split[3];//触发数据接口编号
                    String business_key = split[1];//业务主键
                    //TODO：如果触发数据接口编号为startSorting，调用“调用startSorting方法”。
                    if ("startSorting".equals(trigger_interface_id)) {
                        if (StringUtils.isNotEmpty(business_key)) {
                            Tasks tasks = receiveTaskService.findByID(business_key);
                            if (tasks != null) {
                                String stationNo = tasks.getStation_no();
                                startSortingService.startSorting(business_key, stationNo);
                            }
                        }
                    }
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            setIsRunning(false);
        }


    }


    /**
     * 9.1.1.处理发送失败报文
     *
     * @param map 发送失败报文数据对象
     * @return OperationResult
     */
    public DefaultVisionSenderService.OperationResult resend(Map<String, Object> map, List<Map<String, Object>> sendFailureInfoList) {
        StandardPartsService standardPartsService = BeanUtil.getBean(StandardPartsService.class);
        DataInterfaceParamService dataInterfaceParamService = BeanUtil.getBean(DataInterfaceParamService.class);
        SendFailureMessagesService sendFailureMessagesService = BeanUtil.getBean(SendFailureMessagesService.class);
        DefaultVisionSenderService defaultVisionSenderService = BeanUtil.getBeanByName("DefaultVisionSenderService");

        //判断是否重发。获取当前时间，与最后发送时间取差值。如果差值大于重试周期那么执行以下逻辑。
        Date now = new Date();
        Date last_sent_time = map.get("last_sent_time") == null ? now : (Date) map.get("last_sent_time");
        int retry_duration = StringUtils.getIntegerValue(map.get("retry_duration"));//重试周期
        int retryTimes = StringUtils.getIntegerValue(map.get("retry_times"));//重试次数
        long timeDifference = now.getTime() - last_sent_time.getTime();//上传发送到现在的时间间隔
        String interface_id = StringUtils.getStringValue(map.get("interface_id"));
        String id = StringUtils.getStringValue(map.get("id"));

        SendFailureMessages sendFailureMessages = sendFailureMessagesService.findByID(id);

        if (map.get("first_sent_time") == null) {
            sendFailureMessages.setFirst_sent_time(new Date());
        }
        /**
         *（1）实例化“OperationResult”对象。
         * */
        DefaultVisionSenderService.OperationResult operationResult = new DefaultVisionSenderService.OperationResult();

        if (map.get("last_sent_time") == null || timeDifference > retry_duration) {
            String visionInterfaceType = standardPartsService.getParam("vision_interface_type");
            /**
             *（2）发送内容到对方系统。
             * */
            Integer send_to_system = StringUtils.getIntegerValue(map.get("send_to_system"));
            /**
             *①　如果“对方系统”字段为2中控，那么将“待发送内容”组装成报文发送到“发送到地址”。
             * */
            String pending_content = StringUtils.getStringValue(map.get("pending_content"));
            String pending_url = StringUtils.getStringValue(map.get("pending_url"));

            if (21 == send_to_system) {
                if ("1".equals(visionInterfaceType)) {
                    String interfaceId = sendFailureMessages.getInterface_id();
                    String pendingUrl = sendFailureMessages.getPending_url();
                    pendingUrl = extractBeforeThirdSlash(pendingUrl);
                    boolean isSend = true;
                    for (Map<String, Object> stringObjectMap : sendFailureInfoList) {

                        String interface_id1 = StringUtils.getStringValue(stringObjectMap.get("interface_id"));
                        String pending_url1 = StringUtils.getStringValue(stringObjectMap.get("pending_url"));
                        pending_url1 = extractBeforeThirdSlash(pending_url1);

                        //如果当前是http发送模版并且需要重发的数据中存在http删除模板并且ip和端口号一致，那么当前就不要发送模版，等待下次定时任务重发
                        if ("2104".equals(interfaceId) && "2113".equals(interface_id1) && pendingUrl.equals(pending_url1)) {
                            isSend = false;
                        }
                    }

                    if (isSend) {
                        operationResult = defaultVisionSenderService.resendForHttp(sendFailureMessages);
                    }else {
                        operationResult.setCode(2);
                        operationResult.setMessage("存在相同路径删除模板重发任务当前模版不发送");
                    }
                } else {
                    //①　获取“当前目标目录根目录”。获取“发送到地址”的上一级目录，即为当前目标目录根目录。
                    String pendingUrlAll = StringUtils.getStringValue(map.get("pending_url"));
                    String fileName = "";
                    String pendingUrl = "";
                    if (pendingUrlAll.contains(".")) {
                        pendingUrl = pendingUrlAll.substring(0, pendingUrlAll.lastIndexOf("\\") + 1);
                        fileName = pendingUrlAll.substring(pendingUrlAll.lastIndexOf("\\") + 1);
                    } else {
                        pendingUrl = pendingUrlAll;
                    }
                    //②　获取Map中的数据值。将“当前目标目录根目录”作为key，从“共享根目录Map”中获取Map中的数据。
                    String[] rootSplit = pendingUrl.split("\\\\");
                    String rootPath = rootSplit[0] + "\\" + rootSplit[1] + "\\" + rootSplit[2] + "\\" + rootSplit[3] + "\\";

                    Boolean aBoolean = isAnewCanInterviewMap.get(rootPath);
                    if (aBoolean == null || aBoolean) {
                        try {
                            DataInterfaceParam dataInterfaceParam = dataInterfaceParamService.findByID(sendFailureMessages.getInterface_id());
                            operationResult = defaultVisionSenderService.resend(sendFailureMessages, dataInterfaceParam);
                        } catch (Exception e) {
                            operationResult.setCode(99);
                            operationResult.setMessage(StringUtils.getExceptionInfo(e));
                        }
                        int code = operationResult.getCode();
                        if (code == 2) {
                            isAnewCanInterviewMap.put(rootPath, false);
                        }

                    } else {
                        isAnewCanInterviewMap.put(rootPath, false);
                        operationResult.setCode(2);
                        operationResult.setMessage("共享目录不通");
                    }
                }
            } else {
                IicpResponseBody srb = new IicpResponseBody();
                JSONObject jsonObject = JSON.parseObject(pending_content);
                IicpRequestBody sanyRequestBody = new IicpRequestBody();
                sanyRequestBody.setRequest_code(jsonObject.getString("request_code"));
                sanyRequestBody.setRequest_data(jsonObject.get("request_data"));
                sanyRequestBody.setRequest_name(jsonObject.getString("request_name"));
                sanyRequestBody.setCLEAR_URL(jsonObject.getString("clear_url"));
                sanyRequestBody.setStationNo1(jsonObject.getString("station_no1"));
                sanyRequestBody.setRESEND_URL(jsonObject.getString("resend_url"));
                sanyRequestBody.setRequest_time(jsonObject.getString("request_time"));
                try {
                    srb = sendFailureMessagesService.sendMESReportPost(pending_url, sanyRequestBody, interface_id);
                    Integer response_result = StringUtils.getIntegerValue(srb.getResponse_result());
                    response_result = response_result == 404 ? 12 : response_result;
                    operationResult.setCode(response_result);
                    operationResult.setMessage(StringUtils.getStringValue(srb.getResponse_data()));
                } catch (Exception e) {
                    operationResult.setCode(99);
                    operationResult.setMessage(StringUtils.getExceptionInfo(e));
                }
            }

            //（2）判断成功结果后处理。
            //如果第（1）步发送成功
            boolean retry_failed_delete = Boolean.valueOf(map.get("retry_failed_delete").toString());
            if (0 == operationResult.getCode()) {
                //①　删除“发送失败报文记录表”中对应记录。
                sendFailureMessagesService.delete(id);
                //②　如果数据接口编号为模版接口。修改“工位工件模版实时表”中当前任务号对应的工件数据发送状态为1成功，更新最后发送时间为当前时间。
                String business_key = StringUtils.getStringValue(map.get("business_key"));
                if ("2104".equals(interface_id) && StringUtils.isNotEmpty(business_key)) {
                    String part_model = null;
                    if ("1".equals(visionInterfaceType)) {
                        JSONObject pendingContentJsonObject = JSON.parseObject(pending_content);
                        part_model = pendingContentJsonObject.getJSONObject("data").getJSONObject("part_info").getString("part_model");
                    } else {
                        part_model = pending_url.substring(pending_url.lastIndexOf("\\") + 1, pending_url.lastIndexOf("."));
                    }
                    String sql = "update STATION_PART_TEMPLATE_REALTIMES set send_status = 1,entity_modifydate = now() where part_model = '" + part_model + "' and task_no ='" + business_key + "'";
                    standardPartsService.execteSql(sql, null);
                }
                return operationResult;
            } else {
                //如果第（1）步发送失败
                sendFailureMessages.setSent_times(sendFailureMessages.getSent_times() + 1);
                sendFailureMessages.setLast_sent_time(new Date());
                //如果“重试周期”为“-1（表示无限次重发）”，不做任何逻辑执行第（3）步。
                if (retryTimes == -1) {
                    sendFailureMessagesService.save(sendFailureMessages);
                    return operationResult;
                }
                //如果已重发次数为重试次数，获取最后重试失败是否删除，如果为1是，那么删除“发送失败报文记录表”当前数据。
                if (sendFailureMessages.getSent_times() >= retryTimes && retry_failed_delete) {
                    sendFailureMessagesService.delete(id);
                    return operationResult;
                } else if (sendFailureMessages.getSent_times() >= retryTimes) {
                    //如果已重发次数=重试次数，修改当前“发送失败报文记录表”中“是否需要重发”为0 不需要。
                    sendFailureMessages.setNeed_send(0);
                }
            }
        }
        sendFailureMessagesService.save(sendFailureMessages);
        return operationResult;
    }


    /**
     * 截取第三个单斜杠之前的数据
     * @param url 原始URL
     * @return 第三个单斜杠之前的数据
     */
    public String extractBeforeThirdSlash(String url) {
        if (url == null || url.isEmpty()) {
            return url;
        }

        int slashCount = 0;
        int index = 0;

        // 遍历字符串，找到第三个斜杠的位置
        while (index < url.length() && slashCount < 3) {
            if (url.charAt(index) == '/') {
                slashCount++;
            }
            if (slashCount == 3) {
                // 找到第三个斜杠的位置
                break;
            }
            index++;
        }

        if (slashCount < 3) {
            // 如果没有找到第三个斜杠，返回原字符串
            return url;
        }

        // 返回第三个斜杠之前的数据（不包含第三个斜杠）
        return url.substring(0, index);
    }



    /**
     * 9.1.2.记录发送视觉日志
     *
     * @param mapFailInfo     发送失败数据
     * @param operationResult 处理类实体
     * @param qtyStatMap      发送数量统计Map
     */
    public void writeVisionLog(Map<String, Object> mapFailInfo, DefaultVisionSenderService.OperationResult operationResult, Map<String, int[]> qtyStatMap, Map<String, Object> keyFieldMap) {
        StationPartTemplateRealtimesService stationPartTemplateRealtimesService = BeanUtil.getBean(StationPartTemplateRealtimesService.class);
        String visionInterfaceType = stationPartTemplateRealtimesService.getParam("vision_interface_type");
        /**
         *(1)获取“接口编号”、“接口名称”、“发送失败数量”和“目标目录”。
         * 从入参的“发送失败数据”中获取接口编号赋值给“接口编号”，接口名称赋值给“接口编号”，【“已重发次数”属性值+1】赋值给“当前重发次数”，“发送到地址”赋值给“目标目录”。
         * */
        String interface_name = StringUtils.getStringValue(mapFailInfo.get("interface_name"));
        String interface_id = StringUtils.getStringValue(mapFailInfo.get("interface_id"));
        int sendTimes = StringUtils.getIntegerValue(mapFailInfo.get("sent_times")) + 1;
        String pending_url = StringUtils.getStringValue(mapFailInfo.get("pending_url"));
        String business_key = StringUtils.getStringValue(mapFailInfo.get("business_key"));
        //日志相关----start
        String station_no1 = StringUtils.getStringValue(mapFailInfo.get("station_no1"));
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String key_fields_map = StringUtils.getStringValue(mapFailInfo.get("key_fields"));
        if (StringUtils.isNotEmpty(key_fields_map)) {
            keyFieldsMap = JSON.parseObject(key_fields_map, LinkedHashMap.class);
        }
        String retry_times = StringUtils.getStringValue(mapFailInfo.get("retry_times"));//重发次数
        keyFieldsMap.put("detail", "重发次数共计" + retry_times + "次，本次为第" + sendTimes + "次");

        String pending_content = StringUtils.getStringValue(mapFailInfo.get("pending_content"));
        //日志相关----end

        /**
         *④　记录info级别日志“向{中控/视觉}子系统重新发送【{数据接口名称}】开始处理”。
         * */

        String send_to_system_name = "";
        send_to_system_name = "视觉";
        String logMsg1 = "向" + send_to_system_name + "子系统重新发送【" + interface_name + "】开始处理";
        logger.debug(logService.formatMap(logMsg1, station_no1, pending_content, keyFieldsMap));


        /**
         *(2)获取处理结果的“code”和“message”。从“处理类实体”中获取code值。
         * */
        int code = operationResult.getCode();
        String message = operationResult.getMessage();
        /**
         *(3)如果处理结果的“code”的值为“0”,表示“发送成功”，
         * 则记录日志：则“向视觉子系统发送【{接口名称}】第{“当前重发次数”}次重发成功”，结束处理。
         * */
        if (0 == code) {
            String logMsg = "向视觉子系统发送【" + interface_name + "】重发成功";
            keyFieldsMap.remove("ERROR");
            logger.info(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
        }
        /**
         *(4)如果“接口编号”为“2104”，获取“工件需发送模板数”、“已存在无需发送数”、“发送成功数”和“发送失败”。执行以下逻辑：
         * */
        int needSendTemplateQty = 0;
        int noNeedSendTemplateQty = 0;
        int sendSuccessQty = 0;
        int sendFailedQty = 0;
        if ("2104".equals(interface_id)) {
            /**
             *①　获取“任务编号”和“一级工位编号”。入参的“发送失败数据”中的“业务主键”属性值和“一级工位编号”的属性值。
             * */
            String taskNo = StringUtils.getStringValue(mapFailInfo.get("business_key"));
            /**
             *③　获取“当前任务当前工位的工件模板列表”。根据任务编号和一级工位编号从“工位工件模板实时表”获取数据。
             * */
            List<String> taskNoList = new ArrayList<>();
            taskNoList.add(taskNo);
            List<StationPartTemplateRealtimes> StationPartTemplateRealtimesList = stationPartTemplateRealtimesService.getTemplateInfoByMission(taskNoList, station_no1);
            /**
             *④　获取“工件需发送模板数”。取“当前任务当前工位的工件模板列表”总行数。
             * */
            needSendTemplateQty = StationPartTemplateRealtimesList == null ? 0 : StationPartTemplateRealtimesList.size();

            /**
             *⑤　获取“已存在无需发送数”，获取“当前任务当前工位的工件模板列表”中“发送状态”为“成功”的行数。
             * */

            for (StationPartTemplateRealtimes sptr : StationPartTemplateRealtimesList) {
                if (1 == sptr.getSend_status()) noNeedSendTemplateQty++;
            }
            /**
             *⑥　获取“发送成功数”。入参“发送数量统计Map”的“源数据接口发送成功数量”属性值。
             * */
            /**
             *⑦　获取“发送失败数”。入参“发送数量统计Map”的“源数据接口总数量”属性值减去入参“发送数量统计Map”的“源数据接口发送成功数量”属性值。
             * */
            String key = interface_id + "," + business_key + "," + station_no1;
            if (qtyStatMap.containsKey(key)) {
                int[] countArr = qtyStatMap.get(key);
                sendSuccessQty = countArr[1];
                sendFailedQty = countArr[0] - countArr[1];
            }
        }

        /**
         *(6)如果处理结果的“code”的值为“1”,表示“内部处理失败”，则记录错误日志“向视觉子系统发送【{“接口名称”}】第{“当前重发次数”}次重发失败”。记录错误关键字：部分工件模板未发送成功，共享目录为{目标目录}，{error message}。
         * */
        if (1 == code) {
            String logMsg = "向视觉子系统发送【" + interface_name + "】重发失败";
            String errorDetail = "部分工件模板未发送成功，共享目录为" + pending_url + "，" + message + "。";
            if ("1".equals(visionInterfaceType)) {
                errorDetail = "部分工件模板未发送成功，请求网址为" + pending_url + "，" + message + "。";
            }
            keyFieldsMap.put("ERROR", errorDetail);
            logger.error(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
        } else if (12 == code) {
            String logMsg = "向视觉子系统发送【" + interface_name + "】重发失败";
            String errorDetail = "HTTP连接不通，connect timed out，请求网址为" + pending_url + "。请按以下步骤排查：（1）视觉主机是否已开机（2）视觉系统是否可以访问（3）分拣系统与视觉系统间网络信号是否稳定";
            keyFieldsMap.put("ERROR", errorDetail);
            logger.error(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
        } else if (0 != code) {
            if ("1".equals(visionInterfaceType)) {
                String logMsg = "向视觉子系统发送【" + interface_name + "】重发失败";
                keyFieldsMap.put("ERROR", message);
                logger.error(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
            } else {
                /**
                 *(5)如果处理结果的“code”的值为“2”、“3”和“4”,则记录错误日志“向视觉子系统发送【{“接口名称”}】第{“当前重发次数”}次重发失败”。
                 * */
                if (2 == code || 3 == code || 4 == code) {
                    String logMsg = "向视觉子系统发送【" + interface_name + "】重发失败";
                    /**
                     *①　如果“接口编号”为“2104”，详情：共需发送[3]个模板文件，已存在无需发送[10]个，发送成功[1]个，发送失败[2]个。
                     * 记录错误关键字：部分工件模板未发送成功，共享目录为{目标目录}，{error message}。请按以下步骤排查：一、系统会定时重发工件模板，请耐心等待。二、如果急需处理，先“暂停任务”，然后按照以下步骤排查网络通讯问题：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。最后确认通讯成功后再通过“继续任务”重新下发任务。
                     * */
                    if ("2104".equals(interface_id)) {
                        String detail = "共需发送[" + needSendTemplateQty + "]个模板文件，已存在无需发送[" + noNeedSendTemplateQty + "]个，发送成功[" + sendSuccessQty + "]个，发送失败[" + sendFailedQty + "]个";
                        keyFieldsMap.put("DETAIL", detail);
                        String errorDetail = "部分工件模板未发送成功，共享目录为" + pending_url + "，" + message + "。" +
                                "请按以下步骤排查：一、系统会定时重发工件模板，请耐心等待。" +
                                "二、如果急需处理，先“暂停任务”，然后按照以下步骤排查网络通讯问题：" +
                                "（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效" +
                                "（4）分拣系统与视觉系统间网络信号是否稳定。最后确认通讯成功后再通过“继续任务”重新下发任务。";
                        keyFieldsMap.put("ERROR", errorDetail);
                    } else {
                        /**
                         *②　如果“接口编号”不为“2104”，详情为空，记录错误关键字“共享目录连接不通，共享目录为{目标目录}。请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效（4）分拣系统与视觉系统间网络信号是否稳定。”
                         * */
                        String errorDetail = "共享目录连接不通，共享目录为" + pending_url + "。" +
                                "请按以下步骤排查：（1）视觉主机是否已开机（2）共享目录是否可以访问（3）分拣系统的访问凭据是否有效" +
                                "（4）分拣系统与视觉系统间网络信号是否稳定。";
                        keyFieldsMap.put("ERROR", errorDetail);
                    }
                    logger.error(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
                }
            }
        }

        logMsg1 = "向" + send_to_system_name + "子系统重新发送【" + interface_name + "】结束处理";
        logger.debug(logService.formatMap(logMsg1, station_no1, pending_content, keyFieldsMap));

    }

    /**
     * 9.1.3.记录发送中控日志
     *
     * @param operationResult 处理类实体
     * @param url             中控上一次请求UrL
     */
    public void writeCcsLog(Map<String, Object> mapFailInfo, DefaultVisionSenderService.OperationResult operationResult, String url) {
        //日志相关----start
        String interface_name = StringUtils.getStringValue(mapFailInfo.get("interface_name"));
        int sendTimes = StringUtils.getIntegerValue(mapFailInfo.get("sent_times")) + 1;
        String pending_url = StringUtils.getStringValue(mapFailInfo.get("pending_url"));
        String station_no1 = StringUtils.getStringValue(mapFailInfo.get("station_no1"));
        LinkedHashMap<String, Object> keyFieldsMap = new LinkedHashMap<String, Object>();
        String key_fields_map = StringUtils.getStringValue(mapFailInfo.get("key_fields"));
        if (StringUtils.isNotEmpty(key_fields_map)) {
            keyFieldsMap = JSON.parseObject(key_fields_map, LinkedHashMap.class);
        }
        String pending_content = StringUtils.getStringValue(mapFailInfo.get("pending_content"));
        //日志相关----end
        String retry_times = StringUtils.getStringValue(mapFailInfo.get("retry_times"));//重发次数
        keyFieldsMap.put("detail", "重发次数共计" + retry_times + "次，本次为第" + sendTimes + "次");

        String send_to_system_name = "";
        send_to_system_name = "中控";
        String logMsg1 = "向" + send_to_system_name + "子系统重新发送【" + interface_name + "】开始处理";
        logger.debug(logService.formatMap(logMsg1, station_no1, pending_content, keyFieldsMap));


        /**
         *(1)获取处理结果的“code”和“message”。从“处理类实体”中获取code值。
         * */
        int code = operationResult.getCode();
        String message = operationResult.getMessage();
        /**
         *(2)如果处理结果的“code”的值为“0”,表示“发送成功”，则记录日志：则“向中控子系统发送【{接口名称}】第{“当前重发次数”}次重发成功”，结束处理。
         *(3)记录错误日志“向中控子系统发送【{“接口名称”}】第{“当前重发次数”}次重发失败”。详情为空。
         * ①　如果处理结果的“code”的值为“12”，记录错误关键字“{error message}。请求网址为"+portUrl+"。请按以下步骤排查：（1）中控主机是否已开机（2）中控系统是否可以访问（3）分拣系统与中控系统间网络信号是否稳定”
         * ②　如果处理结果的“code”为其它值,表示分拣或者中控的“内部处理失败”。记录错误关键字：{error message}。
         * */
        if (0 == code) {
            String logMsg = "向中控子系统发送【" + interface_name + "】重发成功";
            keyFieldsMap.remove("ERROR");
            logger.info(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
        } else if (12 == code) {
            String logMsg = "向中控子系统发送【" + interface_name + "】重发失败";
            String errorDetail = "HTTP连接不通，connect timed out，请求网址为" + pending_url + "。请按以下步骤排查：（1）中控主机是否已开机（2）中控系统是否可以访问（3）分拣系统与中控系统间网络信号是否稳定";
            keyFieldsMap.put("ERROR", errorDetail);
            logger.error(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
        } else {
            String logMsg = "向中控子系统发送【" + interface_name + "】重发失败";
            keyFieldsMap.put("ERROR", message);
            logger.error(logService.formatMap(logMsg, station_no1, pending_content, keyFieldsMap));
        }
        logMsg1 = "向" + send_to_system_name + "子系统重新发送【" + interface_name + "】结束处理";
        logger.debug(logService.formatMap(logMsg1, station_no1, pending_content, keyFieldsMap));
    }

}
