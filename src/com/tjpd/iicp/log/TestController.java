package com.tjpd.iicp.log;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class TestController {
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TestController.class);

    @RequestMapping("/test1.do")
    public String test1() {

//        log.warn("============================================= {}", org.hibernate.cfg.PropertyContainer.class.getResource("/").toString());

        new TestHttp().test();

        return "OK";
    }

}
