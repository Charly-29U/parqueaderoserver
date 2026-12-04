# Sistema de Parqueadero

Sistema completo de gestión de parqueadero desarrollado en Java con JavaFX y MySQL.

## Características

- **Login con roles**: Administrador y Operario
- **Gestión de usuarios**: Crear, editar y eliminar empleados (solo Admin)
- **Registro de entradas**: Registrar vehículos con generación de QR
- **Registro de salidas**: Calcular y cobrar tarifas automáticamente
- **Gestión de cupos**: Visualización en tiempo real del estado de los cupos
- **Tarifas configurables**: Sistema de tarifas por fracciones de tiempo
- **Reportes y estadísticas**: Reportes de ingresos y tickets
- **Códigos QR**: Generación de códigos QR para tickets

## Requisitos

- Java 17 o superior
- MySQL 8.0 o superior
- Maven 3.6 o superior
- IntelliJ IDEA (recomendado)

## Instalación

1. **Crear la base de datos**:
   ```sql
   -- Ejecutar el script database.sql en MySQL
   mysql -u root -p < database.sql
   ```

2. **Configurar la conexión**:
   - La conexión usa la base de datos `parqueadero` en `localhost`.
   - El usuario se configura con la variable `PARQUEADERO_DB_USER` (por defecto `root`).
   - Define la contraseña con `PARQUEADERO_DB_PASSWORD` antes de ejecutar la aplicación.
   - No guardes contraseñas en el código fuente.

3. **Compilar el proyecto**:
   ```bash
   mvn clean compile
   ```

4. **Ejecutar la aplicación**:
   ```bash
   mvn javafx:run
   ```
   
   O desde IntelliJ IDEA:
   - Ejecutar la clase `App.java`

## Credenciales por defecto

- **Usuario**: `admin`
- **Contraseña**: `admin123`
- **Rol**: Administrador

## Estructura del Proyecto

```
parqueadero/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/parqueadero/
│   │   │       ├── controller/    # Controladores JavaFX
│   │   │       ├── dao/           # Acceso a datos
│   │   │       ├── model/         # Modelos de datos
│   │   │       ├── service/       # Lógica de negocio
│   │   │       ├── util/          # Utilidades
│   │   │       └── App.java       # Clase principal
│   │   └── resources/
│   │       └── com/parqueadero/
│   │           └── view/          # Vistas FXML
│   └── test/
├── pom.xml                        # Configuración Maven
├── database.sql                   # Script de base de datos
└── README.md
```

## Funcionalidades por Rol

### Administrador
- Gestión completa de usuarios
- Configuración de tarifas
- Visualización de cupos
- Reportes y estadísticas globales
- Configuración del sistema

### Operario
- Registrar entrada de vehículos
- Registrar salida y cobro
- Visualizar cupos disponibles
- Imprimir tickets y comprobantes

## Tarifas

El sistema calcula las tarifas de la siguiente manera:
- **Minutos de gracia**: 10 minutos
- **Fracción configurable**: Por defecto 30 minutos
- **Precio por fracción**: Configurable (por defecto $2000)

El cálculo se realiza: `(tiempo - gracia) / fracción * precio`

## Tecnologías Utilizadas

- **JavaFX 21**: Interfaz gráfica
- **MySQL Connector/J**: Conexión a base de datos
- **ZXing**: Generación de códigos QR
- **Maven**: Gestión de dependencias

## Notas

- Asegúrate de que MySQL esté ejecutándose antes de iniciar la aplicación
- El sistema valida que no haya tickets abiertos duplicados para la misma placa
- Los cupos se liberan automáticamente al registrar la salida
- Los códigos QR contienen toda la información del ticket en formato JSON

## Licencia

Este proyecto es de uso educativo.
