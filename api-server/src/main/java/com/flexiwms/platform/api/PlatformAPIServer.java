package com.flexiwms.platform.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.flexiwms.platform.infrastructure.Settings;
import com.flexiwms.platform.infrastructure.exceptions.NonTransientException;
import com.flexiwms.platform.infrastructure.healthcheck.HawkeyeHealthApiService;
import com.flexiwms.platform.infrastructure.operation.OperationContext;
import com.flexiwms.platform.api.config.DynamicConfigResourceProvider;
import com.flexiwms.platform.api.config.PlatformAPIConfig;
import com.flexiwms.platform.api.config.PlatformAPISettings;
import com.flexiwms.platform.api.errorhandling.AppExceptionMapper;
import com.flexiwms.platform.api.errorhandling.CustomReasonPhraseExceptionMapper;
import com.flexiwms.platform.api.errorhandling.GenericExceptionMapper;
import com.flexiwms.platform.api.errorhandling.NotFoundExceptionMapper;
import com.flexiwms.platform.api.filters.*;
import com.flexiwms.platform.api.resource.OperationContextFactory;

import io.dropwizard.core.Application;
import io.dropwizard.core.setup.Bootstrap;
import io.dropwizard.core.setup.Environment;

import io.federecio.dropwizard.swagger.SwaggerBundle;
import io.federecio.dropwizard.swagger.SwaggerBundleConfiguration;

import io.swagger.jaxrs.config.BeanConfig;
import io.swagger.jaxrs.listing.ApiListingResource;
import io.swagger.v3.jaxrs2.SwaggerSerializers;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.jetty.servlets.CrossOriginFilter;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.process.internal.RequestScoped;

import javax.servlet.DispatcherType;
import javax.servlet.FilterRegistration;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;

import static com.flexiwms.platform.infrastructure.utils.ConfigHelper.applySubstitutions;

public abstract class PlatformAPIServer extends Application<PlatformAPIConfig> {

    public static final String CONFIG_STORE = "configStore";
    public static final String NO_CONFIG_STORE = "";
    private static final Logger log = LogManager.getLogger(PlatformAPIServer.class);

    protected PlatformAPIServer() {
    }

    public abstract void configure(PlatformAPIConfig config, Environment env);

    public abstract void init();

    public void startServer() throws Exception {
        init();
        startHealthServer();
        run("server", applySubstitutions(getAPIConfig()));
    }

    public abstract String getAPIConfig();

    private void initSwagger(Environment environment) {
        environment.getObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);

        FilterRegistration.Dynamic filter =
                environment.servlets().addFilter("CORS", CrossOriginFilter.class);

        filter.addMappingForUrlPatterns(EnumSet.allOf(DispatcherType.class), true, "/*");
        filter.setInitParameter("allowedOrigins", "*");
        filter.setInitParameter("allowedHeaders",
                "Content-Type,Authorization,X-Requested-With,Content-Length,Accept,Origin");
        filter.setInitParameter("allowedMethods", "GET,PUT,POST,DELETE,OPTIONS,HEAD");
    }

    protected List<Class<?>> getFilters() {
        return List.of();
    }

    protected List<Class<?>> getExceptionMappers() {
        return List.of();
    }

    @Override
    public final void run(PlatformAPIConfig config, Environment env) {

        initSwagger(env);

        env.jersey().register(PlatformAPIContextFilter.class);
        env.jersey().register(AuthenticateFilterImpl.class);
        env.jersey().register(PlatformAPIMetricsFilter.class);
        env.jersey().register(PlatformAPILoggingFilter.class);

        getFilters().forEach(c -> env.jersey().register(c));
        getExceptionMappers().forEach(e -> env.jersey().register(e));

        env.jersey().register(NotFoundExceptionMapper.class);
        env.jersey().register(AppExceptionMapper.class);
        env.jersey().register(CustomReasonPhraseExceptionMapper.class);
        env.jersey().register(GenericExceptionMapper.class);

        env.jersey().register(ApiListingResource.class);
        env.jersey().register(SwaggerSerializers.class);

        env.healthChecks().register(
                "PlatformAPIHealthCheck",
                new PlatformAPIHealthCheck(config.getSwagger().getVersion())
        );

        env.jersey().register(new PlatformHealthCheckFilter(env.healthChecks()));

        BeanConfig beanConfig = new BeanConfig();
        beanConfig.setResourcePackage(config.getSwagger().getResourcePackage());
        beanConfig.setTitle(config.getSwagger().getTitle());
        beanConfig.setVersion(config.getSwagger().getVersion());
        beanConfig.setScan(true);

        env.jersey().register(new AbstractBinder() {
            @Override
            protected void configure() {
                bindFactory(OperationContextFactory.class)
                        .to(OperationContext.class)
                        .in(RequestScoped.class);
            }
        });

        configure(config, env);
    }

    @Override
    public void initialize(Bootstrap<PlatformAPIConfig> bootstrap) {

        var apiConfig = getAPIConfig();

        bootstrap.setConfigurationSourceProvider(
                new DynamicConfigResourceProvider(apiConfig)
        );

        bootstrap.addBundle(new SwaggerBundle<>() {
            @Override
            protected SwaggerBundleConfiguration getSwaggerBundleConfiguration(PlatformAPIConfig configuration) {
                return configuration.getSwagger();
            }
        });
    }

    protected void bootstrapLogging() {
    }

    private void startHealthServer() throws IOException {
        if (PlatformAPISettings.getInstance().isHealthCheckEnabled()) {
            HawkeyeHealthApiService.enableReadinessEndpoint();
            HawkeyeHealthApiService.createAndStartHealthServer();
        }

        log.info("Api {} is up and running.", Settings.getInstance().getAppName());
    }
}
