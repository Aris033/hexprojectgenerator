package com.ignacioaris.hexprojectgenerator;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.Locale;

@Service
public class HexScaffoldService {

    public Path generate(String projectName, String groupId, String artifactId, String exampleName) throws IOException {
        String basePackage = groupId + "." + toPackage(artifactId);
        String projectCamel = toUpperCamel(projectName);

        // Carpeta de salida dentro de target/generated-sources
        Path root = Paths.get("target", "generated-sources", "hex", artifactId);
        Path mainJava = root.resolve("src/main/java");
        Path mainRes = root.resolve("src/main/resources");
        Path testJava = root.resolve("src/test/java");
        Files.createDirectories(mainJava);
        Files.createDirectories(mainRes);
        Files.createDirectories(testJava);

        // Paquetes
        Path pkgDomain      = pkg(mainJava, basePackage + ".domain");
        Path pkgPortIn      = pkg(mainJava, basePackage + ".application.port.in");
        Path pkgPortOut     = pkg(mainJava, basePackage + ".application.port.out");
        Path pkgAppService  = pkg(mainJava, basePackage + ".application.service");
        Path pkgInRest      = pkg(mainJava, basePackage + ".infrastructure.adapters.in.rest");
        Path pkgOutMemory   = pkg(mainJava, basePackage + ".infrastructure.adapters.out.memory");
        Path pkgBootstrap   = pkg(mainJava, basePackage + ".bootstrap");
        Path testPkg        = pkg(testJava, basePackage);

        // Archivos raíz
        write(root.resolve(".gitignore"), gitignore());
        write(root.resolve("README.md"), readme(projectName, groupId, artifactId, basePackage, exampleName));
        write(root.resolve("pom.xml"), pomXml(groupId, artifactId, projectCamel));
        write(mainRes.resolve("application.yml"), appYaml());

        // Código generado (ejemplo genérico)
        write(pkgDomain.resolve(exampleName + ".java"), domainExample(basePackage, exampleName));
        write(pkgPortIn.resolve("Create" + exampleName + "UseCase.java"), portIn(basePackage, exampleName));
        write(pkgPortOut.resolve(exampleName + "Repository.java"), portOut(basePackage, exampleName));
        write(pkgAppService.resolve("Create" + exampleName + "Service.java"), appService(basePackage, exampleName));
        write(pkgOutMemory.resolve("InMemory" + exampleName + "Repository.java"), memRepo(basePackage, exampleName));
        write(pkgInRest.resolve(exampleName + "Controller.java"), restController(basePackage, exampleName));
        write(pkgBootstrap.resolve(projectCamel + "Application.java"), appMain(basePackage, projectCamel));

        // Test mínimo
        write(testPkg.resolve("SmokeTest.java"), smokeTest(basePackage));

        return root;
    }

    // ===== Helpers =====
    private static Path pkg(Path base, String pkg) throws IOException {
        Path p = base.resolve(pkg.replace('.', '/'));
        Files.createDirectories(p);
        return p;
    }

