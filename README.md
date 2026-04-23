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
public static final String PROJECT = "DemoHexProject";
public static final String GROUP_ID = "com.ignacio.demo";
public static final String ARTIFACT_ID = "";
public static final String EXAMPLE_1 = "User";
public static final String STRUCTURE_1 = "name:String,email:String,age:Integer,birthDate:LocalDate";
public static final String EXAMPLE_2 = "Order";
public static final String STRUCTURE_2 = "code:String,total:BigDecimal,paid:Boolean,createdOn:LocalDate";
public static final String PERSISTENCE = "h2";
public static final String OUTPUT_DIR = "target/generated-sources/hex";
```

Las estructuras se definen con formato `campo:Tipo` y puedes aÃ±adir nuevas parejas como `EXAMPLE_3` y `STRUCTURE_3`.
Los tipos soportados en `STRUCTURE_n` son: `String`, `Integer`, `Long`, `Boolean`, `BigDecimal`, `UUID`, `Instant` y `LocalDate`.

Si `ARTIFACT_ID` está vacío, se deriva desde `PROJECT`.
Puedes añadir más ejemplos creando nuevas constantes como `EXAMPLE_3`, `EXAMPLE_4`, etc.

---

## Uso por Maven con argumentos

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--project=CreatorService --groupId=com.influtrack --example=User,Order --output=C:\Users\Ignacio\IdeaProjects"
```

También puedes empaquetar y ejecutar el JAR:

```powershell
.\mvnw.cmd -q -DskipTests clean package
java -jar .\target\hexprojectgenerator-0.0.1-SNAPSHOT.jar --project=CreatorService --groupId=com.influtrack --example=User,Order --output=C:\Users\Ignacio\IdeaProjects
```

---

## Parámetros

- `--project`: obligatorio.
- `--groupId`: opcional, por defecto `com.example`.
- `--artifactId`: opcional; si no se indica, se deriva en kebab-case.
- `--example`: opcional; acepta uno o varios nombres separados por comas, por ejemplo `User,Order`.
- `--persistence`: opcional; admite `memory` o `h2`. Por defecto usa `memory`.
- `--output`: opcional; carpeta base de salida. Si no se indica, usa `target/generated-sources/hex`.

---

## Qué genera

- `domain` con una entidad por cada example.
- `application` con comandos, puertos de entrada, puertos de salida y servicios por cada example.
- `infrastructure` con controladores REST, DTOs y adaptadores de salida en memoria o JPA/H2.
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
