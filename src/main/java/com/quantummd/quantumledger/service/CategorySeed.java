package com.quantummd.quantumledger.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.entity.CategoryKeyword;
import com.quantummd.quantumledger.entity.CategoryKeywordSource;
import com.quantummd.quantumledger.entity.CategoryType;
import com.quantummd.quantumledger.repository.CategoryKeywordRepository;
import com.quantummd.quantumledger.repository.CategoryRepository;
import com.quantummd.quantumledger.support.TextNormalizers;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class CategorySeed implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CategorySeed.class);
    private final CategoryRepository categoryRepository;
    private final CategoryKeywordRepository keywordRepository;

    public CategorySeed(
            CategoryRepository categoryRepository,
            CategoryKeywordRepository keywordRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.keywordRepository = keywordRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<SeedGroup> catalog = catalog();
        Map<String, Category> categoriesByKey = new HashMap<>();
        categoryRepository.findAllBySystemKeyIsNotNull()
                .forEach(category -> categoriesByKey.put(category.getSystemKey(), category));

        List<CategoryKeyword> systemKeywords = keywordRepository.findAllByFinancialProfileIsNull()
                .stream()
                .filter(keyword -> keyword.getSource() == CategoryKeywordSource.SYSTEM)
                .toList();
        Map<KeywordScope, CategoryKeyword> keywordsByScope = new HashMap<>();
        systemKeywords.forEach(keyword ->
                keywordsByScope.putIfAbsent(
                        new KeywordScope(keyword.getCategory().getCategoryType(), keyword.getKeyword()),
                        keyword
                )
        );

        Set<String> activeCategoryKeys = new HashSet<>();
        Set<Long> activeKeywordIds = new HashSet<>();
        int categoriesCreated = 0;
        int keywordsCreated = 0;
        for (SeedGroup group : catalog) {
            activeCategoryKeys.add(group.systemKey());
            boolean newParent = !categoriesByKey.containsKey(group.systemKey());
            Category parent = upsertCategory(
                    categoriesByKey,
                    group.type(),
                    group.systemKey(),
                    group.name(),
                    group.description(),
                    null
            );
            if (newParent) {
                categoriesCreated++;
            }

            for (SeedCategory definition : group.children()) {
                activeCategoryKeys.add(definition.systemKey());
                boolean newCategory = !categoriesByKey.containsKey(definition.systemKey());
                Category category = upsertCategory(
                        categoriesByKey,
                        group.type(),
                        definition.systemKey(),
                        definition.name(),
                        childDescription(group.type(), definition.name(), group.name()),
                        parent
                );
                if (newCategory) {
                    categoriesCreated++;
                }

                keywordsCreated += seedKeywords(
                        keywordsByScope,
                        activeKeywordIds,
                        category,
                        definition.keywords()
                );
            }
        }

        deactivateRemovedCategories(categoriesByKey, activeCategoryKeys);
        deactivateRemovedKeywords(systemKeywords, activeKeywordIds);

        log.info("event=category_seed outcome=completed createdCategories={} createdKeywords={}",
                categoriesCreated, keywordsCreated);
    }

    private Category upsertCategory(
            Map<String, Category> categoriesByKey,
            CategoryType type,
            String systemKey,
            String name,
            String description,
            Category parent
    ) {
        Category category = categoriesByKey.get(systemKey);
        boolean isNew = category == null;
        if (isNew) {
            category = new Category();
            category.setSystemKey(systemKey);
        }

        boolean changed = isNew
                || !Objects.equals(category.getName(), name)
                || !Objects.equals(category.getDescription(), description)
                || category.getCategoryType() != type
                || !sameCategory(category.getParent(), parent)
                || !category.isSystemDefined()
                || !category.isActive();

        if (changed) {
            category.setName(name);
            category.setDescription(description);
            category.setCategoryType(type);
            category.setParent(parent);
            category.setFinancialProfile(null);
            category.setSystemDefined(true);
            category.setActive(true);
            category = categoryRepository.save(category);
        }

        categoriesByKey.put(systemKey, category);
        return category;
    }

    private int seedKeywords(
            Map<KeywordScope, CategoryKeyword> keywordsByScope,
            Set<Long> activeKeywordIds,
            Category category,
            List<String> keywords
    ) {
        int created = 0;
        for (String rawKeyword : keywords) {
            String normalizedKeyword = TextNormalizers.matchingKeyword(rawKeyword);
            KeywordScope scope = new KeywordScope(category.getCategoryType(), normalizedKeyword);
            CategoryKeyword existing = keywordsByScope.get(scope);

            if (existing != null) {
                if (activeKeywordIds.contains(existing.getId())
                        && !existing.getCategory().getId().equals(category.getId())) {
                    log.debug("event=category_seed outcome=duplicate_keyword_skipped");
                    continue;
                }
                if (!existing.getCategory().getId().equals(category.getId()) || !existing.isActive()) {
                    existing.setCategory(category);
                    existing.setActive(true);
                    existing = keywordRepository.save(existing);
                }
                activeKeywordIds.add(existing.getId());
                continue;
            }

            CategoryKeyword keyword = new CategoryKeyword();
            keyword.setCategory(category);
            keyword.setFinancialProfile(null);
            keyword.setKeyword(normalizedKeyword);
            keyword.setSource(CategoryKeywordSource.SYSTEM);
            keyword.setActive(true);
            keyword = keywordRepository.save(keyword);
            keywordsByScope.put(scope, keyword);
            activeKeywordIds.add(keyword.getId());
            created++;
        }
        return created;
    }

    private void deactivateRemovedCategories(
            Map<String, Category> categoriesByKey,
            Set<String> activeCategoryKeys
    ) {
        categoriesByKey.values().stream()
                .filter(Category::isSystemDefined)
                .filter(Category::isActive)
                .filter(category -> !activeCategoryKeys.contains(category.getSystemKey()))
                .forEach(category -> {
                    category.setActive(false);
                    categoryRepository.save(category);
                });
    }

    private void deactivateRemovedKeywords(
            List<CategoryKeyword> systemKeywords,
            Set<Long> activeKeywordIds
    ) {
        systemKeywords.stream()
                .filter(CategoryKeyword::isActive)
                .filter(keyword -> !activeKeywordIds.contains(keyword.getId()))
                .forEach(keyword -> {
                    keyword.setActive(false);
                    keywordRepository.save(keyword);
                });
    }

    private boolean sameCategory(Category first, Category second) {
        if (first == null || second == null) {
            return first == second;
        }
        return Objects.equals(first.getId(), second.getId());
    }

    private String childDescription(CategoryType type, String name, String parentName) {
        String prefix = type == CategoryType.INCOME ? "Ingresos" : "Gastos";
        return prefix + " de " + name + " dentro de " + parentName + ".";
    }

    private List<SeedGroup> catalog() {
        return List.of(
                group(CategoryType.INCOME, "INCOME_WORK", "Trabajo",
                        "Ingresos derivados de una relación laboral.",
                        category("INCOME_SALARY", "Sueldo",
                                "nomina", "sueldo", "salario", "pago quincenal", "pago mensual", "quincena"),
                        category("INCOME_BONUS", "Bonos",
                                "bono", "incentivo", "bono productividad", "bono extraordinario"),
                        category("INCOME_OVERTIME", "Horas extra",
                                "horas extra", "tiempo extra", "guardia pagada"),
                        category("INCOME_BENEFITS", "Prestaciones",
                                "aguinaldo", "prima vacacional", "reparto utilidades", "fondo de ahorro")),

                group(CategoryType.INCOME, "INCOME_INDEPENDENT", "Trabajo independiente",
                        "Ingresos obtenidos por servicios profesionales independientes.",
                        category("INCOME_FREELANCE", "Freelance y honorarios",
                                "freelance", "honorarios", "pago proyecto", "cobro proyecto", "servicio profesional"),
                        category("INCOME_COMMISSION", "Comisiones",
                                "comision de venta", "comisiones de venta", "comision por servicio")),

                group(CategoryType.INCOME, "INCOME_BUSINESS_GROUP", "Negocios",
                        "Ingresos producidos por una actividad comercial o negocio propio.",
                        category("INCOME_BUSINESS", "Ventas y utilidades",
                                "ingreso negocio", "venta producto", "cobro cliente", "utilidad negocio", "ganancia negocio")),

                group(CategoryType.INCOME, "INCOME_RETURNS", "Rendimientos",
                        "Ingresos producidos por ahorro e inversiones.",
                        category("INCOME_INTEREST", "Intereses",
                                "rendimiento", "intereses ganados", "interes ganado"),
                        category("INCOME_DIVIDENDS", "Dividendos",
                                "dividendo", "distribucion inversion"),
                        category("INCOME_INVESTMENT_GAIN", "Ganancias de inversión",
                                "ganancia inversion", "utilidad inversion", "rendimiento inversion")),

                group(CategoryType.INCOME, "INCOME_RECOVERIES", "Recuperaciones",
                        "Dinero recuperado que compensa una salida anterior.",
                        category("INCOME_REIMBURSEMENT", "Reembolsos y devoluciones",
                                "reembolso", "devolucion compra", "reintegro", "gasto compartido devuelto")),

                group(CategoryType.INCOME, "INCOME_GIFTS_SUPPORT", "Regalos y apoyos recibidos",
                        "Dinero recibido sin obligación de devolución.",
                        category("INCOME_GIFT", "Regalos y apoyos",
                                "regalo recibido", "apoyo recibido", "dinero regalado", "ayuda recibida")),

                group(CategoryType.INCOME, "INCOME_OTHER_GROUP", "Otros ingresos",
                        "Ingresos extraordinarios que no pertenecen a otra finalidad.",
                        category("INCOME_OTHER", "Ingresos extraordinarios",
                                "ingreso extraordinario", "premio", "sorteo", "otro ingreso")),

                group(CategoryType.EXPENSE, "EXPENSE_FOOD", "Alimentación",
                        "Alimentos, bebidas y consumo cotidiano.",
                        category("FOOD_GROCERIES", "Despensa",
                                "despensa", "abarrotes", "pollo", "carne", "pescado", "huevo", "leche", "pan", "fruta", "verdura", "arroz"),
                        category("FOOD_WORK", "Comida en trabajo o escuela",
                                "comida trabajo", "comida oficina", "comida escuela", "desayuno trabajo", "almuerzo oficina"),
                        category("FOOD_RESTAURANT", "Restaurantes",
                                "restaurante", "tacos", "torta", "pizza", "hamburguesa", "sushi", "fonda", "comida corrida"),
                        category("FOOD_DELIVERY", "Comida a domicilio",
                                "comida domicilio", "entrega comida", "pedido comida", "uber eats", "rappi", "didi food"),
                        category("FOOD_SNACKS", "Botanas y antojos",
                                "antojo", "antojos", "botana", "botanas", "papas", "gomitas", "chocolate", "galletas"),
                        category("FOOD_BEVERAGES", "Bebidas y cafetería",
                                "cafe", "cafeteria", "refresco", "jugo", "agua embotellada", "bebida preparada"),
                        category("FOOD_ALCOHOL", "Alcohol", "cerveza", "vino", "tequila", "bebida alcoholica", "licor")),

                group(CategoryType.EXPENSE, "EXPENSE_HOUSING", "Vivienda",
                        "Costos de habitar, conservar y equipar una vivienda.",
                        category("HOME_RENT", "Renta", "renta", "alquiler", "arrendamiento"),
                        category("HOME_MORTGAGE", "Hipoteca", "hipoteca", "credito hipotecario"),
                        category("HOME_ELECTRICITY", "Electricidad", "luz", "electricidad", "recibo cfe", "cfe"),
                        category("HOME_WATER", "Agua", "recibo agua", "servicio agua", "sacmex"),
                        category("HOME_GAS", "Gas", "gas natural", "gas lp", "cilindro gas", "naturgy"),
                        category("HOME_CLEANING", "Limpieza", "detergente", "cloro", "limpiador", "escoba", "productos limpieza"),
                        category("HOME_SUPPLIES", "Artículos del hogar", "utensilios", "focos", "sabanas", "toallas", "articulo hogar"),
                        category("HOME_MAINTENANCE", "Mantenimiento y reparaciones", "plomero", "electricista casa", "reparacion hogar", "mantenimiento casa"),
                        category("HOME_FURNITURE", "Muebles y electrodomésticos", "cama", "colchon", "mueble", "refrigerador", "lavadora", "electrodomestico"),
                        category("HOME_SECURITY", "Seguridad y fumigación", "cerradura", "camara seguridad", "alarma casa", "fumigacion")),

                group(CategoryType.EXPENSE, "EXPENSE_COMMUNICATION", "Comunicaciones",
                        "Servicios utilizados para comunicación y conectividad.",
                        category("HOME_INTERNET", "Internet", "internet casa", "servicio internet", "fibra optica", "telmex", "izzi", "totalplay"),
                        category("HOME_MOBILE", "Telefonía móvil", "plan celular", "telefonia movil", "servicio celular"),
                        category("COMM_RECHARGE", "Recargas", "recarga celular", "saldo celular", "recarga telefonica"),
                        category("COMM_DATA_PLAN", "Planes de datos", "paquete datos", "plan datos", "datos moviles"),
                        category("COMM_LANDLINE", "Telefonía fija", "telefono fijo", "linea fija", "servicio telefonico"),
                        category("COMM_PACKAGE", "Paquetes de comunicación", "paquete internet telefono", "paquete comunicacion", "servicios empaquetados")),

                group(CategoryType.EXPENSE, "EXPENSE_TRANSPORT", "Transporte",
                        "Traslados, vehículo y movilidad personal.",
                        category("TRANSPORT_PUBLIC", "Transporte público", "metro", "metrobus", "camion", "autobus urbano", "combi", "rtp", "trolebus"),
                        category("TRANSPORT_TAXI", "Taxi y aplicaciones", "uber", "taxi", "indrive", "viaje didi"),
                        category("TRANSPORT_MOTOTAXI", "Mototaxi", "mototaxi", "moto taxi"),
                        category("TRANSPORT_FUEL", "Combustible", "gasolina", "combustible", "gasolinera", "magna", "premium"),
                        category("TRANSPORT_PARKING", "Estacionamiento", "estacionamiento", "parquimetro", "pension"),
                        category("TRANSPORT_TOLLS", "Casetas", "caseta", "peaje", "tag"),
                        category("TRANSPORT_MAINTENANCE", "Mantenimiento vehicular", "servicio auto", "mecanico", "refaccion auto", "aceite motor", "llanta auto"),
                        category("TRANSPORT_DOCUMENTS", "Trámites vehiculares", "tenencia", "verificacion", "licencia conducir", "tarjeta circulacion"),
                        category("TRANSPORT_INTERCITY", "Transporte foráneo", "autobus foraneo", "terminal autobus", "boleto autobus")),

                group(CategoryType.EXPENSE, "EXPENSE_FAMILY", "Familia y dependientes",
                        "Dinero entregado o utilizado principalmente para sostener a otra persona.",
                        category("FAMILY_DIRECT_SUPPORT", "Apoyo económico directo", "apoyo mama", "apoyo papa", "apoyo familiar", "dinero para mama", "dinero para papa"),
                        category("FAMILY_HOME_CONTRIBUTION", "Aportación familiar general", "cooperacion casa", "aportacion hogar", "aportacion familiar"),
                        category("FAMILY_DEPENDENTS", "Dependientes", "manutencion", "guarderia", "pension alimenticia", "gasto dependiente"),
                        category("FAMILY_EMERGENCY", "Emergencias familiares", "emergencia familiar", "apoyo emergencia familia"),
                        category("FAMILY_OBLIGATIONS", "Obligaciones familiares", "obligacion familiar", "pago familiar obligatorio", "compromiso familiar")),

                group(CategoryType.EXPENSE, "EXPENSE_HEALTH", "Salud",
                        "Atención médica, prevención, tratamientos y emergencias.",
                        category("HEALTH_CONSULTATION", "Consultas médicas", "consulta medica", "doctor", "medico", "especialista"),
                        category("HEALTH_MEDICINE", "Medicamentos", "medicamento", "medicina", "farmacia", "receta"),
                        category("HEALTH_LAB", "Estudios y laboratorios", "laboratorio", "analisis clinico", "rayos x", "ultrasonido"),
                        category("HEALTH_EMERGENCY", "Hospital y emergencias", "urgencias", "hospital", "ambulancia", "emergencia medica"),
                        category("HEALTH_DENTAL", "Salud dental", "dentista", "limpieza dental", "muela juicio", "extraccion", "brackets"),
                        category("HEALTH_DERMATOLOGY", "Dermatología", "dermatologo", "consulta acne", "tratamiento acne"),
                        category("HEALTH_MENTAL", "Salud mental", "psicologo", "terapia", "psiquiatra"),
                        category("HEALTH_VISION", "Vista", "optica", "lentes graduados", "oftalmologo"),
                        category("HEALTH_INSURANCE", "Seguros médicos", "seguro medico", "gastos medicos", "poliza salud")),

                group(CategoryType.EXPENSE, "EXPENSE_PERSONAL_CARE", "Cuidado personal",
                        "Higiene, imagen y cuidado cotidiano de la persona.",
                        category("PERSONAL_HYGIENE", "Higiene", "shampoo", "jabon", "desodorante", "pasta dental", "papel higienico"),
                        category("PERSONAL_SKINCARE", "Cuidado de la piel", "bloqueador", "protector solar", "crema facial", "crema corporal", "tratamiento piel"),
                        category("PERSONAL_HAIRCUT", "Barbería o estética", "corte cabello", "barberia", "peluqueria", "salon belleza"),
                        category("PERSONAL_BEAUTY", "Cosméticos", "maquillaje", "cosmeticos", "base maquillaje", "labial"),
                        category("PERSONAL_FRAGRANCE", "Perfumes", "perfume", "locion", "fragancia"),
                        category("PERSONAL_OTHER", "Otros cuidados personales", "manicure", "pedicure", "depilacion", "cuidado personal")),

                group(CategoryType.EXPENSE, "EXPENSE_SPORT", "Deporte y actividad física",
                        "Actividad física, práctica deportiva, equipo y nutrición asociada.",
                        category("SPORT_GYM", "Gimnasio", "gimnasio", "gym", "mensualidad gym", "inscripcion gym"),
                        category("SPORT_FOOTBALL", "Fútbol", "futbol", "arbitraje", "arbitrajes", "cancha futbol", "inscripcion futbol", "torneo futbol", "cooperacion equipo"),
                        category("SPORT_OTHER_ACTIVITY", "Otras actividades deportivas", "natacion", "ciclismo", "boxeo", "yoga", "padel", "deporte"),
                        category("SPORT_SUPPLEMENTS", "Suplementos", "proteina", "whey", "creatina", "electrolitos", "suplemento"),
                        category("SPORT_EQUIPMENT", "Equipo deportivo", "uniforme futbol", "balon", "espinilleras", "guantes", "maleta deportiva"),
                        category("SPORT_FOOTWEAR", "Calzado deportivo", "tenis futbol", "tachones", "tenis correr"),
                        category("SPORT_NUTRITION", "Nutrición deportiva", "alimento deportivo", "barra proteina", "bebida isotonica")),

                group(CategoryType.EXPENSE, "EXPENSE_EDUCATION", "Educación",
                        "Formación académica y aprendizaje personal.",
                        category("EDUCATION_UNIVERSITY", "Universidad", "universidad", "colegiatura", "inscripcion", "uveg", "reinscripcion"),
                        category("EDUCATION_COURSES", "Cursos", "curso", "udemy", "coursera", "platzi", "capacitacion"),
                        category("EDUCATION_CERTIFICATIONS", "Certificaciones", "certificacion", "examen certificacion", "constancia"),
                        category("EDUCATION_LANGUAGES", "Idiomas", "curso ingles", "clases ingles", "examen idioma", "clases idioma"),
                        category("EDUCATION_BOOKS", "Libros", "libro", "ebook", "manual", "kindle"),
                        category("EDUCATION_SUPPLIES", "Material escolar", "cuaderno", "papeleria", "material escolar", "utiles escolares")),

                group(CategoryType.EXPENSE, "EXPENSE_PROFESSIONAL", "Trabajo y desarrollo profesional",
                        "Recursos utilizados específicamente para trabajar o desarrollar la carrera profesional.",
                        category("PROFESSIONAL_TOOLS", "Herramientas de trabajo", "herramienta trabajo", "equipo trabajo", "material trabajo"),
                        category("PROFESSIONAL_SOFTWARE", "Software profesional", "software trabajo", "licencia profesional", "software profesional"),
                        category("PROFESSIONAL_OFFICE", "Equipo de oficina", "escritorio oficina", "silla oficina", "equipo oficina"),
                        category("PROFESSIONAL_EVENTS", "Eventos profesionales", "congreso profesional", "conferencia profesional", "evento profesional"),
                        category("PROFESSIONAL_DOCUMENTS", "Trámites profesionales", "cedula profesional", "titulo profesional", "tramite profesional"),
                        category("PROFESSIONAL_JOB_SEARCH", "Búsqueda de empleo", "solicitud empleo", "entrevista trabajo", "curriculum", "busqueda empleo")),

                group(CategoryType.EXPENSE, "EXPENSE_TECH", "Tecnología",
                        "Dispositivos, software y servicios tecnológicos de uso personal o para proyectos propios.",
                        category("TECH_HARDWARE", "Computadoras y teléfonos", "laptop", "computadora", "monitor", "telefono celular", "smartphone", "tablet"),
                        category("TECH_ACCESSORIES", "Accesorios", "teclado", "mouse", "hub usb", "cable hdmi", "adaptador"),
                        category("TECH_REPAIR", "Reparaciones", "reparacion laptop", "reparacion celular", "mantenimiento computadora"),
                        category("TECH_SOFTWARE", "Software personal", "licencia software personal", "antivirus personal", "aplicacion personal"),
                        category("TECH_AI", "Servicios de IA", "chatgpt", "openai", "claude", "copilot", "servicio ia"),
                        category("TECH_HOSTING", "Servidores y hosting", "vps", "servidor", "digitalocean", "azure", "aws", "hosting"),
                        category("TECH_DOMAINS", "Dominios", "dominio", "renovacion dominio", "namecheap", "godaddy"),
                        category("TECH_PROJECT", "Proyectos tecnológicos personales", "proyecto tecnologico", "proyecto personal", "quantum ledger", "quantum md")),

                group(CategoryType.EXPENSE, "EXPENSE_CLOTHING", "Ropa y accesorios",
                        "Vestimenta, calzado y accesorios personales.",
                        category("CLOTHING_CASUAL", "Ropa casual", "playera", "pantalon", "bermuda", "camisa", "chamarra"),
                        category("CLOTHING_NECESSARY", "Ropa de trabajo", "uniforme trabajo", "ropa trabajo", "calzado trabajo"),
                        category("CLOTHING_FOOTWEAR", "Calzado", "zapatos", "tenis casuales", "sandalias", "chanclas", "botas"),
                        category("CLOTHING_ACCESSORIES", "Accesorios", "cartera", "cinturon", "gorra", "bolsa personal"),
                        category("CLOTHING_SUNGLASSES", "Lentes de sol", "lentes sol", "gafas sol"),
                        category("CLOTHING_JEWELRY", "Relojes y joyería", "reloj", "joyeria", "collar", "pulsera", "anillo")),

                group(CategoryType.EXPENSE, "EXPENSE_ENTERTAINMENT", "Entretenimiento y vida social",
                        "Ocio, cultura, convivencia y entretenimiento digital.",
                        category("ENTERTAINMENT_CINEMA", "Cine", "cine", "cinepolis", "cinemex", "boleto pelicula", "boletos cine"),
                        category("ENTERTAINMENT_STREAMING", "Streaming", "netflix", "disney plus", "max", "prime video", "streaming"),
                        category("ENTERTAINMENT_MUSIC", "Música", "apple music", "spotify", "youtube music"),
                        category("ENTERTAINMENT_GAMING", "Videojuegos", "xbox", "game pass", "playstation", "steam", "videojuego"),
                        category("ENTERTAINMENT_EVENTS", "Eventos", "concierto", "teatro", "museo", "evento"),
                        category("ENTERTAINMENT_OUTINGS", "Salidas con amigos", "salida amigos", "paseo amigos", "convivencia amigos"),
                        category("ENTERTAINMENT_DATES", "Citas", "cita", "salida pareja", "cena pareja"),
                        category("ENTERTAINMENT_NIGHTLIFE", "Fiestas y vida nocturna", "antro", "bar", "fiesta", "cover", "vida nocturna"),
                        category("ENTERTAINMENT_HOBBY", "Pasatiempos", "hobby", "manualidad", "coleccion", "juego mesa")),

                group(CategoryType.EXPENSE, "EXPENSE_TRAVEL", "Viajes",
                        "Traslados, estancia y actividades realizadas durante viajes.",
                        category("TRAVEL_LONG_DISTANCE", "Transporte de larga distancia", "vuelo", "avion", "boleto avion", "autobus viaje", "tren viaje"),
                        category("TRAVEL_LODGING", "Hospedaje", "hotel", "hospedaje", "airbnb", "booking"),
                        category("TRAVEL_LOCAL_TRANSPORT", "Transporte local", "traslado aeropuerto", "transporte viaje", "renta auto", "taxi viaje"),
                        category("TRAVEL_FOOD", "Alimentación durante el viaje", "comida viaje", "restaurante viaje", "desayuno hotel"),
                        category("TRAVEL_ACTIVITIES", "Actividades", "tour", "excursion", "entrada atraccion", "actividad viaje"),
                        category("TRAVEL_INSURANCE", "Seguro de viaje", "seguro viaje", "asistencia viajero"),
                        category("TRAVEL_LUGGAGE", "Equipaje", "maleta", "equipaje", "organizador viaje"),
                        category("TRAVEL_PREPARATION", "Preparativos específicos", "traje baño viaje", "adaptador viaje", "articulo viaje")),

                group(CategoryType.EXPENSE, "EXPENSE_GIFTS", "Regalos y donaciones",
                        "Regalos, fechas especiales, celebraciones y apoyo voluntario.",
                        category("GIFT_PERSONAL", "Regalos", "regalo", "obsequio", "detalle"),
                        category("GIFT_BIRTHDAY", "Cumpleaños", "cumpleaños", "pastel", "fiesta cumpleaños"),
                        category("GIFT_CELEBRATION", "Celebraciones", "aniversario", "graduacion", "celebracion"),
                        category("GIFT_DONATION", "Donaciones", "donacion", "caridad"),
                        category("GIFT_CHARITY", "Cooperaciones benéficas", "cooperacion benefica", "colecta benefica", "apoyo benefico")),

                group(CategoryType.EXPENSE, "EXPENSE_FINANCE", "Gastos financieros",
                        "Costos derivados de servicios bancarios, crédito y operaciones financieras.",
                        category("FINANCE_INTEREST", "Intereses", "interes cobrado", "intereses tarjeta", "interes prestamo"),
                        category("FINANCE_COMMISSION", "Comisiones bancarias", "comision bancaria", "comision manejo", "comision cajero"),
                        category("FINANCE_LATE_FEE", "Recargos y moratorios", "recargo financiero", "pago tardio", "mora", "interes moratorio"),
                        category("FINANCE_ANNUAL_FEE", "Anualidades", "anualidad tarjeta", "anualidad bancaria"),
                        category("FINANCE_INSURANCE", "Seguros financieros", "seguro credito", "seguro deuda", "proteccion tarjeta"),
                        category("FINANCE_EXCHANGE", "Conversión de moneda", "conversion moneda", "comision cambiaria", "tipo cambio")),

                group(CategoryType.EXPENSE, "EXPENSE_TAX", "Impuestos y trámites",
                        "Obligaciones fiscales, derechos, sanciones y servicios para atenderlas.",
                        category("FINANCE_TAX", "Impuestos", "impuesto", "sat", "declaracion fiscal", "iva", "isr"),
                        category("TAX_GOVERNMENT_FEES", "Derechos gubernamentales", "derecho gubernamental", "pago derechos", "derechos tramite"),
                        category("TAX_OFFICIAL_DOCUMENTS", "Documentos oficiales", "acta nacimiento", "pasaporte", "documento oficial", "constancia oficial"),
                        category("TAX_FINES", "Multas", "multa", "infraccion", "sancion administrativa"),
                        category("TAX_PROFESSIONAL_FEES", "Honorarios contables o legales", "contador", "honorarios contables", "abogado", "honorarios legales")),

                group(CategoryType.EXPENSE, "EXPENSE_PETS", "Mascotas",
                        "Alimentación, salud, accesorios e higiene de mascotas.",
                        category("PET_FOOD", "Alimento", "alimento mascota", "croquetas"),
                        category("PET_HEALTH", "Veterinario", "veterinario", "consulta mascota", "vacuna mascota"),
                        category("PET_MEDICINE", "Medicamentos", "medicamento mascota", "medicina mascota", "farmacia veterinaria"),
                        category("PET_GROOMING", "Higiene", "baño mascota", "estetica canina", "shampoo mascota"),
                        category("PET_SUPPLIES", "Accesorios", "correa", "cama mascota", "arena gato")),

                group(CategoryType.EXPENSE, "EXPENSE_OTHER", "Otros gastos",
                        "Clasificación temporal o excepcional para gastos sin una finalidad definida.",
                        category("OTHER_UNCLASSIFIED", "Sin clasificar", "sin clasificar"),
                        category("OTHER_MISCELLANEOUS", "Gastos excepcionales", "gasto excepcional", "gasto extraordinario no clasificado"))
        );
    }

    private SeedGroup group(
            CategoryType type,
            String systemKey,
            String name,
            String description,
            SeedCategory... children
    ) {
        return new SeedGroup(type, systemKey, name, description, List.of(children));
    }

    private SeedCategory category(String systemKey, String name, String... keywords) {
        return new SeedCategory(systemKey, name, List.of(keywords));
    }

    private record SeedGroup(
            CategoryType type,
            String systemKey,
            String name,
            String description,
            List<SeedCategory> children
    ) {
    }

    private record SeedCategory(
            String systemKey,
            String name,
            List<String> keywords
    ) {
    }

    private record KeywordScope(CategoryType type, String keyword) {
    }
}
