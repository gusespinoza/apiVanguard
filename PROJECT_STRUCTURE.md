# Estructura del proyecto wsvanguard

## 1. Identificación

- **Proyecto:** `wsvanguard`
- **Artefacto Maven:** `com.vanguard:wsvanguard:0.0.1-SNAPSHOT`
- **Framework:** Spring Boot 2.7.11
- **Java configurado:** Java 8
- **Puerto HTTP:** `8084`
- **Tipo:** Servicio de integración EDI/CFS con SQL Server, SFTP y rutas FTP locales
- **Aplicación principal:** `com.vanguard.wsvanguard.WsVanguardApplication`

## 2. Resumen funcional

El proyecto recibe y procesa archivos XML de Vanguard/ECUEDI desde SFTP, los convierte a JSON con `org.json`, los persiste en SQL Server y genera respuestas XML CFSMANIFEST:

- estado de contenedor;
- datos de descarga/OutTurn;
- liberación de carga;
- conciliación periódica de contenedores pendientes por BL.

La información se persiste en tablas EDI y se entrega por SFTP. También se crean respaldos locales XML/JSON por fecha y estado de procesamiento.

## 3. Árbol completo del repositorio

```text
wsvanguard/
├── .gitattributes
├── .gitignore
├── .xml
├── HELP.md
├── PROJECT_STRUCTURE.md
├── mvnw
├── mvnw.cmd
├── pom.xml
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
├── .vscode/
│   └── settings.json
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── vanguard/
│   │   │           └── wsvanguard/
│   │   │               ├── WsVanguardApplication.java
│   │   │               ├── config/
│   │   │               │   └── SftpOutboxSchedulerConfiguration.java
│   │   │               ├── controller/
│   │   │               │   └── VanguardController.java
│   │   │               ├── dao/
│   │   │               │   ├── VanguardEdiDao.java
│   │   │               │   └── SftpOutboxDao.java
│   │   │               ├── entity/
│   │   │               │   ├── ArchivosEdiDetalle.java
│   │   │               │   ├── ArchivosEdiItems.java
│   │   │               │   ├── ArchivosEdiVanguard.java
│   │   │               │   ├── CargaLiberada.java
│   │   │               │   ├── ContenedoresIngresados.java
│   │   │               │   ├── DatosCarga.java
│   │   │               │   ├── OutTurnItem.java
│   │   │               │   ├── SftpDeliveryStatus.java
│   │   │               │   └── SftpOutboxMessage.java
│   │   │               ├── service/
│   │   │               │   ├── EdiReconciliationService.java
│   │   │               │   ├── SftpOutboxService.java
│   │   │               │   ├── SftpOutboxRetryScheduler.java
│   │   │               │   └── VanguardService.java
│   │   │               └── util/
│   │   │                   └── Util.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/
│           └── com/
│               └── vanguard/
│                   └── wsvanguard/
│                       ├── WsVanguardApplicationTests.java
│                       └── service/
│                           └── SftpOutboxServiceTest.java
└── target/
    ├── 50_CTFNA1276-MNBU9169778-AGA.PAULAMENARES.pdf
    ├── 96_CANJEMBL(2).pdf
    ├── 207_GiroComprobantePagoTGR(17).pdf
    ├── 391_SMDA.pdf
    ├── 513_PapeletadeImpresindeAforo.pdf
    ├── 607_003346PHDINACEPTADA(1).pdf
    ├── 765_ADCMAEU276739538.pdf
    ├── 771_0520260053986CDA(2).pdf
    ├── 888_0520260007002INM(1).pdf
    ├── SR_ONEU929839-8_20260706163035.xml
    ├── detener_servicios.bat
    ├── levantar_servicios.bat
    ├── wsvanguard-0.0.1-SNAPSHOT.jar
    ├── wsvanguard-0.0.1-SNAPSHOT.jar.original
    ├── classes/
    │   ├── application.properties
    │   └── com/
    │       └── vanguard/
    │           └── wsvanguard/
    │               ├── WsVanguardApplication.class
    │               ├── config/
    │               │   └── SftpOutboxSchedulerConfiguration.class
    │               ├── controller/
    │               │   └── VanguardController.class
    │               ├── dao/
    │               │   ├── VanguardEdiDao.class
    │               │   └── SftpOutboxDao.class
    │               ├── entity/
    │               │   ├── ArchivosEdiDetalle.class
    │               │   ├── ArchivosEdiDetalle$ArchivosEdiDetalleBuilder.class
    │               │   ├── ArchivosEdiItems.class
    │               │   ├── ArchivosEdiItems$ArchivosEdiItemsBuilder.class
    │               │   ├── ArchivosEdiVanguard.class
    │               │   ├── ArchivosEdiVanguard$ArchivosEdiVanguardBuilder.class
    │               │   ├── CargaLiberada.class
    │               │   ├── CargaLiberada$CargaLiberadaBuilder.class
    │               │   ├── ContenedoresIngresados.class
    │               │   ├── ContenedoresIngresados$ContenedoresIngresadosBuilder.class
    │               │   ├── DatosCarga.class
    │               │   ├── DatosCarga$DatosCargaBuilder.class
    │               │   ├── OutTurnItem.class
    │               │   ├── OutTurnItem$OutTurnItemBuilder.class
    │               │   ├── SftpDeliveryStatus.class
    │               │   └── SftpOutboxMessage.class
    │               ├── service/
    │               │   ├── EdiReconciliationService.class
    │               │   ├── SftpOutboxService.class
    │               │   ├── SftpOutboxRetryScheduler.class
    │               │   └── VanguardService.class
    │               └── util/
    │                   ├── Util.class
    │                   ├── Util$1.class
    │                   └── Util$1$1.class
    ├── generated-sources/
    │   └── annotations/
    ├── generated-test-sources/
    │   └── test-annotations/
    ├── maven-archiver/
    │   └── pom.properties
    ├── maven-status/
    │   └── maven-compiler-plugin/
    │       ├── compile/
    │       │   └── default-compile/
    │       │       ├── createdFiles.lst
    │       │       └── inputFiles.lst
    │       └── testCompile/
    │           └── default-testCompile/
    │               ├── createdFiles.lst
    │               └── test-annotations/
    └── test-classes/
        └── com/
            └── vanguard/
                └── wsvanguard/
                    ├── WsVanguardApplicationTests.class
                    └── service/
                        └── SftpOutboxServiceTest.class
```

