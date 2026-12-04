package cn.tycoding.config;

import cn.tycoding.interceptor.MyInterceptor;
import cn.tycoding.interceptor.CsrfProtectionInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiAccessConfig implements WebMvcConfigurer {

    private final MyInterceptor myInterceptor;
    private final CsrfProtectionInterceptor csrfProtectionInterceptor;

    public ApiAccessConfig(MyInterceptor myInterceptor, CsrfProtectionInterceptor csrfProtectionInterceptor) {
        this.myInterceptor = myInterceptor;
        this.csrfProtectionInterceptor = csrfProtectionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(myInterceptor)
                .addPathPatterns("/api/**", "/neo4j/**");
        registry.addInterceptor(csrfProtectionInterceptor)
                .addPathPatterns("/api/**", "/neo4j/**", "/login", "/register");
    }
}
