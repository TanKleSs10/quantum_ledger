package com.quantummd.quantumledger.service;

import com.quantummd.quantumledger.entity.Category;
import com.quantummd.quantumledger.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DefaultCategoryBootstrap implements CommandLineRunner {
    private final CategoryRepository categoryRepository;

    public DefaultCategoryBootstrap(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        defaultCategories().forEach(categorySeed -> {
            if (categoryRepository.existsByUserIsNullAndNameIgnoreCase(categorySeed.name())) {
                return;
            }

            Category category = new Category();
            category.setName(categorySeed.name());
            category.setDescription(categorySeed.description());
            category.setDefaultCategory(true);
            categoryRepository.save(category);
            System.out.println("[DefaultCategoryBootstrap] default category saved: name='" + categorySeed.name() + "'");
        });
    }

    private List<CategorySeed> defaultCategories() {
        return List.of(
                new CategorySeed("Comida", "Restaurantes, supermercado, cafeterías, comida rápida y pedidos a domicilio."),
                new CategorySeed("Transporte", "Gasolina, transporte público, viajes por aplicación, estacionamiento y traslados."),
                new CategorySeed("Entretenimiento", "Cine, conciertos, streaming, videojuegos, eventos y salidas recreativas."),
                new CategorySeed("Servicios", "Luz, agua, internet, telefonía, suscripciones necesarias y servicios del hogar."),
                new CategorySeed("Salud", "Consultas médicas, medicinas, estudios, terapias, seguros y cuidado personal médico."),
                new CategorySeed("Hogar", "Renta, mantenimiento, muebles, limpieza, reparaciones y compras para la casa."),
                new CategorySeed("Educacion", "Cursos, libros, colegiaturas, certificaciones y materiales de aprendizaje."),
                new CategorySeed("Otros", "Gastos válidos que no encajan claramente en otra categoría disponible.")
        );
    }

    private record CategorySeed(String name, String description) {
    }
}
