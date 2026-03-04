package com.tjpd.platform.util;

import java.util.Properties;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.beans.factory.config.PropertyPlaceholderConfigurer;

/**
 * @author 张亚亮
 * @Title: JdbcDecryptPropertiesFile.java
 * @Package com.xxx.common.util
 * @Description: 重写spring的processProperties方法，以便在使用配置之前解密
 */
public class JdbcDecryptPropertiesFile extends PropertyPlaceholderConfigurer {

    @Override
    protected void processProperties(ConfigurableListableBeanFactory beanFactory, Properties props) throws BeansException {
        //读取配置文件中的密文
        String password = props.getProperty("password");
        //避免包之间的依赖
        if (null != password && "" != password && "null" != password) {
            //将密文转换为明文
            String decPassword = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes(password));
            //将解密后的密码放入property对象中
            props.setProperty("password", decPassword);

        }

        //读取配置文件中的密文
        String user = props.getProperty("user");
        //避免包之间的依赖
        if (null != user && "" != user && "null" != user) {
            //将密文转换为明文
            String decUser = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes(user));
            //将解密后的密码放入property对象中
            props.setProperty("user", decUser);

        }

//       //读取配置文件中的密文
//       String user_server = props.getProperty("user_server");
//       //避免包之间的依赖
//       if(null != user_server && "" != user_server && "null" != user_server){
//           //将密文转换为明文
//           String decUserServer = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes(user_server));
//           //将解密后的密码放入property对象中
//           props.setProperty("user_server", decUserServer);
//
//       }
//
//       //读取配置文件中的密文
//       String password_server = props.getProperty("password_server");
//       //避免包之间的依赖
//       if(null != password_server && "" != password_server && "null" != password_server){
//           //将密文转换为明文
//           String decpassword_serverr = Decrypt.decryptBasedDes(Decrypt.decryptBasedDes(password_server));
//           //将解密后的密码放入property对象中
//           props.setProperty("password_server", decpassword_serverr);
//
//       }
        super.processProperties(beanFactory, props);
    }
}
