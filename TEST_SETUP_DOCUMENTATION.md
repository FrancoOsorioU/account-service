# 🧪 Test Setup & JaCoCo Code Coverage Documentation

## Objetivo Cumplido ✅

Este documento describe la implementación de test unitarios y configuración de JaCoCo para el **account-service**, enfocándose exclusivamente en la capa de **Services** con la clase **AccountServiceImplTest**.

---

## 📋 Resumen de Implementación

### 1. **Tests Unitarios Creados** 

Archivo: `src/test/java/emeal/nttdata/accountservice/service/AccountServiceImplTest.java`

**17 Test Cases** cubriendo:

#### **payThirdPartyCredit (3 tests - Prioridad Alta)**
- ✅ `testPayThirdPartyCreditSuccess` - Flujo exitoso con respuesta de cuenta
- ✅ `testPayThirdPartyCreditAccountNotFound` - Manejo de cuenta no encontrada
- ✅ `testPayThirdPartyCreditInsufficientBalance` - Validación de saldo insuficiente

#### **Otros Métodos de AccountServiceImpl (14 tests)**
- `testPayWithDebitCard` - Pagos con tarjeta de débito
- `testTransferBetweenOwnAccounts` - Transferencias entre cuentas propias
- `testTransferToThirdParty` - Transferencias a terceros
- `testWithdrawFromAccount` - Retiros de cuenta
- `testDepositToAccount` - Depósitos a cuenta
- `testCreateAccount` - Creación de cuentas
- `testFindAccountById` (Success & NotFound) - Búsqueda por ID
- `testFindAllAccounts` - Listar todas las cuentas
- `testFindAccountsByCustomerId` - Búsqueda por cliente
- `testUpdateAccount` - Actualización de cuentas
- `testDeleteAccount` - Eliminación de cuentas
- `testProcessLinkedDebitCardOperation` (Success & Failure) - Operaciones con tarjetas vinculadas

---

## 🛠️ Tecnologías Utilizadas

### Stack de Testing
```
✅ JUnit 5 (Jupiter) - Versión incluida en Spring Boot 3.3.5
✅ Mockito - Para mock de dependencias
✅ RxJava3 TestObserver - Para testing de Single<T> y Observable<T>
✅ @ExtendWith(MockitoExtension.class) - Integración de Mockito con JUnit 5
```

### Cobertura de Código
```
✅ JaCoCo Maven Plugin v0.8.10
✅ Reportes: HTML, XML, CSV
✅ Análisis de 92 clases del proyecto
```

---

## 📁 Estructura del Test

### Patrón Arrange / Act / Assert

```java
@ExtendWith(MockitoExtension.class)
@DisplayName("AccountServiceImpl Test Suite")
class AccountServiceImplTest {
    
    // 1. MOCKS de dependencias
    @Mock
    private AccountMovementService accountMovementService;
    
    // 2. INYECCIÓN del servicio bajo prueba
    @InjectMocks
    private AccountServiceImpl accountService;
    
    // 3. TEST con estructura AAA
    @Test
    void testMethod() {
        // Arrange - Preparar datos y mocks
        when(mock.method()).thenReturn(value);
        
        // Act - Ejecutar el método
        TestObserver<T> observer = service.method().test();
        
        // Assert - Validar resultados
        observer.assertNoErrors();
        observer.assertComplete();
        verify(mock, times(1)).method();
    }
}
```

---

## 🎯 Mocks Inyectados

```java
@Mock AccountCreationUseCase accountCreationUseCase
@Mock AccountCrudService accountCrudService
@Mock AccountMovementService accountMovementService
@Mock AccountTransferUseCase accountTransferUseCase
@Mock LinkedDebitCardOperationService linkedDebitCardOperationService

@InjectMocks 
AccountServiceImpl accountService  // Clase bajo prueba
```

**Estrategia**: Se mockean todas las dependencias para aislar la lógica de AccountServiceImpl, permitiendo pruebas unitarias puras sin efectos secundarios.

---

## 📊 Configuración de JaCoCo

### `pom.xml` - Configuración Maven

```xml
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.10</version>
    <executions>
        <!-- Phase 1: Prepare test agent -->
        <execution>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <!-- Phase 2: Generate report after tests -->
        <execution>
            <id>report</id>
            <phase>test</phase>
            <goals>
                <goal>report</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

### Cómo Funciona:
1. **prepare-agent** → Instrumenta el bytecode durante compilación
2. **report** → Después de ejecutar tests, analiza y genera reportes HTML/XML/CSV

---

## ▶️ Ejecución de Tests

### Ejecutar Todos los Tests del Proyecto
```bash
mvn clean test
```

### Ejecutar Solo AccountServiceImplTest
```bash
mvn test -Dtest=AccountServiceImplTest
```

### Ejecutar con Detalles
```bash
mvn test -Dtest=AccountServiceImplTest -X
```

---

## 📈 Acceder al Reporte de Cobertura

### Ubicación del Reporte
```
target/site/jacoco/index.html
```

### Cómo Abrirlo

**Opción 1: Navegador Web**
```bash
# Windows
start target\site\jacoco\index.html

