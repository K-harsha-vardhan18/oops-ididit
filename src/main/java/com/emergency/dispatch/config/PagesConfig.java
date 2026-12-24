package com.emergency.dispatch.config;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.boot.web.server.MimeMappings;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.server.ConfigurableServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Serves the built pages. The browser picks the page from the address, so every page address,
 * such as /r/&lt;token&gt;, gets the same index.html.
 */
@Configuration
public class PagesConfig implements WebMvcConfigurer {

    /** Never a page: the API, and folders that hold only files. */
    private static final Pattern NOT_A_PAGE = Pattern.compile("(api|assets|audio)(/.*)?|.*\\.[A-Za-z0-9]+");

    private final String[] locations;

    public PagesConfig(WebProperties webProperties) {
        this.locations = webProperties.getResources().getStaticLocations();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // File names in /assets/ change when their content changes, so browsers may keep them.
        registry.addResourceHandler("/assets/**")
                .addResourceLocations(Arrays.stream(locations).map(l -> l + "assets/").toArray(String[]::new))
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());

        // Everything else, including the page and a service worker, is checked for changes every time.
        // No resource cache here: it would keep every address asked for, including those with tokens.
        registry.addResourceHandler("/**")
                .addResourceLocations(locations)
                .setCacheControl(CacheControl.noCache())
                .resourceChain(false)
                .addResolver(new PageResolver());
    }

    /** Without this, browsers guess the letters in the licence texts wrong. */
    @Bean
    public WebServerFactoryCustomizer<ConfigurableServletWebServerFactory> textFilesAreUtf8() {
        return factory -> factory.addMimeMappings(new MimeMappings(Map.of("txt", "text/plain;charset=UTF-8")));
    }

    /** Private links hold a token, so other sites, such as the map image server, see only our site's name. */
    @Bean
    public Filter referrerPolicyFilter() {
        return (request, response, chain) -> {
            ((HttpServletResponse) response).setHeader("Referrer-Policy", "strict-origin");
            chain.doFilter(request, response);
        };
    }

    private static class PageResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(String path, Resource location) throws IOException {
            Resource file = super.getResource(path, location);
            if (file != null || NOT_A_PAGE.matcher(path).matches()) {
                return file;
            }
            return super.getResource("index.html", location);
        }
    }
}
