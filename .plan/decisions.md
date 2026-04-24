# Decisiones técnicas

## 1. Uso de Strategy Pattern
Se utilizó el patrón Strategy para manejar las transiciones de estado de las tareas.

Motivo:
- Evitar múltiples if/else
- Permitir extensibilidad sin modificar código existente (Open/Closed)

## 2. Uso de Factory Pattern
Se implementó una fábrica para resolver dinámicamente la estrategia de transición de estado.

Motivo:
- Desacoplar la lógica de selección de estrategias
- Facilitar mantenimiento y extensión

## 3. Uso de DTOs
Se decidió no exponer entidades directamente en los endpoints.

Motivo:
- Separación de capas
- Mayor control sobre la API
- Evitar acoplamiento con la base de datos

## 4. Uso de JPA Specification
Se implementó Specification para la búsqueda.

Motivo:
- Evitar múltiples métodos en el repositorio
- Permitir filtros dinámicos combinables

## 5. Paginación con Pageable
Se utilizó Pageable para delegar la paginación a la base de datos.

Motivo:
- Evitar cargar datos en memoria
- Mejor performance

## 6. Manejo de alertas sin cron
No se usaron procesos programados.

Motivo:
- Simplificar arquitectura
- Resolver mediante queries dinámicas:
  status = PROGRAMADO && executionDate <= now

## 7. Sincronización de ítems
Se implementó lógica incremental para los ítems:

- crear (id null)
- actualizar (id existente)
- eliminar (no presentes en request)

Motivo:
- Evitar reemplazo completo de listas
- Mantener consistencia