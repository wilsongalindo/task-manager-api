# Plan de desarrollo

## Objetivo
Construir un backend para gestión de tareas (Task Manager API) que permita:
- CRUD de tareas
- Manejo de estados
- Ítems checkeables
- Búsqueda con paginación
- Identificación de tareas pendientes
- Alertas basadas en fecha

## Enfoque

Se decidió implementar una arquitectura limpia básica:

- Controller → exposición de endpoints REST
- Service → lógica de negocio
- Repository → acceso a datos

## Fases del desarrollo

1. Setup del proyecto con Spring Boot
2. Definición del modelo de dominio (Task, TaskItem, TaskStatus)
3. Implementación de state machine para manejo de estados
4. Implementación de CRUD de tareas
5. Manejo de ítems checkeables (creación, edición, eliminación)
6. Implementación de búsqueda con filtros dinámicos
7. Implementación de paginación con Pageable
8. Lógica de tareas pendientes
9. Implementación de alertas sin procesos batch
10. Exposición de endpoints REST
11. Testing unitario
12. Contenerización con Docker
13. Documentación y evidencia de uso de IA (.plan)