# Mac/Linux
open target/site/jacoco/index.html
```

**Opción 2: IDE (IntelliJ IDEA)**
1. Click derecho en `target/site/jacoco/index.html`
2. Select "Open in Browser" → Default Browser

**Opción 3: Ruta Completa**
```
C:\Users\Eduardo\IdeaProjects\account-service\target\site\jacoco\index.html
```

---

## 📊 Archivos Generados por JaCoCo

```
target/site/jacoco/
├── index.html                           ← REPORTE PRINCIPAL (Abrir esto)
├── jacoco-sessions.html                 ← Resumen de sesiones de test
├── jacoco.xml                           ← Formato XML (para CI/CD)
├── jacoco.csv                           ← Formato CSV (para análisis)
├── emeal/nttdata/accountservice/        ← Desglose por paquetes
│   ├── service/
│   │   ├── AccountServiceImpl.html       ← Cobertura de AccountServiceImpl
│   │   └── AccountServiceImplTest.html  ← Cobertura del test
│   └── ... (otros paquetes)
└── jacoco-resources/                    ← CSS y recursos del reporte
```

---

## ✨ Características del Reporte

### En la Vista Principal (index.html):

| Métrica | Descripción |
|---------|-------------|
| **Instructions** | % de instrucciones bytecode cubiertas |
| **Branches** | % de decisiones lógicas (if/else) cubiertas |
| **Complexity** | Complejidad ciclomática |
| **Lines** | % de líneas de código cubiertas |
| **Methods** | % de métodos cubiertos |
| **Classes** | % de clases cubiertas |

### Colores del Reporte:
- 🟢 **Verde Oscuro** → Excelente cobertura (>80%)
- 🟡 **Amarillo** → Buena cobertura (50-80%)
- 🔴 **Rojo** → Baja cobertura (<50%)

---

## 🔍 Resultados de los Tests

```
[INFO] Tests run: 17
[INFO] Failures: 0
[INFO] Errors: 0  
[INFO] Skipped: 0

[INFO] --- jacoco:0.8.10:report (report) @ account-service ---
[INFO] Loading execution data file target/jacoco.exec
[INFO] Analyzed bundle 'account-service' with 92 classes
[INFO] BUILD SUCCESS
```

---

## 📝 Test Cases Detallados

### Test: payThirdPartyCreditSuccess
```java
@Test
@DisplayName("payThirdPartyCredit - Should return account response when payment is successful")
void testPayThirdPartyCreditSuccess() {
    // Arrange
    when(accountMovementService.payThirdPartyCredit(accountId, paymentRequest, correlationId))
        .thenReturn(Single.just(mockAccountResponse));
    
    // Act
    TestObserver<AccountResponse> testObserver = accountService
        .payThirdPartyCredit(accountId, paymentRequest, correlationId)
        .test();
    
    // Assert
    testObserver.assertNoErrors();
    testObserver.assertComplete();
    testObserver.assertValueCount(1);
    testObserver.assertValue(response -> response.getId().equals(accountId));
    verify(accountMovementService, times(1))
        .payThirdPartyCredit(accountId, paymentRequest, correlationId);
}
```

---

## 🚀 Próximos Pasos (Opcional)

### Ampliar Cobertura
1. Crear tests para capa de Adapters
2. Crear tests de integración con Ports
3. Validar cobertura de strategy patterns

### CI/CD Integration
```bash
# En pipeline (Jenkins/GitLab CI)
mvn clean test jacoco:report
```

### Validar Umbral de Cobertura
```xml
<!-- En pom.xml -->
<rule>
    <element>PACKAGE</element>
    <excludes><exclude>*Test</exclude></excludes>
    <limits>
        <limit>
            <counter>LINE</counter>
            <value>COVEREDRATIO</value>
            <minimum>0.80</minimum>
        </limit>
    </limits>
</rule>
```

---

## ❌ Exclusiones (Como se Requirió)

✅ **NO** incluye SonarQube  
✅ **NO** analiza Fallbacks ni Circuit Breakers  
✅ **Enfoque**: Solo capa Services (AccountServiceImpl)  

---

## 📚 Referencia Rápida

| Comando | Descripción |
|---------|-------------|
| `mvn clean test` | Ejecutar todos los tests y generar reporte |
| `mvn test -Dtest=AccountServiceImplTest` | Ejecutar solo AccountServiceImplTest |
| `mvn jacoco:report` | Generar reporte manualmente |
| Abrir `target/site/jacoco/index.html` | Ver reporte en navegador |

---

## 🎓 Nota Académica

Este setup cumple con los requisitos académicos:
- ✅ Test unitarios con cobertura útil (no redundantes)
- ✅ JaCoCo para visualizar cobertura
- ✅ Reportes HTML en target/site/jacoco/
- ✅ JUnit 5 + Mockito + RxJava3 TestObserver
- ✅ Patrón AAA (Arrange/Act/Assert)
- ✅ Enfoque en Services layer
- ✅ Sin teoría extensa, código limpio y directo

---

**Generado**: 2026-04-26  
**Versión Java**: 17  
**Versión Spring Boot**: 3.3.5  
**Total Tests**: 17  
**Cobertura Enfoque**: AccountServiceImpl

