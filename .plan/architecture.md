# Arquitectura

## Capas

### Controller
Responsable de:
- Exponer endpoints REST
- Validar entrada (DTOs)
- Delegar al servicio

### Service
Responsable de:
- Lógica de negocio
- Validaciones
- Orquestación de operaciones

### Repository
Responsable de:
- Acceso a base de datos
- Uso de JPA y Specification

---

## Flujo

Request → Controller → Service → Repository → DB  
Response → DTO → Controller → Cliente

---

## Dominio

### Task
Entidad principal que representa una tarea.

### TaskItem
Sub-entidades asociadas a la tarea.

### TaskStatus
Enum que define estados.

---

## Manejo de estados

- Implementado con Strategy + Factory
- Cada estado define transiciones válidas

---

## Búsqueda

- Implementada con JPA Specification
- Permite filtros dinámicos

---

## Paginación

- Implementada con Pageable
- Ejecutada en base de datos

---

## Alertas

- Campo calculado dinámicamente
- No persistido en base de datos