## 4. Paquetes y responsabilidades

### 4.1 Aplicación

**`WsVanguardApplication`**

- punto de entrada Spring Boot;
- habilita componentes, entidades JPA y repositorios de `com.vanguard.wsvanguard`;
- muestra un mensaje al iniciar.

### 4.2 Controlador REST

**`VanguardController`**

| Método | Ruta | Operación |
|---|---|---|
| `GET` | `/leerEdi?empresa=...` | Descarga y procesa archivos XML desde SFTP |
| `PUT` | `/generarEstadoContenedor?contenedor=...&estadoContenedor=...&empresa=...` | Genera el XML de estado, registra el envío y lo intenta entregar por SFTP |
| `GET` | `/sftp/envios/{id}` | Consulta el estado y último error de un envío SFTP |
| `POST` | `/sftp/envios/{id}/reintentar` | Reinicia un envío que alcanzó el estado `FAILED` |
| `PUT` | `/generarDatosDescarga?empresa=...&contenedor=...` | Genera XML CFSMANIFEST/OutTurn |
| `PUT` | `/generarLiberacionCarga?empresa=...&bl=...` | Genera XML WarehouseRelease |

Todas las operaciones reciben parámetros mediante `@RequestParam`.

### 4.3 Servicios

**`VanguardService`**

Es el componente principal de integración. Sus responsabilidades son:

