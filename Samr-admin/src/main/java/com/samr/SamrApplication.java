package com.samr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * 启动程序
 * 继承 SpringBootServletInitializer 以支持 WAR 包部署到外部 Tomcat（如金蝶 AS9）
 * 同时兼容 JAR 包方式运行
 *
 * @author samr
 */
@SpringBootApplication(exclude = { DataSourceAutoConfiguration.class })
public class SamrApplication extends SpringBootServletInitializer
{
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder)
    {
        return builder.sources(SamrApplication.class);
    }

    public static void main(String[] args)
    {
        // System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(SamrApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  信息公开系统启动成功   ლ(´ڡ`ლ)ﾞ  \n" );
    }
}
