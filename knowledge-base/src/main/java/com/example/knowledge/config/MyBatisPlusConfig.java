package com.example.knowledge.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableTransactionManagement
public class MyBatisPlusConfig {

    private static final Logger log = LoggerFactory.getLogger(MyBatisPlusConfig.class);

    /**
     * MyBatis Plus 拦截器容器。
     *
     * <pre>
     * 用法 1 —— 加 SQL 执行日志（自定义 InnerInterceptor）
     *    interceptor.addInnerInterceptor(new InnerInterceptor() {
     *        public boolean willDoQuery(...) {
     *            log.info("执行查询: {}", invocation.getArgs());
     *            return true;  // 返回 true 表示继续执行，返回 false 则拦截
     *            }
     *    });
     *
     * 用法 2 —— 加乐观锁
     *    实体类加 @Version 字段 → interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor())
     *    UPDATE 时自动带版本号校验，防并发覆盖
     * </pre>
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        // SQL 执行了什么
        interceptor.addInnerInterceptor(new InnerInterceptor() { });

        return interceptor;
    }
}
