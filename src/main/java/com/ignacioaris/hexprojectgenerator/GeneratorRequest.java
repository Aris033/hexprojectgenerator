package com.ignacioaris.hexprojectgenerator;

import java.nio.file.Path;

public record GeneratorRequest(
        String projectName,
        String groupId,
        String artifactId,
        String exampleName,
        Path outputDirectory
) {
}