- consultar procedimientos almacenados;
- mapear `Object[]` a entidades de respuesta;
- construir XML:
  - estado de contenedor;
  - datos de descarga;
  - liberación de carga;
- subir XML a SFTP;
- guardar copias locales por fecha;
- leer archivos XML desde SFTP;
- convertir XML a JSON;
- persistir archivos, detalles y items EDI;
- respaldar archivos procesados o con error;
- eliminar el archivo remoto solo después de persistir correctamente.

**`SftpOutboxService`**

- registra en `vanguard_sftp_outbox` el XML, destino y nombre estable del archivo;
- marca los envíos como `PENDING`, `PROCESSING`, `SENT` o `FAILED`;
- reintenta automáticamente cada minuto, con espera progresiva y un máximo de ocho intentos;
- recupera envíos que quedaron en `PROCESSING` por una interrupción;
- permite consultar el estado y reintentar manualmente los envíos `FAILED`.

**`SftpOutboxRetryScheduler`**

- ejecuta los reintentos en un executor dedicado, sin habilitar globalmente las tareas `@Scheduled`.

**`EdiReconciliationService`**

- contiene una tarea `@Scheduled(fixedDelay = 60000)`;
- busca detalles EDI sin contenedor válido;
- consulta el contenedor mediante el BL;
- actualiza el detalle con el contenedor encontrado;
- registra los casos corregidos y los errores.

La tarea de reconciliación EDI tiene `@Scheduled`, pero no se habilita globalmente en la aplicación. El reintento SFTP usa su propio executor.

### 4.4 Acceso a datos

**`VanguardEdiDao`**

Extiende `JpaRepository<ArchivosEdiVanguard, Integer>` y combina JPA con consultas nativas SQL Server.

Operaciones principales:

- inserciones de archivos, detalles e items EDI;
- ejecución de procedimientos almacenados;
- actualización de estado de contenedores;
- actualización de datos de descarga;
- actualización de cargas liberadas;
- reconciliación de contenedores sin asignar.

Tablas y procedimientos detectados:

- `archivos_vanguard`;
- `archivos_vanguard_detalle`;
- `archivos_vanguard_items`;
- `vanguard_sftp_outbox` (cola persistente de XML pendientes de entrega SFTP);
- `VANGUARD_CONTENEDORES_INGRESADOS_TEST`;
- `VANGUARD_CARGAS_LIBERADAS`;
- `VANGUARD_DATOS_CARGAS_TEST`;
- `ACTUALIZAR_ESTADOCONTENEDOR_VANGUARD_TEST`;
- `ACTUALIZAR_DATOSCARGA_VANGUARD`;
- `ACTUALIZAR_CARGASLIBERADAS_VANGUARD`;
- tablas maestras relacionadas: `bl`, `bl_item` y `bl_item_contenedor`.

### 4.5 Entidades

| Entidad | Propósito |
|---|---|
| `ArchivosEdiVanguard` | Cabecera del archivo EDI recibido |
| `ArchivosEdiDetalle` | BL, contenedor y fechas de actualización |
| `ArchivosEdiItems` | Items/piezas/peso/volumen/marcas de cada detalle |
| `ContenedoresIngresados` | Resultado proyectado de ingreso de contenedores |
| `DatosCarga` | Resultado proyectado de datos de descarga |
| `CargaLiberada` | Resultado proyectado de liberación de carga |
| `OutTurnItem` | Modelo auxiliar para XML OutTurn |

Varias clases con `@Table(name = "temporal")` son entidades utilizadas principalmente como representación de resultados de consultas nativas. No parecen representar tablas persistibles independientes.

### 4.6 Utilidades

**`Util`**

- configura el cliente FTPS interno;
- configura el cliente FTP local;
- configura la sesión SFTP de Vanguard;
- elimina diacríticos y reemplaza algunos caracteres especiales para XML;
- crea plantillas remotas SFTP.

## 5. Integraciones externas

### 5.1 SQL Server

