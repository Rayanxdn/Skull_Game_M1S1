package fr.miage.skull.frontend.config;

import fr.miage.skull.frontend.web.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor()).addPathPatterns("/dashboard", "/admin/**", "/games", "/games/**", "/ranking", "/players/**", "/account/**", "/tournaments", "/tournaments/**");
    }
}
