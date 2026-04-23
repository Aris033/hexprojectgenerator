package com.ignacioaris.hexprojectgenerator;

/**
 * Configuracion local para lanzar el generador sin argumentos por consola.
 * Edita estos valores y ejecuta `mvn spring-boot:run`.
 */
public final class LocalGeneratorPreset {

    public static final boolean ENABLED = true;

    public static final String PROJECT = "DemoHexProject";
    public static final String GROUP_ID = "com.ignacio.demo";
    public static final String ARTIFACT_ID = "";
    public static final String EXAMPLE = "People";
    public static final String OUTPUT_DIR = "target/generated-sources/hex";

    private LocalGeneratorPreset() {
    }
}
