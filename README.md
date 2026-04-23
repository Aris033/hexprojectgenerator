# hex project generator

Mini generador de proyectos Java + Spring Boot con arquitectura hexagonal. Genera un scaffold listo para arrancar con caso de uso, DTOs REST, tests y archivos base de proyecto.

---

## Requisitos

- Java 21
- Maven 3.6.3+

---

## Uso sencillo

Edita [LocalGeneratorPreset.java](C:\Users\Ignacio\IdeaProjects\hexprojectgenerator\src\main\java\com\ignacioaris\hexprojectgenerator\LocalGeneratorPreset.java) y luego ejecuta:

```powershell
.\mvnw.cmd spring-boot:run
```

Valores configurables:

```java
public static final boolean ENABLED = true;
public static final String PROJECT = "DemoHex";
public static final String GROUP_ID = "com.ignacio.demo";
public static final String ARTIFACT_ID = "";
public static final String EXAMPLE = "Greeting";
public static final String OUTPUT_DIR = "target/generated-sources/hex";
```

Si `ARTIFACT_ID` está vacío, se deriva desde `PROJECT`.

---

## Uso por Maven con argumentos

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--project=CreatorService --groupId=com.influtrack --example=Greeting --output=C:\Users\Ignacio\IdeaProjects"
```

También puedes empaquetar y ejecutar el JAR:

```powershell
.\mvnw.cmd -q -DskipTests clean package
java -jar .\target\hexprojectgenerator-0.0.1-SNAPSHOT.jar --project=CreatorService --groupId=com.influtrack --example=Greeting --output=C:\Users\Ignacio\IdeaProjects
```

---

## Parámetros

- `--project`: obligatorio.
- `--groupId`: opcional, por defecto `com.example`.
- `--artifactId`: opcional; si no se indica, se deriva en kebab-case.
- `--example`: opcional, por defecto `Example`.
- `--output`: opcional; carpeta base de salida. Si no se indica, usa `target/generated-sources/hex`.

---

## Qué genera

- `domain` con entidad de ejemplo.
- `application` con comando, puerto de entrada, puerto de salida y servicio.
- `infrastructure` con controlador REST, DTOs y repositorio en memoria.
- `bootstrap` con la clase principal de Spring Boot.
- Tests de contexto, aplicación y controlador.
- `.editorconfig`, `Dockerfile`, `README.md`, `pom.xml` y `application.yml`.

El endpoint generado ahora es de este estilo:

```http
POST /api/v1/greeting
Content-Type: application/json

{
  "value": "Hola"
}
```

---

## Mejoras incluidas

- Preserva mejor nombres tipo `DemoHex` o `CreatorService`.
- Usa rutas REST en kebab-case.
- Genera DTOs para no exponer dominio directamente.
- Valida mejor `groupId`, `artifactId` y entradas básicas.
- Permite sacar el proyecto directamente fuera de `target`.

