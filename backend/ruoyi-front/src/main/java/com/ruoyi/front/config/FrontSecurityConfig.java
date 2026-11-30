package com.ruoyi.front.config;

import com.ruoyi.front.security.FrontAccessDeniedHandler;
import com.ruoyi.front.security.FrontAuthenticationEntryPoint;
import com.ruoyi.front.security.FrontAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * 小程序独立认证链。
 */
@Configuration
@EnableWebSecurity
public class FrontSecurityConfig
{
    private final FrontAuthenticationFilter authenticationFilter;
    private final FrontAuthenticationEntryPoint authenticationEntryPoint;
    private final FrontAccessDeniedHandler accessDeniedHandler;

    public FrontSecurityConfig(
            FrontAuthenticationFilter authenticationFilter,
            FrontAuthenticationEntryPoint authenticationEntryPoint,
            FrontAccessDeniedHandler accessDeniedHandler)
    {
        this.authenticationFilter = authenticationFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain frontSecurityFilterChain(HttpSecurity http) throws Exception
    {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .httpBasic(httpBasic -> httpBasic.disable())
                .formLogin(formLogin -> formLogin.disable())
                .logout(logout -> logout.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(requests -> requests
                        // 换取 Token 的入口必须匿名可访问；注册需要有效 Token
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/token",
                                "/api/v1/auth/dev/login",
                                "/api/v1/auth/wechat/login").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/community/posts/mine",
                                "/api/v1/community/votes/mine",
                                "/api/v1/community/votes/participated").authenticated()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/community/feed",
                                "/api/v1/community/posts/{postId}",
                                "/api/v1/community/votes/{voteId}",
                                "/api/v1/community/votes/{voteId}/reasons",
                                "/api/v1/pets/{petId}",
                                "/api/v1/pets/{petId}/timeline",
                                "/api/v1/pets/{petId}/timeline/nodes/{nodeId}",
                                "/api/v1/pets/{petId}/timeline/spacetime-groups/{groupId}",
                                "/api/v1/pets/{petId}/popularity",
                                "/api/v1/rankings/pets",
                                "/api/v1/users/search",
                                "/api/v1/users/{userId}/profile",
                                "/api/v1/users/{userId}/followers",
                                "/api/v1/users/{userId}/following",
                                "/api/v1/pet-categories",
                                "/api/v1/page-assets",
                                "/api/v1/share-configs",
                                "/api/v1/policies",
                                "/api/v1/policies/{keyword}",
                                "/api/v1/regions/tree",
                                "/api/v1/regions/locate",
                                "/api/v1/avatar/manifest").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info", "/error").permitAll()
                        .requestMatchers(
                                "/api/v1/wechat/callback/content-security").permitAll()
                        // OpenAPI 快照由测试生成，运行期允许匿名读取文档端点
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers("/media/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(authenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
