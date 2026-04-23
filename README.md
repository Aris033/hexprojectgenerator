# hex project generator

Mini generador de proyectos **Java + Spring Boot** con **arquitectura hexagonal** (puertos y adaptadores). Genera un esqueleto listo para arrancar con un endpoint y una clase de ejemplo.

---

## 🚀 Requisitos

* **Java 21** (`java -version`)
* **Maven 3.6.3+** (`mvn -v`)

---

## 🧭 Uso

### Opción 0) Editar una clase y arrancar

Edita esta clase:

`src/main/java/com/ignacioaris/hexprojectgenerator/LocalGeneratorPreset.java`

Y después ejecuta:

```powershell
mvn spring-boot:run
```

Ejemplo de configuración:

```java
public static final boolean ENABLED = true;
public static final String PROJECT = "DemoHex";
public static final String GROUP_ID = "com.ignacio.demo";
public static final String ARTIFACT_ID = "";
public static final String EXAMPLE = "Greeting";
```

Si `ARTIFACT_ID` está vacío, se deriva automáticamente desde `PROJECT`.

### Opción A) Ejecutando el JAR

```powershell
mvn -q -DskipTests clean package
java -jar .\target\hexprojectgenerator-0.0.1-SNAPSHOT.jar --project=CreatorService --groupId=com.influtrack --example=Greeting
```

### Opción B) Ejecutándolo desde Maven (Spring Boot)

```powershell
mvn -q spring-boot:run -Dspring-boot.run.arguments="--project=CreatorService --groupId=com.influtrack --example=Greeting"
```

> **PowerShell**: pasa los argumentos en una sola cadena entre comillas después de `-Dspring-boot.run.arguments`.

---

## 🔧 Parámetros

Los argumentos se pasan en formato `--clave=valor`.

| Parámetro      | Alias | Requerido | Por defecto                               | Descripción                                                                                                                |
| -------------- | ----: | :-------: | ----------------------------------------- | -------------------------------------------------------------------------------------------------------------------------- |
| `--project`    |  `-p` |     ✅     | —                                         | Nombre del proyecto base. Se usa para el *display name* y como input para derivar el `artifactId` si no se pasa explícito. |
| `--groupId`    |  `-g` |     ❌     | `com.example`                             | GroupId Maven y base del package generado.                                                                                 |
| `--artifactId` |  `-a` |     ❌     | derivado de `--project` en **kebab-case** | Nombre del artefacto/carpeta generada.                                                                                     |
| `--example`    |  `-e` |     ❌     | `Example`                                 | Nombre (UpperCamelCase) de la **entidad de ejemplo** y del caso de uso (`Create<Example>`).                                |

**Ejemplos válidos**

```bash
--project=CreatorService --groupId=com.influtrack --example=Greeting
--project=Metrics API --groupId=io.github.aris033 --artifactId=metrics-api --example=Metric
```

---

## 📦 Carpeta de salida

Se genera dentro del propio build para facilitar *copy/paste*:

```
./target/generated-sources/hex/<artifactId>/
```

Copia esta carpeta fuera de `target/` (por ejemplo, a tu workspace) para convertirla en un repo independiente.

---

## 🧱 Estructura generada (arquitectura hexagonal)

> Ejemplo con `groupId=com.influtrack`, `artifactId=creator-service`, `example=Greeting`.

```
creator-service/
├─ pom.xml
├─ README.md
├─ src/
│  ├─ main/
│  │  ├─ java/com/influtrack/creator/
│  │  │  ├─ domain/
│  │  │  │  └─ Greeting.java                # Entidad de dominio (record)
│  │  │  ├─ application/
│  │  │  │  ├─ port/
│  │  │  │  │  ├─ in/CreateGreetingUseCase.java
│  │  │  │  │  └─ out/GreetingRepository.java
│  │  │  │  └─ service/CreateGreetingService.java
│  │  │  └─ infrastructure/
│  │  │     ├─ adapters/
│  │  │     │  ├─ in/rest/GreetingController.java   # Entrada (REST)
│  │  │     │  └─ out/memory/InMemoryGreetingRepository.java # Salida (persistencia)
│  │  │     └─ ...
│  │  └─ resources/
│  │     └─ application.yml
│  └─ test/java/com/influtrack/creator/SmokeTest.java
└─ .gitignore
```

### Capas

* **domain/**: entidades y reglas de negocio puras.
* **application/**: casos de uso y **puertos** (`port/in`, `port/out`).
* **infrastructure/**: adaptadores a tecnología (REST, persistencia, etc.).
* **bootstrap**: clase `…Application` de Spring Boot.

---

## 🌐 Endpoint de ejemplo

Se genera un controlador REST de ejemplo:

```
GET /api/v1/<example-lower>/create?value=Hola
```

Con `example=Greeting`:

```
GET /api/v1/greeting/create?value=Hola
```

Respuesta: JSON con el valor y la fecha de creación.

---

## 📝 README del proyecto generado

Cada proyecto generado incluye su propio `README.md` con instrucciones para ejecutarlo:

```bash
cd <artifactId>
mvn spring-boot:run
# En otra terminal:
curl "http://localhost:8080/api/v1/<example>/create?value=Hola"
```

---

## 🧩 Convenciones de nombres

* `artifactId` por defecto se deriva de `--project` en **kebab-case** (p. ej., `Creator Service` → `creator-service`).
* `package base` = `<groupId>.<artifactId-en-puntos>` (ej., `com.influtrack.creator`).
* `example` debe ir en **UpperCamelCase** (ej., `Greeting`, `Metric`).

---

## ❗ Problemas comunes

* **PowerShell**: error "Falta una expresión después del operador unario '--'" → ejecuta el **JAR** con `java -jar ... --project=...` o usa `-Dspring-boot.run.arguments="..."`.
* **Compilación con Java 17**: si ves `release version 21 not supported`, ajusta `JAVA_HOME` y `PATH` para que Maven use JDK 21 (`mvn -v`).

---

## 🗺️ Roadmap (ideas)

* ZIP opcional del esqueleto en `target/<artifactId>.zip`.
* Adaptador de persistencia JPA opcional (perfil dev/memory vs prod/jpa).
* Esqueletos multi-módulo (domain/application/infrastructure/app).

---

## 📄 Licencia

MIT (o la que prefieras).
