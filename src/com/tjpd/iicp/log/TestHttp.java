package com.tjpd.iicp.log;

import org.springframework.http.*;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;

public class TestHttp {

    public void test() {
//        String url = "http://localhost:9999/iicp/cloud/station";
        String url = "http://10.16.1.108:8182/cms/services/rest/hikRpcService/genAgvSchedulingTask";
        HttpMethod method = HttpMethod.POST;

//        String params = "{ \"stationNo\": \"A11A02\" }";
        String params = "{\n    \"reqCode\": \"PAL121120231205152700998\",\n    \"reqTime\": \"2023-12-05 15:27:00\",\n    \"clientCode\": \"\",\n    \"tokenCode\": \"\",\n    \"interfaceName\": \"\",\n    \"taskTyp\": \"xMOVE\",\n    \"wbCode\": \"\",\n    \"positionCodePath\": [\n        {\n            \"positionCode\": \"2\",\n            \"type\": \"04\"\n        },\n        {\n            \"positionCode\": \"D1\",\n            \"type\": \"00\"\n        }\n    ],\n    \"podCode\": \"\",\n    \"podDir\": \"\",\n    \"podTyp\": \"\",\n    \"materialLot\": \"\",\n    \"priority\": \"5\",\n    \"agvCode\": \"\",\n    \"taskCode\": \"aeefc39114e84e6bb6633fb9c5246f05\",\n    \"data\": \"\"\n}";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON_UTF8);
        headers.set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/90.0.4430.85 Safari/537.36");

        try {
            HttpEntity<String> requestEntity = new HttpEntity(params, (MultiValueMap)headers);
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.getMessageConverters().set(1, new StringHttpMessageConverter(StandardCharsets.UTF_8));
            ResponseEntity<String> response = restTemplate.exchange(url, method, requestEntity, String.class, new Object[0]);

            HttpStatus statusCode = response.getStatusCode();
            if (statusCode != HttpStatus.OK) {
                System.err.println("请求网址状态错误：" + statusCode.toString());
                return;
            }
            String json = (String) response.getBody();
            System.out.println(url);
            System.out.println();
            System.out.println(json);
        } catch (Exception e) {
            System.err.println(e.getMessage());
            e.printStackTrace();
        }
    }

}
