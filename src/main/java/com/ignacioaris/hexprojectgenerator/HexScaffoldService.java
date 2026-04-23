package com.ignacioaris.hexprojectgenerator;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class HexScaffoldService {

    /**
     * Genera un proyecto completo a partir de la configuracion recibida.
     *
     * @param request configuracion del proyecto a crear
     * @return ruta raiz del proyecto generado
     * @throws IOException si falla alguna escritura en disco
     */
    public Path generate(GeneratorRequest request) throws IOException {
        String basePackage = request.groupId() + "." + toPackage(request.artifactId());
        String projectClassName = toUpperCamelPreservingExisting(request.projectName());
        List<String> exampleNames = request.exampleNames();
        boolean featureMode = exampleNames.size() > 1;
        Path root = request.outputDirectory().resolve(request.artifactId());
        deleteIfExists(root);
        Path mainJava = root.resolve("src/main/java");
        Path mainRes = root.resolve("src/main/resources");
        Path testJava = root.resolve("src/test/java");

        Files.createDirectories(mainJava);
        Files.createDirectories(mainRes);
        Files.createDirectories(testJava);

        Path pkgBootstrap = pkg(mainJava, basePackage + ".bootstrap");

        Path testBootstrap = pkg(testJava, basePackage + ".bootstrap");

        write(root.resolve(".gitignore"), gitignore());
        write(root.resolve(".editorconfig"), editorConfig());
        write(root.resolve("Dockerfile"), dockerfile(request.artifactId()));
        write(root.resolve("README.md"), readme(request, basePackage, featureMode));
        write(root.resolve("pom.xml"), pomXml(request.groupId(), request.artifactId(), request.projectName()));
        write(mainRes.resolve("application.yml"), appYaml(request.artifactId()));
        write(pkgBootstrap.resolve("package-info.java"), packageInfo(basePackage + ".bootstrap", "Punto de arranque y configuracion de Spring Boot."));

        write(pkgBootstrap.resolve(projectClassName + "Application.java"), appMain(basePackage, projectClassName));
        write(testBootstrap.resolve(projectClassName + "ApplicationTests.java"), applicationContextTest(basePackage, projectClassName));

        for (String exampleName : exampleNames) {
            String featureBasePackage = featureMode
                    ? basePackage + ".modules." + toPackage(GenRunner.toKebab(exampleName))
                    : basePackage;
            generateExampleScaffold(mainJava, testJava, basePackage, featureBasePackage, exampleName, projectClassName);
        }

        return root;
    }

    /**
     * Genera todos los artefactos asociados a una entidad concreta.
     *
     * @param mainJava raiz de codigo de produccion
     * @param testJava raiz de codigo de pruebas
     * @param featureBasePackage package base efectivo de la entidad
     * @param exampleName nombre de la entidad
     * @param projectClassName nombre de la clase Application
     * @throws IOException si falla alguna escritura
     */
    private void generateExampleScaffold(
            Path mainJava,
            Path testJava,
            String rootBasePackage,
            String featureBasePackage,
            String exampleName,
            String projectClassName
    ) throws IOException {
        String exampleRoute = GenRunner.toKebab(exampleName);
        Path pkgDomain = pkg(mainJava, featureBasePackage + ".domain");
        Path pkgPortIn = pkg(mainJava, featureBasePackage + ".application.port.in");
        Path pkgPortOut = pkg(mainJava, featureBasePackage + ".application.port.out");
        Path pkgAppService = pkg(mainJava, featureBasePackage + ".application.service");
        Path pkgRest = pkg(mainJava, featureBasePackage + ".infrastructure.adapters.in.rest");
        Path pkgRestDto = pkg(mainJava, featureBasePackage + ".infrastructure.adapters.in.rest.dto");
        Path pkgOutMemory = pkg(mainJava, featureBasePackage + ".infrastructure.adapters.out.memory");
        Path testApplication = pkg(testJava, featureBasePackage + ".application.service");
        Path testRest = pkg(testJava, featureBasePackage + ".infrastructure.adapters.in.rest");

        write(pkgDomain.resolve("package-info.java"), packageInfo(featureBasePackage + ".domain", "Contiene el modelo de dominio y sus reglas puras."));
        write(pkgPortIn.resolve("package-info.java"), packageInfo(featureBasePackage + ".application.port.in", "Define los casos de uso y sus comandos de entrada."));
        write(pkgPortOut.resolve("package-info.java"), packageInfo(featureBasePackage + ".application.port.out", "Define los puertos de salida que la aplicacion necesita."));
        write(pkgAppService.resolve("package-info.java"), packageInfo(featureBasePackage + ".application.service", "Implementa la logica de aplicacion y orquesta el dominio."));
        write(pkgRest.resolve("package-info.java"), packageInfo(featureBasePackage + ".infrastructure.adapters.in.rest", "Expone la API REST y traduce HTTP hacia los casos de uso."));
        write(pkgRestDto.resolve("package-info.java"), packageInfo(featureBasePackage + ".infrastructure.adapters.in.rest.dto", "DTOs de entrada y salida de la API REST."));
        write(pkgOutMemory.resolve("package-info.java"), packageInfo(featureBasePackage + ".infrastructure.adapters.out.memory", "Implementaciones en memoria de los puertos de salida."));

        write(pkgDomain.resolve(exampleName + ".java"), domainEntity(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Create" + exampleName + "Command.java"), createCommand(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Update" + exampleName + "Command.java"), updateCommand(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Search" + exampleName + "Query.java"), searchQuery(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Create" + exampleName + "UseCase.java"), createUseCase(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Update" + exampleName + "UseCase.java"), updateUseCase(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Get" + exampleName + "ByIdUseCase.java"), getByIdUseCase(featureBasePackage, exampleName));
        write(pkgPortIn.resolve("Search" + exampleName + "UseCase.java"), searchUseCase(featureBasePackage, exampleName));
        write(pkgPortOut.resolve(exampleName + "Repository.java"), repositoryPort(featureBasePackage, exampleName));
        write(pkgAppService.resolve("Create" + exampleName + "Service.java"), createService(featureBasePackage, exampleName));
        write(pkgAppService.resolve("Update" + exampleName + "Service.java"), updateService(featureBasePackage, exampleName));
        write(pkgAppService.resolve("Get" + exampleName + "ByIdService.java"), getByIdService(featureBasePackage, exampleName));
        write(pkgAppService.resolve("Search" + exampleName + "Service.java"), searchService(featureBasePackage, exampleName));
        write(pkgOutMemory.resolve("InMemory" + exampleName + "Repository.java"), memoryRepository(featureBasePackage, exampleName));
        write(pkgRestDto.resolve("Create" + exampleName + "Request.java"), createRequest(featureBasePackage, exampleName));
        write(pkgRestDto.resolve("Update" + exampleName + "Request.java"), updateRequest(featureBasePackage, exampleName));
        write(pkgRestDto.resolve(exampleName + "Response.java"), responseDto(featureBasePackage, exampleName));
        write(pkgRest.resolve(exampleName + "Controller.java"), restController(featureBasePackage, exampleName, exampleRoute));
        write(testApplication.resolve("CreateAndUpdate" + exampleName + "ServiceTest.java"), applicationServiceTest(featureBasePackage, exampleName));
        write(testRest.resolve(exampleName + "ControllerTest.java"), controllerTest(featureBasePackage, rootBasePackage, exampleName, projectClassName, exampleRoute));
    }

    /**
     * Resuelve y crea una carpeta a partir de un package Java.
     *
     * @param base carpeta base de trabajo
     * @param pkg package Java a materializar
     * @return ruta final del package
     * @throws IOException si falla la creacion de directorios
     */
    private static Path pkg(Path base, String pkg) throws IOException {
        Path path = base.resolve(pkg.replace('.', '/'));
        Files.createDirectories(path);
        return path;
    }

    /**
     * Escribe un archivo de texto reemplazando su contenido si ya existe.
     *
     * @param path archivo destino
     * @param content texto a persistir
     * @throws IOException si falla la escritura
     */
    private static void write(Path path, String content) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    /**
     * Elimina de forma recursiva la carpeta destino para evitar restos de generaciones anteriores.
     *
     * @param root carpeta a limpiar
     * @throws IOException si falla el borrado
     */
    private static void deleteIfExists(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (var walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException exception) {
                            throw new RuntimeException(exception);
                        }
                    });
        } catch (RuntimeException exception) {
            if (exception.getCause() instanceof IOException ioException) {
                throw ioException;
            }
            throw exception;
        }
    }

    /**
     * Convierte un nombre de proyecto a UpperCamelCase preservando casos ya validos.
     *
     * @param value texto original
     * @return nombre listo para clases Java
     */
    private static String toUpperCamelPreservingExisting(String value) {
        String trimmed = value.trim();
        if (trimmed.matches("[A-Z][A-Za-z0-9]*")) {
            return trimmed;
        }
        return GenRunner.upperCamel(trimmed);
    }

    /**
     * Convierte un artifactId en una estructura de package segura para Java.
     *
     * @param value artifactId original
     * @return package derivado
     */
    private static String toPackage(String value) {
        String normalized = value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("\\.+", ".")
                .replaceAll("^\\.|\\.$", "");
        if (normalized.isBlank()) {
            return "app";
        }
        String[] parts = normalized.split("\\.");
        for (int i = 0; i < parts.length; i++) {
            if (!Character.isLetter(parts[i].charAt(0))) {
                parts[i] = "pkg" + parts[i];
            }
        }
        return String.join(".", parts);
    }

    /**
     * Genera el contenido del `.gitignore` base del scaffold.
     *
     * @return contenido textual del archivo
     */
    private static String gitignore() {
        return """
                target/
                !.mvn/wrapper/maven-wrapper.jar

                .idea/
                *.iml
                .project
                .classpath
                .settings/
                .DS_Store

                *.log
                """;
    }

    /**
     * Genera la configuracion basica de `.editorconfig`.
     *
     * @return contenido textual del archivo
     */
    private static String editorConfig() {
        return """
                root = true

                [*]
                charset = utf-8
                end_of_line = lf
                insert_final_newline = true
                indent_style = space
                indent_size = 2
                trim_trailing_whitespace = true

                [*.java]
                indent_size = 4
                """;
    }

    /**
     * Genera un Dockerfile minimo para compilar y ejecutar el proyecto creado.
     *
     * @param artifactId artifactId del proyecto generado
     * @return contenido textual del Dockerfile
     */
    private static String dockerfile(String artifactId) {
        return """
                FROM maven:3.9.11-eclipse-temurin-21 AS build
                WORKDIR /workspace
                COPY . .
                RUN mvn -q -DskipTests package

                FROM eclipse-temurin:21-jre
                WORKDIR /app
                COPY --from=build /workspace/target/%s-0.0.1-SNAPSHOT.jar app.jar
                EXPOSE 8080
                ENTRYPOINT ["java", "-jar", "/app/app.jar"]
                """.formatted(artifactId);
    }

    /**
     * Crea el README del proyecto generado con instrucciones de uso y endpoints.
     *
     * @param request datos base de generacion
     * @param basePackage package raiz del proyecto generado
     * @param route ruta REST principal del ejemplo
     * @return contenido textual del README
     */
    private static String readme(GeneratorRequest request, String basePackage, boolean featureMode) {
        StringBuilder endpoints = new StringBuilder();
        for (String exampleName : request.exampleNames()) {
            String route = GenRunner.toKebab(exampleName);
            endpoints.append("""
                    ### %s

                    ```bash
                    curl -X POST "http://localhost:8080/api/v1/%s" \\
                      -H "Content-Type: application/json" \\
                      -d '{"value":"Hola"}'

                    curl "http://localhost:8080/api/v1/%s?value=ho"

                    curl "http://localhost:8080/api/v1/%s/{id}"

                    curl -X PUT "http://localhost:8080/api/v1/%s/{id}" \\
                      -H "Content-Type: application/json" \\
                      -d '{"value":"Actualizado"}'
                    ```

                    """.formatted(exampleName, route, route, route, route));
        }

        return """
                # %s

                Proyecto generado con arquitectura hexagonal para Spring Boot 3 y Java 21.

                ## Que incluye

                - Entidades de dominio con `id`, `createdAt` y `updatedAt`.
                - CRUD basico con POST, PUT, GET por id y GET por filtros.
                - Casos de uso y puertos separados por capa.
                - Adaptadores REST con DTOs.
                - Repositorios en memoria para pruebas rapidas.
                - `package-info.java` en los paquetes principales.

                ## Estructura

                - `domain`: modelo de dominio.
                - `application`: casos de uso y puertos.
                - `infrastructure`: adaptadores de entrada y salida.
                - `bootstrap`: punto de arranque de Spring Boot.

                Modo de estructura: `%s`

                Package base generado: `%s`

                ## Ejecutar

                ```bash
                mvn spring-boot:run
                ```

                ## Endpoints generados

                %s
                ## Notas

                - `artifactId`: `%s`
                - `groupId`: `%s`
                - entidades de ejemplo: `%s`
                """.formatted(
                request.projectName(),
                basePackage,
                featureMode ? "feature" : "layered",
                endpoints.toString(),
                request.artifactId(),
                request.groupId(),
                String.join(", ", request.exampleNames()));
    }

    /**
     * Genera el `pom.xml` del scaffold Spring Boot.
     *
     * @param groupId groupId del proyecto
     * @param artifactId artifactId del proyecto
     * @param projectName nombre visible del proyecto
     * @return contenido textual del POM
     */
    private static String pomXml(String groupId, String artifactId, String projectName) {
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
                """.formatted(groupId, artifactId, projectName);
    }

    /**
     * Genera la configuracion `application.yml` del proyecto resultante.
     *
     * @param artifactId nombre tecnico de la aplicacion
     * @return contenido textual del YAML
     */
    private static String appYaml(String artifactId) {
        return """
                server:
                  port: 8080
                spring:
                  application:
                    name: %s
                logging:
                  level:
                    root: INFO
                """.formatted(artifactId);
    }

    /**
     * Genera el archivo `package-info.java` para documentar un package.
     *
     * @param packageName nombre del package
     * @param description descripcion corta del package
     * @return contenido textual del archivo
     */
    private static String packageInfo(String packageName, String description) {
        return """
                /**
                 * %s
                 */
                package %s;
                """.formatted(description, packageName);
    }

    /**
     * Genera la entidad de dominio principal del ejemplo.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual de la clase
     */
    private static String domainEntity(String basePackage, String exampleName) {
        return """
                package %s.domain;

                import java.time.Instant;
                import java.util.UUID;

                public record %s(UUID id, String value, Instant createdAt, Instant updatedAt) {

                    public static %s create(String value) {
                        String normalizedValue = normalizeValue(value);
                        Instant now = Instant.now();
                        return new %s(UUID.randomUUID(), normalizedValue, now, now);
                    }

                    public %s update(String value) {
                        return new %s(id, normalizeValue(value), createdAt, Instant.now());
                    }

                    private static String normalizeValue(String value) {
                        if (value == null || value.isBlank()) {
                            throw new IllegalArgumentException("value must not be blank");
                        }
                        return value.trim();
                    }
                }
                """.formatted(basePackage, exampleName, exampleName, exampleName, exampleName, exampleName);
    }

    /**
     * Genera el comando de creacion del caso de uso.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del comando
     */
    private static String createCommand(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                public record Create%sCommand(String value) {
                }
                """.formatted(basePackage, exampleName);
    }

    /**
     * Genera el comando de actualizacion del caso de uso.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del comando
     */
    private static String updateCommand(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                import java.util.UUID;

                public record Update%sCommand(UUID id, String value) {
                }
                """.formatted(basePackage, exampleName);
    }

    /**
     * Genera la query usada para buscar entidades por filtros simples.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual de la query
     */
    private static String searchQuery(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                public record Search%sQuery(String value) {
                }
                """.formatted(basePackage, exampleName);
    }

    /**
     * Genera el puerto de entrada para la operacion de creacion.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del puerto
     */
    private static String createUseCase(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                import %s.domain.%s;

                public interface Create%sUseCase {

                    %s create(Create%sCommand command);
                }
                """.formatted(basePackage, basePackage, exampleName, exampleName, exampleName, exampleName);
    }

    /**
     * Genera el puerto de entrada para la operacion de actualizacion.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del puerto
     */
    private static String updateUseCase(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                import %s.domain.%s;

                public interface Update%sUseCase {

                    %s update(Update%sCommand command);
                }
                """.formatted(basePackage, basePackage, exampleName, exampleName, exampleName, exampleName);
    }

    /**
     * Genera el puerto de entrada para consultar una entidad por identificador.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del puerto
     */
    private static String getByIdUseCase(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                import java.util.Optional;
                import java.util.UUID;
                import %s.domain.%s;

                public interface Get%sByIdUseCase {

                    Optional<%s> getById(UUID id);
                }
                """.formatted(basePackage, basePackage, exampleName, exampleName, exampleName);
    }

    /**
     * Genera el puerto de entrada para busquedas filtradas.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del puerto
     */
    private static String searchUseCase(String basePackage, String exampleName) {
        return """
                package %s.application.port.in;

                import java.util.List;
                import %s.domain.%s;

                public interface Search%sUseCase {

                    List<%s> search(Search%sQuery query);
                }
                """.formatted(basePackage, basePackage, exampleName, exampleName, exampleName, exampleName);
    }

    /**
     * Genera el contrato del repositorio que usara la aplicacion.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del puerto de salida
     */
    private static String repositoryPort(String basePackage, String exampleName) {
        return """
                package %s.application.port.out;

                import java.util.List;
                import java.util.Optional;
                import java.util.UUID;
                import %s.application.port.in.Search%sQuery;
                import %s.domain.%s;

                public interface %sRepository {

                    %s save(%s entity);

                    Optional<%s> findById(UUID id);

                    List<%s> search(Search%sQuery query);
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName);
    }

    /**
     * Genera el servicio de aplicacion encargado de crear entidades.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del servicio
     */
    private static String createService(String basePackage, String exampleName) {
        return """
                package %s.application.service;

                import org.springframework.stereotype.Service;
                import %s.application.port.in.Create%sCommand;
                import %s.application.port.in.Create%sUseCase;
                import %s.application.port.out.%sRepository;
                import %s.domain.%s;

                @Service
                public class Create%sService implements Create%sUseCase {

                    private final %sRepository repository;

                    public Create%sService(%sRepository repository) {
                        this.repository = repository;
                    }

                    @Override
                    public %s create(Create%sCommand command) {
                        %s entity = %s.create(command.value());
                        return repository.save(entity);
                    }
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName, exampleName);
    }

    /**
     * Genera el servicio de aplicacion encargado de actualizar entidades.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del servicio
     */
    private static String updateService(String basePackage, String exampleName) {
        return """
                package %s.application.service;

                import org.springframework.stereotype.Service;
                import java.util.NoSuchElementException;
                import %s.application.port.in.Update%sCommand;
                import %s.application.port.in.Update%sUseCase;
                import %s.application.port.out.%sRepository;
                import %s.domain.%s;

                @Service
                public class Update%sService implements Update%sUseCase {

                    private final %sRepository repository;

                    public Update%sService(%sRepository repository) {
                        this.repository = repository;
                    }

                    @Override
                    public %s update(Update%sCommand command) {
                        %s current = repository.findById(command.id())
                                .orElseThrow(() -> new NoSuchElementException("%s not found"));

                        return repository.save(current.update(command.value()));
                    }
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName);
    }

    /**
     * Genera el servicio de aplicacion para consultas por identificador.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del servicio
     */
    private static String getByIdService(String basePackage, String exampleName) {
        return """
                package %s.application.service;

                import org.springframework.stereotype.Service;
                import java.util.Optional;
                import java.util.UUID;
                import %s.application.port.in.Get%sByIdUseCase;
                import %s.application.port.out.%sRepository;
                import %s.domain.%s;

                @Service
                public class Get%sByIdService implements Get%sByIdUseCase {

                    private final %sRepository repository;

                    public Get%sByIdService(%sRepository repository) {
                        this.repository = repository;
                    }

                    @Override
                    public Optional<%s> getById(UUID id) {
                        return repository.findById(id);
                    }
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName);
    }

    /**
     * Genera el servicio de aplicacion para busquedas filtradas.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del servicio
     */
    private static String searchService(String basePackage, String exampleName) {
        return """
                package %s.application.service;

                import org.springframework.stereotype.Service;
                import java.util.List;
                import %s.application.port.in.Search%sQuery;
                import %s.application.port.in.Search%sUseCase;
                import %s.application.port.out.%sRepository;
                import %s.domain.%s;

                @Service
                public class Search%sService implements Search%sUseCase {

                    private final %sRepository repository;

                    public Search%sService(%sRepository repository) {
                        this.repository = repository;
                    }

                    @Override
                    public List<%s> search(Search%sQuery query) {
                        return repository.search(query);
                    }
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName, exampleName);
    }

    /**
     * Genera una implementacion en memoria del repositorio del ejemplo.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del repositorio
     */
    private static String memoryRepository(String basePackage, String exampleName) {
        return """
                package %s.infrastructure.adapters.out.memory;

                import org.springframework.stereotype.Repository;
                import java.util.ArrayList;
                import java.util.Comparator;
                import java.util.List;
                import java.util.Optional;
                import java.util.UUID;
                import java.util.concurrent.ConcurrentHashMap;
                import %s.application.port.in.Search%sQuery;
                import %s.application.port.out.%sRepository;
                import %s.domain.%s;

                @Repository
                public class InMemory%sRepository implements %sRepository {

                    private final ConcurrentHashMap<UUID, %s> store = new ConcurrentHashMap<>();

                    @Override
                    public %s save(%s entity) {
                        store.put(entity.id(), entity);
                        return entity;
                    }

                    @Override
                    public Optional<%s> findById(UUID id) {
                        return Optional.ofNullable(store.get(id));
                    }

                    @Override
                    public List<%s> search(Search%sQuery query) {
                        String normalizedFilter = query.value() == null ? "" : query.value().trim().toLowerCase();
                        return store.values().stream()
                                .filter(entity -> normalizedFilter.isEmpty()
                                        || entity.value().toLowerCase().contains(normalizedFilter))
                                .sorted(Comparator.comparing(%s::createdAt))
                                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
                    }
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName);
    }

    /**
     * Genera el DTO de entrada para la operacion POST.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del request
     */
    private static String createRequest(String basePackage, String exampleName) {
        return """
                package %s.infrastructure.adapters.in.rest.dto;

                import jakarta.validation.constraints.NotBlank;

                public record Create%sRequest(@NotBlank String value) {
                }
                """.formatted(basePackage, exampleName);
    }

    /**
     * Genera el DTO de entrada para la operacion PUT.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del request
     */
    private static String updateRequest(String basePackage, String exampleName) {
        return """
                package %s.infrastructure.adapters.in.rest.dto;

                import jakarta.validation.constraints.NotBlank;

                public record Update%sRequest(@NotBlank String value) {
                }
                """.formatted(basePackage, exampleName);
    }

    /**
     * Genera el DTO de salida que expone la API REST.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del response
     */
    private static String responseDto(String basePackage, String exampleName) {
        return """
                package %s.infrastructure.adapters.in.rest.dto;

                import java.time.Instant;
                import java.util.UUID;
                import %s.domain.%s;

                public record %sResponse(UUID id, String value, Instant createdAt, Instant updatedAt) {

                    public static %sResponse fromDomain(%s entity) {
                        return new %sResponse(entity.id(), entity.value(), entity.createdAt(), entity.updatedAt());
                    }
                }
                """.formatted(basePackage, basePackage, exampleName, exampleName, exampleName, exampleName, exampleName);
    }

    /**
     * Genera el controlador REST con las operaciones CRUD basicas.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @param route segmento principal de la URL
     * @return contenido textual del controlador
     */
    private static String restController(String basePackage, String exampleName, String route) {
        return "package " + basePackage + ".infrastructure.adapters.in.rest;\n\n"
                + "import jakarta.validation.Valid;\n"
                + "import org.springframework.http.HttpStatus;\n"
                + "import org.springframework.web.bind.annotation.GetMapping;\n"
                + "import org.springframework.web.bind.annotation.PathVariable;\n"
                + "import org.springframework.web.bind.annotation.PostMapping;\n"
                + "import org.springframework.web.bind.annotation.PutMapping;\n"
                + "import org.springframework.web.bind.annotation.RequestBody;\n"
                + "import org.springframework.web.bind.annotation.RequestMapping;\n"
                + "import org.springframework.web.bind.annotation.RequestParam;\n"
                + "import org.springframework.web.bind.annotation.ResponseStatus;\n"
                + "import org.springframework.web.bind.annotation.RestController;\n"
                + "import org.springframework.web.server.ResponseStatusException;\n"
                + "import java.util.List;\n"
                + "import java.util.UUID;\n"
                + "import " + basePackage + ".application.port.in.Create" + exampleName + "Command;\n"
                + "import " + basePackage + ".application.port.in.Create" + exampleName + "UseCase;\n"
                + "import " + basePackage + ".application.port.in.Search" + exampleName + "Query;\n"
                + "import " + basePackage + ".application.port.in.Search" + exampleName + "UseCase;\n"
                + "import " + basePackage + ".application.port.in.Get" + exampleName + "ByIdUseCase;\n"
                + "import " + basePackage + ".application.port.in.Update" + exampleName + "Command;\n"
                + "import " + basePackage + ".application.port.in.Update" + exampleName + "UseCase;\n"
                + "import " + basePackage + ".domain." + exampleName + ";\n"
                + "import " + basePackage + ".infrastructure.adapters.in.rest.dto.Create" + exampleName + "Request;\n"
                + "import " + basePackage + ".infrastructure.adapters.in.rest.dto." + exampleName + "Response;\n"
                + "import " + basePackage + ".infrastructure.adapters.in.rest.dto.Update" + exampleName + "Request;\n\n"
                + "@RestController\n"
                + "@RequestMapping(\"/api/v1/" + route + "\")\n"
                + "public class " + exampleName + "Controller {\n\n"
                + "    private final Create" + exampleName + "UseCase createUseCase;\n"
                + "    private final Update" + exampleName + "UseCase updateUseCase;\n"
                + "    private final Get" + exampleName + "ByIdUseCase getByIdUseCase;\n"
                + "    private final Search" + exampleName + "UseCase searchUseCase;\n\n"
                + "    public " + exampleName + "Controller(\n"
                + "            Create" + exampleName + "UseCase createUseCase,\n"
                + "            Update" + exampleName + "UseCase updateUseCase,\n"
                + "            Get" + exampleName + "ByIdUseCase getByIdUseCase,\n"
                + "            Search" + exampleName + "UseCase searchUseCase\n"
                + "    ) {\n"
                + "        this.createUseCase = createUseCase;\n"
                + "        this.updateUseCase = updateUseCase;\n"
                + "        this.getByIdUseCase = getByIdUseCase;\n"
                + "        this.searchUseCase = searchUseCase;\n"
                + "    }\n\n"
                + "    @PostMapping\n"
                + "    @ResponseStatus(HttpStatus.CREATED)\n"
                + "    public " + exampleName + "Response create(@Valid @RequestBody Create" + exampleName + "Request request) {\n"
                + "        " + exampleName + " created = createUseCase.create(new Create" + exampleName + "Command(request.value()));\n"
                + "        return " + exampleName + "Response.fromDomain(created);\n"
                + "    }\n\n"
                + "    @PutMapping(\"/{id}\")\n"
                + "    public " + exampleName + "Response update(@PathVariable UUID id, @Valid @RequestBody Update" + exampleName + "Request request) {\n"
                + "        try {\n"
                + "            " + exampleName + " updated = updateUseCase.update(new Update" + exampleName + "Command(id, request.value()));\n"
                + "            return " + exampleName + "Response.fromDomain(updated);\n"
                + "        } catch (IllegalArgumentException exception) {\n"
                + "            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);\n"
                + "        } catch (java.util.NoSuchElementException exception) {\n"
                + "            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);\n"
                + "        }\n"
                + "    }\n\n"
                + "    @GetMapping(\"/{id}\")\n"
                + "    public " + exampleName + "Response getById(@PathVariable UUID id) {\n"
                + "        return getByIdUseCase.getById(id)\n"
                + "                .map(" + exampleName + "Response::fromDomain)\n"
                + "                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, \"" + exampleName + " not found\"));\n"
                + "    }\n\n"
                + "    @GetMapping\n"
                + "    public List<" + exampleName + "Response> find(@RequestParam(required = false) String value) {\n"
                + "        return searchUseCase.search(new Search" + exampleName + "Query(value)).stream()\n"
                + "                .map(" + exampleName + "Response::fromDomain)\n"
                + "                .toList();\n"
                + "    }\n"
                + "}\n";
    }

    /**
     * Genera la clase principal de Spring Boot del proyecto scaffold.
     *
     * @param basePackage package raiz
     * @param projectClassName nombre de la clase Application
     * @return contenido textual de la clase principal
     */
    private static String appMain(String basePackage, String projectClassName) {
        return """
                package %s.bootstrap;

                import org.springframework.boot.SpringApplication;
                import org.springframework.boot.autoconfigure.SpringBootApplication;

                @SpringBootApplication(scanBasePackages = "%s")
                public class %sApplication {

                    public static void main(String[] args) {
                        SpringApplication.run(%sApplication.class, args);
                    }
                }
                """.formatted(basePackage, basePackage, projectClassName, projectClassName);
    }

    /**
     * Genera el test basico de arranque del contexto Spring.
     *
     * @param basePackage package raiz
     * @param projectClassName nombre de la clase Application
     * @return contenido textual del test
     */
    private static String applicationContextTest(String basePackage, String projectClassName) {
        return """
                package %s.bootstrap;

                import org.junit.jupiter.api.Test;
                import org.springframework.boot.test.context.SpringBootTest;

                @SpringBootTest(classes = %sApplication.class)
                class %sApplicationTests {

                    @Test
                    void contextLoads() {
                    }
                }
                """.formatted(basePackage, projectClassName, projectClassName);
    }

    /**
     * Genera un test de aplicacion para verificar create, update y search.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @return contenido textual del test
     */
    private static String applicationServiceTest(String basePackage, String exampleName) {
        return """
                package %s.application.service;

                import org.junit.jupiter.api.Test;
                import java.util.List;
                import static org.assertj.core.api.Assertions.assertThat;
                import %s.application.port.in.Create%sCommand;
                import %s.application.port.in.Search%sQuery;
                import %s.application.port.in.Update%sCommand;
                import %s.infrastructure.adapters.out.memory.InMemory%sRepository;
                import %s.domain.%s;

                class CreateAndUpdate%sServiceTest {

                    @Test
                    void shouldCreateUpdateAndFilterEntities() {
                        InMemory%sRepository repository = new InMemory%sRepository();
                        Create%sService createService = new Create%sService(repository);
                        Update%sService updateService = new Update%sService(repository);
                        Get%sByIdService getByIdService = new Get%sByIdService(repository);
                        Search%sService searchService = new Search%sService(repository);

                        %s created = createService.create(new Create%sCommand("Hola"));
                        %s updated = updateService.update(new Update%sCommand(created.id(), "Hola Mundo"));
                        List<%s> filtered = searchService.search(new Search%sQuery("mundo"));

                        assertThat(getByIdService.getById(created.id())).contains(updated);
                        assertThat(filtered).containsExactly(updated);
                        assertThat(updated.updatedAt()).isAfterOrEqualTo(updated.createdAt());
                    }
                }
                """.formatted(
                basePackage,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                basePackage, exampleName,
                exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName,
                exampleName,
                exampleName, exampleName,
                exampleName, exampleName,
                exampleName, exampleName);
    }

    /**
     * Genera un test HTTP que recorre el flujo CRUD del controlador.
     *
     * @param basePackage package raiz
     * @param exampleName nombre de la entidad
     * @param projectClassName nombre de la clase Application
     * @param route segmento principal de la URL
     * @return contenido textual del test
     */
    private static String controllerTest(String basePackage, String rootBasePackage, String exampleName, String projectClassName, String route) {
        return """
                package %s.infrastructure.adapters.in.rest;

                import com.fasterxml.jackson.databind.JsonNode;
                import com.fasterxml.jackson.databind.ObjectMapper;
                import org.junit.jupiter.api.Test;
                import org.springframework.beans.factory.annotation.Autowired;
                import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
                import org.springframework.boot.test.context.SpringBootTest;
                import org.springframework.http.MediaType;
                import org.springframework.test.web.servlet.MockMvc;
                import %s.bootstrap.%sApplication;

                import static org.assertj.core.api.Assertions.assertThat;
                import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
                import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
                import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
                import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
                import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

                @SpringBootTest(classes = %sApplication.class)
                @AutoConfigureMockMvc
                class %sControllerTest {

                    @Autowired
                    private MockMvc mockMvc;

                    @Autowired
                    private ObjectMapper objectMapper;

                    @Test
                    void shouldExecuteCrudFlow() throws Exception {
                        String createResponse = mockMvc.perform(post("/api/v1/%s")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\\"value\\":\\"Hola\\"}"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.value").value("Hola"))
                                .andReturn()
                                .getResponse()
                                .getContentAsString();

                        JsonNode createdJson = objectMapper.readTree(createResponse);
                        String id = createdJson.get("id").asText();

                        mockMvc.perform(get("/api/v1/%s/{id}", id))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(id))
                                .andExpect(jsonPath("$.value").value("Hola"));

                        mockMvc.perform(get("/api/v1/%s").param("value", "hol"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].id").value(id));

                        String updateResponse = mockMvc.perform(put("/api/v1/%s/{id}", id)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\\"value\\":\\"Hola Mundo\\"}"))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.value").value("Hola Mundo"))
                                .andReturn()
                                .getResponse()
                                .getContentAsString();

                        JsonNode updatedJson = objectMapper.readTree(updateResponse);
                        assertThat(updatedJson.get("updatedAt").asText()).isNotBlank();
                    }

                    @Test
                    void shouldRejectBlankValueOnCreate() throws Exception {
                        mockMvc.perform(post("/api/v1/%s")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content("{\\"value\\":\\"\\"}"))
                                .andExpect(status().isBadRequest());
                    }

                    @Test
                    void shouldReturnNotFoundForMissingId() throws Exception {
                        mockMvc.perform(get("/api/v1/%s/{id}", "6f4f0699-b65b-4f17-a4bf-111111111111"))
                                .andExpect(status().isNotFound());
                    }
                }
                """.formatted(basePackage, rootBasePackage, projectClassName, projectClassName, exampleName, route, route, route, route, route, route);
    }
}
