package com.ignacioaris.hexprojectgenerator;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class GenRunner implements CommandLineRunner {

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

        // Reglas de entrada
        String project = cli.getOrDefault("project", cli.getOrDefault("p", null));
        if (project == null || project.isBlank()) {
            printUsage();
            return;
        }
        String groupId = cli.getOrDefault("groupId", cli.getOrDefault("g", "com.example"));
        String artifactId = cli.getOrDefault("artifactId", cli.getOrDefault("a", null));
        String example = cli.getOrDefault("example", cli.getOrDefault("e", "Example"));

        // Normaliza por si pasan raros
        project   = project.trim();
        groupId   = groupId.trim();
        example   = upperCamel(example.trim());
        // artifactId por defecto derivado del nombre del proyecto
        if (artifactId == null || artifactId.isBlank()) {
            artifactId = toKebab(project);
        }

        var outDir = generator.generate(project, groupId, artifactId, example);
        System.out.println("\n Proyecto hexagonal generado en: " + outDir.toAbsolutePath());
        System.out.println("   Copia esa carpeta fuera de 'target' para trabajarla como repo independiente.\n");
    }

    private static void printUsage() {
        System.out.println("""
                Uso:
                  java -jar hexprojectgenerator-<ver>.jar --project=Nombre [--groupId=com.ejemplo] [--artifactId=nombre-kebab] [--example=Clase]
                
                Ejemplo:
                  java -jar target/hexprojectgenerator-0.0.1-SNAPSHOT.jar \\
                    --project=CreatorService --groupId=com.influtrack --example=Greeting
                """);
    }

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String a : args) {
            if (a.startsWith("--")) {
                String kv = a.substring(2);
                int eq = kv.indexOf('=');
                if (eq > 0) {
                    out.put(kv.substring(0, eq).trim(), kv.substring(eq + 1).trim());
                } else {
                    out.put(kv.trim(), "true");
                }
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
        return out;
    }

    private static void putIfPresent(Map<String, String> out, String key, String value) {
        if (value != null && !value.isBlank()) {
            out.put(key, value.trim());
        }
    }

    static String toKebab(String s) {
        String r = s.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("-+", "-");
        return r.replaceAll("^-|-$", "");
    }

    static String upperCamel(String s) {
        String[] parts = s.split("[^A-Za-z0-9]+");
        StringBuilder b = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            b.append(Character.toUpperCase(p.charAt(0)))
                    .append(p.substring(1).toLowerCase(Locale.ROOT));
        }
        String r = b.isEmpty() ? "Example" : b.toString();
        if (!Character.isJavaIdentifierStart(r.charAt(0))) r = "X" + r;
        return r;
    }
}
