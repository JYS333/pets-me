//package com.ruoyi.common.config;
//
//import com.baomidou.mybatisplus.autoconfigure.MybatisPlusProperties;
//import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
//import org.apache.ibatis.session.SqlSessionFactory;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import javax.sql.DataSource;
//
//@Configuration
//public class MybatisPlusConfig {
//
//    @Bean
//    public SqlSessionFactory sqlSessionFactory(
//            DataSource dataSource,
//            MybatisPlusProperties properties) throws Exception {
//
//        MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
//        factory.setDataSource(dataSource);
//        factory.setMapperLocations(properties.resolveMapperLocations());
//        return factory.getObject();
//    }
//}