- acceso JDBC mediante `mssql-jdbc`;
- conexión activa definida en `application.properties`;
- `hibernate.ddl-auto=update`;
- dialecto SQL Server 2016;
- JPA configurado con `open-in-view=false`.

### 5.2 SFTP

- servidor Vanguard configurado en `Util`;
- puerto `22`;
- usuario para integración de archivos;
- directorios externos por empresa:
  - `/TEXVAL_from_Vanguard`;
  - `/SEAPORT_from_Vanguard`;
  - `/TEXVAL_to_Vanguard`;
  - `/SEAPORT_to_Vanguard`.

### 5.3 FTP/FTPS

Hay configuraciones para:

- FTPS interno;
- FTP local;
- alojamiento local `192.168.1.41`.

## 6. Rutas locales

El servicio utiliza rutas absolutas de Windows:

- `C:/ftp/aep/van/incoming/processing`
- `C:/ftp/aep/van/incoming/processed/<fecha>`
- `C:/ftp/aep/van/incoming/error/<fecha>`
- `C:/ftp/aep/van/cfsmanifest/<fecha>`
- `C:/ftp/aep/van/outturn/<fecha>`
- `C:/ftp/aep/van/liberacion/<fecha>`
- `C:/ftp/ecu/test/`
- `C:\FTP\AEP\VAN` para lectura EDI local

Los scripts desplegados en `target/` esperan:

- Vanguard: `C:\ftp\aep\van\wsvanguard-0.0.1-SNAPSHOT.jar`
- ECU: `C:\ftp\aep\ecu\wsecu-0.0.1-SNAPSHOT.jar`
- Vanguard: puerto `8084`
- ECU: puerto `8083`
- logs: `C:\aep\integracion\logs`

## 7. Dependencias Maven principales

Definidas en `pom.xml`:

- Spring Boot Web;
- Spring Data JPA;
- Spring Boot DevTools;
- Spring Boot Configuration Processor;
- SQL Server JDBC;
- Lombok;
- JAX-RS API;
- Spring Integration Core;
- Spring Integration FTP;
- Spring Integration SFTP;
- Starter Integration;
- JSch 0.2.17;
- Commons Net;
- org.json;
- Spring Boot Test.

El build genera un JAR ejecutable mediante `spring-boot-maven-plugin`.

## 8. Pruebas

Actualmente existe una sola prueba:

- `WsVanguardApplicationTests.contextLoads()`

Esta prueba carga el contexto de Spring Boot y no incluye pruebas unitarias ni de integración para:

- generación de XML;
- procesamiento EDI;
- persistencia transaccional;
- DAO/SQL Server;
- SFTP;
- reconciliación.

## 9. Observaciones técnicas

1. Hay credenciales y contraseñas dentro de `application.properties` y `Util.java`. Deben retirarse del código y administrarse mediante variables de entorno o un gestor de secretos.
2. Se usa `trustServerCertificate=true` y, en FTPS/SFTP, se aceptan certificados o claves desconocidas.
3. El proyecto usa rutas absolutas de Windows y no es fácilmente portable.
4. `@Scheduled` no está acompañado de `@EnableScheduling`.
5. `spring.jpa.hibernate.ddl-auto=update` puede modificar el esquema automáticamente en producción.
6. La aplicación tiene muchos métodos que escriben archivos XML, JSON y registros directamente desde el sistema de archivos.
7. El servicio contiene procedimientos almacenados y SQL nativo dependientes del esquema externo de SQL Server.
8. `application.properties` incluye configuración de correo, pero no se observa una dependencia `spring-boot-starter-mail`.
9. Algunas entidades no agregan relaciones JPA; usan identificadores físicos y consultas nativas.
10. `target/` contiene artefactos compilados, JAR, archivos XML/PDF y scripts de despliegue. Normalmente debe excluirse del control de versiones.
11. El `target/` documentado puede contener datos de prueba o intercambio sensibles y no debe publicarse sin revisión.