    private static void write(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.write(path, content.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static String toUpperCamel(String s) {
        String[] parts = s.trim().split("[^A-Za-z0-9]+");
        StringBuilder b = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            b.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1).toLowerCase(Locale.ROOT));
        }
        String r = b.length() == 0 ? "App" : b.toString();
        if (!Character.isJavaIdentifierStart(r.charAt(0))) r = "App" + r;
        return r;
    }

    private static String toPackage(String s) {
        String r = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", ".");
        r = r.replaceAll("\\.+", ".");
        r = r.replaceAll("^\\.|\\.$", "");
        if (r.isEmpty()) r = "app";
        String[] parts = r.split("\\.");
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty() || !Character.isLetter(parts[i].charAt(0))) {
                parts[i] = "p" + (parts[i].isEmpty() ? "kg" : parts[i]);
            }
        }
        return String.join(".", parts);
    }

    // ===== Templates =====
    private static String gitignore() {
        return String.join("\n",
                "# Maven",
                "target/",
                "!.mvn/wrapper/maven-wrapper.jar",
                "",
                "# IDE",
                ".idea/",
                "*.iml",
                ".project",
                ".classpath",
                ".settings/",
                ".DS_Store",
                "",
                "# Logs",
                "*.log",
                ""
        );
    }

    private static String readme(String projectName, String groupId, String artifactId, String basePackage, String example) {
        return """
                # %s

                Proyecto generado con arquitectura **hexagonal** (puertos y adaptadores).

                ## Ejecutar

                ```bash
                mvn spring-boot:run
                # En otra terminal:
                curl "http://localhost:8080/api/v1/%s/create?value=Hola"
                ```
                """.formatted(projectName, example.toLowerCase(Locale.ROOT));
    }

    private static String pomXml(String groupId, String artifactId, String projectCamel) {
        // Spring Boot 3.5.x y Java 21
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <project xmlns="http://maven.apache.org/POM/4.0.0"
                         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
                  <modelVersion>4.0.0</modelVersion>

                  <parent>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-parent</artifactId>
                    <version>3.5.6</version>
                    <relativePath/>
                  </parent>

                  <groupId>%s</groupId>
                  <artifactId>%s</artifactId>
                  <version>0.0.1-SNAPSHOT</version>
                  <name>%s</name>
                  <description>Hexagonal Architecture Service</description>

                  <properties>
                    <java.version>21</java.version>
                  </properties>

                  <dependencies>
                    <dependency>
                      <groupId>org.springframework.boot</groupId>
                      <artifactId>spring-boot-starter-web</artifactId>
                    </dependency>
                    <dependency>
                      <groupId>org.springframework.boot</groupId>
                      <artifactId>spring-boot-starter-validation</artifactId>
                    </dependency>
                    <dependency>
                      <groupId>org.springframework.boot</groupId>
                      <artifactId>spring-boot-starter-test</artifactId>
                      <scope>test</scope>
                    </dependency>
                  </dependencies>

                  <build>
                    <plugins>
                      <plugin>
                        <groupId>org.springframework.boot</groupId>
                        <artifactId>spring-boot-maven-plugin</artifactId>
                      </plugin>
                    </plugins>
                  </build>
                </project>
                """.formatted(groupId, artifactId, artifactId);
    }

    private static String appYaml() {
        return String.join("\n",
                "server:",
                "  port: 8080",
                "spring:",
                "  application:",
                "    name: hex-service",
                "logging:",
                "  level:",
                "    root: INFO",
                "");
    }

    private static String domainExample(String base, String ex) {
        return "package " + base + ".domain;\n\n" +
                "import java.time.*;\n\n" +
                "public record " + ex + "(String value, Instant createdAt) {\n" +
                "  public static " + ex + " of(String value) {\n" +
                "    String v = (value == null || value.isBlank()) ? \"default\" : value;\n" +
                "    return new " + ex + "(v, Instant.now());\n" +
                "  }\n" +
                "}\n";
    }

    private static String portIn(String base, String ex) {
        return "package " + base + ".application.port.in;\n\n" +
                "import " + base + ".domain." + ex + ";\n\n" +
                "public interface Create" + ex + "UseCase {\n" +
                "  " + ex + " create(String value);\n" +
                "}\n";
    }

    private static String portOut(String base, String ex) {
        return "package " + base + ".application.port.out;\n\n" +
                "import " + base + ".domain." + ex + ";\n\n" +
                "public interface " + ex + "Repository {\n" +
                "  void save(" + ex + " entity);\n" +
                "}\n";
    }

    private static String appService(String base, String ex) {
        return "package " + base + ".application.service;\n\n" +
                "import org.springframework.stereotype.Service;\n" +
                "import " + base + ".application.port.in.Create" + ex + "UseCase;\n" +
                "import " + base + ".application.port.out." + ex + "Repository;\n" +
                "import " + base + ".domain." + ex + ";\n\n" +
                "@Service\n" +
                "public class Create" + ex + "Service implements Create" + ex + "UseCase {\n\n" +
                "  private final " + ex + "Repository repository;\n\n" +
                "  public Create" + ex + "Service(" + ex + "Repository repository) {\n" +
                "    this.repository = repository;\n" +
                "  }\n\n" +
                "  @Override\n" +
                "  public " + ex + " create(String value) {\n" +
                "    " + ex + " e = " + ex + ".of(value);\n" +
                "    repository.save(e);\n" +
                "    return e;\n" +
                "  }\n" +
                "}\n";
    }

    private static String memRepo(String base, String ex) {
        return "package " + base + ".infrastructure.adapters.out.memory;\n\n" +
                "import org.springframework.stereotype.Repository;\n" +
                "import java.util.concurrent.CopyOnWriteArrayList;\n" +
                "import java.util.List;\n" +
                "import " + base + ".application.port.out." + ex + "Repository;\n" +
                "import " + base + ".domain." + ex + ";\n\n" +
                "@Repository\n" +
                "public class InMemory" + ex + "Repository implements " + ex + "Repository {\n\n" +
                "  private final List<" + ex + "> store = new CopyOnWriteArrayList<>();\n\n" +
                "  @Override\n" +
                "  public void save(" + ex + " entity) { store.add(entity); }\n\n" +
                "  public List<" + ex + "> findAll() { return List.copyOf(store); }\n" +
                "}\n";
    }

    private static String restController(String base, String ex) {
        String path = "/" + ex.toLowerCase(Locale.ROOT);
        return "package " + base + ".infrastructure.adapters.in.rest;\n\n" +
                "import org.springframework.web.bind.annotation.*;\n" +
                "import " + base + ".application.port.in.Create" + ex + "UseCase;\n" +
                "import " + base + ".domain." + ex + ";\n\n" +
                "@RestController\n" +
                "@RequestMapping(\"/api/v1" + path + "\")\n" +
                "public class " + ex + "Controller {\n\n" +
                "  private final Create" + ex + "UseCase useCase;\n\n" +
                "  public " + ex + "Controller(Create" + ex + "UseCase useCase) { this.useCase = useCase; }\n\n" +
                "  @GetMapping(\"/create\")\n" +
                "  public " + ex + " create(@RequestParam(required = false) String value) {\n" +
                "    return useCase.create(value);\n" +
                "  }\n" +
                "}\n";
    }

    private static String appMain(String base, String camel) {
        return "package " + base + ".bootstrap;\n\n" +
                "import org.springframework.boot.SpringApplication;\n" +
                "import org.springframework.boot.autoconfigure.SpringBootApplication;\n\n" +
                "@SpringBootApplication\n" +
                "public class " + camel + "Application {\n" +
                "  public static void main(String[] args) {\n" +
                "    SpringApplication.run(" + camel + "Application.class, args);\n" +
                "  }\n" +
                "}\n";
    }

    private static String smokeTest(String base) {
        return "package " + base + ";\n\n" +
                "import org.junit.jupiter.api.Test;\n" +
                "class SmokeTest { @Test void contextLoads() {} }\n";
    }
}
