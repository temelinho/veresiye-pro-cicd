package com.veresiyepro.support;

import org.apache.catalina.LifecycleException;
import org.apache.catalina.LifecycleState;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.core.StandardContext;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Uygulamayı WAR üretmeden, aynı JVM içinde gömülü Tomcat ile ayağa kaldırır. */
public final class EmbeddedServer implements AutoCloseable {

    private final Tomcat tomcat;

    private EmbeddedServer(Tomcat tomcat) {
        this.tomcat = tomcat;
    }

    /**
     * @param port       dinlenecek port; 0 ise boş bir port seçilir
     * @param initParams context init-param değerleri (ör. veresiye.db.url, veresiye.seed)
     */
    public static EmbeddedServer start(int port, Map<String, String> initParams)
            throws IOException, LifecycleException {
        Path project = projectDir();
        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(Files.createTempDirectory("veresiye-tomcat").toString());
        tomcat.setPort(port);
        tomcat.getConnector();

        StandardContext ctx = (StandardContext) tomcat.addWebapp("", project.resolve("src/main/webapp").toString());
        // Maven içinden (exec:java) çalışırken Tomcat sınıfları sistem yükleyicisinde bulunmaz
        ctx.setParentClassLoader(EmbeddedServer.class.getClassLoader());
        WebResourceRoot resources = new StandardRoot(ctx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                project.resolve("target/classes").toString(), "/"));
        ctx.setResources(resources);
        initParams.forEach(ctx::addParameter);

        tomcat.start();
        if (ctx.getState() != LifecycleState.STARTED) {
            tomcat.stop();
            throw new IllegalStateException("Uygulama başlatılamadı, ayrıntı için loglara bakın");
        }
        return new EmbeddedServer(tomcat);
    }

    public String baseUrl() {
        return "http://localhost:" + tomcat.getConnector().getLocalPort();
    }

    void await() {
        tomcat.getServer().await();
    }

    @Override
    public void close() throws LifecycleException {
        tomcat.stop();
        tomcat.destroy();
    }

    /** Çalışma dizininden bağımsız olsun diye proje kökünü target/test-classes üzerinden bulur. */
    private static Path projectDir() {
        try {
            Path testClasses = Path.of(EmbeddedServer.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
