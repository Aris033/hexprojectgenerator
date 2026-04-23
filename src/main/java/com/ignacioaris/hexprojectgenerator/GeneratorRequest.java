package com.ignacioaris.hexprojectgenerator;

import java.nio.file.Path;

/**
 * Agrupa los datos necesarios para generar un nuevo proyecto.
 *
 * @param projectName nombre visible del proyecto
 * @param groupId groupId Maven base
 * @param artifactId artifactId Maven y carpeta final
 * @param exampleName nombre de la entidad de ejemplo
 * @param outputDirectory carpeta base donde se escribira el scaffold
 */
public record GeneratorRequest(
        String projectName,
        String groupId,
        String artifactId,
        String exampleName,
        Path outputDirectory
) {
}
