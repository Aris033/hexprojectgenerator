package com.ignacioaris.hexprojectgenerator;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class GenRunner implements CommandLineRunner {

    private static final Pattern GROUP_ID_PATTERN = Pattern.compile("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+");
    private static final Pattern ARTIFACT_ID_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    private final HexScaffoldService generator;

    public GenRunner(HexScaffoldService generator) {
        this.generator = generator;
    }

    @Override
    public void run(String... args) throws Exception {
        Map<String, String> cli = parseArgs(args);

        if (cli.isEmpty() && LocalGeneratorPreset.ENABLED) {
            cli = presetArgs();
            System.out.println("Usando configuracion local de LocalGeneratorPreset.");
        }

        if (cli.isEmpty()) {
            printUsage();
            return;
        }

        GeneratorRequest request = normalize(cli);
        Path outDir = generator.generate(request);

        System.out.println("\nProyecto hexagonal generado en: " + outDir.toAbsolutePath());
        if (isInsideTarget(outDir)) {
            System.out.println("Copia esa carpeta fuera de 'target' o usa --output para generarlo directamente en tu workspace.");
        }
        System.out.println();
    }

    private static GeneratorRequest normalize(Map<String, String> cli) {
        String project = required(cli, "project", "p", "El parametro --project es obligatorio.");
        String groupId = cli.getOrDefault("groupId", cli.getOrDefault("g", "com.example")).trim();
        String artifactId = cli.getOrDefault("artifactId", cli.getOrDefault("a", ""));
        String example = cli.getOrDefault("example", cli.getOrDefault("e", "Example")).trim();
        String output = cli.getOrDefault("output", cli.getOrDefault("o", "")).trim();

        project = normalizeProjectName(project);
        groupId = normalizeGroupId(groupId);
        artifactId = artifactId.isBlank() ? toKebab(project) : toKebab(artifactId);
        validateArtifactId(artifactId);
        example = upperCamel(example);
        Path outputDirectory = output.isBlank()
                ? Paths.get("target", "generated-sources", "hex")
                : Paths.get(output);

        return new GeneratorRequest(project, groupId, artifactId, example, outputDirectory);
    }

    private static String required(Map<String, String> cli, String key, String alias, String message) {
        String value = cli.getOrDefault(key, cli.getOrDefault(alias, "")).trim();
        if (value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static String normalizeProjectName(String value) {
        String trimmed = value.trim();
        if (trimmed.isBlank()) {
            throw new IllegalArgumentException("El nombre del proyecto no puede estar vacio.");
        }
        return trimmed;
    }

    private static String normalizeGroupId(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!GROUP_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("El groupId debe parecerse a 'com.ejemplo.app'.");
        }
        return normalized;
    }

    private static void validateArtifactId(String value) {
        if (!ARTIFACT_ID_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("El artifactId debe estar en kebab-case, por ejemplo 'creator-service'.");
        }
    }

    private static boolean isInsideTarget(Path outDir) {
        Path normalized = outDir.normalize();
        return normalized.toString().contains("target");
    }

    private static void printUsage() {
        System.out.println("""
                Uso:
                  java -jar hexprojectgenerator-<ver>.jar --project=Nombre [--groupId=com.ejemplo] [--artifactId=nombre-kebab] [--example=Clase] [--output=ruta]

                Ejemplos:
                  java -jar target/hexprojectgenerator-0.0.1-SNAPSHOT.jar \\
                    --project=CreatorService --groupId=com.influtrack --example=Greeting

                  mvn spring-boot:run "-Dspring-boot.run.arguments=--project=CreatorService --groupId=com.influtrack --output=C:\\\\Users\\\\Ignacio\\\\IdeaProjects"
                """);
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String a : args) {
            if (!a.startsWith("--")) {
                continue;
            }
            String kv = a.substring(2);
            int eq = kv.indexOf('=');
            if (eq > 0) {
                out.put(kv.substring(0, eq).trim(), kv.substring(eq + 1).trim());
            } else {
                out.put(kv.trim(), "true");
            }
        }
        return out;
    }

    private static Map<String, String> presetArgs() {
        Map<String, String> out = new LinkedHashMap<>();
        putIfPresent(out, "project", LocalGeneratorPreset.PROJECT);
        putIfPresent(out, "groupId", LocalGeneratorPreset.GROUP_ID);
        putIfPresent(out, "artifactId", LocalGeneratorPreset.ARTIFACT_ID);
        putIfPresent(out, "example", LocalGeneratorPreset.EXAMPLE);
        putIfPresent(out, "output", LocalGeneratorPreset.OUTPUT_DIR);
        return out;
    }

    private static void putIfPresent(Map<String, String> out, String key, String value) {
        if (value != null && !value.isBlank()) {
            out.put(key, value.trim());
        }
    }

    static String toKebab(String s) {
        String spaced = s
                .replaceAll("([a-z0-9])([A-Z])", "$1-$2")
                .replaceAll("([A-Z]+)([A-Z][a-z])", "$1-$2");
        String normalized = spaced.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("-+", "-");
        return normalized.replaceAll("^-|-$", "");
    }

    static String upperCamel(String s) {
        String trimmed = s.trim();
        if (trimmed.isBlank()) {
            return "Example";
        }
        if (trimmed.matches("[A-Z][A-Za-z0-9]*")) {
            return trimmed;
        }

        String[] parts = trimmed.split("[^A-Za-z0-9]+");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }

        String value = builder.isEmpty() ? "Example" : builder.toString();
        if (!Character.isJavaIdentifierStart(value.charAt(0))) {
            value = "X" + value;
        }
        return value;
    }
}
