# Iteraciones con IA

## Iteración 1
Se generó un CRUD básico de tareas.

Problema:
- No existía control sobre transiciones de estado
- Lógica demasiado simple

## Iteración 2
Se introdujo Strategy Pattern para manejar estados.

Mejora:
- Validación de transiciones
- Eliminación de lógica condicional compleja

## Iteración 3
Se implementó manejo de ítems checkeables.

Problema:
- Reemplazo completo de listas generaba inconsistencias

Solución:
- Sincronización incremental de ítems

## Iteración 4
Se implementó búsqueda básica.

Problema:
- Solo filtraba por título

Mejora:
- Se migró a JPA Specification para soportar:
    - título
    - descripción
    - estado
    - combinaciones

## Iteración 5
Se agregó paginación.

Mejora:
- Uso de Pageable
- Delegación a base de datos

## Iteración 6
Se implementaron tareas pendientes.

Mejora:
- Query dinámica sin procesos batch

## Iteración 7
Se implementaron alertas.

Mejora:
- Campo calculado pendingExecution en respuestas
- Visible en todos los endpoints

## Iteración 8
Se agregó Docker.

Mejora:
- Ejecución con un solo comando
- Integración con PostgreSQL