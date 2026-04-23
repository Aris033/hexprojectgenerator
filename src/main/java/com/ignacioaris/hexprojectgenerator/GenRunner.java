package com.ignacioaris.hexprojectgenerator;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class GenRunner implements CommandLineRunner {

    private static final Pattern GROUP_ID_PATTERN = Pattern.compile("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+");
    private static final Pattern ARTIFACT_ID_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    private final HexScaffoldService generator;

    /**
     * Crea el runner con el servicio encargado de generar el scaffold.
     *
     * @param generator servicio principal de generacion
     */
    public GenRunner(HexScaffoldService generator) {
        this.generator = generator;
    }

    /**
     * Procesa los argumentos de entrada y lanza la generacion del proyecto.
     *
     * @param args argumentos de linea de comandos
     * @throws Exception si falla la generacion
     */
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

    /**
     * Normaliza y valida los argumentos de entrada antes de construir la peticion.
     *
     * @param cli mapa de argumentos parseados
     * @return peticion lista para el generador
     */
    private static GeneratorRequest normalize(Map<String, String> cli) {
        String project = required(cli, "project", "p", "El parametro --project es obligatorio.");
        String groupId = cli.getOrDefault("groupId", cli.getOrDefault("g", "com.example")).trim();
        String artifactId = cli.getOrDefault("artifactId", cli.getOrDefault("a", ""));
        String output = cli.getOrDefault("output", cli.getOrDefault("o", "")).trim();
        List<String> exampleNames = parseExampleNames(cli);

        project = normalizeProjectName(project);
        groupId = normalizeGroupId(groupId);
        artifactId = artifactId.isBlank() ? toKebab(project) : toKebab(artifactId);
        validateArtifactId(artifactId);
        Path outputDirectory = output.isBlank()
                ? Paths.get("target", "generated-sources", "hex")
                : Paths.get(output);

        return new GeneratorRequest(project, groupId, artifactId, exampleNames, outputDirectory);
    }

    /**
     * Obtiene un parametro obligatorio aceptando tambien su alias corto.
     *
     * @param cli mapa de argumentos parseados
     * @param key nombre largo del parametro
     * @param alias alias corto del parametro
     * @param message mensaje de error si falta
     * @return valor del parametro requerido
     */
    private static String required(Map<String, String> cli, String key, String alias, String message) {
        String value = cli.getOrDefault(key, cli.getOrDefault(alias, "")).trim();
        if (value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    /**
     * Convierte la entrada de examples en una lista normalizada de nombres de entidad.
     *
     * @param cli mapa de argumentos parseados
     * @return lista de entidades a generar
     */
    private static List<String> parseExampleNames(Map<String, String> cli) {
        String rawExamples = cli.getOrDefault("example", cli.getOrDefault("e", "Example")).trim();
        List<String> examples = new ArrayList<>();
        for (String item : rawExamples.split(",")) {
            String normalized = upperCamel(item.trim());
            if (!normalized.isBlank()) {
                examples.add(normalized);
            }
        }
        if (examples.isEmpty()) {
            examples.add("Example");
        }
        return examples;
    }

    /**
     * Limpia el nombre del proyecto y verifica que no este vacio.
     *
     * @param value nombre recibido
     * @return nombre listo para usarse
     */
    private static String normalizeProjectName(String value) {
        String trimmed = value.trim();
        if (trimmed.isBlank()) {
            throw new IllegalArgumentException("El nombre del proyecto no puede estar vacio.");
        }
        return trimmed;
    }

    /**
     * Valida y normaliza el groupId a formato Maven.
     *
     * @param value groupId recibido
     * @return groupId normalizado
     */
    private static String normalizeGroupId(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!GROUP_ID_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("El groupId debe parecerse a 'com.ejemplo.app'.");
        }
        return normalized;
    }

    /**
     * Comprueba que el artifactId use kebab-case.
     *
     * @param value artifactId a validar
     */
    private static void validateArtifactId(String value) {
        if (!ARTIFACT_ID_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("El artifactId debe estar en kebab-case, por ejemplo 'creator-service'.");
        }
    }

    /**
     * Indica si la ruta generada queda dentro de la carpeta target.
     *
     * @param outDir ruta final del scaffold
     * @return true si la salida esta bajo target
     */
    private static boolean isInsideTarget(Path outDir) {
        Path normalized = outDir.normalize();
        return normalized.toString().contains("target");
    }

    /**
     * Muestra un resumen de uso cuando faltan argumentos.
     */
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

    /**
     * Convierte los argumentos estilo --clave=valor en un mapa simple.
     *
     * @param args argumentos recibidos por la JVM
     * @return mapa de argumentos parseados
     */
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

    /**
     * Construye los argumentos a partir del preset local.
     *
     * @return mapa de argumentos simulados desde configuracion local
     */
    private static Map<String, String> presetArgs() {
        Map<String, String> out = new LinkedHashMap<>();
        putIfPresent(out, "project", LocalGeneratorPreset.PROJECT);
        putIfPresent(out, "groupId", LocalGeneratorPreset.GROUP_ID);
        putIfPresent(out, "artifactId", LocalGeneratorPreset.ARTIFACT_ID);
        putIfPresent(out, "example", presetExamples());
        putIfPresent(out, "output", LocalGeneratorPreset.OUTPUT_DIR);
        return out;
    }

    /**
     * Agrupa todos los campos EXAMPLE_n definidos en el preset local.
     *
     * @return lista separada por comas con los ejemplos activos
     */
    private static String presetExamples() {
        List<Field> exampleFields = new ArrayList<>();
        for (Field field : LocalGeneratorPreset.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            if (!field.getName().matches("EXAMPLE_\\d+")) {
                continue;
            }
            exampleFields.add(field);
        }

        exampleFields.sort(Comparator.comparingInt(field ->
                Integer.parseInt(field.getName().substring("EXAMPLE_".length()))));

        List<String> examples = new ArrayList<>();
        for (Field field : exampleFields) {
            try {
                Object value = field.get(null);
                if (value instanceof String text && !text.isBlank()) {
                    examples.add(text.trim());
                }
            } catch (IllegalAccessException exception) {
                throw new IllegalStateException("No se pudo leer " + field.getName(), exception);
            }
        }
        if (examples.isEmpty()) {
            examples.add("Example");
        }
        return String.join(",", examples);
    }

    /**
     * Inserta un valor en el mapa solo si tiene contenido util.
     *
     * @param out mapa destino
     * @param key clave a insertar
     * @param value valor potencial
     */
    private static void putIfPresent(Map<String, String> out, String key, String value) {
        if (value != null && !value.isBlank()) {
            out.put(key, value.trim());
        }
    }

    /**
     * Convierte un texto arbitrario a kebab-case.
     *
     * @param s texto original
     * @return texto en kebab-case
     */
    static String toKebab(String s) {
        String spaced = s
                .replaceAll("([a-z0-9])([A-Z])", "$1-$2")
                .replaceAll("([A-Z]+)([A-Z][a-z])", "$1-$2");
        String normalized = spaced.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("-+", "-");
        return normalized.replaceAll("^-|-$", "");
    }

    /**
     * Convierte un texto arbitrario a UpperCamelCase.
     *
     * @param s texto original
     * @return texto normalizado como identificador Java
     */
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
