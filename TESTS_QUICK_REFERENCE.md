# 🚀 Quick Start - Tests & JaCoCo

## ⚡ Comandos Rápidos

```bash
# Ejecutar todos los tests y generar reporte JaCoCo
mvn clean test

# Ejecutar solo AccountServiceImplTest
mvn test -Dtest=AccountServiceImplTest

# Abrir reporte en navegador (Windows)
start target\site\jacoco\index.html
```

---

## 📊 Datos Clave

| Aspecto | Valor |
|--------|-------|
| **Clase de Test** | AccountServiceImplTest.java |
| **Ubicación** | src/test/java/emeal/nttdata/accountservice/service/ |
| **Tests Totales** | 17 |
| **Framework** | JUnit 5 + Mockito + RxJava3 |
| **Reporte JaCoCo** | target/site/jacoco/index.html |
| **Plugins Maven** | jacoco-maven-plugin v0.8.10 |
| **Clases Analizadas** | 92 |

---

## ✅ Tests por Categoría

### payThirdPartyCredit (3 - PRIORITARIOS)
1. ✅ Flujo exitoso → Devuelve AccountResponse
2. ✅ Cuenta no encontrada → Error RuntimeException
3. ✅ Saldo insuficiente → Error RuntimeException

### CRUD Operations
- ✅ createAccount
- ✅ findAccountById (Success + NotFound)
- ✅ findAllAccounts
- ✅ findAccountsByCustomerId
- ✅ updateAccount
- ✅ deleteAccount

### Transacciones
- ✅ payWithDebitCard
- ✅ transferBetweenOwnAccounts
- ✅ transferToThirdParty
- ✅ withdrawFromAccount
- ✅ depositToAccount

### Tarjetas Vinculadas
- ✅ processLinkedDebitCardOperation (Success + Failure)

---

## 🎯 Enfoque del Proyecto

✅ **Layer**: Services (AccountServiceImpl)  
✅ **NO**: SonarQube  
✅ **NO**: Fallbacks ni CircuitBreakers  
✅ **SÍ**: JaCoCo con reportes HTML  

---

## 📈 Patrón de Prueba (AAA)

```java
// 1. ARRANGE - Preparar
when(mock.method()).thenReturn(value);

// 2. ACT - Ejecutar
TestObserver<T> observer = service.method().test();

// 3. ASSERT - Validar
observer.assertNoErrors();
observer.assertComplete();
verify(mock).method();
```

---

## 📁 Archivos Generados

```
target/site/jacoco/
├── index.html                 ← ABRE ESTO
├── jacoco.xml                 ← Formato XML
├── jacoco.csv                 ← Formato CSV
└── emeal/nttdata/...          ← Detalles por paquete
```

---

## ✨ Resultado Final

```
✅ Tests run: 17
✅ Failures: 0
✅ Errors: 0
✅ Skipped: 0
✅ BUILD SUCCESS
✅ JaCoCo Report: target/site/jacoco/index.html
```

---

Generated: 2026-04-26 | Java 17 | Spring Boot 3.3.5

