# ADR-0001: El perfil es el limite de propiedad financiera

## Estado

Aceptado.

## Contexto

Un usuario puede separar finanzas personales y de negocio. Vincular cuentas y
movimientos solo al usuario mezcla contextos y dificulta autorizar canales.

## Decision

Toda cuenta, movimiento, draft, presupuesto, meta y obligacion pertenece a un
`FinancialProfile`. La identidad de canal selecciona un perfil activo, pero no es
propietaria de los datos.

Categorias y keywords del sistema pueden ser globales. Las personalizadas o
aprendidas pertenecen al perfil.

## Consecuencias

- todas las consultas financieras filtran por perfil;
- un ID valido de otro perfil sigue siendo acceso denegado;
- el mismo usuario puede usar alias y configuraciones diferentes por perfil;
- migraciones deben rellenar y endurecer `financial_profile_id`;
- pruebas de aislamiento son obligatorias.
